package com.iams.domain.model;

import java.time.LocalDate;
import java.time.Clock;
import java.time.temporal.ChronoUnit;
import java.util.Objects;

public class Warranty {

    public enum ExpiryStatus {
        EXPIRED,
        EXPIRING_SOON,
        ACTIVE
    }

    private int warrantyId;
    private Long assetId;
    private LocalDate expiryDate;
    private final Clock clock;

    public Warranty(int warrantyId, Long assetId, LocalDate expiryDate) {
        this(warrantyId, assetId, expiryDate, Clock.systemDefaultZone());
    }

    public Warranty(
            int warrantyId,
            Long assetId,
            LocalDate expiryDate,
            Clock clock) {
        this.warrantyId = warrantyId;
        this.assetId = Objects.requireNonNull(
                assetId,
                "Asset ID cannot be null"
        );
        if (assetId <= 0) {
            throw new IllegalArgumentException("Asset ID must be positive");
        }
        if (warrantyId < 0) {
            throw new IllegalArgumentException(
                    "Warranty ID cannot be negative"
            );
        }
        this.expiryDate = Objects.requireNonNull(
                expiryDate,
                "Expiry date cannot be null"
        );
        this.clock = Objects.requireNonNull(
                clock,
                "Clock cannot be null"
        );
    }

    public int getWarrantyId() {
        return warrantyId;
    }

    public Long getAssetId() {
        return assetId;
    }

    public LocalDate getExpiryDate() {
        return expiryDate;
    }

    public long getDaysUntilExpiry() {
        return ChronoUnit.DAYS.between(LocalDate.now(clock), expiryDate);
    }

    public boolean isExpired() {
        return expiryDate.isBefore(LocalDate.now(clock));
    }

    public boolean isExpiringSoon() {
        long daysRemaining = getDaysUntilExpiry();
        return daysRemaining >= 0 && daysRemaining <= 30;
    }

    public ExpiryStatus getExpiryStatus() {
        if (isExpired()) {
            return ExpiryStatus.EXPIRED;
        }
        if (isExpiringSoon()) {
            return ExpiryStatus.EXPIRING_SOON;
        }
        return ExpiryStatus.ACTIVE;
    }
}
