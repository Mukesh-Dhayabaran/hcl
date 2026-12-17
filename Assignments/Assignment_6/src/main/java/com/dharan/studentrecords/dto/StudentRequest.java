package com.dharan.studentrecords.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

public record StudentRequest(
        @Schema(description = "Roll number: two digit batch, department code, three digit serial", example = "25IT021")
        @NotBlank @Pattern(regexp = "^[0-9]{2}[A-Z]{2,4}[0-9]{3}$", message = "must look like 25IT021") String rollNumber,
        @Schema(description = "Full name", example = "Sanjay Raj")
        @NotBlank @Size(max = 60) String name,
        @Schema(description = "College email, unique", example = "sanjay.raj@college.edu")
        @NotBlank @Email @Size(max = 100) String email,
        @Schema(description = "Department code", example = "IT")
        @NotBlank @Size(max = 20) String department,
        @Schema(description = "Year of study, 1 to 4", example = "2")
        @Min(1) @Max(4) int yearOfStudy,
        @Schema(description = "Cumulative grade point average, 0 to 10 with two decimals", example = "8.35")
        @NotNull @DecimalMin("0.0") @DecimalMax("10.0") @Digits(integer = 2, fraction = 2) BigDecimal cgpa,
        @Schema(description = "Date of birth, must be in the past", example = "2007-06-18")
        @NotNull @Past LocalDate dateOfBirth) {
}
