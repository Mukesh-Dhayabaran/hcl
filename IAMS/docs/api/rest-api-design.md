# IAMS REST API Design

## 1. Implemented endpoints

| Resource | Method | Endpoint | Request / Parameters | Success response | Success status |
|---|---|---|---|---|---|
| Assets | GET | `/api/assets` | `page`, `size`, and repeatable `sort` query parameters | `AssetPageResponse` | 200 OK |
| Assets | GET | `/api/assets/{id}` | Path: `id` (`Long`) | `AssetResponse` | 200 OK |
| Assets | POST | `/api/assets` | `RegisterAssetRequest`: `assetTag`, `name`, `category` | `AssetResponse`; `Location: /api/assets/{id}` | 201 Created |
| Asset Categories | GET | `/api/asset-categories` | No parameters | `AssetCategoryResponse[]` | 200 OK |
| Assignments | POST | `/api/assets/{assetId}/assignments` | Path: `assetId` (`Long`); body: `{"employeeId": 42}` | `AssignmentResponse`; `Location: /api/assignments/{assignmentId}` | 201 Created |
| Assignments | GET | `/api/assignments/{assignmentId}` | Path: `assignmentId` (`int`, positive) | `AssignmentResponse` | 200 OK |
| Assignment Returns | POST | `/api/assignments/{assignmentId}/return` | Path: `assignmentId` (`int`); no body | `AssignmentResponse` with `returnDate` populated | 200 OK |

### Asset pagination and sorting

`GET /api/assets` returns a page rather than an unbounded array. `page` is
zero-based and defaults to `0`; `size` defaults to `10` and must be between
`1` and `100`. Sorting defaults to `id,asc`. Supported properties are `id`,
`assetTag`, `name`, `category`, and `status`; direction must be `asc` or
`desc`. Repeat `sort` to apply multiple criteria. When the sort does not
include `id`, ascending ID is appended as a deterministic tie-breaker.

Example request:

```text
GET /api/assets?page=0&size=10&sort=assetTag,asc
```

Example response:

```json
{
  "content": [
    {
      "id": 2147483648,
      "assetTag": "AST-001",
      "name": "Dell Laptop",
      "category": "Laptop",
      "status": "AVAILABLE"
    }
  ],
  "page": 0,
  "size": 10,
  "totalElements": 42,
  "totalPages": 5,
  "first": true,
  "last": false
}
```

## 2. Request and response models

### RegisterAssetRequest

```json
{
  "assetTag": "AST-001",
  "name": "Dell Laptop",
  "category": "Laptop"
}
```

All three fields are required and must not be blank.

### AssetResponse

```json
{
  "id": 2147483648,
  "assetTag": "AST-001",
  "name": "Dell Laptop",
  "category": "Laptop",
  "status": "AVAILABLE"
}
```

### AssetCategoryResponse

```json
{
  "name": "Laptop"
}
```

### AssignAssetRequest

```json
{
  "employeeId": 42
}
```

The employee ID must be positive. The referenced user must exist and have the `EMPLOYEE` role.

### AssignmentResponse

```json
{
  "assignmentId": 1,
  "assetId": 2147483648,
  "employeeId": 42,
  "assignmentDate": "2026-12-17",
  "returnDate": null
}
```

`returnDate` is null while the assignment is active. It is populated when the asset is returned.

## 3. Error response design

Errors use RFC 7807-style `ProblemDetail` responses.

Example:

```json
{
  "type": "about:blank",
  "title": "Not Found",
  "status": 404,
  "detail": "Asset not found",
  "instance": "/api/assets/999"
}
```

| Condition | HTTP status |
|---|---|
| Invalid request data or business validation | 400 Bad Request |
| Malformed JSON or invalid numeric input | 400 Bad Request |
| Asset not found | 404 Not Found |
| Assignment not found | 404 Not Found |
| Employee not found or not eligible | 404 Not Found |
| Duplicate asset tag | 409 Conflict |
| Asset unavailable or already assigned | 409 Conflict |
| Assignment already returned | 409 Conflict |
| Inconsistent assignment or asset state | 409 Conflict |
| Invalid (zero or negative) asset or assignment ID path value | 400 Bad Request |
| Unexpected server error | 500 Internal Server Error |

The implemented REST endpoints document and return `application/problem+json`
for these errors. The response includes the HTTP status, title, detail, and
request URI as `instance`. The 500 response uses a generic detail; internal
exception information is logged server-side and is not included in the response.

## 4. Identifier conventions

- Asset IDs use Java `Long` and the database signed `BIGINT` range.
- Assignment IDs use Java `int` and the current signed SQL `INT` range.
- Employee IDs use positive Java `int` values in the current assignment request contract.
- IDs outside the supported range are rejected rather than silently truncated.

## 5. Business rules

- Newly registered assets start with `AVAILABLE` status.
- An asset must be available before it can be assigned.
- An assignment requires an existing employee with the `EMPLOYEE` role.
- An assignment can be returned only once.
- The return date is determined by the server.
- Assignment and return operations must preserve asset availability and assignment consistency.

## 6. Authentication and authorization

Authentication and endpoint-level authorization are not yet implemented.

The current assignment endpoint accepts an employee ID in the request body. This is a lookup value, not a verified authenticated identity. It must not be treated as proof of the caller's identity.

Future security implementation must define:

- 401 Unauthorized for unauthenticated requests.
- 403 Forbidden for authenticated users without permission.
- Role-based access for employee, IT Asset Manager and administrator workflows.

These are future security policies, not currently implemented endpoint guarantees.

## 7. API implementation status

| Module | Status | Notes |
|---|---|---|
| Assets | Implemented | List, retrieve and register |
| Asset Categories | Implemented | List categories |
| Assignments | Partially implemented | Retrieve by ID, create and return; listing is absent |
| Asset Requests | Planned | No REST endpoints yet |
| Warranty | Planned | No REST endpoints yet |
| Maintenance | Planned | No REST endpoints yet |
| Software Licences and Seats | Planned | No REST endpoints yet |
| Disposal | Planned | No REST endpoints yet |
| Authentication and Authorization | Planned | Required before production use |

## 8. API documentation locations

- Swagger UI: `/swagger-ui/index.html`
- OpenAPI document: `/v3/api-docs`
- Controllers: `iams-console/src/main/java/com/iams/api/`
- API integration tests: `iams-console/src/test/java/com/iams/api/AssetApiIntegrationTest.java`

This document describes the currently implemented API surface. Planned modules are explicitly distinguished from implemented endpoints.
