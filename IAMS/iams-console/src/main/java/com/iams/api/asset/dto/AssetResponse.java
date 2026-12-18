package com.iams.api.asset.dto;

import com.iams.domain.model.Asset;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "An asset managed by IAMS.")
public record AssetResponse(
        @Schema(description = "Unique asset identifier.", example = "2147483648")
        Long id,
        @Schema(description = "Unique asset tag.", example = "AST-001")
        String assetTag,
        @Schema(description = "Display name of the asset.", example = "Dell Laptop")
        String name,
        @Schema(description = "Canonical asset category.", example = "Laptop")
        String category,
        @Schema(description = "Current asset lifecycle status.", example = "AVAILABLE")
        String status
) {

    public static AssetResponse from(Asset asset) {
        return new AssetResponse(
                asset.getId(),
                asset.getAssetTag(),
                asset.getAssetName(),
                asset.getCategory(),
                asset.getStatus()
        );
    }
}
