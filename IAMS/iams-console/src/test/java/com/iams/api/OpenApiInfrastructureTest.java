package com.iams.api;

import com.iams.bootstrap.IamsSpringApplication;
import jakarta.persistence.EntityManagerFactory;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.core.env.Environment;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import javax.sql.DataSource;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(
        classes = IamsSpringApplication.class,
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT
)
class OpenApiInfrastructureTest {

    @Value("${local.server.port}")
    private int port;

    @Autowired
    private ApplicationContext applicationContext;

    @Autowired
    private Environment environment;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void startsWebApplicationWithoutDatabaseInfrastructure() {
        assertTrue(environment.acceptsProfiles(
                org.springframework.core.env.Profiles.of("in-memory")));
        assertTrue(applicationContext.getBeansOfType(DataSource.class).isEmpty());
        assertTrue(applicationContext.getBeansOfType(
                EntityManagerFactory.class).isEmpty());
        assertTrue(applicationContext.getBeansOfType(Flyway.class).isEmpty());
        assertTrue(applicationContext.getBeansOfType(
                org.springframework.data.repository.Repository.class).isEmpty());
    }

    @Test
    void servesOpenApiDocumentWithConfiguredMetadata() throws Exception {
        HttpResponse<String> response = get("/v3/api-docs");

        assertEquals(200, response.statusCode());
        assertTrue(response.headers()
                .firstValue("Content-Type")
                .orElse("")
                .contains("application/json"));
        JsonNode document = objectMapper.readTree(response.body());
        assertEquals("3.1.0", document.path("openapi").asText());
        assertEquals("IAMS REST API", document.path("info").path("title").asText());
        assertTrue(document.path("info").path("description").asText()
                .contains("Authentication and authorization are not implemented yet."));
        assertTrue(document.path("components").path("securitySchemes").isMissingNode());
        assertTrue(document.path("security").isMissingNode());

        assertOperation(document, "/api/assets", "get", "200");
        assertOperation(document, "/api/assets/{id}", "get", "200", "400", "404", "500");
        assertOperation(document, "/api/assets", "post", "201", "400", "409", "500");
        assertOperation(document, "/api/asset-categories", "get", "200", "500");
        assertOperation(document, "/api/assets/{assetId}/assignments", "post",
                "201", "400", "404", "409", "500");
        assertOperation(document, "/api/assignments/{assignmentId}", "get",
                "200", "400", "404", "500");
        assertOperation(document, "/api/assignments/{assignmentId}/return", "post",
                "200", "400", "404", "409", "500");

        assertTrue(document.at("/paths/~1api~1assets/get/description").asText().length() > 0);
        assertTrue(hasExample(document.at(
                "/paths/~1api~1assets/get/responses/200/content/application~1json")));
        assertEquals("#/components/schemas/AssetPageResponse",
                document.at("/paths/~1api~1assets/get/responses/200/content/application~1json/schema/$ref")
                        .asText());
        assertQueryParameter(document, "page", "0", "0");
        assertQueryParameter(document, "size", "10", "1");
        assertEquals(100, queryParameter(document, "size")
                .path("schema").path("maximum").asInt());
        assertTrue(queryParameter(document, "sort").path("description").asText()
                .contains("assetTag"));
        assertTrue(hasExample(document.at(
                "/paths/~1api~1assets/post/requestBody/content/application~1json")));
        assertTrue(hasExample(document.at(
                "/paths/~1api~1assets/post/responses/201/content/application~1json")));
        assertTrue(hasExample(document.at(
                "/paths/~1api~1asset-categories/get/responses/200/content/application~1json")));
        assertTrue(hasExample(document.at(
                "/paths/~1api~1assets~1{assetId}~1assignments/post/requestBody/content/application~1json")));
        assertTrue(hasExample(document.at(
                "/paths/~1api~1assets~1{assetId}~1assignments/post/responses/201/content/application~1json")));
        assertTrue(hasExample(document.at(
                "/paths/~1api~1assignments~1{assignmentId}/get/responses/200/content/application~1json")));
        assertTrue(hasExample(document.at(
                "/paths/~1api~1assignments~1{assignmentId}~1return/post/responses/200/content/application~1json")));
        assertPathParameter(document, "/api/assets/{id}", "id", "int64");
        assertPathParameter(document, "/api/assets/{assetId}/assignments", "assetId", "int64");
        assertPathParameter(document, "/api/assignments/{assignmentId}", "assignmentId", "int32");
        assertPathParameter(document, "/api/assignments/{assignmentId}/return",
                "assignmentId", "int32");
        assertEquals("/api/assets/2147483648",
                document.at("/paths/~1api~1assets/post/responses/201/headers/Location/schema/example")
                        .asText());
        assertTrue(document.at("/paths/~1api~1assets/post/responses/201/headers/Location")
                .isObject());
        assertTrue(document.at("/paths/~1api~1assets~1{assetId}~1assignments/post/responses/201/headers/Location")
                .isObject());

        assertProblemDetailResponse(document, "/api/assets", "post",
                "400", "409", "500");
        assertProblemDetailResponse(document, "/api/assets/{id}", "get",
                "400", "404", "500");
        assertProblemDetailResponse(document, "/api/assets", "get", "500");
        assertProblemDetailResponse(document, "/api/asset-categories", "get", "500");
        assertProblemDetailResponse(document, "/api/assets/{assetId}/assignments", "post",
                "400", "404", "409", "500");
        assertProblemDetailResponse(document, "/api/assignments/{assignmentId}", "get",
                "400", "404", "500");
        assertProblemDetailResponse(document, "/api/assignments/{assignmentId}/return", "post",
                "400", "404", "409", "500");

        JsonNode assignRequest = document.at(
                "/components/schemas/AssignAssetRequest"
        );
        assertTrue(containsText(assignRequest.path("required"), "employeeId"));
        assertTrue(assignRequest.at("/properties/employeeId/exclusiveMinimum").asBoolean()
                || assignRequest.at("/properties/employeeId/minimum").asInt() >= 1);
        JsonNode returnDate = document.at(
                "/components/schemas/AssignmentResponse/properties/returnDate"
        );
        assertTrue(returnDate.path("nullable").asBoolean()
                        || containsText(returnDate.path("type"), "null"),
                "AssignmentResponse.returnDate must be nullable in OpenAPI.");
    }

    private static void assertOperation(
            JsonNode document,
            String path,
            String method,
            String... statuses) {
        JsonNode operation = document.at(
                "/paths/" + path.replace("/", "~1") + "/" + method
        );
        assertTrue(operation.isObject(), method.toUpperCase() + " " + path + " is documented.");
        assertTrue(operation.path("summary").isTextual());
        assertTrue(operation.path("description").isTextual()
                        && !operation.path("description").asText().isBlank(),
                method.toUpperCase() + " " + path + " needs a description.");
        for (String status : statuses) {
            assertTrue(operation.path("responses").has(status),
                    method.toUpperCase() + " " + path + " needs response " + status);
        }
    }

    private static void assertProblemDetailResponse(
            JsonNode document,
            String path,
            String method,
            String... statuses) {
        JsonNode operation = document.at(
                "/paths/" + path.replace("/", "~1") + "/" + method
        );
        for (String status : statuses) {
            assertEquals("#/components/schemas/ProblemDetail",
                    operation.at("/responses/" + status
                            + "/content/application~1problem+json/schema/$ref").asText(),
                    method.toUpperCase() + " " + path + " response " + status);
        }
    }

    private static void assertPathParameter(
            JsonNode document,
            String path,
            String name,
            String format) {
        JsonNode parameters = document.at(
                "/paths/" + path.replace("/", "~1") + "/"
                        + (path.contains("/assignments") && path.endsWith("assignments")
                        ? "post" : "get") + "/parameters"
        );
        if (path.endsWith("/return")) {
            parameters = document.at(
                    "/paths/" + path.replace("/", "~1") + "/post/parameters"
            );
        }

        JsonNode parameter = null;
        for (JsonNode candidate : parameters) {
            if (name.equals(candidate.path("name").asText())) {
                parameter = candidate;
                break;
            }
        }
        assertTrue(parameter != null, "Missing path parameter " + name + " on " + path);
        assertTrue(parameter.path("description").isTextual()
                        && !parameter.path("description").asText().isBlank());
        assertEquals(format, parameter.at("/schema/format").asText());
        assertTrue(parameter.at("/schema/minimum").asInt() >= 1);
    }

    private static void assertQueryParameter(
            JsonNode document,
            String name,
            String defaultValue,
            String minimum) {
        JsonNode parameter = queryParameter(document, name);
        assertTrue(parameter.isObject(), name + " query parameter is documented.");
        assertEquals("query", parameter.path("in").asText());
        assertEquals(defaultValue, parameter.path("schema").path("default").asText());
        assertEquals(Integer.parseInt(minimum),
                parameter.path("schema").path("minimum").asInt());
    }

    private static JsonNode queryParameter(JsonNode document, String name) {
        for (JsonNode parameter : document.at(
                "/paths/~1api~1assets/get/parameters"
        )) {
            if (name.equals(parameter.path("name").asText())) {
                return parameter;
            }
        }
        return document.path("missing-query-parameter");
    }

    private static boolean containsText(JsonNode array, String expected) {
        if (!array.isArray()) {
            return false;
        }
        for (JsonNode value : array) {
            if (expected.equals(value.asText())) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasExample(JsonNode mediaType) {
        return mediaType.has("example")
                || (mediaType.path("examples").isObject()
                && !mediaType.path("examples").isEmpty());
    }

    @Test
    void servesSwaggerUi() throws Exception {
        HttpResponse<String> response = get("/swagger-ui/index.html");

        assertEquals(200, response.statusCode());
        assertTrue(response.headers()
                .firstValue("Content-Type")
                .orElse("")
                .contains("text/html"));
        assertTrue(response.body().toLowerCase().contains("swagger"));
    }

    private HttpResponse<String> get(String path) throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + path))
                .GET()
                .build();
        return HttpClient.newHttpClient()
                .send(request, HttpResponse.BodyHandlers.ofString());
    }
}
