package com.iams.service;

import com.iams.application.port.AssetRepository;
import com.iams.application.port.AssetCategoryRepository;
import com.iams.application.pagination.AssetPageRequest;
import com.iams.application.pagination.AssetPageResult;
import com.iams.application.pagination.AssetSort;
import com.iams.exception.DuplicateAssetException;
import com.iams.exception.AssetNotFoundException;
import com.iams.exception.ValidationException;
import com.iams.domain.model.Asset;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.ArrayList;

@Service
public class AssetService {

    private static final int MAX_ASSET_TAG_CODE_POINTS = 64;
    private static final int MAX_ASSET_NAME_CODE_POINTS = 150;

    private final AssetRepository assetRepository;
    private final AssetCategoryRepository assetCategoryRepository;

    public AssetService(
            AssetRepository assetRepository,
            AssetCategoryRepository assetCategoryRepository) {
        this.assetRepository = assetRepository;
        this.assetCategoryRepository = assetCategoryRepository;
    }

    @Transactional
    public Asset registerAsset(
            String assetTag,
            String assetName,
            String category) {
        if (isBlank(assetTag) || isBlank(assetName) || isBlank(category)) {
            throw new ValidationException(
                    "Asset tag, name, and category cannot be empty."
            );
        }

        if (codePointCount(assetTag) > MAX_ASSET_TAG_CODE_POINTS) {
            throw new ValidationException(
                    "Asset tag cannot exceed 64 characters."
            );
        }
        if (codePointCount(assetName) > MAX_ASSET_NAME_CODE_POINTS) {
            throw new ValidationException(
                    "Asset name cannot exceed 150 characters."
            );
        }

        if (assetRepository.existsByAssetTag(assetTag)) {
            throw new DuplicateAssetException(
                    "An asset with this tag already exists: " + assetTag
            );
        }

        String canonicalCategory = assetCategoryRepository
                .findCanonicalName(category)
                .orElseThrow(() -> new ValidationException(
                        "Unknown asset category: " + category
                ));

        Asset asset = new Asset(
                assetTag,
                assetName,
                canonicalCategory,
                Asset.STATUS_AVAILABLE
        );

        return assetRepository.create(asset);
    }

    @Transactional(readOnly = true)
    public List<Asset> listAssets() {
        return assetRepository.findAll();
    }

    @Transactional(readOnly = true)
    public AssetPageResult listAssets(AssetPageRequest request) {
        if (request == null) {
            throw new ValidationException(
                    "Asset page request cannot be null."
            );
        }
        if (request.page() < 0) {
            throw new ValidationException(
                    "Page number must be zero or greater."
            );
        }
        if (request.size() < 1 || request.size() > 100) {
            throw new ValidationException(
                    "Page size must be between 1 and 100."
            );
        }

        List<AssetSort> sort = new ArrayList<>(request.sort());
        if (sort.isEmpty()) {
            sort.add(new AssetSort(
                    AssetSort.Property.ID,
                    AssetSort.Direction.ASC
            ));
        } else if (sort.stream().noneMatch(
                item -> item.property() == AssetSort.Property.ID
        )) {
            sort.add(new AssetSort(
                    AssetSort.Property.ID,
                    AssetSort.Direction.ASC
            ));
        }

        return assetRepository.findPage(new AssetPageRequest(
                request.page(),
                request.size(),
                sort
        ));
    }

    @Transactional(readOnly = true)
    public Asset getAsset(Long id) {
        return assetRepository.findById(id)
                .orElseThrow(() -> new AssetNotFoundException(
                        "Asset not found: " + id
                ));
    }

    @Transactional(readOnly = true)
    public List<String> listAssetCategories() {
        return assetCategoryRepository.findAllCanonicalNames();
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private static int codePointCount(String value) {
        return value.codePointCount(0, value.length());
    }
}
