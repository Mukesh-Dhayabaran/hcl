## Project ID
JFS-55

## Domain
IT Operations

## Description
The IT Asset Management System is a Java console application for managing an organisation's hardware and software assets. The application currently uses in-memory Java collections; the SQL files in `database/` describe a proposed relational design and are not connected to the Java persistence layer.

The Java application supports asset registration, employee requests, asset assignment and return, maintenance tracking, software licence management, warranty tracking, and depreciation reports.

## User Roles

- Admin
- IT Asset Manager
- Employee

## Main Features

- Asset registration
- Asset request
- Asset assignment and return
- Warranty and AMC tracking
- Software licence tracking
- Maintenance history
- Depreciation reports


### Collection Usage

The system uses Java Collections Framework interfaces to manage assets, assignments, requests, maintenance records, software licences, and warranties.

| Collection | Usage | Reason |
|---|---|---|
| `List<Asset>` | Store registered assets | Maintains insertion order and supports iteration |
| `List<Assignment>` | Store assignment history | Preserves assignment and return records |
| `List<AssetRequest>` | Store asset requests | Maintains request history |
| `List<Maintenance>` | Store maintenance records | Supports tracking maintenance history |
| `List<SoftwareLicense>` | Store software licences | Supports licence management |
| `List<Warranty>` | Store warranty records | Supports warranty tracking |
| `Set<String>` | Track asset tags | Prevents duplicate asset tags |
| `Queue<AssetRequest>` | Track pending requests | Supports adding, viewing, and removing pending requests |
| `Map<Integer, AssetRequest>` | Retrieve requests by ID | Provides direct lookup of requests |

The asset registry and related records are maintained using collection interfaces, allowing implementation choices to change without modifying the variable declarations.

The request queue tracks pending requests, while the request map supports lookup by request ID. The IT Asset Manager can select a specific request for approval or rejection; processing is therefore not restricted to strict FIFO order.

## Proposed relational database design

The SQL files in `database/` describe a proposed relational model and are not connected to the Java application's in-memory collections. For a fresh database, run `database/schema.sql` and then `database/seed.sql`. **Warning:** `schema.sql` drops and recreates the ten workbook tables, deleting their existing data; do not run it against a database whose data must be retained.

`database/project_reports.sql` contains five read-only reports. Set `@report_start_date` and `@report_end_date` in the same MySQL session before running the maintenance report; its interval includes the start date and excludes the end date. `database/views.sql` creates `vw_current_asset_assignments`; its `CREATE VIEW` statement fails if that view already exists. `database/constraints.sql` is a companion reference only; executable constraints and triggers are maintained in `schema.sql`.

For an existing database, inspect `SHOW INDEX` output and compare index names and column order before applying `database/migrations/001_add_reporting_indexes.sql`. The migration is not safe to rerun when either index already exists. `database/explain_evidence.txt` records EXPLAIN output and optimizer estimates; it does not report execution timings or measured performance improvements.

The proposed schema includes disposal records, but the Java application does not implement a disposal workflow. The database schema also does not enforce cross-table disposal lifecycle consistency.

### Verification

- Asset registration validates required fields and rejects duplicate asset tags, including case variations.
- Asset requests validate the requested asset.
- Approving a valid request creates an assignment and updates the asset status.
- Rejecting a request updates its status and removes it from the pending queue.
- Returning an assigned asset records the return and makes the asset available again.