package com.iams.application.pagination;

import com.iams.domain.model.Asset;

import java.util.List;

public record AssetPageResult(
        List<Asset> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean first,
        boolean last
) {
    public AssetPageResult {
        content = List.copyOf(content);
    }
}
