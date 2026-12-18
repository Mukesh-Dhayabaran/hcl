package com.iams.diagnostic;

import com.iams.domain.model.Asset;
import com.iams.domain.model.Assignment;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Supplier;
import java.util.stream.Collectors;

public class AssetAvailabilityConsistencyDiagnostic {

    private final Supplier<ExecutorService> executorFactory;

    public AssetAvailabilityConsistencyDiagnostic() {
        this(() -> Executors.newFixedThreadPool(2));
    }

    AssetAvailabilityConsistencyDiagnostic(
            Supplier<ExecutorService> executorFactory) {
        this.executorFactory = Objects.requireNonNull(
                executorFactory,
                "Executor factory cannot be null"
        );
    }

    public List<String> diagnose(
            List<Asset> assets,
            List<Assignment> assignments) {
        List<AssetSnapshot> assetSnapshot = assets.stream()
                .map(asset -> new AssetSnapshot(
                        asset.getAssetId(),
                        asset.getStatus()
                ))
                .toList();
        List<AssignmentSnapshot> assignmentSnapshot = assignments.stream()
                .map(assignment -> new AssignmentSnapshot(
                        assignment.getAssetId(),
                        assignment.getReturnDate()
                ))
                .toList();

        try {
            try (ExecutorService executor = executorFactory.get()) {
                CompletableFuture<Map<Long, String>> statusCheck =
                        CompletableFuture.supplyAsync(
                                () -> checkAssetStatuses(assetSnapshot),
                                executor
                        );
                CompletableFuture<Map<Long, Long>> assignmentCheck =
                        CompletableFuture.supplyAsync(
                                () -> countActiveAssignments(assignmentSnapshot),
                                executor
                        );

                return statusCheck.thenCombine(
                        assignmentCheck,
                        AssetAvailabilityConsistencyDiagnostic::findInconsistencies
                ).join();
            }
        } catch (CompletionException exception) {
            Throwable cause = exception.getCause() == null
                    ? exception
                    : exception.getCause();
            throw new DiagnosticException(
                    "Asynchronous asset availability check failed: "
                            + cause.getMessage(),
                    cause
            );
        } catch (RuntimeException exception) {
            throw new DiagnosticException(
                    "Asset availability diagnostic could not be completed: "
                            + exception.getMessage(),
                    exception
            );
        }
    }

    private static Map<Long, String> checkAssetStatuses(
            List<AssetSnapshot> assets) {
        Map<Long, String> statuses = assets.stream()
                .collect(Collectors.toMap(
                        AssetSnapshot::assetId,
                        asset -> Objects.requireNonNull(
                                asset.status(),
                                "Asset status cannot be null for asset "
                                        + asset.assetId()
                        ),
                        (previousStatus, latestStatus) -> latestStatus,
                        LinkedHashMap::new
                ));
        return Collections.unmodifiableMap(statuses);
    }

    private static Map<Long, Long> countActiveAssignments(
            List<AssignmentSnapshot> assignments) {
        Map<Long, Long> activeCounts = assignments.stream()
                .filter(assignment -> assignment.returnDate() == null)
                .collect(Collectors.groupingBy(
                        AssignmentSnapshot::assetId,
                        LinkedHashMap::new,
                        Collectors.counting()
                ));
        return Collections.unmodifiableMap(activeCounts);
    }

    private static List<String> findInconsistencies(
            Map<Long, String> statuses,
            Map<Long, Long> activeCounts) {
        List<String> findings = new ArrayList<>();

        for (Map.Entry<Long, String> entry : statuses.entrySet()) {
            long assetId = entry.getKey();
            String status = entry.getValue();
            long activeCount = activeCounts.getOrDefault(assetId, 0L);

            if ("ASSIGNED".equals(status) && activeCount == 0) {
                findings.add(
                        "Assigned asset " + assetId
                                + " has no active assignment."
                );
            }
            if (!"ASSIGNED".equals(status) && activeCount > 0) {
                findings.add(
                        "Non-assigned asset " + assetId
                                + " has an active assignment."
                );
            }
            if (activeCount > 1) {
                findings.add(
                        "Asset " + assetId + " has "
                                + activeCount + " active assignments."
                );
            }
        }

        for (Map.Entry<Long, Long> entry : activeCounts.entrySet()) {
            if (!statuses.containsKey(entry.getKey())) {
                findings.add(
                        "Active assignment references missing asset "
                                + entry.getKey() + "."
                );
            }
        }

        return List.copyOf(findings);
    }

    private record AssetSnapshot(long assetId, String status) {
    }

    private record AssignmentSnapshot(
            long assetId,
            LocalDate returnDate) {
    }

    public static final class DiagnosticException extends RuntimeException {

        public DiagnosticException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
