package com.dharan.studentrecords.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.examples.Example;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.ArraySchema;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.IntegerSchema;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI studentOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Student Records API")
                        .version("v1")
                        .description("Manage student records. Errors are returned as problem details (application/problem+json)."))
                .components(new Components()
                        .addSchemas("Problem", problemSchema())
                        .addSchemas("FieldProblem", fieldProblemSchema())
                        .addResponses("ValidationFailed", problem("Validation failed or the body could not be read",
                                examples(
                                        example("Invalid field", validation("/api/v1/students", "email",
                                                "must be a well-formed email address")),
                                        example("Malformed body", body(400, "Bad Request", "Failed to read request",
                                                "/api/v1/students")))))
                        .addResponses("BadRequest", problem("A path or query value has the wrong type",
                                examples(example("Wrong type", body(400, "Bad Request",
                                        "Failed to convert 'id' with value: 'abc'", "/api/v1/students/abc")))))
                        .addResponses("NotFound", problem("Student not found",
                                examples(example("Missing student", body(404, "Student not found",
                                        "No student with id 99", "/api/v1/students/99")))))
                        .addResponses("Conflict", problem("Roll number or email already used",
                                examples(example("Duplicate roll number", body(409, "Conflict",
                                        "A student with roll number 23IT001 already exists", "/api/v1/students")))))
                        .addResponses("InternalError", problem("Unexpected server error",
                                examples(example("Unexpected", body(500, "Internal server error",
                                        "Something went wrong on the server", "/api/v1/students"))))));
    }

    private Schema<?> problemSchema() {
        return new ObjectSchema()
                .addProperty("type", new StringSchema().example("about:blank"))
                .addProperty("title", new StringSchema().example("Validation failed"))
                .addProperty("status", new IntegerSchema().example(400))
                .addProperty("detail", new StringSchema().example("Request has 1 invalid field(s)"))
                .addProperty("instance", new StringSchema().example("/api/v1/students"))
                .addProperty("errors", new ArraySchema().items(new Schema<Object>().$ref("#/components/schemas/FieldProblem")));
    }

    private Schema<?> fieldProblemSchema() {
        return new ObjectSchema()
                .addProperty("field", new StringSchema().example("email"))
                .addProperty("message", new StringSchema().example("must be a well-formed email address"));
    }

    private ApiResponse problem(String description, Map<String, Example> examples) {
        MediaType media = new MediaType().schema(new Schema<Object>().$ref("#/components/schemas/Problem"));
        media.setExamples(examples);
        return new ApiResponse().description(description)
                .content(new Content().addMediaType("application/problem+json", media));
    }

    private Map<String, Example> examples(Object[]... named) {
        Map<String, Example> result = new LinkedHashMap<>();
        for (Object[] pair : named) {
            result.put((String) pair[0], (Example) pair[1]);
        }
        return result;
    }

    private Object[] example(String name, Object value) {
        Example example = new Example();
        example.setValue(value);
        return new Object[] {name, example};
    }

    private Map<String, Object> body(int status, String title, String detail, String instance) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("type", "about:blank");
        map.put("title", title);
        map.put("status", status);
        map.put("detail", detail);
        map.put("instance", instance);
        return map;
    }

    private Map<String, Object> validation(String instance, String field, String message) {
        Map<String, Object> map = body(400, "Validation failed", "Request has 1 invalid field(s)", instance);
        map.put("errors", List.of(Map.of("field", field, "message", message)));
        return map;
    }
}
