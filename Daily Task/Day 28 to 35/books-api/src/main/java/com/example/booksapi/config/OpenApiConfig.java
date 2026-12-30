package com.example.booksapi.config;

import com.example.booksapi.exception.GlobalExceptionHandler;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.servers.Server;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.IntegerSchema;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.net.URI;
import java.time.Instant;
import java.util.List;

@Configuration
public class OpenApiConfig {

    @Schema(name = "ApiProblemDetail",
            description = "RFC ProblemDetail response with application-added timestamp and optional field validation errors.")
    public record ApiProblemDetail(
            @Schema(description = "URI identifying the problem type",
                    example = "https://api.books.example.com/errors/validation-failed")
            URI type,

            @Schema(description = "Short, human-readable summary of the problem", example = "Validation Failed")
            String title,

            @Schema(description = "HTTP status code", example = "400")
            Integer status,

            @Schema(description = "Human-readable explanation specific to this occurrence",
                    example = "Request validation failed for 1 field(s)")
            String detail,

            @Schema(description = "URI reference identifying this occurrence", example = "/api/v1/books")
            URI instance,

            @Schema(description = "Time the error response was generated", example = "2026-12-22T08:30:00Z")
            Instant timestamp,

            @Schema(description = "Present for validation and parameter type errors")
            List<GlobalExceptionHandler.FieldValidationError> errors
    ) {
    }

    @Bean
    public OpenAPI booksApiOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("School Library Books REST API")
                        .version("v1.0.0")
                        .description("RESTful library books and authors API secured with HTTP Basic authentication and USER/ADMIN roles. Read and borrow operations are available to both roles; catalog administration requires ADMIN. The API also supports validation, pagination, transactional borrowing, optimistic locking, JSON/XML content negotiation, and ProblemDetail errors.")
                        .contact(new Contact()
                                .name("HCL JFS-18 Books API")
                                .email("support@library.example.com"))
                        .license(new License()
                                .name("MIT License")
                                .url("https://opensource.org/licenses/MIT")))
                .components(new Components()
                        .addSecuritySchemes("httpBasic", new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("basic")))
                .servers(List.of(
                        new Server().url("http://localhost:8081").description("Local Development Server")
                ));
    }

    @Bean
    public OpenApiCustomizer securityErrorResponses() {
        return openApi -> {
            openApi.getComponents().addSchemas("SecurityErrorResponse", new ObjectSchema()
                    .addProperty("type", new StringSchema().example("https://api.books.example.com/errors/unauthorized"))
                    .addProperty("title", new StringSchema().example("Unauthorized"))
                    .addProperty("status", new IntegerSchema().example(401))
                    .addProperty("detail", new StringSchema().example("Authentication is required to access this resource."))
                    .addProperty("timestamp", new StringSchema().format("date-time")));

            openApi.getPaths().values().forEach(path -> path.readOperations().forEach(operation -> {
                operation.getResponses().addApiResponse("401", securityResponse(
                        "Missing or invalid HTTP Basic credentials."));
                operation.getResponses().addApiResponse("403", securityResponse(
                        "The authenticated user does not have permission for this operation."));
            }));
        };
    }

    private ApiResponse securityResponse(String description) {
        return new ApiResponse()
                .description(description)
                .content(new Content().addMediaType("application/json",
                        new io.swagger.v3.oas.models.media.MediaType()
                                .schema(new io.swagger.v3.oas.models.media.Schema<>()
                                        .$ref("#/components/schemas/SecurityErrorResponse"))));
    }
}
