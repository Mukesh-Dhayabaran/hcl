package com.dharan.studentrecords.controller;

import com.dharan.studentrecords.dto.StudentPatch;
import com.dharan.studentrecords.dto.StudentRequest;
import com.dharan.studentrecords.dto.StudentResponse;
import com.dharan.studentrecords.service.StudentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/api/v1/students")
@Tag(name = "Students", description = "Create, read, update and delete student records")
public class StudentController {

    private final StudentService service;

    public StudentController(StudentService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "Search students", description = "Returns all students, narrowed by any of the filters. Department matches exactly, name matches part of the text, both ignoring case.")
    @ApiResponse(responseCode = "200", description = "Students that match the filters")
    @ApiResponse(responseCode = "400", ref = "#/components/responses/BadRequest")
    @ApiResponse(responseCode = "500", ref = "#/components/responses/InternalError")
    public List<StudentResponse> search(
            @Parameter(description = "Department code", example = "IT") @RequestParam(name = "department", required = false) String department,
            @Parameter(description = "Year of study", example = "4") @RequestParam(name = "year", required = false) Integer year,
            @Parameter(description = "Part of the name", example = "arun") @RequestParam(name = "name", required = false) String name) {
        return service.search(department, year, name);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get one student")
    @ApiResponse(responseCode = "200", description = "The student")
    @ApiResponse(responseCode = "400", ref = "#/components/responses/BadRequest")
    @ApiResponse(responseCode = "404", ref = "#/components/responses/NotFound")
    @ApiResponse(responseCode = "500", ref = "#/components/responses/InternalError")
    public StudentResponse get(@Parameter(description = "Student id", example = "1") @PathVariable("id") int id) {
        return service.get(id);
    }

    @PostMapping
    @Operation(summary = "Create a student", description = "Roll number and email must both be unused.")
    @ApiResponse(responseCode = "201", description = "Student created",
            headers = @Header(name = "Location", description = "URL of the new student",
                    schema = @Schema(type = "string", example = "/api/v1/students/6")))
    @ApiResponse(responseCode = "400", ref = "#/components/responses/ValidationFailed")
    @ApiResponse(responseCode = "409", ref = "#/components/responses/Conflict")
    @ApiResponse(responseCode = "500", ref = "#/components/responses/InternalError")
    public ResponseEntity<StudentResponse> create(@Valid @RequestBody StudentRequest request) {
        StudentResponse created = service.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Replace a student", description = "All fields are required and replace the stored values.")
    @ApiResponse(responseCode = "200", description = "The updated student")
    @ApiResponse(responseCode = "400", ref = "#/components/responses/ValidationFailed")
    @ApiResponse(responseCode = "404", ref = "#/components/responses/NotFound")
    @ApiResponse(responseCode = "409", ref = "#/components/responses/Conflict")
    @ApiResponse(responseCode = "500", ref = "#/components/responses/InternalError")
    public StudentResponse update(@Parameter(description = "Student id", example = "6") @PathVariable("id") int id,
                                  @Valid @RequestBody StudentRequest request) {
        return service.update(id, request);
    }

    @PatchMapping("/{id}")
    @Operation(summary = "Change part of a student", description = "Only the fields sent are changed, the rest stay as they are.")
    @ApiResponse(responseCode = "200", description = "The updated student")
    @ApiResponse(responseCode = "400", ref = "#/components/responses/ValidationFailed")
    @ApiResponse(responseCode = "404", ref = "#/components/responses/NotFound")
    @ApiResponse(responseCode = "409", ref = "#/components/responses/Conflict")
    @ApiResponse(responseCode = "500", ref = "#/components/responses/InternalError")
    public StudentResponse patch(@Parameter(description = "Student id", example = "6") @PathVariable("id") int id,
                                 @Valid @RequestBody StudentPatch patch) {
        return service.patch(id, patch);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a student")
    @ApiResponse(responseCode = "204", description = "Student deleted, no body")
    @ApiResponse(responseCode = "400", ref = "#/components/responses/BadRequest")
    @ApiResponse(responseCode = "404", ref = "#/components/responses/NotFound")
    @ApiResponse(responseCode = "500", ref = "#/components/responses/InternalError")
    public ResponseEntity<Void> delete(@Parameter(description = "Student id", example = "6") @PathVariable("id") int id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
