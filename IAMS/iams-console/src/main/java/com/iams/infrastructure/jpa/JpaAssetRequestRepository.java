package com.iams.infrastructure.jpa;

import com.iams.application.port.AssetRequestRepository;
import com.iams.domain.model.AssetRequest;
import com.iams.infrastructure.jpa.entity.AppUserEntity;
import com.iams.infrastructure.jpa.entity.AssetEntity;
import com.iams.infrastructure.jpa.entity.AssetRequestEntity;
import com.iams.infrastructure.jpa.repository.SpringDataAppUserRepository;
import com.iams.infrastructure.jpa.repository.SpringDataAssetRepository;
import com.iams.infrastructure.jpa.repository.SpringDataAssetRequestRepository;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Repository
@Profile("mysql")
@Transactional(readOnly = true)
public class JpaAssetRequestRepository implements AssetRequestRepository {

    private final SpringDataAssetRequestRepository requestRepository;
    private final SpringDataAssetRepository assetRepository;
    private final SpringDataAppUserRepository appUserRepository;

    public JpaAssetRequestRepository(
            SpringDataAssetRequestRepository requestRepository,
            SpringDataAssetRepository assetRepository,
            SpringDataAppUserRepository appUserRepository) {
        this.requestRepository = requestRepository;
        this.assetRepository = assetRepository;
        this.appUserRepository = appUserRepository;
    }

    @Override
    @Transactional
    public AssetRequest save(AssetRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Asset request cannot be null");
        }
        AssetRequestEntity entity = toEntity(request);
        if (request.getRequestId() != null) {
            if (!requestRepository.existsById(request.getRequestId())) {
                throw new IllegalArgumentException(
                        "New MySQL asset requests must use database-generated IDs."
                );
            }
            entity.markExisting();
        }
        AssetRequestEntity persisted =
                requestRepository.saveAndFlush(entity);
        if (request.getRequestId() == null) {
            request.assignRequestId(persisted.getId());
        }
        return toDomain(persisted);
    }

    @Override
    public Optional<AssetRequest> findByRequestId(Long requestId) {
        return requestRepository.findById(requestId)
                .map(JpaAssetRequestRepository::toDomain);
    }

    @Override
    public List<AssetRequest> findByEmployeeId(int employeeId) {
        if (employeeId <= 0) {
            return List.of();
        }
        return requestRepository.findByEmployee_IdOrderByIdAsc((long) employeeId)
                .stream()
                .map(JpaAssetRequestRepository::toDomain)
                .toList();
    }

    @Override
    public List<AssetRequest> findPendingRequests() {
        return requestRepository.findByStatusOrderByIdAsc(
                        AssetRequest.Status.PENDING
                )
                .stream()
                .map(JpaAssetRequestRepository::toDomain)
                .toList();
    }

    @Override
    @Transactional
    public boolean saveDecisionIfPending(AssetRequest request) {
        if (request == null
                || request.getRequestId() == null
                || request.getStatus() == AssetRequest.Status.PENDING
                || request.getDecisionManagerId() == null
                || request.getDecisionAt() == null) {
            return false;
        }
        AppUserEntity manager = appUserRepository.getReferenceById(
                request.getDecisionManagerId().longValue()
        );
        return requestRepository.saveDecisionIfPending(
                request.getRequestId(),
                request.getStatus(),
                AssetRequest.Status.PENDING,
                manager,
                request.getDecisionAt(),
                request.getRejectionReason()
        ) == 1;
    }

    private AssetRequestEntity toEntity(AssetRequest request) {
        AssetEntity asset = assetRepository.getReferenceById(request.getAssetId());
        AppUserEntity employee = appUserRepository.getReferenceById(
                (long) request.getEmployeeId()
        );
        AppUserEntity decisionManager =
                request.getDecisionManagerId() == null
                        ? null
                        : appUserRepository.getReferenceById(
                                request.getDecisionManagerId().longValue()
                        );
        return new AssetRequestEntity(
                request.getRequestId(),
                asset,
                employee,
                request.getRequestDate(),
                request.getJustification(),
                request.getRequiredByDate(),
                request.getStatus(),
                decisionManager,
                request.getDecisionAt(),
                request.getRejectionReason()
        );
    }

    private static AssetRequest toDomain(AssetRequestEntity entity) {
        return AssetRequest.restoreLegacy(
                entity.getId(),
                entity.getAsset().getId(),
                Math.toIntExact(entity.getEmployee().getId()),
                entity.getRequestDate(),
                entity.getJustification(),
                entity.getRequiredByDate(),
                entity.getStatus(),
                entity.getDecisionManager() == null
                        ? null
                        : Math.toIntExact(entity.getDecisionManager().getId()),
                entity.getDecisionAt(),
                entity.getRejectionReason()
        );
    }
}
