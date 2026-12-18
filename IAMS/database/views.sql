-- IAMS current asset assignment reporting view.
USE `iams_db`;

-- Output grain: one row per currently assigned asset.
-- The assignment-to-asset/category/employee joins are many-to-one, and the
-- active assignment uniqueness rule prevents multiple current rows per asset.
-- One-time DDL: CREATE VIEW fails if this view name already exists.
CREATE VIEW `vw_current_asset_assignments` AS
SELECT
    a.`assignment_id`,
    a.`assignment_date`,
    asset.`asset_id`,
    asset.`asset_tag`,
    asset.`asset_name`,
    category.`category_id`,
    category.`category_name`,
    employee.`user_id` AS `employee_id`,
    employee.`name` AS `employee_name`
FROM `assignment` AS a
JOIN `asset` AS asset
    ON a.`asset_id` = asset.`asset_id`
JOIN `asset_category` AS category
    ON asset.`category_id` = category.`category_id`
JOIN `app_user` AS employee
    ON a.`employee_id` = employee.`user_id`
WHERE a.`return_date` IS NULL;
