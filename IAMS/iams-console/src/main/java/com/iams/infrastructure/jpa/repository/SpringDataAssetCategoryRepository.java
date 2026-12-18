package com.iams.infrastructure.jpa.repository;

import com.iams.infrastructure.jpa.entity.AssetCategoryEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface SpringDataAssetCategoryRepository
        extends JpaRepository<AssetCategoryEntity, Long> {

    @Query("""
            select category
            from AssetCategoryEntity category
            where category.categoryName = :categoryName
            """)
    Optional<AssetCategoryEntity> findByCategoryName(
            @Param("categoryName") String categoryName);
}
