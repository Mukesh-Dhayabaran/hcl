package com.iams.api.asset;

import com.iams.api.asset.dto.AssetCategoryResponse;
import com.iams.service.AssetService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping(
        path = "/api/asset-categories",
        produces = MediaType.APPLICATION_JSON_VALUE
)
@Tag(name = "Asset categories", description = "Valid asset categories.")
public class AssetCategoryController {

    private final AssetService assetService;

    public AssetCategoryController(AssetService assetService) {
        this.assetService = assetService;
    }

    @GetMapping
    @Operation(
            summary = "List valid asset categories",
            description = "Returns the canonical category names accepted when registering assets."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Valid categories returned.",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            array = @io.swagger.v3.oas.annotations.media.ArraySchema(
                                    schema = @Schema(implementation = AssetCategoryResponse.class)),
                            examples = @ExampleObject(value = """
                                    [
                                      {"name": "Laptop"},
                                      {"name": "Monitor"}
                                    ]
                                    """))),
            @ApiResponse(responseCode = "500", description = "Unexpected server error.",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(
                                    implementation = org.springframework.http.ProblemDetail.class)))
    })
    public List<AssetCategoryResponse> listCategories() {
        return assetService.listAssetCategories().stream()
                .map(AssetCategoryResponse::new)
                .toList();
    }
}
