package com.hcl.assignment9.api;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record OperationRequest(
        @NotBlank
        @Pattern(regexp = "SYNC|REBUILD", message = "must be a supported operation")
        String operation,
        @Min(1)
        @Max(100)
        int itemCount) {
}
