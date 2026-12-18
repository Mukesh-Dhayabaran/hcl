package com.iams.application.port;

import java.time.LocalDate;

public record AssignmentDraft(
        Long assetId,
        int employeeId,
        LocalDate assignmentDate) {
}
