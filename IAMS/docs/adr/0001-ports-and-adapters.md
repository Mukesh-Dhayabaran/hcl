# ADR-0001: Adopt Ports and Adapters for IAMS

- **Status:** Proposed
- **Date:** 2026-12-16
- **Scope:** Application structure, interfaces, persistence, and incremental migration
- **Supersedes:** None

## Context

IAMS is currently a Java 21 console application:

- `iams-console/src/main/java/com/iams/console/AssetManagementApplication.java` constructs the in-memory runtime.
- `iams-console/src/main/java/com/iams/console/AssetManagementMenu.java` combines console input/output, workflow coordination, and mutable state.
- `iams-console/src/main/java/com/iams/repository/CrudRepository.java` defines a generic repository contract.
- `iams-console/src/main/java/com/iams/repository/InMemoryRepository.java` provides collection-backed persistence.
- `iams-console/src/main/resources/assets.csv` provides seed asset data through `AssetCsvLoader`.
- The SQL files under `database/` describe proposed MySQL behavior but are not connected to the Java runtime.

The existing asset request model stores only asset, employee, request date, and status: `iams-console/src/main/java/com/iams/domain/model/AssetRequest.java`. Approval and rejection are currently performed inside the console workflow at `AssetManagementMenu.java:1316-1454`.

IAMS is planned to become a full-stack application with:

- React interfaces for Employees, IT Asset Managers, and Administrators.
- Spring Boot REST APIs.
- Shared application services.
- MySQL persistence.
- Spring-managed transactions.
- Authentication and role-based authorization.

The existing console, CSV, and in-memory runtime must continue working during migration.

## Product direction

The architectural decision must support these clarified product requirements:

- Employees can browse and search an asset catalogue by category, brand, model, technical specifications, and availability.
- The catalogue model and physical inventory asset are conceptually distinct:
  - A catalogue model describes a reusable equipment type and its specifications.
  - A physical asset is an individually tracked item with an asset tag, condition, lifecycle status, and availability.
- The current Java and SQL models do not implement this distinction.
- Employees submit requests for a physical asset in the initial scope.
- Employees provide a mandatory business justification, required-by date, and relevant technical requirements or preferences.
- Employees do not select or submit Normal, High, or Critical priority.
- The IT Asset Manager independently assesses priority based on business justification, required-by date, operational impact, and competing requests.
- Manager-assessed priority is separate from employee information and is not an automatic score.
- The manager records the decision, optional comments, and a mandatory rejection reason when rejecting.
- Multiple pending requests may target the same physical asset. Pending requests do not reserve inventory.
- Approval revalidates availability and atomically coordinates assignment creation, asset status change, request decision, and audit-event persistence.
- Rejection atomically records the rejection, reason, comments, assessed priority, and audit event.
- Similar alternatives may be recommended using category, brand/model, specifications, preferences, and availability.
- Recommendations must not assign, replace, or modify a request without explicit employee action.
- Authentication and role-based authorization are required before production use.

The following decisions remain unresolved:

- Whether future requests will target a specific physical asset, catalogue model, or category-level requirement.
- The final catalogue and specification data model.
- How employees accept or request alternative recommendations.
- Whether alternative matching will later use weighted specifications or advanced ranking.
- The authentication provider and identity integration.

## Decision

IAMS will use a ports-and-adapters architecture.

The structure will separate:

- Domain entities and lifecycle rules.
- Application services and use-case orchestration.
- Inbound adapters:
  - Existing console.
  - Future REST controllers used by React.
- Outbound adapters:
  - CSV loading.
  - In-memory repositories.
  - MySQL/JPA repository implementations.
  - Catalogue search, reporting, and audit adapters.
- Bootstrap and runtime composition.

Repository ports belong to the application boundary. Domain entities must not depend on repository interfaces or persistence frameworks.

Application services coordinate use cases and business decisions. They define Spring transaction boundaries for workflows spanning multiple entities.

The project remains in one Maven module initially:

- `iams-parent`
- `iams-console`

The existing console, CSV, and in-memory runtime remain interim implementations until database-backed behavior is verified.

## Rationale

Ports and adapters is appropriate for IAMS because the project has several concerns that must evolve independently:

- The console and in-memory runtime already exist and must remain usable.
- React will require REST and will not become the source of business logic.
- Spring Boot and MySQL can be introduced after application boundaries are stable.
- Request approval spans request, assignment, asset, and audit state.
- Catalogue search and physical-inventory lifecycle management are distinct product concerns.
- Repository operations need domain-specific semantics rather than unrestricted generic CRUD.
- The same application services must serve console and REST interfaces.

The architecture allows the console and in-memory runtime to remain operational while database and web adapters are introduced incrementally.

## Alternatives considered

### 1. Continue with the current console-oriented architecture

Continue placing menu input, workflow logic, persistence coordination, and mutable state in `AssetManagementMenu`.

**Advantages:**

- Minimal immediate change.
- Existing console behavior remains familiar.
- No initial interface or repository extraction is required.

**Disadvantages:**

- React/REST would require duplicated or extracted business logic.
- Persistence replacement would remain coupled to console code.
- Transaction boundaries would be difficult to define and verify.
- Domain and application authorization rules would remain weak.
- Catalogue and competing-request workflows would make the menu increasingly complex.

**Decision:** Rejected as the long-term architecture. It may remain as an interim inbound adapter.

### 2. Adopt a conventional layered architecture

Organize code into controller/menu, service, repository, and model layers.

**Advantages:**

- Familiar and straightforward.
- Clear separation of interface, service, and persistence code.

**Disadvantages:**

- A generic repository layer can expose persistence semantics to application services.
- Domain entities can still become framework-coupled.
- The boundary does not make dependency inversion explicit for outbound adapters.
- A large service package can add services for every entity without a clear use-case boundary.

**Decision:** Rejected in favor of ports and adapters, while retaining practical service and package boundaries.

### 3. Adopt ports and adapters

Place domain and application use cases at the center and compose them with inbound and outbound adapters.

**Advantages:**

- Domain entities remain independent of Spring and JPA.
- Persistence-specific details remain in outbound adapters.
- The console and REST interfaces can reuse application services.
- Domain-specific repository contracts express request, assignment, catalogue, and audit operations clearly.
- Approval and rejection can have explicit Spring transaction boundaries.
- In-memory and MySQL adapters can coexist while one runtime is selected for execution.

**Disadvantages:**

- Existing menu workflows must be extracted gradually.
- Repository ports and adapters require additional code.
- JPA mappings may duplicate or adapt domain concepts.
- Catalogue and specification storage require future design work.
- Migration tests and adapter parity tests are necessary.

**Decision:** Accepted.

## Consequences

### Positive

- Domain and application decisions are independent of console, REST, JPA, and SQL concerns.
- Console and future React/REST interfaces reuse the same application services.
- Domain-specific repository contracts replace generic CRUD assumptions where required.
- Spring-managed transactions provide an explicit mechanism for approval and rejection.
- Catalogue models and physical assets can evolve without conflating them.
- In-memory and MySQL implementations can share application contracts during migration.
- Authentication and role-based authorization can be applied centrally in application services and endpoints.

### Negative

- Existing menu responsibilities require gradual extraction.
- Interfaces and adapter implementations add code.
- JPA mappings and database migration require careful separation from domain entities.
- Catalogue and alternative workflows add future product modeling work.
- Application, adapter, transaction, and concurrency tests become more important.

### Neutral

- The project remains in one Maven module initially.
- Spring Boot, JPA/Hibernate, MySQL, and Flyway remain future implementation decisions.
- REST is deferred until application services are ready.
- React implementation is deferred until backend use cases and authorization are ready.

## Implementation implications

### Domain model

Existing domain classes may remain plain Java during initial migration. The proposed model must add or clarify:

- Catalogue model/catalogue entry entities.
- Catalogue-to-physical-asset relationships.
- Request justification and required-by date.
- Technical requirements/preferences.
- Manager-assessed priority.
- Decision comments and mandatory rejection reason.
- Audit events.
- Catalogue search and alternative recommendation inputs.

Employee-requested Normal, High, or Critical priority must not be added to the request model.

### Application services

Use-case ownership should follow business workflows rather than entity count. Initial services may cover request evaluation, assignment and approval, catalogue search, licence lifecycle, and asset lifecycle operations.

Application services must coordinate business decisions and not depend on HTTP or console types.

### Repository ports

Repository ports should be domain-specific and should distinguish:

- Create operations from decision updates.
- Pending requests from historical requests.
- Available physical assets from general asset lookup.
- Catalogue-model search from physical-asset lookup.
- Active assignments from assignment history.

Persistence-specific SQL, JPA mappings, lock annotations, JDBC exceptions, and database-specific types must remain in outbound adapters.

Technology-independent locking needs may be expressed by operations such as finding an asset for decision or guardedly updating an expected status.

### Transactions

The planned Spring runtime should use Spring-managed transactions.

Approval must atomically:

1. Revalidate availability.
2. Record the manager-assessed priority and approval decision.
3. Create the assignment.
4. Change the asset status.
5. Persist the audit event.

Rejection must atomically:

1. Record rejection.
2. Record the mandatory reason and optional comments.
3. Record assessed priority.
4. Persist the audit event.

Concurrent approvals for the same physical asset must allow only one successful assignment. No partial state is permitted.

No temporary framework-neutral transaction gateway or homegrown transaction framework will be introduced.

### Persistence

JPA/Hibernate may implement MySQL repository ports after implementation begins. JPA entities must remain infrastructure mappings rather than the domain model.

Flyway will own incremental MySQL migrations in the future. The proposed SQL under `database/` is not an approved Flyway baseline and must not be reused as a destructive migration mechanism.

Future migration work may need to cover:

- Catalogue models and specifications.
- Physical asset-to-model relationships.
- Request justification and required-by date.
- Technical requirements/preferences.
- Manager-assessed priority, comments, and rejection reason.
- Audit events.
- Licence-seat allocation/release/reassignment.
- Depreciation history.
- Disposal lifecycle history.

### Runtime adapters

The console, CSV, and in-memory runtime remain operational during migration.

MySQL/JPA can be introduced behind the same repository ports. A running application selects one persistence runtime and does not write to both in-memory and MySQL stores.

### Authentication and authorization

Authentication must identify the principal invoking each use case.

Role-based authorization must distinguish:

- Employee responsibilities.
- IT Asset Manager responsibilities.
- Administrator responsibilities.

Authorization must be enforced in application services and REST endpoints. Frontend visibility and positive console employee IDs are not authorization.

The authentication provider and identity integration remain unresolved.

### REST and React

REST must not be introduced before application services are ready.

REST controllers should reuse application services and repository contracts used by the console. React will later provide employee, manager, and administrator interfaces over those REST APIs.

## Unresolved decisions

The following decisions remain open:

- Initial and future request target scope: a specific physical asset, catalogue model, or category-level requirement.
- Final catalogue model and specification database structure.
- Exact interaction for employees to accept or submit an alternative.
- Whether alternative matching will later use weighted specifications or more advanced ranking.
- Authentication provider and identity integration.

## Architectural guardrails

- Domain entities must not depend on Spring, JPA, repository interfaces, or persistence frameworks.
- Repository ports belong to the application boundary.
- Persistence-specific details remain in outbound adapters.
- Application services coordinate business use cases and define transaction boundaries.
- The console and REST adapters share application services.
- The project remains in one Maven module initially.
- Spring-managed transactions are used in the planned Spring runtime.
- No temporary or homegrown transaction framework is introduced.
- A running application selects one persistence adapter/runtime.
- The console, CSV, and in-memory runtime remain working until database parity is verified.
- Employee-requested priority is not included in the request workflow.
- No React, REST, Spring, JPA, JDBC, MySQL, or Flyway implementation is started as part of documentation work.
