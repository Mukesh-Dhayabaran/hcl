package service;

import com.iams.application.port.AssetRepository;
import com.iams.application.pagination.AssetPageRequest;
import com.iams.application.pagination.AssetPageResult;
import com.iams.infrastructure.inmemory.InMemoryAssetCategoryRepository;
import com.iams.domain.model.Asset;
import com.iams.exception.DuplicateAssetException;
import com.iams.exception.ValidationException;
import com.iams.infrastructure.inmemory.InMemoryAssetRepository;
import com.iams.service.AssetService;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AssetServiceTest {

    @Test
    void registersAssetWithAvailableStatusAndReturnsThePersistedLongId() {
        InMemoryAssetRepository repository = new InMemoryAssetRepository();
        AssetService service = service(repository);

        Asset asset = service.registerAsset("AST-001", "Laptop", "lApToP");

        assertEquals(1L, asset.getAssetId());
        assertEquals("AST-001", asset.getAssetTag());
        assertEquals("Laptop", asset.getAssetName());
        assertEquals("Laptop", asset.getCategory());
        assertEquals("AVAILABLE", asset.getStatus());
        assertEquals(asset, repository.findById(1L).orElseThrow());
    }

    @Test
    void rejectsDuplicateTagsIgnoringCaseAndPreservesMessage() {
        InMemoryAssetRepository repository = new InMemoryAssetRepository();
        repository.save(asset(1L, "AST-001"));
        AssetService service = service(repository);

        DuplicateAssetException exception = assertThrows(
                DuplicateAssetException.class,
                () -> service.registerAsset("ast-001", "Other", "Laptop")
        );

        assertEquals(
                "An asset with this tag already exists: ast-001",
                exception.getMessage()
        );
    }

    @Test
    void rejectsBlankAndWhitespaceOnlyFields() {
        AssetService service = service(new InMemoryAssetRepository());

        for (String value : List.of("", "   ", "\t", "\n")) {
            assertValidationFailure(service, value, "Laptop", "Laptop");
            assertValidationFailure(service, "AST-001", value, "Laptop");
            assertValidationFailure(service, "AST-001", "Laptop", value);
        }
    }

    @Test
    void rejectsNullRequiredFields() {
        AssetService service = service(new InMemoryAssetRepository());

        assertValidationFailure(service, null, "Laptop", "Laptop");
        assertValidationFailure(service, "AST-001", null, "Laptop");
        assertValidationFailure(service, "AST-001", "Laptop", null);
    }

    @Test
    void acceptsMaximumAssetTagAndNameLengthsByUnicodeCodePoint() {
        AssetService service = service(new InMemoryAssetRepository());
        String maxTag = "😀".repeat(64);
        String maxName = "😀".repeat(150);

        Asset registered = service.registerAsset(maxTag, maxName, "Laptop");

        assertEquals(maxTag, registered.getAssetTag());
        assertEquals(maxName, registered.getAssetName());
    }

    @Test
    void rejectsAssetTagAndNameLongerThanTheirUnicodeCodePointLimits() {
        AssetService service = service(new InMemoryAssetRepository());

        ValidationException tagException = assertThrows(
                ValidationException.class,
                () -> service.registerAsset(
                        "😀".repeat(65), "Valid name", "Laptop"
                )
        );
        ValidationException nameException = assertThrows(
                ValidationException.class,
                () -> service.registerAsset(
                        "AST-001", "😀".repeat(151), "Laptop"
                )
        );

        assertTrue(tagException.getMessage().contains("64"));
        assertTrue(nameException.getMessage().contains("150"));
    }

    @Test
    void rejectsHardwareAsAnUnknownCategory() {
        AssetService service = service(new InMemoryAssetRepository());

        ValidationException exception = assertThrows(
                ValidationException.class,
                () -> service.registerAsset("AST-001", "Laptop", "Hardware")
        );

        assertEquals("Unknown asset category: Hardware", exception.getMessage());
    }

    @Test
    void repositoryFailurePropagatesWithoutReturningARegistration() {
        FailingSaveRepository repository = new FailingSaveRepository();
        AssetService service = service(repository);
        repository.failNextSave = true;

        assertThrows(
                IllegalStateException.class,
                () -> service.registerAsset("AST-001", "Laptop", "Laptop")
        );
        assertEquals(0, repository.findAll().size());

        assertEquals(
                1L,
                service.registerAsset("AST-001", "Laptop", "Laptop")
                        .getAssetId()
        );
    }

    @Test
    void servicePassesUnassignedAssetsToTheRepository() {
        RecordingRepository repository = new RecordingRepository();
        AssetService service = service(repository);

        Asset registered = service.registerAsset(
                "AST-001", "Laptop", "Laptop"
        );

        assertNull(repository.received.getId());
        assertEquals(41L, registered.getId());
        assertSame(repository.persisted, registered);
    }

    private static void assertValidationFailure(
            AssetService service,
            String assetTag,
            String assetName,
            String category) {
        ValidationException exception = assertThrows(
                ValidationException.class,
                () -> service.registerAsset(assetTag, assetName, category)
        );
        assertEquals(
                "Asset tag, name, and category cannot be empty.",
                exception.getMessage()
        );
    }

    private static Asset asset(long id, String tag) {
        return new Asset(id, tag, "Asset " + id, "Laptop", "AVAILABLE");
    }

    private static AssetService service(AssetRepository repository) {
        return new AssetService(
                repository,
                new InMemoryAssetCategoryRepository()
        );
    }

    private static final class FailingSaveRepository
            implements AssetRepository {

        private final InMemoryAssetRepository delegate =
                new InMemoryAssetRepository();
        private boolean failNextSave;

        @Override
        public Asset create(Asset asset) {
            if (failNextSave) {
                failNextSave = false;
                throw new IllegalStateException("Save failed");
            }
            return delegate.create(asset);
        }

        @Override
        public Optional<Asset> findById(Long id) {
            return delegate.findById(id);
        }

        @Override
        public boolean existsByAssetTag(String assetTag) {
            return delegate.existsByAssetTag(assetTag);
        }

        @Override
        public List<Asset> findAll() {
            return delegate.findAll();
        }

        @Override
        public AssetPageResult findPage(AssetPageRequest request) {
            return delegate.findPage(request);
        }

        @Override
        public boolean claimIfAvailable(Long id) {
            return delegate.claimIfAvailable(id);
        }

        @Override
        public boolean makeAvailableIfAssigned(Long id) {
            return delegate.makeAvailableIfAssigned(id);
        }

        @Override
        public boolean markForMaintenanceIfAvailable(Long id) {
            return delegate.markForMaintenanceIfAvailable(id);
        }

        @Override
        public boolean makeAvailableIfInMaintenance(Long id) {
            return delegate.makeAvailableIfInMaintenance(id);
        }
    }

    private static final class RecordingRepository
            implements AssetRepository {

        private Asset received;
        private Asset persisted;

        @Override
        public Asset create(Asset asset) {
            received = asset;
            persisted = new Asset(
                    41L,
                    asset.getAssetTag(),
                    asset.getAssetName(),
                    asset.getCategory(),
                    asset.getStatus()
            );
            return persisted;
        }

        @Override
        public Optional<Asset> findById(Long id) {
            return Optional.ofNullable(
                    persisted != null && persisted.getId().equals(id)
                            ? persisted
                            : null
            );
        }

        @Override
        public boolean existsByAssetTag(String assetTag) {
            return persisted != null
                    && persisted.getAssetTag().equalsIgnoreCase(assetTag);
        }

        @Override
        public List<Asset> findAll() {
            return persisted == null ? List.of() : List.of(persisted);
        }

        @Override
        public AssetPageResult findPage(AssetPageRequest request) {
            InMemoryAssetRepository repository = new InMemoryAssetRepository();
            if (persisted != null) {
                repository.save(persisted);
            }
            return repository.findPage(request);
        }

        @Override
        public boolean claimIfAvailable(Long id) {
            return false;
        }

        @Override
        public boolean makeAvailableIfAssigned(Long id) {
            return false;
        }

        @Override
        public boolean markForMaintenanceIfAvailable(Long id) {
            return false;
        }

        @Override
        public boolean makeAvailableIfInMaintenance(Long id) {
            return false;
        }
    }
}
