package com.iams.api;

import com.iams.bootstrap.IamsSpringApplication;
import com.iams.domain.model.Asset;
import com.iams.infrastructure.inmemory.InMemoryAssetRepository;
import com.iams.infrastructure.inmemory.InMemoryAssignmentRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(
        classes = IamsSpringApplication.class,
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT
)
class AssetApiIntegrationTest {

    private static final String BASE_URL = "/api/assets";
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Value("${local.server.port}")
    private int port;

    @Autowired
    private InMemoryAssetRepository assetRepository;

    @Autowired
    private InMemoryAssignmentRepository assignmentRepository;

    @Test
    void listsAssetsAndCategories() throws Exception {
        HttpResponse<String> assets = get(BASE_URL);
        HttpResponse<String> categories = get("/api/asset-categories");

        assertEquals(200, assets.statusCode());
        assertTrue(assets.headers().firstValue("Content-Type").orElse("")
                .contains("application/json"));
        JsonNode assetPage = objectMapper.readTree(assets.body());
        assertEquals(0, assetPage.path("page").asInt());
        assertEquals(10, assetPage.path("size").asInt());
        assertTrue(assetPage.path("content").isArray());
        assertTrue(assetPage.has("totalElements"));
        assertTrue(assetPage.has("totalPages"));
        List<Long> ids = new ArrayList<>();
        assetPage.path("content").forEach(asset ->
                ids.add(asset.path("id").asLong()));
        assertEquals(ids.stream().sorted().toList(), ids);
        assertEquals(200, categories.statusCode());
        assertTrue(categories.body().contains("\"name\":\"Laptop\""));
    }

    @Test
    void paginatesAssetsAndSupportsRepeatedSortCriteria() throws Exception {
        Asset firstCreated = createAsset("API-PAGE-001", "Page Duplicate");
        Asset secondCreated = createAsset("API-PAGE-002", "Page Duplicate");
        Asset thirdCreated = createAsset("API-PAGE-003", "Page Duplicate");

        JsonNode first = objectMapper.readTree(get(
                BASE_URL + "?page=0&size=1&sort=id,desc"
        ).body());
        JsonNode middle = objectMapper.readTree(get(
                BASE_URL + "?page=1&size=1&sort=id,desc"
        ).body());
        JsonNode last = objectMapper.readTree(get(
                BASE_URL + "?page=2&size=1&sort=id,desc"
        ).body());
        JsonNode repeatedSort = objectMapper.readTree(get(
                BASE_URL + "?page=0&size=100&sort=name,asc&sort=id,desc"
        ).body());

        assertEquals(thirdCreated.getId(),
                first.path("content").get(0).path("id").asLong());
        assertEquals(secondCreated.getId(),
                middle.path("content").get(0).path("id").asLong());
        assertEquals(firstCreated.getId(),
                last.path("content").get(0).path("id").asLong());
        assertTrue(first.path("first").asBoolean());
        assertFalse(first.path("last").asBoolean());
        assertFalse(middle.path("first").asBoolean());
        assertFalse(middle.path("last").asBoolean());
        assertTrue(last.path("last").asBoolean());
        assertEquals(first.path("totalElements").asLong(),
                middle.path("totalElements").asLong());
        assertEquals(first.path("totalPages").asInt(),
                middle.path("totalPages").asInt());
        List<Long> duplicateNameIds = repeatedSort.path("content")
                .findParents("name")
                .stream()
                .filter(asset -> "Page Duplicate".equals(asset.path("name").asText()))
                .map(asset -> asset.path("id").asLong())
                .toList();
        assertEquals(List.of(
                thirdCreated.getId(),
                secondCreated.getId(),
                firstCreated.getId()
        ), duplicateNameIds);

        JsonNode empty = objectMapper.readTree(get(
                BASE_URL + "?page=2147483647&size=100"
        ).body());
        assertTrue(empty.path("content").isEmpty());
    }

    @Test
    void rejectsInvalidPaginationAndSortParametersAsProblemDetails()
            throws Exception {
        for (String query : List.of(
                "?page=-1",
                "?page=not-a-number",
                "?size=0",
                "?size=101",
                "?sort=unknown,asc",
                "?sort=id,sideways",
                "?sort=id"
        )) {
            HttpResponse<String> response = get(BASE_URL + query);
            assertProblemDetail(response, 400, BASE_URL);
        }
    }

    @Test
    void registersAndRetrievesAnAsset() throws Exception {
        HttpResponse<String> created = post(
                """
                {"assetTag":"API-CREATE-001","name":"API Laptop","category":"laptop"}
                """
        );

        assertEquals(201, created.statusCode());
        assertTrue(created.body().contains("\"status\":\"AVAILABLE\""));
        String location = created.headers().firstValue("Location").orElseThrow();
        assertTrue(location.matches(".*/api/assets/\\d+"));

        HttpResponse<String> retrieved = get(URI.create(location).getPath());
        assertEquals(200, retrieved.statusCode());
        assertTrue(retrieved.body().contains("\"assetTag\":\"API-CREATE-001\""));
        assertTrue(retrieved.body().contains("\"category\":\"Laptop\""));
    }

    @Test
    void mapsInvalidUnknownCategoryDuplicateAndMissingAsset() throws Exception {
        HttpResponse<String> invalid = post(
                """
                {"assetTag":" ","name":"Invalid","category":"Laptop"}
                """
        );
        HttpResponse<String> unknownCategory = post(
                """
                {"assetTag":"API-UNKNOWN-CATEGORY","name":"Unknown","category":"Hardware"}
                """
        );
        HttpResponse<String> first = post(
                """
                {"assetTag":"API-DUPLICATE-001","name":"First","category":"Laptop"}
                """
        );
        HttpResponse<String> duplicate = post(
                """
                {"assetTag":"api-duplicate-001","name":"Second","category":"Laptop"}
                """
        );
        HttpResponse<String> missing = get(BASE_URL + "/9223372036854775807");

        assertEquals(400, invalid.statusCode());
        assertTrue(invalid.body().contains("\"status\":400"));
        assertEquals(400, unknownCategory.statusCode());
        assertEquals(201, first.statusCode());
        assertEquals(409, duplicate.statusCode());
        assertTrue(duplicate.body().contains("\"status\":409"));
        assertEquals(404, missing.statusCode());
        assertTrue(missing.body().contains("\"status\":404"));
    }

    @Test
    void mapsMalformedBodiesAndNonNumericPathIdsToProblemDetail() throws Exception {
        HttpResponse<String> malformedJson = post(
                BASE_URL,
                "{\"assetTag\":\"BROKEN\",\"name\":"
        );
        HttpResponse<String> invalidJsonType = post(
                "/api/assets/1/assignments",
                "{\"employeeId\":\"not-a-number\"}"
        );
        HttpResponse<String> nonNumericAssetId = get(BASE_URL + "/not-a-number");

        assertProblemDetail(malformedJson, 400, BASE_URL);
        assertProblemDetail(invalidJsonType, 400, "/api/assets/1/assignments");
        assertProblemDetail(nonNumericAssetId, 400, BASE_URL + "/not-a-number");
        assertTrue(malformedJson.body().contains(
                "Request body is missing, malformed, or contains an invalid value."
        ));
    }

    @Test
    void returnsConsistentProblemDetailForBadRequestNotFoundAndConflict()
            throws Exception {
        HttpResponse<String> badRequest = post(
                "{\"assetTag\":\" \",\"name\":\"Invalid\",\"category\":\"Laptop\"}"
        );
        HttpResponse<String> notFound = get(BASE_URL + "/9223372036854775807");
        HttpResponse<String> created = post(
                "{\"assetTag\":\"API-PROBLEM-001\",\"name\":\"First\",\"category\":\"Laptop\"}"
        );
        HttpResponse<String> conflict = post(
                "{\"assetTag\":\"API-PROBLEM-001\",\"name\":\"Duplicate\",\"category\":\"Laptop\"}"
        );

        assertEquals(201, created.statusCode());
        assertProblemDetail(badRequest, 400, BASE_URL);
        assertProblemDetail(notFound, 404, BASE_URL + "/9223372036854775807");
        assertProblemDetail(conflict, 409, BASE_URL);
    }

    @Test
    void rejectsNegativeAndZeroAssetAndAssignmentPathIds() throws Exception {
        HttpResponse<String> negativeAsset = get(BASE_URL + "/-1");
        HttpResponse<String> zeroAsset = get(BASE_URL + "/0");
        HttpResponse<String> negativeAssignmentAsset = post(
                "/api/assets/-1/assignments",
                "{\"employeeId\":42}"
        );
        HttpResponse<String> negativeAssignment = post(
                "/api/assignments/-1/return",
                null
        );
        HttpResponse<String> zeroAssignment = post(
                "/api/assignments/0/return",
                null
        );

        assertEquals(400, negativeAsset.statusCode());
        assertTrue(negativeAsset.body().contains("\"status\":400"));
        assertEquals(400, zeroAsset.statusCode());
        assertTrue(zeroAsset.body().contains("\"status\":400"));
        assertEquals(400, negativeAssignmentAsset.statusCode());
        assertTrue(negativeAssignmentAsset.body().contains("\"status\":400"));
        assertEquals(400, negativeAssignment.statusCode());
        assertTrue(negativeAssignment.body().contains("\"status\":400"));
        assertEquals(400, zeroAssignment.statusCode());
        assertTrue(zeroAssignment.body().contains("\"status\":400"));
    }

    @Test
    void retrievesAssignmentByIdAndReturnsProblemDetailForInvalidOrMissingIds()
            throws Exception {
        Asset asset = assetRepository.save(new Asset(
                "API-ASSIGN-RETRIEVE",
                "Retrieval Laptop",
                "Laptop",
                Asset.STATUS_AVAILABLE
        ));
        HttpResponse<String> created = post(
                "/api/assets/" + asset.getId() + "/assignments",
                "{\"employeeId\":42}"
        );
        assertEquals(201, created.statusCode());
        String location = created.headers().firstValue("Location").orElseThrow();

        HttpResponse<String> retrieved = get(URI.create(location).getPath());
        assertEquals(200, retrieved.statusCode());
        assertTrue(retrieved.body().contains("\"assetId\":" + asset.getId()));
        assertTrue(retrieved.body().contains("\"employeeId\":42"));
        assertTrue(retrieved.body().contains("\"returnDate\":null"));

        HttpResponse<String> missing = get("/api/assignments/2147483647");
        assertEquals(404, missing.statusCode());
        assertTrue(missing.body().contains("\"status\":404"));
        assertTrue(missing.body().contains("Assignment not found"));

        HttpResponse<String> zero = get("/api/assignments/0");
        assertEquals(400, zero.statusCode());
        assertTrue(zero.body().contains("\"status\":400"));

        HttpResponse<String> negative = get("/api/assignments/-1");
        assertEquals(400, negative.statusCode());
        assertTrue(negative.body().contains("\"status\":400"));
    }

    @Test
    void preservesLongAssetIdsInLookupPathAndResponse() throws Exception {
        long largeId = (long) Integer.MAX_VALUE + 1L;
        assetRepository.save(new Asset(
                largeId,
                "API-LONG-ID",
                "Long ID Laptop",
                "Laptop",
                Asset.STATUS_AVAILABLE
        ));

        HttpResponse<String> response = get(BASE_URL + "/" + largeId);

        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains("\"id\":" + largeId));
        assertTrue(response.body().contains("\"assetTag\":\"API-LONG-ID\""));
    }

    @Test
    void assignsAndReturnsAssetWithLongId() throws Exception {
        long largeId = (long) Integer.MAX_VALUE + 1_234L;
        assetRepository.save(new Asset(
                largeId,
                "API-ASSIGN-LONG-ID",
                "Assignment Laptop",
                "Laptop",
                Asset.STATUS_AVAILABLE
        ));

        HttpResponse<String> assigned = post(
                "/api/assets/" + largeId + "/assignments",
                "{\"employeeId\":42}"
        );

        assertEquals(201, assigned.statusCode());
        assertTrue(assigned.body().contains("\"assetId\":" + largeId));
        assertTrue(assigned.body().contains("\"employeeId\":42"));
        String location = assigned.headers().firstValue("Location").orElseThrow();
        assertTrue(location.matches(".*/api/assignments/\\d+"));
        int assignmentId = Integer.parseInt(
                URI.create(location).getPath()
                        .substring(URI.create(location).getPath().lastIndexOf('/') + 1)
        );

        assertEquals(Asset.STATUS_ASSIGNED,
                assetRepository.findById(largeId).orElseThrow().getStatus());
        assertTrue(assignmentRepository.findById(assignmentId).isPresent());

        HttpResponse<String> returned = post(
                "/api/assignments/" + assignmentId + "/return",
                null
        );
        assertEquals(200, returned.statusCode());
        assertTrue(returned.body().contains("\"returnDate\""));
        HttpResponse<String> retrievedAfterReturn = get(
                "/api/assignments/" + assignmentId
        );
        assertEquals(200, retrievedAfterReturn.statusCode());
        assertTrue(retrievedAfterReturn.body().contains(
                "\"returnDate\":\"" + java.time.LocalDate.now() + "\""
        ));
        assertEquals(Asset.STATUS_AVAILABLE,
                assetRepository.findById(largeId).orElseThrow().getStatus());

        HttpResponse<String> repeatedReturn = post(
                "/api/assignments/" + assignmentId + "/return",
                null
        );
        assertEquals(409, repeatedReturn.statusCode());
    }

    @Test
    void rejectsMissingOrIneligibleEmployeesAndUnavailableAssets()
            throws Exception {
        Asset unavailable = assetRepository.save(new Asset(
                "API-ASSIGN-UNAVAILABLE",
                "Unavailable Laptop",
                "Laptop",
                Asset.STATUS_ASSIGNED
        ));

        HttpResponse<String> missingEmployee = post(
                "/api/assets/" + unavailable.getId() + "/assignments",
                "{\"employeeId\":9999}"
        );
        HttpResponse<String> nonEmployee = post(
                "/api/assets/" + unavailable.getId() + "/assignments",
                "{\"employeeId\":100}"
        );
        HttpResponse<String> missingAsset = post(
                "/api/assets/9223372036854775807/assignments",
                "{\"employeeId\":42}"
        );
        HttpResponse<String> unavailableAsset = post(
                "/api/assets/" + unavailable.getId() + "/assignments",
                "{\"employeeId\":42}"
        );
        HttpResponse<String> malformed = post(
                "/api/assets/" + unavailable.getId() + "/assignments",
                "{\"employeeId\":0}"
        );

        assertEquals(404, missingEmployee.statusCode());
        assertEquals(404, nonEmployee.statusCode());
        assertEquals(404, missingAsset.statusCode());
        assertEquals(409, unavailableAsset.statusCode());
        assertEquals(400, malformed.statusCode());

        HttpResponse<String> oversizedEmployee = post(
                "/api/assets/" + unavailable.getId() + "/assignments",
                "{\"employeeId\":2147483648}"
        );
        assertEquals(400, oversizedEmployee.statusCode());

        HttpResponse<String> missingAssignment = post(
                "/api/assignments/2147483647/return",
                null
        );
        assertEquals(404, missingAssignment.statusCode());

        assetRepository.save(new Asset(
                7_000L,
                "API-INCONSISTENT-RETURN",
                "Inconsistent Return Asset",
                "Laptop",
                Asset.STATUS_ASSIGNED
        ));
        com.iams.domain.model.Assignment inconsistentAssignment =
                assignmentRepository.create(new com.iams.application.port.AssignmentDraft(
                        7_000L,
                        42,
                        java.time.LocalDate.now()
                ));
        assetRepository.save(new Asset(
                7_000L,
                "API-INCONSISTENT-RETURN",
                "Inconsistent Return Asset",
                "Laptop",
                Asset.STATUS_AVAILABLE
        ));
        HttpResponse<String> inconsistent = post(
                "/api/assignments/" + inconsistentAssignment.getAssignmentId() + "/return",
                null
        );
        assertEquals(409, inconsistent.statusCode());
    }

    private HttpResponse<String> get(String path) throws Exception {
        return send(HttpRequest.newBuilder(url(path)).GET().build());
    }

    private Asset createAsset(String tag, String name) throws Exception {
        HttpResponse<String> response = post(
                "{\"assetTag\":\"" + tag + "\",\"name\":\"" + name
                        + "\",\"category\":\"Laptop\"}"
        );
        assertEquals(201, response.statusCode());
        return assetRepository.findAll().stream()
                .filter(asset -> tag.equals(asset.getAssetTag()))
                .findFirst()
                .orElseThrow();
    }

    private HttpResponse<String> post(String body) throws Exception {
        return post(BASE_URL, body);
    }

    private HttpResponse<String> post(String path, String body) throws Exception {
        HttpRequest.Builder builder = HttpRequest.newBuilder(url(path));
        if (body == null) {
            builder.POST(HttpRequest.BodyPublishers.noBody());
        } else {
            builder.header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body));
        }
        HttpRequest request = builder
                .build();
        return send(request);
    }

    private static void assertProblemDetail(
            HttpResponse<String> response,
            int status,
            String instance) {
        String title = switch (status) {
            case 400 -> "Bad Request";
            case 404 -> "Not Found";
            case 409 -> "Conflict";
            default -> throw new IllegalArgumentException(
                    "Unsupported test status: " + status
            );
        };
        assertEquals(status, response.statusCode());
        assertTrue(response.headers().firstValue("Content-Type").orElse("")
                .contains("application/problem+json"));
        assertTrue(response.body().contains("\"status\":" + status));
        assertTrue(response.body().contains("\"title\":\"" + title + "\""));
        assertTrue(response.body().contains("\"detail\":"));
        assertTrue(response.body().contains("\"instance\":\"" + instance + "\""));
    }

    private URI url(String path) {
        return URI.create("http://localhost:" + port + path);
    }

    private HttpResponse<String> send(HttpRequest request) throws Exception {
        return HttpClient.newHttpClient()
                .send(request, HttpResponse.BodyHandlers.ofString());
    }
}
