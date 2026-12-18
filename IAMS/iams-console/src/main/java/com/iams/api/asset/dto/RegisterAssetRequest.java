package com.iams.api.asset.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "Details required to register an asset.")
public record RegisterAssetRequest(
        @NotBlank
        @Schema(description = "Unique asset tag.", example = "AST-001")
        String assetTag,

        @NotBlank
        @Schema(description = "Display name of the asset.", example = "Dell Laptop")
        String name,

        @NotBlank
        @Schema(description = "Canonical asset category.", example = "Laptop")
        String category
) {
}
