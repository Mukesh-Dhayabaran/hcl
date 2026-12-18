package com.iams.service;

import com.iams.domain.model.Asset;
import com.iams.domain.model.Maintenance;
import com.iams.domain.model.Warranty;
import com.iams.exception.WarrantyConflictException;
import com.iams.infrastructure.inmemory.InMemoryAssetRepository;
import com.iams.infrastructure.inmemory.InMemoryMaintenanceRepository;
import com.iams.infrastructure.inmemory.InMemoryWarrantyRepository;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WarrantyMaintenanceServiceInMemoryTest {

    @Test
    void inMemoryAdaptersPersistWarrantyAndMaintenanceLifecycles() {
        InMemoryAssetRepository assets = new InMemoryAssetRepository();
        Asset asset = assets.create(new Asset(
                "LIFECYCLE-001",
                "Lifecycle test asset",
                "Laptop",
                Asset.STATUS_AVAILABLE
        ));
        InMemoryWarrantyRepository warranties =
                new InMemoryWarrantyRepository();
        InMemoryMaintenanceRepository maintenance =
                new InMemoryMaintenanceRepository();
        WarrantyService warrantyService = new WarrantyService(assets, warranties);
        MaintenanceService maintenanceService =
                new MaintenanceService(assets, maintenance);

        Warranty warranty = warrantyService.registerWarranty(
                asset.getId(),
                LocalDate.now().plusDays(60)
        );
        assertTrue(warranty.getWarrantyId() > 0);
        assertEquals(warranty.getWarrantyId(),
                warrantyService.getWarranty(warranty.getWarrantyId())
                        .getWarrantyId());
        assertThrows(
                WarrantyConflictException.class,
                () -> warrantyService.registerWarranty(
                        asset.getId(),
                        LocalDate.now().plusDays(90)
                )
        );

        Maintenance first = maintenanceService.recordMaintenance(
                asset.getId(),
                "Replace display cable"
        );
        assertEquals(Asset.STATUS_MAINTENANCE, asset.getStatus());
        assertEquals(Maintenance.STATUS_IN_PROGRESS, first.getStatus());
        assertEquals(Maintenance.STATUS_COMPLETED,
                maintenanceService.completeMaintenance(
                        first.getMaintenanceId()).getStatus());
        assertEquals(Asset.STATUS_AVAILABLE, asset.getStatus());

        Maintenance second = maintenanceService.recordMaintenance(
                asset.getId(),
                "Replace battery"
        );
        assertTrue(second.getMaintenanceId() > first.getMaintenanceId());
        assertEquals(2, maintenanceService.listMaintenance().size());
    }
}
