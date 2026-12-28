package com.iams.application.port;

import java.time.LocalDate;

public record AssignmentDraft(
        Long assetId,
        int employeeId,
        LocalDate assignmentDate,
        Long assetRequestId) {

    public AssignmentDraft(
            Long assetId,
            int employeeId,
            LocalDate assignmentDate) {
        this(assetId, employeeId, assignmentDate, null);
    }
}
