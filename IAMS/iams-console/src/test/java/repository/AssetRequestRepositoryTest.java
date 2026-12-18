package repository;

import com.iams.domain.model.AssetRequest;
import com.iams.repository.AssetRequestRepository;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AssetRequestRepositoryTest {

    private static final LocalDate REQUEST_DATE =
            LocalDate.of(2026, 11, 10);

    @Test
    void saveReturnsAndStoresTheSameRequest() {
        AssetRequestRepository repository = new AssetRequestRepository();
        AssetRequest request = request(1, "PENDING");

        AssetRequest saved = repository.save(request);

        assertSame(request, saved);
        assertSame(request, repository.findById(1L).orElseThrow());
    }

    @Test
    void findByIdReturnsEmptyForUnknownId() {
        AssetRequestRepository repository = new AssetRequestRepository();

        Optional<AssetRequest> result = repository.findById(99L);

        assertTrue(result.isEmpty());
    }

    @Test
    void findAllReturnsRequestsInInsertionOrder() {
        AssetRequestRepository repository = new AssetRequestRepository();
        AssetRequest first = request(1, "PENDING");
        AssetRequest second = request(2, "APPROVED");

        repository.save(first);
        repository.save(second);

        assertEquals(List.of(first, second), repository.findAll());
    }

    @Test
    void existsByIdReflectsWhetherRequestIsStored() {
        AssetRequestRepository repository = new AssetRequestRepository();
        AssetRequest request = request(1, "PENDING");

        assertFalse(repository.existsById(1L));

        repository.save(request);

        assertTrue(repository.existsById(1L));
    }

    @Test
    void deleteByIdRemovesExistingRequest() {
        AssetRequestRepository repository = new AssetRequestRepository();
        repository.save(request(1, "PENDING"));

        boolean deleted = repository.deleteById(1L);

        assertTrue(deleted);
        assertFalse(repository.existsById(1L));
        assertTrue(repository.findAll().isEmpty());
    }

    @Test
    void deleteByIdReturnsFalseForUnknownId() {
        AssetRequestRepository repository = new AssetRequestRepository();

        assertFalse(repository.deleteById(99L));
    }

    @Test
    void saveReplacesRequestWithSameId() {
        AssetRequestRepository repository = new AssetRequestRepository();
        AssetRequest original = request(1, "PENDING");
        AssetRequest replacement = request(1, "REJECTED");
        repository.save(original);

        AssetRequest saved = repository.save(replacement);

        assertSame(replacement, saved);
        assertSame(replacement, repository.findById(1L).orElseThrow());
        assertEquals(List.of(replacement), repository.findAll());
    }

    @Test
    void saveRejectsNullRequest() {
        AssetRequestRepository repository = new AssetRequestRepository();

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> repository.save(null)
        );

        assertEquals("Asset request cannot be null", exception.getMessage());
    }

    private static AssetRequest request(long requestId, String status) {
        return AssetRequest.restoreLegacy(
                requestId,
                100L + requestId,
                Math.toIntExact(200L + requestId),
                REQUEST_DATE,
                null,
                null,
                AssetRequest.Status.valueOf(status),
                null,
                null,
                null
        );
    }
}
