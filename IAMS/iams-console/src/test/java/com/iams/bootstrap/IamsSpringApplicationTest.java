package com.iams.bootstrap;

import com.iams.application.port.AssetRepository;
import com.iams.application.port.AssetCategoryRepository;
import com.iams.application.port.AssetRequestRepository;
import com.iams.application.port.AssignmentRepository;
import com.iams.application.port.EmployeeRepository;
import com.iams.application.port.MaintenanceRepository;
import com.iams.application.port.UserRoleLookup;
import com.iams.application.port.WarrantyRepository;
import com.iams.domain.model.Asset;
import com.iams.domain.model.AssetRequest;
import com.iams.domain.model.Maintenance;
import com.iams.domain.model.Warranty;
import com.iams.exception.DuplicateAssetException;
import com.iams.infrastructure.inmemory.InMemoryAssetCategoryRepository;
import com.iams.infrastructure.inmemory.InMemoryAssetRepository;
import com.iams.infrastructure.inmemory.InMemoryAssetRequestRepository;
import com.iams.infrastructure.inmemory.InMemoryAssignmentRepository;
import com.iams.infrastructure.inmemory.InMemoryEmployeeRepository;
import com.iams.infrastructure.inmemory.InMemoryMaintenanceRepository;
import com.iams.infrastructure.inmemory.InMemoryWarrantyRepository;
import com.iams.infrastructure.jpa.repository.SpringDataAssetCategoryRepository;
import com.iams.infrastructure.jpa.repository.SpringDataAssetRepository;
import com.iams.service.AssetService;
import com.iams.service.AssetRequestService;
import com.iams.service.MaintenanceService;
import com.iams.service.WarrantyService;
import jakarta.persistence.EntityManagerFactory;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;

import java.lang.reflect.Field;
import javax.sql.DataSource;

import org.flywaydb.core.Flyway;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(classes = IamsSpringApplication.class)
class IamsSpringApplicationTest {

    @Autowired
    private ApplicationContext applicationContext;

    @Autowired
    private AssetRepository assetRepository;

    @Autowired
    private AssetCategoryRepository assetCategoryRepository;

    @Autowired
    private AssetService assetService;

    @Autowired
    private AssetRequestService assetRequestService;

    @Autowired
    private AssetRequestRepository assetRequestRepository;

    @Autowired
    private UserRoleLookup userRoleLookup;

    @Autowired
    private WarrantyService warrantyService;

    @Autowired
    private MaintenanceService maintenanceService;

    @Autowired
    private WarrantyRepository warrantyRepository;

    @Autowired
    private MaintenanceRepository maintenanceRepository;

    @Autowired
    private Environment environment;

    @Test
    void applicationContextStartsAndRequiredBeansAreAvailable() {
        assertNotNull(applicationContext);
        assertTrue(environment.acceptsProfiles(Profiles.of("in-memory")));
        assertEquals("in-memory", environment.getProperty("spring.profiles.default"));
        assertTrue(applicationContext.getBeansOfType(DataSource.class).isEmpty());
        assertTrue(applicationContext.getBeansOfType(
                EntityManagerFactory.class).isEmpty());
        assertTrue(applicationContext.getBeansOfType(Flyway.class).isEmpty());
        assertInstanceOf(InMemoryAssetRepository.class, assetRepository);
        assertInstanceOf(
                InMemoryAssetCategoryRepository.class,
                assetCategoryRepository
        );
        assertEquals(1, applicationContext.getBeansOfType(
                AssetRepository.class).size());
        assertEquals(1, applicationContext.getBeansOfType(
                AssetCategoryRepository.class).size());
        assertInstanceOf(InMemoryAssignmentRepository.class,
                applicationContext.getBean(AssignmentRepository.class));
        assertInstanceOf(InMemoryAssetRequestRepository.class,
                assetRequestRepository);
        assertInstanceOf(InMemoryEmployeeRepository.class, userRoleLookup);
        assertInstanceOf(InMemoryEmployeeRepository.class,
                applicationContext.getBean(EmployeeRepository.class));
        assertEquals(1, applicationContext.getBeansOfType(
                AssignmentRepository.class).size());
        assertEquals(1, applicationContext.getBeansOfType(
                EmployeeRepository.class).size());
        assertEquals(1, applicationContext.getBeansOfType(
                AssetRequestRepository.class).size());
        assertEquals(1, applicationContext.getBeansOfType(
                UserRoleLookup.class).size());
        assertInstanceOf(InMemoryWarrantyRepository.class, warrantyRepository);
        assertInstanceOf(
                InMemoryMaintenanceRepository.class,
                maintenanceRepository
        );
        assertEquals(1, applicationContext.getBeansOfType(
                WarrantyRepository.class).size());
        assertEquals(1, applicationContext.getBeansOfType(
                MaintenanceRepository.class).size());
        assertTrue(applicationContext.getBeansOfType(
                com.iams.infrastructure.jpa.JpaAssetRepository.class).isEmpty());
        assertTrue(applicationContext.getBeansOfType(
                com.iams.infrastructure.jpa.JpaAssetRequestRepository.class)
                .isEmpty());
        assertTrue(applicationContext.getBeansOfType(
                com.iams.infrastructure.jpa.JpaAssetCategoryRepository.class)
                .isEmpty());
        assertTrue(applicationContext.getBeansOfType(
                SpringDataAssetCategoryRepository.class).isEmpty());
        assertTrue(applicationContext.getBeansOfType(
                SpringDataAssetRepository.class).isEmpty());
        assertTrue(applicationContext.getBeansOfType(
                com.iams.infrastructure.jpa.repository.SpringDataAssetRequestRepository.class)
                .isEmpty());

        InMemoryAssetRepository adapter =
                applicationContext.getBean(InMemoryAssetRepository.class);
        assertSame(assetRepository, adapter);
        assertSame(
                assetCategoryRepository,
                applicationContext.getBean(
                        InMemoryAssetCategoryRepository.class
                )
        );

        assertSame(assetService,
                applicationContext.getBean(AssetService.class));
        assertSame(assetRequestService,
                applicationContext.getBean(AssetRequestService.class));
    }

    @Test
    void springManagedAssetRequestServiceUsesConfiguredInMemoryPorts() {
        Asset asset = assetService.registerAsset(
                "SPRING-REQUEST-001",
                "Spring Request Laptop",
                "Laptop"
        );

        AssetRequest request = assetRequestService.submitRequest(
                3_000_000_001L,
                42,
                asset.getId(),
                "Required for managed request service test",
                java.time.LocalDate.now().plusDays(5)
        );

        assertEquals(AssetRequest.Status.PENDING, request.getStatus());
        assertSame(request,
                assetRequestService.findById(3_000_000_001L));
        assertSame(request,
                assetRequestRepository.findByRequestId(3_000_000_001L)
                        .orElseThrow());
        assertTrue(assetRequestService.findPendingRequests().contains(request));
        assertEquals(Asset.STATUS_AVAILABLE,
                assetService.getAsset(asset.getId()).getStatus());
    }

    @Test
    void assetServiceReceivesTheManagedRepositoryAndRegistersAssets()
            throws Exception {
        Field repositoryField = AssetService.class.getDeclaredField(
                "assetRepository"
        );
        repositoryField.setAccessible(true);
        assertSame(assetRepository, repositoryField.get(assetService));

        Asset asset = assetService.registerAsset(
                "SPRING-001",
                "Spring Runtime Laptop",
                "Laptop"
        );

        assertEquals("AVAILABLE", asset.getStatus());
        assertEquals(asset,
                assetRepository.findAll().stream()
                        .filter(candidate -> candidate.getAssetId()
                                == asset.getAssetId())
                        .findFirst()
                        .orElseThrow());
    }

    @Test
    void springManagedAssetServiceRejectsDuplicateTags() {
        assetService.registerAsset(
                "SPRING-DUPLICATE",
                "First Asset",
                "Laptop"
        );

        DuplicateAssetException exception = assertThrows(
                DuplicateAssetException.class,
                () -> assetService.registerAsset(
                        "spring-duplicate",
                        "Second Asset",
                        "Laptop"
                )
        );

        assertEquals(
                "An asset with this tag already exists: spring-duplicate",
                exception.getMessage()
        );
    }

    @Test
    void lifecycleServicesRemainAvailableInTheInMemoryProfile() {
        Asset asset = assetService.registerAsset(
                "SPRING-LIFECYCLE",
                "Lifecycle Runtime Asset",
                "Laptop"
        );

        Warranty warranty = warrantyService.registerWarranty(
                asset.getId(),
                java.time.LocalDate.now().plusDays(30)
        );
        assertEquals(asset.getId(), warranty.getAssetId());

        Maintenance maintenance = maintenanceService.recordMaintenance(
                asset.getId(),
                "Replace keyboard"
        );
        assertEquals("MAINTENANCE",
                assetRepository.findById(asset.getId()).orElseThrow().getStatus());
        assertEquals(
                Maintenance.STATUS_COMPLETED,
                maintenanceService.completeMaintenance(
                        maintenance.getMaintenanceId()).getStatus()
        );
    }
}
