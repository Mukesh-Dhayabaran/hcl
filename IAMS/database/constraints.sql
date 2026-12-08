-- IAMS Day 21 disposal-integrity triggers and manual validation probes.
-- These triggers enforce the disposal lifecycle policy but do not require
-- every asset with DISPOSED status to have a disposal record.
-- Disposal records are immutable in this implementation; corrections require
-- a future authorized correction workflow.
USE `iams_db`;

DELIMITER $$

CREATE TRIGGER `bi_disposal_requires_disposed_asset`
BEFORE INSERT ON `disposal`
FOR EACH ROW
BEGIN
    DECLARE v_asset_status VARCHAR(20) DEFAULT NULL;
    DECLARE CONTINUE HANDLER FOR NOT FOUND SET v_asset_status = NULL;

    SELECT `status`
      INTO v_asset_status
      FROM `asset`
     WHERE `asset_id` = NEW.`asset_id`
     FOR UPDATE;

    IF v_asset_status IS NULL THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'Disposal requires an existing asset; verify the asset_id';
    END IF;

    IF v_asset_status <> 'DISPOSED' THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'Set the asset status to DISPOSED before recording its disposal';
    END IF;
END$$

CREATE TRIGGER `bu_disposal_requires_disposed_asset`
BEFORE UPDATE ON `disposal`
FOR EACH ROW
BEGIN
    SIGNAL SQLSTATE '45000'
        SET MESSAGE_TEXT = 'Disposal records are immutable; use a future authorized correction workflow';
END$$

CREATE TRIGGER `bd_disposal_prevent_delete`
BEFORE DELETE ON `disposal`
FOR EACH ROW
BEGIN
    SIGNAL SQLSTATE '45000'
        SET MESSAGE_TEXT = 'Disposal records cannot be deleted; use an authorized correction workflow';
END$$

CREATE TRIGGER `bu_asset_preserve_disposal_status`
BEFORE UPDATE ON `asset`
FOR EACH ROW
BEGIN
    DECLARE v_disposal_asset_id BIGINT UNSIGNED DEFAULT NULL;
    DECLARE CONTINUE HANDLER FOR NOT FOUND SET v_disposal_asset_id = NULL;

    IF NEW.`status` <> 'DISPOSED'
    THEN
        SELECT `asset_id`
          INTO v_disposal_asset_id
          FROM `disposal`
         WHERE `asset_id` = OLD.`asset_id`
         FOR UPDATE;
    END IF;

    IF NEW.`status` <> 'DISPOSED'
       AND v_disposal_asset_id IS NOT NULL THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'An asset with a disposal record must remain DISPOSED';
    END IF;
END$$

DELIMITER ;

-- Manual negative tests only. Uncomment and run one statement at a time in a
-- disposable test database; each is expected to be rejected by the noted rule.
-- These probes are intentionally not part of trigger installation.

-- 1. Asset 26 is AVAILABLE in seed.sql; the new insert trigger must reject it.
-- INSERT INTO `disposal` (`asset_id`, `reason`, `disposed_by_user_id`)
-- VALUES (26, 'Day 21 invalid-state test', 28);
-- Expected: SQLSTATE 45000; bi_disposal_requires_disposed_asset.

-- 2. Disposal 1 references asset 1 (DISPOSED); asset 26 is AVAILABLE.
-- Changing its asset_id must be rejected by the new update trigger.
-- UPDATE `disposal`
--    SET `asset_id` = 26
--  WHERE `disposal_id` = 1;
-- Expected: SQLSTATE 45000; bu_disposal_requires_disposed_asset.

-- 3. Asset 1 has a disposal record; changing its status away from DISPOSED
-- must be rejected by the new asset-update trigger.
-- UPDATE `asset`
--    SET `status` = 'AVAILABLE'
--  WHERE `asset_id` = 1;
-- Expected: SQLSTATE 45000; bu_asset_preserve_disposal_status.

-- 4. Disposal 1 exists in seed.sql; deletion must be rejected.
-- DELETE FROM `disposal`
--  WHERE `disposal_id` = 1;
-- Expected: SQLSTATE 45000; bd_disposal_prevent_delete.

-- Existing rule: invalid asset status violates chk_asset_status.
-- INSERT INTO `asset` (`asset_tag`, `asset_name`, `category_id`, `status`)
-- VALUES ('D21-INVALID-STATUS', 'Constraint test', 1, 'BROKEN');
-- Expected: CHECK constraint rejection; chk_asset_status.

-- Existing rule: return_date cannot precede assignment_date.
-- Asset 26 and employee 6 exist in seed.sql; the date pair violates
-- chk_assignment_dates.
-- INSERT INTO `assignment`
--     (`asset_id`, `employee_id`, `assignment_date`, `return_date`)
-- VALUES (26, 6, '2025-01-01', '2024-12-31');
-- Expected: CHECK constraint rejection; chk_assignment_dates.

-- Existing rule: license 1 has capacity 3; seat number 4 is out of capacity.
-- INSERT INTO `license_seat` (`license_id`, `seat_number`)
-- VALUES (1, 4);
-- Expected: SQLSTATE 45000; bi_license_seat_capacity.

-- Existing rule: user 27 is ADMIN, not EMPLOYEE.
-- INSERT INTO `asset_request`
--     (`asset_id`, `employee_id`, `request_date`, `status`)
-- VALUES (46, 27, '2025-06-26', 'PENDING');
-- Expected: SQLSTATE 45000; bi_asset_request_employee_role.

-- Existing rule: asset 21 already has an active assignment in seed.sql.
-- INSERT INTO `assignment` (`asset_id`, `employee_id`, `assignment_date`)
-- VALUES (21, 6, '2025-06-01');
-- Expected: unique-key rejection; uq_assignment_active_asset.
