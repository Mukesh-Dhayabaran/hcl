package com.iams.infrastructure.inmemory;

import com.iams.application.pagination.AssetPageRequest;
import com.iams.application.pagination.AssetPageResult;
import com.iams.application.pagination.AssetSort;
import com.iams.domain.model.Asset;
import com.iams.service.AssetService;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InMemoryAssetPaginationTest {

    private final InMemoryAssetRepository repository =
            new InMemoryAssetRepository();

    @Test
    void sortsAndReturnsFirstMiddleAndLastPagesWithStableTieBreakers() {
        repository.create(asset("AST-1", "Same", Asset.STATUS_AVAILABLE));
        repository.create(asset("AST-2", "Same", Asset.STATUS_AVAILABLE));
        repository.create(asset("AST-3", "Alpha", Asset.STATUS_ASSIGNED));
        repository.create(asset("AST-4", "Zulu", Asset.STATUS_AVAILABLE));

        AssetSort sort = new AssetSort(
                AssetSort.Property.NAME,
                AssetSort.Direction.ASC
        );
        AssetPageResult first = repository.findPage(new AssetPageRequest(
                0, 2, List.of(sort, new AssetSort(
                        AssetSort.Property.ID,
                        AssetSort.Direction.ASC
                ))
        ));
        AssetPageResult middle = repository.findPage(new AssetPageRequest(
                1, 2, List.of(sort, new AssetSort(
                        AssetSort.Property.ID,
                        AssetSort.Direction.ASC
                ))
        ));
        AssetPageResult last = repository.findPage(new AssetPageRequest(
                1, 2, List.of(
                        new AssetSort(
                                AssetSort.Property.STATUS,
                                AssetSort.Direction.DESC
                        ),
                        new AssetSort(
                                AssetSort.Property.NAME,
                                AssetSort.Direction.ASC
                        )
                )
        ));

        assertEquals(List.of(3L, 1L), ids(first));
        assertEquals(List.of(2L, 4L), ids(middle));
        assertEquals(4, first.totalElements());
        assertEquals(2, first.totalPages());
        assertTrue(first.first());
        assertFalse(first.last());
        assertFalse(middle.first());
        assertTrue(middle.last());
        assertEquals(List.of(4L, 3L), ids(last));
    }

    @Test
    void returnsEmptyOutOfRangePageAndCorrectEmptyCollectionMetadata() {
        AssetPageResult emptyRepositoryPage = repository.findPage(
                new AssetPageRequest(0, 10, List.of())
        );
        repository.create(asset("AST-1", "Asset", Asset.STATUS_AVAILABLE));
        AssetPageResult outOfRangePage = repository.findPage(
                new AssetPageRequest(10, 1, List.of())
        );

        assertEquals(List.of(), emptyRepositoryPage.content());
        assertEquals(0, emptyRepositoryPage.totalElements());
        assertEquals(0, emptyRepositoryPage.totalPages());
        assertTrue(emptyRepositoryPage.first());
        assertTrue(emptyRepositoryPage.last());
        assertEquals(List.of(), outOfRangePage.content());
        assertEquals(1, outOfRangePage.totalElements());
        assertEquals(1, outOfRangePage.totalPages());
        assertFalse(outOfRangePage.first());
        assertTrue(outOfRangePage.last());
    }

    @Test
    void supportsDescendingSort() {
        repository.create(asset("AST-A", "Laptop", Asset.STATUS_AVAILABLE));
        repository.create(asset("AST-B", "Tablet", Asset.STATUS_AVAILABLE));

        AssetPageResult page = repository.findPage(new AssetPageRequest(
                0,
                10,
                List.of(new AssetSort(
                        AssetSort.Property.ASSET_TAG,
                        AssetSort.Direction.DESC
                ))
        ));

        assertEquals(List.of(2L, 1L), ids(page));
    }

    @Test
    void applicationServiceAddsIdTieBreakerAndDefaultsToIdAscending() {
        repository.create(asset("AST-2", "Duplicate", Asset.STATUS_AVAILABLE));
        repository.create(asset("AST-1", "Duplicate", Asset.STATUS_AVAILABLE));
        AssetService service = new AssetService(
                repository,
                new InMemoryAssetCategoryRepository()
        );

        AssetPageResult defaultPage = service.listAssets(
                new AssetPageRequest(0, 10, List.of())
        );
        AssetPageResult tiedPage = service.listAssets(new AssetPageRequest(
                0,
                10,
                List.of(new AssetSort(
                        AssetSort.Property.NAME,
                        AssetSort.Direction.ASC
                ))
        ));

        assertEquals(List.of(1L, 2L), ids(defaultPage));
        assertEquals(List.of(1L, 2L), ids(tiedPage));
    }

    private static Asset asset(String tag, String name, String status) {
        return new Asset(tag, name, "Laptop", status);
    }

    private static List<Long> ids(AssetPageResult page) {
        return page.content().stream().map(Asset::getId).toList();
    }
}
