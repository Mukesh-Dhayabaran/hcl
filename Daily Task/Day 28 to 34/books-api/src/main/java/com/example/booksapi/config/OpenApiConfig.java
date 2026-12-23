package com.example.booksapi.config;

import com.example.booksapi.exception.GlobalExceptionHandler;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.servers.Server;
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
                        .description("RESTful library books and authors API with validation, pagination, fetch joins, transactional borrowing, optimistic locking, JSON/XML content negotiation, and ProblemDetail errors.")
                        .contact(new Contact()
                                .name("HCL JFS-18 Books API")
                                .email("support@library.example.com"))
                        .license(new License()
                                .name("MIT License")
                                .url("https://opensource.org/licenses/MIT")))
                .servers(List.of(
                        new Server().url("http://localhost:8081").description("Local Development Server")
                ))
                .addSecurityItem(new SecurityRequirement());
    }
}