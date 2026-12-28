package com.iams.infrastructure.jpa;

import com.iams.application.port.AssignmentDraft;
import com.iams.application.port.AssignmentRepository;
import com.iams.domain.model.Assignment;
import com.iams.exception.AssignmentConflictException;
import com.iams.infrastructure.jpa.entity.AssignmentEntity;
import com.iams.infrastructure.jpa.entity.AssetEntity;
import com.iams.infrastructure.jpa.entity.AppUserEntity;
import com.iams.infrastructure.jpa.repository.SpringDataAssignmentRepository;
import com.iams.infrastructure.jpa.repository.SpringDataAppUserRepository;
import com.iams.infrastructure.jpa.repository.SpringDataAssetRepository;
import com.iams.infrastructure.jpa.repository.SpringDataAssetRequestRepository;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.context.annotation.Profile;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.IdentityHashMap;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

@Repository
@Profile("mysql")
@Transactional(readOnly = true)
public class JpaAssignmentRepository implements AssignmentRepository {

    private static final String ACTIVE_ASSET_CONSTRAINT =
            "uq_assignment_active_asset";

    private final SpringDataAssignmentRepository repository;
    private final SpringDataAssetRepository assetRepository;
    private final SpringDataAppUserRepository appUserRepository;
    private final SpringDataAssetRequestRepository assetRequestRepository;

    public JpaAssignmentRepository(
            SpringDataAssignmentRepository repository,
            SpringDataAssetRepository assetRepository,
            SpringDataAppUserRepository appUserRepository,
            SpringDataAssetRequestRepository assetRequestRepository) {
        this.repository = repository;
        this.assetRepository = assetRepository;
        this.appUserRepository = appUserRepository;
        this.assetRequestRepository = assetRequestRepository;
    }

    @Override
    @Transactional
    public Assignment create(AssignmentDraft draft) {
        try {
            AssetEntity asset = assetRepository.getReferenceById(draft.assetId());
            AppUserEntity employee = appUserRepository
                    .findByIdAndRole((long) draft.employeeId(), "EMPLOYEE")
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Employee not found: " + draft.employeeId()
                    ));
            var assetRequest = draft.assetRequestId() == null
                    ? null
                    : assetRequestRepository.getReferenceById(
                            draft.assetRequestId()
                    );
            AssignmentEntity persisted = repository.saveAndFlush(
                    new AssignmentEntity(
                            asset,
                            employee,
                            draft.assignmentDate(),
                            assetRequest
                    )
            );
            return toDomain(persisted);
        } catch (DataIntegrityViolationException exception) {
            if (violatesActiveAssetConstraint(exception)) {
                throw new AssignmentConflictException(
                        "Asset already has an active assignment.",
                        exception
                );
            }
            throw exception;
        }
    }

    @Override
    public Optional<Assignment> findById(int assignmentId) {
        return repository.findById(assignmentId).map(JpaAssignmentRepository::toDomain);
    }

    @Override
    public Optional<Assignment> findActiveByAssetId(Long assetId) {
        return repository.findFirstByAsset_IdAndReturnDateIsNull(assetId)
                .map(JpaAssignmentRepository::toDomain);
    }

    @Override
    @Transactional
    public Optional<Assignment> recordReturn(
            int assignmentId,
            LocalDate returnDate) {
        if (repository.recordReturn(assignmentId, returnDate) != 1) {
            return Optional.empty();
        }
        return repository.findById(assignmentId)
                .map(JpaAssignmentRepository::toDomain);
    }

    private static Assignment toDomain(AssignmentEntity entity) {
        return new Assignment(
                entity.getId(),
                entity.getAsset().getId(),
                Math.toIntExact(entity.getEmployee().getId()),
                entity.getAssignmentDate(),
                entity.getReturnDate(),
                entity.getAssetRequest() == null
                        ? null
                        : entity.getAssetRequest().getId()
        );
    }

    private static boolean violatesActiveAssetConstraint(Throwable exception) {
        Set<Throwable> visited = java.util.Collections.newSetFromMap(
                new IdentityHashMap<>()
        );
        Throwable current = exception;
        while (current != null && visited.add(current)) {
            if (current instanceof ConstraintViolationException violation) {
                String name = violation.getConstraintName();
                if (name != null && name.replace("`", "")
                        .replace("\"", "")
                        .toLowerCase(Locale.ROOT)
                        .endsWith(ACTIVE_ASSET_CONSTRAINT)) {
                    return true;
                }
            }
            current = current.getCause();
        }
        return false;
    }
}
