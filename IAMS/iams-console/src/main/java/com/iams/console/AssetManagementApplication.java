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
import com.iams.application.port.WorkflowCoordinator;
import com.iams.infrastructure.csv.AssetCsvLoader;
import com.iams.infrastructure.inmemory.InMemoryAssetRequestRepository;
import com.iams.infrastructure.inmemory.InMemoryAssetRepository;
import com.iams.infrastructure.inmemory.InMemoryAssignmentRepository;
import com.iams.infrastructure.inmemory.InMemoryEmployeeRepository;
import com.iams.infrastructure.inmemory.InMemoryWorkflowCoordinator;
import com.iams.service.AssetRequestService;
import com.iams.service.AssignmentService;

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

        InMemoryAssignmentRepository assignmentRepository =
                new InMemoryAssignmentRepository();

        InMemoryAssetRequestRepository requestRepository =
                new InMemoryAssetRequestRepository();
        InMemoryEmployeeRepository employeeRepository =
                new InMemoryEmployeeRepository();
        WorkflowCoordinator workflowCoordinator =
                new InMemoryWorkflowCoordinator();

        CrudRepository<Maintenance, Integer> maintenanceRepository =
                new InMemoryRepository<>(Maintenance::getMaintenanceId);

        CrudRepository<SoftwareLicense, Integer> licenseRepository =
                new InMemoryRepository<>(SoftwareLicense::getLicenseId);

        CrudRepository<Warranty, Integer> warrantyRepository =
                new InMemoryRepository<>(Warranty::getWarrantyId);

        CrudRepository<DepreciationReport, Long> depreciationRepository =
                new InMemoryRepository<>(DepreciationReport::getAssetId);

        AssetRequestService assetRequestService = new AssetRequestService(
                assetRepository,
                requestRepository,
                assignmentRepository,
                employeeRepository,
                java.time.Clock.systemDefaultZone(),
                workflowCoordinator
        );
        AssignmentService assignmentService = new AssignmentService(
                assetRepository,
                employeeRepository,
                assignmentRepository,
                workflowCoordinator
        );

        AssetManagementMenu menu = new AssetManagementMenu(
                assetRepository,
                assignmentRepository,
                requestRepository,
                maintenanceRepository,
                licenseRepository,
                warrantyRepository,
                depreciationRepository,
                assetRequestService,
                assignmentService
        );
        menu.run(scanner);
    }
}
