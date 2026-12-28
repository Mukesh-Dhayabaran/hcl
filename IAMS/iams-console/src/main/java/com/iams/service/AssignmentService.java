package com.iams.service;

import com.iams.application.port.AssignmentDraft;
import com.iams.application.port.AssignmentRepository;
import com.iams.application.port.AssetRepository;
import com.iams.application.port.EmployeeRepository;
import com.iams.application.port.WorkflowCoordinator;
import com.iams.domain.model.Assignment;
import com.iams.exception.AssignmentConflictException;
import com.iams.exception.AssetNotFoundException;
import com.iams.exception.ValidationException;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Service
public class AssignmentService {

    private final AssetRepository assetRepository;
    private final EmployeeRepository employeeRepository;
    private final AssignmentRepository assignmentRepository;
    private final WorkflowCoordinator workflowCoordinator;

    public AssignmentService(
            AssetRepository assetRepository,
            EmployeeRepository employeeRepository,
            AssignmentRepository assignmentRepository) {
        this(
                assetRepository,
                employeeRepository,
                assignmentRepository,
                (WorkflowCoordinator) null
        );
    }

    public AssignmentService(
            AssetRepository assetRepository,
            EmployeeRepository employeeRepository,
            AssignmentRepository assignmentRepository,
            WorkflowCoordinator coordinator) {
        this.assetRepository = assetRepository;
        this.employeeRepository = employeeRepository;
        this.assignmentRepository = assignmentRepository;
        this.workflowCoordinator = coordinator;
    }

    @Autowired
    public AssignmentService(
            AssetRepository assetRepository,
            EmployeeRepository employeeRepository,
            AssignmentRepository assignmentRepository,
            ObjectProvider<WorkflowCoordinator> coordinators) {
        this(
                assetRepository,
                employeeRepository,
                assignmentRepository,
                coordinators == null ? null : coordinators.getIfAvailable()
        );
    }

    @Transactional
    public Assignment assignAsset(Long assetId, int employeeId) {
        if (workflowCoordinator == null) {
            return assignAssetInternal(assetId, employeeId);
        }
        return workflowCoordinator.execute(
                () -> assignAssetInternal(assetId, employeeId)
        );
    }

    private Assignment assignAssetInternal(Long assetId, int employeeId) {
        if (assetId == null || assetId <= 0) {
            throw new ValidationException("Asset ID must be positive.");
        }
        if (employeeId <= 0) {
            throw new ValidationException("Employee ID must be positive.");
        }

        assetRepository.findById(assetId)
                .orElseThrow(() -> new AssetNotFoundException(
                        "Asset not found: " + assetId
                ));
        employeeRepository.findEmployeeById(employeeId)
                .orElseThrow(() -> new AssetNotFoundException(
                        "Eligible employee not found: " + employeeId
                ));

        if (assignmentRepository.findActiveByAssetId(assetId).isPresent()
                || !assetRepository.claimIfAvailable(assetId)) {
            throw new AssignmentConflictException(
                    "Asset is not available for assignment."
            );
        }

        try {
            return assignmentRepository.create(new AssignmentDraft(
                    assetId,
                    employeeId,
                    LocalDate.now()
            ));
        } catch (RuntimeException failure) {
            assetRepository.makeAvailableIfAssigned(assetId);
            throw failure;
        }
    }

    @Transactional
    public Assignment returnAsset(int assignmentId) {
        if (workflowCoordinator == null) {
            return returnAssetInternal(assignmentId);
        }
        return workflowCoordinator.execute(
                () -> returnAssetInternal(assignmentId)
        );
    }

    @Transactional(readOnly = true)
    public Assignment getAssignment(int assignmentId) {
        if (assignmentId <= 0) {
            throw new ValidationException("Assignment ID must be positive.");
        }
        return assignmentRepository.findById(assignmentId)
                .orElseThrow(() -> new AssetNotFoundException(
                        "Assignment not found: " + assignmentId
                ));
    }

    private Assignment returnAssetInternal(int assignmentId) {
        Assignment assignment = assignmentRepository.findById(assignmentId)
                .orElseThrow(() -> new AssetNotFoundException(
                        "Assignment not found: " + assignmentId
                ));
        if (assignment.getReturnDate() != null) {
            throw new AssignmentConflictException(
                    "Assignment has already been returned."
            );
        }

        assetRepository.findById(assignment.getAssetId())
                .orElseThrow(() -> new AssetNotFoundException(
                        "Asset not found: " + assignment.getAssetId()
                ));
        if (!assetRepository.makeAvailableIfAssigned(assignment.getAssetId())) {
            throw new AssignmentConflictException(
                    "Assigned asset is no longer in the assigned state."
            );
        }

        try {
            return assignmentRepository.recordReturn(
                            assignmentId,
                            LocalDate.now()
                    )
                    .orElseThrow(() -> new AssignmentConflictException(
                            "Assignment is no longer active."
                    ));
        } catch (RuntimeException failure) {
            assetRepository.claimIfAvailable(assignment.getAssetId());
            throw failure;
        }
    }
}
