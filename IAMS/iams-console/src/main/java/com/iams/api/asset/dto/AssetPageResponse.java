package com.iams.api.asset.dto;

import com.iams.application.pagination.AssetPageResult;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(description = "A page of assets and pagination metadata.")
public record AssetPageResponse(
        @Schema(description = "Assets on this page.")
        List<AssetResponse> content,
        @Schema(description = "Zero-based current page.", example = "0")
        int page,
        @Schema(description = "Requested page size.", example = "10")
        int size,
        @Schema(description = "Total number of matching assets.", example = "42")
        long totalElements,
        @Schema(description = "Total number of pages.", example = "5")
        int totalPages,
        @Schema(description = "Whether this is the first page.", example = "true")
        boolean first,
        @Schema(description = "Whether this is the last page.", example = "false")
        boolean last
) {

    public static AssetPageResponse from(AssetPageResult page) {
        return new AssetPageResponse(
                page.content().stream().map(AssetResponse::from).toList(),
                page.page(),
                page.size(),
                page.totalElements(),
                page.totalPages(),
                page.first(),
                page.last()
        );
    }
}
