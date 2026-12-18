# IAMS Ports and Adapters Architecture

## 1. Document status

**Current implementation:** Implemented

**Target architecture:** Proposed

This document describes the target structure for IAMS. It does not imply that React, Spring Boot REST APIs, JPA/Hibernate, MySQL, application services, or the catalogue features have already been implemented.

## 2. Current implementation

IAMS is currently a Java 21 console application with one Maven module:

- Parent POM: `pom.xml`
- Application module: `iams-console/pom.xml`
- Entry point: `iams-console/src/main/java/com/iams/console/AssetManagementApplication.java`
- Console workflow: `iams-console/src/main/java/com/iams/console/AssetManagementMenu.java`
- Generic repository contract: `iams-console/src/main/java/com/iams/repository/CrudRepository.java`
- In-memory repository: `iams-console/src/main/java/com/iams/repository/InMemoryRepository.java`
- CSV asset loader: `iams-console/src/main/java/com/iams/infrastructure/csv/AssetCsvLoader.java`
- CSV seed: `iams-console/src/main/resources/assets.csv`

The current console combines menu input/output, workflow coordination, repository access, and in-memory state. It uses lists, maps, and an `ArrayDeque` pending-request queue. The asset request workflow is in `AssetManagementMenu.java:1316-1454` and currently stores only request ID, asset ID, employee ID, date, and status in `iams-console/src/main/java/com/iams/domain/model/AssetRequest.java`.

The SQL under `database/` is proposed and not connected to the Java runtime. It includes a proposed schema, seed data, reports, constraints, and an index migration. The project currently has no Spring Boot, JPA/Hibernate, MySQL, JDBC, or Flyway dependency.

## 3. Planned product direction

IAMS is planned to become a full-stack application consisting of:

- React interfaces for Employees, IT Asset Managers, and Administrators.
- A Spring Boot backend exposing REST APIs.
- Shared application services containing use-case orchestration and business decisions.
- MySQL persistence through repository adapters.
- Spring-managed transactions for workflows spanning multiple entities.
- Authentication and role-based authorization before production use.

The existing console and CSV/in-memory runtime remain interim interfaces. They must continue working during migration. React and REST must not be implemented by this documentation task.

## 4. Asset catalogue capability

### 4.1 Product requirement

Employees should be able to browse and search a product-style asset catalogue using filters such as:

- Asset category.
- Brand.
- Model.
- Relevant technical specifications.
- Availability.

For example, monitor searches should support comparison by screen size, resolution, connectivity ports, and other relevant monitor specifications.

Specification matching must remain practical and approved by product requirements. This document does not select a normalized or semi-structured specification storage implementation.

### 4.2 Catalogue model versus physical asset

The proposed domain must distinguish:

- **Catalogue model:** a reusable type of equipment with a brand, model, category, and category-relevant specifications.
- **Physical asset:** an individually tracked item with an asset tag, condition, lifecycle status, availability, and an optional relationship to a catalogue model.

A catalogue model describes what is offered. A physical asset represents which specific item is in inventory.

The current implementation does not make this distinction:

- `Asset` currently stores category as text and has an individual status but no brand, model, specifications, or catalogue-model relationship: `iams-console/src/main/java/com/iams/domain/model/Asset.java`.
- The proposed `asset` table has category, asset tag, name, and status but no catalogue-model relationship or structured specification fields: `database/schema.sql:55-67`.

The final catalogue database model and specification representation remain unresolved and require separate design work.

## 5. Target architecture

```text
Inbound adapters
  Console menu
  Future React/REST controllers

Application boundary
  Application services
  Use-case commands/results
  Application authorization policy
  Domain-specific repository ports
  Transaction boundaries

Domain
  Entities and lifecycle rules
  Domain services, only when needed
  Domain events and exceptions

Outbound adapters
  CSV loader
  In-memory repositories
  MySQL/JPA repositories
  Catalogue search adapter
  Audit and reporting adapters

Bootstrap
  Runtime composition
  Persistence adapter selection
  Spring or standalone configuration
```

Dependency direction is inward:

```text
Console / REST
      ↓
Application services
      ↓
Domain model and application repository ports
      ↑
Outbound adapters
```

Domain entities must not depend on repository interfaces. Repository ports belong to the application boundary. Persistence details remain in outbound adapters.

## 6. Responsibilities

### 6.1 Domain

The domain owns business invariants and lifecycle transitions, including:

- Asset availability and lifecycle status.
- Request submission and decision transitions.
- Mandatory business justification and required-by date validation.
- Technical requirements and preferences carried by a request.
- Manager-assessed priority.
- Competing-request evaluation rules.
- Active assignment invariants.
- Licence-seat allocation invariants.
- Depreciation calculations.
- Disposal lifecycle transitions.
- Decision and lifecycle domain events.

The domain must remain plain Java and independent of Spring annotations, JPA annotations, JDBC types, SQL, console input/output, and HTTP types.

### 6.2 Application boundary

Application services coordinate use cases and business decisions. Practical initial examples are:

- `AssetRequestApplicationService`
- `AssetAssignmentApplicationService`
- `AssetCatalogueApplicationService`
- `LicenceApplicationService`
- `AssetLifecycleApplicationService`
- `AuditApplicationService`

Services should not be created for every domain entity when a shared use-case boundary is sufficient.

Application services should:

- Accept authenticated principal context.
- Validate use-case inputs.
- Load domain objects through repository ports.
- Invoke domain operations.
- Coordinate atomic multi-entity workflows.
- Enforce role and ownership rules.
- Persist audit events in the same decision transaction.
- Translate no console or HTTP concerns.

Application services must not depend on JPA entities, SQL, or REST classes.

### 6.3 Inbound adapters

An inbound adapter translates an external interaction into an application command.

The existing console remains an inbound adapter and is currently too mixed: `AssetManagementMenu` also contains workflow state and persistence coordination. During migration, menu operations should delegate use cases to application services.

Future REST controllers will:

- Map authenticated HTTP requests to application commands.
- Apply endpoint-level role checks.
- Invoke application services.
- Map application/domain failures to API responses.

REST must not be introduced before application services are ready.

### 6.4 Outbound adapters

Outbound adapters implement application-boundary repository ports, for example:

- CSV loaders.
- In-memory repositories.
- JPA/MySQL repository implementations.
- Catalogue search implementations.
- Audit event persistence.
- Reporting/read-model implementations.

SQL, JPA mappings, database locks, indexes, and MySQL constraints remain in outbound adapters.

### 6.5 Bootstrap

Bootstrap code composes concrete implementations:

- Application services and repository ports.
- One selected persistence adapter.
- Console or future REST adapter configuration.
- CSV loading for the in-memory runtime.
- Spring dependency injection and transactions in the future Spring runtime.

A running application selects one persistence runtime. In-memory and MySQL adapters may coexist in code, but must not write to multiple stores simultaneously.

## 7. Dependency and separation rules

- Domain entities have no repository or framework dependencies.
- Repository ports are application-boundary interfaces.
- Generic CRUD utilities may exist, but application services should use domain-specific ports where semantics differ.
- Persistence implementations must not expose JPA or SQL types through their repository contracts.
- The console and REST interfaces must not contain shared business decision logic.
- Controllers and menu code must not create assignments or change asset state directly.

## 8. Domain-specific repository contracts

Repository examples are conceptual and may be refined after use-case modeling:

```text
AssetRequestRepository
  findById(requestId)
  findPendingById(requestId)
  findPendingForAsset(assetId)
  findPendingByEmployee(employeeId)
  create(request)
  updateDecision(requestId, decision)
```

```text
AssetRepository
  findById(assetId)
  findAvailableByIdForDecision(assetId)
  findAvailableAlternatives(criteria)
  updateStatus(assetId, expectedStatus, newStatus)
```

```text
AssignmentRepository
  findActiveByAssetId(assetId)
  findActiveByEmployeeId(employeeId)
  create(assignment)
```

```text
AssetCatalogueRepository
  search(filters)
  findModelById(modelId)
```

```text
LicenceSeatRepository
  findAvailableSeat(licenseId)
  findAllocationsByEmployee(employeeId)
  allocateSeat(seatId, employeeId)
  releaseSeat(seatId)
```

```text
AuditEventRepository
  append(event)
```

These contracts distinguish creation from decision updates and distinguish pending, historical, and available-asset lookup. Technology-independent locking needs may be expressed by operations such as `findAvailableByIdForDecision` or guarded status updates. Interfaces must not expose SQL, JPA entities, lock annotations, or JDBC exceptions.

## 9. Asset request workflow

### 9.1 Employee submission — proposed

The initial scope retains requests for a specific physical asset.

An employee provides:

- Requested physical asset.
- Mandatory business justification.
- Required-by date.
- Relevant technical requirements and preferences, where applicable.

Employees must not submit Normal, High, or Critical priority. No employee-requested priority field belongs in the proposed request model.

### 9.2 Manager evaluation — proposed

The IT Asset Manager independently evaluates each request and may assess a priority based on:

- Business justification.
- Required-by date.
- Operational impact.
- Competing requests.

Manager-assessed priority is separate from employee-provided request information. No automatic priority score is required or proposed.

The manager records:

- Assessed priority.
- Decision.
- Optional decision comments.
- A mandatory rejection reason for a rejected request.

### 9.3 Competing requests — proposed

Multiple employees may submit pending requests for the same physical asset. Pending requests do not reserve the asset.

The manager evaluates competing requests and decides which request, if any, should be approved. Approval must revalidate availability and atomically:

1. Record the decision and assessed priority.
2. Create the assignment.
3. Change the asset status.
4. Persist the audit event.

No partial state is permitted.

Rejection must atomically record:

- Rejection status.
- Mandatory reason.
- Optional comments.
- Assessed priority.
- Audit event.

## 10. Alternative recommendations

If the requested physical asset is no longer available, IAMS may recommend similar alternatives using specification-based matching.

Initial matching may consider:

- Asset category.
- Brand/model.
- Technical specifications.
- Employee preferences.
- Availability.

This requirement is not an AI recommendation engine. It may use deterministic filtering or initial ranking without weighted-specification decisions being approved.

Recommendations must:

- Not automatically create assignments.
- Not silently replace the original request.
- Not change the original request without explicit employee action.

The exact employee interaction for viewing, accepting, or submitting an alternative is unresolved and requires a separate product decision.

## 11. Authentication and authorization

Authentication and role-based authorization are required before production use.

Roles and responsibilities are:

- **Employee:** submit and view allowed requests, browse the catalogue, and review or act on alternatives according to the future approved workflow.
- **IT Asset Manager:** evaluate competing requests, assess priority, approve or reject requests, and record decision comments/reasons.
- **Administrator:** manage inventory, configuration, users, lifecycle operations, and authorized administrative functions.

Authorization must be enforced by application services and REST endpoints. Frontend visibility is not authorization. A positive employee ID in the console is not authentication or authorization.

The authentication provider and identity integration remain unresolved.

## 12. Transactions

The planned Spring runtime should use Spring-managed transactions for use cases spanning multiple entities.

Approval and rejection are transaction boundaries:

- Approval includes request decision, assignment creation, asset status change, and audit persistence.
- Rejection includes rejection decision, reason, optional comments, and audit persistence.
- Concurrent approval of the same physical asset must allow only one successful assignment.

Repository implementations may use row locks or guarded conditional updates. Transaction ordering must be determined once repository contracts and data mappings are approved; the interface must remain database-independent.

No temporary framework-neutral transaction gateway or homegrown transaction framework should be introduced.

## 13. Console migration

The console must remain operational throughout migration:

1. Preserve the existing menu behavior and in-memory repositories.
2. Extract use-case orchestration into application services.
3. Adapt console menu operations to call application services.
4. Preserve CSV loading and in-memory runtime behavior.
5. Add catalog and request requirements incrementally.
6. Add MySQL/JPA adapters behind the same repository ports.
7. Verify parity and transaction behavior.
8. Switch the configured runtime only after verification.

The console must not add SQL or JPA calls directly.

## 14. Persistence coexistence

In-memory and MySQL implementations may coexist in code:

- The console can continue using CSV/in-memory adapters.
- The future Spring runtime can use MySQL/JPA adapters.
- Tests may verify both implementations against shared application contracts.

A running application must select one persistence runtime. It must not write to both stores.

## 15. Spring Boot, JPA/Hibernate, MySQL, and Flyway

After implementation approval:

- Spring Boot may provide dependency injection, REST composition, security integration, and runtime configuration.
- JPA/Hibernate may implement MySQL repository adapters.
- JPA mappings must remain infrastructure artifacts, not domain entities.
- Spring-managed transactions will protect application use cases.
- Flyway will manage incremental MySQL schema migration.

The existing destructive `database/schema.sql` is not a Flyway migration mechanism. Future migrations must be incremental and separate seed data from schema evolution.

These technologies and dependencies are not to be introduced during documentation work.

## 16. REST readiness

REST should be introduced only after application services are ready.

REST controllers should reuse the same services and repository ports used by the console. They must not duplicate request approval, assignment, inventory, catalogue, or audit logic.

React should later use REST endpoints for employee catalogue/request workflows, manager decisions, and administrator inventory functions.

## 17. Proposed package structure

Keep IAMS in one Maven module initially:

```text
iams-console/src/main/java/com/iams/
├── application/
├── bootstrap/
├── console/
├── domain/
│   ├── asset/
│   ├── catalogue/
│   ├── request/
│   ├── assignment/
│   ├── licence/
│   ├── depreciation/
│   ├── disposal/
│   └── audit/
├── infrastructure/
│   ├── csv/
│   ├── inmemory/
│   ├── jpa/
│   ├── mysql/
│   └── audit/
└── rest/                    # future
```

Existing package names may remain temporarily while boundaries are extracted. Additional Maven modules should not be created without independent build or ownership benefits.

## 18. Incremental migration strategy

### Phase 1: Application boundaries

- Extract use cases from `AssetManagementMenu`.
- Introduce a small number of application services.
- Add domain-specific repository ports.
- Preserve console, CSV, and in-memory behavior.
- Introduce authentication and authorization contracts before enforcing production security.

### Phase 2: Catalogue and request model

- Define catalogue models and physical assets.
- Add catalogue search and availability filters.
- Define request justification, required-by date, and technical preferences.
- Remove employee-requested priority completely.
- Define assessed priority, comments, rejection reasons, and audit records.
- Define the alternative recommendation data needed for future product review.

### Phase 3: Persistence

- Stabilize MySQL and Flyway migration conventions.
- Implement JPA/MySQL repository adapters behind existing ports.
- Verify in-memory and MySQL parity.
- Preserve the in-memory runtime for tests and interim use.

### Phase 4: Spring REST

- Add Spring Boot composition and transactions.
- Expose REST endpoints.
- Add authentication and role-based authorization.
- Verify the console and REST adapters use the same application services.

### Phase 5: React

- Implement employee catalogue, request, and request-history interfaces.
- Implement IT Asset Manager competing-request and decision interfaces.
- Implement administrator inventory interfaces.
- Add alternative-acceptance interaction only after that workflow is approved.

## 19. Testing expectations

### Domain tests

- Employee requests do not contain employee-requested priority.
- Justification and required-by date are required.
- Multiple pending requests may exist for the same physical asset.
- Pending requests do not reserve assets.
- Manager-assessed priority is stored separately.
- Rejection requires a reason.
- Catalogue model and physical asset semantics remain distinct.
- Catalogue filtering includes category, brand, model, specifications, and availability.
- Recommendations do not mutate requests or assignments.

### Application-service tests

- Approval atomically records decision, creates assignment, changes asset status, and persists audit event.
- Approval rollback leaves no partial changes.
- Rejection atomically records reason, decision, comments, and audit event.
- Concurrent competing approvals allow only one successful allocation.
- A manager may evaluate requests but an employee may not perform manager decisions.

### Adapter tests

- In-memory and MySQL adapters satisfy domain-specific repository contracts.
- CSV loading remains operational.
- JPA mappings preserve catalogue and physical inventory distinctions.
- Flyway migrations upgrade and create databases consistently.
- One runtime configuration cannot write to two persistence stores.

### Interface tests

- Console operations call application services.
- REST operations reuse the same application services.
- React does not become the source of business decision logic.

## 20. Unresolved decisions

The following remain open:

- Whether employees will eventually request specific physical assets, catalogue models, or category-level requirements.
- The final catalogue and specification database/domain model.
- How employees accept or request an alternative recommendation.
- Whether alternative matching will later use weighted specifications or advanced ranking.
- Authentication provider and identity integration.

The specific physical asset request remains the initial scope.

## 21. Architectural guardrails

- Keep domain entities independent of Spring and JPA.
- Put repository ports in the application boundary.
- Use domain-specific repository contracts.
- Keep persistence-specific details in outbound adapters.
- Use application services for use-case orchestration and business decisions.
- Use Spring-managed transactions in the planned Spring runtime.
- Do not introduce a temporary homegrown or framework-neutral transaction framework.
- Preserve console, CSV, and in-memory behavior until database parity is verified.
- Keep the project in one Maven module initially.
- Do not introduce REST or React implementation during documentation work.
