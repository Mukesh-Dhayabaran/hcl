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

import java.time.LocalDate;

@Entity
@Table(name = "maintenance")
public class MaintenanceEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "maintenance_id", nullable = false)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "asset_id", nullable = false, columnDefinition = "BIGINT")
    private AssetEntity asset;

    @Column(name = "description", nullable = false, length = 500)
    private String description;

    @Column(name = "maintenance_date", nullable = false)
    private LocalDate maintenanceDate;

    @Column(name = "status", nullable = false, length = 20)
    private String status;

    protected MaintenanceEntity() {
    }

    public MaintenanceEntity(
            AssetEntity asset,
            String description,
            LocalDate maintenanceDate,
            String status) {
        this.asset = asset;
        this.description = description;
        this.maintenanceDate = maintenanceDate;
        this.status = status;
    }

    public Integer getId() {
        return id;
    }

    public AssetEntity getAsset() {
        return asset;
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
}
