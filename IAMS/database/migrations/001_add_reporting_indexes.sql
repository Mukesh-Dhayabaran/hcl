-- One-time index migration for an existing IAMS database.
-- Before applying, inspect current indexes:
--   SHOW INDEX FROM `assignment`;
--   SHOW INDEX FROM `maintenance`;
-- MySQL 8 does not support the required ADD INDEX IF NOT EXISTS form.
-- Reapplying an index addition when that index exists fails with a duplicate
-- index-name error. Apply each addition only when its exact index name is
-- absent. These statements are separate from schema.sql, which recreates
-- tables and is intended only for fresh schema setup.

ALTER TABLE `assignment`
    ADD INDEX `ix_assignment_employee_return_asset`
        (`employee_id`, `return_date`, `asset_id`);

ALTER TABLE `maintenance`
    ADD INDEX `ix_maintenance_date_asset_status`
        (`maintenance_date`, `asset_id`, `status`);
