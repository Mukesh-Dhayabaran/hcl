# Phase 2 JDBC Infrastructure Security Review

## Scope

Read-only review of the database configuration, connection factory, standalone
connection diagnostic, Maven dependency configuration, and diagnostic
documentation. No database connection was made and no credentials were used
during the review.

## Findings

| # | Severity | File | Lines | Finding | Confidence |
|---|----------|------|-------|---------|------------|
| 1 | ⚪ LOW | `README.md` | 80-82 | The documented `dependency:build-classpath` command does not compile the application. On a clean checkout, the subsequent Java command may fail because `DatabaseConnectionDiagnostic.class` is not present in `iams-console\target\classes`. Add a compile or package step before invoking the diagnostic. | 10/10 |

## Areas checked with no findings

- Database credentials are read from environment variables and are not
  hardcoded in the reviewed JDBC files.
- Configuration errors do not include environment-variable values, and the
  diagnostic does not print passwords or SQL exception messages.
- The factory uses `DriverManager` without retaining a global connection.
- The diagnostic uses a fixed `SELECT DATABASE(), VERSION()` query, closes
  JDBC resources with try-with-resources, and verifies the selected database
  name is `iams_db`.
- Connector/J 9.5.0 is compatible with the project's Java 21 configuration.
- The standard Maven test suite does not invoke the standalone diagnostic and
  therefore does not require a running MySQL server.
