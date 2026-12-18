package com.iams.infrastructure.inmemory;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InMemoryAssetCategoryRepositoryTest {

    @Test
    void categoryCatalogueMatchesFlywaySeedExactly() throws IOException {
        InMemoryAssetCategoryRepository repository =
                new InMemoryAssetCategoryRepository();
        List<String> seededNames;
        try (var input = getClass().getClassLoader().getResourceAsStream(
                "db/migration/V3__seed_asset_categories.sql")) {
            assertTrue(input != null, "V3 seed migration must be on the classpath");
            String sql = new String(input.readAllBytes(), StandardCharsets.UTF_8);
            Matcher matcher = Pattern.compile("\\('([^']+)'\\)").matcher(sql);
            seededNames = new ArrayList<>();
            while (matcher.find()) {
                seededNames.add(matcher.group(1));
            }
        }

        assertEquals(26, seededNames.size());
        assertEquals(seededNames, repository.findAllCanonicalNames());
    }

    @Test
    void resolvesCategoryNamesCaseInsensitivelyToCanonicalNames() {
        InMemoryAssetCategoryRepository repository =
                new InMemoryAssetCategoryRepository();

        assertEquals("Laptop", repository.findCanonicalName("lApToP").orElseThrow());
        assertTrue(repository.findCanonicalName("Hardware").isEmpty());
        assertTrue(repository.findCanonicalName(null).isEmpty());
    }
}
