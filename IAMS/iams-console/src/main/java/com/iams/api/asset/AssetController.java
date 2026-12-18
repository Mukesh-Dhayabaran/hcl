package com.iams.api.asset;

import com.iams.api.asset.dto.AssetResponse;
import com.iams.api.asset.dto.AssetPageResponse;
import com.iams.api.asset.dto.RegisterAssetRequest;
import com.iams.application.pagination.AssetPageRequest;
import com.iams.application.pagination.AssetSort;
import com.iams.domain.model.Asset;
import com.iams.exception.ValidationException;
import com.iams.service.AssetService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.Parameters;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;
import java.util.ArrayList;

@RestController
@Validated
@RequestMapping(path = "/api/assets", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Assets", description = "Asset registration and lookup.")
public class AssetController {

    private final AssetService assetService;

    public AssetController(AssetService assetService) {
        this.assetService = assetService;
    }

    @GetMapping
    @Operation(
            summary = "List assets",
            description = "Returns one page of assets. Defaults to page 0, size 10, "
                    + "and id ascending. Page size is limited to 100. Sort by "
                    + "id, assetTag, name, category, or status; repeat sort "
                    + "parameters for multiple criteria. A unique ID tie-breaker "
                    + "is added when needed."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Assets returned.",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = AssetPageResponse.class),
                            examples = @ExampleObject(value = """
                                    {
                                      "content": [{
                                        "id": 2147483648,
                                        "assetTag": "AST-001",
                                        "name": "Dell Laptop",
                                        "category": "Laptop",
                                        "status": "AVAILABLE"
                                      }],
                                      "page": 0,
                                      "size": 10,
                                      "totalElements": 42,
                                      "totalPages": 5,
                                      "first": true,
                                      "last": false
                                    }
                                    """))),
            @ApiResponse(responseCode = "400", description = "Invalid page, size, or sort parameter.",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(
                                    implementation = org.springframework.http.ProblemDetail.class))),
            @ApiResponse(responseCode = "500", description = "Unexpected server error.",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(
                                    implementation = org.springframework.http.ProblemDetail.class)))
    })
    @Parameters({
            @Parameter(
                    name = "sort",
                    in = ParameterIn.QUERY,
                    description = "Sort criteria in property,direction form. "
                            + "Allowed properties: id, assetTag, name, category, "
                            + "status. Repeat to add criteria; defaults to id,asc.",
                    example = "assetTag,asc",
                    array = @ArraySchema(schema = @Schema(type = "string"))
            )
    })
    public AssetPageResponse listAssets(
            @Parameter(name = "page", in = ParameterIn.QUERY,
                    description = "Zero-based page number.", example = "0",
                    schema = @Schema(type = "integer", minimum = "0", defaultValue = "0"))
            @Min(0) @RequestParam(name = "page", defaultValue = "0") int page,
            @Parameter(name = "size", in = ParameterIn.QUERY,
                    description = "Number of assets per page (1-100).",
                    example = "10",
                    schema = @Schema(type = "integer", minimum = "1",
                            maximum = "100", defaultValue = "10"))
            @Min(1) @Max(100) @RequestParam(name = "size", defaultValue = "10") int size,
            HttpServletRequest request) {
        return AssetPageResponse.from(assetService.listAssets(
                new AssetPageRequest(
                        page,
                        size,
                        parseSort(request.getParameterValues("sort"))
                )
        ));
    }

    private static List<AssetSort> parseSort(String[] sortExpressions) {
        if (sortExpressions == null || sortExpressions.length == 0) {
            return List.of();
        }
        List<AssetSort> parsed = new ArrayList<>();
        try {
            for (String expression : sortExpressions) {
                String[] parts = expression.split(",", -1);
                if (parts.length != 2) {
                    throw new IllegalArgumentException(
                            "Sort must use property,direction syntax."
                    );
                }
                parsed.add(new AssetSort(
                        AssetSort.Property.fromApiName(parts[0].trim()),
                        AssetSort.Direction.fromValue(parts[1].trim())
                ));
            }
        } catch (IllegalArgumentException exception) {
            throw new ValidationException(exception.getMessage());
        }
        return List.copyOf(parsed);
    }

    @GetMapping("/{id}")
    @Operation(
            summary = "Retrieve an asset",
            description = "Returns the asset with the specified positive ID."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Asset returned.",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = AssetResponse.class),
                            examples = @ExampleObject(value = """
                                    {
                                      "id": 2147483648,
                                      "assetTag": "AST-001",
                                      "name": "Dell Laptop",
                                      "category": "Laptop",
                                      "status": "AVAILABLE"
                                    }
                                    """))),
            @ApiResponse(responseCode = "400", description = "Asset ID is invalid or not positive.",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(
                                    implementation = org.springframework.http.ProblemDetail.class))),
            @ApiResponse(responseCode = "404", description = "Asset not found.",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(
                            implementation = org.springframework.http.ProblemDetail.class)))
            ,
            @ApiResponse(responseCode = "500", description = "Unexpected server error.",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(
                                    implementation = org.springframework.http.ProblemDetail.class)))
    })
    public AssetResponse getAsset(
            @Parameter(
                    description = "Positive ID of the asset to retrieve.",
                    required = true,
                    schema = @Schema(type = "integer", format = "int64", minimum = "1"),
                    example = "2147483648"
            )
            @Positive @PathVariable("id") Long id) {
        return AssetResponse.from(assetService.getAsset(id));
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    @Operation(
            summary = "Register an asset",
            description = "Creates an available asset using a unique tag and a valid category."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Asset registered.",
                    headers = @Header(name = "Location",
                            description = "URI of the newly created asset.",
                            schema = @Schema(type = "string", format = "uri",
                                    example = "/api/assets/2147483648")),
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = AssetResponse.class),
                            examples = @ExampleObject(value = """
                                    {
                                      "id": 2147483648,
                                      "assetTag": "AST-001",
                                      "name": "Dell Laptop",
                                      "category": "Laptop",
                                      "status": "AVAILABLE"
                                    }
                                    """))),
            @ApiResponse(responseCode = "400", description = "Invalid request or unknown category.",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(
                            implementation = org.springframework.http.ProblemDetail.class))),
            @ApiResponse(responseCode = "409", description = "Asset tag already exists.",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(
                                    implementation = org.springframework.http.ProblemDetail.class))),
            @ApiResponse(responseCode = "500", description = "Unexpected server error.",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(
                            implementation = org.springframework.http.ProblemDetail.class)))
    })
    public ResponseEntity<AssetResponse> registerAsset(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Required asset registration details.",
                    required = true,
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = RegisterAssetRequest.class),
                            examples = @ExampleObject(value = """
                                    {
                                      "assetTag": "AST-001",
                                      "name": "Dell Laptop",
                                      "category": "Laptop"
                                    }
                                    """))
            )
            @Valid @RequestBody RegisterAssetRequest request) {
        Asset registered = assetService.registerAsset(
                request.assetTag(),
                request.name(),
                request.category()
        );
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(registered.getId())
                .toUri();
        return ResponseEntity.created(location)
                .body(AssetResponse.from(registered));
    }
}
