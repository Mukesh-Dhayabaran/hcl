package com.iams.infrastructure.jpa;

import com.iams.application.port.MaintenanceRepository;
import com.iams.domain.model.Maintenance;
import com.iams.infrastructure.jpa.entity.AssetEntity;
import com.iams.infrastructure.jpa.entity.MaintenanceEntity;
import com.iams.infrastructure.jpa.repository.SpringDataAssetRepository;
import com.iams.infrastructure.jpa.repository.SpringDataMaintenanceRepository;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Repository
@Profile("mysql")
@Transactional(readOnly = true)
public class JpaMaintenanceRepository implements MaintenanceRepository {

    private final SpringDataMaintenanceRepository repository;
    private final SpringDataAssetRepository assetRepository;

    public JpaMaintenanceRepository(
            SpringDataMaintenanceRepository repository,
            SpringDataAssetRepository assetRepository) {
        this.repository = repository;
        this.assetRepository = assetRepository;
    }

    @Override
    @Transactional
    public Maintenance create(Maintenance maintenance) {
        AssetEntity asset = assetRepository.getReferenceById(
                maintenance.getAssetId()
        );
        return toDomain(repository.saveAndFlush(new MaintenanceEntity(
                asset,
                maintenance.getDescription(),
                maintenance.getMaintenanceDate(),
                maintenance.getStatus()
        )));
    }

    @Override
    public Optional<Maintenance> findById(int maintenanceId) {
        return repository.findWithAssetById(maintenanceId)
                .map(JpaMaintenanceRepository::toDomain);
    }

    @Override
    public List<Maintenance> findAll() {
        return repository.findAll().stream()
                .map(JpaMaintenanceRepository::toDomain)
                .toList();
    }

    @Override
    @Transactional
    public Optional<Maintenance> completeIfInProgress(int maintenanceId) {
        if (repository.completeIfInProgress(maintenanceId) != 1) {
            return Optional.empty();
        }
        return repository.findWithAssetById(maintenanceId)
                .map(JpaMaintenanceRepository::toDomain);
    }

    private static Maintenance toDomain(MaintenanceEntity entity) {
        return new Maintenance(
                entity.getId(),
                entity.getAsset().getId(),
                entity.getDescription(),
                entity.getMaintenanceDate(),
                entity.getStatus()
        );
    }
}
