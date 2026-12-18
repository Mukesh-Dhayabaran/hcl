package com.iams.application.port;

import com.iams.domain.model.Asset;
import com.iams.application.pagination.AssetPageRequest;
import com.iams.application.pagination.AssetPageResult;

import java.util.List;
import java.util.Optional;

public interface AssetRepository {

    Asset create(Asset asset);

    Optional<Asset> findById(Long id);

    boolean existsByAssetTag(String assetTag);

    List<Asset> findAll();

    AssetPageResult findPage(AssetPageRequest request);

    boolean claimIfAvailable(Long id);

    boolean makeAvailableIfAssigned(Long id);

    boolean markForMaintenanceIfAvailable(Long id);

    boolean makeAvailableIfInMaintenance(Long id);
}
