# Student Records API

Spring Boot 3.3.5 REST service for managing student records. Java 17, Spring Data JPA on an in-memory H2 database, five students loaded at startup.

## Project Structure

    com.dharan.studentrecords
        StudentRecordsApplication
        controller   StudentController
        service      StudentService
        repository   StudentRepository
        entity       Student
        dto          StudentRequest, StudentPatch, StudentResponse
        mapper       StudentMapper
        exception    StudentNotFoundException, DuplicateStudentException, GlobalExceptionHandler
        config       OpenApiConfig

    src/main/resources
        application.yml
        data.sql

    postman
        student-records.postman_collection.json
    openapi.json

## Architecture

A request passes through four layers, and each layer has one job.

1. Controller: maps URLs and HTTP verbs to methods, reads path variables, query parameters and the request body, runs Bean Validation with @Valid, and builds the HTTP response (status code and Location header). It holds no business logic.
2. Service: holds the rules (unique roll number and email, partial updates, not found handling) and defines the transaction boundary. It works with entities internally and talks to the outside with DTOs.
3. Repository: StudentRepository extends JpaRepository. It has derived queries (existsByRollNumberIgnoreCase, existsByEmailIgnoreCase) and one JPQL query for the optional filters.
4. Entity: Student is the JPA class mapped to the students table. It is never sent to or accepted from the client.

DTO records (StudentRequest, StudentPatch, StudentResponse) are the API contract. They carry the validation annotations and the OpenAPI examples, so the database model can change without breaking clients. StudentMapper is the single place that converts between DTOs and the entity.

Errors are handled in one place. GlobalExceptionHandler (a controller advice) turns every failure into a ProblemDetail response (application/problem+json), so controllers and services only throw exceptions and never build error responses.

## Endpoints

| Method | URL | Description | Status codes |
|--------|-----|-------------|--------------|
| GET | /api/v1/students | List students, optional query department, year, name | 200, 400 |
| GET | /api/v1/students/{id} | One student | 200, 400, 404 |
| POST | /api/v1/students | Create a student, Location header returned | 201, 400, 409 |
| PUT | /api/v1/students/{id} | Replace a student | 200, 400, 404, 409 |
| PATCH | /api/v1/students/{id} | Change only the fields sent | 200, 400, 404, 409 |
| DELETE | /api/v1/students/{id} | Delete a student | 204, 400, 404 |

## Request Body for POST and PUT

    {
      "rollNumber": "25IT021",
      "name": "Sanjay Raj",
      "email": "sanjay.raj@college.edu",
      "department": "IT",
      "yearOfStudy": 2,
      "cgpa": 8.35,
      "dateOfBirth": "2007-06-18"
    }

## Validation Rules

| Field | Rule |
|-------|------|
| rollNumber | required, format two digits, department letters, three digits (25IT021) |
| name | required, up to 60 characters |
| email | required, valid email, up to 100 characters |
| department | required, up to 20 characters |
| yearOfStudy | 1 to 4 |
| cgpa | required, 0 to 10, at most two decimals |
| dateOfBirth | required, in the past |

PATCH applies the same rules to the fields that are sent and leaves the others unchanged.

## Error Responses

All errors are problem details with type, title, status, detail and instance. Validation failures add an errors array of field and message.

| Case | Status |
|------|--------|
| Invalid field, malformed JSON, wrong type in the path or query | 400 |
| Student not found | 404 |
| Roll number or email already used | 409 |
| Unexpected failure (generic message, no internals) | 500 |

## API Documentation

Documented with springdoc-openapi (OpenAPI 3.0).

| What | Where |
|------|-------|
| Swagger UI | http://localhost:8080/swagger-ui.html |
| Spec from the running app | http://localhost:8080/v3/api-docs |
| Spec file | openapi.json |

Every endpoint has a summary, parameter descriptions and examples, request and response examples through @Schema on the DTOs, and all of its response codes. The shared error responses are defined once in OpenApiConfig.

## Endpoint Tests

- StudentControllerTest: 10 MockMvc tests covering list, filters, get, create with Location, duplicate, validation errors, malformed JSON, PUT, PATCH and DELETE.
- postman/student-records.postman_collection.json: 23 requests, each with a test on the status code. The create request keeps the new id from the Location header for the update and delete requests. The baseUrl variable is http://localhost:8080.
