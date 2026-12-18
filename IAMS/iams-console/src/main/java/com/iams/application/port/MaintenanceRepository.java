package com.iams.application.port;

import com.iams.domain.model.Maintenance;

import java.util.List;
import java.util.Optional;

public interface MaintenanceRepository {

    Maintenance create(Maintenance maintenance);

    Optional<Maintenance> findById(int maintenanceId);

    List<Maintenance> findAll();

    Optional<Maintenance> completeIfInProgress(int maintenanceId);
}
