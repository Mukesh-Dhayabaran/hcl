package com.iams.api.asset.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "A valid asset category.")
public record AssetCategoryResponse(
        @Schema(description = "Canonical category name.", example = "Laptop")
        String name
) {
}
