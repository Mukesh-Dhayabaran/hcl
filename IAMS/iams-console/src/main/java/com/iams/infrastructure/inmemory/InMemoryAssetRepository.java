package com.iams.infrastructure.inmemory;

import com.iams.application.port.AssetRepository;
import com.iams.application.pagination.AssetPageRequest;
import com.iams.application.pagination.AssetPageResult;
import com.iams.application.pagination.AssetSort;
import com.iams.domain.model.Asset;
import com.iams.repository.CrudRepository;
import com.iams.repository.InMemoryRepository;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.Comparator;

@Repository
@Profile("in-memory")
public class InMemoryAssetRepository
        implements AssetRepository, CrudRepository<Asset, Long> {

    private final InMemoryRepository<Asset, Long> storage =
            new InMemoryRepository<>(Asset::getId);
    private long nextAssetId = 1L;
    private boolean assetIdsExhausted;

    @Override
    public Asset create(Asset asset) {
        if (asset == null) {
            throw new IllegalArgumentException("Asset cannot be null");
        }
        if (asset.getId() != null) {
            throw new IllegalArgumentException(
                    "New assets must not already have an ID"
            );
        }
        if (assetIdsExhausted) {
            throw new IllegalStateException(
                    "No asset IDs remain in the supported long range."
            );
        }

        long assignedId = nextAssetId;
        persist(assignedId, asset);
        asset.assignId(assignedId);
        advanceSequenceAfter(assignedId);
        return asset;
    }

    @Override
    public Asset save(Asset asset) {
        if (asset == null) {
            throw new IllegalArgumentException("Asset cannot be null");
        }
        if (asset.getId() == null) {
            return create(asset);
        }

        persist(asset.getId(), asset);
        advanceSequencePast(asset.getId());
        return asset;
    }

    @Override
    public Optional<Asset> findById(Long id) {
        return storage.findById(id);
    }

    @Override
    public boolean existsByAssetTag(String assetTag) {
        return assetTag != null && findAll().stream()
                .anyMatch(asset ->
                        assetTag.equalsIgnoreCase(asset.getAssetTag()));
    }

    @Override
    public List<Asset> findAll() {
        return storage.findAll();
    }

    @Override
    public AssetPageResult findPage(AssetPageRequest request) {
        List<Asset> sorted = findAll().stream()
                .sorted(comparator(request.sort()))
                .toList();
        long totalElements = sorted.size();
        int totalPages = (int) ((totalElements + request.size() - 1)
                / request.size());
        long offset = (long) request.page() * request.size();
        List<Asset> content = offset >= totalElements
                ? List.of()
                : sorted.subList((int) offset, (int) Math.min(
                        offset + request.size(),
                        totalElements
                ));
        return new AssetPageResult(
                content,
                request.page(),
                request.size(),
                totalElements,
                totalPages,
                request.page() == 0,
                totalPages == 0 || request.page() >= totalPages - 1
        );
    }

    @Override
    public synchronized boolean claimIfAvailable(Long id) {
        Asset asset = storage.findById(id).orElse(null);
        if (asset == null || !Asset.STATUS_AVAILABLE.equals(asset.getStatus())) {
            return false;
        }
        asset.setStatus(Asset.STATUS_ASSIGNED);
        return true;
    }

    @Override
    public synchronized boolean makeAvailableIfAssigned(Long id) {
        Asset asset = storage.findById(id).orElse(null);
        if (asset == null || !Asset.STATUS_ASSIGNED.equals(asset.getStatus())) {
            return false;
        }
        asset.setStatus(Asset.STATUS_AVAILABLE);
        return true;
    }

    @Override
    public synchronized boolean markForMaintenanceIfAvailable(Long id) {
        Asset asset = storage.findById(id).orElse(null);
        if (asset == null || !Asset.STATUS_AVAILABLE.equals(asset.getStatus())) {
            return false;
        }
        asset.setStatus(Asset.STATUS_MAINTENANCE);
        return true;
    }

    @Override
    public synchronized boolean makeAvailableIfInMaintenance(Long id) {
        Asset asset = storage.findById(id).orElse(null);
        if (asset == null
                || !Asset.STATUS_MAINTENANCE.equals(asset.getStatus())) {
            return false;
        }
        asset.setStatus(Asset.STATUS_AVAILABLE);
        return true;
    }

    @Override
    public boolean deleteById(Long id) {
        return storage.deleteById(id);
    }

    @Override
    public boolean existsById(Long id) {
        return storage.existsById(id);
    }

    protected void persist(long id, Asset asset) {
        storage.saveWithId(id, asset);
    }

    private static Comparator<Asset> comparator(List<AssetSort> sort) {
        Comparator<Asset> result = (left, right) -> 0;
        for (AssetSort criterion : sort) {
            Comparator<Asset> propertyComparator = switch (
                    criterion.property()
            ) {
                case ID -> Comparator.comparing(Asset::getId);
                case ASSET_TAG -> Comparator.comparing(
                        Asset::getAssetTag,
                        String.CASE_INSENSITIVE_ORDER
                );
                case NAME -> Comparator.comparing(
                        Asset::getAssetName,
                        String.CASE_INSENSITIVE_ORDER
                );
                case CATEGORY -> Comparator.comparing(
                        Asset::getCategory,
                        String.CASE_INSENSITIVE_ORDER
                );
                case STATUS -> Comparator.comparing(Asset::getStatus);
            };
            result = result.thenComparing(
                    criterion.direction() == AssetSort.Direction.DESC
                            ? propertyComparator.reversed()
                            : propertyComparator
            );
        }
        return result;
    }

    private void advanceSequenceAfter(long assignedId) {
        if (assignedId == Long.MAX_VALUE) {
            assetIdsExhausted = true;
        } else {
            nextAssetId = assignedId + 1L;
        }
    }

    private void advanceSequencePast(long persistedId) {
        if (persistedId >= nextAssetId) {
            if (persistedId == Long.MAX_VALUE) {
                assetIdsExhausted = true;
            } else {
                nextAssetId = persistedId + 1L;
            }
        }
    }
}
