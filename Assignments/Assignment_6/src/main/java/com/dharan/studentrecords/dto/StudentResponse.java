package com.dharan.studentrecords.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.LocalDate;

public record StudentResponse(
        @Schema(example = "6") int id,
        @Schema(example = "25IT021") String rollNumber,
        @Schema(example = "Sanjay Raj") String name,
        @Schema(example = "sanjay.raj@college.edu") String email,
        @Schema(example = "IT") String department,
        @Schema(example = "2") int yearOfStudy,
        @Schema(example = "8.35") BigDecimal cgpa,
        @Schema(example = "2007-06-18") LocalDate dateOfBirth) {
}
