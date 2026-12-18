package com.iams.console;

import java.io.IOException;
import java.util.Scanner;
import com.iams.domain.model.Asset;
import com.iams.domain.model.AssetRequest;
import com.iams.domain.model.Assignment;
import com.iams.domain.model.DepreciationReport;
import com.iams.domain.model.Maintenance;
import com.iams.domain.model.SoftwareLicense;
import com.iams.domain.model.Warranty;
import com.iams.repository.CrudRepository;
import com.iams.repository.InMemoryRepository;
import com.iams.infrastructure.csv.AssetCsvLoader;
import com.iams.infrastructure.inmemory.InMemoryAssetRequestRepository;
import com.iams.infrastructure.inmemory.InMemoryAssetRepository;
import com.iams.infrastructure.inmemory.InMemoryEmployeeRepository;
import com.iams.service.AssetRequestService;

public final class AssetManagementApplication {

    private AssetManagementApplication() {
    }

    public static void start() {
        Scanner scanner = new Scanner(System.in);

        InMemoryAssetRepository assetRepository =
                new InMemoryAssetRepository();

        try {
            new AssetCsvLoader().load(assetRepository);
        } catch (IOException e) {
            System.out.println("Failed to load seed assets: " + e.getMessage());
            scanner.close();
            return;
        }

        CrudRepository<Assignment, Integer> assignmentRepository =
                new InMemoryRepository<>(Assignment::getId);

        InMemoryAssetRequestRepository requestRepository =
                new InMemoryAssetRequestRepository();

        CrudRepository<Maintenance, Integer> maintenanceRepository =
                new InMemoryRepository<>(Maintenance::getMaintenanceId);

        CrudRepository<SoftwareLicense, Integer> licenseRepository =
                new InMemoryRepository<>(SoftwareLicense::getLicenseId);

        CrudRepository<Warranty, Integer> warrantyRepository =
                new InMemoryRepository<>(Warranty::getWarrantyId);

        CrudRepository<DepreciationReport, Long> depreciationRepository =
                new InMemoryRepository<>(DepreciationReport::getAssetId);

        AssetManagementMenu menu = new AssetManagementMenu(
                assetRepository,
                assignmentRepository,
                requestRepository,
                maintenanceRepository,
                licenseRepository,
                warrantyRepository,
                depreciationRepository,
                new AssetRequestService(
                        assetRepository,
                        requestRepository,
                        new InMemoryEmployeeRepository()
                )
        );
        menu.run(scanner);
    }
}
