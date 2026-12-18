package com.iams.infrastructure.jpa.repository;

import com.iams.infrastructure.jpa.entity.MaintenanceEntity;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.List;

public interface SpringDataMaintenanceRepository
        extends JpaRepository<MaintenanceEntity, Integer> {

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            update MaintenanceEntity maintenance
               set maintenance.status = 'COMPLETED'
             where maintenance.id = :maintenanceId
               and maintenance.status = 'IN_PROGRESS'
            """)
    int completeIfInProgress(@Param("maintenanceId") int maintenanceId);

    @Query("""
            select maintenance
              from MaintenanceEntity maintenance
              join fetch maintenance.asset
             where maintenance.id = :maintenanceId
            """)
    Optional<MaintenanceEntity> findWithAssetById(
            @Param("maintenanceId") int maintenanceId);

    @Override
    @EntityGraph(attributePaths = "asset")
    List<MaintenanceEntity> findAll();
}
