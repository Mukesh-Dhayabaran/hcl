package com.iams.application.port;

import com.iams.domain.model.Assignment;

import java.time.LocalDate;
import java.util.Optional;

public interface AssignmentRepository {

    Assignment create(AssignmentDraft draft);

    Optional<Assignment> findById(int assignmentId);

    Optional<Assignment> findActiveByAssetId(Long assetId);

    Optional<Assignment> recordReturn(int assignmentId, LocalDate returnDate);
}
