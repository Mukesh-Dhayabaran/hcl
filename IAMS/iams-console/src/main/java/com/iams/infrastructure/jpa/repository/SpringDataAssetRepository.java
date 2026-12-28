package com.iams.infrastructure.jpa.repository;

import com.iams.infrastructure.jpa.entity.AssetEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface SpringDataAssetRepository
        extends JpaRepository<AssetEntity, Long> {

    boolean existsByAssetTag(String assetTag);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            update AssetEntity asset
               set asset.status = 'ASSIGNED'
             where asset.id = :id
               and asset.status = 'AVAILABLE'
            """)
    int claimIfAvailable(@Param("id") Long id);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            update AssetEntity asset
               set asset.status = 'AVAILABLE'
             where asset.id = :id
               and asset.status = 'ASSIGNED'
            """)
    int makeAvailableIfAssigned(@Param("id") Long id);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            update AssetEntity asset
               set asset.status = 'MAINTENANCE'
             where asset.id = :id
               and asset.status = 'AVAILABLE'
            """)
    int markForMaintenanceIfAvailable(@Param("id") Long id);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            update AssetEntity asset
               set asset.status = 'AVAILABLE'
             where asset.id = :id
               and asset.status = 'MAINTENANCE'
            """)
    int makeAvailableIfInMaintenance(@Param("id") Long id);

    @Override
    @EntityGraph(attributePaths = "category")
    Optional<AssetEntity> findById(Long id);

    @Override
    @EntityGraph(attributePaths = "category")
    @Query("select asset from AssetEntity asset")
    List<AssetEntity> findAll();

    @Override
    @EntityGraph(attributePaths = "category")
    Page<AssetEntity> findAll(Pageable pageable);
}
