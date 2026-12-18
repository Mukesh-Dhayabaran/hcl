package model;

import com.iams.domain.model.Maintenance;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MaintenanceTest {

    @Test
    void constructorRetainsValidMaintenanceFields() {
        LocalDate date = LocalDate.of(2026, 12, 17);
        Maintenance maintenance = new Maintenance(
                7,
                42L,
                "Replace cooling fan",
                date,
                Maintenance.STATUS_IN_PROGRESS
        );

        assertEquals(7, maintenance.getMaintenanceId());
        assertEquals(42L, maintenance.getAssetId());
        assertEquals("Replace cooling fan", maintenance.getDescription());
        assertEquals(date, maintenance.getMaintenanceDate());
        assertEquals(Maintenance.STATUS_IN_PROGRESS, maintenance.getStatus());
    }

    @Test
    void constructorRejectsInvalidAssetDescriptionDateAndStatus() {
        LocalDate date = LocalDate.now();
        assertThrows(IllegalArgumentException.class,
                () -> new Maintenance(1, 0L, "Repair", date, "IN_PROGRESS"));
        assertThrows(IllegalArgumentException.class,
                () -> new Maintenance(1, 1L, " ", date, "IN_PROGRESS"));
        assertThrows(IllegalArgumentException.class,
                () -> new Maintenance(1, 1L, "x".repeat(501), date, "IN_PROGRESS"));
        assertThrows(NullPointerException.class,
                () -> new Maintenance(1, 1L, "Repair", null, "IN_PROGRESS"));
        assertThrows(IllegalArgumentException.class,
                () -> new Maintenance(1, 1L, "Repair", date, "CANCELLED"));
    }

    @Test
    void statusSetterAcceptsOnlySupportedLifecycleStates() {
        Maintenance maintenance = new Maintenance(
                1,
                1L,
                "Repair",
                LocalDate.now(),
                Maintenance.STATUS_IN_PROGRESS
        );

        maintenance.setStatus(Maintenance.STATUS_COMPLETED);

        assertEquals(Maintenance.STATUS_COMPLETED, maintenance.getStatus());
        assertThrows(
                IllegalArgumentException.class,
                () -> maintenance.setStatus("CANCELLED")
        );
    }
}
