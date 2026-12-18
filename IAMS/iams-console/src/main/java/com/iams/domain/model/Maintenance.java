package com.iams.domain.model;

import java.time.LocalDate;
import java.util.Locale;
import java.util.Objects;

public class Maintenance {

    public static final String STATUS_IN_PROGRESS = "IN_PROGRESS";
    public static final String STATUS_COMPLETED = "COMPLETED";
    private static final int MAX_DESCRIPTION_CODE_POINTS = 500;

    private int maintenanceId;
    private Long assetId;
    private String description;
    private LocalDate maintenanceDate;
    private String status;

    public Maintenance(int maintenanceId, Long assetId,
                       String description, LocalDate maintenanceDate,
                       String status) {
        if (maintenanceId < 0) {
            throw new IllegalArgumentException(
                    "Maintenance ID cannot be negative"
            );
        }
        this.maintenanceId = maintenanceId;
        this.assetId = Objects.requireNonNull(assetId, "Asset ID cannot be null");
        if (assetId <= 0) {
            throw new IllegalArgumentException("Asset ID must be positive");
        }
        this.description = validateDescription(description);
        this.maintenanceDate = Objects.requireNonNull(
                maintenanceDate,
                "Maintenance date cannot be null"
        );
        this.status = normalizeStatus(status);
    }

    public int getMaintenanceId() {
        return maintenanceId;
    }

    public Long getAssetId() {
        return assetId;
    }

    public String getDescription() {
        return description;
    }

    public LocalDate getMaintenanceDate() {
        return maintenanceDate;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = normalizeStatus(status);
    }

    private static String validateDescription(String description) {
        if (description == null || description.isBlank()) {
            throw new IllegalArgumentException(
                    "Maintenance description cannot be blank"
            );
        }
        if (description.codePointCount(0, description.length())
                > MAX_DESCRIPTION_CODE_POINTS) {
            throw new IllegalArgumentException(
                    "Maintenance description cannot exceed 500 characters"
            );
        }
        return description;
    }

    private static String normalizeStatus(String status) {
        if (status == null) {
            throw new IllegalArgumentException(
                    "Maintenance status cannot be null"
            );
        }
        String normalized = status.toUpperCase(Locale.ROOT);
        if (!STATUS_IN_PROGRESS.equals(normalized)
                && !STATUS_COMPLETED.equals(normalized)) {
            throw new IllegalArgumentException(
                    "Unsupported maintenance status: " + status
            );
        }
        return normalized;
    }
}
