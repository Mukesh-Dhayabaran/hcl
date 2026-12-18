package infrastructure.inmemory;

import com.iams.domain.model.Asset;
import com.iams.infrastructure.inmemory.InMemoryAssetRepository;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InMemoryAssetRepositoryTest {

    @Test
    void assignsTheFirstAssetIdAndReturnsThePersistedAsset() {
        InMemoryAssetRepository repository = new InMemoryAssetRepository();
        Asset pending = pendingAsset("AST-001");

        Asset persisted = repository.create(pending);

        assertEquals(1L, persisted.getId());
        assertEquals(1L, pending.getId());
        assertEquals(persisted, repository.findById(1L).orElseThrow());
    }

    @Test
    void initializesTheSequenceAfterTheHighestExistingId() {
        InMemoryAssetRepository repository = new InMemoryAssetRepository();
        repository.save(asset(2L, "AST-002"));
        repository.save(asset(7L, "AST-007"));

        Asset persisted = repository.create(pendingAsset("AST-008"));

        assertEquals(8L, persisted.getId());
        assertEquals("AST-008", repository.findById(8L).orElseThrow()
                .getAssetTag());
    }

    @Test
    void findsAssetsByLongIdAndChecksTagsCaseInsensitively() {
        InMemoryAssetRepository repository = new InMemoryAssetRepository();
        Asset persisted = repository.create(pendingAsset("AST-001"));

        assertEquals(persisted, repository.findById(persisted.getId()).orElseThrow());
        assertTrue(repository.existsByAssetTag("ast-001"));
        assertFalse(repository.existsByAssetTag("AST-002"));
    }

    @Test
    void preservesInsertionOrderWhenListingAssets() {
        InMemoryAssetRepository repository = new InMemoryAssetRepository();
        repository.create(pendingAsset("AST-001"));
        repository.create(pendingAsset("AST-002"));

        assertEquals(
                List.of("AST-001", "AST-002"),
                repository.findAll().stream().map(Asset::getAssetTag).toList()
        );
    }

    @Test
    void failedStorageSaveDoesNotConsumeAnAssetId() {
        FailingRepository repository = new FailingRepository();
        repository.failNextSave = true;

        assertThrows(
                IllegalStateException.class,
                () -> repository.create(pendingAsset("AST-001"))
        );

        Asset pending = pendingAsset("AST-001");
        assertNull(pending.getId());
        assertEquals(1L, repository.create(pending).getId());
        assertEquals(1L, pending.getId());
    }

    @Test
    void rejectsCreationWhenTheLongIdRangeIsExhausted() {
        InMemoryAssetRepository repository = new InMemoryAssetRepository();
        repository.save(asset(Long.MAX_VALUE, "AST-MAX"));

        assertThrows(
                IllegalStateException.class,
                () -> repository.create(pendingAsset("AST-NEW"))
        );
        assertEquals(1, repository.findAll().size());
    }

    @Test
    void assignsLongMaxValueOnceAndThenReportsExhaustion() {
        InMemoryAssetRepository repository = new InMemoryAssetRepository();
        repository.save(asset(Long.MAX_VALUE - 1L, "AST-PREVIOUS"));

        assertEquals(
                Long.MAX_VALUE,
                repository.create(pendingAsset("AST-MAX")).getId()
        );
        assertThrows(
                IllegalStateException.class,
                () -> repository.create(pendingAsset("AST-AFTER-MAX"))
        );
    }

    @Test
    void rejectsNullCreation() {
        InMemoryAssetRepository repository = new InMemoryAssetRepository();

        assertThrows(
                IllegalArgumentException.class,
                () -> repository.create(null)
        );
    }

    private static Asset pendingAsset(String tag) {
        return new Asset(tag, "Asset " + tag, "Laptop", "AVAILABLE");
    }

    private static Asset asset(long id, String tag) {
        return new Asset(id, tag, "Asset " + tag, "Laptop", "AVAILABLE");
    }

    private static final class FailingRepository
            extends InMemoryAssetRepository {

        private boolean failNextSave;

        @Override
        protected void persist(long id, Asset asset) {
            if (failNextSave) {
                failNextSave = false;
                throw new IllegalStateException("Save failed");
            }
            super.persist(id, asset);
        }
    }
}
