package com.iams.service;

import com.iams.application.port.AssetRepository;
import com.iams.application.pagination.AssetPageRequest;
import com.iams.application.pagination.AssetPageResult;
import com.iams.application.port.AssignmentDraft;
import com.iams.application.port.AssignmentRepository;
import com.iams.application.port.AssetRequestRepository;
import com.iams.application.port.UserRoleLookup;
import com.iams.domain.model.Asset;
import com.iams.infrastructure.inmemory.InMemoryAssetRepository;
import com.iams.infrastructure.inmemory.InMemoryAssignmentRepository;
import com.iams.infrastructure.inmemory.InMemoryAssetRequestRepository;
import com.iams.infrastructure.inmemory.InMemoryWorkflowCoordinator;
import com.iams.domain.model.AssetRequest;
import com.iams.domain.model.Assignment;
import com.iams.exception.AssetNotFoundException;
import com.iams.exception.AssetRequestConflictException;
import com.iams.exception.AssetRequestNotFoundException;
import com.iams.exception.ValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AssetRequestServiceTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 17);
    private static final Long LARGE_REQUEST_ID =
            (long) Integer.MAX_VALUE + 100;

    private final TestAssetRepository assets = new TestAssetRepository();
    private final TestRequestRepository requests = new TestRequestRepository();
    private final InMemoryAssignmentRepository assignments =
            new InMemoryAssignmentRepository();
    private final InMemoryWorkflowCoordinator coordinator =
            new InMemoryWorkflowCoordinator();
    private final Map<Integer, UserRoleLookup.Role> roles = new LinkedHashMap<>();
    private AssetRequestService service;

    @BeforeEach
    void setUp() {
        assets.assets.put(
                12L,
                new Asset(12L, "REQ-012", "Laptop", "Laptop", "AVAILABLE")
        );
        roles.put(7, UserRoleLookup.Role.EMPLOYEE);
        roles.put(100, UserRoleLookup.Role.ADMIN);
        roles.put(200, UserRoleLookup.Role.IT_ASSET_MANAGER);
        service = new AssetRequestService(
                assets,
                requests,
                assignments,
                userId -> Optional.ofNullable(roles.get(userId)),
                Clock.fixed(
                        Instant.parse("2026-12-17T12:00:00Z"),
                        ZoneOffset.UTC
                ),
                coordinator
        );
    }

    @Test
    void submissionValidatesRoleAndPersistsPendingRequestWithoutReservingAsset() {
        Asset originalAsset = assets.assets.get(12L);

        AssetRequest request = service.submitRequest(
                LARGE_REQUEST_ID,
                7,
                12L,
                "Equipment for delivery work",
                TODAY.plusDays(10)
        );

        assertSame(request, requests.findByRequestId(LARGE_REQUEST_ID).orElseThrow());
        assertEquals(LARGE_REQUEST_ID, request.getRequestId());
        assertEquals(AssetRequest.Status.PENDING, request.getStatus());
        assertEquals(TODAY, request.getRequestDate());
        assertEquals("AVAILABLE", originalAsset.getStatus());
        assertSame(originalAsset, assets.assets.get(12L));
    }

    @Test
    void submissionRejectsMissingEmployeeAndNonEmployeeRoles() {
        roles.remove(7);
        assertThrows(
                ValidationException.class,
                () -> submit(1L, 7, 12L)
        );

        roles.put(7, UserRoleLookup.Role.IT_ASSET_MANAGER);
        assertThrows(
                ValidationException.class,
                () -> submit(1L, 7, 12L)
        );
    }

    @Test
    void submissionRejectsMissingOrUnavailableAssets() {
        assertThrows(
                AssetNotFoundException.class,
                () -> submit(1L, 7, 999L)
        );

        assets.assets.put(
                13L,
                new Asset(13L, "REQ-013", "Assigned laptop", "Laptop", "ASSIGNED")
        );
        assertThrows(
                AssetRequestConflictException.class,
                () -> submit(2L, 7, 13L)
        );
    }

    @Test
    void submissionRejectsInvalidRequestDetails() {
        assertThrows(
                ValidationException.class,
                () -> service.submitRequest(
                        3L, 7, 12L, " ", TODAY.plusDays(1)
                )
        );
        assertThrows(
                ValidationException.class,
                () -> service.submitRequest(
                        3L, 7, 12L, "Need", TODAY.minusDays(1)
                )
        );
    }

    @Test
    void supportsDatabaseStyleIdlessSubmissionThroughRepositoryPort() {
        InMemoryAssetRequestRepository idGeneratingRequests =
                new InMemoryAssetRequestRepository();
        AssetRequestService idlessService = new AssetRequestService(
                assets,
                idGeneratingRequests,
                new InMemoryAssignmentRepository(),
                userId -> Optional.of(UserRoleLookup.Role.EMPLOYEE),
                Clock.fixed(
                        Instant.parse("2026-12-17T12:00:00Z"),
                        ZoneOffset.UTC
                )
        );

        AssetRequest request = idlessService.submitRequest(
                7,
                12L,
                "Equipment for delivery work",
                TODAY.plusDays(10)
        );

        assertEquals(1L, request.getRequestId());
        assertSame(
                request,
                idGeneratingRequests.findByRequestId(1L).orElseThrow()
        );
    }

    @Test
    void findsRequestsByIdEmployeeAndPendingState() {
        AssetRequest employeeRequest = submit(21L, 7, 12L);
        AssetRequest otherEmployeeRequest = AssetRequest.create(
                22L,
                12L,
                8,
                TODAY,
                "Other employee's request",
                TODAY.plusDays(2)
        );
        requests.save(otherEmployeeRequest);
        otherEmployeeRequest.approve(
                28,
                Instant.parse("2026-12-17T13:00:00Z")
        );

        assertSame(employeeRequest, service.findById(21L));
        assertEquals(List.of(employeeRequest), service.findByEmployeeId(7));
        assertEquals(List.of(employeeRequest), service.findPendingRequests());
        assertFalse(service.findPendingRequests().contains(otherEmployeeRequest));
        assertThrows(
                AssetRequestNotFoundException.class,
                () -> service.findById(999L)
        );
    }

    @Test
    void approvalRecordsDecisionAndCreatesRequestLinkedAssignment() {
        AssetRequest submitted = submit(31L, 7, 12L);

        AssetRequest approved = service.approveRequest(31L, 200);

        assertEquals(AssetRequest.Status.APPROVED, approved.getStatus());
        assertEquals(200, approved.getDecisionManagerId());
        assertEquals(Instant.parse("2026-12-17T12:00:00Z"),
                approved.getDecisionAt());
        assertEquals(AssetRequest.Status.PENDING, submitted.getStatus());
        assertEquals(AssetRequest.Status.APPROVED,
                service.findById(31L).getStatus());
        Assignment assignment = assignments.findById(1).orElseThrow();
        assertEquals(12L, assignment.getAssetId());
        assertEquals(7, assignment.getEmployeeId());
        assertEquals(31L, assignment.getAssetRequestId());
        assertEquals(Asset.STATUS_ASSIGNED, assets.assets.get(12L).getStatus());
    }

    @Test
    void rejectionRecordsReasonWithoutCreatingAssignmentOrChangingAsset() {
        submit(32L, 7, 12L);

        AssetRequest rejected = service.rejectRequest(
                32L, 200, "Not required this quarter"
        );

        assertEquals(AssetRequest.Status.REJECTED, rejected.getStatus());
        assertEquals(200, rejected.getDecisionManagerId());
        assertEquals(Instant.parse("2026-12-17T12:00:00Z"),
                rejected.getDecisionAt());
        assertEquals("Not required this quarter", rejected.getRejectionReason());
        assertTrue(assignments.findAll().isEmpty());
        assertEquals(Asset.STATUS_AVAILABLE, assets.assets.get(12L).getStatus());
    }

    @Test
    void decisionsRejectUnknownRequestUnknownManagerAndUnauthorizedRoles() {
        assertThrows(AssetRequestNotFoundException.class,
                () -> service.approveRequest(999L, 200));

        submit(33L, 7, 12L);
        assertThrows(ValidationException.class,
                () -> service.approveRequest(33L, 999));
        assertThrows(ValidationException.class,
                () -> service.approveRequest(33L, 7));
        assertThrows(ValidationException.class,
                () -> service.rejectRequest(33L, 100, "Not approved"));
        assertThrows(ValidationException.class,
                () -> service.rejectRequest(33L, 200, " "));
        assertEquals(AssetRequest.Status.PENDING, service.findById(33L).getStatus());
        assertTrue(assignments.findAll().isEmpty());
    }

    @Test
    void decisionsRejectAlreadyDecidedRequestsAndUnavailableAssets() {
        submit(34L, 7, 12L);
        service.rejectRequest(34L, 200, "No longer needed");
        assertThrows(AssetRequestConflictException.class,
                () -> service.approveRequest(34L, 200));

        AssetRequest unavailableRequest = submit(35L, 7, 12L);
        assets.assets.get(12L).setStatus(Asset.STATUS_ASSIGNED);
        assertThrows(AssetRequestConflictException.class,
                () -> service.approveRequest(35L, 200));
        assertEquals(AssetRequest.Status.PENDING,
                service.findById(unavailableRequest.getRequestId()).getStatus());
        assertTrue(assignments.findAll().isEmpty());
    }

    @Test
    void failedAssignmentCreationRestoresRequestAndAssetState() {
        AssetRequest request = submit(36L, 7, 12L);
        AssignmentRepository failingAssignments =
                new FailingCreateAssignmentRepository();
        AssetRequestService failingService = new AssetRequestService(
                assets,
                requests,
                failingAssignments,
                userId -> Optional.ofNullable(roles.get(userId)),
                Clock.fixed(
                        Instant.parse("2026-12-17T12:00:00Z"),
                        ZoneOffset.UTC
                ),
                coordinator
        );

        assertThrows(IllegalStateException.class,
                () -> failingService.approveRequest(36L, 200));

        assertEquals(AssetRequest.Status.PENDING,
                failingService.findById(request.getRequestId()).getStatus());
        assertEquals(Asset.STATUS_AVAILABLE, assets.assets.get(12L).getStatus());
        assertTrue(assignments.findAll().isEmpty());
    }

    @Test
    void failedDecisionPersistenceRestoresRequestAndAssetState() {
        AssetRequest request = submit(37L, 7, 12L);
        AssetRequestRepository failingRequests =
                new FailingDecisionRequestRepository(requests);
        AssetRequestService failingService = new AssetRequestService(
                assets,
                failingRequests,
                assignments,
                userId -> Optional.ofNullable(roles.get(userId)),
                Clock.fixed(
                        Instant.parse("2026-12-17T12:00:00Z"),
                        ZoneOffset.UTC
                ),
                coordinator
        );

        assertThrows(IllegalStateException.class,
                () -> failingService.approveRequest(37L, 200));

        assertEquals(AssetRequest.Status.PENDING,
                failingService.findById(request.getRequestId()).getStatus());
        assertEquals(Asset.STATUS_AVAILABLE, assets.assets.get(12L).getStatus());
        assertTrue(assignments.findAll().isEmpty());
    }

    @Test
    void concurrentApprovalAttemptsAllowOnlyOneDecisionAndAssignment()
            throws Exception {
        submit(38L, 7, 12L);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            Future<Boolean> first = executor.submit(
                    () -> tryApprove(start, 38L));
            Future<Boolean> second = executor.submit(
                    () -> tryApprove(start, 38L));
            start.countDown();

            assertEquals(1, (first.get() ? 1 : 0) + (second.get() ? 1 : 0));
            assertEquals(1, assignments.findAll().size());
            assertEquals(AssetRequest.Status.APPROVED,
                    service.findById(38L).getStatus());
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void competingApprovalAndRejectionAllowOnlyOneDecision() throws Exception {
        submit(39L, 7, 12L);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            Future<Boolean> approval = executor.submit(
                    () -> tryApprove(start, 39L));
            Future<Boolean> rejection = executor.submit(() -> {
                start.await();
                try {
                    service.rejectRequest(39L, 200, "Competing decision");
                    return true;
                } catch (AssetRequestConflictException conflict) {
                    return false;
                }
            });
            start.countDown();

            assertEquals(1, (approval.get() ? 1 : 0)
                    + (rejection.get() ? 1 : 0));
            AssetRequest decided = service.findById(39L);
            if (decided.getStatus() == AssetRequest.Status.APPROVED) {
                assertEquals(1, assignments.findAll().size());
                assertEquals(Asset.STATUS_ASSIGNED,
                        assets.assets.get(12L).getStatus());
            } else {
                assertEquals(AssetRequest.Status.REJECTED, decided.getStatus());
                assertTrue(assignments.findAll().isEmpty());
                assertEquals(Asset.STATUS_AVAILABLE,
                        assets.assets.get(12L).getStatus());
            }
        } finally {
            executor.shutdownNow();
        }
    }

    private boolean tryApprove(CountDownLatch start, long requestId)
            throws InterruptedException {
        start.await();
        try {
            service.approveRequest(requestId, 200);
            return true;
        } catch (AssetRequestConflictException conflict) {
            return false;
        }
    }

    private AssetRequest submit(long requestId, int employeeId, long assetId) {
        return service.submitRequest(
                requestId,
                employeeId,
                assetId,
                "Equipment for business work",
                TODAY.plusDays(5)
        );
    }

    private final class TestAssetRepository implements AssetRepository {
        private final Map<Long, Asset> assets = new LinkedHashMap<>();

        @Override
        public Asset create(Asset asset) {
            assets.put(asset.getId(), asset);
            return asset;
        }

        @Override
        public Optional<Asset> findById(Long id) {
            return Optional.ofNullable(assets.get(id));
        }

        @Override
        public boolean existsByAssetTag(String assetTag) {
            return assets.values().stream()
                    .anyMatch(asset -> asset.getAssetTag().equals(assetTag));
        }

        @Override
        public List<Asset> findAll() {
            return new ArrayList<>(assets.values());
        }

        @Override
        public AssetPageResult findPage(AssetPageRequest request) {
            InMemoryAssetRepository repository = new InMemoryAssetRepository();
            assets.values().forEach(repository::save);
            return repository.findPage(request);
        }

        @Override
        public boolean claimIfAvailable(Long id) {
            Asset asset = assets.get(id);
            if (asset == null || !Asset.STATUS_AVAILABLE.equals(asset.getStatus())) {
                return false;
            }
            asset.setStatus(Asset.STATUS_ASSIGNED);
            return true;
        }

        @Override
        public boolean makeAvailableIfAssigned(Long id) {
            return changeStatus(id, Asset.STATUS_ASSIGNED, Asset.STATUS_AVAILABLE);
        }

        @Override
        public boolean markForMaintenanceIfAvailable(Long id) {
            return changeStatus(
                    id, Asset.STATUS_AVAILABLE, Asset.STATUS_MAINTENANCE
            );
        }

        @Override
        public boolean makeAvailableIfInMaintenance(Long id) {
            return changeStatus(
                    id, Asset.STATUS_MAINTENANCE, Asset.STATUS_AVAILABLE
            );
        }

        private boolean changeStatus(Long id, String expected, String replacement) {
            Asset asset = assets.get(id);
            if (asset == null || !expected.equals(asset.getStatus())) {
                return false;
            }
            asset.setStatus(replacement);
            return true;
        }
    }

    private static final class TestRequestRepository
            implements AssetRequestRepository {
        private final Map<Long, AssetRequest> requests = new LinkedHashMap<>();

        @Override
        public AssetRequest save(AssetRequest request) {
            requests.put(request.getRequestId(), request);
            return request;
        }

        @Override
        public Optional<AssetRequest> findByRequestId(Long requestId) {
            return Optional.ofNullable(requests.get(requestId));
        }

        @Override
        public List<AssetRequest> findByEmployeeId(int employeeId) {
            return requests.values().stream()
                    .filter(request -> request.getEmployeeId() == employeeId)
                    .toList();
        }

        @Override
        public List<AssetRequest> findPendingRequests() {
            return requests.values().stream()
                    .filter(request ->
                            request.getStatus() == AssetRequest.Status.PENDING)
                    .toList();
        }

        @Override
        public boolean saveDecisionIfPending(AssetRequest request) {
            AssetRequest stored = requests.get(request.getRequestId());
            if (stored == null
                    || stored.getStatus() != AssetRequest.Status.PENDING) {
                return false;
            }
            requests.put(request.getRequestId(), request);
            return true;
        }
    }

    private static final class FailingCreateAssignmentRepository
            implements AssignmentRepository {
        @Override
        public Assignment create(AssignmentDraft draft) {
            throw new IllegalStateException("Injected assignment creation failure");
        }

        @Override
        public Optional<Assignment> findById(int assignmentId) {
            return Optional.empty();
        }

        @Override
        public Optional<Assignment> findActiveByAssetId(Long assetId) {
            return Optional.empty();
        }

        @Override
        public Optional<Assignment> recordReturn(
                int assignmentId,
                LocalDate returnDate) {
            return Optional.empty();
        }
    }

    private static final class FailingDecisionRequestRepository
            implements AssetRequestRepository {
        private final AssetRequestRepository delegate;

        private FailingDecisionRequestRepository(
                AssetRequestRepository delegate) {
            this.delegate = delegate;
        }

        @Override
        public AssetRequest save(AssetRequest request) {
            return delegate.save(request);
        }

        @Override
        public Optional<AssetRequest> findByRequestId(Long requestId) {
            return delegate.findByRequestId(requestId);
        }

        @Override
        public List<AssetRequest> findByEmployeeId(int employeeId) {
            return delegate.findByEmployeeId(employeeId);
        }

        @Override
        public List<AssetRequest> findPendingRequests() {
            return delegate.findPendingRequests();
        }

        @Override
        public boolean saveDecisionIfPending(AssetRequest request) {
            throw new IllegalStateException("Injected request decision failure");
        }
    }
}
