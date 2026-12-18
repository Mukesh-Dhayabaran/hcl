
package com.iams.domain.model;

import java.util.Locale;
import java.util.Set;

public class Asset {

    public static final String STATUS_AVAILABLE = "AVAILABLE";
    public static final String STATUS_ASSIGNED = "ASSIGNED";
    public static final String STATUS_MAINTENANCE = "MAINTENANCE";
    public static final String STATUS_DISPOSED = "DISPOSED";

    private static final Set<String> ALLOWED_STATUSES = Set.of(
            STATUS_AVAILABLE,
            STATUS_ASSIGNED,
            STATUS_MAINTENANCE,
            STATUS_DISPOSED
    );

    private Long id;
    private String assetTag;
    private String assetName;
    private String category;
    private String status;

    public Asset(Long assetId, String assetTag, String assetName,
                 String category, String status) {
        this.id = assetId;
        this.assetTag = assetTag;
        this.assetName = assetName;
        this.category = category;
        this.status = normalizeStatus(status);
    }

    public Asset(int assetId, String assetTag, String assetName,
                 String category, String status) {
        this((long) assetId, assetTag, assetName, category, status);
    }

    public Asset(String assetTag, String assetName, String category,
                 String status) {
        this(null, assetTag, assetName, category, status);
    }

    public Long getId() {
        return id;
    }

    public Long getAssetId() {
        return id;
    }

    public void assignId(long assetId) {
        if (assetId <= 0) {
            throw new IllegalArgumentException("Asset ID must be positive");
        }
        if (id != null) {
            throw new IllegalStateException("Asset ID has already been assigned");
        }
        id = assetId;
    }

    public String getAssetTag() {
        return assetTag;
    }

    public String getAssetName() {
        return assetName;
    }

    public String getCategory() {
        return category;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = normalizeStatus(status);
    }

    private static String normalizeStatus(String status) {
        if (status == null) {
            throw new IllegalArgumentException("Asset status cannot be null");
        }

        String normalized = status.toUpperCase(Locale.ROOT);
        if (!ALLOWED_STATUSES.contains(normalized)) {
            throw new IllegalArgumentException(
                    "Unsupported asset status: " + status
            );
        }
        return normalized;
    }
}
