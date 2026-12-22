# Day 30: Books API Validation and Error Handling

This project demonstrates request validation and centralized error handling in a Spring Boot REST API for managing books. Create and replacement requests are validated before they reach the service, partial updates validate only the supplied fields, and API errors use consistent HTTP status codes and ProblemDetail responses.

## Technologies

- Java 17
- Spring Boot 3.4.1 and Spring MVC
- Jakarta Bean Validation with Hibernate Validator
- Spring Data JPA, MySQL, and Flyway
- JUnit 5, Spring MVC Test, and Mockito

## Project structure

```text
src/main/java/com/example/booksapi/
  controller/    REST endpoints, including BookController
  exception/     Domain exceptions and GlobalExceptionHandler
  model/         Book, BookRequest, and BookPatchRequest
  service/       Book business logic
  validation/    @ValidIsbn and IsbnValidator
src/main/resources/
  db/migration/  Flyway schema and seed migrations
src/test/java/com/example/booksapi/
  controller/    MVC validation and error-response tests
  model/         DTO Bean Validation tests
  validation/    ISBN validator unit tests
```

## Book request validation

`POST /api/v1/books` and `PUT /api/v1/books/{id}` accept a `BookRequest`. The controller applies `@Valid` so invalid input is rejected before service invocation.

- `isbn` is required with `@NotBlank` and must pass the custom ISBN checksum validator.
- `title` is required and must contain 2–150 characters.
- `author` is required and must contain 2–100 characters.
- `category` is required and must contain 2–60 characters.
- `availableCopies` is required and must be from 0 to 1000 inclusive.
- `authorId` is optional; when supplied, it must be positive.

### Example valid request

```json
{
  "authorId": null,
  "isbn": "9780132350884",
  "title": "Clean Code",
  "author": "Robert C. Martin",
  "category": "Software Engineering",
  "availableCopies": 5
}
```

## PATCH validation

`PATCH /api/v1/books/{id}` accepts a `BookPatchRequest`; every field may be `null` to leave it unchanged. Supplied `authorId` must be positive, `availableCopies` must be 0–1000 inclusive, and supplied title, author, and category values must meet their respective length bounds and cannot be blank. A blank ISBN is accepted by the ISBN validator and ignored by the patch service; a nonblank ISBN must have a valid checksum.

## Custom ISBN validation

`@ValidIsbn` uses `IsbnValidator` to accept checksum-valid ISBN-10 and ISBN-13 values. ISBN-10 supports an uppercase `X` check digit. ASCII digits are required for numeric ISBN characters. Whitespace and hyphens are removed before validation. `null` and blank values are accepted by the custom validator so required-field validation can be handled separately by `@NotBlank`; this allows ISBN to remain optional in a patch request.

Examples of valid values include `0132350882`, `080442957X`, and `9780132350884`.

## Global error handling

`GlobalExceptionHandler`, registered with `@RestControllerAdvice`, maps request validation failures, malformed request bodies, invalid parameter types, missing books/authors, and invalid arguments to appropriate responses. Validation and malformed-body errors return HTTP 400; missing resources return HTTP 404. The responses use Spring's `ProblemDetail` format. Validation responses include an `errors` array with the field, rejected value, and message.

### Example validation error

```json
{
  "type": "https://api.books.example.com/errors/validation-failed",
  "title": "Validation Failed",
  "status": 400,
  "detail": "Request validation failed for 1 field(s)",
  "instance": "/api/v1/books",
  "timestamp": "2026-12-22T08:30:00Z",
  "errors": [
    {
      "field": "isbn",
      "rejectedValue": "0132350884",
      "message": "Invalid ISBN format. Must be a valid 10-digit or 13-digit ISBN (e.g., 978-0132350884)"
    }
  ]
}
```

## Database configuration

The application connects to a local MySQL database named `books_db` on port `3306`. Set `DB_USERNAME` and `DB_PASSWORD` in the environment before starting the application; do not put credentials in source files or commit them.

PowerShell example (replace the placeholders locally):

```powershell
$env:DB_USERNAME = "<your-mysql-username>"
$env:DB_PASSWORD = "<your-mysql-password>"
```

## Run the application

From the project directory, set the database environment variables and run:

```powershell
mvn spring-boot:run
```

The API listens on port `8081` by default.

## Run tests

Run the complete Maven verification suite:

```powershell
mvn clean verify
```

Run the validation-focused tests:

```powershell
mvn "-Dtest=IsbnValidatorTest,BookRequestValidationTest,BookPatchRequestValidationTest,BookControllerValidationTest" test
```

The validator, DTO, and MVC-slice tests do not connect to MySQL. The existing full application context test may require a running MySQL instance and the database environment variables above.
