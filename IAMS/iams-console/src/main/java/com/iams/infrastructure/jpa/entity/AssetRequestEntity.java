package com.iams.infrastructure.jpa.entity;

import com.iams.domain.model.AssetRequest;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.Transient;
import org.springframework.data.domain.Persistable;

import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "asset_request")
public class AssetRequestEntity implements Persistable<Long> {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "request_id", nullable = false)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "asset_id", nullable = false)
    private AssetEntity asset;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "employee_id", nullable = false,
            columnDefinition = "BIGINT UNSIGNED")
    private AppUserEntity employee;

    @Column(name = "request_date", nullable = false)
    private LocalDate requestDate;

    @Column(name = "justification", length = 2000)
    private String justification;

    @Column(name = "required_by_date")
    private LocalDate requiredByDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private AssetRequest.Status status;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "decision_manager_id",
            columnDefinition = "BIGINT UNSIGNED")
    private AppUserEntity decisionManager;

    @Column(name = "decision_at")
    private Instant decisionAt;

    @Column(name = "rejection_reason", length = 1000)
    private String rejectionReason;

    @Transient
    private boolean newEntity = true;

    protected AssetRequestEntity() {
    }

    public AssetRequestEntity(
            Long id,
            AssetEntity asset,
            AppUserEntity employee,
            LocalDate requestDate,
            String justification,
            LocalDate requiredByDate,
            AssetRequest.Status status,
            AppUserEntity decisionManager,
            Instant decisionAt,
            String rejectionReason) {
        this.id = id;
        this.asset = asset;
        this.employee = employee;
        this.requestDate = requestDate;
        this.justification = justification;
        this.requiredByDate = requiredByDate;
        this.status = status;
        this.decisionManager = decisionManager;
        this.decisionAt = decisionAt;
        this.rejectionReason = rejectionReason;
    }

    @Override
    public Long getId() {
        return id;
    }

    @Override
    public boolean isNew() {
        return newEntity;
    }

    public void markExisting() {
        newEntity = false;
    }

    @PostLoad
    @PostPersist
    private void markPersisted() {
        newEntity = false;
    }

    public AssetEntity getAsset() {
        return asset;
    }

    public AppUserEntity getEmployee() {
        return employee;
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

    public AssetRequest.Status getStatus() {
        return status;
    }

    public AppUserEntity getDecisionManager() {
        return decisionManager;
    }

    public Instant getDecisionAt() {
        return decisionAt;
    }

    public String getRejectionReason() {
        return rejectionReason;
    }
}
