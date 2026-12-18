package com.iams.api.assignment.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Positive;

@Schema(description = "Employee receiving the asset.")
public record AssignAssetRequest(
        @Positive
        @Schema(
                description = "ID of an existing user with the EMPLOYEE role.",
                example = "42",
                requiredMode = Schema.RequiredMode.REQUIRED,
                minimum = "1"
        )
        int employeeId
) {
}
