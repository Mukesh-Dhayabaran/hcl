# AI Usage Log — IT Asset Management System

## Entry 1: Warranty Expiry Feature (FR7)

**AI assistance used:** ChatGPT

**Purpose:** Review the warranty expiry logic and identify how warranty status is calculated.

**AI suggestion:** Use Java's `LocalDate` and `ChronoUnit.DAYS` to calculate the days remaining until warranty expiry. Classify warranties as expired, expiring soon, or active.

**My review:** I reviewed the `Warranty` class and confirmed that it calculates days until expiry and identifies warranties expiring within 30 days. The menu displays the corresponding status when the user checks warranty alerts.

**Validation:** Automated JUnit 5 tests now cover expired, current-day,
future, 30-day, and beyond-30-day warranty boundaries. The warranty also
supports an injectable `Clock` for deterministic tests and rejects a null
expiry date.

## Entry 2: Depreciation Report Feature (FR8)

**AI assistance used:** ChatGPT

**Purpose:** Review the Straight-Line depreciation calculation and report workflow.

**AI suggestion:** Calculate annual depreciation from purchase cost and residual value, then use the elapsed years to determine accumulated depreciation and current book value.

**My review:** I reviewed the existing depreciation workflow, including the input fields and report reuse for the same asset ID. I will verify the calculations with test inputs before considering the feature complete.

**Validation:** Automated JUnit 5 tests verify Straight-Line and
Written-Down Value calculations, residual-value handling, useful-life
boundaries, non-finite and invalid inputs, and strategy selection through
`DepreciationReport`.

## Entry 3: Code Review and Validation

**AI assistance used:** ChatGPT

**Purpose:** Identify missing requirements and avoid unnecessary changes to existing functionality.

**AI suggestion:** Verify warranty alert behaviour, depreciation report calculations, input validation, and build/test results before committing the changes.

**My review:** I will compare the observed application output against the requirements and correct only confirmed defects. AI-generated suggestions will be reviewed rather than accepted without verification.

**Validation:** The latest `mvn clean test` run completed with 80 tests run,
0 failures, 0 errors, 0 skipped, and `BUILD SUCCESS`. The suite covers generic
repositories, asset registration and requests, assignment and return,
maintenance, licence-seat allocation and limits, warranty expiry, depreciation
validation, report strategy selection, and valid classpath CSV loading.

The following limitations remain:

- Invalid CSV input is not directly covered because `AssetCsvLoader` reads a
  fixed classpath resource rather than an injectable reader or stream.
- `Maintenance` and `SoftwareLicense` constructors do not independently
  validate all input values; menu-level validation is tested.
- Licence-seat release is not implemented; only allocation is supported.
- `AssetManagementMenu` maintains duplicated mutable state across repositories
  and lists/maps and remains a large, mixed-responsibility class.
- Role-based access, immutable asset history, and sub-two-second reporting
  have not been implemented or measured.

## Entry 4: Java Stream API Review

**AI assistance used:** Copilot

**Purpose:** Generate and review stream-based implementations for the warranty
expiry report and asset availability diagnostic.

**AI suggestions:** The warranty expiry report in `AssetManagementMenu` uses
`filter`, `map`, and `Collectors.joining()`. In
`AssetAvailabilityConsistencyDiagnostic`, the asset status snapshot uses
`Collectors.toMap()` with `LinkedHashMap` and a merge function that retains
the latest status for duplicate asset IDs. Active assignment counts use
`filter()`, `Collectors.groupingBy()`, `LinkedHashMap`, and
`Collectors.counting()`.

**My review:** The stream refactoring preserves first-seen key ordering,
duplicate asset ID behavior, and null-status validation. The stream operations
avoid side effects, and the resulting maps remain unmodifiable. The warranty
report suggestion was reviewed against the existing implementation; its output
behavior is covered by the existing workflow test. The diagnostic refactoring
preserves existing behavior and does not address a confirmed production defect.

**Validation:** Three additional diagnostic tests cover duplicate asset IDs,
asset finding order, and missing-asset finding order. The targeted diagnostic
tests passed. The full `mvn clean test` run completed with 80 tests run,
0 failures, 0 errors, 0 skipped, and `BUILD SUCCESS`.

## Entry 5: SQL Report Generation and Review

**AI assistance used:** Copilot

**Purpose:** Review three existing MySQL reports in
`IAMS/database/project_reports.sql` with Copilot: asset inventory grouped by
category and status, current asset assignments grouped by employee, and asset
request backlog grouped by category and request status.

**My review:** Copilot's review identified incorrect alternative query
patterns and the corrections needed to preserve the intended report results:

The inventory report retains a `LEFT JOIN` so categories with no assets are
included, and uses `COUNT(a.asset_id)` rather than `COUNT(*)` so those
categories show zero. The assignment report keeps
`a.return_date IS NULL` in the join's `ON` clause so employees without active
assignments remain included. The request backlog uses `HAVING` for the
grouped pending-request condition; filtering pending rows in `WHERE` would
remove approved and rejected requests before aggregation.

**Validation:** The inventory report executed successfully and returned 48
rows; four categories without assets showed `NULL` status and an asset count
of zero. The employee assignment report executed successfully and returned
26 employees: 6 with one active asset and 20 with zero. The request backlog
report executed successfully and returned 5 categories, each with 5 pending
requests. A separate status aggregation query confirmed that all 25 requests
in the current database are `PENDING`.

**Limitation:** The current request dataset contains no `APPROVED` or
`REJECTED` requests. Conditional aggregation for those statuses is present in
the SQL, but has not been demonstrated against matching records. Test data
was not modified.
