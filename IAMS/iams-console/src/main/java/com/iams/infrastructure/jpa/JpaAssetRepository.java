package com.iams.infrastructure.jpa;

import com.iams.application.port.AssetRepository;
import com.iams.application.pagination.AssetPageRequest;
import com.iams.application.pagination.AssetPageResult;
import com.iams.application.pagination.AssetSort;
import com.iams.domain.model.Asset;
import com.iams.exception.DuplicateAssetException;
import com.iams.infrastructure.jpa.entity.AssetCategoryEntity;
import com.iams.infrastructure.jpa.entity.AssetEntity;
import com.iams.infrastructure.jpa.repository.SpringDataAssetCategoryRepository;
import com.iams.infrastructure.jpa.repository.SpringDataAssetRepository;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.context.annotation.Profile;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.IdentityHashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

@Repository
@Profile("mysql")
@Transactional(readOnly = true)
public class JpaAssetRepository implements AssetRepository {

    private static final String ASSET_TAG_UNIQUE_CONSTRAINT =
            "uq_asset_asset_tag";

    private final SpringDataAssetRepository assetRepository;
    private final SpringDataAssetCategoryRepository categoryRepository;

    public JpaAssetRepository(
            SpringDataAssetRepository assetRepository,
            SpringDataAssetCategoryRepository categoryRepository) {
        this.assetRepository = assetRepository;
        this.categoryRepository = categoryRepository;
    }

    @Override
    @Transactional
    public Asset create(Asset asset) {
        if (asset == null) {
            throw new IllegalArgumentException("Asset cannot be null");
        }
        if (asset.getId() != null) {
            throw new IllegalArgumentException(
                    "New assets must not already have an ID"
            );
        }

        AssetCategoryEntity category = categoryRepository
                .findByCategoryName(asset.getCategory())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Unknown asset category: " + asset.getCategory()
                ));
        AssetEntity entity = new AssetEntity(
                asset.getAssetTag(),
                asset.getAssetName(),
                asset.getStatus(),
                category
        );

        try {
            AssetEntity persisted = assetRepository.saveAndFlush(entity);
            asset.assignId(persisted.getId());
            return asset;
        } catch (DataIntegrityViolationException exception) {
            if (violatesAssetTagUniqueConstraint(exception)) {
                throw new DuplicateAssetException(
                        "An asset with this tag already exists: "
                                + asset.getAssetTag(),
                        exception
                );
            }
            throw exception;
        }
    }

    @Override
    public Optional<Asset> findById(Long id) {
        return assetRepository.findById(id).map(JpaAssetRepository::toDomain);
    }

    @Override
    public boolean existsByAssetTag(String assetTag) {
        return assetTag != null
                && assetRepository.existsByAssetTag(assetTag);
    }

    @Override
    public List<Asset> findAll() {
        return assetRepository.findAll().stream()
                .map(JpaAssetRepository::toDomain)
                .toList();
    }

    @Override
    public AssetPageResult findPage(AssetPageRequest request) {
        List<Sort.Order> orders = new ArrayList<>();
        for (AssetSort criterion : request.sort()) {
            Sort.Order order = new Sort.Order(
                    criterion.direction() == AssetSort.Direction.ASC
                            ? Sort.Direction.ASC
                            : Sort.Direction.DESC,
                    jpaProperty(criterion.property())
            );
            if (criterion.property().ignoreCase()) {
                order = order.ignoreCase();
            }
            orders.add(order);
        }
        Page<AssetEntity> page = assetRepository.findAll(PageRequest.of(
                request.page(),
                request.size(),
                Sort.by(orders)
        ));
        return new AssetPageResult(
                page.getContent().stream()
                        .map(JpaAssetRepository::toDomain)
                        .toList(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.isFirst(),
                page.isLast()
        );
    }

    @Override
    @Transactional
    public boolean claimIfAvailable(Long id) {
        return assetRepository.claimIfAvailable(id) == 1;
    }

    @Override
    @Transactional
    public boolean makeAvailableIfAssigned(Long id) {
        return assetRepository.makeAvailableIfAssigned(id) == 1;
    }

    @Override
    @Transactional
    public boolean markForMaintenanceIfAvailable(Long id) {
        return assetRepository.markForMaintenanceIfAvailable(id) == 1;
    }

    @Override
    @Transactional
    public boolean makeAvailableIfInMaintenance(Long id) {
        return assetRepository.makeAvailableIfInMaintenance(id) == 1;
    }

    private static Asset toDomain(AssetEntity entity) {
        return new Asset(
                entity.getId(),
                entity.getAssetTag(),
                entity.getAssetName(),
                entity.getCategory().getCategoryName(),
                entity.getStatus()
        );
    }

    private static String jpaProperty(AssetSort.Property property) {
        return switch (property) {
            case ID -> "id";
            case ASSET_TAG -> "assetTag";
            case NAME -> "assetName";
            case CATEGORY -> "category.categoryName";
            case STATUS -> "status";
        };
    }

    private static boolean violatesAssetTagUniqueConstraint(
            Throwable exception) {
        Set<Throwable> visited = java.util.Collections.newSetFromMap(
                new IdentityHashMap<>()
        );
        Throwable current = exception;
        while (current != null && visited.add(current)) {
            if (current instanceof ConstraintViolationException violation
                    && isAssetTagUniqueConstraint(
                    violation.getConstraintName())) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }

    private static boolean isAssetTagUniqueConstraint(String constraintName) {
        if (constraintName == null) {
            return false;
        }
        String normalized = constraintName
                .replace("`", "")
                .replace("\"", "")
                .toLowerCase(Locale.ROOT);
        return normalized.equals(ASSET_TAG_UNIQUE_CONSTRAINT)
                || normalized.endsWith(
                        "." + ASSET_TAG_UNIQUE_CONSTRAINT
                );
    }
}
