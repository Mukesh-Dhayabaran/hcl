package com.iams.infrastructure.jpa.repository;

import com.iams.domain.model.AssetRequest;
import com.iams.infrastructure.jpa.entity.AppUserEntity;
import com.iams.infrastructure.jpa.entity.AssetRequestEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface SpringDataAssetRequestRepository
        extends JpaRepository<AssetRequestEntity, Long> {

    List<AssetRequestEntity> findByEmployee_IdOrderByIdAsc(Long employeeId);

    List<AssetRequestEntity> findByStatusOrderByIdAsc(
            AssetRequest.Status status);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            update AssetRequestEntity request
               set request.status = :status,
                   request.decisionManager = :decisionManager,
                   request.decisionAt = :decisionAt,
                   request.rejectionReason = :rejectionReason
             where request.id = :requestId
               and request.status = :pendingStatus
            """)
    int saveDecisionIfPending(
            @Param("requestId") Long requestId,
            @Param("status") AssetRequest.Status status,
            @Param("pendingStatus") AssetRequest.Status pendingStatus,
            @Param("decisionManager") AppUserEntity decisionManager,
            @Param("decisionAt") java.time.Instant decisionAt,
            @Param("rejectionReason") String rejectionReason);
}
