package com.iams.infrastructure.jpa;

import com.iams.infrastructure.jpa.entity.AssetEntity;
import com.iams.infrastructure.jpa.entity.AppUserEntity;
import com.iams.infrastructure.jpa.entity.AssignmentEntity;
import com.iams.infrastructure.jpa.entity.AssetRequestEntity;
import com.iams.infrastructure.jpa.entity.MaintenanceEntity;
import com.iams.infrastructure.jpa.entity.WarrantyEntity;
import com.iams.infrastructure.jpa.repository.SpringDataAssetCategoryRepository;
import com.iams.infrastructure.jpa.repository.SpringDataAssetRequestRepository;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@Configuration
@Profile("mysql")
@EntityScan(basePackageClasses = {
        AssetEntity.class,
        AppUserEntity.class,
        AssignmentEntity.class,
        AssetRequestEntity.class,
        WarrantyEntity.class,
        MaintenanceEntity.class
})
@EnableJpaRepositories(basePackageClasses = {
        SpringDataAssetCategoryRepository.class,
        SpringDataAssetRequestRepository.class
})
public class JpaRepositoryConfiguration {
}
