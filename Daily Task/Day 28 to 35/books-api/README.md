# Books API — Day 37

This Spring Boot REST API demonstrates Spring Data JPA entity relationships, paginated and sorted searches, fetch joins, transactional stock borrowing, rollback, and optimistic locking. It retains the existing JSON/XML book representations, validation rules, CRUD endpoints, and ProblemDetail error responses.

## Technologies

- Java 17 and Spring Boot 3.4.1
- Spring MVC, Jakarta Bean Validation, Spring Security, Spring Data JPA, and Hibernate
- MySQL with Flyway-managed schema migrations
- JUnit 5 and Spring Boot Test

## Entity relationship and ownership

`BookEntity.authorEntity` is the owning `@ManyToOne(fetch = LAZY)` side and writes the existing nullable `books.author_id` foreign key. `AuthorEntity.books` is the inverse `@OneToMany(mappedBy = "authorEntity")` side. There is no cascade or orphan removal. The owning-side setter keeps both in-memory references synchronized when creating or changing an author relationship; the separate `Book.author` string remains in place for API and database compatibility. Entity classes are not serialized by the API, and do not implement recursive `toString`, equality, or hash-code methods.

## Paginated book search

`GET /api/v1/books` retains the optional `title`, `author`, `category`, and `available` filters and returns a `BookPageResponse` containing `content` (the existing `Book` DTO), `page`, `size`, `totalElements`, `totalPages`, `first`, and `last`.

| Parameter | Default | Allowed values |
|---|---:|---|
| `page` | `0` | Zero or greater |
| `size` | `10` | 1–100 |
| `sortBy` | `id` | `id`, `title`, `author`, `category`, `availableCopies` |
| `direction` | `ASC` | `ASC`, `DESC` |

Invalid page, size, sort field, or direction values use the existing HTTP 400 ProblemDetail conventions. When sorting by a non-ID field, ID ascending is added as a stable tie-breaker.

The paginated repository query uses an explicit JPQL `LEFT JOIN FETCH` for the to-one `authorEntity` relation and a matching explicit count query. It does not fetch-join the collection side, so pagination remains safe. DTO conversion uses the already fetched author relation and does not issue one author query per result.

## Borrowing and concurrency

`POST /api/v1/books/{id}/borrow` accepts JSON such as `{"quantity": 1}`. Quantity must be positive. The service performs the stock check and decrement inside a transaction, returning the updated `Book`; a missing book is 404 and insufficient stock is 409.

`BookEntity.version` is managed by JPA optimistic locking. Flyway migration `V3__add_book_version.sql` adds the non-null version column with an initial value of zero; the existing V1 and V2 migrations are unchanged and Hibernate remains configured with `ddl-auto=validate`. Conflicting updates return HTTP 409.

The MySQL integration tests exercise successful and rejected borrows, and prove rollback without production-only failure hooks: a test starts an outer `TransactionTemplate` transaction, calls the proxied transactional service, throws a test exception after the service returns, then verifies stock in a new transaction. The optimistic-lock test retains a detached stale copy, commits a competing update, and verifies that flushing the stale copy fails. Pagination tests assert filtering, sorting, and metadata. Hibernate statistics verify that a paginated search performs exactly the content query and count query regardless of result count.

## Author CRUD and pagination

- `GET /api/v1/authors` returns an `AuthorPageResponse` with `content`, `page`, `size`, `totalElements`, `totalPages`, `first`, and `last`.
- `GET /api/v1/authors/{id}`, `POST /api/v1/authors`, `PUT /api/v1/authors/{id}`, and `DELETE /api/v1/authors/{id}` provide author retrieval and CRUD. Creation returns `201 Created` with a `Location` header, replacement returns `200 OK`, and deletion returns `204 No Content`.
- Author listing uses `page=0`, `size=10` by default, constrains size to 1–100, and permits `sortBy=id|name|country` with `direction=ASC|DESC`. Non-ID sorts use ID ascending as a stable tie-breaker.
- Author create and replacement bodies require a non-blank `name` (maximum 100 characters) and `country` (maximum 80 characters); both values are trimmed before persistence. Errors use the existing ProblemDetail structure.
- Deleting an author preserves related books and clears their author relationship through the existing database `ON DELETE SET NULL` constraint.

## Other endpoints and validation

- Books: `GET /api/v1/books`, `GET /api/v1/books/{id}`, `POST /api/v1/books`, `PUT /api/v1/books/{id}`, `PATCH /api/v1/books/{id}`, `DELETE /api/v1/books/{id}`, and the borrow endpoint above.
- Nested author-book routes remain available: `GET /api/v1/authors/{id}/books` and `POST /api/v1/authors/{id}/books`.
- Create and replacement requests retain the existing ISBN checksum, required-field, length, inventory, and optional positive `authorId` validation. Partial updates validate supplied fields only.
- Validation, malformed payload, invalid parameter, not-found, and conflict errors are handled centrally as ProblemDetail responses.

## Authentication and authorization

Authentication verifies who is making a request; authorization determines what that authenticated user may do. The API uses HTTP Basic authentication over the Spring Security filter chain. The chain extracts and verifies Basic credentials, applies CORS and URL authorization rules, and invokes the custom JSON handlers for authentication and access-denied failures. Swagger UI and OpenAPI JSON are public; the Books and Authors APIs require a valid account.

`DatabaseUserDetailsService` loads enabled users and their roles from the `users`, `roles`, and `user_roles` tables. Passwords are stored only as BCrypt hashes using Spring's `BCryptPasswordEncoder`; credentials are never seeded by Flyway. A role is stored as an authority such as `ROLE_ADMIN`. URL rules use `hasRole("ADMIN")`, which checks the corresponding `ROLE_ADMIN` authority. Controller `@PreAuthorize` annotations repeat the role policy at method invocation time. Security checks intentionally do not appear in service methods so direct service tests and internal service use do not require a web security context.

| Operation | USER | ADMIN |
|---|---:|---:|
| List/get books | Allow | Allow |
| Borrow books | Allow | Allow |
| Create/update/patch/delete books | Deny | Allow |
| List/get authors | Allow | Allow |
| Get books by author | Allow | Allow |
| Create/update/delete authors | Deny | Allow |
| Add a book under an author | Deny | Allow |

### Provisioning accounts

There is no public registration endpoint. Create each account as a separate, explicitly enabled, non-web command-line operation. Set the inputs in the process environment; do not put real passwords in source control or command history. The operation hashes the password, accepts only the `USER` or `ADMIN` role, and refuses to change an existing username.

PowerShell example for a USER account (supply a unique, strong password securely):

```powershell
$env:DB_USERNAME = "<your-mysql-username>"
$env:DB_PASSWORD = "<your-mysql-password>"
$env:BOOKS_PROVISIONING_ENABLED = "true"
$env:BOOKS_PROVISIONING_USERNAME = "demo-user"
$env:BOOKS_PROVISIONING_PASSWORD = "<secure-user-password>"
$env:BOOKS_PROVISIONING_ROLE = "USER"
.\mvnw.cmd spring-boot:run -Dspring-boot.run.arguments="--spring.main.web-application-type=none"
```

Run the operation again with a distinct username, a separately supplied password, and `BOOKS_PROVISIONING_ROLE=ADMIN` to provision the ADMIN account. After each successful run, set `BOOKS_PROVISIONING_ENABLED=false` or remove it before starting the API normally. The default is disabled, so normal application startup does not provision users. A duplicate username is an error; it never triggers password replacement.

### Postman, CSRF, and CORS

In Postman, select **Authorization → Basic Auth**, enter the provisioned username and password, and send requests to `http://localhost:8081`. Do not send Basic credentials over an untrusted network; use TLS outside local development.

CSRF protection is disabled because this is a stateless, Postman-oriented REST API using explicit HTTP Basic credentials. This is not a blanket recommendation for browser applications: browsers may automatically resend cached Basic credentials, so a malicious site could cause authenticated cross-site requests. For browser-facing deployments, reassess CSRF protection and prefer an appropriate browser-safe authentication design.

CORS is restricted to explicit configured origins. Set `BOOKS_ALLOWED_ORIGINS` to a comma-separated list such as `https://library.example.com,http://localhost:3000`; wildcard origins are rejected. CORS controls which browser origins may read responses and does not replace authentication or authorization.

Unauthenticated requests and invalid credentials return HTTP 401; authenticated users lacking permission receive HTTP 403. Both use `application/json` with the same fields:

```json
{
  "type": "https://api.books.example.com/errors/unauthorized",
  "title": "Unauthorized",
  "status": 401,
  "detail": "Authentication is required to access this resource.",
  "timestamp": "2026-12-30T10:20:30Z"
}
```

The 403 response uses type `https://api.books.example.com/errors/forbidden`, title `Forbidden`, status `403`, a generic authorization detail, and a timestamp. These responses are written in the security filter chain and do not depend on the MVC exception advice.

## Database configuration

The application uses a local MySQL database named `books_db` on port `3306`. Set `DB_USERNAME` and `DB_PASSWORD` in the environment; credentials must not be added to source files.

PowerShell:

```powershell
$env:DB_USERNAME = "<your-mysql-username>"
$env:DB_PASSWORD = "<your-mysql-password>"
```

Flyway applies `V1__create_books_and_authors_schema.sql`, `V2__seed_initial_books_and_authors.sql`, `V3__add_book_version.sql`, and `V4__create_users_and_roles.sql`. V4 creates the constrained users, roles, and user-role relationship tables and seeds only the `ROLE_USER` and `ROLE_ADMIN` role names. Hibernate validates the schema; it is not recreated by the application.

## Run and verify

From `books-api`:

```powershell
.\mvnw.cmd spring-boot:run
```

The API listens on port `8081`; OpenAPI JSON is served at `/v3/api-docs`. Run the focused author and Books controller/validation tests, followed by the MySQL-backed integration tests and complete verification:

```powershell
.\mvnw.cmd "-Dtest=SecurityAuthorizationTest" test
.\mvnw.cmd "-Dtest=AuthorRequestValidationTest,AuthorControllerTest,AuthorServiceTest,BookControllerValidationTest" test
.\mvnw.cmd "-Dtest=AuthorServiceIntegrationTest,BooksDataAccessIntegrationTest" test
.\mvnw.cmd clean verify
```
