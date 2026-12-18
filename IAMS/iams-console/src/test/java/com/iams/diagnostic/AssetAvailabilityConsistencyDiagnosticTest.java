package com.iams.diagnostic;

import com.iams.domain.model.Asset;
import com.iams.domain.model.Assignment;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AssetAvailabilityConsistencyDiagnosticTest {

    @Test
    void consistentAvailableAndAssignedAssetsHaveNoFindings() {
        Asset available = asset(1, "AVAILABLE");
        Asset assigned = asset(2, "ASSIGNED");
        Assignment activeAssignment = assignment(2, null);

        List<String> findings = new AssetAvailabilityConsistencyDiagnostic()
                .diagnose(
                        List.of(available, assigned),
                        List.of(activeAssignment)
                );

        assertTrue(findings.isEmpty());
    }

    @Test
    void joinsAssignmentsUsingAssetIdsBeyondIntegerRange() {
        long assetId = (long) Integer.MAX_VALUE + 1;
        List<String> findings = diagnose(
                List.of(asset(assetId, "ASSIGNED")),
                List.of(assignment(assetId, null))
        );

        assertTrue(findings.isEmpty());
    }

    @Test
    void reportsAssignedAssetWithoutActiveAssignment() {
        List<String> findings = diagnose(
                List.of(asset(1, "ASSIGNED")),
                List.of()
        );

        assertEquals(
                List.of("Assigned asset 1 has no active assignment."),
                findings
        );
    }

    @Test
    void reportsNonAssignedAssetWithActiveAssignment() {
        List<String> findings = diagnose(
                List.of(asset(1, "AVAILABLE")),
                List.of(assignment(1, null))
        );

        assertEquals(
                List.of("Non-assigned asset 1 has an active assignment."),
                findings
        );
    }

    @Test
    void reportsMultipleActiveAssignments() {
        List<String> findings = diagnose(
                List.of(asset(1, "ASSIGNED")),
                List.of(assignment(1, null), assignment(1, null))
        );

        assertEquals(
                List.of("Asset 1 has 2 active assignments."),
                findings
        );
    }

    @Test
    void reportsActiveAssignmentForMissingAsset() {
        List<String> findings = diagnose(
                List.of(),
                List.of(assignment(99, null))
        );

        assertEquals(
                List.of("Active assignment references missing asset 99."),
                findings
        );
    }

    @Test
    void ignoresReturnedAssignments() {
        List<String> findings = diagnose(
                List.of(asset(1, "AVAILABLE")),
                List.of(assignment(1, LocalDate.of(2026, 12, 1)))
        );

        assertTrue(findings.isEmpty());
    }

    @Test
    void emptyInputsHaveNoFindings() {
        assertTrue(diagnose(List.of(), List.of()).isEmpty());
    }

    @Test
    void nullStatusFailsAsynchronouslyAndIsPropagated() {
        Asset asset = assetWithNullStatus(1);

        AssetAvailabilityConsistencyDiagnostic.DiagnosticException exception =
                assertThrows(
                        AssetAvailabilityConsistencyDiagnostic.DiagnosticException.class,
                        () -> diagnose(List.of(asset), List.of())
                );

        assertTrue(exception.getMessage().contains(
                "Asset status cannot be null for asset 1"
        ));
        assertTrue(exception.getCause() instanceof NullPointerException);
    }

    @Test
    void diagnosticDoesNotModifyDomainObjects() {
        Asset asset = asset(1, "ASSIGNED");
        Assignment assignment = assignment(1, null);

        diagnose(List.of(asset), List.of(assignment));

        assertEquals("ASSIGNED", asset.getStatus());
        assertNull(assignment.getReturnDate());
    }

    @Test
    void executorIsShutDownAfterSuccessfulCheck() {
        TrackingExecutor executor = new TrackingExecutor();
        AssetAvailabilityConsistencyDiagnostic diagnostic =
                new AssetAvailabilityConsistencyDiagnostic(() -> executor);

        assertTrue(diagnostic.diagnose(
                List.of(asset(1, "AVAILABLE")),
                List.of()
        ).isEmpty());

        assertTrue(executor.shutdownCalled.get());
        assertTrue(executor.isShutdown());
    }

    @Test
    void executorIsShutDownAfterAsynchronousFailure() {
        TrackingExecutor executor = new TrackingExecutor();
        AssetAvailabilityConsistencyDiagnostic diagnostic =
                new AssetAvailabilityConsistencyDiagnostic(() -> executor);

        assertThrows(
                AssetAvailabilityConsistencyDiagnostic.DiagnosticException.class,
                () -> diagnostic.diagnose(
                        List.of(assetWithNullStatus(1)),
                        List.of()
                )
        );

        assertTrue(executor.shutdownCalled.get());
        assertTrue(executor.isShutdown());
    }

    @Test
    void snapshotsAreCapturedBeforeAsynchronousChecksStart() {
        Asset asset = asset(1, "AVAILABLE");
        Assignment assignment = assignment(
                1,
                LocalDate.of(2026, 12, 1)
        );
        MutatingExecutor executor = new MutatingExecutor(asset, assignment);
        AssetAvailabilityConsistencyDiagnostic diagnostic =
                new AssetAvailabilityConsistencyDiagnostic(() -> executor);

        List<String> findings = diagnostic.diagnose(
                List.of(asset),
                List.of(assignment)
        );

        assertTrue(findings.isEmpty());
        assertEquals("ASSIGNED", asset.getStatus());
        assertNull(assignment.getReturnDate());
        assertEquals(2, executor.submittedTaskCount.get());
    }


    @Test
    void duplicateAssetIdsUseTheLastStatus() {
        List<String> findings = diagnose(
                List.of(asset(1, "ASSIGNED"), asset(1, "AVAILABLE")),
                List.of(assignment(1, null))
        );

        assertEquals(
                List.of("Non-assigned asset 1 has an active assignment."),
                findings
        );
    }

    @Test
    void findingsFollowFirstSeenAssetOrder() {
        List<String> findings = diagnose(
                List.of(
                        asset(3, "AVAILABLE"),
                        asset(1, "AVAILABLE"),
                        asset(2, "AVAILABLE")
                ),
                List.of(
                        assignment(3, null),
                        assignment(1, null),
                        assignment(2, null)
                )
        );

        assertEquals(
                List.of(
                        "Non-assigned asset 3 has an active assignment.",
                        "Non-assigned asset 1 has an active assignment.",
                        "Non-assigned asset 2 has an active assignment."
                ),
                findings
        );
    }

    @Test
    void missingAssetFindingsFollowFirstSeenAssignmentOrder() {
        List<String> findings = diagnose(
                List.of(),
                List.of(
                        assignment(99, null),
                        assignment(42, null),
                        assignment(7, null),
                        assignment(42, null)
                )
        );

        assertEquals(
                List.of(
                        "Active assignment references missing asset 99.",
                        "Active assignment references missing asset 42.",
                        "Active assignment references missing asset 7."
                ),
                findings
        );
    }


    private static List<String> diagnose(
            List<Asset> assets,
            List<Assignment> assignments) {
        return new AssetAvailabilityConsistencyDiagnostic().diagnose(
                assets,
                assignments
        );
    }

    private static Asset asset(long id, String status) {
        return new Asset(id, "AST-" + id, "Asset " + id, "Laptop", status);
    }

    private static Asset assetWithNullStatus(int id) {
        return new Asset(
                id, "AST-" + id, "Asset " + id, "Laptop", "AVAILABLE"
        ) {
            @Override
            public String getStatus() {
                return null;
            }
        };
    }

    private static Assignment assignment(long assetId, LocalDate returnDate) {
        return new Assignment(
                1,
                Long.valueOf(assetId),
                101,
                LocalDate.of(2026, 1, 1),
                returnDate
        );
    }

    private static class TrackingExecutor extends ThreadPoolExecutor {

        private final AtomicBoolean shutdownCalled = new AtomicBoolean();

        TrackingExecutor() {
            super(2, 2, 0L, TimeUnit.MILLISECONDS, new LinkedBlockingQueue<>());
        }

        @Override
        public void shutdown() {
            shutdownCalled.set(true);
            super.shutdown();
        }
    }

    private static final class MutatingExecutor extends TrackingExecutor {

        private final Asset asset;
        private final Assignment assignment;
        private final AtomicInteger submittedTaskCount = new AtomicInteger();

        MutatingExecutor(Asset asset, Assignment assignment) {
            this.asset = asset;
            this.assignment = assignment;
        }

        @Override
        public void execute(Runnable command) {
            if (submittedTaskCount.incrementAndGet() == 1) {
                asset.setStatus("ASSIGNED");
                assignment.setReturnDate(null);
            }
            super.execute(command);
        }
    }
}
