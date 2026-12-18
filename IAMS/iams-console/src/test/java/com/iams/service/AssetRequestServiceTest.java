package com.iams.service;

import com.iams.application.port.AssetRepository;
import com.iams.application.pagination.AssetPageRequest;
import com.iams.application.pagination.AssetPageResult;
import com.iams.application.port.AssetRequestRepository;
import com.iams.application.port.UserRoleLookup;
import com.iams.domain.model.Asset;
import com.iams.infrastructure.inmemory.InMemoryAssetRepository;
import com.iams.infrastructure.inmemory.InMemoryAssetRequestRepository;
import com.iams.domain.model.AssetRequest;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AssetRequestServiceTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 17);
    private static final Long LARGE_REQUEST_ID =
            (long) Integer.MAX_VALUE + 100;

    private final TestAssetRepository assets = new TestAssetRepository();
    private final TestRequestRepository requests = new TestRequestRepository();
    private final Map<Integer, UserRoleLookup.Role> roles = new LinkedHashMap<>();
    private AssetRequestService service;

    @BeforeEach
    void setUp() {
        assets.assets.put(
                12L,
                new Asset(12L, "REQ-012", "Laptop", "Laptop", "AVAILABLE")
        );
        roles.put(7, UserRoleLookup.Role.EMPLOYEE);
        service = new AssetRequestService(
                assets,
                requests,
                userId -> Optional.ofNullable(roles.get(userId)),
                Clock.fixed(
                        Instant.parse("2026-12-17T12:00:00Z"),
                        ZoneOffset.UTC
                )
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
}
