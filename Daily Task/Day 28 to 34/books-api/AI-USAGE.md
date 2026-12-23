# Day 34 AI review log

The review compared the original author controller, service, DTOs, repository, schema, and tests. The findings below describe missing or problematic API design, not existing practices that were already sound.

## Verified findings and corrections

1. **The author collection was unbounded.** `AuthorController` returned every author from `BookService.getAllAuthors()` as a raw list. An unbounded collection response has no client-controlled resource limit or page metadata and does not scale as the collection grows. `GET /api/v1/authors` now applies bounded pagination, allowlisted sorting, a stable ID tie-breaker, and returns `AuthorPageResponse`. Verified by `AuthorControllerTest.listAuthorsReturnsPageAndPassesPaginationAndSortOptions`, `AuthorControllerTest.listAuthorsRejectsInvalidPaginationSortingAndDirection`, and `AuthorServiceTest.paginationAppliesRequestedSortAndDeterministicIdTieBreaker`.

2. **Author reads were owned by the book service.** `BookService` implemented author list and detail reads alongside book operations, coupling two resource responsibilities. These methods and author DTO mapping now live in `AuthorService`; `BookService` retains author lookups needed for book relationships and the required nested book operations. Author route/service wiring is covered by `AuthorControllerTest.getAuthorReturnsOk`, while service behavior is covered by `AuthorServiceTest.paginationAppliesRequestedSortAndDeterministicIdTieBreaker`; nested routing is covered by `AuthorControllerTest.nestedAuthorBookEndpointsContinueToUseBookService`.

3. **The author resource had no create operation or validated write contract.** The original controller exposed no `POST /api/v1/authors` or author request DTO, so clients could not create the resource through its collection and there was no request validation contract. `AuthorRequest` now enforces non-blank values and the schema's maximum lengths; the service trims both fields, and POST returns `201 Created` with the created author's `Location`. Verified by `AuthorRequestValidationTest` and `AuthorControllerTest.createAuthorReturnsCreatedWithLocation` / `AuthorControllerTest.invalidAuthorRequestReturnsValidationProblemDetail`. Trimming is also asserted in `AuthorServiceTest.createTrimsAuthorFieldsBeforePersistence`.

4. **The author resource had no full-replacement operation.** Without `PUT /api/v1/authors/{id}`, clients could not replace author details using the resource's canonical CRUD interface. A validated PUT now updates name and country, returns `200 OK`, and preserves the existing not-found handling. Verified by `AuthorControllerTest.updateAuthorReturnsOk` and `AuthorServiceTest.updateAndDeleteMissingAuthorsReturnNotFound`.

5. **The author resource had no delete operation.** Without `DELETE /api/v1/authors/{id}`, the API could not remove authors or define the HTTP result for that operation. DELETE now returns `204 No Content` and does not add JPA cascade behavior; the existing schema's `ON DELETE SET NULL` remains unchanged. The HTTP contract is verified by `AuthorControllerTest.deleteAuthorReturnsNoContentWithoutBody`. `AuthorServiceIntegrationTest.deleteAuthorPreservesBooksAndSetsTheirAuthorToNull` passed against MySQL 8.0.43, confirming that deleting an author preserves associated books and sets their author reference to NULL.

## Existing good practices preserved

- API responses use the `Author` record rather than exposing `AuthorEntity`.
- The existing authors table and foreign key use `ON DELETE SET NULL`; the entity relationship has no delete cascade.
- The nested `GET /api/v1/authors/{id}/books` and `POST /api/v1/authors/{id}/books` routes continue to delegate book work to `BookService`.
- Validation and not-found failures continue to use the existing global ProblemDetail handling.
