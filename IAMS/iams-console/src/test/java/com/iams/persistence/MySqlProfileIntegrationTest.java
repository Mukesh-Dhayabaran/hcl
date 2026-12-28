package com.iams.persistence;

import com.iams.application.port.AssetCategoryRepository;
import com.iams.application.port.AssetRepository;
import com.iams.application.port.AssetRequestRepository;
import com.iams.application.pagination.AssetPageRequest;
import com.iams.application.pagination.AssetPageResult;
import com.iams.application.pagination.AssetSort;
import com.iams.application.port.AssignmentDraft;
import com.iams.application.port.AssignmentRepository;
import com.iams.application.port.EmployeeRepository;
import com.iams.application.port.MaintenanceRepository;
import com.iams.application.port.UserRoleLookup;
import com.iams.application.port.WarrantyRepository;
import com.iams.bootstrap.IamsSpringApplication;
import com.iams.domain.model.Asset;
import com.iams.domain.model.AssetRequest;
import com.iams.domain.model.Employee;
import com.iams.domain.model.Maintenance;
import com.iams.domain.model.Warranty;
import com.iams.exception.AssignmentConflictException;
import com.iams.exception.AssetNotFoundException;
import com.iams.service.AssignmentService;
import com.iams.exception.DuplicateAssetException;
import com.iams.exception.MaintenanceConflictException;
import com.iams.exception.ValidationException;
import com.iams.exception.WarrantyConflictException;
import com.iams.infrastructure.inmemory.InMemoryAssetCategoryRepository;
import com.iams.infrastructure.inmemory.InMemoryAssetRepository;
import com.iams.infrastructure.inmemory.InMemoryAssetRequestRepository;
import com.iams.infrastructure.jpa.JpaAssetCategoryRepository;
import com.iams.infrastructure.jpa.JpaAssetRepository;
import com.iams.infrastructure.jpa.JpaAssetRequestRepository;
import com.iams.infrastructure.jpa.entity.AppUserEntity;
import com.iams.infrastructure.jpa.entity.AssetEntity;
import com.iams.infrastructure.jpa.entity.AssetRequestEntity;
import com.iams.infrastructure.jpa.entity.AssignmentEntity;
import com.iams.infrastructure.jpa.repository.SpringDataAssetCategoryRepository;
import com.iams.infrastructure.jpa.repository.SpringDataAssetRepository;
import com.iams.infrastructure.jpa.repository.SpringDataAssetRequestRepository;
import com.iams.infrastructure.jpa.repository.SpringDataAppUserRepository;
import com.iams.infrastructure.jpa.repository.SpringDataAssignmentRepository;
import com.iams.service.AssetService;
import com.iams.service.AssetRequestService;
import com.iams.service.MaintenanceService;
import com.iams.service.WarrantyService;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationInfo;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.core.env.Environment;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.data.domain.Pageable;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.aop.support.AopUtils;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.mysql.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.reset;

@Testcontainers(disabledWithoutDocker = true)
@ActiveProfiles("mysql")
@SpringBootTest(
        classes = IamsSpringApplication.class,
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT
)
class MySqlProfileIntegrationTest {

    @Container
    private static final MySQLContainer MYSQL =
            new MySQLContainer("mysql:8.0.43")
                    .withCommand("--log-bin-trust-function-creators=1")
                    .withDatabaseName("iams_test")
                    .withUsername("iams")
                    .withPassword("iams_test_password");

    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", MYSQL::getJdbcUrl);
        registry.add("spring.datasource.username", MYSQL::getUsername);
        registry.add("spring.datasource.password", MYSQL::getPassword);
    }

    @Autowired
    private DataSource dataSource;

    @Autowired
    private EntityManagerFactory entityManagerFactory;

    @PersistenceContext
    private EntityManager entityManager;

    @Autowired
    private Flyway flyway;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private ApplicationContext applicationContext;

    @Autowired
    private AssetRepository assetRepository;

    @MockitoSpyBean
    private AssetCategoryRepository assetCategoryRepository;

    @Autowired
    private AssetService assetService;

    @Autowired
    private AssetRequestService assetRequestService;

    @MockitoSpyBean
    private AssetRequestRepository assetRequestRepository;

    @Autowired
    private UserRoleLookup userRoleLookup;

    @Autowired
    private AssignmentService assignmentService;

    @Autowired
    private WarrantyService warrantyService;

    @Autowired
    private MaintenanceService maintenanceService;

    @Autowired
    private AssignmentRepository assignmentRepository;

    @Autowired
    private WarrantyRepository warrantyRepository;

    @Autowired
    private MaintenanceRepository maintenanceRepository;

    @MockitoSpyBean
    private MaintenanceRepository maintenanceRepositorySpy;

    @MockitoSpyBean
    private AssignmentRepository assignmentRepositorySpy;

    @Autowired
    private EmployeeRepository employeeRepository;

    @MockitoSpyBean
    private EmployeeRepository employeeRepositorySpy;

    @MockitoSpyBean
    private SpringDataAssetRepository springDataAssetRepository;

    @Autowired
    private SpringDataAssetRequestRepository springDataAssetRequestRepository;

    @Autowired
    private SpringDataAssetCategoryRepository springDataAssetCategoryRepository;

    @Autowired
    private SpringDataAssignmentRepository springDataAssignmentRepository;

    @Autowired
    private SpringDataAppUserRepository springDataAppUserRepository;

    @Autowired
    private Environment environment;

    @LocalServerPort
    private int serverPort;

    @Test
    void mysqlProfileActivatesDatabaseInfrastructureAndRunsAllMigrations()
            throws SQLException {
        assertTrue(Arrays.asList(environment.getActiveProfiles())
                .contains("mysql"));
        assertEquals(MYSQL.getJdbcUrl(),
                environment.getProperty("spring.datasource.url"));
        try (Connection connection = dataSource.getConnection()) {
            assertTrue(connection.isValid(2));
        }
        assertNotNull(entityManagerFactory);
        assertNotNull(flyway);
        assertEquals("validate",
                environment.getProperty("spring.jpa.hibernate.ddl-auto"));
        assertEquals(1, applicationContext.getBeansOfType(
                AssetRepository.class).size());
        assertEquals(1, applicationContext.getBeansOfType(
                AssetRequestRepository.class).size());
        assertEquals(1, applicationContext.getBeansOfType(
                AssetCategoryRepository.class).size());
        assertTrue(assetRepository instanceof JpaAssetRepository);
        assertTrue(assetRequestRepository instanceof JpaAssetRequestRepository);
        assertTrue(assetCategoryRepository instanceof JpaAssetCategoryRepository);
        assertTrue(applicationContext.getBeansOfType(
                InMemoryAssetRepository.class).isEmpty());
        assertTrue(applicationContext.getBeansOfType(
                InMemoryAssetRequestRepository.class).isEmpty());
        assertTrue(applicationContext.getBeansOfType(
                InMemoryAssetCategoryRepository.class).isEmpty());
        assertEquals(1, applicationContext.getBeansOfType(
                SpringDataAssetRepository.class).size());
        assertEquals(1, applicationContext.getBeansOfType(
                SpringDataAssetCategoryRepository.class).size());
        assertNotNull(springDataAssetRepository);
        assertNotNull(springDataAssetCategoryRepository);
        assertEquals(
                List.of("1", "2", "3", "4", "5", "6", "7", "8", "9"),
                Arrays.stream(flyway.info().applied())
                        .map(info -> info.getVersion().getVersion())
                        .toList()
        );
        assertTrue(tableExists("asset_category"));
        assertTrue(tableExists("asset"));
        assertTrue(tableExists("app_user"));
        assertTrue(tableExists("assignment"));
        assertTrue(tableExists("asset_request"));
        assertTrue(tableExists("warranty"));
        assertTrue(tableExists("maintenance"));
        assertEquals(26, categoryCount());
        assertTrue(categoryExists("Peripheral"));
        assertEquals(26, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM app_user WHERE role = 'EMPLOYEE'",
                Integer.class));
        assertEquals("Avery Adams",
                employeeRepository.findEmployeeById(1).orElseThrow().getName());
        assertTrue(employeeRepository.findEmployeeById(27).isEmpty());
        assertNotNull(springDataAssignmentRepository);
        assertNotNull(springDataAssetRequestRepository);
        assertNotNull(springDataAppUserRepository);

        assertTextWhitespaceConstraintsAreEnforced();
        assertAssetConstraintsAreEnforced();
        assertJPAAssetPersistenceIsMapped();
        assertCategoryLookupAndUnknownCategoryBehavior();
        assertServiceRunsInsideSpringTransaction();
        assertDuplicateConstraintTranslationIsNarrow();
    }

    @Test
    void assetRequestPersistenceGeneratesIdsSupportsLegacyFieldsAndQueries() {
        Asset asset = createLifecycleTestAsset("REQUEST-PERSIST");
        AssetRequest created = assetRequestService.submitRequest(
                1,
                asset.getId(),
                "Required for scheduled work",
                java.time.LocalDate.now().plusDays(7)
        );

        assertNotNull(created.getRequestId());
        assertTrue(created.getRequestId() > 0);
        AssetRequest retrieved = assetRequestRepository
                .findByRequestId(created.getRequestId())
                .orElseThrow();
        assertEquals(1, retrieved.getEmployeeId());
        assertEquals(asset.getId(), retrieved.getAssetId());
        assertEquals(AssetRequest.Status.PENDING, retrieved.getStatus());
        assertEquals("Required for scheduled work", retrieved.getJustification());
        assertEquals(List.of(created.getRequestId()),
                assetRequestRepository.findByEmployeeId(1).stream()
                        .map(AssetRequest::getRequestId)
                        .filter(created.getRequestId()::equals)
                        .toList());
        assertTrue(assetRequestRepository.findPendingRequests().stream()
                .anyMatch(request ->
                        request.getRequestId().equals(created.getRequestId())));

        created.approve(
                1,
                java.time.Instant.parse("2026-12-17T13:00:00Z")
        );
        assertTrue(assetRequestRepository.saveDecisionIfPending(created));
        assertFalse(assetRequestRepository.saveDecisionIfPending(created));
        AssetRequest decided = assetRequestRepository
                .findByRequestId(created.getRequestId())
                .orElseThrow();
        assertEquals(AssetRequest.Status.APPROVED, decided.getStatus());
        assertEquals(1, decided.getDecisionManagerId());
        assertEquals(
                java.time.Instant.parse("2026-12-17T13:00:00Z"),
                decided.getDecisionAt()
        );

        AssetRequest rejected = assetRequestService.submitRequest(
                1,
                asset.getId(),
                "Another request for the same available asset",
                java.time.LocalDate.now().plusDays(8)
        );
        rejected.reject(
                1,
                java.time.Instant.parse("2026-12-17T14:00:00Z"),
                "Request declined for this cycle"
        );
        assertTrue(assetRequestRepository.saveDecisionIfPending(rejected));
        AssetRequest persistedRejection = assetRequestRepository
                .findByRequestId(rejected.getRequestId())
                .orElseThrow();
        assertEquals(AssetRequest.Status.REJECTED, persistedRejection.getStatus());
        assertEquals(1, persistedRejection.getDecisionManagerId());
        assertEquals(
                java.time.Instant.parse("2026-12-17T14:00:00Z"),
                persistedRejection.getDecisionAt()
        );
        assertEquals("Request declined for this cycle",
                persistedRejection.getRejectionReason());

        AssetRequest legacy = AssetRequest.restoreLegacyWithoutId(
                asset.getId(),
                1,
                java.time.LocalDate.of(2020, 1, 1),
                null,
                null,
                AssetRequest.Status.APPROVED,
                null,
                null,
                null
        );
        AssetRequest restoredLegacy = assetRequestRepository.save(legacy);
        assertNotNull(restoredLegacy.getRequestId());
        assertNull(restoredLegacy.getJustification());
        assertNull(restoredLegacy.getRequiredByDate());
        assertNull(restoredLegacy.getDecisionManagerId());
        assertNull(restoredLegacy.getDecisionAt());
        assertNull(restoredLegacy.getRejectionReason());
        assertEquals(AssetRequest.Status.APPROVED, restoredLegacy.getStatus());
    }

    @Test
    void assetRequestDecisionServiceValidatesManagerAndPersistsLinkedAssignment() {
        int managerId = createManager();
        assertEquals(
                UserRoleLookup.Role.IT_ASSET_MANAGER,
                userRoleLookup.findRoleByUserId(managerId).orElseThrow()
        );

        Asset approvalAsset = createLifecycleTestAsset("REQUEST-APPROVAL");
        AssetRequest approvalRequest = assetRequestService.submitRequest(
                1,
                approvalAsset.getId(),
                "Required for scheduled work",
                java.time.LocalDate.now().plusDays(5)
        );

        assertThrows(ValidationException.class,
                () -> assetRequestService.approveRequest(
                        approvalRequest.getRequestId(),
                        999_999
                ));
        assertThrows(ValidationException.class,
                () -> assetRequestService.approveRequest(
                        approvalRequest.getRequestId(),
                        1
                ));
        assertEquals(AssetRequest.Status.PENDING,
                assetRequestRepository.findByRequestId(
                        approvalRequest.getRequestId()
                ).orElseThrow().getStatus());

        AtomicBoolean requestDecisionTransactionActive =
                new AtomicBoolean();
        doAnswer(invocation -> {
            requestDecisionTransactionActive.set(
                    TransactionSynchronizationManager
                            .isActualTransactionActive()
            );
            return invocation.callRealMethod();
        }).when(assetRequestRepository)
                .saveDecisionIfPending(any(AssetRequest.class));
        AssetRequest approved;
        try {
            approved = assetRequestService.approveRequest(
                    approvalRequest.getRequestId(),
                    managerId
            );
        } finally {
            reset(assetRequestRepository);
        }
        assertTrue(requestDecisionTransactionActive.get());
        assertEquals(AssetRequest.Status.APPROVED, approved.getStatus());
        assertEquals(managerId, approved.getDecisionManagerId());
        assertNotNull(approved.getDecisionAt());
        assertEquals(Asset.STATUS_ASSIGNED,
                assetRepository.findById(approvalAsset.getId())
                        .orElseThrow().getStatus());
        Integer assignmentId = jdbcTemplate.queryForObject(
                "SELECT assignment_id FROM assignment WHERE request_id = ?",
                Integer.class,
                approvalRequest.getRequestId()
        );
        assertNotNull(assignmentId);
        assertEquals(approvalRequest.getRequestId(),
                assignmentRepository.findById(assignmentId)
                        .orElseThrow().getAssetRequestId());

        Asset rejectionAsset = createLifecycleTestAsset("REQUEST-REJECTION");
        AssetRequest rejectionRequest = assetRequestService.submitRequest(
                1,
                rejectionAsset.getId(),
                "Required for later work",
                java.time.LocalDate.now().plusDays(8)
        );
        AssetRequest rejected = assetRequestService.rejectRequest(
                rejectionRequest.getRequestId(),
                managerId,
                "Not needed this quarter"
        );
        assertEquals(AssetRequest.Status.REJECTED, rejected.getStatus());
        assertEquals(managerId, rejected.getDecisionManagerId());
        assertNotNull(rejected.getDecisionAt());
        assertEquals("Not needed this quarter", rejected.getRejectionReason());
        assertEquals(Asset.STATUS_AVAILABLE,
                assetRepository.findById(rejectionAsset.getId())
                        .orElseThrow().getStatus());
        assertEquals(0, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM assignment WHERE request_id = ?",
                Integer.class,
                rejectionRequest.getRequestId()
        ));
    }

    @Test
    void failedRequestAssignmentCreationRollsBackRequestAndAssetChanges() {
        int managerId = createManager();
        Asset asset = createLifecycleTestAsset("REQUEST-ASSIGN-ROLLBACK");
        AssetRequest request = assetRequestService.submitRequest(
                1,
                asset.getId(),
                "Rollback assignment test",
                java.time.LocalDate.now().plusDays(4)
        );
        doThrow(new IllegalStateException("Injected assignment failure"))
                .when(assignmentRepositorySpy)
                .create(any(AssignmentDraft.class));

        try {
            assertThrows(RuntimeException.class,
                    () -> assetRequestService.approveRequest(
                            request.getRequestId(),
                            managerId
                    ));
        } finally {
            reset(assignmentRepositorySpy);
        }

        assertEquals(AssetRequest.Status.PENDING,
                assetRequestRepository.findByRequestId(request.getRequestId())
                        .orElseThrow().getStatus());
        assertEquals(Asset.STATUS_AVAILABLE,
                assetRepository.findById(asset.getId()).orElseThrow().getStatus());
        assertEquals(0, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM assignment WHERE request_id = ?",
                Integer.class,
                request.getRequestId()
        ));
    }

    @Test
    void failedRequestDecisionPersistenceRollsBackAssetClaim() {
        int managerId = createManager();
        Asset asset = createLifecycleTestAsset("REQUEST-DECISION-ROLLBACK");
        AssetRequest request = assetRequestService.submitRequest(
                1,
                asset.getId(),
                "Rollback decision test",
                java.time.LocalDate.now().plusDays(4)
        );
        doAnswer(invocation -> {
            invocation.callRealMethod();
            throw new IllegalStateException("Injected decision persistence failure");
        }).when(assetRequestRepository)
                .saveDecisionIfPending(any(AssetRequest.class));

        try {
            assertThrows(RuntimeException.class,
                    () -> assetRequestService.approveRequest(
                            request.getRequestId(),
                            managerId
                    ));
        } finally {
            reset(assetRequestRepository);
        }

        AssetRequest unchanged = assetRequestRepository
                .findByRequestId(request.getRequestId())
                .orElseThrow();
        assertEquals(AssetRequest.Status.PENDING, unchanged.getStatus());
        assertNull(unchanged.getDecisionManagerId());
        assertNull(unchanged.getDecisionAt());
        assertEquals(Asset.STATUS_AVAILABLE,
                assetRepository.findById(asset.getId()).orElseThrow().getStatus());
        assertEquals(0, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM assignment WHERE request_id = ?",
                Integer.class,
                request.getRequestId()
        ));
    }

    @Test
    void concurrentApprovalsCreateOnlyOneRequestLinkedAssignment()
            throws Exception {
        int managerId = createManager();
        Asset asset = createLifecycleTestAsset("REQUEST-CONCURRENT");
        AssetRequest request = assetRequestService.submitRequest(
                1,
                asset.getId(),
                "Concurrent decision test",
                java.time.LocalDate.now().plusDays(4)
        );
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            Future<Boolean> first = executor.submit(
                    () -> tryApproveRequest(start, request.getRequestId(), managerId));
            Future<Boolean> second = executor.submit(
                    () -> tryApproveRequest(start, request.getRequestId(), managerId));
            start.countDown();

            assertEquals(1, (first.get() ? 1 : 0) + (second.get() ? 1 : 0));
            assertEquals(AssetRequest.Status.APPROVED,
                    assetRequestRepository.findByRequestId(request.getRequestId())
                            .orElseThrow().getStatus());
            assertEquals(1, jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM assignment WHERE request_id = ?",
                    Integer.class,
                    request.getRequestId()
            ));
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void competingApprovalAndRejectionPersistOnlyOneDecision()
            throws Exception {
        int managerId = createManager();
        Asset asset = createLifecycleTestAsset("REQUEST-DECISION-RACE");
        AssetRequest request = assetRequestService.submitRequest(
                1,
                asset.getId(),
                "Competing decision test",
                java.time.LocalDate.now().plusDays(4)
        );
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            Future<Boolean> approval = executor.submit(
                    () -> tryApproveRequest(start, request.getRequestId(), managerId));
            Future<Boolean> rejection = executor.submit(() -> {
                start.await();
                try {
                    assetRequestService.rejectRequest(
                            request.getRequestId(),
                            managerId,
                            "Competing rejection"
                    );
                    return true;
                } catch (com.iams.exception.AssetRequestConflictException conflict) {
                    return false;
                }
            });
            start.countDown();

            assertEquals(1, (approval.get() ? 1 : 0) + (rejection.get() ? 1 : 0));
            AssetRequest decided = assetRequestRepository
                    .findByRequestId(request.getRequestId())
                    .orElseThrow();
            int assignmentCount = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM assignment WHERE request_id = ?",
                    Integer.class,
                    request.getRequestId()
            );
            if (decided.getStatus() == AssetRequest.Status.APPROVED) {
                assertEquals(1, assignmentCount);
                assertEquals(Asset.STATUS_ASSIGNED,
                        assetRepository.findById(asset.getId())
                                .orElseThrow().getStatus());
            } else {
                assertEquals(AssetRequest.Status.REJECTED, decided.getStatus());
                assertEquals(0, assignmentCount);
                assertEquals(Asset.STATUS_AVAILABLE,
                        assetRepository.findById(asset.getId())
                                .orElseThrow().getStatus());
            }
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void assetRequestForeignKeysRejectUnknownAssetAndEmployee() {
        Asset validAsset = createLifecycleTestAsset("REQUEST-FK");
        AssetRequestEntity missingAsset = new AssetRequestEntity(
                null,
                springDataAssetRepository.getReferenceById(Long.MAX_VALUE),
                springDataAppUserRepository.findById(1L).orElseThrow(),
                java.time.LocalDate.now(),
                "Valid justification",
                java.time.LocalDate.now().plusDays(1),
                AssetRequest.Status.PENDING,
                null,
                null,
                null
        );
        assertThrows(DataIntegrityViolationException.class,
                () -> springDataAssetRequestRepository.saveAndFlush(missingAsset));

        AssetRequestEntity missingEmployee = new AssetRequestEntity(
                null,
                springDataAssetRepository.getReferenceById(validAsset.getId()),
                springDataAppUserRepository.getReferenceById(Long.MAX_VALUE),
                java.time.LocalDate.now(),
                "Valid justification",
                java.time.LocalDate.now().plusDays(1),
                AssetRequest.Status.PENDING,
                null,
                null,
                null
        );
        assertThrows(DataIntegrityViolationException.class,
                () -> springDataAssetRequestRepository.saveAndFlush(missingEmployee));
    }

    @Test
    void assignmentRequestReferenceIsOptionalAndUnique() {
        Asset requestedAsset = createLifecycleTestAsset("REQUEST-LINK-A");
        Asset otherAsset = createLifecycleTestAsset("REQUEST-LINK-B");
        Asset thirdAsset = createLifecycleTestAsset("REQUEST-LINK-C");
        AssetRequest request = assetRequestService.submitRequest(
                1,
                requestedAsset.getId(),
                "Required for request-linked assignment",
                java.time.LocalDate.now().plusDays(3)
        );
        AssetRequestEntity requestEntity = springDataAssetRequestRepository
                .findById(request.getRequestId())
                .orElseThrow();
        AppUserEntity employee = springDataAppUserRepository
                .findByIdAndRole(1L, "EMPLOYEE")
                .orElseThrow();

        var noRequestAssignment = assignmentRepository.create(
                new AssignmentDraft(
                        thirdAsset.getId(),
                        1,
                        java.time.LocalDate.now()
                )
        );
        assertNull(springDataAssignmentRepository
                .findById(noRequestAssignment.getAssignmentId())
                .orElseThrow()
                .getAssetRequest());

        springDataAssignmentRepository.saveAndFlush(new AssignmentEntity(
                springDataAssetRepository.getReferenceById(requestedAsset.getId()),
                employee,
                java.time.LocalDate.now(),
                requestEntity
        ));
        assertThrows(DataIntegrityViolationException.class,
                () -> springDataAssignmentRepository.saveAndFlush(
                        new AssignmentEntity(
                                springDataAssetRepository.getReferenceById(
                                        otherAsset.getId()
                                ),
                                employee,
                                java.time.LocalDate.now(),
                                requestEntity
                        )
                ));
    }

    @Test
    void assignmentAndReturnPersistWithGeneratedIdAndHistory()
            throws Exception {
        Asset asset = assetService.registerAsset(
                "ASSIGNMENT-MYSQL-001",
                "Assignment Integration Asset",
                "Laptop"
        );

        AtomicBoolean assignmentTransactionActive = new AtomicBoolean();
        doAnswer(invocation -> {
            assignmentTransactionActive.set(
                    TransactionSynchronizationManager
                            .isActualTransactionActive()
            );
            return invocation.callRealMethod();
        }).when(employeeRepositorySpy).findEmployeeById(1);
        var assignment = assignmentService.assignAsset(asset.getId(), 1);
        assertTrue(assignmentTransactionActive.get());
        assertTrue(assignment.getAssignmentId() > 0);
        assertEquals(asset.getId(), assignment.getAssetId());
        assertEquals(1, assignment.getEmployeeId());
        assertNull(assignment.getReturnDate());
        assertEquals(Asset.STATUS_ASSIGNED,
                assetRepository.findById(asset.getId()).orElseThrow().getStatus());

        var persisted = assignmentRepository.findById(
                assignment.getAssignmentId()
        ).orElseThrow();
        assertEquals(assignment.getAssignmentId(), persisted.getAssignmentId());
        assertEquals(assignment.getAssignmentDate(), persisted.getAssignmentDate());
        assertTrue(assignmentRepository.findActiveByAssetId(asset.getId())
                .isPresent());

        var returned = assignmentService.returnAsset(assignment.getAssignmentId());
        assertNotNull(returned.getReturnDate());
        assertEquals(Asset.STATUS_AVAILABLE,
                assetRepository.findById(asset.getId()).orElseThrow().getStatus());
        assertTrue(assignmentRepository.findActiveByAssetId(asset.getId())
                .isEmpty());

        var secondAssignment = assignmentService.assignAsset(asset.getId(), 2);
        assertTrue(secondAssignment.getAssignmentId()
                > assignment.getAssignmentId());
        assertEquals(2, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM assignment WHERE asset_id = ?",
                Integer.class,
                asset.getId()
        ));
    }

    @Test
    @Transactional
    void assetStatusBulkUpdatesClearPersistenceContext() {
        Asset asset = createLifecycleTestAsset("STATUS-CONTEXT");
        AssetEntity managed = entityManager.find(AssetEntity.class, asset.getId());
        assertNotNull(managed);

        assertTrue(assetRepository.claimIfAvailable(asset.getId()));
        assertFalse(entityManager.contains(managed));
        managed = entityManager.find(AssetEntity.class, asset.getId());
        assertEquals(Asset.STATUS_ASSIGNED, managed.getStatus());

        assertTrue(assetRepository.makeAvailableIfAssigned(asset.getId()));
        assertFalse(entityManager.contains(managed));
        managed = entityManager.find(AssetEntity.class, asset.getId());
        assertEquals(Asset.STATUS_AVAILABLE, managed.getStatus());

        assertTrue(assetRepository.markForMaintenanceIfAvailable(asset.getId()));
        assertFalse(entityManager.contains(managed));
        managed = entityManager.find(AssetEntity.class, asset.getId());
        assertEquals(Asset.STATUS_MAINTENANCE, managed.getStatus());

        assertTrue(assetRepository.makeAvailableIfInMaintenance(asset.getId()));
        assertFalse(entityManager.contains(managed));
        managed = entityManager.find(AssetEntity.class, asset.getId());
        assertEquals(Asset.STATUS_AVAILABLE, managed.getStatus());
    }

    @Test
    void assetPaginationUsesDatabasePageableAndDeterministicSorting() {
        Asset first = assetService.registerAsset(
                "PAGINATION-MYSQL-001",
                "Pagination MySQL One",
                "Laptop"
        );
        Asset second = assetService.registerAsset(
                "PAGINATION-MYSQL-002",
                "Pagination MySQL Two",
                "Laptop"
        );
        reset(springDataAssetRepository);

        AssetPageResult page = assetService.listAssets(new AssetPageRequest(
                0,
                2,
                List.of(new AssetSort(
                        AssetSort.Property.ID,
                        AssetSort.Direction.DESC
                ))
        ));

        assertEquals(List.of(second.getId(), first.getId()),
                page.content().stream().map(Asset::getId).toList());
        assertEquals(2, page.content().size());
        for (AssetSort.Property property : AssetSort.Property.values()) {
            AssetPageResult sorted = assetService.listAssets(
                    new AssetPageRequest(
                            0,
                            2,
                            List.of(new AssetSort(
                                    property,
                                    AssetSort.Direction.ASC
                            ))
                    )
            );
            assertEquals(2, sorted.content().size());
        }
        assetService.listAssets(new AssetPageRequest(
                0,
                2,
                List.of(
                        new AssetSort(
                                AssetSort.Property.NAME,
                                AssetSort.Direction.ASC
                        ),
                        new AssetSort(
                                AssetSort.Property.ID,
                                AssetSort.Direction.DESC
                        )
                )
        ));
        org.mockito.Mockito.verify(
                springDataAssetRepository,
                org.mockito.Mockito.atLeastOnce()
        )
                .findAll(org.mockito.ArgumentMatchers.any(Pageable.class));
    }

    @Test
    void warrantyPersistsAndEnforcesOneWarrantyPerAsset() {
        Asset asset = createLifecycleTestAsset("WARRANTY");
        Warranty warranty = warrantyService.registerWarranty(
                asset.getId(),
                java.time.LocalDate.now().plusDays(90)
        );

        assertTrue(warranty.getWarrantyId() > 0);
        assertEquals(asset.getId(), warranty.getAssetId());
        assertEquals(warranty.getWarrantyId(),
                warrantyService.getWarranty(warranty.getWarrantyId())
                        .getWarrantyId());
        assertEquals(warranty.getExpiryDate(),
                warrantyRepository.findByAssetId(asset.getId())
                        .orElseThrow().getExpiryDate());
        assertEquals(1, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM warranty WHERE asset_id = ?",
                Integer.class,
                asset.getId()
        ));

        assertThrows(
                WarrantyConflictException.class,
                () -> warrantyService.registerWarranty(
                        asset.getId(),
                        java.time.LocalDate.now().plusDays(120)
                )
        );
        assertThrows(
                org.springframework.dao.DataAccessException.class,
                () -> jdbcTemplate.update(
                        "INSERT INTO warranty (asset_id, expiry_date) "
                                + "VALUES (?, ?)",
                        asset.getId(),
                        java.time.LocalDate.now().plusDays(150)
                )
        );
        assertThrows(
                AssetNotFoundException.class,
                () -> warrantyService.registerWarranty(
                        Long.MAX_VALUE,
                        java.time.LocalDate.now().plusDays(30)
                )
        );
        assertThrows(
                org.springframework.dao.DataAccessException.class,
                () -> jdbcTemplate.update(
                        "INSERT INTO warranty (asset_id, expiry_date) "
                                + "VALUES (?, CURRENT_DATE)",
                        Long.MAX_VALUE
                )
        );
        assertThrows(
                ValidationException.class,
                () -> warrantyService.registerWarranty(asset.getId(), null)
        );
    }

    @Test
    void maintenancePersistsHistoryAndAllowsMultipleRecordsPerAsset() {
        Asset asset = createLifecycleTestAsset("MAINTENANCE");
        AtomicBoolean transactionActive = new AtomicBoolean();
        doAnswer(invocation -> {
            transactionActive.set(
                    TransactionSynchronizationManager
                            .isActualTransactionActive()
            );
            return invocation.callRealMethod();
        }).when(maintenanceRepositorySpy).create(any(Maintenance.class));

        Maintenance first = maintenanceService.recordMaintenance(
                asset.getId(),
                "Replace cooling fan"
        );
        assertTrue(transactionActive.get());
        assertTrue(first.getMaintenanceId() > 0);
        assertEquals("Replace cooling fan", first.getDescription());
        assertEquals(Maintenance.STATUS_IN_PROGRESS, first.getStatus());
        assertEquals(Asset.STATUS_MAINTENANCE,
                assetRepository.findById(asset.getId()).orElseThrow().getStatus());
        assertThrows(
                MaintenanceConflictException.class,
                () -> maintenanceService.recordMaintenance(
                        asset.getId(),
                        "A second concurrent maintenance"
                )
        );

        jdbcTemplate.update(
                "UPDATE asset SET status = 'AVAILABLE' WHERE asset_id = ?",
                asset.getId()
        );
        assertThrows(
                MaintenanceConflictException.class,
                () -> maintenanceService.completeMaintenance(
                        first.getMaintenanceId())
        );
        jdbcTemplate.update(
                "UPDATE asset SET status = 'MAINTENANCE' WHERE asset_id = ?",
                asset.getId()
        );

        Maintenance completed = maintenanceService.completeMaintenance(
                first.getMaintenanceId()
        );
        assertEquals(Maintenance.STATUS_COMPLETED, completed.getStatus());
        assertEquals(Asset.STATUS_AVAILABLE,
                assetRepository.findById(asset.getId()).orElseThrow().getStatus());

        Maintenance second = maintenanceService.recordMaintenance(
                asset.getId(),
                "Replace battery"
        );
        assertTrue(second.getMaintenanceId() > first.getMaintenanceId());
        assertEquals(2, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM maintenance WHERE asset_id = ?",
                Integer.class,
                asset.getId()
        ));
        assertEquals(Maintenance.STATUS_COMPLETED,
                maintenanceService.getMaintenance(first.getMaintenanceId())
                        .getStatus());
        assertEquals(Maintenance.STATUS_IN_PROGRESS,
                maintenanceRepository.findById(second.getMaintenanceId())
                        .orElseThrow().getStatus());

        assertThrows(
                MaintenanceConflictException.class,
                () -> maintenanceService.completeMaintenance(
                        first.getMaintenanceId())
        );
        assertThrows(
                AssetNotFoundException.class,
                () -> maintenanceService.recordMaintenance(
                        Long.MAX_VALUE,
                        "Invalid asset"
                )
        );
        assertThrows(
                org.springframework.dao.DataAccessException.class,
                () -> jdbcTemplate.update(
                        "INSERT INTO maintenance "
                                + "(asset_id, description, maintenance_date, status) "
                                + "VALUES (?, ?, CURRENT_DATE, 'IN_PROGRESS')",
                        Long.MAX_VALUE,
                        "Invalid asset"
                )
        );
        assertThrows(
                org.springframework.dao.DataAccessException.class,
                () -> jdbcTemplate.update(
                        "INSERT INTO maintenance "
                                + "(asset_id, description, maintenance_date, status) "
                                + "VALUES (?, ' ', CURRENT_DATE, 'IN_PROGRESS')",
                        asset.getId()
                )
        );
        assertThrows(
                org.springframework.dao.DataAccessException.class,
                () -> jdbcTemplate.update(
                        "INSERT INTO maintenance "
                                + "(asset_id, description, maintenance_date, status) "
                                + "VALUES (?, 'Invalid status', CURRENT_DATE, 'CANCELLED')",
                        asset.getId()
                )
        );
        assertThrows(
                ValidationException.class,
                () -> maintenanceService.recordMaintenance(asset.getId(), " ")
        );
        assertThrows(
                ValidationException.class,
                () -> maintenanceService.recordMaintenance(
                        asset.getId(),
                        "x".repeat(501)
                )
        );
    }

    @Test
    void maintenanceCannotStartForAnAssignedAsset() {
        Asset asset = createLifecycleTestAsset("MAINTENANCE-ASSIGNED");
        var assignment = assignmentService.assignAsset(asset.getId(), 1);

        assertThrows(
                MaintenanceConflictException.class,
                () -> maintenanceService.recordMaintenance(
                        asset.getId(),
                        "Should be rejected while assigned"
                )
        );

        assignmentService.returnAsset(assignment.getAssignmentId());
        assertEquals(0, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM maintenance WHERE asset_id = ?",
                Integer.class,
                asset.getId()
        ));
    }

    @Test
    void failedMaintenanceWriteRollsBackAssetState() {
        Asset asset = createLifecycleTestAsset("MAINTENANCE-ROLLBACK");
        doThrow(new IllegalStateException("Injected maintenance write failure"))
                .when(maintenanceRepositorySpy)
                .create(any(Maintenance.class));

        try {
            assertThrows(
                    org.springframework.dao.DataAccessException.class,
                    () -> maintenanceService.recordMaintenance(
                            asset.getId(),
                            "Failure test maintenance"
                    )
            );
        } finally {
            reset(maintenanceRepositorySpy);
        }

        assertEquals(Asset.STATUS_AVAILABLE,
                assetRepository.findById(asset.getId()).orElseThrow().getStatus());
        assertEquals(0, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM maintenance WHERE asset_id = ?",
                Integer.class,
                asset.getId()
        ));
    }

    @Test
    void failedAssignmentAndReturnWritesRollBackBothDatabaseChanges() {
        Asset assignmentAsset = assetService.registerAsset(
                "ASSIGNMENT-ROLLBACK-001",
                "Assignment Rollback Asset",
                "Laptop"
        );
        doThrow(new IllegalStateException("Injected assignment insert failure"))
                .when(assignmentRepositorySpy).create(any(AssignmentDraft.class));

        assertThrows(
                org.springframework.dao.DataAccessException.class,
                () -> assignmentService.assignAsset(assignmentAsset.getId(), 1)
        );
        reset(assignmentRepositorySpy);
        assertEquals(Asset.STATUS_AVAILABLE,
                assetRepository.findById(assignmentAsset.getId())
                        .orElseThrow().getStatus());
        assertTrue(assignmentRepository.findActiveByAssetId(
                assignmentAsset.getId()).isEmpty());

        Asset returnAsset = assetService.registerAsset(
                "ASSIGNMENT-RETURN-ROLLBACK-001",
                "Return Rollback Asset",
                "Laptop"
        );
        var assignment = assignmentService.assignAsset(returnAsset.getId(), 1);
        doThrow(new IllegalStateException("Injected return write failure"))
                .when(assignmentRepositorySpy)
                .recordReturn(org.mockito.ArgumentMatchers.eq(
                        assignment.getAssignmentId()),
                        org.mockito.ArgumentMatchers.any());

        assertThrows(
                org.springframework.dao.DataAccessException.class,
                () -> assignmentService.returnAsset(assignment.getAssignmentId())
        );
        reset(assignmentRepositorySpy);
        assertEquals(Asset.STATUS_ASSIGNED,
                assetRepository.findById(returnAsset.getId())
                        .orElseThrow().getStatus());
        assertNull(assignmentRepository.findById(
                assignment.getAssignmentId()).orElseThrow().getReturnDate());
    }

    @Test
    void genuineDatabaseWriteFailuresRollBackAssignmentAndReturn() {
        Asset assignmentAsset = assetService.registerAsset(
                "ASSIGNMENT-SQL-ROLLBACK-001",
                "SQL Assignment Rollback Asset",
                "Laptop"
        );
        jdbcTemplate.update(
                "UPDATE app_user SET role = 'ADMIN' WHERE user_id = 1"
        );
        doAnswer(invocation -> Optional.of(new Employee(
                1,
                "Avery Adams",
                "avery.adams@example.com"
        ))).when(employeeRepositorySpy).findEmployeeById(1);
        try {
            assertThrows(
                    RuntimeException.class,
                    () -> assignmentService.assignAsset(
                            assignmentAsset.getId(), 1)
            );
        } finally {
            reset(employeeRepositorySpy);
            jdbcTemplate.update(
                    "UPDATE app_user SET role = 'EMPLOYEE' WHERE user_id = 1"
            );
        }
        assertEquals(Asset.STATUS_AVAILABLE,
                assetRepository.findById(assignmentAsset.getId())
                        .orElseThrow().getStatus());
        assertTrue(assignmentRepository.findActiveByAssetId(
                assignmentAsset.getId()).isEmpty());

        Asset returnAsset = assetService.registerAsset(
                "ASSIGNMENT-SQL-RETURN-001",
                "SQL Return Rollback Asset",
                "Laptop"
        );
        var assignment = assignmentService.assignAsset(returnAsset.getId(), 1);
        jdbcTemplate.update(
                "UPDATE assignment SET assignment_date = '2099-01-01' "
                        + "WHERE assignment_id = ?",
                assignment.getAssignmentId()
        );

        assertThrows(
                org.springframework.dao.DataAccessException.class,
                () -> assignmentService.returnAsset(assignment.getAssignmentId())
        );
        assertEquals(Asset.STATUS_ASSIGNED,
                assetRepository.findById(returnAsset.getId())
                        .orElseThrow().getStatus());
        assertNull(assignmentRepository.findById(
                        assignment.getAssignmentId())
                .orElseThrow().getReturnDate());
    }

    @Test
    void concurrentAssignmentAttemptsAllowExactlyOneWinner() throws Exception {
        Asset asset = assetService.registerAsset(
                "ASSIGNMENT-CONCURRENT-001",
                "Concurrent Assignment Asset",
                "Laptop"
        );
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            Future<Boolean> first = executor.submit(() -> tryAssign(
                    start, asset.getId(), 1));
            Future<Boolean> second = executor.submit(() -> tryAssign(
                    start, asset.getId(), 2));
            start.countDown();

            int successes = (first.get() ? 1 : 0) + (second.get() ? 1 : 0);
            assertEquals(1, successes);
            assertEquals(1, jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM assignment "
                            + "WHERE asset_id = ? AND return_date IS NULL",
                    Integer.class,
                    asset.getId()
            ));
            assertEquals(Asset.STATUS_ASSIGNED,
                    assetRepository.findById(asset.getId())
                            .orElseThrow().getStatus());
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void assignmentRejectsMissingAssetAndNonEmployeeAndDatabaseEnforcesConstraints() {
        assertTrue(employeeRepository.findEmployeeById(999).isEmpty());
        assertThrows(
                com.iams.exception.AssetNotFoundException.class,
                () -> assignmentService.assignAsset(9_000_000L, 1)
        );
        Asset asset = assetService.registerAsset(
                "ASSIGNMENT-ELIGIBILITY-001",
                "Eligibility Asset",
                "Laptop"
        );
        jdbcTemplate.update(
                "INSERT INTO app_user (user_id, name, email, role) "
                        + "VALUES (?, ?, ?, ?)",
                1_000L,
                "Test Administrator",
                "test.administrator@example.com",
                "ADMIN"
        );
        try {
            assertThrows(
                    com.iams.exception.AssetNotFoundException.class,
                    () -> assignmentService.assignAsset(asset.getId(), 1_000)
            );
        } finally {
            jdbcTemplate.update(
                    "DELETE FROM app_user WHERE user_id = ?",
                    1_000L
            );
        }

        assertThrows(
                org.springframework.dao.DataAccessException.class,
                () -> jdbcTemplate.update(
                        "INSERT INTO assignment "
                                + "(asset_id, employee_id, assignment_date) "
                                + "VALUES (?, ?, CURRENT_DATE)",
                        asset.getId(),
                        999_999L
                )
        );

        var active = assignmentService.assignAsset(asset.getId(), 1);
        assertThrows(
                org.springframework.dao.DataAccessException.class,
                () -> jdbcTemplate.update(
                        "INSERT INTO assignment "
                                + "(asset_id, employee_id, assignment_date) "
                                + "VALUES (?, ?, CURRENT_DATE)",
                        asset.getId(),
                        2L
                )
        );
        AssignmentConflictException conflict = assertThrows(
                AssignmentConflictException.class,
                () -> assignmentRepository.create(new AssignmentDraft(
                        asset.getId(),
                        2,
                        java.time.LocalDate.now()
                ))
        );
        assertTrue(conflict.getMessage().contains("active assignment"));
        assertTrue(active.getAssignmentId() > 0);

        jdbcTemplate.update(
                "INSERT INTO app_user (user_id, name, email, role) "
                        + "VALUES (?, ?, ?, ?)",
                1_001L,
                "Trigger Administrator",
                "trigger.administrator@example.com",
                "ADMIN"
        );
        jdbcTemplate.update(
                "INSERT INTO app_user (user_id, name, email, role) "
                        + "VALUES (?, ?, ?, ?)",
                1_002L,
                "Trigger Employee",
                "trigger.employee@example.com",
                "EMPLOYEE"
        );
        try {
            Asset triggerAsset = assetService.registerAsset(
                    "ASSIGNMENT-TRIGGER-001",
                    "Trigger Asset",
                    "Laptop"
            );
            assertThrows(
                    org.springframework.dao.DataAccessException.class,
                    () -> jdbcTemplate.update(
                            "INSERT INTO assignment "
                                    + "(asset_id, employee_id, assignment_date) "
                                    + "VALUES (?, ?, CURRENT_DATE)",
                            triggerAsset.getId(),
                            1_001L
                    )
            );

            jdbcTemplate.update(
                    "INSERT INTO assignment "
                            + "(asset_id, employee_id, assignment_date) "
                            + "VALUES (?, ?, CURRENT_DATE)",
                    triggerAsset.getId(),
                    1_002L
            );
            assertEquals(1,
                    jdbcTemplate.queryForObject(
                            "SELECT COUNT(*) FROM assignment "
                                    + "WHERE asset_id = ? AND return_date IS NULL",
                            Integer.class,
                            triggerAsset.getId()
                    )
            );
        } finally {
            jdbcTemplate.update(
                    "DELETE FROM assignment WHERE employee_id IN (?, ?)",
                    1_001L,
                    1_002L
            );
            jdbcTemplate.update("DELETE FROM app_user WHERE user_id = ?", 1_002L);
            jdbcTemplate.update("DELETE FROM app_user WHERE user_id = ?", 1_001L);
        }
    }

    private int createManager() {
        String email = "request-manager-" + UUID.randomUUID() + "@example.test";
        jdbcTemplate.update(
                "INSERT INTO app_user (name, email, role) VALUES (?, ?, ?)",
                "Request Decision Manager",
                email,
                "IT_ASSET_MANAGER"
        );
        Long managerId = jdbcTemplate.queryForObject(
                "SELECT user_id FROM app_user WHERE email = ?",
                Long.class,
                email
        );
        return Math.toIntExact(managerId);
    }

    private boolean tryApproveRequest(
            CountDownLatch start,
            Long requestId,
            int managerId) throws Exception {
        start.await();
        try {
            assetRequestService.approveRequest(requestId, managerId);
            return true;
        } catch (com.iams.exception.AssetRequestConflictException conflict) {
            return false;
        }
    }

    private boolean tryAssign(
            CountDownLatch start,
            Long assetId,
            int employeeId) throws Exception {
        start.await();
        try {
            assignmentService.assignAsset(assetId, employeeId);
            return true;
        } catch (AssignmentConflictException | DataIntegrityViolationException exception) {
            return false;
        }
    }

    @Test
    void httpApiUsesMySqlPersistenceAndPreservesLongAssetIds()
            throws Exception {
        HttpResponse<String> created = httpPost(
                "/api/assets",
                """
                {"assetTag":"HTTP-MYSQL-001","name":"HTTP MySQL Laptop","category":"Laptop"}
                """
        );

        assertEquals(201, created.statusCode());
        assertTrue(created.headers().firstValue("Location").isPresent());
        String location = created.headers().firstValue("Location").orElseThrow();
        HttpResponse<String> retrieved = httpGet(URI.create(location).getPath());
        assertEquals(200, retrieved.statusCode());
        assertTrue(retrieved.body().contains("\"assetTag\":\"HTTP-MYSQL-001\""));
        assertTrue(retrieved.body().contains("\"status\":\"AVAILABLE\""));
        assertEquals(1, countAssetsWithTags("HTTP-MYSQL-001"));

        HttpResponse<String> categories = httpGet("/api/asset-categories");
        assertEquals(200, categories.statusCode());
        assertTrue(categories.body().contains("\"name\":\"Laptop\""));

        long largeId = (long) Integer.MAX_VALUE + 1L;
        jdbcTemplate.update(
                """
                INSERT INTO asset
                    (asset_id, asset_tag, asset_name, category_id, status)
                VALUES (?, ?, ?, ?, ?)
                """,
                largeId,
                "HTTP-MYSQL-LONG-ID",
                "Large ID Laptop",
                categoryId("Laptop"),
                Asset.STATUS_AVAILABLE
        );
        HttpResponse<String> largeAsset = httpGet(
                "/api/assets/" + largeId
        );
        assertEquals(200, largeAsset.statusCode());
        assertTrue(largeAsset.body().contains("\"id\":" + largeId));
        assertTrue(largeAsset.body().contains(
                "\"assetTag\":\"HTTP-MYSQL-LONG-ID\""));

        HttpResponse<String> assigned = httpPost(
                "/api/assets/" + largeId + "/assignments",
                "{\"employeeId\":1}"
        );
        assertEquals(201, assigned.statusCode());
        String assignmentLocation = assigned.headers()
                .firstValue("Location").orElseThrow();
        int assignmentId = Integer.parseInt(
                URI.create(assignmentLocation).getPath()
                        .substring(URI.create(assignmentLocation).getPath()
                                .lastIndexOf('/') + 1)
        );
        assertTrue(assigned.body().contains("\"assetId\":" + largeId));
        assertEquals(Asset.STATUS_ASSIGNED,
                assetRepository.findById(largeId).orElseThrow().getStatus());

        HttpResponse<String> returned = httpPost(
                "/api/assignments/" + assignmentId + "/return",
                null
        );
        assertEquals(200, returned.statusCode());
        assertTrue(returned.body().contains("\"returnDate\""));
        assertEquals(Asset.STATUS_AVAILABLE,
                assetRepository.findById(largeId).orElseThrow().getStatus());

        HttpResponse<String> repeated = httpPost(
                "/api/assignments/" + assignmentId + "/return",
                null
        );
        assertEquals(409, repeated.statusCode());

        HttpResponse<String> missingAssignment = httpPost(
                "/api/assignments/2147483647/return",
                null
        );
        assertEquals(404, missingAssignment.statusCode());
    }

    private void assertTextWhitespaceConstraintsAreEnforced() {
        for (String value : List.of("", " ", "\t", "\n")) {
            assertThrows(
                    org.springframework.dao.DataAccessException.class,
                    () -> jdbcTemplate.update(
                            "INSERT INTO asset_category (category_name) VALUES (?)",
                            value
                    )
            );
            assertThrows(
                    org.springframework.dao.DataAccessException.class,
                    () -> insertAsset(value, categoryId("Laptop"))
            );
            assertThrows(
                    org.springframework.dao.DataAccessException.class,
                    () -> insertAsset(
                            "VALID-TAG-" + value.hashCode(),
                            categoryId("Laptop"),
                            "AVAILABLE",
                            value
                    )
            );
        }

        jdbcTemplate.update(
                "INSERT INTO asset_category (category_name) VALUES (?)",
                "\tValid Category\n"
        );
        insertAsset(
                "\tMIGRATION-WHITESPACE\n",
                categoryId("Laptop"),
                "AVAILABLE",
                " \tIntegration Asset\n "
        );
    }

    private void assertAssetConstraintsAreEnforced() {
        long laptopCategoryId = categoryId("Laptop");
        long assetId = insertAsset("MIGRATION-001", laptopCategoryId);
        assertTrue(assetId > 0);
        assertNotNull(jdbcTemplate.queryForObject(
                "SELECT created_at FROM asset WHERE asset_id = ?",
                java.sql.Timestamp.class,
                assetId
        ));

        assertThrows(
                org.springframework.dao.DataAccessException.class,
                () -> insertAsset("migration-001", laptopCategoryId)
        );
        assertThrows(
                org.springframework.dao.DataAccessException.class,
                () -> insertAsset("MIGRATION-002", Long.MAX_VALUE)
        );
        assertThrows(
                org.springframework.dao.DataAccessException.class,
                () -> insertAsset(
                        "MIGRATION-003",
                        laptopCategoryId,
                        "UNKNOWN"
                )
        );
        assertThrows(
                org.springframework.dao.DataAccessException.class,
                () -> insertAsset(
                        "MIGRATION-004",
                        laptopCategoryId,
                        "available"
                )
        );
        assertThrows(
                org.springframework.dao.DataAccessException.class,
                () -> jdbcTemplate.update(
                        "INSERT INTO asset_category (category_name) VALUES (?)",
                        "laptop"
                )
        );
        assertThrows(
                org.springframework.dao.DataAccessException.class,
                () -> jdbcTemplate.update(
                        "DELETE FROM asset_category WHERE category_id = ?",
                        laptopCategoryId
                )
        );

        jdbcTemplate.update(
                "INSERT INTO asset_category (category_name) VALUES (?)",
                "Cafe"
        );
        jdbcTemplate.update(
                "INSERT INTO asset_category (category_name) VALUES (?)",
                "Café"
        );
        insertAsset("ASSET-CAFE", laptopCategoryId);
        insertAsset("ASSET-CAFÉ", laptopCategoryId);
    }

    private void assertJPAAssetPersistenceIsMapped() {
        Asset registered = assetService.registerAsset(
                "JPA-ASSET-001",
                "JPA Integration Asset",
                "lApToP"
        );

        assertNotNull(registered.getId());
        assertTrue(registered.getId() > 0);
        assertEquals("JPA-ASSET-001", registered.getAssetTag());
        assertEquals("JPA Integration Asset", registered.getAssetName());
        assertEquals("Laptop", registered.getCategory());
        assertEquals("AVAILABLE", registered.getStatus());

        Asset retrieved = assetRepository.findById(registered.getId())
                .orElseThrow();
        assertEquals(registered.getId(), retrieved.getId());
        assertEquals(registered.getAssetTag(), retrieved.getAssetTag());
        assertEquals(registered.getAssetName(), retrieved.getAssetName());
        assertEquals("Laptop", retrieved.getCategory());
        assertEquals("AVAILABLE", retrieved.getStatus());

        var persistedEntity = springDataAssetRepository
                .findById(registered.getId())
                .orElseThrow();
        assertNotNull(persistedEntity.getCreatedAt());
        assertTrue(assetRepository.findAll().stream()
                .anyMatch(asset -> asset.getId().equals(registered.getId())));
    }

    private void assertCategoryLookupAndUnknownCategoryBehavior() {
        assertEquals(
                "Laptop",
                assetCategoryRepository.findCanonicalName("lApToP")
                        .orElseThrow()
        );
        assertTrue(assetCategoryRepository
                .findCanonicalName("Hardware").isEmpty());

        int categoryCountBefore = categoryCount();
        assertThrows(
                ValidationException.class,
                () -> assetService.registerAsset(
                        "JPA-UNKNOWN-CATEGORY",
                        "Unknown Category Asset",
                        "Hardware"
                )
        );
        assertEquals(categoryCountBefore, categoryCount());
    }

    private void assertDuplicateConstraintTranslationIsNarrow() {
        Asset validAsset = assetService.registerAsset(
                "JPA-DUPLICATE-001",
                "First Duplicate Test Asset",
                "Laptop"
        );
        int validRecordCount = countAssetsWithTags(
                "JPA-ASSET-001",
                "JPA-DUPLICATE-001"
        );

        DuplicateAssetException duplicate = assertThrows(
                DuplicateAssetException.class,
                () -> assetRepository.create(new Asset(
                        "jpa-duplicate-001",
                        "Second Duplicate Test Asset",
                        "Laptop",
                        "AVAILABLE"
                ))
        );
        assertTrue(duplicate.getMessage().contains("jpa-duplicate-001"));

        Asset invalidAsset = new Asset(
                "JPA-INVALID-NAME",
                " \t\n ",
                "Laptop",
                "AVAILABLE"
        );
        DataIntegrityViolationException constraintFailure = assertThrows(
                DataIntegrityViolationException.class,
                () -> assetRepository.create(invalidAsset)
        );
        assertTrue(
                constraintFailure.getMostSpecificCause() instanceof SQLException
        );
        assertNull(invalidAsset.getId());
        assertEquals(0, countAssetsWithTags("JPA-INVALID-NAME"));
        assertEquals(validRecordCount, countAssetsWithTags(
                "JPA-ASSET-001",
                "JPA-DUPLICATE-001"
        ));
        assertTrue(assetRepository.findById(validAsset.getId()).isPresent());
    }

    private void assertServiceRunsInsideSpringTransaction() {
        AssetService springManagedService =
                applicationContext.getBean(AssetService.class);
        assertSame(springManagedService, assetService);
        assertTrue(AopUtils.isAopProxy(assetService));
        assertFalse(
                TransactionSynchronizationManager.isActualTransactionActive()
        );

        AtomicBoolean transactionActive = new AtomicBoolean();
        AtomicBoolean transactionReadOnly = new AtomicBoolean(true);
        doAnswer(invocation -> {
            transactionActive.set(
                    TransactionSynchronizationManager
                            .isActualTransactionActive()
            );
            transactionReadOnly.set(
                    TransactionSynchronizationManager
                            .isCurrentTransactionReadOnly()
            );
            return invocation.callRealMethod();
        }).when(assetCategoryRepository).findCanonicalName("Laptop");

        Asset registered = assetService.registerAsset(
                "JPA-TRANSACTION-BOUNDARY",
                "Transaction Boundary Asset",
                "Laptop"
        );

        assertNotNull(registered.getId());
        assertTrue(transactionActive.get());
        assertFalse(transactionReadOnly.get());
    }

    private int countAssetsWithTags(String... tags) {
        String placeholders = String.join(
                ",",
                java.util.Collections.nCopies(tags.length, "?")
        );
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM asset WHERE asset_tag IN ("
                        + placeholders + ")",
                Integer.class,
                (Object[]) tags
        );
        return count == null ? 0 : count;
    }

    private Asset createLifecycleTestAsset(String prefix) {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        return assetService.registerAsset(
                prefix + "-" + suffix,
                "Lifecycle test asset " + suffix,
                "Laptop"
        );
    }

    private boolean tableExists(String tableName) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.tables "
                        + "WHERE table_schema = DATABASE() AND table_name = ?",
                Integer.class,
                tableName
        );
        return count != null && count == 1;
    }

    private int categoryCount() {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM asset_category",
                Integer.class
        );
        return count == null ? 0 : count;
    }

    private boolean categoryExists(String name) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM asset_category WHERE category_name = ?",
                Integer.class,
                name
        );
        return count != null && count > 0;
    }

    private long categoryId(String name) {
        Long id = jdbcTemplate.queryForObject(
                "SELECT category_id FROM asset_category WHERE category_name = ?",
                Long.class,
                name
        );
        return id == null ? 0L : id;
    }

    private long insertAsset(String tag, long categoryId) {
        return insertAsset(tag, categoryId, "AVAILABLE", "Integration Asset");
    }

    private long insertAsset(String tag, long categoryId, String status) {
        return insertAsset(tag, categoryId, status, "Integration Asset");
    }

    private long insertAsset(
            String tag,
            long categoryId,
            String status,
            String name) {
        jdbcTemplate.update(
                "INSERT INTO asset (asset_tag, asset_name, category_id, status) "
                        + "VALUES (?, ?, ?, ?)",
                tag,
                name,
                categoryId,
                status
        );
        Long id = jdbcTemplate.queryForObject(
                "SELECT asset_id FROM asset WHERE asset_tag = ?",
                Long.class,
                tag
        );
        return id == null ? 0L : id;
    }

    private HttpResponse<String> httpGet(String path) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(httpUrl(path))
                .GET()
                .build();
        return HttpClient.newHttpClient()
                .send(request, HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> httpPost(String path, String body)
            throws Exception {
        HttpRequest.Builder builder = HttpRequest.newBuilder(httpUrl(path));
        if (body == null) {
            builder.POST(HttpRequest.BodyPublishers.noBody());
        } else {
            builder.header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body));
        }
        HttpRequest request = builder.build();
        return HttpClient.newHttpClient()
                .send(request, HttpResponse.BodyHandlers.ofString());
    }

    private URI httpUrl(String path) {
        return URI.create("http://localhost:" + serverPort + path);
    }
}
