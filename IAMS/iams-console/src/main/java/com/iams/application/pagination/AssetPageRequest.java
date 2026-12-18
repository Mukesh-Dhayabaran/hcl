package com.iams.application.pagination;

import java.util.List;

public record AssetPageRequest(
        int page,
        int size,
        List<AssetSort> sort
) {
    public AssetPageRequest {
        sort = sort == null ? List.of() : List.copyOf(sort);
    }
}
