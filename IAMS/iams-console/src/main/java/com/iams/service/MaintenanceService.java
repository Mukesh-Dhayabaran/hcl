package com.iams.service;

import com.iams.application.port.AssetRepository;
import com.iams.application.port.MaintenanceRepository;
import com.iams.domain.model.Asset;
import com.iams.domain.model.Maintenance;
import com.iams.exception.AssetNotFoundException;
import com.iams.exception.MaintenanceConflictException;
import com.iams.exception.MaintenanceNotFoundException;
import com.iams.exception.ValidationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class MaintenanceService {

    private static final int MAX_DESCRIPTION_CODE_POINTS = 500;

    private final AssetRepository assetRepository;
    private final MaintenanceRepository maintenanceRepository;

    public MaintenanceService(
            AssetRepository assetRepository,
            MaintenanceRepository maintenanceRepository) {
        this.assetRepository = assetRepository;
        this.maintenanceRepository = maintenanceRepository;
    }

    @Transactional
    public Maintenance recordMaintenance(Long assetId, String description) {
        validateRequest(assetId, description);
        Asset asset = assetRepository.findById(assetId)
                .orElseThrow(() -> new AssetNotFoundException(
                        "Asset not found: " + assetId
                ));
        if (!Asset.STATUS_AVAILABLE.equals(asset.getStatus())
                || !assetRepository.markForMaintenanceIfAvailable(assetId)) {
            throw new MaintenanceConflictException(
                    maintenanceUnavailableMessage(asset.getStatus())
            );
        }

        try {
            return maintenanceRepository.create(new Maintenance(
                    0,
                    assetId,
                    description.trim(),
                    LocalDate.now(),
                    Maintenance.STATUS_IN_PROGRESS
            ));
        } catch (RuntimeException failure) {
            assetRepository.makeAvailableIfInMaintenance(assetId);
            throw failure;
        }
    }

    @Transactional
    public Maintenance completeMaintenance(int maintenanceId) {
        Maintenance maintenance = maintenanceRepository.findById(maintenanceId)
                .orElseThrow(() -> new MaintenanceNotFoundException(
                        "Maintenance record not found: " + maintenanceId
                ));
        if (!Maintenance.STATUS_IN_PROGRESS.equals(maintenance.getStatus())) {
            throw new MaintenanceConflictException(
                    "Maintenance record has already been completed."
            );
        }

        Asset asset = assetRepository.findById(maintenance.getAssetId())
                .orElseThrow(() -> new AssetNotFoundException(
                        "Asset not found: " + maintenance.getAssetId()
                ));
        if (!Asset.STATUS_MAINTENANCE.equals(asset.getStatus())
                || !assetRepository.makeAvailableIfInMaintenance(
                        maintenance.getAssetId())) {
            throw new MaintenanceConflictException(
                    "Asset status is inconsistent. Maintenance cannot be completed."
            );
        }

        try {
            return maintenanceRepository.completeIfInProgress(maintenanceId)
                    .orElseThrow(() -> new MaintenanceConflictException(
                            "Maintenance record is no longer in progress."
                    ));
        } catch (RuntimeException failure) {
            assetRepository.markForMaintenanceIfAvailable(
                    maintenance.getAssetId()
            );
            throw failure;
        }
    }

    @Transactional(readOnly = true)
    public Maintenance getMaintenance(int maintenanceId) {
        return maintenanceRepository.findById(maintenanceId)
                .orElseThrow(() -> new MaintenanceNotFoundException(
                        "Maintenance record not found: " + maintenanceId
                ));
    }

    @Transactional(readOnly = true)
    public List<Maintenance> listMaintenance() {
        return maintenanceRepository.findAll();
    }

    private static void validateRequest(Long assetId, String description) {
        if (assetId == null || assetId <= 0) {
            throw new ValidationException("Asset ID must be positive.");
        }
        if (description == null || description.isBlank()) {
            throw new ValidationException(
                    "Maintenance description cannot be empty."
            );
        }
        if (description.codePointCount(0, description.length())
                > MAX_DESCRIPTION_CODE_POINTS) {
            throw new ValidationException(
                    "Maintenance description cannot exceed 500 characters."
            );
        }
    }

    private static String maintenanceUnavailableMessage(String status) {
        if (Asset.STATUS_ASSIGNED.equals(status)) {
            return "Return the asset before recording maintenance.";
        }
        if (Asset.STATUS_DISPOSED.equals(status)) {
            return "Disposed assets cannot undergo maintenance.";
        }
        if (Asset.STATUS_MAINTENANCE.equals(status)) {
            return "This asset is already under maintenance.";
        }
        return "Asset is no longer available for maintenance.";
    }
}
