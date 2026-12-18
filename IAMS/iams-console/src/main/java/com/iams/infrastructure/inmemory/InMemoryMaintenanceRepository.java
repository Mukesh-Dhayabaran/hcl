package com.iams.infrastructure.inmemory;

import com.iams.application.port.MaintenanceRepository;
import com.iams.domain.model.Maintenance;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Repository
@Profile("in-memory")
public class InMemoryMaintenanceRepository implements MaintenanceRepository {

    private final Map<Integer, Maintenance> maintenanceRecords =
            new LinkedHashMap<>();
    private int nextId = 1;

    @Override
    public synchronized Maintenance create(Maintenance maintenance) {
        if (nextId <= 0) {
            throw new IllegalStateException(
                    "No maintenance IDs remain in the supported integer range."
            );
        }
        int id = nextId;
        nextId = id == Integer.MAX_VALUE ? -1 : id + 1;
        Maintenance persisted = copyWithId(id, maintenance);
        maintenanceRecords.put(id, persisted);
        return persisted;
    }

    @Override
    public synchronized Optional<Maintenance> findById(int maintenanceId) {
        return Optional.ofNullable(maintenanceRecords.get(maintenanceId));
    }

    @Override
    public synchronized List<Maintenance> findAll() {
        return List.copyOf(maintenanceRecords.values());
    }

    @Override
    public synchronized Optional<Maintenance> completeIfInProgress(
            int maintenanceId) {
        Maintenance maintenance = maintenanceRecords.get(maintenanceId);
        if (maintenance == null
                || !Maintenance.STATUS_IN_PROGRESS.equals(
                        maintenance.getStatus())) {
            return Optional.empty();
        }
        maintenance.setStatus(Maintenance.STATUS_COMPLETED);
        return Optional.of(maintenance);
    }

    private static Maintenance copyWithId(
            int id,
            Maintenance maintenance) {
        return new Maintenance(
                id,
                maintenance.getAssetId(),
                maintenance.getDescription(),
                maintenance.getMaintenanceDate(),
                maintenance.getStatus()
        );
    }
}
