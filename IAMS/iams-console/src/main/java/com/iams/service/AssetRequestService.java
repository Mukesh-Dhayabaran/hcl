package com.iams.service;

import com.iams.application.port.AssetRepository;
import com.iams.application.port.AssetRequestRepository;
import com.iams.application.port.AssignmentDraft;
import com.iams.application.port.AssignmentRepository;
import com.iams.application.port.UserRoleLookup;
import com.iams.application.port.WorkflowCoordinator;
import com.iams.domain.model.Asset;
import com.iams.domain.model.AssetRequest;
import com.iams.exception.AssetNotFoundException;
import com.iams.exception.AssignmentConflictException;
import com.iams.exception.AssetRequestNotFoundException;
import com.iams.exception.AssetRequestConflictException;
import com.iams.exception.ValidationException;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@Service
@Profile({"in-memory", "mysql"})
public class AssetRequestService {

    private final AssetRepository assetRepository;
    private final AssetRequestRepository assetRequestRepository;
    private final AssignmentRepository assignmentRepository;
    private final UserRoleLookup userRoleLookup;
    private final Clock clock;
    private final WorkflowCoordinator workflowCoordinator;

    @Autowired
    public AssetRequestService(
            AssetRepository assetRepository,
            AssetRequestRepository assetRequestRepository,
            AssignmentRepository assignmentRepository,
            UserRoleLookup userRoleLookup,
            ObjectProvider<WorkflowCoordinator> coordinators) {
        this(
                assetRepository,
                assetRequestRepository,
                assignmentRepository,
                userRoleLookup,
                Clock.systemDefaultZone(),
                coordinators == null ? null : coordinators.getIfAvailable()
        );
    }

    public AssetRequestService(
            AssetRepository assetRepository,
            AssetRequestRepository assetRequestRepository,
            AssignmentRepository assignmentRepository,
            UserRoleLookup userRoleLookup,
            Clock clock) {
        this(
                assetRepository,
                assetRequestRepository,
                assignmentRepository,
                userRoleLookup,
                clock,
                null
        );
    }

    public AssetRequestService(
            AssetRepository assetRepository,
            AssetRequestRepository assetRequestRepository,
            AssignmentRepository assignmentRepository,
            UserRoleLookup userRoleLookup,
            Clock clock,
            WorkflowCoordinator workflowCoordinator) {
        this.assetRepository = assetRepository;
        this.assetRequestRepository = assetRequestRepository;
        this.assignmentRepository = assignmentRepository;
        this.userRoleLookup = userRoleLookup;
        this.clock = clock;
        this.workflowCoordinator = workflowCoordinator;
    }

    /**
     * Keeps caller-assigned IDs for legacy and in-memory callers.
     * MySQL submissions should use the overload without a request ID.
     */
    public AssetRequest submitRequest(
            Long requestId,
            int employeeId,
            Long assetId,
            String justification,
            LocalDate requiredByDate) {
        validateEmployee(employeeId);
        AssetRequest request;
        try {
            request = AssetRequest.create(
                        requestId,
                        assetId,
                        employeeId,
                        LocalDate.now(clock),
                        justification,
                        requiredByDate
                );
        } catch (IllegalArgumentException invalidRequest) {
            throw new ValidationException(invalidRequest.getMessage());
        }
        return persistPendingRequest(request, assetId);
    }

    public AssetRequest submitRequest(
            int employeeId,
            Long assetId,
            String justification,
            LocalDate requiredByDate) {
        validateEmployee(employeeId);
        AssetRequest request;
        try {
            request = AssetRequest.createPending(
                    assetId,
                    employeeId,
                    LocalDate.now(clock),
                    justification,
                    requiredByDate
            );
        } catch (IllegalArgumentException invalidRequest) {
            throw new ValidationException(invalidRequest.getMessage());
        }
        return persistPendingRequest(request, assetId);
    }

    private void validateEmployee(int employeeId) {
        if (employeeId <= 0) {
            throw new ValidationException("Employee ID must be positive.");
        }
        UserRoleLookup.Role role = userRoleLookup.findRoleByUserId(employeeId)
                .orElseThrow(() -> new ValidationException(
                        "Employee not found: " + employeeId
                ));
        if (role != UserRoleLookup.Role.EMPLOYEE) {
            throw new ValidationException(
                    "Only employees can submit asset requests."
            );
        }
    }

    private AssetRequest persistPendingRequest(
            AssetRequest request,
            Long assetId) {
        Asset asset = assetRepository.findById(assetId)
                .orElseThrow(() -> new AssetNotFoundException(
                        "Asset not found: " + assetId
                ));
        if (!Asset.STATUS_AVAILABLE.equals(asset.getStatus())) {
            throw new AssetRequestConflictException(
                    "Only available assets can be requested."
            );
        }
        return assetRequestRepository.save(request);
    }

    public AssetRequest findById(Long requestId) {
        return assetRequestRepository.findByRequestId(requestId)
                .orElseThrow(() -> new AssetRequestNotFoundException(
                        "Asset request not found: " + requestId
                ));
    }

    public List<AssetRequest> findByEmployeeId(int employeeId) {
        if (employeeId <= 0) {
            throw new ValidationException("Employee ID must be positive.");
        }
        return assetRequestRepository.findByEmployeeId(employeeId);
    }

    public List<AssetRequest> findPendingRequests() {
        return assetRequestRepository.findPendingRequests();
    }

    /**
     * Validates the supplied manager's role, not the caller's authenticated identity.
     */
    @Transactional
    public AssetRequest approveRequest(Long requestId, int managerId) {
        if (workflowCoordinator == null) {
            return approveRequestInternal(requestId, managerId);
        }
        return workflowCoordinator.execute(
                () -> approveRequestInternal(requestId, managerId)
        );
    }

    /**
     * Validates the supplied manager's role, not the caller's authenticated identity.
     */
    @Transactional
    public AssetRequest rejectRequest(
            Long requestId,
            int managerId,
            String rejectionReason) {
        if (workflowCoordinator == null) {
            return rejectRequestInternal(requestId, managerId, rejectionReason);
        }
        return workflowCoordinator.execute(
                () -> rejectRequestInternal(
                        requestId,
                        managerId,
                        rejectionReason
                )
        );
    }

    private AssetRequest approveRequestInternal(
            Long requestId,
            int managerId) {
        AssetRequest storedRequest = requirePendingRequest(requestId);
        validateManager(managerId);

        Asset asset = assetRepository.findById(storedRequest.getAssetId())
                .orElseThrow(() -> new AssetNotFoundException(
                        "Asset not found: " + storedRequest.getAssetId()
                ));
        if (!Asset.STATUS_AVAILABLE.equals(asset.getStatus())) {
            throw new AssetRequestConflictException(
                    "Requested asset is no longer available."
            );
        }

        AssetRequest originalRequest = storedRequest;
        AssetRequest decision = copyRequest(storedRequest);
        try {
            decision.approve(managerId, Instant.now(clock));
        } catch (IllegalArgumentException | IllegalStateException invalidDecision) {
            throw new AssetRequestConflictException(invalidDecision.getMessage());
        }

        if (!assetRepository.claimIfAvailable(storedRequest.getAssetId())) {
            throw new AssetRequestConflictException(
                    "Requested asset is no longer available."
            );
        }

        boolean decisionSaved = false;
        boolean decisionSaveThrew = false;
        try {
            boolean persisted;
            try {
                persisted = assetRequestRepository.saveDecisionIfPending(decision);
            } catch (RuntimeException failure) {
                decisionSaveThrew = true;
                throw failure;
            }
            if (!persisted) {
                throw new AssetRequestConflictException(
                        "Asset request is no longer pending."
                );
            }
            decisionSaved = true;
            try {
                assignmentRepository.create(new AssignmentDraft(
                        storedRequest.getAssetId(),
                        storedRequest.getEmployeeId(),
                        LocalDate.now(clock),
                        storedRequest.getRequestId()
                ));
            } catch (AssignmentConflictException conflict) {
                throw new AssetRequestConflictException(
                        "Requested asset already has an active assignment."
                );
            }
            return decision;
        } catch (RuntimeException failure) {
            if (workflowCoordinator != null) {
                rollbackInMemoryApproval(
                        originalRequest,
                        storedRequest.getAssetId(),
                        decisionSaved || decisionSaveThrew,
                        failure
                );
            }
            throw failure;
        }
    }

    private AssetRequest rejectRequestInternal(
            Long requestId,
            int managerId,
            String rejectionReason) {
        AssetRequest storedRequest = requirePendingRequest(requestId);
        validateManager(managerId);

        AssetRequest originalRequest = storedRequest;
        AssetRequest decision = copyRequest(storedRequest);
        try {
            decision.reject(
                    managerId,
                    Instant.now(clock),
                    rejectionReason
            );
        } catch (IllegalArgumentException invalidDecision) {
            throw new ValidationException(invalidDecision.getMessage());
        } catch (IllegalStateException invalidDecision) {
            throw new AssetRequestConflictException(invalidDecision.getMessage());
        }

        boolean persisted;
        try {
            persisted = assetRequestRepository.saveDecisionIfPending(decision);
        } catch (RuntimeException failure) {
            if (workflowCoordinator != null) {
                restoreInMemoryRequest(originalRequest, failure);
            }
            throw failure;
        }
        if (!persisted) {
            throw new AssetRequestConflictException(
                    "Asset request is no longer pending."
            );
        }
        return decision;
    }

    private AssetRequest requirePendingRequest(Long requestId) {
        AssetRequest request = findById(requestId);
        if (request.getStatus() != AssetRequest.Status.PENDING) {
            throw new AssetRequestConflictException(
                    "Only pending requests can be decided."
            );
        }
        return request;
    }

    private void validateManager(int managerId) {
        if (managerId <= 0) {
            throw new ValidationException("Manager ID must be positive.");
        }
        UserRoleLookup.Role role = userRoleLookup.findRoleByUserId(managerId)
                .orElseThrow(() -> new ValidationException(
                        "Manager not found: " + managerId
                ));
        if (role != UserRoleLookup.Role.IT_ASSET_MANAGER) {
            throw new ValidationException(
                    "Only IT asset managers can decide asset requests."
            );
        }
    }

    private void rollbackInMemoryApproval(
            AssetRequest originalRequest,
            Long assetId,
            boolean decisionSaved,
            RuntimeException failure) {
        RuntimeException rollbackFailure = null;
        if (decisionSaved) {
            try {
                assetRequestRepository.save(originalRequest);
            } catch (RuntimeException exception) {
                rollbackFailure = exception;
            }
        }
        try {
            if (!assetRepository.makeAvailableIfAssigned(assetId)) {
                throw new IllegalStateException(
                        "Could not restore asset availability after failed approval."
                );
            }
        } catch (RuntimeException exception) {
            if (rollbackFailure == null) {
                rollbackFailure = exception;
            } else {
                rollbackFailure.addSuppressed(exception);
            }
        }
        if (rollbackFailure != null) {
            rollbackFailure.addSuppressed(failure);
            throw new IllegalStateException(
                    "Asset request approval failed and in-memory state "
                            + "could not be fully restored.",
                    rollbackFailure
            );
        }
    }

    private void restoreInMemoryRequest(
            AssetRequest originalRequest,
            RuntimeException failure) {
        try {
            assetRequestRepository.save(originalRequest);
        } catch (RuntimeException rollbackFailure) {
            rollbackFailure.addSuppressed(failure);
            throw new IllegalStateException(
                    "Asset request decision failed and in-memory state "
                            + "could not be restored.",
                    rollbackFailure
            );
        }
    }

    private static AssetRequest copyRequest(AssetRequest request) {
        return AssetRequest.restoreLegacy(
                request.getRequestId(),
                request.getAssetId(),
                request.getEmployeeId(),
                request.getRequestDate(),
                request.getJustification(),
                request.getRequiredByDate(),
                request.getStatus(),
                request.getDecisionManagerId(),
                request.getDecisionAt(),
                request.getRejectionReason()
        );
    }

}
