package com.iams.application.port;

import java.util.List;
import java.util.Optional;

public interface AssetCategoryRepository {

    Optional<String> findCanonicalName(String categoryName);

    List<String> findAllCanonicalNames();
}
