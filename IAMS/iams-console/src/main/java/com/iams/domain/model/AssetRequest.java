package com.iams.domain.model;

import java.time.Instant;
import java.time.LocalDate;

public class AssetRequest {

    public enum Status {
        PENDING,
        APPROVED,
        REJECTED
    }

    private Long requestId;
    private final Long assetId;
    private final int employeeId;
    private final LocalDate requestDate;
    private final String justification;
    private final LocalDate requiredByDate;
    private Status status;
    private Integer decisionManagerId;
    private Instant decisionAt;
    private String rejectionReason;

    private AssetRequest(
            Long requestId,
            Long assetId,
            int employeeId,
            LocalDate requestDate,
            String justification,
            LocalDate requiredByDate,
            Status status,
            Integer decisionManagerId,
            Instant decisionAt,
            String rejectionReason) {
        this.requestId = requestId == null
                ? null
                : requirePositive(requestId, "Request ID");
        this.assetId = requirePositive(assetId, "Asset ID");
        if (employeeId <= 0) {
            throw new IllegalArgumentException("Employee ID must be positive");
        }
        this.employeeId = employeeId;
        this.requestDate = requireNonNull(requestDate, "Request date");
        this.justification = justification;
        this.requiredByDate = requiredByDate;
        this.status = requireNonNull(status, "Request status");
        this.decisionManagerId = decisionManagerId;
        this.decisionAt = decisionAt;
        this.rejectionReason = rejectionReason;
    }

    public static AssetRequest create(
            Long requestId,
            Long assetId,
            int employeeId,
            LocalDate requestDate,
            String justification,
            LocalDate requiredByDate) {
        String normalizedJustification = requireText(
                justification, "Business justification"
        );
        requireDateOrder(requestDate, requiredByDate);
        return new AssetRequest(
                requirePositive(requestId, "Request ID"),
                assetId,
                employeeId,
                requestDate,
                normalizedJustification,
                requiredByDate,
                Status.PENDING,
                null,
                null,
                null
        );
    }

    public static AssetRequest createPending(
            Long assetId,
            int employeeId,
            LocalDate requestDate,
            String justification,
            LocalDate requiredByDate) {
        String normalizedJustification = requireText(
                justification, "Business justification"
        );
        requireDateOrder(requestDate, requiredByDate);
        return new AssetRequest(
                null,
                assetId,
                employeeId,
                requestDate,
                normalizedJustification,
                requiredByDate,
                Status.PENDING,
                null,
                null,
                null
        );
    }

    public static AssetRequest restoreLegacy(
            Long requestId,
            Long assetId,
            int employeeId,
            LocalDate requestDate,
            String justification,
            LocalDate requiredByDate,
            Status status,
            Integer decisionManagerId,
            Instant decisionAt,
            String rejectionReason) {
        if (justification != null && !justification.isBlank()
                && requiredByDate != null) {
            requireDateOrder(requestDate, requiredByDate);
        }
        return new AssetRequest(
                requirePositive(requestId, "Request ID"),
                assetId,
                employeeId,
                requestDate,
                justification == null || justification.isBlank()
                        ? justification
                        : justification.trim(),
                requiredByDate,
                status,
                decisionManagerId,
                decisionAt,
                rejectionReason
        );
    }

    public static AssetRequest restoreLegacyWithoutId(
            Long assetId,
            int employeeId,
            LocalDate requestDate,
            String justification,
            LocalDate requiredByDate,
            Status status,
            Integer decisionManagerId,
            Instant decisionAt,
            String rejectionReason) {
        if (justification != null && !justification.isBlank()
                && requiredByDate != null) {
            requireDateOrder(requestDate, requiredByDate);
        }
        return new AssetRequest(
                null,
                assetId,
                employeeId,
                requestDate,
                justification == null || justification.isBlank()
                        ? justification
                        : justification.trim(),
                requiredByDate,
                status,
                decisionManagerId,
                decisionAt,
                rejectionReason
        );
    }

    public Long getRequestId() {
        return requestId;
    }

    public void assignRequestId(long requestId) {
        if (this.requestId != null) {
            throw new IllegalStateException(
                    "Request ID has already been assigned"
            );
        }
        this.requestId = requirePositive(requestId, "Request ID");
    }

    public Long getAssetId() {
        return assetId;
    }

    public int getEmployeeId() {
        return employeeId;
    }

    public LocalDate getRequestDate() {
        return requestDate;
    }

    public String getJustification() {
        return justification;
    }

    public LocalDate getRequiredByDate() {
        return requiredByDate;
    }

    public Status getStatus() {
        return status;
    }

    public Integer getDecisionManagerId() {
        return decisionManagerId;
    }

    public Instant getDecisionAt() {
        return decisionAt;
    }

    public String getRejectionReason() {
        return rejectionReason;
    }

    public void approve(int managerId, Instant decisionAt) {
        requirePending();
        applyDecision(managerId, decisionAt);
        status = Status.APPROVED;
    }

    public void reject(
            int managerId,
            Instant decisionAt,
            String rejectionReason) {
        requirePending();
        String normalizedReason = requireText(
                rejectionReason, "Rejection reason"
        );
        applyDecision(managerId, decisionAt);
        this.rejectionReason = normalizedReason;
        status = Status.REJECTED;
    }

    private void applyDecision(int managerId, Instant decisionAt) {
        if (managerId <= 0) {
            throw new IllegalArgumentException("Manager ID must be positive");
        }
        this.decisionAt = requireNonNull(decisionAt, "Decision timestamp");
        this.decisionManagerId = managerId;
    }

    private void requirePending() {
        if (status != Status.PENDING) {
            throw new IllegalStateException(
                    "Only pending requests can be decided."
            );
        }
    }

    private static void requireDateOrder(
            LocalDate requestDate, LocalDate requiredByDate) {
        requireNonNull(requestDate, "Request date");
        requireNonNull(requiredByDate, "Required-by date");
        if (requiredByDate.isBefore(requestDate)) {
            throw new IllegalArgumentException(
                    "Required-by date cannot precede request date"
            );
        }
    }

    private static String requireText(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " is required");
        }
        return value.trim();
    }

    private static Long requirePositive(Long value, String fieldName) {
        if (value == null || value <= 0) {
            throw new IllegalArgumentException(
                    fieldName + " must be positive"
            );
        }
        return value;
    }

    private static <T> T requireNonNull(T value, String fieldName) {
        if (value == null) {
            throw new IllegalArgumentException(fieldName + " is required");
        }
        return value;
    }
}
