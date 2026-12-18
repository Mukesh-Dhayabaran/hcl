package com.iams.api.assignment;

import com.iams.api.assignment.dto.AssignAssetRequest;
import com.iams.api.assignment.dto.AssignmentResponse;
import com.iams.service.AssignmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

@RestController
@Validated
@Tag(name = "Assignments", description = "Assign and return assets.")
public class AssignmentController {

    private final AssignmentService assignmentService;

    public AssignmentController(AssignmentService assignmentService) {
        this.assignmentService = assignmentService;
    }

    @GetMapping(
            path = "/api/assignments/{assignmentId}",
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    @Operation(
            summary = "Retrieve an assignment",
            description = "Returns an assignment by its positive identifier, including its current return date."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Assignment returned.",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = AssignmentResponse.class),
                            examples = @ExampleObject(value = """
                                    {
                                      "assignmentId": 1,
                                      "assetId": 2147483648,
                                      "employeeId": 42,
                                      "assignmentDate": "2026-12-17",
                                      "returnDate": null
                                    }
                                    """))),
            @ApiResponse(responseCode = "400", description = "Assignment ID is invalid or not positive.",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(
                                    implementation = org.springframework.http.ProblemDetail.class))),
            @ApiResponse(responseCode = "404", description = "Assignment not found.",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(
                                    implementation = org.springframework.http.ProblemDetail.class))),
            @ApiResponse(responseCode = "500", description = "Unexpected server error.",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(
                                    implementation = org.springframework.http.ProblemDetail.class)))
    })
    public AssignmentResponse getAssignment(
            @Parameter(
                    description = "Positive ID of the assignment to retrieve.",
                    required = true,
                    schema = @Schema(type = "integer", format = "int32", minimum = "1"),
                    example = "1"
            )
            @Positive @PathVariable("assignmentId") int assignmentId) {
        return AssignmentResponse.from(
                assignmentService.getAssignment(assignmentId)
        );
    }

    @PostMapping(
            path = "/api/assets/{assetId}/assignments",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    @Operation(
            summary = "Assign an available asset to an employee",
            description = "Creates an assignment only when the asset is available and the employee is eligible."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Assignment created.",
                    headers = @Header(name = "Location",
                            description = "URI of the created assignment.",
                            schema = @Schema(type = "string", format = "uri",
                                    example = "/api/assignments/1")),
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = AssignmentResponse.class),
                            examples = @ExampleObject(value = """
                                    {
                                      "assignmentId": 1,
                                      "assetId": 2147483648,
                                      "employeeId": 42,
                                      "assignmentDate": "2026-12-17",
                                      "returnDate": null
                                    }
                                    """))),
            @ApiResponse(responseCode = "400", description = "Invalid request body or ID.",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(
                                    implementation = org.springframework.http.ProblemDetail.class))),
            @ApiResponse(responseCode = "404", description = "Asset or eligible employee not found.",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(
                                    implementation = org.springframework.http.ProblemDetail.class))),
            @ApiResponse(responseCode = "409", description = "Asset is unavailable or already assigned.",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(
                                    implementation = org.springframework.http.ProblemDetail.class))),
            @ApiResponse(responseCode = "500", description = "Unexpected server error.",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(
                                    implementation = org.springframework.http.ProblemDetail.class)))
    })
    public ResponseEntity<AssignmentResponse> assignAsset(
            @Parameter(
                    description = "Positive ID of the available asset to assign.",
                    required = true,
                    schema = @Schema(type = "integer", format = "int64", minimum = "1"),
                    example = "2147483648"
            )
            @Positive @PathVariable("assetId") Long assetId,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Employee who will receive the asset.",
                    required = true,
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = AssignAssetRequest.class),
                            examples = @ExampleObject(value = """
                                    {
                                      "employeeId": 42
                                    }
                                    """))
            )
            @Valid @RequestBody AssignAssetRequest request) {
        AssignmentResponse response = AssignmentResponse.from(
                assignmentService.assignAsset(assetId, request.employeeId())
        );
        URI location = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/api/assignments/{assignmentId}")
                .buildAndExpand(response.assignmentId())
                .toUri();
        return ResponseEntity.created(location).body(response);
    }

    @PostMapping(
            path = "/api/assignments/{assignmentId}/return",
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    @Operation(
            summary = "Return an actively assigned asset",
            description = "Records the server's current date as the return date and makes the asset available."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Assignment returned.",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = AssignmentResponse.class),
                            examples = @ExampleObject(value = """
                                    {
                                      "assignmentId": 1,
                                      "assetId": 2147483648,
                                      "employeeId": 42,
                                      "assignmentDate": "2026-12-17",
                                      "returnDate": "2026-12-17"
                                    }
                                    """))),
            @ApiResponse(responseCode = "400", description = "Assignment ID is invalid or not positive.",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(
                                    implementation = org.springframework.http.ProblemDetail.class))),
            @ApiResponse(responseCode = "404", description = "Assignment or asset not found.",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(
                                    implementation = org.springframework.http.ProblemDetail.class))),
            @ApiResponse(responseCode = "409", description = "Assignment has already been returned or its state conflicts.",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(
                                    implementation = org.springframework.http.ProblemDetail.class))),
            @ApiResponse(responseCode = "500", description = "Unexpected server error.",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(
                                    implementation = org.springframework.http.ProblemDetail.class)))
    })
    public AssignmentResponse returnAsset(
            @Parameter(
                    description = "Positive ID of the assignment to return.",
                    required = true,
                    schema = @Schema(type = "integer", format = "int32", minimum = "1"),
                    example = "1"
            )
            @Positive @PathVariable("assignmentId") int assignmentId) {
        return AssignmentResponse.from(
                assignmentService.returnAsset(assignmentId)
        );
    }
}
