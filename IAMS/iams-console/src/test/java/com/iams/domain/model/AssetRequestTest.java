package com.iams.domain.model;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AssetRequestTest {

    private static final LocalDate REQUEST_DATE =
            LocalDate.of(2026, 12, 17);
    private static final Instant DECISION_AT =
            Instant.parse("2026-12-17T10:00:00Z");

    @Test
    void createsPendingRequestWithLongIdAndRequiredDetails() {
        long requestId = (long) Integer.MAX_VALUE + 10;

        AssetRequest request = AssetRequest.create(
                requestId,
                41L,
                17,
                REQUEST_DATE,
                "  Required for project delivery  ",
                REQUEST_DATE.plusDays(5)
        );

        assertEquals(requestId, request.getRequestId());
        assertEquals(AssetRequest.Status.PENDING, request.getStatus());
        assertEquals("Required for project delivery", request.getJustification());
        assertEquals(REQUEST_DATE.plusDays(5), request.getRequiredByDate());
        assertNull(request.getDecisionManagerId());
        assertNull(request.getDecisionAt());
        assertNull(request.getRejectionReason());
    }

    @Test
    void supportsDatabaseGeneratedIdAssignmentForNewRequests() {
        AssetRequest request = AssetRequest.createPending(
                41L,
                17,
                REQUEST_DATE,
                "Required for project delivery",
                REQUEST_DATE.plusDays(5)
        );

        assertNull(request.getRequestId());
        request.assignRequestId(81L);
        assertEquals(81L, request.getRequestId());
        assertThrows(
                IllegalStateException.class,
                () -> request.assignRequestId(82L)
        );
    }

    @Test
    void rejectsMissingJustificationAndRequiredByDate() {
        assertThrows(IllegalArgumentException.class, () -> AssetRequest.create(
                1L, 41L, 17, REQUEST_DATE, " ", REQUEST_DATE
        ));
        assertThrows(IllegalArgumentException.class, () -> AssetRequest.create(
                1L, 41L, 17, REQUEST_DATE, "Business need", null
        ));
    }

    @Test
    void rejectsRequiredByDateBeforeRequestDate() {
        assertThrows(IllegalArgumentException.class, () -> AssetRequest.create(
                1L,
                41L,
                17,
                REQUEST_DATE,
                "Business need",
                REQUEST_DATE.minusDays(1)
        ));
    }

    @Test
    void legacyRestorationPreservesMissingHistoricalDetails() {
        AssetRequest request = AssetRequest.restoreLegacy(
                (long) Integer.MAX_VALUE + 1,
                41L,
                17,
                REQUEST_DATE,
                null,
                null,
                AssetRequest.Status.REJECTED,
                null,
                null,
                null
        );

        assertNull(request.getJustification());
        assertNull(request.getRequiredByDate());
        assertEquals(AssetRequest.Status.REJECTED, request.getStatus());
        assertNull(request.getDecisionManagerId());
        assertNull(request.getDecisionAt());
    }

    @Test
    void approvalRecordsManagerAndTimestampAndCannotBeRepeated() {
        AssetRequest request = pendingRequest();

        request.approve(28, DECISION_AT);

        assertEquals(AssetRequest.Status.APPROVED, request.getStatus());
        assertEquals(28, request.getDecisionManagerId());
        assertEquals(DECISION_AT, request.getDecisionAt());
        assertThrows(
                IllegalStateException.class,
                () -> request.approve(28, DECISION_AT)
        );
        assertThrows(
                IllegalStateException.class,
                () -> request.reject(28, DECISION_AT, "No longer needed")
        );
    }

    @Test
    void rejectionRequiresReasonAndRecordsManagerAndTimestamp() {
        AssetRequest request = pendingRequest();

        assertThrows(
                IllegalArgumentException.class,
                () -> request.reject(28, DECISION_AT, "  ")
        );
        assertEquals(AssetRequest.Status.PENDING, request.getStatus());
        assertNull(request.getDecisionManagerId());
        assertNull(request.getDecisionAt());

        request.reject(28, DECISION_AT, "  Not approved for this cycle  ");

        assertEquals(AssetRequest.Status.REJECTED, request.getStatus());
        assertEquals(28, request.getDecisionManagerId());
        assertEquals(DECISION_AT, request.getDecisionAt());
        assertEquals("Not approved for this cycle", request.getRejectionReason());
        assertThrows(
                IllegalStateException.class,
                () -> request.reject(28, DECISION_AT, "Repeated")
        );
        assertThrows(
                IllegalStateException.class,
                () -> request.approve(28, DECISION_AT)
        );
    }

    @Test
    void decisionsRequirePositiveManagerIdAndTimestamp() {
        assertThrows(
                IllegalArgumentException.class,
                () -> pendingRequest().approve(0, DECISION_AT)
        );
        assertThrows(
                IllegalArgumentException.class,
                () -> pendingRequest().approve(28, null)
        );
    }

    private static AssetRequest pendingRequest() {
        return AssetRequest.create(
                1L,
                41L,
                17,
                REQUEST_DATE,
                "Business need",
                REQUEST_DATE.plusDays(1)
        );
    }
}
