package com.iams.console;

import java.util.Scanner;
import java.util.List;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.ArrayDeque;
import java.util.Queue;
import java.util.Comparator;
import java.util.Objects;
import java.util.stream.Collectors;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import com.iams.domain.model.Asset;
import com.iams.domain.model.Assignment;
import com.iams.domain.model.AssetRequest;
import com.iams.domain.model.Maintenance;
import com.iams.domain.model.SoftwareLicense;
import com.iams.domain.model.Warranty;
import com.iams.domain.model.DepreciationReport;
import com.iams.exception.AssetRequestNotFoundException;
import com.iams.exception.AssetRequestConflictException;
import com.iams.exception.AssetNotFoundException;
import com.iams.exception.AssignmentConflictException;
import com.iams.repository.CrudRepository;
import com.iams.exception.ValidationException;
import com.iams.exception.DuplicateAssetException;
import com.iams.diagnostic.AssetAvailabilityConsistencyDiagnostic;
import com.iams.application.port.AssetRepository;
import com.iams.infrastructure.inmemory.InMemoryAssetCategoryRepository;
import com.iams.service.AssetRequestService;
import com.iams.service.AssignmentService;
import com.iams.service.AssetService;

public class AssetManagementMenu {

    private final AssetService assetService;
    private final AssetRequestService assetRequestService;
    private final AssignmentService assignmentService;
    private final CrudRepository<Assignment, Integer> assignmentRepository;
    private final CrudRepository<AssetRequest, Long> requestRepository;
    private final CrudRepository<Maintenance, Integer> maintenanceRepository;
    private final CrudRepository<SoftwareLicense, Integer> licenseRepository;
    private final CrudRepository<Warranty, Integer> warrantyRepository;
    private final CrudRepository<DepreciationReport, Long> depreciationRepository;
    private final List<Asset> assets;
    private final Map<Long, Asset> assetsById = new HashMap<>();
    private final List<Assignment> assignments = new ArrayList<>();
    private final Map<Long, Assignment> activeAssignmentsByAssetId = new HashMap<>();
    private final Queue<AssetRequest> pendingRequests = new ArrayDeque<>();
    private final Map<Long, AssetRequest> requestsById = new HashMap<>();
    private final List<Maintenance> maintenanceRecords = new ArrayList<>();
    private final Map<Integer, Maintenance> maintenanceById = new HashMap<>();
    private final List<SoftwareLicense> softwareLicenses = new ArrayList<>();
    private final Map<Integer, SoftwareLicense> licensesById = new HashMap<>();
    private final List<Warranty> warranties = new ArrayList<>();
    private final Map<Long, DepreciationReport> depreciationDetails = new HashMap<>();
    private long nextRequestId;
    private long nextMaintenanceId;
    private long nextLicenseId;
    private long nextWarrantyId;

    public AssetManagementMenu(
            AssetRepository assetRepository,
            CrudRepository<Assignment, Integer> assignmentRepository,
            CrudRepository<AssetRequest, Long> requestRepository,
            CrudRepository<Maintenance, Integer> maintenanceRepository,
            CrudRepository<SoftwareLicense, Integer> licenseRepository,
            CrudRepository<Warranty, Integer> warrantyRepository,
            CrudRepository<DepreciationReport, Long> depreciationRepository,
            AssetRequestService assetRequestService,
            AssignmentService assignmentService) {
        this.assetService = new AssetService(
                assetRepository,
                new InMemoryAssetCategoryRepository()
        );
        this.assetRequestService = assetRequestService;
        this.assignmentService = Objects.requireNonNull(
                assignmentService,
                "Assignment service cannot be null"
        );
        this.assignmentRepository = assignmentRepository;
        this.requestRepository = requestRepository;
        this.maintenanceRepository = maintenanceRepository;
        this.licenseRepository = licenseRepository;
        this.warrantyRepository = warrantyRepository;
        this.depreciationRepository = depreciationRepository;

        // Hydrated collections are startup snapshots; the console assumes one active writer.
        assets = new ArrayList<>(assetRepository.findAll());
        for (Asset asset : assets) {
            assetsById.put(asset.getId(), asset);
        }

        List<Assignment> existingAssignments = assignmentRepository.findAll();
        assignments.addAll(existingAssignments);
        for (Assignment assignment : existingAssignments) {
            if (assignment.getReturnDate() == null) {
                activeAssignmentsByAssetId.put(
                        assignment.getAssetId(), assignment
                );
            }

        }
        List<AssetRequest> existingRequests = requestRepository.findAll();
        for (AssetRequest request : existingRequests) {
            requestsById.put(request.getRequestId(), request);
            if (request.getStatus() == AssetRequest.Status.PENDING) {
                pendingRequests.offer(request);
            }
        }
        long highestRequestId = existingRequests.stream()
                .mapToLong(AssetRequest::getRequestId)
                .max()
                .orElse(0L);
        nextRequestId = highestRequestId == Long.MAX_VALUE
                ? 0L
                : Math.max(1L, highestRequestId + 1L);

        List<Maintenance> existingMaintenance = maintenanceRepository.findAll();
        maintenanceRecords.addAll(existingMaintenance);
        for (Maintenance maintenance : existingMaintenance) {
            maintenanceById.put(
                    maintenance.getMaintenanceId(), maintenance
            );
        }
        nextMaintenanceId = nextIdAfterHighest(
                existingMaintenance.stream()
                        .mapToLong(Maintenance::getMaintenanceId)
                        .max()
                        .orElse(0L)
        );

        List<SoftwareLicense> existingLicenses = licenseRepository.findAll();
        softwareLicenses.addAll(existingLicenses);
        for (SoftwareLicense license : existingLicenses) {
            licensesById.put(license.getLicenseId(), license);
        }
        nextLicenseId = nextIdAfterHighest(
                existingLicenses.stream()
                        .mapToLong(SoftwareLicense::getLicenseId)
                        .max()
                        .orElse(0L)
        );

        warranties.addAll(warrantyRepository.findAll());
        nextWarrantyId = nextIdAfterHighest(
                warranties.stream()
                        .mapToLong(Warranty::getWarrantyId)
                        .max()
                        .orElse(0L)
        );

        for (DepreciationReport report : depreciationRepository.findAll()) {
            depreciationDetails.put(report.getAssetId(), report);
        }
    }

    private static long nextIdAfterHighest(long highestExistingId) {
        return Math.max(1L, highestExistingId + 1L);
    }

    private static int checkedNextId(long nextId, String entityName) {
        if (nextId > Integer.MAX_VALUE) {
            throw new IllegalStateException(
                    "No " + entityName + " IDs remain in the supported integer range."
            );
        }
        return (int) nextId;
    }

    private static long checkedNextRequestId(long nextId) {
        if (nextId <= 0) {
            throw new IllegalStateException(
                    "No asset request IDs remain in the supported Long range."
            );
        }
        return nextId;
    }

    private AssetRequest findRequest(long requestId) {
        try {
            return assetRequestService.findById(requestId);
        } catch (AssetRequestNotFoundException notFound) {
            return null;
        }
    }

    private static Integer readDecisionManagerId(Scanner scanner) {
        System.out.println(
                "This console does not authenticate users; the manager ID "
                        + "is role-checked but does not prove caller identity."
        );
        System.out.print("Enter manager ID to record: ");
        try {
            int managerId = Integer.parseInt(scanner.nextLine().trim());
            if (managerId <= 0) {
                System.out.println("Manager ID must be greater than zero.");
                return null;
            }
            return managerId;
        } catch (NumberFormatException e) {
            System.out.println("Invalid Manager ID. Enter a number.");
            return null;
        }
    }

    public static void main(String[] args) {
        AssetManagementApplication.start();
    }

    void run(Scanner scanner) {
        int choice = 0;

        do {
            System.out.println("\n===== IT ASSET MANAGEMENT SYSTEM =====");
            System.out.println("1. Register an Asset");
            System.out.println("2. Request an Asset");
            System.out.println("3. Assign / Return an Asset");
            System.out.println("4. Check Asset Assignment");
            System.out.println("5. Record Asset Maintenance");
            System.out.println("6. Track Software Licences");
            System.out.println("7. Check Warranty Expiry");
            System.out.println("8. View Depreciation Report");
            System.out.println("9. View All Registered Assets");
            System.out.println("10. Complete Asset Maintenance");
            System.out.println("11. Process Pending Request");
            System.out.println("12. Diagnose Asset Availability Consistency");
            System.out.println("0. Exit");
            System.out.print("Enter your choice: ");

            String input = scanner.nextLine().trim();

            try {
                choice = Integer.parseInt(input);
            } catch (NumberFormatException e) {
                System.out.println("Invalid input! Please enter a number.");
                continue;
            }

            switch (choice) {

                case 1: {
                    System.out.println("\n--- Register an Asset ---");

                    System.out.print("Enter asset tag: ");
                    String assetTag = scanner.nextLine().trim();

                    System.out.print("Enter asset name: ");
                    String assetName = scanner.nextLine().trim();

                    System.out.print("Enter category: ");
                    String category = scanner.nextLine().trim();

                    try {
                        Asset asset = assetService.registerAsset(
                                assetTag,
                                assetName,
                                category
                        );
                        assets.add(asset);
                        assetsById.put(asset.getId(), asset);

                        System.out.println("Asset registered successfully!");
                        System.out.println("Asset ID: " + asset.getAssetId());
                        System.out.println("Asset Tag: " + asset.getAssetTag());
                        System.out.println("Asset Name: " + asset.getAssetName());
                        System.out.println("Category: " + asset.getCategory());
                        System.out.println("Status: " + asset.getStatus());

                    } catch (ValidationException | DuplicateAssetException e) {
                        System.out.println("Error: " + e.getMessage());
                    }

                    break;
                }



                case 2: {
                    System.out.println("\n--- Request an Asset ---");

                    boolean availableAssetFound = false;

                    for (Asset asset : assets) {
                        if ("AVAILABLE".equals(asset.getStatus())) {
                            System.out.println(
                                    "Asset ID: " + asset.getAssetId()
                                            + " | Tag: " + asset.getAssetTag()
                                            + " | Name: " + asset.getAssetName()
                                            + " | Category: " + asset.getCategory()
                            );
                            availableAssetFound = true;
                        }
                    }

                    if (!availableAssetFound) {
                        System.out.println("No assets are currently available.");
                        break;
                    }

                    System.out.print("Enter Asset ID to request: ");
                    String assetIdInput = scanner.nextLine().trim();

                    long requestedAssetId;

                    try {
                        requestedAssetId = Long.parseLong(assetIdInput);
                    } catch (NumberFormatException e) {
                        System.out.println("Invalid Asset ID. Enter a number.");
                        break;
                    }

                    Asset requestedAsset = assetsById.get(requestedAssetId);

                    if (requestedAsset == null) {
                        System.out.println("Asset not found.");
                        break;
                    }

                    if (!"AVAILABLE".equals(requestedAsset.getStatus())) {
                        System.out.println("This asset is not available for requests.");
                        break;
                    }

                    System.out.print("Enter Employee ID: ");
                    String employeeIdInput = scanner.nextLine().trim();

                    int employeeId;

                    try {
                        employeeId = Integer.parseInt(employeeIdInput);
                    } catch (NumberFormatException e) {
                        System.out.println("Invalid Employee ID. Enter a number.");
                        break;
                    }

                    if (employeeId <= 0) {
                        System.out.println("Employee ID must be greater than zero.");
                        break;
                    }

                    System.out.print("Enter business justification: ");
                    String justification = scanner.nextLine();

                    System.out.print("Enter required-by date (YYYY-MM-DD): ");
                    LocalDate requiredByDate;
                    try {
                        requiredByDate = LocalDate.parse(
                                scanner.nextLine().trim()
                        );
                    } catch (DateTimeParseException e) {
                        System.out.println(
                                "Invalid required-by date. Use YYYY-MM-DD."
                        );
                        break;
                    }

                    long requestId;
                    AssetRequest request;
                    try {
                        requestId = checkedNextRequestId(nextRequestId);
                        request = AssetRequest.create(
                                requestId,
                                requestedAssetId,
                                employeeId,
                                LocalDate.now(),
                                justification,
                                requiredByDate
                        );
                    } catch (IllegalArgumentException
                             | IllegalStateException e) {
                        System.out.println("Error: " + e.getMessage());
                        break;
                    }

                    requestRepository.save(request);
                    requestsById.put(request.getRequestId(), request);
                    pendingRequests.offer(request);
                    nextRequestId = requestId == Long.MAX_VALUE
                            ? 0L
                            : requestId + 1L;

                    System.out.println("Asset request submitted successfully!");
                    System.out.println("Request ID: " + request.getRequestId());
                    System.out.println("Asset: " + requestedAsset.getAssetName());
                    System.out.println("Employee ID: " + request.getEmployeeId());
                    System.out.println("Request Date: " + request.getRequestDate());
                    System.out.println("Request Status: " + request.getStatus());

                    break;
                }




                case 3: {
                    System.out.println("\n--- Asset Assignment / Return ---");
                    System.out.println("1. Assign Asset");
                    System.out.println("2. Return Asset");
                    System.out.println("0. Back to Main Menu");
                    System.out.print("Enter your choice: ");

                    String actionInput = scanner.nextLine().trim();

                    if (actionInput.equals("1")) {
                        System.out.print("Enter Asset ID: ");
                        String idInput = scanner.nextLine().trim();

                        long assetId;

                        try {
                            assetId = Long.parseLong(idInput);
                        } catch (NumberFormatException e) {
                            System.out.println("Invalid Asset ID. Enter a number.");
                            break;
                        }

                        Asset selectedAsset = assetsById.get(assetId);

                        if (selectedAsset == null) {
                            System.out.println("Asset not found.");
                            break;
                        }

                        if (activeAssignmentsByAssetId.containsKey(assetId)
                                || "ASSIGNED".equals(selectedAsset.getStatus())) {
                            System.out.println("Asset is not available for assignment.");
                            break;
                        }

                        if ("MAINTENANCE".equals(selectedAsset.getStatus())) {
                            System.out.println("Asset is under maintenance.");
                            break;
                        }

                        if (!"AVAILABLE".equals(selectedAsset.getStatus())) {
                            System.out.println("Asset is not available for assignment.");
                            break;
                        }

                        System.out.print("Enter Employee ID: ");
                        String employeeInput = scanner.nextLine().trim();

                        int employeeId;

                        try {
                            employeeId = Integer.parseInt(employeeInput);
                        } catch (NumberFormatException e) {
                            System.out.println("Invalid Employee ID. Enter a number.");
                            break;
                        }

                        if (employeeId <= 0) {
                            System.out.println("Employee ID must be greater than zero.");
                            break;
                        }


                        Assignment assignment;
                        try {
                            assignment = assignmentService.assignAsset(
                                    assetId,
                                    employeeId
                            );
                        } catch (AssetNotFoundException
                                 | AssignmentConflictException
                                 | ValidationException
                                 | IllegalStateException e) {
                            System.out.println("Error: " + e.getMessage());
                            break;
                        }

                        assignments.add(assignment);
                        activeAssignmentsByAssetId.put(assetId, assignment);
                        selectedAsset = refreshAssetSnapshot(assetId);


                        System.out.println("Asset assigned successfully!");
                        System.out.println("Assignment ID: " + assignment.getAssignmentId());
                        System.out.println("Asset: " + selectedAsset.getAssetName());
                        System.out.println("Employee ID: " + employeeId);
                        System.out.println("Assignment Date: " + assignment.getAssignmentDate());

                    } else if (actionInput.equals("2")) {
                        System.out.print("Enter Asset ID to return: ");
                        String idInput = scanner.nextLine().trim();

                        long assetId;

                        try {
                            assetId = Long.parseLong(idInput);
                        } catch (NumberFormatException e) {
                            System.out.println("Invalid Asset ID. Enter a number.");
                            break;
                        }

                        Asset selectedAsset = assetsById.get(assetId);

                        if (selectedAsset == null) {
                            System.out.println("Asset not found.");
                            break;
                        }

                        Assignment activeAssignment = activeAssignmentsByAssetId.get(assetId);

                        if (activeAssignment == null) {
                            System.out.println("This asset has no active assignment.");
                            break;
                        }

                        Assignment returnedAssignment;
                        try {
                            returnedAssignment = assignmentService.returnAsset(
                                    activeAssignment.getAssignmentId()
                            );
                        } catch (AssetNotFoundException
                                 | AssignmentConflictException
                                 | ValidationException
                                 | IllegalStateException e) {
                            System.out.println("Error: " + e.getMessage());
                            break;
                        }

                        replaceAssignmentSnapshot(returnedAssignment);
                        activeAssignmentsByAssetId.remove(assetId);
                        selectedAsset = refreshAssetSnapshot(assetId);

                        System.out.println("Asset returned successfully!");
                        System.out.println("Asset: " + selectedAsset.getAssetName());
                        System.out.println("Return Date: "
                                + returnedAssignment.getReturnDate());

                    } else if (actionInput.equals("0")) {
                        System.out.println("Returning to main menu.");
                    } else {
                        System.out.println("Invalid choice. Select 0, 1, or 2.");
                    }

                    break;
                }





                case 4: {
                    System.out.println("\n--- Check Asset Assignment ---");
                    System.out.println("1. Search by Asset ID");
                    System.out.println("2. Search by Employee ID");
                    System.out.println("3. Display All");
                    System.out.println("0. Back to Main Menu");
                    System.out.print("Enter your choice: ");

                    String searchChoice = scanner.nextLine().trim();

                    int option;

                    try {
                        option = Integer.parseInt(searchChoice);
                    } catch (NumberFormatException e) {
                        System.out.println("Invalid choice. Enter a number.");
                        break;
                    }

                    switch (option) {

                        case 1: {
                            System.out.print("Enter Asset ID: ");
                            String employeeIdInput  = scanner.nextLine().trim();

                            long assetId;

                            try {
                                assetId = Long.parseLong(employeeIdInput);
                            } catch (NumberFormatException e) {
                                System.out.println("Invalid Asset ID. Enter a number.");
                                break;
                            }

                            if (assetId <= 0) {
                                System.out.println("Asset ID must be greater than zero.");
                                break;
                            }

                            Asset asset = assetsById.get(assetId);

                            if (asset == null) {
                                System.out.println("Asset not found.");
                                break;
                            }

                            Assignment assignment =
                                    activeAssignmentsByAssetId.get(assetId);

                            System.out.println("\n--- Asset Details ---");
                            System.out.println("Asset ID: " + asset.getAssetId());
                            System.out.println("Asset Tag: " + asset.getAssetTag());
                            System.out.println("Asset Name: " + asset.getAssetName());
                            System.out.println("Category: " + asset.getCategory());
                            System.out.println("Current Status: " + asset.getStatus());

                            if (assignment == null) {
                                System.out.println("\nNo active assignment found for this asset.");
                            } else {
                                System.out.println("\n--- Current Assignment ---");
                                System.out.println("Assignment ID: "
                                        + assignment.getAssignmentId());
                                System.out.println("Employee ID: "
                                        + assignment.getEmployeeId());
                                System.out.println("Assignment Date: "
                                        + assignment.getAssignmentDate());
                                System.out.println("Assignment Status: ACTIVE");
                            }

                            break;
                        }

                        case 2: {
                            System.out.print("Enter Employee ID: ");
                            String assetIdInput  = scanner.nextLine().trim();

                            int employeeId;

                            try {
                                employeeId = Integer.parseInt(assetIdInput );
                            } catch (NumberFormatException e) {
                                System.out.println("Invalid Employee ID. Enter a number.");
                                break;
                            }

                            if (employeeId <= 0) {
                                System.out.println("Employee ID must be greater than zero.");
                                break;
                            }

                            boolean found = false;

                            System.out.println("\n--- Employee Assignment Details ---");
                            System.out.println("Employee ID: " + employeeId);

                            for (Assignment assignment :
                                    activeAssignmentsByAssetId.values()) {

                                if (assignment.getEmployeeId() == employeeId) {

                                    Asset asset = assetsById.get(assignment.getAssetId());

                                    if (asset == null) {
                                        continue;
                                    }

                                    System.out.println("\n-----------------------------");
                                    System.out.println("Assignment ID: "
                                            + assignment.getAssignmentId());
                                    System.out.println("Asset ID: " + asset.getAssetId());
                                    System.out.println("Asset Tag: " + asset.getAssetTag());
                                    System.out.println("Asset Name: " + asset.getAssetName());
                                    System.out.println("Category: " + asset.getCategory());
                                    System.out.println("Assignment Date: "
                                            + assignment.getAssignmentDate());
                                    System.out.println("Assignment Status: ACTIVE");

                                    found = true;
                                }
                            }

                            if (!found) {
                                System.out.println(
                                        "No active asset assignments found for this employee."
                                );
                            }

                            break;
                        }

                        case 3: {
                            if (activeAssignmentsByAssetId.isEmpty()) {
                                System.out.println("No active asset assignments found.");
                                break;
                            }

                            System.out.println("\n--- All Active Asset Assignments ---");

                            for (Assignment assignment :
                                    activeAssignmentsByAssetId.values()) {

                                Asset asset = assetsById.get(assignment.getAssetId());

                                if (asset == null) {
                                    continue;
                                }

                                System.out.println("\n-----------------------------");
                                System.out.println("Assignment ID: "
                                        + assignment.getAssignmentId());
                                System.out.println("Asset ID: " + asset.getAssetId());
                                System.out.println("Asset Tag: " + asset.getAssetTag());
                                System.out.println("Asset Name: " + asset.getAssetName());
                                System.out.println("Category: " + asset.getCategory());
                                System.out.println("Employee ID: "
                                        + assignment.getEmployeeId());
                                System.out.println("Assignment Date: "
                                        + assignment.getAssignmentDate());
                                System.out.println("Assignment Status: ACTIVE");
                            }

                            break;
                        }

                        case 0:
                            System.out.println("Returning to main menu.");
                            break;

                        default:
                            System.out.println("Invalid choice. Select 0, 1, 2, or 3.");
                    }

                    break;
                }




                case 5: {
                    System.out.println("\n--- Record Asset Maintenance ---");

                    System.out.print("Enter Asset ID: ");
                    String assetIdInput = scanner.nextLine().trim();

                    long assetId;

                    try {
                        assetId = Long.parseLong(assetIdInput);
                    } catch (NumberFormatException e) {
                        System.out.println("Invalid Asset ID. Enter a number.");
                        break;
                    }

                    Asset selectedAsset = assetsById.get(assetId);

                    if (selectedAsset == null) {
                        System.out.println("Asset not found.");
                        break;
                    }

                    if ("DISPOSED".equals(selectedAsset.getStatus())) {
                        System.out.println("Disposed assets cannot undergo maintenance.");
                        break;
                    }

                    if ("MAINTENANCE".equals(selectedAsset.getStatus())) {
                        System.out.println("This asset is already under maintenance.");
                        break;
                    }

                    if ("ASSIGNED".equals(selectedAsset.getStatus())) {
                        System.out.println(
                                "Return the asset before recording maintenance."
                        );
                        break;
                    }

                    System.out.print("Enter maintenance description: ");
                    String description = scanner.nextLine().trim();

                    if (description.isEmpty()) {
                        System.out.println("Description cannot be empty.");
                        break;
                    }



                    int maintenanceId;
                    try {
                        maintenanceId = checkedNextId(
                                nextMaintenanceId, "maintenance"
                        );
                    } catch (IllegalStateException e) {
                        System.out.println(e.getMessage());
                        break;
                    }

                    Maintenance maintenance = new Maintenance(
                            maintenanceId,
                            assetId,
                            description,
                            LocalDate.now(),
                            "IN_PROGRESS"
                    );

                    maintenanceRepository.save(maintenance);
                    maintenanceRecords.add(maintenance);
                    maintenanceById.put(maintenance.getMaintenanceId(), maintenance);
                    nextMaintenanceId++;
                    selectedAsset.setStatus("MAINTENANCE");



                    System.out.println("Maintenance recorded successfully!");
                    System.out.println(
                            "Maintenance ID: " + maintenance.getMaintenanceId()
                    );
                    System.out.println(
                            "Asset: " + selectedAsset.getAssetName()
                    );
                    System.out.println(
                            "Description: " + maintenance.getDescription()
                    );
                    System.out.println(
                            "Maintenance Date: " + maintenance.getMaintenanceDate()
                    );
                    System.out.println(
                            "Maintenance Status: " + maintenance.getStatus()
                    );

                    break;
                }



                case 6: {
                    System.out.println("\n--- Track Software Licences ---");
                    System.out.println("1. Add Software Licence");
                    System.out.println("2. View Software Licences");
                    System.out.println("3. Allocate Licence Seat");
                    System.out.println("0. Back to Main Menu");
                    System.out.print("Enter your choice: ");

                    String choiceInput = scanner.nextLine().trim();
                    int licenseChoice;

                    try {
                        licenseChoice = Integer.parseInt(choiceInput);
                    } catch (NumberFormatException e) {
                        System.out.println("Invalid choice. Enter a number.");
                        break;
                    }

                    switch (licenseChoice) {
                        case 1: {
                            System.out.print("Enter software name: ");
                            String softwareName = scanner.nextLine().trim();

                            if (softwareName.isEmpty()) {
                                System.out.println("Software name cannot be empty.");
                                break;
                            }

                            System.out.print("Enter purchased seats: ");
                            String seatsInput = scanner.nextLine().trim();

                            int purchasedSeats;

                            try {
                                purchasedSeats = Integer.parseInt(seatsInput);
                            } catch (NumberFormatException e) {
                                System.out.println("Invalid seat count. Enter a number.");
                                break;
                            }

                            if (purchasedSeats <= 0) {
                                System.out.println("Purchased seats must be greater than zero.");
                                break;
                            }


                            int licenseId;
                            try {
                                licenseId = checkedNextId(
                                        nextLicenseId, "software licence"
                                );
                            } catch (IllegalStateException e) {
                                System.out.println(e.getMessage());
                                break;
                            }

                            SoftwareLicense license = new SoftwareLicense(
                                    licenseId,
                                    softwareName,
                                    purchasedSeats
                            );

                            licenseRepository.save(license);
                            softwareLicenses.add(license);
                            licensesById.put(license.getLicenseId(), license);

                            System.out.println("Software licence added successfully.");
                            System.out.println("Licence ID: " + license.getLicenseId());
                            nextLicenseId++;
                            break;
                        }

                        case 2: {
                            if (softwareLicenses.isEmpty()) {
                                System.out.println("No software licences registered.");
                                break;
                            }

                            System.out.println("\n--- Registered Software Licences ---");

                            for (SoftwareLicense license : softwareLicenses) {
                                System.out.println("Licence ID: " + license.getLicenseId());
                                System.out.println("Software: " + license.getSoftwareName());
                                System.out.println("Purchased Seats: "
                                        + license.getPurchasedSeats());
                                System.out.println("Used Seats: " + license.getUsedSeats());
                                System.out.println("Available Seats: "
                                        + license.getAvailableSeats());
                                System.out.println("-----------------------------");
                            }
                            break;
                        }

                        case 3: {
                            if (softwareLicenses.isEmpty()) {
                                System.out.println("No software licences registered.");
                                break;
                            }

                            System.out.println("\n--- Available Software Licences ---");

                            for (SoftwareLicense license : softwareLicenses) {
                                System.out.println(
                                        license.getLicenseId() + ". "
                                                + license.getSoftwareName()
                                                + " (Available: "
                                                + license.getAvailableSeats() + ")"
                                );
                            }

                            System.out.print("Enter Licence ID: ");
                            String idInput = scanner.nextLine().trim();

                            int licenseId;

                            try {
                                licenseId = Integer.parseInt(idInput);
                            } catch (NumberFormatException e) {
                                System.out.println("Invalid Licence ID. Enter a number.");
                                break;
                            }

                            SoftwareLicense selectedLicense = licensesById.get(licenseId);

                            if (selectedLicense == null) {
                                System.out.println("Software licence not found.");
                                break;
                            }

                            if (selectedLicense.allocateSeat()) {
                                System.out.println("Licence seat allocated successfully.");
                                System.out.println("Software: "
                                        + selectedLicense.getSoftwareName());
                                System.out.println("Available Seats: "
                                        + selectedLicense.getAvailableSeats());
                            } else {
                                System.out.println(
                                        "Allocation denied. No available licence seats."
                                );
                            }
                            break;
                        }


                        case 0:
                            System.out.println("Returning to main menu.");
                            break;

                        default:
                            System.out.println("Invalid choice.");
                    }

                    break;
                }



                case 7: {
                    System.out.println("\n--- Warranty Expiry Alerts ---");
                    System.out.println("1. Register Asset Warranty");
                    System.out.println("2. View Warranty Expiry Alerts");
                    System.out.println("0. Back to Main Menu");
                    System.out.print("Enter your choice: ");

                    String choiceInput = scanner.nextLine().trim();
                    int warrantyChoice;

                    try {
                        warrantyChoice = Integer.parseInt(choiceInput);
                    } catch (NumberFormatException e) {
                        System.out.println("Invalid choice. Enter a number.");
                        break;
                    }

                    switch (warrantyChoice) {
                        case 1: {
                            if (assets.isEmpty()) {
                                System.out.println("No assets registered yet.");
                                break;
                            }

                            System.out.println("\n--- Registered Assets ---");
                            for (Asset asset : assets) {
                                System.out.println(
                                        "Asset ID: " + asset.getAssetId()
                                                + " | " + asset.getAssetName()
                                                + " | Tag: " + asset.getAssetTag()
                                );
                            }

                            System.out.print("Enter Asset ID: ");
                            String assetIdInput = scanner.nextLine().trim();

                            long assetId;

                            try {
                                assetId = Long.parseLong(assetIdInput);
                            } catch (NumberFormatException e) {
                                System.out.println("Invalid Asset ID. Enter a number.");
                                break;
                            }

                            Asset selectedAsset = assetsById.get(assetId);

                            if (selectedAsset == null) {
                                System.out.println("Asset not found.");
                                break;
                            }

                            boolean warrantyExists = false;

                            for (Warranty warranty : warranties) {
                                if (warranty.getAssetId().equals(assetId)) {
                                    warrantyExists = true;
                                    break;
                                }
                            }

                            if (warrantyExists) {
                                System.out.println(
                                        "A warranty is already registered for this asset."
                                );
                                break;
                            }

                            System.out.print("Enter warranty expiry date (YYYY-MM-DD): ");
                            String expiryInput = scanner.nextLine().trim();

                            LocalDate expiryDate;

                            try {
                                expiryDate = LocalDate.parse(expiryInput);
                            } catch (java.time.format.DateTimeParseException e) {
                                System.out.println(
                                        "Invalid date. Use the format YYYY-MM-DD."
                                );
                                break;
                            }


                            int warrantyId;
                            try {
                                warrantyId = checkedNextId(
                                        nextWarrantyId, "warranty"
                                );
                            } catch (IllegalStateException e) {
                                System.out.println(e.getMessage());
                                break;
                            }

                            Warranty warranty = new Warranty(
                                    warrantyId,
                                    assetId,
                                    expiryDate
                            );

                            warrantyRepository.save(warranty);
                            warranties.add(warranty);


                            System.out.println("Warranty registered successfully.");
                            System.out.println("Warranty ID: " + warranty.getWarrantyId());
                            System.out.println("Expiry Date: " + expiryDate);

                            nextWarrantyId++;
                            break;
                        }

                        case 2: {
                            if (warranties.isEmpty()) {
                                System.out.println("No warranties registered.");
                                break;
                            }

                            System.out.println("\n--- Warranty Expiry Report ---");
                            System.out.print(renderWarrantyExpiryReport(
                                    warranties, assetsById
                            ));
                            break;
                        }

                        case 0:
                            System.out.println("Returning to main menu.");
                            break;

                        default:
                            System.out.println("Invalid choice.");
                    }

                    break;
                }





                case 8: {
                    if (assets.isEmpty()) {
                        System.out.println("No assets registered yet.");
                        break;
                    }

                    System.out.println("\n--- Registered Assets ---");
                    for (Asset asset : assets) {
                        System.out.println(
                                "Asset ID: " + asset.getAssetId()
                                        + " | " + asset.getAssetName()
                                        + " | Tag: " + asset.getAssetTag()
                        );
                    }

                    System.out.print("Enter Asset ID: ");
                    String assetIdInput = scanner.nextLine().trim();

                    long assetId;

                    try {
                        assetId = Long.parseLong(assetIdInput);
                    } catch (NumberFormatException e) {
                        System.out.println("Invalid Asset ID. Enter a number.");
                        break;
                    }

                    Asset selectedAsset = assetsById.get(assetId);

                    if (selectedAsset == null) {
                        System.out.println("Asset not found.");
                        break;
                    }

                    DepreciationReport report = depreciationDetails.get(assetId);

                    if (report == null) {
                        double purchaseCost;
                        double residualValue;
                        int usefulLifeYears;
                        int elapsedYears;

                        System.out.print("Enter purchase cost: ");
                        try {
                            purchaseCost = Double.parseDouble(
                                    scanner.nextLine().trim()
                            );
                        } catch (NumberFormatException e) {
                            System.out.println("Invalid purchase cost.");
                            break;
                        }

                        if (!Double.isFinite(purchaseCost) || purchaseCost <= 0) {
                            System.out.println("Purchase cost must be greater than zero.");
                            break;
                        }

                        System.out.print("Enter residual value: ");
                        try {
                            residualValue = Double.parseDouble(
                                    scanner.nextLine().trim()
                            );
                        } catch (NumberFormatException e) {
                            System.out.println("Invalid residual value.");
                            break;
                        }

                        if (!Double.isFinite(residualValue)
                                || residualValue < 0
                                || residualValue > purchaseCost) {
                            System.out.println(
                                    "Residual value must be between zero and purchase cost."
                            );
                            break;
                        }

                        System.out.print("Enter useful life in years: ");
                        try {
                            usefulLifeYears = Integer.parseInt(
                                    scanner.nextLine().trim()
                            );
                        } catch (NumberFormatException e) {
                            System.out.println("Invalid useful life.");
                            break;
                        }

                        if (usefulLifeYears <= 0) {
                            System.out.println("Useful life must be greater than zero.");
                            break;
                        }

                        System.out.print("Enter elapsed years: ");
                        try {
                            elapsedYears = Integer.parseInt(
                                    scanner.nextLine().trim()
                            );
                        } catch (NumberFormatException e) {
                            System.out.println("Invalid elapsed years.");
                            break;
                        }

                        if (elapsedYears < 0) {
                            System.out.println("Elapsed years cannot be negative.");
                            break;
                        }


                        report = new DepreciationReport(
                                assetId,
                                purchaseCost,
                                residualValue,
                                usefulLifeYears,
                                elapsedYears
                        );

                        depreciationRepository.save(report);
                        depreciationDetails.put(assetId, report);

                    }

                    System.out.println("\n===== DEPRECIATION REPORT =====");
                    System.out.println(renderDepreciationReport(
                            selectedAsset, report
                    ));

                    break;
                }


                case 9: {
                    System.out.println("\n--- Registered Assets ---");

                    if (assets.isEmpty()) {
                        System.out.println("No assets have been registered yet.");
                        break;
                    }

                    System.out.println("\nSort assets by:");
                    System.out.println("1. Asset ID");
                    System.out.println("2. Asset Name");
                    System.out.print("Enter your choice: ");

                    int sortChoice;
                    try {
                        sortChoice = Integer.parseInt(scanner.nextLine().trim());
                    } catch (NumberFormatException e) {
                        System.out.println("Invalid sorting choice. Enter 1 or 2.");
                        break;
                    }

                    List<Asset> sortedAssets = new ArrayList<>(assets);

                    Comparator<Asset> sortById =
                            Comparator.comparingLong(Asset::getAssetId);

                    Comparator<Asset> sortByName =
                            Comparator.comparing(
                                    Asset::getAssetName,
                                    String.CASE_INSENSITIVE_ORDER
                            ).thenComparing(sortById);

                    switch (sortChoice) {
                        case 1:
                            sortedAssets.sort(sortById);
                            break;

                        case 2:
                            sortedAssets.sort(sortByName);
                            break;

                        default:
                            System.out.println("Invalid sorting choice.");
                            break;
                    }

                    if (sortChoice == 1 || sortChoice == 2) {
                        for (Asset asset : sortedAssets) {
                            System.out.println("-------------------------");
                            System.out.println("Asset ID: " + asset.getAssetId());
                            System.out.println("Asset Tag: " + asset.getAssetTag());
                            System.out.println("Asset Name: " + asset.getAssetName());
                            System.out.println("Category: " + asset.getCategory());
                            System.out.println("Status: " + asset.getStatus());
                        }

                        System.out.println("-------------------------");
                    }

                    break;
                }



                case 10: {
                    System.out.println("\n--- Complete Asset Maintenance ---");

                    boolean foundMaintenance = false;

                    for (Maintenance record : maintenanceRecords) {
                        if ("IN_PROGRESS".equals(record.getStatus())) {
                            Asset asset = assetsById.get(record.getAssetId());

                            if (asset != null) {
                                System.out.println(
                                        "Maintenance ID: " + record.getMaintenanceId()
                                );
                                System.out.println(
                                        "Asset ID: " + asset.getAssetId()
                                );
                                System.out.println(
                                        "Asset Name: " + asset.getAssetName()
                                );
                                System.out.println(
                                        "Description: " + record.getDescription()
                                );
                                System.out.println();
                                foundMaintenance = true;
                            }
                        }
                    }

                    if (!foundMaintenance) {
                        System.out.println("No pending maintenance records found.");
                        break;
                    }

                    System.out.print("Enter Maintenance ID to complete: ");
                    String maintenanceInput  = scanner.nextLine().trim();

                    int maintenanceId;

                    try {
                        maintenanceId = Integer.parseInt(maintenanceInput);
                    } catch (NumberFormatException e) {
                        System.out.println("Invalid Maintenance ID. Enter a number.");
                        break;
                    }

                    Maintenance selectedRecord = maintenanceById.get(maintenanceId);

                    if (selectedRecord == null) {
                        System.out.println("Maintenance record not found.");
                        break;
                    }

                    if (!"IN_PROGRESS".equals(selectedRecord.getStatus())) {
                        System.out.println("This maintenance is already completed.");
                        break;
                    }

                    Asset selectedAsset =
                            assetsById.get(selectedRecord.getAssetId());

                    if (selectedAsset == null) {
                        System.out.println("Associated asset not found.");
                        break;
                    }

                    if (!"MAINTENANCE".equals(selectedAsset.getStatus())) {
                        System.out.println(
                                "Asset status is inconsistent. Maintenance cannot be completed."
                        );
                        break;
                    }

                    selectedRecord.setStatus("COMPLETED");
                    selectedAsset.setStatus("AVAILABLE");

                    System.out.println("Maintenance completed successfully!");
                    System.out.println("Maintenance ID: " + selectedRecord.getMaintenanceId());
                    System.out.println("Asset: " + selectedAsset.getAssetName());
                    System.out.println("Maintenance Status: " + selectedRecord.getStatus());
                    System.out.println("Asset Status: " + selectedAsset.getStatus());

                    break;
                }


                case 11: {
                    System.out.println("\n--- Manage Pending Requests ---");

                    if (pendingRequests.isEmpty()) {
                        System.out.println("No pending requests to process.");
                        break;
                    }

                    // Display all requests that are still pending.
                    System.out.println("\n--- Pending Request List ---");

                    for (AssetRequest pending : pendingRequests) {
                        if (pending.getStatus() != AssetRequest.Status.PENDING) {
                            continue;
                        }

                        Asset linkedAsset =
                                assetsById.get(pending.getAssetId());

                        String assetName = linkedAsset == null
                                ? "Asset not found"
                                : linkedAsset.getAssetName();

                        System.out.println(
                                "Request ID: " + pending.getRequestId()
                                        + " | Asset ID: " + pending.getAssetId()
                                        + " | Asset: " + assetName
                                        + " | Employee ID: " + pending.getEmployeeId()
                                        + " | Date: " + pending.getRequestDate()
                                        + " | Status: " + pending.getStatus()
                        );
                    }

                    System.out.print("\nEnter Request ID to manage: ");
                    String requestInput = scanner.nextLine().trim();

                    long requestId;

                    try {
                        requestId = Long.parseLong(requestInput);
                    } catch (NumberFormatException e) {
                        System.out.println("Invalid Request ID. Enter a number.");
                        break;
                    }

                    // Find the request directly using its ID.
                    AssetRequest request = assetRequestService == null
                            ? requestsById.get(requestId)
                            : findRequest(requestId);

                    if (request == null) {
                        System.out.println("Request not found.");
                        break;
                    }

                    if (request.getStatus() != AssetRequest.Status.PENDING
                            || pendingRequests.stream().noneMatch(pending ->
                            pending.getRequestId().equals(requestId))) {
                        System.out.println("This request is no longer pending.");
                        break;
                    }
                    if (assetRequestService == null) {
                        System.out.println(
                                "Asset request decision service is not configured."
                        );
                        break;
                    }

                    System.out.println("\nSelected Request ID: "
                            + request.getRequestId());
                    System.out.println("Asset ID: " + request.getAssetId());
                    System.out.println("Employee ID: " + request.getEmployeeId());

                    System.out.println("\n1. Approve Request");
                    System.out.println("2. Reject Request");
                    System.out.println("0. Cancel");
                    System.out.print("Enter your choice: ");

                    String action = scanner.nextLine().trim();

                    if ("0".equals(action)) {
                        System.out.println("Request management cancelled.");
                        break;
                    }

                    if ("2".equals(action)) {
                        Integer managerId = readDecisionManagerId(scanner);
                        if (managerId == null) {
                            break;
                        }
                        System.out.print("Enter rejection reason: ");
                        String rejectionReason = scanner.nextLine();
                        try {
                            request = assetRequestService.rejectRequest(
                                    requestId,
                                    managerId,
                                    rejectionReason
                            );
                        } catch (AssetRequestNotFoundException
                                 | AssetRequestConflictException
                                 | ValidationException
                                 | IllegalStateException e) {
                            System.out.println("Error: " + e.getMessage());
                            break;
                        }
                        requestsById.put(request.getRequestId(), request);
                        pendingRequests.removeIf(pending ->
                                requestId == pending.getRequestId());

                        System.out.println("Request rejected successfully.");
                        System.out.println("Request ID: " + request.getRequestId());
                        System.out.println("Status: " + request.getStatus());
                        break;
                    }

                    if (!"1".equals(action)) {
                        System.out.println("Invalid choice.");
                        break;
                    }

                    Integer managerId = readDecisionManagerId(scanner);
                    if (managerId == null) {
                        break;
                    }

                    try {
                        request = assetRequestService.approveRequest(
                                requestId,
                                managerId
                        );
                    } catch (AssetRequestConflictException e) {
                        System.out.println("Error: " + e.getMessage());
                        System.out.println("Request remains pending.");
                        break;
                    } catch (AssetNotFoundException
                             | AssetRequestNotFoundException
                             | ValidationException
                             | IllegalStateException e) {
                        System.out.println("Error: " + e.getMessage());
                        break;
                    }

                    Asset selectedAsset = assetsById.get(request.getAssetId());
                    Long approvedRequestId = request.getRequestId();
                    Assignment assignment = assignmentRepository.findAll()
                            .stream()
                            .filter(candidate -> approvedRequestId
                                    .equals(candidate.getAssetRequestId()))
                            .findFirst()
                            .orElseThrow(() -> new IllegalStateException(
                                    "Approved request has no linked assignment."
                            ));
                    assignments.add(assignment);
                    activeAssignmentsByAssetId.put(request.getAssetId(), assignment);
                    requestsById.put(approvedRequestId, request);
                    pendingRequests.removeIf(pending ->
                            approvedRequestId.equals(pending.getRequestId()));


                    System.out.println("\nRequest approved successfully!");
                    System.out.println("Request ID: " + request.getRequestId());
                    System.out.println("Assignment ID: " + assignment.getAssignmentId());
                    System.out.println("Asset: " + selectedAsset.getAssetName());
                    System.out.println("Employee ID: " + request.getEmployeeId());
                    System.out.println("Request Status: " + request.getStatus());

                    break;
                }


                case 12: {
                    displayAssetAvailabilityConsistencyDiagnostic(
                            new AssetAvailabilityConsistencyDiagnostic(),
                            assets,
                            assignments
                    );
                    break;
                }


                case 0:
                    System.out.println(
                            "Exiting IT Asset Management System. Goodbye!"
                    );
                    break;

                default:
                    System.out.println(
                            "Invalid choice! Please select an option from 0 to 12."
                    );
            }

        } while (choice != 0);

        scanner.close();
    }

    private Asset refreshAssetSnapshot(Long assetId) {
        Asset refreshed = assetService.getAsset(assetId);
        assetsById.put(assetId, refreshed);
        for (int index = 0; index < assets.size(); index++) {
            if (assetId.equals(assets.get(index).getId())) {
                assets.set(index, refreshed);
                return refreshed;
            }
        }
        assets.add(refreshed);
        return refreshed;
    }

    private void replaceAssignmentSnapshot(Assignment assignment) {
        for (int index = 0; index < assignments.size(); index++) {
            if (assignments.get(index).getAssignmentId()
                    == assignment.getAssignmentId()) {
                assignments.set(index, assignment);
                return;
            }
        }
        assignments.add(assignment);
    }

    static void displayAssetAvailabilityConsistencyDiagnostic(
            AssetAvailabilityConsistencyDiagnostic diagnostic,
            List<Asset> assets,
            List<Assignment> assignments) {
        try {
            List<String> findings = diagnostic.diagnose(assets, assignments);
            if (findings.isEmpty()) {
                System.out.println("No asset availability inconsistencies found.");
            } else {
                System.out.println("Asset availability inconsistencies:");
                findings.forEach(System.out::println);
            }
        } catch (AssetAvailabilityConsistencyDiagnostic.DiagnosticException e) {
            System.out.println(
                    "Asset availability diagnostic failed: " + e.getMessage()
            );
        }
    }

    static String renderWarrantyExpiryReport(
            List<Warranty> warranties,
            Map<Long, Asset> assetsById) {
        return warranties.stream()
                .filter(warranty ->
                        assetsById.get(warranty.getAssetId()) != null)
                .map(warranty -> formatWarrantyExpiryEntry(
                        warranty, assetsById.get(warranty.getAssetId())))
                .collect(Collectors.joining());
    }

    private static String formatWarrantyExpiryEntry(
            Warranty warranty,
            Asset linkedAsset) {
        long daysRemaining = warranty.getDaysUntilExpiry();
        String statusAndDays = switch (warranty.getExpiryStatus()) {
            case EXPIRED -> "Status: EXPIRED"
                    + System.lineSeparator()
                    + "Expired " + Math.abs(daysRemaining) + " day(s) ago";
            case EXPIRING_SOON -> "Status: EXPIRING SOON"
                    + System.lineSeparator()
                    + "Days remaining: " + daysRemaining;
            case ACTIVE -> "Status: ACTIVE"
                    + System.lineSeparator()
                    + "Days remaining: " + daysRemaining;
        };

        return "\nAsset: " + linkedAsset.getAssetName()
                + System.lineSeparator()
                + "Asset ID: " + warranty.getAssetId()
                + System.lineSeparator()
                + "Expiry Date: " + warranty.getExpiryDate()
                + System.lineSeparator()
                + statusAndDays
                + System.lineSeparator();
    }

    static String renderDepreciationReport(
            Asset asset,
            DepreciationReport report) {
        return """
                Asset Name: %s
                Asset Tag: %s
                Method: Straight-Line Method
                Purchase Cost: %.2f
                Residual Value: %.2f
                Useful Life: %d years
                Elapsed Years: %d
                Annual Depreciation: %.2f
                Accumulated Depreciation: %.2f
                Current Book Value: %.2f""".formatted(
                asset.getAssetName(),
                asset.getAssetTag(),
                report.getPurchaseCost(),
                report.getResidualValue(),
                report.getUsefulLifeYears(),
                report.getElapsedYears(),
                report.getAnnualDepreciation(),
                report.getAccumulatedDepreciation(),
                report.getCurrentValue()
        ).replace("\n", System.lineSeparator());
    }
}
