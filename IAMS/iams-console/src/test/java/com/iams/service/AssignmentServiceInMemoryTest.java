package com.iams.service;

import com.iams.application.port.AssignmentDraft;
import com.iams.application.port.AssignmentRepository;
import com.iams.domain.model.Asset;
import com.iams.domain.model.Assignment;
import com.iams.infrastructure.inmemory.InMemoryAssetRepository;
import com.iams.infrastructure.inmemory.InMemoryAssignmentRepository;
import com.iams.infrastructure.inmemory.InMemoryEmployeeRepository;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AssignmentServiceInMemoryTest {

    @Test
    void failedAssignmentRestoresAvailableAsset() {
        InMemoryAssetRepository assets = new InMemoryAssetRepository();
        Asset asset = assets.create(new Asset(
                "MEM-ASSIGN-FAIL", "Assignment failure", "Laptop", "AVAILABLE"));
        FailingAssignmentRepository assignments = new FailingAssignmentRepository();
        AssignmentService service = new AssignmentService(
                assets,
                new InMemoryEmployeeRepository(),
                assignments
        );

        assertThrows(IllegalStateException.class,
                () -> service.assignAsset(asset.getId(), 1));
        assertEquals(Asset.STATUS_AVAILABLE,
                assets.findById(asset.getId()).orElseThrow().getStatus());
        assertTrue(assignments.findActiveByAssetId(asset.getId()).isEmpty());
    }

    @Test
    void failedReturnRestoresAssignedAssetAndActiveAssignment() {
        InMemoryAssetRepository assets = new InMemoryAssetRepository();
        Asset asset = assets.create(new Asset(
                "MEM-RETURN-FAIL", "Return failure", "Laptop", "AVAILABLE"));
        InMemoryAssignmentRepository assignments = new InMemoryAssignmentRepository();
        AssignmentService service = new AssignmentService(
                assets,
                new InMemoryEmployeeRepository(),
                assignments
        );

        Assignment assignment = service.assignAsset(asset.getId(), 1);
        AssignmentService failingService = new AssignmentService(
                assets,
                new InMemoryEmployeeRepository(),
                new FailingReturnAssignmentRepository(assignments)
        );

        assertThrows(IllegalStateException.class,
                () -> failingService.returnAsset(assignment.getAssignmentId()));
        assertEquals(Asset.STATUS_ASSIGNED,
                assets.findById(asset.getId()).orElseThrow().getStatus());
        assertNull(assignments.findById(assignment.getAssignmentId())
                .orElseThrow().getReturnDate());
        assertTrue(assignments.findActiveByAssetId(asset.getId()).isPresent());
    }

    private static final class FailingAssignmentRepository
            implements AssignmentRepository {
        @Override
        public Assignment create(AssignmentDraft draft) {
            throw new IllegalStateException("Injected assignment failure");
        }

        @Override
        public Optional<Assignment> findById(int assignmentId) {
            return Optional.empty();
        }

        @Override
        public Optional<Assignment> findActiveByAssetId(Long assetId) {
            return Optional.empty();
        }

        @Override
        public Optional<Assignment> recordReturn(int assignmentId,
                                                  LocalDate returnDate) {
            return Optional.empty();
        }
    }

    private static final class FailingReturnAssignmentRepository
            implements AssignmentRepository {
        private final InMemoryAssignmentRepository delegate;

        private FailingReturnAssignmentRepository(
                InMemoryAssignmentRepository delegate) {
            this.delegate = delegate;
        }

        @Override
        public Assignment create(AssignmentDraft draft) {
            return delegate.create(draft);
        }

        @Override
        public Optional<Assignment> findById(int assignmentId) {
            return delegate.findById(assignmentId);
        }

        @Override
        public Optional<Assignment> findActiveByAssetId(Long assetId) {
            return delegate.findActiveByAssetId(assetId);
        }

        @Override
        public Optional<Assignment> recordReturn(
                int assignmentId,
                LocalDate returnDate) {
            throw new IllegalStateException("Injected return failure");
        }
    }
}
