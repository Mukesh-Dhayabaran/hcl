package com.iams.infrastructure.inmemory;

import com.iams.domain.model.AssetRequest;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InMemoryAssetRequestRepositoryTest {

    @Test
    void supportsApplicationPortAndLegacyCrudRepositoryOperations() {
        InMemoryAssetRequestRepository repository =
                new InMemoryAssetRequestRepository();
        AssetRequest first = request(1L, 7, AssetRequest.Status.PENDING);
        AssetRequest second = request(2L, 8, AssetRequest.Status.APPROVED);

        repository.save(first);
        repository.save(second);

        assertSame(first, repository.findByRequestId(1L).orElseThrow());
        assertSame(first, repository.findById(1L).orElseThrow());
        assertEquals(2, repository.findAll().size());
        assertEquals(java.util.List.of(first), repository.findByEmployeeId(7));
        assertEquals(java.util.List.of(first), repository.findPendingRequests());
        assertTrue(repository.existsById(2L));
        assertTrue(repository.deleteById(2L));
        assertFalse(repository.existsById(2L));
    }

    @Test
    void persistsOnlyOneDecisionFromPendingState() {
        InMemoryAssetRequestRepository repository =
                new InMemoryAssetRequestRepository();
        AssetRequest pending = request(3L, 7, AssetRequest.Status.PENDING);
        repository.save(pending);

        pending.reject(
                100,
                Instant.parse("2026-12-17T10:00:00Z"),
                "Not required"
        );

        assertTrue(repository.saveDecisionIfPending(pending));
        assertFalse(repository.saveDecisionIfPending(pending));
        assertEquals(AssetRequest.Status.REJECTED,
                repository.findByRequestId(3L).orElseThrow().getStatus());
        assertTrue(repository.findPendingRequests().isEmpty());
    }

    @Test
    void rejectsNullRequests() {
        InMemoryAssetRequestRepository repository =
                new InMemoryAssetRequestRepository();

        org.junit.jupiter.api.Assertions.assertThrows(
                IllegalArgumentException.class,
                () -> repository.save(null)
        );
        org.junit.jupiter.api.Assertions.assertThrows(
                IllegalArgumentException.class,
                () -> repository.saveDecisionIfPending(null)
        );
    }

    @Test
    void assignsIdsToNewRequestsAfterExistingCallerAssignedIds() {
        InMemoryAssetRequestRepository repository =
                new InMemoryAssetRequestRepository();
        repository.save(request(7L, 7, AssetRequest.Status.PENDING));
        AssetRequest generated = AssetRequest.createPending(
                12L,
                8,
                LocalDate.of(2026, 12, 17),
                "Business need",
                LocalDate.of(2026, 12, 20)
        );

        repository.save(generated);

        assertEquals(8L, generated.getRequestId());
        assertSame(generated, repository.findByRequestId(8L).orElseThrow());
    }

    private static AssetRequest request(
            long id,
            int employeeId,
            AssetRequest.Status status) {
        if (status == AssetRequest.Status.PENDING) {
            return AssetRequest.create(
                    id,
                    12L,
                    employeeId,
                    LocalDate.of(2026, 12, 17),
                    "Business need",
                    LocalDate.of(2026, 12, 20)
            );
        }
        return AssetRequest.restoreLegacy(
                id,
                12L,
                employeeId,
                LocalDate.of(2026, 12, 17),
                null,
                null,
                status,
                null,
                null,
                null
        );
    }
}
