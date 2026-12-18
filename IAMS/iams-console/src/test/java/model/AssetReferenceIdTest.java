package model;

import com.iams.domain.model.AssetRequest;
import com.iams.domain.model.Assignment;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AssetReferenceIdTest {

    @Test
    void assignmentStoresLongAssetReferenceAndKeepsIntegerAssignmentId() {
        long assetId = (long) Integer.MAX_VALUE + 1;
        Assignment assignment = new Assignment(
                17, assetId, 42, LocalDate.of(2026, 1, 1), null
        );

        assertEquals(Long.valueOf(assetId), assignment.getAssetId());
        assertEquals(17, assignment.getAssignmentId());
        assertEquals(17, assignment.getId());
    }

    @Test
    void assetRequestStoresLongAssetAndRequestIds() {
        long assetId = (long) Integer.MAX_VALUE + 1;
        AssetRequest request = AssetRequest.create(
                (long) Integer.MAX_VALUE + 2,
                assetId,
                42,
                LocalDate.of(2026, 1, 1),
                "Business need",
                LocalDate.of(2026, 2, 1)
        );

        assertEquals(Long.valueOf(assetId), request.getAssetId());
        assertEquals(Long.valueOf((long) Integer.MAX_VALUE + 2),
                request.getRequestId());
    }

    @Test
    void allAssetReferenceModelsRejectNullAssetIds() {
        LocalDate date = LocalDate.of(2026, 1, 1);

        assertNullAssetId(() -> new Assignment(17, null, 42, date, null));
        assertThrows(IllegalArgumentException.class, () -> AssetRequest.create(
                23L, null, 42, date, "Business need", date
        ));
        assertNullAssetId(() -> new com.iams.domain.model.Maintenance(
                31, null, "Repair", date, "IN_PROGRESS"
        ));
        assertNullAssetId(() -> new com.iams.domain.model.Warranty(
                37, null, date
        ));
        assertNullAssetId(() -> new com.iams.domain.model.DepreciationReport(
                null, 1_000, 100, 5, 1
        ));
    }

    private static void assertNullAssetId(
            org.junit.jupiter.api.function.Executable constructor) {
        NullPointerException exception = assertThrows(
                NullPointerException.class,
                constructor
        );
        assertEquals("Asset ID cannot be null", exception.getMessage());
    }
}
