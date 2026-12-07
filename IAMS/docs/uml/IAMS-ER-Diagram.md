# IAMS — Proposed Entity Relationship Diagram

## Overview

This document describes a proposed normalized relational schema for the HCL
JFS-55 IT Asset Management System. It is based on the Java model classes,
repository implementations, workflows, and project requirements.

The current application uses in-memory repositories and Java collections. It
does not currently implement a relational database; the schema, foreign keys,
and database constraints below are proposals for a future implementation.

## ER Diagram

```mermaid
erDiagram
    USER ||--o| EMPLOYEE : "subtype"
    USER ||--o| ADMIN : "subtype"
    USER ||--o| IT_ASSET_MANAGER : "subtype"

    ASSET_CATEGORY ||--o{ ASSET : classifies

    ASSET ||--o{ ASSET_REQUEST : requested_for
    EMPLOYEE ||--o{ ASSET_REQUEST : submits

    ASSET ||--o{ ASSIGNMENT : assignment_history
    EMPLOYEE ||--o{ ASSIGNMENT : receives

    ASSET ||--o{ MAINTENANCE : maintenance_history

    ASSET ||--o| WARRANTY : warranty
    ASSET ||--o| ASSET_DEPRECIATION : depreciation_profile

    USER {
        int user_id PK
        varchar name
        varchar email UK
    }

    EMPLOYEE {
        int user_id PK, FK
    }

    ADMIN {
        int user_id PK, FK
    }

    IT_ASSET_MANAGER {
        int user_id PK, FK
    }

    ASSET_CATEGORY {
        int category_id PK
        varchar category_name UK
        varchar description
    }

    ASSET {
        int asset_id PK
        varchar asset_tag UK
        varchar asset_name
        int category_id FK
        varchar status
    }

    ASSET_REQUEST {
        int request_id PK
        int asset_id FK
        int employee_id FK
        date request_date
        varchar status
    }

    ASSIGNMENT {
        int assignment_id PK
        int asset_id FK
        int employee_id FK
        date assignment_date
        date return_date
    }

    MAINTENANCE {
        int maintenance_id PK
        int asset_id FK
        varchar description
        date maintenance_date
        varchar status
    }

    WARRANTY {
        int warranty_id PK
        int asset_id FK, UK
        date expiry_date
    }

    SOFTWARE_LICENSE {
        int license_id PK
        varchar software_name
        int purchased_seats
        int used_seats
    }

    ASSET_DEPRECIATION {
        int asset_id PK, FK
        decimal purchase_cost
        decimal residual_value
        int useful_life_years
        int elapsed_years
        varchar method_code
    }
```

The diagram contains **12 proposed tables**. `SOFTWARE_LICENSE` is intentionally
unconnected: the current application has no employee-level licence allocation
relationship.

## Entity Descriptions

1. **USER:** Common user identity and profile fields.
2. **EMPLOYEE:** Employee subtype of `USER`; employees can submit requests and
   receive assignments.
3. **ADMIN:** Administrator subtype of `USER`.
4. **IT_ASSET_MANAGER:** IT asset manager subtype of `USER`.
5. **ASSET_CATEGORY:** Reusable category name and description. Separating this
   from the asset's current free-text category is a proposed normalization.
6. **ASSET:** Registered hardware asset and its current status.
7. **ASSET_REQUEST:** Employee request for an asset, including request date and
   status.
8. **ASSIGNMENT:** Historical association of an asset with an employee,
   including assignment and return dates.
9. **MAINTENANCE:** Maintenance history for an asset.
10. **WARRANTY:** Warranty expiry data for an asset.
11. **SOFTWARE_LICENSE:** Purchased licence seat counts. The current model
    records used seats as a count and does not identify licensees.
12. **ASSET_DEPRECIATION:** One proposed depreciation profile per asset,
    containing calculation inputs and a method code.

`DepreciationStrategy`, its implementations, `DepreciationReport` behavior,
repository classes, and exceptions are not separate tables in this proposed
schema. Calculated amounts and values are derived rather than stored.

## Relationship and Cardinality Explanation

| Relationship | Proposed cardinality | Explanation and implementation status |
|---|---|---|
| USER – EMPLOYEE | USER 1 to 0..1 EMPLOYEE | Subtype mapping. The Java classes implement inheritance but do not persist users or enforce subtype rows. |
| USER – ADMIN | USER 1 to 0..1 ADMIN | Subtype mapping; same limitation as above. |
| USER – IT_ASSET_MANAGER | USER 1 to 0..1 IT_ASSET_MANAGER | Subtype mapping; same limitation as above. |
| ASSET_CATEGORY – ASSET | Category 1 to 0..many assets; each asset has 1 category | Proposed normalization. The application stores a category string on `Asset`; it does not reference `AssetCategory` by ID. |
| ASSET – ASSET_REQUEST | Asset 1 to 0..many requests | `AssetRequest` stores an `assetId`; the workflow checks the asset and availability. |
| EMPLOYEE – ASSET_REQUEST | Employee 1 to 0..many requests | `AssetRequest` stores an `employeeId`, but the application only checks that it is positive; it does not verify a registered employee. |
| ASSET – ASSIGNMENT | Asset 1 to 0..many assignments | `Assignment` stores an `assetId`; records preserve assignment/return history. The workflow permits at most one active assignment per asset in memory. |
| EMPLOYEE – ASSIGNMENT | Employee 1 to 0..many assignments | `Assignment` stores an `employeeId`; the application does not verify that it refers to a registered employee. |
| ASSET – MAINTENANCE | Asset 1 to 0..many maintenance records | `Maintenance` stores an `assetId`; the workflow looks up the asset and updates maintenance and asset status. |
| ASSET – WARRANTY | Asset 1 to 0..1 warranty | `Warranty` stores an `assetId`; the workflow rejects a second warranty for the same asset. Enforce the limit with a unique FK in a relational database. |
| ASSET – ASSET_DEPRECIATION | Asset 1 to 0..1 profile | The workflow keys the report by asset ID and reuses it; it does not maintain report history. |
| SOFTWARE_LICENSE – EMPLOYEE | No relationship in current design | Allocation increments a seat count only. An employee-level relationship would be a future design addition. |

`ASSIGNMENT` is the junction/history entity resolving the many-to-many
relationship between assets and employees over time: each assignment has one
asset and one employee, while either may have multiple assignment records.
`ASSET_REQUEST` separately records requests between employees and assets. An
approved request creates an assignment in the workflow, but `Assignment` has
no request ID; direct assignments are also possible.

## Primary Keys, Foreign Keys, and Required Constraints

The following are proposed relational constraints, not constraints already
enforced by a database:

| Table | Primary key | Foreign keys and unique constraints |
|---|---|---|
| `USER` | `user_id` | `email` should be unique. |
| `EMPLOYEE` | `user_id` | FK `user_id` → `USER.user_id`. |
| `ADMIN` | `user_id` | FK `user_id` → `USER.user_id`. |
| `IT_ASSET_MANAGER` | `user_id` | FK `user_id` → `USER.user_id`. |
| `ASSET_CATEGORY` | `category_id` | `category_name` should be unique. |
| `ASSET` | `asset_id` | FK `category_id` → `ASSET_CATEGORY.category_id`; `asset_tag` unique. |
| `ASSET_REQUEST` | `request_id` | FK `asset_id` → `ASSET.asset_id`; FK `employee_id` → `EMPLOYEE.user_id`. |
| `ASSIGNMENT` | `assignment_id` | FK `asset_id` → `ASSET.asset_id`; FK `employee_id` → `EMPLOYEE.user_id`. |
| `MAINTENANCE` | `maintenance_id` | FK `asset_id` → `ASSET.asset_id`. |
| `WARRANTY` | `warranty_id` | FK `asset_id` → `ASSET.asset_id`; `asset_id` unique to enforce at most one warranty per asset. |
| `SOFTWARE_LICENSE` | `license_id` | No relationship is currently represented. |
| `ASSET_DEPRECIATION` | `asset_id` | FK `asset_id` → `ASSET.asset_id`; the shared PK/FK enforces one profile per asset. |

Recommended required fields (`NOT NULL`) are:

- `USER.name`, `USER.email`
- `ASSET_CATEGORY.category_name`
- `ASSET.asset_tag`, `ASSET.asset_name`, `ASSET.category_id`, `ASSET.status`
- All `ASSET_REQUEST` columns
- `ASSIGNMENT.assignment_id`, `asset_id`, `employee_id`, and
  `assignment_date`; `return_date` is nullable until the asset is returned
- All `MAINTENANCE` columns
- All `WARRANTY` columns
- `SOFTWARE_LICENSE.software_name`, `purchased_seats`, and `used_seats`
- All `ASSET_DEPRECIATION` fields for an existing profile, including
  `method_code`
- Each subtype's `user_id`, as its PK and FK

Apply domain checks as appropriate:

- `ASSET.status` should be limited to `AVAILABLE`, `ASSIGNED`, `MAINTENANCE`,
  or `DISPOSED`, matching the application's status constants.
- `SOFTWARE_LICENSE.purchased_seats` must be positive, and
  `0 <= used_seats <= purchased_seats`.
- `ASSET_DEPRECIATION.purchase_cost > 0`;
  `0 <= residual_value <= purchase_cost`;
  `useful_life_years > 0`; and `elapsed_years >= 0`.
- Dates and text fields marked required above must not be null. Non-empty text
  checks are also appropriate for required names, tags, and descriptions.
- A partial/filtered unique index on `ASSIGNMENT.asset_id` for rows whose
  `return_date IS NULL` can enforce at most one active assignment per asset,
  where supported by the selected database.

The asset-registration workflow rejects asset tags that differ only by case.
Therefore `ASSET.asset_tag` uniqueness must be case-insensitive, or tags must
be stored in a canonicalized form with a unique constraint. The code does not
establish that user emails or category names are unique; their uniqueness
above is a proposed integrity rule. No uniqueness rule for software names is
evident, so multiple licence records for a product remain possible.

## Normalization

The proposed design follows 3NF principles:

- **1NF:** Each column holds a single value; requests, assignments, and
  maintenance events are separate rows rather than repeating groups.
- **2NF:** Each table's non-key attributes depend on its complete primary key.
  The subtype tables contain only the shared user key, with details stored in
  `USER`.
- **3NF:** Attributes depend on their table key rather than on other
  non-key attributes. `ASSET_CATEGORY` removes repeated category descriptions
  from asset rows, and assignment history is represented by its own table.
- Available licence seats, depreciation amounts/current value, accumulated
  depreciation, and warranty expiry classifications are derived, not stored
  redundantly.

The category lookup and `ASSET.category_id` FK are a proposed change; the
existing Java `Asset` stores category as free text. `ASSIGNMENT` is supported
by the existing assignment workflow, while the `EMPLOYEE` foreign keys rely on
a future persisted user registry. The warranty uniqueness rule and the
one-profile depreciation design reflect current workflow behavior, but would
need database constraints to be enforced persistently.

## Design Considerations and Assumptions

- **User subtype constraints:** The diagram permits zero or one row of each
  subtype for a user. It does not enforce that every user has exactly one
  subtype, or that subtype membership is mutually exclusive across
  `EMPLOYEE`, `ADMIN`, and `IT_ASSET_MANAGER`. Ordinary foreign keys do not
  enforce these cross-table rules; the required exactly-one-role constraint
  remains unresolved and needs an additional design decision.
- **Required fields and checks:** `NOT NULL`, uniqueness, and check constraints
  listed above are proposed database rules. The application validates some
  fields in its workflows, but the current in-memory implementation does not
  provide relational enforcement. Depreciation checks are based on validation
  in `DepreciationReport`.
- **Case-insensitive asset tags:** A database implementation must preserve the
  case-insensitive uniqueness behavior of asset registration, using a
  case-insensitive unique constraint/index or canonicalized stored value.
- **Depreciation profile vs. history:** `ASSET_DEPRECIATION` currently models
  one profile per asset, matching the menu's reuse of a report keyed by asset
  ID. To retain historical reports, introduce a separate `depreciation_id`
  primary key, keep `asset_id` as a foreign key, and change the relationship
  to one asset having zero or many depreciation reports. A report timestamp
  and strategy/method selection would also need requirements.
- **Licence allocation:** `SOFTWARE_LICENSE` currently tracks `used_seats`
  as a count only and does not link seats to employees. If employee-level
  allocation is required, add a `LICENSE_ALLOCATION` junction table with
  foreign keys to `SOFTWARE_LICENSE` and `EMPLOYEE`; derive the active
  allocation count from those rows (or sum allocated seats if allocations
  have a quantity). Allocation release/history rules need clarification.
- The category lookup/FK is a proposed normalization, not an implemented
  relationship.
- Assignment history is represented by `ASSIGNMENT`; approved requests do
  not retain an explicit link to the resulting assignment. Add a nullable
  unique `request_id` FK to `ASSIGNMENT` only if traceability from approved
  requests is required; direct assignments mean that link would not apply to
  every assignment.
- At most one active assignment per asset is enforced only by the current
  in-memory workflow, not by a relational database constraint. The schema
  proposal recommends a database-level active-row uniqueness rule.
- The one-warranty-per-asset limit is enforced in the registration workflow;
  the unique FK in this proposed schema would enforce it in a database.
- `SOFTWARE_LICENSE` remains unlinked in this diagram because no employee
  allocation relationship is implemented today.
- The README lists disposal and warranty/AMC tracking as requirements, but
  the inspected code has no disposal-history entity/workflow or AMC fields.
  `DISPOSED` exists as a status value. Those requirements need clarification
  before adding tables or relationships.
- No request-to-assignment FK, licence-allocation table, disposal-history
  table, AMC entity, or depreciation-history table is asserted to exist in the
  current application.

## Implementation Status

All tables and foreign keys in this document are a **proposed relational
schema**. The current IAMS Java application uses in-memory repositories and
collections; it does not have a relational database implementation or database
constraints. This ER diagram is separate from
[`IAMS-Class-Diagram.md`](IAMS-Class-Diagram.md), which documents Java
inheritance, interfaces, and the depreciation Strategy pattern.
