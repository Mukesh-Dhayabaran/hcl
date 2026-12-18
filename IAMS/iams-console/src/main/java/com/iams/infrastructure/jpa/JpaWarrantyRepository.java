package com.iams.infrastructure.jpa;

import com.iams.application.port.WarrantyRepository;
import com.iams.domain.model.Warranty;
import com.iams.exception.WarrantyConflictException;
import com.iams.infrastructure.jpa.entity.AssetEntity;
import com.iams.infrastructure.jpa.entity.WarrantyEntity;
import com.iams.infrastructure.jpa.repository.SpringDataAssetRepository;
import com.iams.infrastructure.jpa.repository.SpringDataWarrantyRepository;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.context.annotation.Profile;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

@Repository
@Profile("mysql")
@Transactional(readOnly = true)
public class JpaWarrantyRepository implements WarrantyRepository {

    private static final String ASSET_UNIQUE_CONSTRAINT = "uq_warranty_asset";

    private final SpringDataWarrantyRepository repository;
    private final SpringDataAssetRepository assetRepository;

    public JpaWarrantyRepository(
            SpringDataWarrantyRepository repository,
            SpringDataAssetRepository assetRepository) {
        this.repository = repository;
        this.assetRepository = assetRepository;
    }

    @Override
    @Transactional
    public Warranty create(Warranty warranty) {
        AssetEntity asset = assetRepository.getReferenceById(warranty.getAssetId());
        try {
            return toDomain(repository.saveAndFlush(new WarrantyEntity(
                    asset,
                    warranty.getExpiryDate()
            )));
        } catch (DataIntegrityViolationException exception) {
            if (violatesAssetUniqueConstraint(exception)) {
                throw new WarrantyConflictException(
                        "Asset already has a registered warranty.",
                        exception
                );
            }
            throw exception;
        }
    }

    @Override
    public Optional<Warranty> findById(int warrantyId) {
        return repository.findById(warrantyId).map(JpaWarrantyRepository::toDomain);
    }

    @Override
    public Optional<Warranty> findByAssetId(Long assetId) {
        return repository.findByAsset_Id(assetId)
                .map(JpaWarrantyRepository::toDomain);
    }

    @Override
    public List<Warranty> findAll() {
        return repository.findAll().stream()
                .map(JpaWarrantyRepository::toDomain)
                .toList();
    }

    private static Warranty toDomain(WarrantyEntity entity) {
        return new Warranty(
                entity.getId(),
                entity.getAsset().getId(),
                entity.getExpiryDate()
        );
    }

    private static boolean violatesAssetUniqueConstraint(Throwable exception) {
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
                        .endsWith(ASSET_UNIQUE_CONSTRAINT)) {
                    return true;
                }
            }
            current = current.getCause();
        }
        return false;
    }
}
