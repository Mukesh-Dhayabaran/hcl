package com.iams.console;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Scanner;
import com.iams.diagnostic.AssetAvailabilityConsistencyDiagnostic;
import com.iams.infrastructure.inmemory.InMemoryAssetRequestRepository;
import com.iams.infrastructure.inmemory.InMemoryAssetRepository;
import com.iams.infrastructure.inmemory.InMemoryAssignmentRepository;
import com.iams.infrastructure.inmemory.InMemoryEmployeeRepository;
import com.iams.infrastructure.inmemory.InMemoryWorkflowCoordinator;
import com.iams.domain.model.Asset;
import com.iams.domain.model.AssetRequest;
import com.iams.domain.model.Assignment;
import com.iams.domain.model.DepreciationReport;
import com.iams.domain.model.Maintenance;
import com.iams.domain.model.SoftwareLicense;
import com.iams.domain.model.Warranty;
import com.iams.application.port.AssignmentRepository;
import com.iams.repository.CrudRepository;
import com.iams.repository.InMemoryRepository;
import com.iams.service.AssetRequestService;
import com.iams.service.AssignmentService;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AssetManagementMenuWorkflowTest {

    private final PrintStream originalOut = System.out;
    private final java.io.InputStream originalIn = System.in;

    @AfterEach
    void restoreStandardStreams() {
        System.setIn(originalIn);
        System.setOut(originalOut);
    }

    @Test
    void registersAssetAndRejectsEmptyAndCaseInsensitiveDuplicateTags() {
        String output = runMenu(
                "1\nAST-NEW\nDell Server\nServer\n"
                        + "1\nast-001\nAnother Laptop\nLaptop\n"
                        + "1\n\n\n\n"
                        + "0\n"
        );

        assertContains(output, "Asset registered successfully!");
        assertContains(output, "An asset with this tag already exists: ast-001");
        assertContains(output, "Asset tag, name, and category cannot be empty.");
    }

    @Test
    void menuUsesInjectedRepositoriesForWorkflowState() throws Exception {
        InMemoryAssetRepository assetRepository =
                new InMemoryAssetRepository();
        assetRepository.save(
                new Asset(1, "INJECTED-001", "Injected Laptop", "Laptop", "AVAILABLE")
        );
        InMemoryAssignmentRepository assignmentRepository =
                assignmentRepository();
        CrudRepository<AssetRequest, Long> requestRepository =
                new InMemoryRepository<>(AssetRequest::getRequestId);
        CrudRepository<Maintenance, Integer> maintenanceRepository =
                new InMemoryRepository<>(Maintenance::getMaintenanceId);
        CrudRepository<SoftwareLicense, Integer> licenseRepository =
                new InMemoryRepository<>(SoftwareLicense::getLicenseId);
        CrudRepository<Warranty, Integer> warrantyRepository =
                new InMemoryRepository<>(Warranty::getWarrantyId);
        CrudRepository<DepreciationReport, Long> depreciationRepository =
                new InMemoryRepository<>(DepreciationReport::getAssetId);
        InMemoryEmployeeRepository employees =
                new InMemoryEmployeeRepository();
        InMemoryWorkflowCoordinator coordinator =
                new InMemoryWorkflowCoordinator();
        AssignmentService assignmentService = new AssignmentService(
                assetRepository, employees, assignmentRepository, coordinator
        );
        ByteArrayOutputStream output = new ByteArrayOutputStream();

        AssetManagementMenu menu = new AssetManagementMenu(
                assetRepository,
                assignmentRepository,
                requestRepository,
                maintenanceRepository,
                licenseRepository,
                warrantyRepository,
                depreciationRepository,
                null,
                assignmentService
        );

        try (Scanner scanner = new Scanner(new ByteArrayInputStream(
                "1\nINJECTED-002\nInjected Monitor\nMonitor\n0\n"
                        .getBytes(StandardCharsets.UTF_8)
        ));
             PrintStream printStream = new PrintStream(
                     output, true, StandardCharsets.UTF_8
             )) {
            PrintStream originalOut = System.out;
            System.setOut(printStream);
            try {
                menu.run(scanner);
            } finally {
                System.setOut(originalOut);
            }
        }

        assertEquals(2, assetRepository.findAll().size());
        assertEquals("Injected Monitor", assetRepository.findById(2L)
                .orElseThrow().getAssetName());
        assertContains(output.toString(StandardCharsets.UTF_8), "Asset ID: 2");
    }

    @Test
    void hydratesActiveAndHistoricalAssignmentsAndContinuesTheirIdSequence() {
        InMemoryAssetRepository assets = assetRepository();
        Asset activeAsset = new Asset(
                1, "ACTIVE-001", "Active Laptop", "Laptop", "ASSIGNED"
        );
        Asset historicalAsset = new Asset(
                2, "HISTORY-001", "Historical Laptop", "Laptop", "AVAILABLE"
        );
        assets.save(activeAsset);
        assets.save(historicalAsset);

        InMemoryAssignmentRepository assignments =
                assignmentRepository();
        Assignment activeAssignment = new Assignment(
                8, 1L, 101, LocalDate.now(), null
        );
        Assignment historicalAssignment = new Assignment(
                4, 2L, 202, LocalDate.now().minusDays(2), LocalDate.now().minusDays(1)
        );
        assignments.save(historicalAssignment);
        assignments.save(activeAssignment);

        String output = runMenu(
                menu(assets, assignments),
                "4\n3\n"
                        + "3\n2\n1\n"
                        + "4\n1\n1\n"
                        + "3\n1\n2\n3\n"
                        + "0\n"
        );

        assertContains(output, "Assignment ID: 8");
        assertContains(output, "Asset returned successfully!");
        assertContains(output, "No active assignment found for this asset.");
        assertContains(output, "Asset assigned successfully!");
        assertContains(output, "Assignment ID: 9");
        assertEquals(LocalDate.now(), activeAssignment.getReturnDate());
        assertEquals("ASSIGNED", historicalAsset.getStatus());
        assertEquals(3, assignments.findAll().size());
        assertEquals(historicalAssignment, assignments.findById(4).orElseThrow());
        assertEquals(activeAssignment, assignments.findById(8).orElseThrow());
        assertEquals(9, assignments.findById(9).orElseThrow().getAssignmentId());
    }

    @Test
    void hydratesPendingRequestsAndInitializesRequestIdsAboveExistingMaximum() {
        InMemoryAssetRepository assets = assetRepository();
        assets.save(new Asset(1, "REQ-001", "Request Laptop", "Laptop", "AVAILABLE"));
        assets.save(new Asset(2, "REQ-002", "New Laptop", "Laptop", "AVAILABLE"));
        InMemoryAssetRequestRepository requests = requestRepository();
        AssetRequest pending = legacyRequest(
                5L, 1L, 101, AssetRequest.Status.PENDING
        );
        AssetRequest rejected = legacyRequest(
                9L, 2L, 202, AssetRequest.Status.REJECTED
        );
        requests.save(pending);
        requests.save(rejected);
        InMemoryAssignmentRepository assignments =
                assignmentRepository();

        String output = runMenu(
                menu(assets, assignments, requests),
                submitRequestInput(2L, 303)
                        + "11\n5\n1\n200\n"
                        + "11\n9\n"
                        + "0\n"
        );

        assertContains(output, "Request ID: 10");
        assertContains(output, "Request ID: 5");
        assertContains(output, "This request is no longer pending.");
        assertEquals(AssetRequest.Status.PENDING, pending.getStatus());
        assertEquals(AssetRequest.Status.APPROVED,
                requests.findById(5L).orElseThrow().getStatus());
        assertEquals(AssetRequest.Status.REJECTED, rejected.getStatus());
        assertEquals(3, requests.findAll().size());
        assertTrue(pending != requests.findById(5L).orElseThrow());
        assertEquals(rejected, requests.findById(9L).orElseThrow());
        assertEquals(10L, requests.findById(10L).orElseThrow().getRequestId());
        assertEquals(1, assignments.findAll().size());
        assertEquals(1, assignments.findAll().get(0).getAssignmentId());
    }

    @Test
    void serviceBackedConsoleLookupPreservesLegacyRequestDetails() {
        InMemoryAssetRepository assets = assetRepository();
        assets.save(new Asset(
                1L, "LEGACY-SERVICE-001", "Legacy Laptop", "Laptop", "AVAILABLE"
        ));
        InMemoryAssetRequestRepository requests =
                new InMemoryAssetRequestRepository();
        AssetRequest legacy = legacyRequest(
                5L, 1L, 101, AssetRequest.Status.PENDING
        );
        requests.save(legacy);
        InMemoryAssignmentRepository assignments = assignmentRepository();
        InMemoryEmployeeRepository employees =
                new InMemoryEmployeeRepository();
        InMemoryWorkflowCoordinator coordinator =
                new InMemoryWorkflowCoordinator();
        AssetRequestService requestService = new AssetRequestService(
                assets,
                requests,
                assignments,
                employees,
                Clock.fixed(
                        Instant.parse("2026-12-17T12:00:00Z"),
                        ZoneOffset.UTC
                ),
                coordinator
        );
        AssetManagementMenu menu = new AssetManagementMenu(
                assets,
                assignments,
                requests,
                maintenanceRepository(),
                licenseRepository(),
                warrantyRepository(),
                depreciationRepository(),
                requestService,
                new AssignmentService(
                        assets, employees, assignments, coordinator
                )
        );

        String output = runMenu(menu, "11\n5\n0\n0\n");

        assertContains(output, "Selected Request ID: 5");
        assertEquals(AssetRequest.Status.PENDING, legacy.getStatus());
        assertEquals(legacy, requests.findByRequestId(5L).orElseThrow());
        assertNull(legacy.getJustification());
        assertNull(legacy.getRequiredByDate());
        assertNull(legacy.getDecisionManagerId());
        assertNull(legacy.getDecisionAt());
    }

    @Test
    void consoleSubmissionIsVisibleThroughTheConfiguredRequestService() {
        InMemoryAssetRepository assets = assetRepository();
        assets.save(new Asset(
                1L, "SERVICE-SUBMIT-001", "Request Laptop", "Laptop", "AVAILABLE"
        ));
        InMemoryAssetRequestRepository requests =
                new InMemoryAssetRequestRepository();
        InMemoryAssignmentRepository assignments = assignmentRepository();
        InMemoryEmployeeRepository employees =
                new InMemoryEmployeeRepository();
        InMemoryWorkflowCoordinator coordinator =
                new InMemoryWorkflowCoordinator();
        AssetRequestService requestService = new AssetRequestService(
                assets,
                requests,
                assignments,
                employees,
                Clock.fixed(
                        Instant.parse("2026-12-17T12:00:00Z"),
                        ZoneOffset.UTC
                ),
                coordinator
        );
        AssetManagementMenu menu = new AssetManagementMenu(
                assets,
                assignments,
                requests,
                maintenanceRepository(),
                licenseRepository(),
                warrantyRepository(),
                depreciationRepository(),
                requestService,
                new AssignmentService(
                        assets, employees, assignments, coordinator
                )
        );

        String output = runMenu(
                menu,
                submitRequestInput(1L, 101) + "11\n1\n0\n0\n"
        );

        assertContains(output, "Asset request submitted successfully!");
        assertContains(output, "Selected Request ID: 1");
        AssetRequest submitted = requestService.findById(1L);
        assertEquals(AssetRequest.Status.PENDING, submitted.getStatus());
        assertEquals("Business need", submitted.getJustification());
        assertEquals(LocalDate.now().plusDays(1), submitted.getRequiredByDate());
    }

    @Test
    void consoleUsesApplicationDecisionServiceForApprovalAndRejection() {
        InMemoryAssetRepository assets = assetRepository();
        assets.save(new Asset(
                1L, "CONSOLE-DECISION-001", "Reject Laptop", "Laptop",
                Asset.STATUS_AVAILABLE
        ));
        assets.save(new Asset(
                2L, "CONSOLE-DECISION-002", "Approve Laptop", "Laptop",
                Asset.STATUS_AVAILABLE
        ));
        InMemoryAssetRequestRepository requests = requestRepository();
        InMemoryAssignmentRepository assignments = assignmentRepository();
        InMemoryEmployeeRepository employees =
                new InMemoryEmployeeRepository();
        InMemoryWorkflowCoordinator coordinator =
                new InMemoryWorkflowCoordinator();
        AssetRequestService requestService = new AssetRequestService(
                assets,
                requests,
                assignments,
                employees,
                Clock.systemDefaultZone(),
                coordinator
        );
        AssetManagementMenu menu = new AssetManagementMenu(
                assets,
                assignments,
                requests,
                maintenanceRepository(),
                licenseRepository(),
                warrantyRepository(),
                depreciationRepository(),
                requestService,
                new AssignmentService(
                        assets, employees, assignments, coordinator
                )
        );

        String output = runMenu(
                menu,
                submitRequestInput(1L, 1)
                        + "11\n1\n2\n200\nNot required\n"
                        + submitRequestInput(2L, 1)
                        + "11\n2\n1\n200\n0\n"
        );

        assertContains(output, "Request rejected successfully.");
        assertContains(output, "Request approved successfully!");
        assertEquals(AssetRequest.Status.REJECTED,
                requestService.findById(1L).getStatus());
        assertEquals("Not required",
                requestService.findById(1L).getRejectionReason());
        AssetRequest approved = requestService.findById(2L);
        assertEquals(AssetRequest.Status.APPROVED, approved.getStatus());
        Assignment linkedAssignment = assignments.findAll().stream()
                .filter(assignment -> Long.valueOf(2L)
                        .equals(assignment.getAssetRequestId()))
                .findFirst()
                .orElseThrow();
        assertEquals(2L, linkedAssignment.getAssetId());
        assertEquals(Asset.STATUS_AVAILABLE,
                assets.findById(1L).orElseThrow().getStatus());
        assertEquals(Asset.STATUS_ASSIGNED,
                assets.findById(2L).orElseThrow().getStatus());
    }

    @Test
    void hydratesMaintenanceAndLicencesAndAllocatesAboveTheirExistingIds() {
        InMemoryAssetRepository assets = assetRepository();
        Asset maintenanceAsset = new Asset(
                1, "MAINT-001", "Maintenance Laptop", "Laptop", "MAINTENANCE"
        );
        Asset newMaintenanceAsset = new Asset(
                2, "MAINT-002", "Second Laptop", "Laptop", "AVAILABLE"
        );
        assets.save(maintenanceAsset);
        assets.save(newMaintenanceAsset);
        InMemoryRepository<Maintenance, Integer> maintenance =
                new InMemoryRepository<>(Maintenance::getMaintenanceId);
        Maintenance existingMaintenance = new Maintenance(
                7, 1L, "Existing repair", LocalDate.now(), "IN_PROGRESS"
        );
        maintenance.save(existingMaintenance);
        InMemoryRepository<SoftwareLicense, Integer> licenses =
                new InMemoryRepository<>(SoftwareLicense::getLicenseId);
        SoftwareLicense existingLicense =
                new SoftwareLicense(12, "Existing Suite", 3);
        existingLicense.allocateSeat();
        licenses.save(existingLicense);

        String output = runMenu(
                menu(assets, assignmentRepository(), requestRepository(),
                        maintenance, licenses),
                "10\n7\n"
                        + "5\n2\nSecond repair\n"
                        + "6\n3\n12\n"
                        + "6\n1\nNew Suite\n2\n"
                        + "0\n"
        );

        assertContains(output, "Maintenance completed successfully!");
        assertContains(output, "Maintenance ID: 8");
        assertContains(output, "Licence seat allocated successfully.");
        assertContains(output, "Licence ID: 13");
        assertEquals("COMPLETED", existingMaintenance.getStatus());
        assertEquals("AVAILABLE", maintenanceAsset.getStatus());
        assertEquals(2, maintenance.findAll().size());
        assertEquals(existingMaintenance, maintenance.findById(7).orElseThrow());
        assertEquals(8, maintenance.findById(8).orElseThrow().getMaintenanceId());
        assertEquals(2, existingLicense.getUsedSeats());
        assertEquals(2, licenses.findAll().size());
        assertEquals(existingLicense, licenses.findById(12).orElseThrow());
        assertEquals(13, licenses.findById(13).orElseThrow().getLicenseId());
    }

    @Test
    void hydratesWarrantiesAndDepreciationReports() {
        InMemoryAssetRepository assets = assetRepository();
        assets.save(new Asset(1, "W-001", "Warranty Laptop", "Laptop", "AVAILABLE"));
        assets.save(new Asset(2, "W-002", "Other Laptop", "Laptop", "AVAILABLE"));
        InMemoryRepository<Warranty, Integer> warranties =
                new InMemoryRepository<>(Warranty::getWarrantyId);
        Warranty existingWarranty =
                new Warranty(6, 1L, LocalDate.now().plusDays(60));
        warranties.save(existingWarranty);
        InMemoryRepository<DepreciationReport, Long> reports =
                new InMemoryRepository<>(DepreciationReport::getAssetId);
        DepreciationReport existingReport =
                new DepreciationReport(1L, 1000, 100, 5, 1);
        reports.save(existingReport);

        String expiryDate = LocalDate.now().plusDays(45).toString();
        String output = runMenu(
                menu(assets, assignmentRepository(), requestRepository(),
                        maintenanceRepository(), licenseRepository(), warranties, reports),
                "8\n1\n"
                        + "7\n1\n1\n"
                        + "7\n1\n2\n" + expiryDate + "\n"
                        + "7\n2\n"
                        + "0\n"
        );

        assertContains(output, "Current Book Value: 820.00");
        assertContains(output, "A warranty is already registered for this asset.");
        assertContains(output, "Warranty registered successfully.");
        assertContains(output, "Warranty ID: 7");
        assertContains(output, "Asset: Warranty Laptop");
        assertContains(output, "Asset: Other Laptop");
        assertEquals(existingReport, reports.findById(1L).orElseThrow());
        assertEquals(1, reports.findAll().size());
        assertEquals(2, warranties.findAll().size());
        assertEquals(existingWarranty, warranties.findById(6).orElseThrow());
        assertEquals(7, warranties.findById(7).orElseThrow().getWarrantyId());
    }

    @Test
    void emptyRepositoriesStartGeneratedIdsAtOne() {
        InMemoryAssetRepository assets = assetRepository();
        assets.save(new Asset(1, "EMPTY-001", "First Laptop", "Laptop", "AVAILABLE"));
        assets.save(new Asset(2, "EMPTY-002", "Second Laptop", "Laptop", "AVAILABLE"));
        InMemoryAssignmentRepository assignments =
                assignmentRepository();
        InMemoryAssetRequestRepository requests = requestRepository();
        InMemoryRepository<Maintenance, Integer> maintenance =
                maintenanceRepository();
        InMemoryRepository<SoftwareLicense, Integer> licenses =
                licenseRepository();
        InMemoryRepository<Warranty, Integer> warranties =
                warrantyRepository();

        String output = runMenu(
                menu(assets, assignments, requests, maintenance, licenses,
                        warranties, depreciationRepository()),
                submitRequestInput(1L, 101)
                        + "11\n1\n1\n200\n"
                        + "3\n2\n1\n"
                        + "5\n1\nRoutine service\n"
                        + "10\n1\n"
                        + "6\n1\nEmpty Suite\n2\n"
                        + "7\n1\n2\n" + LocalDate.now().plusDays(40) + "\n"
                        + "0\n"
        );

        assertContains(output, "Request ID: 1");
        assertContains(output, "Assignment ID: 1");
        assertContains(output, "Maintenance ID: 1");
        assertContains(output, "Licence ID: 1");
        assertContains(output, "Warranty ID: 1");
        assertEquals(1L, requests.findAll().get(0).getRequestId());
        assertEquals(1, assignments.findAll().get(0).getAssignmentId());
        assertEquals(1, maintenance.findAll().get(0).getMaintenanceId());
        assertEquals(1, licenses.findAll().get(0).getLicenseId());
        assertEquals(1, warranties.findAll().get(0).getWarrantyId());
    }

    @Test
    void directAssignmentAndRequestApprovalShareAssignmentIdSequence() {
        String output = runMenu(
                "3\n1\n1\n1\n"
                        + submitRequestInput(2L, 202)
                        + "11\n1\n1\n200\n"
                        + "0\n"
        );

        assertContains(output, "Assignment ID: 1");
        assertContains(output, "Assignment ID: 2");
    }

    @Test
    void requestAndAssignmentWorkflowsSupportAssetIdsBeyondIntegerRange() {
        long assetId = (long) Integer.MAX_VALUE + 1;
        InMemoryAssetRepository assets = assetRepository();
        assets.save(new Asset(
                assetId, "LONG-ID-001", "Long ID Laptop", "Laptop", "AVAILABLE"
        ));
        InMemoryAssignmentRepository assignments =
                assignmentRepository();
        InMemoryAssetRequestRepository requests = requestRepository();

        String output = runMenu(
                menu(assets, assignments, requests),
                submitRequestInput(assetId, 701)
                        + "11\n1\n1\n200\n"
                        + "0\n"
        );

        assertContains(output, "Asset request submitted successfully!");
        assertContains(output, "Request approved successfully!");
        assertEquals(Long.valueOf(assetId), requests.findById(1L)
                .orElseThrow().getAssetId());
        assertEquals(Long.valueOf(assetId), assignments.findById(1)
                .orElseThrow().getAssetId());
    }

    @Test
    void largeAssetIdsWorkAcrossAssignmentMaintenanceWarrantyAndDepreciation() {
        long assetId = (long) Integer.MAX_VALUE + 1;
        InMemoryAssetRepository assets = assetRepository();
        Asset asset = new Asset(
                assetId, "LONG-WORKFLOW-001", "Long ID Laptop", "Laptop",
                "AVAILABLE"
        );
        assets.save(asset);
        InMemoryAssignmentRepository assignments =
                assignmentRepository();
        InMemoryRepository<Maintenance, Integer> maintenance =
                maintenanceRepository();
        InMemoryRepository<Warranty, Integer> warranties =
                warrantyRepository();
        InMemoryRepository<DepreciationReport, Long> depreciation =
                depreciationRepository();
        String expiryDate = LocalDate.now().plusDays(45).toString();

        String output = runMenu(
                menu(
                        assets,
                        assignments,
                        requestRepository(),
                        maintenance,
                        licenseRepository(),
                        warranties,
                        depreciation
                ),
                "3\n1\n" + assetId + "\n42\n"
                        + "4\n1\n" + assetId + "\n"
                        + "3\n2\n" + assetId + "\n"
                        + "5\n" + assetId + "\nLong-ID repair\n"
                        + "7\n1\n" + assetId + "\n" + expiryDate + "\n"
                        + "7\n1\n" + assetId + "\n"
                        + "7\n2\n"
                        + "8\n" + assetId + "\n50000\n5000\n5\n2\n"
                        + "8\n" + assetId + "\n"
                        + "0\n"
        );

        assertContains(output, "Asset assigned successfully!");
        assertContains(output, "Current Status: ASSIGNED");
        assertContains(output, "Asset returned successfully!");
        assertContains(output, "Maintenance recorded successfully!");
        assertContains(output, "Warranty registered successfully.");
        assertContains(output, "A warranty is already registered for this asset.");
        assertContains(output, "Asset: Long ID Laptop");
        assertContains(output, "Asset ID: " + assetId);
        assertContains(output, "===== DEPRECIATION REPORT =====");
        assertContains(output, "Purchase Cost: 50000.00");

        Assignment assignment = assignments.findById(1).orElseThrow();
        assertEquals(Long.valueOf(assetId), assignment.getAssetId());
        assertEquals(LocalDate.now(), assignment.getReturnDate());
        assertEquals(Long.valueOf(assetId),
                maintenance.findById(1).orElseThrow().getAssetId());
        assertEquals(Long.valueOf(assetId),
                warranties.findById(1).orElseThrow().getAssetId());
        assertEquals(Long.valueOf(assetId),
                depreciation.findById(assetId).orElseThrow().getAssetId());
        assertEquals("MAINTENANCE", asset.getStatus());
    }

    @Test
    void identifierExhaustionDoesNotSaveInvalidRecords() {
        InMemoryAssetRepository assets = assetRepository();
        Asset firstAsset = new Asset(
                1, "MAX-001", "First Laptop", "Laptop", "AVAILABLE"
        );
        Asset secondAsset = new Asset(
                2, "MAX-002", "Second Laptop", "Laptop", "AVAILABLE"
        );
        assets.save(firstAsset);
        assets.save(secondAsset);

        InMemoryAssignmentRepository assignments =
                assignmentRepository();
        assignments.save(new Assignment(
                Integer.MAX_VALUE, 2L, 200, LocalDate.now().minusDays(1),
                LocalDate.now()
        ));
        String assignmentOutput = runMenu(
                menu(assets, assignments),
                "3\n1\n1\n1\n0\n"
        );
        assertContains(assignmentOutput, "No assignment IDs remain");
        assertEquals(1, assignments.findAll().size());
        assertEquals("AVAILABLE", firstAsset.getStatus());

        InMemoryAssetRequestRepository requests = requestRepository();
        requests.save(legacyRequest(
                Long.MAX_VALUE, 2L, 200,
                AssetRequest.Status.REJECTED
        ));
        String requestOutput = runMenu(
                menu(assets, assignmentRepository(), requests),
                submitRequestInput(1L, 101) + "0\n"
        );
        assertContains(requestOutput, "No asset request IDs remain");
        assertEquals(1, requests.findAll().size());

        InMemoryRepository<Maintenance, Integer> maintenance =
                maintenanceRepository();
        maintenance.save(new Maintenance(
                Integer.MAX_VALUE, 2L, "Old repair", LocalDate.now(), "COMPLETED"
        ));
        String maintenanceOutput = runMenu(
                menu(assets, assignmentRepository(), requestRepository(),
                        maintenance),
                "5\n1\nNew repair\n0\n"
        );
        assertContains(maintenanceOutput, "No maintenance IDs remain");
        assertEquals(1, maintenance.findAll().size());
        assertEquals("AVAILABLE", firstAsset.getStatus());

        InMemoryRepository<SoftwareLicense, Integer> licenses =
                licenseRepository();
        licenses.save(new SoftwareLicense(
                Integer.MAX_VALUE, "Existing Suite", 3
        ));
        String licenseOutput = runMenu(
                menu(assets, assignmentRepository(), requestRepository(),
                        maintenanceRepository(), licenses),
                "6\n1\nNew Suite\n2\n0\n"
        );
        assertContains(licenseOutput, "No software licence IDs remain");
        assertEquals(1, licenses.findAll().size());

        InMemoryRepository<Warranty, Integer> warranties =
                warrantyRepository();
        warranties.save(new Warranty(
                Integer.MAX_VALUE, 2L, LocalDate.now().plusDays(60)
        ));
        String warrantyOutput = runMenu(
                menu(assets, assignmentRepository(), requestRepository(),
                        maintenanceRepository(), licenseRepository(), warranties),
                "7\n1\n1\n" + LocalDate.now().plusDays(40) + "\n0\n"
        );
        assertContains(warrantyOutput, "No warranty IDs remain");
        assertEquals(1, warranties.findAll().size());

        InMemoryAssetRequestRepository approvalRequests =
                requestRepository();
        AssetRequest pending = legacyRequest(
                1L, 1L, 101, AssetRequest.Status.PENDING
        );
        approvalRequests.save(pending);
        InMemoryAssignmentRepository exhaustedAssignments =
                assignmentRepository();
        exhaustedAssignments.save(new Assignment(
                Integer.MAX_VALUE, 2L, 200, LocalDate.now().minusDays(1),
                LocalDate.now()
        ));
        String approvalOutput = runMenu(
                menu(assets, exhaustedAssignments, approvalRequests),
                "11\n1\n1\n200\n0\n"
        );
        assertContains(approvalOutput, "No assignment IDs remain");
        assertEquals(1, exhaustedAssignments.findAll().size());
        assertEquals(AssetRequest.Status.PENDING, pending.getStatus());
        assertEquals("AVAILABLE", firstAsset.getStatus());
    }

    @Test
    void createsRequestAndRejectsInvalidEmployeeAndUnavailableAsset() {
        String output = runMenu(
                submitRequestInput(1L, 101)
                        + "2\n999\n"
                        + "2\n2\n0\n"
                        + "3\n1\n1\n2\n"
                        + "2\n1\n303\n"
                        + "0\n"
        );

        assertContains(output, "Asset request submitted successfully!");
        assertContains(output, "Asset not found.");
        assertContains(output, "Employee ID must be greater than zero.");
        assertContains(output, "This asset is not available for requests.");
    }

    @Test
    void approvesRequestCreatesAssignmentAndChangesAssetStatus() {
        String output = runMenu(
                submitRequestInput(1L, 101)
                        + "11\n1\n1\n200\n"
                        + "4\n1\n1\n"
                        + "0\n"
        );

        assertContains(output, "Request approved successfully!");
        assertContains(output, "Request Status: APPROVED");
        assertContains(output, "Current Status: ASSIGNED");
        assertContains(output, "Assignment Status: ACTIVE");
    }

    @Test
    void doesNotApproveRequestWhenAssetAlreadyHasActiveAssignment() {
        InMemoryAssetRepository assets = assetRepository();
        Asset asset = new Asset(
                1, "REQUEST-ACTIVE-001", "Active Laptop", "Laptop", "AVAILABLE"
        );
        assets.save(asset);

        InMemoryAssignmentRepository assignments =
                assignmentRepository();
        Assignment existingAssignment = new Assignment(
                12, 1L, 202, LocalDate.now(), null
        );
        assignments.save(existingAssignment);

        InMemoryAssetRequestRepository requests = requestRepository();
        AssetRequest pendingRequest = legacyRequest(
                4L, 1L, 101, AssetRequest.Status.PENDING
        );
        requests.save(pendingRequest);

        String output = runMenu(
                menu(assets, assignments, requests),
                "11\n4\n1\n200\n0\n"
        );

        assertContains(
                output,
                "Requested asset already has an active assignment."
        );
        assertContains(output, "Request remains pending.");
        assertEquals(1, assignments.findAll().size());
        assertEquals(existingAssignment, assignments.findById(12).orElseThrow());
        assertEquals("AVAILABLE", asset.getStatus());
        assertEquals(AssetRequest.Status.PENDING, pendingRequest.getStatus());
        assertEquals(AssetRequest.Status.PENDING,
                requests.findById(4L).orElseThrow().getStatus());
    }

    @Test
    void rejectsRequestAndRemovesItFromPendingRequests() {
        String output = runMenu(
                submitRequestInput(1L, 101)
                        + "11\n1\n2\n200\nNot needed\n"
                        + "11\n"
                        + "0\n"
        );

        assertContains(output, "Request rejected successfully.");
        assertContains(output, "No pending requests to process.");
    }

    @Test
    void rejectsInvalidPendingRequestIdSafely() {
        String output = runMenu(
                submitRequestInput(1L, 101)
                        + "11\n999\n"
                        + "0\n"
        );

        assertContains(output, "Request not found.");
    }

    @Test
    void preventsAssigningAnAlreadyAssignedAsset() {
        String output = runMenu(
                "3\n1\n1\n1\n"
                        + "3\n1\n1\n"
                        + "0\n"
        );

        assertContains(output, "Asset assigned successfully!");
        assertContains(output, "Asset is not available for assignment.");
    }

    @Test
    void rejectsInvalidAssetAndEmployeeIdsForDirectAssignment() {
        String output = runMenu(
                "3\n1\n999\n"
                        + "3\n1\n1\n0\n"
                        + "3\n1\n1\n999\n"
                        + "0\n"
        );

        assertContains(output, "Asset not found.");
        assertContains(output, "Employee ID must be greater than zero.");
        assertContains(output, "Eligible employee not found: 999");
    }

    @Test
    void manualAssignmentUsesServiceAndLeavesStateUnchangedForUnknownEmployee() {
        InMemoryAssetRepository assets = assetRepository();
        Asset asset = new Asset(
                1L, "UNKNOWN-EMPLOYEE-001", "Laptop", "Laptop",
                Asset.STATUS_AVAILABLE
        );
        assets.save(asset);
        InMemoryAssignmentRepository assignments = assignmentRepository();

        String output = runMenu(
                menu(assets, assignments),
                "3\n1\n1\n999\n0\n"
        );

        assertContains(output, "Eligible employee not found: 999");
        assertTrue(assignments.findAll().isEmpty());
        assertEquals(Asset.STATUS_AVAILABLE,
                assets.findById(asset.getId()).orElseThrow().getStatus());
    }

    @Test
    void directAssignmentRequiresAvailableAssetStatus() {
        assertDirectAssignmentStatus("DISPOSED", false);
        assertDirectAssignmentStatus("MAINTENANCE", false);
        assertDirectAssignmentStatus("ASSIGNED", false);
        assertDirectAssignmentStatus("AVAILABLE", true);
    }

    @Test
    void returnsAssignedAssetAndRejectsRepeatedReturn() {
        InMemoryAssetRepository assets = assetRepository();
        Asset asset = new Asset(
                1L, "RETURN-001", "Return Laptop", "Laptop",
                Asset.STATUS_AVAILABLE
        );
        assets.save(asset);
        InMemoryAssignmentRepository assignments = assignmentRepository();

        String output = runMenu(
                menu(assets, assignments),
                "3\n1\n1\n1\n"
                        + "3\n2\n1\n"
                        + "4\n1\n1\n"
                        + "3\n2\n1\n"
                        + "0\n"
        );

        assertContains(output, "Asset returned successfully!");
        assertContains(output, "Current Status: AVAILABLE");
        assertContains(output, "This asset has no active assignment.");
        assertEquals(1, assignments.findAll().size());
        assertEquals(LocalDate.now(), assignments.findById(1)
                .orElseThrow().getReturnDate());
        assertEquals(Asset.STATUS_AVAILABLE,
                assets.findById(asset.getId()).orElseThrow().getStatus());
    }

    @Test
    void menuDisplaysAndRunsAssetAvailabilityDiagnostic() {
        String output = runMenu("12\n0\n");

        assertContains(output, "12. Diagnose Asset Availability Consistency");
        assertContains(output, "No asset availability inconsistencies found.");
    }

    @Test
    void menuReportsAssetAvailabilityDiagnosticFailure() {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        System.setOut(new PrintStream(output, true, StandardCharsets.UTF_8));

        AssetManagementMenu.displayAssetAvailabilityConsistencyDiagnostic(
                new AssetAvailabilityConsistencyDiagnostic(),
                List.of(new Asset(
                        1, "AST-001", "Dell Laptop", "Laptop", "AVAILABLE"
                ) {
                    @Override
                    public String getStatus() {
                        return null;
                    }
                }),
                List.<Assignment>of()
        );

        String diagnosticOutput = output.toString(StandardCharsets.UTF_8);
        assertContains(
                diagnosticOutput,
                "Asset availability diagnostic failed:"
        );
        assertContains(
                diagnosticOutput,
                "Asset status cannot be null for asset 1"
        );
        assertFalse(
                diagnosticOutput.contains(
                        "No asset availability inconsistencies found."
                )
        );
    }

    @Test
    void warrantyExpiryReportPreservesOrderStatusAndDaysAndOmitsUnlinkedAssets() {
        LocalDate today = LocalDate.of(2026, 12, 3);
        Clock clock = Clock.fixed(
                Instant.parse("2026-12-03T00:00:00Z"),
                ZoneOffset.UTC
        );
        List<Warranty> warranties = List.of(
                new Warranty(1, 2L, today.plusDays(40), clock),
                new Warranty(2, 99L, today.plusDays(5), clock),
                new Warranty(3, 1L, today.minusDays(2), clock),
                new Warranty(4, 3L, today.plusDays(10), clock)
        );
        Map<Long, Asset> assetsById = Map.of(
                1L, new Asset(1, "AST-001", "Dell Laptop", "Laptop", "Available"),
                2L, new Asset(2, "AST-002", "HP Monitor", "Monitor", "Available"),
                3L, new Asset(3, "AST-003", "Logitech Keyboard", "Peripheral", "Available")
        );

        String report = AssetManagementMenu.renderWarrantyExpiryReport(
                warranties, assetsById
        );

        String lineSeparator = System.lineSeparator();
        String expected = "\nAsset: HP Monitor" + lineSeparator
                + "Asset ID: 2" + lineSeparator
                + "Expiry Date: " + today.plusDays(40) + lineSeparator
                + "Status: ACTIVE" + lineSeparator
                + "Days remaining: 40" + lineSeparator
                + "\nAsset: Dell Laptop" + lineSeparator
                + "Asset ID: 1" + lineSeparator
                + "Expiry Date: " + today.minusDays(2) + lineSeparator
                + "Status: EXPIRED" + lineSeparator
                + "Expired 2 day(s) ago" + lineSeparator
                + "\nAsset: Logitech Keyboard" + lineSeparator
                + "Asset ID: 3" + lineSeparator
                + "Expiry Date: " + today.plusDays(10) + lineSeparator
                + "Status: EXPIRING SOON" + lineSeparator
                + "Days remaining: 10" + lineSeparator;

        assertEquals(expected, report);
    }

    @Test
    void menuDisplaysWarrantyExpiryReportInRegistrationOrder() {
        LocalDate today = LocalDate.now();
        String output = runMenu(
                "7\n1\n2\n" + today.plusDays(40) + "\n"
                        + "7\n1\n1\n" + today.minusDays(2) + "\n"
                        + "7\n1\n3\n" + today.plusDays(10) + "\n"
                        + "7\n2\n0\n"
                        + "0\n"
        );

        String report = output.substring(
                output.indexOf("--- Warranty Expiry Report ---")
        );
        assertTrue(report.indexOf("Asset: HP Monitor")
                < report.indexOf("Asset: Dell Laptop"));
        assertTrue(report.indexOf("Asset: Dell Laptop")
                < report.indexOf("Asset: Logitech Keyboard"));
        assertContains(report, "Status: ACTIVE");
        assertContains(report, "Status: EXPIRED");
        assertContains(report, "Status: EXPIRING SOON");
        assertContains(report, "Days remaining:");
        assertContains(report, "Expired ");
    }

    @Test
    void depreciationReportOutputRetainsLabelsAndValues() {
        String output = runMenu(
                "8\n1\n50000\n5000\n5\n2\n"
                        + "0\n"
        );

        assertContains(output, "===== DEPRECIATION REPORT =====");
        assertContains(output, "Asset Name: Dell Laptop");
        assertContains(output, "Asset Tag: AST-001");
        assertContains(output, "Method: Straight-Line Method");
        assertContains(output, "Purchase Cost: 50000.00");
        assertContains(output, "Residual Value: 5000.00");
        assertContains(output, "Useful Life: 5 years");
        assertContains(output, "Elapsed Years: 2");
        assertContains(output, "Annual Depreciation: 9000.00");
        assertContains(output, "Accumulated Depreciation: 18000.00");
        assertContains(output, "Current Book Value: 32000.00");

        String expectedReport = String.join(
                System.lineSeparator(),
                "Asset Name: Dell Laptop",
                "Asset Tag: AST-001",
                "Method: Straight-Line Method",
                "Purchase Cost: 50000.00",
                "Residual Value: 5000.00",
                "Useful Life: 5 years",
                "Elapsed Years: 2",
                "Annual Depreciation: 9000.00",
                "Accumulated Depreciation: 18000.00",
                "Current Book Value: 32000.00"
        );
        String renderedReport = AssetManagementMenu.renderDepreciationReport(
                new Asset(1, "AST-001", "Dell Laptop", "Laptop", "AVAILABLE"),
                new DepreciationReport(1L, 50_000, 5_000, 5, 2)
        );
        assertEquals(expectedReport, renderedReport);
        assertFalse(renderedReport.endsWith(System.lineSeparator()));
        assertContains(output, expectedReport + System.lineSeparator());
    }

    private void assertDirectAssignmentStatus(
            String initialStatus,
            boolean shouldAssign
    ) {
        InMemoryAssetRepository assetRepository =
                new InMemoryAssetRepository();
        Asset asset = new Asset(
                1, "ASSIGNMENT-001", "Assignment Laptop", "Laptop", initialStatus
        );
        assetRepository.save(asset);
        InMemoryAssignmentRepository assignmentRepository =
                new InMemoryAssignmentRepository();
        AssignmentService assignmentService = new AssignmentService(
                assetRepository,
                new InMemoryEmployeeRepository(),
                assignmentRepository,
                new InMemoryWorkflowCoordinator()
        );
        AssetManagementMenu menu = new AssetManagementMenu(
                assetRepository,
                assignmentRepository,
                new InMemoryRepository<>(AssetRequest::getRequestId),
                new InMemoryRepository<>(Maintenance::getMaintenanceId),
                new InMemoryRepository<>(SoftwareLicense::getLicenseId),
                new InMemoryRepository<>(Warranty::getWarrantyId),
                new InMemoryRepository<>(DepreciationReport::getAssetId),
                null,
                assignmentService
        );
        ByteArrayOutputStream output = new ByteArrayOutputStream();

        String input = shouldAssign
                ? "3\n1\n1\n1\n0\n"
                : "3\n1\n1\n0\n";
        try (Scanner scanner = new Scanner(new ByteArrayInputStream(
                input.getBytes(StandardCharsets.UTF_8)
        ));
             PrintStream printStream = new PrintStream(
                     output, true, StandardCharsets.UTF_8
             )) {
            PrintStream previousOut = System.out;
            System.setOut(printStream);
            try {
                menu.run(scanner);
            } finally {
                System.setOut(previousOut);
            }
        }

        String actualOutput = output.toString(StandardCharsets.UTF_8);
        assertContains(actualOutput, "Exiting IT Asset Management System. Goodbye!");
        if (shouldAssign) {
            assertEquals(1, assignmentRepository.findAll().size());
            assertEquals("ASSIGNED", asset.getStatus());
            assertContains(actualOutput, "Asset assigned successfully!");
        } else {
            assertTrue(assignmentRepository.findAll().isEmpty());
            assertEquals(initialStatus, asset.getStatus());
            assertContains(
                    actualOutput,
                    "MAINTENANCE".equals(initialStatus)
                            ? "Asset is under maintenance."
                            : "Asset is not available for assignment."
            );
        }
    }

    private String runMenu(String input) {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        System.setIn(new ByteArrayInputStream(
                input.getBytes(StandardCharsets.UTF_8)
        ));
        System.setOut(new PrintStream(output, true, StandardCharsets.UTF_8));

        AssetManagementMenu.main(new String[0]);

        return output.toString(StandardCharsets.UTF_8);
    }

    private String runMenu(AssetManagementMenu menu, String input) {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        try (Scanner scanner = new Scanner(new ByteArrayInputStream(
                input.getBytes(StandardCharsets.UTF_8)
        ));
             PrintStream printStream = new PrintStream(
                     output, true, StandardCharsets.UTF_8
             )) {
            PrintStream previousOut = System.out;
            System.setOut(printStream);
            try {
                menu.run(scanner);
            } finally {
                System.setOut(previousOut);
            }
        }
        return output.toString(StandardCharsets.UTF_8);
    }

    private static AssetManagementMenu menu(
            InMemoryAssetRepository assets,
            CrudRepository<Assignment, Integer> assignments) {
        return menu(assets, assignments, requestRepository(),
                maintenanceRepository(), licenseRepository(),
                warrantyRepository(), depreciationRepository());
    }

    private static AssetManagementMenu menu(
            InMemoryAssetRepository assets,
            CrudRepository<Assignment, Integer> assignments,
            CrudRepository<AssetRequest, Long> requests) {
        return menu(assets, assignments, requests, maintenanceRepository(),
                licenseRepository(), warrantyRepository(),
                depreciationRepository());
    }

    private static AssetManagementMenu menu(
            InMemoryAssetRepository assets,
            CrudRepository<Assignment, Integer> assignments,
            CrudRepository<AssetRequest, Long> requests,
            CrudRepository<Maintenance, Integer> maintenance) {
        return menu(assets, assignments, requests, maintenance,
                licenseRepository(), warrantyRepository(),
                depreciationRepository());
    }

    private static AssetManagementMenu menu(
            InMemoryAssetRepository assets,
            CrudRepository<Assignment, Integer> assignments,
            CrudRepository<AssetRequest, Long> requests,
            CrudRepository<Maintenance, Integer> maintenance,
            CrudRepository<SoftwareLicense, Integer> licenses) {
        return menu(assets, assignments, requests, maintenance, licenses,
                warrantyRepository(), depreciationRepository());
    }

    private static AssetManagementMenu menu(
            InMemoryAssetRepository assets,
            CrudRepository<Assignment, Integer> assignments,
            CrudRepository<AssetRequest, Long> requests,
            CrudRepository<Maintenance, Integer> maintenance,
            CrudRepository<SoftwareLicense, Integer> licenses,
            CrudRepository<Warranty, Integer> warranties) {
        return menu(assets, assignments, requests, maintenance, licenses,
                warranties, depreciationRepository());
    }

    private static AssetManagementMenu menu(
            InMemoryAssetRepository assets,
            CrudRepository<Assignment, Integer> assignments,
            CrudRepository<AssetRequest, Long> requests,
            CrudRepository<Maintenance, Integer> maintenance,
            CrudRepository<SoftwareLicense, Integer> licenses,
            CrudRepository<Warranty, Integer> warranties,
            CrudRepository<DepreciationReport, Long> depreciation) {
        InMemoryEmployeeRepository employees =
                new InMemoryEmployeeRepository();
        InMemoryWorkflowCoordinator coordinator =
                new InMemoryWorkflowCoordinator();
        if (!(assignments instanceof AssignmentRepository assignmentPort)) {
            throw new IllegalArgumentException(
                    "Menu tests require an assignment repository port."
            );
        }
        AssignmentService assignmentService = new AssignmentService(
                assets, employees, assignmentPort, coordinator
        );
        AssetRequestService decisionService = null;
        if (assignments instanceof InMemoryAssignmentRepository inMemoryAssignmentPort
                && requests instanceof InMemoryAssetRequestRepository requestPort) {
            decisionService = new AssetRequestService(
                    assets,
                    requestPort,
                    inMemoryAssignmentPort,
                    employees,
                    Clock.systemDefaultZone(),
                    coordinator
            );
        }
        return new AssetManagementMenu(
                assets, assignments, requests, maintenance, licenses,
                warranties, depreciation, decisionService, assignmentService
        );
    }

    private static InMemoryAssetRepository assetRepository() {
        return new InMemoryAssetRepository();
    }

    private static InMemoryAssignmentRepository assignmentRepository() {
        return new InMemoryAssignmentRepository();
    }

    private static InMemoryAssetRequestRepository requestRepository() {
        return new InMemoryAssetRequestRepository();
    }

    private static AssetRequest legacyRequest(
            Long requestId,
            Long assetId,
            int employeeId,
            AssetRequest.Status status) {
        return AssetRequest.restoreLegacy(
                requestId,
                assetId,
                employeeId,
                LocalDate.now(),
                null,
                null,
                status,
                null,
                null,
                null
        );
    }

    private static String submitRequestInput(long assetId, int employeeId) {
        return "2\n" + assetId + "\n" + employeeId
                + "\nBusiness need\n"
                + LocalDate.now().plusDays(1) + "\n";
    }

    private static InMemoryRepository<Maintenance, Integer> maintenanceRepository() {
        return new InMemoryRepository<>(Maintenance::getMaintenanceId);
    }

    private static InMemoryRepository<SoftwareLicense, Integer> licenseRepository() {
        return new InMemoryRepository<>(SoftwareLicense::getLicenseId);
    }

    private static InMemoryRepository<Warranty, Integer> warrantyRepository() {
        return new InMemoryRepository<>(Warranty::getWarrantyId);
    }

    private static InMemoryRepository<DepreciationReport, Long> depreciationRepository() {
        return new InMemoryRepository<>(DepreciationReport::getAssetId);
    }

    private static void assertContains(String output, String expected) {
        assertTrue(
                output.contains(expected),
                () -> "Expected output to contain: " + expected
                        + "\nActual output:\n" + output
        );
    }
}
