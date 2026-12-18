package com.iams.api.assignment.dto;

import com.iams.domain.model.Assignment;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;

@Schema(description = "An asset assignment.")
public record AssignmentResponse(
        @Schema(description = "Unique assignment identifier.", example = "1")
        int assignmentId,
        @Schema(description = "Identifier of the assigned asset.", example = "2147483648")
        Long assetId,
        @Schema(description = "Identifier of the employee receiving the asset.", example = "42")
        int employeeId,
        @Schema(description = "Date the asset was assigned.", example = "2026-12-17")
        LocalDate assignmentDate,
        @Schema(
                description = "Date the asset was returned; null while the assignment is active.",
                example = "2026-12-17",
                nullable = true
        )
        LocalDate returnDate
) {

    public static AssignmentResponse from(Assignment assignment) {
        return new AssignmentResponse(
                assignment.getAssignmentId(),
                assignment.getAssetId(),
                assignment.getEmployeeId(),
                assignment.getAssignmentDate(),
                assignment.getReturnDate()
        );
    }
}
