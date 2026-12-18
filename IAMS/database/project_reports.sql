-- IAMS business reports for MySQL 8.
-- These SELECT statements are read-only; set the maintenance period before
-- running the report script.

-- 1. Asset Inventory by Category and Status
-- Purpose: Show asset counts by category and lifecycle status, including
-- categories that currently have no assets.
-- Output grain: One row per category/status; a category with no assets has
-- one row with a NULL status and an asset_count of zero.
-- This reports only status values present in assets; it does not generate
-- rows for every possible status/category combination.
-- LEFT JOIN retains empty categories. COUNT(asset_id) ignores the NULL
-- placeholder row from the join, while COUNT(*) would count it as one.
SELECT
    c.category_id,
    c.category_name,
    a.status,
    COUNT(a.asset_id) AS asset_count
FROM asset_category AS c
LEFT JOIN asset AS a
    ON c.category_id = a.category_id
GROUP BY
    c.category_id,
    c.category_name,
    a.status;

-- 2. Current Asset Assignments by Employee
-- Purpose: Show current assigned-asset counts for all employees, including
-- employees with no active assignments.
-- Output grain: One row per employee.
-- Keep the active-row condition in ON so the LEFT JOIN preserves employees
-- with no matching active assignment. DISTINCT counts assets, not history rows.
SELECT
    u.user_id,
    u.name AS employee_name,
    COUNT(DISTINCT a.asset_id) AS current_asset_count
FROM app_user AS u
LEFT JOIN assignment AS a
    ON u.user_id = a.employee_id
   AND a.return_date IS NULL
WHERE u.role = 'EMPLOYEE'
GROUP BY
    u.user_id,
    u.name;

-- 3. Asset Request Backlog by Category
-- Purpose: Show request totals and the full status distribution for categories
-- that have at least one pending request.
-- Output grain: One row per category with pending requests.
-- distinct_requesters counts employees across all request statuses in each
-- returned category, not only employees with pending requests.
-- Each request joins to one asset and one category. Do not filter status in
-- WHERE, since that would remove approved and rejected requests from the totals.
SELECT
    c.category_id,
    c.category_name,
    COUNT(r.request_id) AS total_requests,
    SUM(CASE WHEN r.status = 'PENDING' THEN 1 ELSE 0 END) AS pending_requests,
    SUM(CASE WHEN r.status = 'APPROVED' THEN 1 ELSE 0 END) AS approved_requests,
    SUM(CASE WHEN r.status = 'REJECTED' THEN 1 ELSE 0 END) AS rejected_requests,
    COUNT(DISTINCT r.employee_id) AS distinct_requesters
FROM asset_category AS c
JOIN asset AS a
    ON c.category_id = a.category_id
JOIN asset_request AS r
    ON a.asset_id = r.asset_id
GROUP BY
    c.category_id,
    c.category_name
HAVING SUM(CASE WHEN r.status = 'PENDING' THEN 1 ELSE 0 END) > 0;

-- 4. Maintenance Activity by Category and Status
-- Purpose: Summarize maintenance activity by category/status within a
-- configurable half-open date period.
-- Output grain: One row per category/status with maintenance in the period.
-- Aggregate only maintenance events; joining other one-to-many asset children
-- could multiply event counts.
SET @report_start_date = '2024-01-01';
SET @report_end_date = '2025-01-01';

-- Set both session variables to the desired half-open [start, end) date range
-- before running this report; the end date is exclusive.
SELECT
    c.category_id,
    c.category_name,
    m.status AS maintenance_status,
    COUNT(m.maintenance_id) AS maintenance_events,
    COUNT(DISTINCT m.asset_id) AS affected_assets,
    MIN(m.maintenance_date) AS first_maintenance_date,
    MAX(m.maintenance_date) AS latest_maintenance_date
FROM maintenance AS m
JOIN asset AS a
    ON m.asset_id = a.asset_id
JOIN asset_category AS c
    ON a.category_id = c.category_id
WHERE m.maintenance_date >= @report_start_date
  AND m.maintenance_date < @report_end_date
GROUP BY
    c.category_id,
    c.category_name,
    m.status;

-- 5. Software License Seat Utilization
-- Purpose: Show purchased capacity, represented seat rows, assigned seats,
-- and remaining capacity for each license.
-- over_allocated is a defensive indicator; valid writes should be constrained
-- by license capacity and seat uniqueness rules.
-- Output grain: One row per license, including licenses without seat rows.
-- LEFT JOIN preserves licenses with no seats. COUNT(column) ignores the
-- unmatched NULL row, and COUNT(assigned_user_id) counts only assigned seats.
SELECT
    l.license_id,
    l.software_name,
    l.purchased_seats,
    COUNT(s.seat_id) AS represented_seat_rows,
    COUNT(s.assigned_user_id) AS assigned_seats,
    GREATEST(
        CAST(l.purchased_seats AS SIGNED) - CAST(COUNT(s.assigned_user_id) AS SIGNED),
        0
    ) AS available_seats,
    CASE
        WHEN COUNT(s.assigned_user_id) > l.purchased_seats THEN 'YES'
        ELSE 'NO'
    END AS over_allocated
FROM license AS l
LEFT JOIN license_seat AS s
    ON l.license_id = s.license_id
GROUP BY
    l.license_id,
    l.software_name,
    l.purchased_seats;
