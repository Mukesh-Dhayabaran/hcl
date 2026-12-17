package com.dharan.studentrecords.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

public record StudentPatch(
        @Schema(description = "New roll number", example = "25IT022")
        @Pattern(regexp = "^[0-9]{2}[A-Z]{2,4}[0-9]{3}$", message = "must look like 25IT021") String rollNumber,
        @Schema(description = "New name", example = "Sanjay R")
        @Pattern(regexp = ".*\\S.*") @Size(max = 60) String name,
        @Schema(description = "New email", example = "sanjay.r@college.edu")
        @Pattern(regexp = ".*\\S.*") @Email @Size(max = 100) String email,
        @Schema(description = "New department code", example = "CSE")
        @Pattern(regexp = ".*\\S.*") @Size(max = 20) String department,
        @Schema(description = "New year of study", example = "3")
        @Min(1) @Max(4) Integer yearOfStudy,
        @Schema(description = "New CGPA", example = "8.60")
        @DecimalMin("0.0") @DecimalMax("10.0") @Digits(integer = 2, fraction = 2) BigDecimal cgpa,
        @Schema(description = "New date of birth", example = "2007-06-18")
        @Past LocalDate dateOfBirth) {
}
