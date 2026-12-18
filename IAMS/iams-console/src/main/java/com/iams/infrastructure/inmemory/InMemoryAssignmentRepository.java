package com.iams.infrastructure.inmemory;

import com.iams.application.port.AssignmentDraft;
import com.iams.application.port.AssignmentRepository;
import com.iams.domain.model.Assignment;
import com.iams.exception.AssignmentConflictException;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

@Repository
@Profile("in-memory")
public class InMemoryAssignmentRepository implements AssignmentRepository {

    private final Map<Integer, Assignment> assignments = new LinkedHashMap<>();
    private int nextId = 1;

    @Override
    public synchronized Assignment create(AssignmentDraft draft) {
        if (findActiveByAssetId(draft.assetId()).isPresent()) {
            throw new AssignmentConflictException(
                    "Asset already has an active assignment."
            );
        }
        if (nextId <= 0) {
            throw new IllegalStateException(
                    "No assignment IDs remain in the supported integer range."
            );
        }
        int assignedId = nextId;
        nextId = assignedId == Integer.MAX_VALUE
                ? -1
                : assignedId + 1;
        Assignment assignment = new Assignment(
                assignedId,
                draft.assetId(),
                draft.employeeId(),
                draft.assignmentDate(),
                null
        );
        assignments.put(assignment.getAssignmentId(), assignment);
        return assignment;
    }

    @Override
    public synchronized Optional<Assignment> findById(int assignmentId) {
        return Optional.ofNullable(assignments.get(assignmentId));
    }

    @Override
    public synchronized Optional<Assignment> findActiveByAssetId(Long assetId) {
        return assignments.values().stream()
                .filter(assignment -> assignment.getAssetId().equals(assetId))
                .filter(assignment -> assignment.getReturnDate() == null)
                .findFirst();
    }

    @Override
    public synchronized Optional<Assignment> recordReturn(
            int assignmentId,
            LocalDate returnDate) {
        Assignment assignment = assignments.get(assignmentId);
        if (assignment == null || assignment.getReturnDate() != null) {
            return Optional.empty();
        }
        assignment.setReturnDate(returnDate);
        return Optional.of(assignment);
    }
}
