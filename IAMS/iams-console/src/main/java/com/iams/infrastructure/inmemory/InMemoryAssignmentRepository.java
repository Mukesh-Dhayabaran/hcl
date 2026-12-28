package com.iams.infrastructure.inmemory;

import com.iams.application.port.AssignmentDraft;
import com.iams.application.port.AssignmentRepository;
import com.iams.domain.model.Assignment;
import com.iams.exception.AssignmentConflictException;
import com.iams.repository.CrudRepository;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

@Repository
@Profile("in-memory")
public class InMemoryAssignmentRepository
        implements AssignmentRepository, CrudRepository<Assignment, Integer> {

    private final Map<Integer, Assignment> assignments = new LinkedHashMap<>();
    private int nextId = 1;

    @Override
    public synchronized Assignment create(AssignmentDraft draft) {
        if (draft.assetRequestId() != null
                && findByAssetRequestId(draft.assetRequestId()).isPresent()) {
            throw new AssignmentConflictException(
                    "Asset request already has an assignment."
            );
        }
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
                null,
                draft.assetRequestId()
        );
        assignments.put(assignment.getAssignmentId(), assignment);
        return assignment;
    }

    @Override
    public synchronized Assignment save(Assignment assignment) {
        if (assignment == null) {
            throw new IllegalArgumentException("Assignment cannot be null");
        }
        if (assignment.getAssetRequestId() != null
                && assignments.values().stream()
                .anyMatch(existing ->
                        existing.getAssignmentId() != assignment.getAssignmentId()
                                && assignment.getAssetRequestId().equals(
                                existing.getAssetRequestId()))) {
            throw new AssignmentConflictException(
                    "Asset request already has an assignment."
            );
        }
        assignments.put(assignment.getAssignmentId(), assignment);
        advanceSequencePast(assignment.getAssignmentId());
        return assignment;
    }

    @Override
    public synchronized Optional<Assignment> findById(int assignmentId) {
        return Optional.ofNullable(assignments.get(assignmentId));
    }

    @Override
    public synchronized Optional<Assignment> findById(Integer assignmentId) {
        return assignmentId == null
                ? Optional.empty()
                : findById(assignmentId.intValue());
    }

    @Override
    public synchronized List<Assignment> findAll() {
        return new ArrayList<>(assignments.values());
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

    @Override
    public synchronized boolean deleteById(Integer assignmentId) {
        return assignments.remove(assignmentId) != null;
    }

    @Override
    public synchronized boolean existsById(Integer assignmentId) {
        return assignments.containsKey(assignmentId);
    }

    private Optional<Assignment> findByAssetRequestId(Long assetRequestId) {
        return assignments.values().stream()
                .filter(assignment -> assetRequestId.equals(
                        assignment.getAssetRequestId()))
                .findFirst();
    }

    private void advanceSequencePast(int persistedId) {
        if (persistedId >= nextId) {
            nextId = persistedId == Integer.MAX_VALUE
                    ? -1
                    : persistedId + 1;
        }
    }
}
