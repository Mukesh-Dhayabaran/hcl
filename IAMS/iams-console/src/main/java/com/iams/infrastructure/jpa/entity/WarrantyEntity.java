package com.iams.infrastructure.jpa.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

import java.time.LocalDate;

@Entity
@Table(name = "warranty")
public class WarrantyEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "warranty_id", nullable = false)
    private Integer id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "asset_id",
            nullable = false,
            unique = true,
            columnDefinition = "BIGINT"
    )
    private AssetEntity asset;

    @Column(name = "expiry_date", nullable = false)
    private LocalDate expiryDate;

    protected WarrantyEntity() {
    }

    public WarrantyEntity(AssetEntity asset, LocalDate expiryDate) {
        this.asset = asset;
        this.expiryDate = expiryDate;
    }

    public Integer getId() {
        return id;
    }

    public AssetEntity getAsset() {
        return asset;
    }

    public LocalDate getExpiryDate() {
        return expiryDate;
    }
}
