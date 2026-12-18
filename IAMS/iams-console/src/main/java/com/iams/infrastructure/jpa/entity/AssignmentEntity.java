package com.iams.infrastructure.jpa.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.OneToOne;
import org.hibernate.annotations.Generated;
import org.hibernate.generator.EventType;

import java.time.LocalDate;

@Entity
@Table(name = "assignment")
public class AssignmentEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "assignment_id", nullable = false)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "asset_id", nullable = false)
    private AssetEntity asset;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "employee_id", nullable = false,
            columnDefinition = "BIGINT UNSIGNED")
    private AppUserEntity employee;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "request_id")
    private AssetRequestEntity assetRequest;

    @Column(name = "assignment_date", nullable = false)
    private LocalDate assignmentDate;

    @Column(name = "return_date")
    private LocalDate returnDate;

    @Generated(event = EventType.INSERT)
    @Column(name = "active_asset_id", insertable = false, updatable = false,
            columnDefinition = "BIGINT")
    private Long activeAssetId;

    protected AssignmentEntity() {
    }

    public AssignmentEntity(
            AssetEntity asset,
            AppUserEntity employee,
            LocalDate assignmentDate) {
        this(asset, employee, assignmentDate, null);
    }

    public AssignmentEntity(
            AssetEntity asset,
            AppUserEntity employee,
            LocalDate assignmentDate,
            AssetRequestEntity assetRequest) {
        this.asset = asset;
        this.employee = employee;
        this.assignmentDate = assignmentDate;
        this.assetRequest = assetRequest;
    }

    public Integer getId() {
        return id;
    }

    public AssetEntity getAsset() {
        return asset;
    }

    public AppUserEntity getEmployee() {
        return employee;
    }

    public AssetRequestEntity getAssetRequest() {
        return assetRequest;
    }

    public LocalDate getAssignmentDate() {
        return assignmentDate;
    }

    public LocalDate getReturnDate() {
        return returnDate;
    }
}
