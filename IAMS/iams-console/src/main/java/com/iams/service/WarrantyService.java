package com.iams.service;

import com.iams.application.port.AssetRepository;
import com.iams.application.port.WarrantyRepository;
import com.iams.domain.model.Warranty;
import com.iams.exception.AssetNotFoundException;
import com.iams.exception.ValidationException;
import com.iams.exception.WarrantyConflictException;
import com.iams.exception.WarrantyNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class WarrantyService {

    private final AssetRepository assetRepository;
    private final WarrantyRepository warrantyRepository;

    public WarrantyService(
            AssetRepository assetRepository,
            WarrantyRepository warrantyRepository) {
        this.assetRepository = assetRepository;
        this.warrantyRepository = warrantyRepository;
    }

    @Transactional
    public Warranty registerWarranty(Long assetId, LocalDate expiryDate) {
        if (assetId == null || assetId <= 0) {
            throw new ValidationException("Asset ID must be positive.");
        }
        if (expiryDate == null) {
            throw new ValidationException("Warranty expiry date is required.");
        }
        assetRepository.findById(assetId)
                .orElseThrow(() -> new AssetNotFoundException(
                        "Asset not found: " + assetId
                ));
        if (warrantyRepository.findByAssetId(assetId).isPresent()) {
            throw new WarrantyConflictException(
                    "Asset already has a registered warranty."
            );
        }
        return warrantyRepository.create(new Warranty(
                0,
                assetId,
                expiryDate
        ));
    }

    @Transactional(readOnly = true)
    public Warranty getWarranty(int warrantyId) {
        return warrantyRepository.findById(warrantyId)
                .orElseThrow(() -> new WarrantyNotFoundException(
                        "Warranty not found: " + warrantyId
                ));
    }

    @Transactional(readOnly = true)
    public List<Warranty> listWarranties() {
        return warrantyRepository.findAll();
    }
}
