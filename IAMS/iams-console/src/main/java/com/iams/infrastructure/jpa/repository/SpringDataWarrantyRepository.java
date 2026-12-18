package com.iams.infrastructure.jpa.repository;

import com.iams.infrastructure.jpa.entity.WarrantyEntity;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface SpringDataWarrantyRepository
        extends JpaRepository<WarrantyEntity, Integer> {

    Optional<WarrantyEntity> findByAsset_Id(Long assetId);

    @Override
    @EntityGraph(attributePaths = "asset")
    @Query("select warranty from WarrantyEntity warranty")
    List<WarrantyEntity> findAll();
}
