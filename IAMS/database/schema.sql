-- IAMS proposed relational schema for MySQL 8.0.43.
-- Re-running this script drops and recreates only the ten IAMS workbook tables below.
-- It does not drop or modify the database or any other tables.

CREATE DATABASE IF NOT EXISTS `iams_db`
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_0900_ai_ci;
USE `iams_db`;

DROP TABLE IF EXISTS `disposal`;
DROP TABLE IF EXISTS `license_seat`;
DROP TABLE IF EXISTS `maintenance`;
DROP TABLE IF EXISTS `warranty`;
DROP TABLE IF EXISTS `asset_request`;
DROP TABLE IF EXISTS `assignment`;
DROP TABLE IF EXISTS `asset`;
DROP TABLE IF EXISTS `license`;
DROP TABLE IF EXISTS `app_user`;
DROP TABLE IF EXISTS `asset_category`;

CREATE TABLE `asset_category` (
    `category_id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    `category_name` VARCHAR(100) NOT NULL,
    `description` VARCHAR(500) NULL,
    PRIMARY KEY (`category_id`),
    UNIQUE KEY `uq_asset_category_name` (`category_name`),
    CONSTRAINT `chk_asset_category_name_nonblank`
        CHECK (CHAR_LENGTH(TRIM(`category_name`)) > 0),
    CONSTRAINT `chk_asset_category_description_nonblank`
        CHECK (`description` IS NULL OR CHAR_LENGTH(TRIM(`description`)) > 0)
) ENGINE=InnoDB
  DEFAULT CHARACTER SET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `app_user` (
    `user_id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    `name` VARCHAR(150) NOT NULL,
    `email` VARCHAR(254) NOT NULL,
    `role` VARCHAR(30) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    PRIMARY KEY (`user_id`),
    UNIQUE KEY `uq_app_user_email` (`email`),
    CONSTRAINT `chk_app_user_name_nonblank`
        CHECK (CHAR_LENGTH(TRIM(`name`)) > 0),
    CONSTRAINT `chk_app_user_email_nonblank`
        CHECK (CHAR_LENGTH(TRIM(`email`)) > 0),
    CONSTRAINT `chk_app_user_role`
        CHECK (`role` IN ('EMPLOYEE', 'ADMIN', 'IT_ASSET_MANAGER'))
) ENGINE=InnoDB
  DEFAULT CHARACTER SET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `asset` (
    `asset_id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    `asset_tag` VARCHAR(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_as_ci NOT NULL,
    `asset_name` VARCHAR(150) NOT NULL,
    `category_id` BIGINT UNSIGNED NOT NULL,
    `status` VARCHAR(20) CHARACTER SET ascii COLLATE ascii_bin NOT NULL DEFAULT 'AVAILABLE',
    `created_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`asset_id`),
    UNIQUE KEY `uq_asset_tag` (`asset_tag`),
    KEY `ix_asset_category_id` (`category_id`),
    CONSTRAINT `fk_asset_category`
        FOREIGN KEY (`category_id`) REFERENCES `asset_category` (`category_id`)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT `chk_asset_tag_nonblank`
        CHECK (CHAR_LENGTH(TRIM(`asset_tag`)) > 0),
    CONSTRAINT `chk_asset_name_nonblank`
        CHECK (CHAR_LENGTH(TRIM(`asset_name`)) > 0),
    CONSTRAINT `chk_asset_status`
        CHECK (`status` IN ('AVAILABLE', 'ASSIGNED', 'MAINTENANCE', 'DISPOSED'))
) ENGINE=InnoDB
  DEFAULT CHARACTER SET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `assignment` (
    `assignment_id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    `asset_id` BIGINT UNSIGNED NOT NULL,
    `employee_id` BIGINT UNSIGNED NOT NULL,
    `assignment_date` DATE NOT NULL DEFAULT (CURRENT_DATE),
    `return_date` DATE NULL,
    `active_asset_id` BIGINT UNSIGNED
        GENERATED ALWAYS AS (
            CASE WHEN `return_date` IS NULL THEN `asset_id` ELSE NULL END
        ) STORED,
    PRIMARY KEY (`assignment_id`),
    UNIQUE KEY `uq_assignment_active_asset` (`active_asset_id`),
    KEY `ix_assignment_employee_id` (`employee_id`),
    KEY `ix_assignment_employee_return_asset` (`employee_id`, `return_date`, `asset_id`),
    CONSTRAINT `fk_assignment_asset`
        FOREIGN KEY (`asset_id`) REFERENCES `asset` (`asset_id`)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT `fk_assignment_employee`
        FOREIGN KEY (`employee_id`) REFERENCES `app_user` (`user_id`)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT `chk_assignment_dates`
        CHECK (`return_date` IS NULL OR `return_date` >= `assignment_date`)
) ENGINE=InnoDB
  DEFAULT CHARACTER SET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `asset_request` (
    `request_id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    `asset_id` BIGINT UNSIGNED NOT NULL,
    `employee_id` BIGINT UNSIGNED NOT NULL,
    `request_date` DATE NOT NULL DEFAULT (CURRENT_DATE),
    `status` VARCHAR(20) CHARACTER SET ascii COLLATE ascii_bin NOT NULL DEFAULT 'PENDING',
    PRIMARY KEY (`request_id`),
    KEY `ix_asset_request_asset_id` (`asset_id`),
    KEY `ix_asset_request_employee_id` (`employee_id`),
    CONSTRAINT `fk_asset_request_asset`
        FOREIGN KEY (`asset_id`) REFERENCES `asset` (`asset_id`)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT `fk_asset_request_employee`
        FOREIGN KEY (`employee_id`) REFERENCES `app_user` (`user_id`)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT `chk_asset_request_status`
        CHECK (`status` IN ('PENDING', 'APPROVED', 'REJECTED'))
) ENGINE=InnoDB
  DEFAULT CHARACTER SET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `warranty` (
    `warranty_id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    `asset_id` BIGINT UNSIGNED NOT NULL,
    `expiry_date` DATE NOT NULL,
    PRIMARY KEY (`warranty_id`),
    UNIQUE KEY `uq_warranty_asset` (`asset_id`),
    CONSTRAINT `fk_warranty_asset`
        FOREIGN KEY (`asset_id`) REFERENCES `asset` (`asset_id`)
        ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB
  DEFAULT CHARACTER SET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `maintenance` (
    `maintenance_id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    `asset_id` BIGINT UNSIGNED NOT NULL,
    `description` VARCHAR(500) NOT NULL,
    `maintenance_date` DATE NOT NULL DEFAULT (CURRENT_DATE),
    `status` VARCHAR(20) CHARACTER SET ascii COLLATE ascii_bin NOT NULL DEFAULT 'IN_PROGRESS',
    PRIMARY KEY (`maintenance_id`),
    KEY `ix_maintenance_asset_id` (`asset_id`),
    KEY `ix_maintenance_date_asset_status` (`maintenance_date`, `asset_id`, `status`),
    CONSTRAINT `fk_maintenance_asset`
        FOREIGN KEY (`asset_id`) REFERENCES `asset` (`asset_id`)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT `chk_maintenance_description_nonblank`
        CHECK (CHAR_LENGTH(TRIM(`description`)) > 0),
    CONSTRAINT `chk_maintenance_status`
        CHECK (`status` IN ('IN_PROGRESS', 'COMPLETED'))
) ENGINE=InnoDB
  DEFAULT CHARACTER SET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `license` (
    `license_id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    `software_name` VARCHAR(200) NOT NULL,
    `purchased_seats` INT UNSIGNED NOT NULL,
    PRIMARY KEY (`license_id`),
    CONSTRAINT `chk_license_name_nonblank`
        CHECK (CHAR_LENGTH(TRIM(`software_name`)) > 0),
    CONSTRAINT `chk_license_purchased_seats`
        CHECK (`purchased_seats` > 0)
) ENGINE=InnoDB
  DEFAULT CHARACTER SET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `license_seat` (
    `seat_id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    `license_id` BIGINT UNSIGNED NOT NULL,
    `seat_number` INT UNSIGNED NOT NULL,
    `assigned_user_id` BIGINT UNSIGNED NULL,
    `assigned_at` DATETIME NULL,
    PRIMARY KEY (`seat_id`),
    UNIQUE KEY `uq_license_seat_number` (`license_id`, `seat_number`),
    UNIQUE KEY `uq_license_seat_user` (`license_id`, `assigned_user_id`),
    KEY `ix_license_seat_user_id` (`assigned_user_id`),
    CONSTRAINT `fk_license_seat_license`
        FOREIGN KEY (`license_id`) REFERENCES `license` (`license_id`)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT `fk_license_seat_user`
        FOREIGN KEY (`assigned_user_id`) REFERENCES `app_user` (`user_id`)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT `chk_license_seat_number`
        CHECK (`seat_number` > 0),
    CONSTRAINT `chk_license_seat_assignment_pair`
        CHECK (
            (`assigned_user_id` IS NULL AND `assigned_at` IS NULL)
            OR (`assigned_user_id` IS NOT NULL AND `assigned_at` IS NOT NULL)
        )
) ENGINE=InnoDB
  DEFAULT CHARACTER SET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `disposal` (
    `disposal_id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    `asset_id` BIGINT UNSIGNED NOT NULL,
    `disposal_date` DATE NOT NULL DEFAULT (CURRENT_DATE),
    `reason` VARCHAR(500) NOT NULL,
    `disposed_by_user_id` BIGINT UNSIGNED NULL,
    PRIMARY KEY (`disposal_id`),
    UNIQUE KEY `uq_disposal_asset` (`asset_id`),
    KEY `ix_disposal_user_id` (`disposed_by_user_id`),
    CONSTRAINT `fk_disposal_asset`
        FOREIGN KEY (`asset_id`) REFERENCES `asset` (`asset_id`)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT `fk_disposal_user`
        FOREIGN KEY (`disposed_by_user_id`) REFERENCES `app_user` (`user_id`)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT `chk_disposal_reason_nonblank`
        CHECK (CHAR_LENGTH(TRIM(`reason`)) > 0)
) ENGINE=InnoDB
  DEFAULT CHARACTER SET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;

-- Cross-table capacity and role rules require triggers; MySQL CHECK constraints
-- cannot query other tables. Keep trigger errors explicit for invalid writes.
DELIMITER $$

CREATE TRIGGER `bi_license_seat_capacity`
BEFORE INSERT ON `license_seat`
FOR EACH ROW
BEGIN
    DECLARE v_capacity INT UNSIGNED DEFAULT NULL;
    DECLARE v_role VARCHAR(30) DEFAULT NULL;

    SELECT `purchased_seats`
      INTO v_capacity
      FROM `license`
     WHERE `license_id` = NEW.`license_id`
     FOR UPDATE;

    IF v_capacity IS NULL OR NEW.`seat_number` < 1 OR NEW.`seat_number` > v_capacity THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'License seat number must be within purchased capacity';
    END IF;

    IF NEW.`assigned_user_id` IS NOT NULL THEN
        SELECT `role`
          INTO v_role
          FROM `app_user`
         WHERE `user_id` = NEW.`assigned_user_id`
         FOR UPDATE;

        IF v_role IS NULL OR v_role <> 'EMPLOYEE' THEN
            SIGNAL SQLSTATE '45000'
                SET MESSAGE_TEXT = 'Assigned license seat user must have EMPLOYEE role';
        END IF;
    END IF;
END$$

CREATE TRIGGER `bu_license_seat_capacity`
BEFORE UPDATE ON `license_seat`
FOR EACH ROW
BEGIN
    DECLARE v_capacity INT UNSIGNED DEFAULT NULL;
    DECLARE v_role VARCHAR(30) DEFAULT NULL;

    SELECT `purchased_seats`
      INTO v_capacity
      FROM `license`
     WHERE `license_id` = NEW.`license_id`
     FOR UPDATE;

    IF v_capacity IS NULL OR NEW.`seat_number` < 1 OR NEW.`seat_number` > v_capacity THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'License seat number must be within purchased capacity';
    END IF;

    IF NEW.`assigned_user_id` IS NOT NULL THEN
        SELECT `role`
          INTO v_role
          FROM `app_user`
         WHERE `user_id` = NEW.`assigned_user_id`
         FOR UPDATE;

        IF v_role IS NULL OR v_role <> 'EMPLOYEE' THEN
            SIGNAL SQLSTATE '45000'
                SET MESSAGE_TEXT = 'Assigned license seat user must have EMPLOYEE role';
        END IF;
    END IF;
END$$

CREATE TRIGGER `bu_license_purchased_seats`
BEFORE UPDATE ON `license`
FOR EACH ROW
BEGIN
    IF NEW.`purchased_seats` < OLD.`purchased_seats`
       AND EXISTS (
           SELECT 1
             FROM `license_seat`
            WHERE `license_id` = OLD.`license_id`
              AND `seat_number` > NEW.`purchased_seats`
       ) THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'Cannot reduce purchased seats below an existing seat number';
    END IF;
END$$

CREATE TRIGGER `bi_assignment_employee_role`
BEFORE INSERT ON `assignment`
FOR EACH ROW
BEGIN
    DECLARE v_role VARCHAR(30) DEFAULT NULL;

    SELECT `role`
      INTO v_role
      FROM `app_user`
     WHERE `user_id` = NEW.`employee_id`
     FOR UPDATE;

    IF v_role IS NULL OR v_role <> 'EMPLOYEE' THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'Assignment recipient must have EMPLOYEE role';
    END IF;
END$$

CREATE TRIGGER `bu_assignment_employee_role`
BEFORE UPDATE ON `assignment`
FOR EACH ROW
BEGIN
    DECLARE v_role VARCHAR(30) DEFAULT NULL;

    SELECT `role`
      INTO v_role
      FROM `app_user`
     WHERE `user_id` = NEW.`employee_id`
     FOR UPDATE;

    IF v_role IS NULL OR v_role <> 'EMPLOYEE' THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'Assignment recipient must have EMPLOYEE role';
    END IF;
END$$

CREATE TRIGGER `bi_asset_request_employee_role`
BEFORE INSERT ON `asset_request`
FOR EACH ROW
BEGIN
    DECLARE v_role VARCHAR(30) DEFAULT NULL;

    SELECT `role`
      INTO v_role
      FROM `app_user`
     WHERE `user_id` = NEW.`employee_id`
     FOR UPDATE;

    IF v_role IS NULL OR v_role <> 'EMPLOYEE' THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'Asset request submitter must have EMPLOYEE role';
    END IF;
END$$

CREATE TRIGGER `bu_asset_request_employee_role`
BEFORE UPDATE ON `asset_request`
FOR EACH ROW
BEGIN
    DECLARE v_role VARCHAR(30) DEFAULT NULL;

    SELECT `role`
      INTO v_role
      FROM `app_user`
     WHERE `user_id` = NEW.`employee_id`
     FOR UPDATE;

    IF v_role IS NULL OR v_role <> 'EMPLOYEE' THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'Asset request submitter must have EMPLOYEE role';
    END IF;
END$$

CREATE TRIGGER `bu_app_user_employee_role`
BEFORE UPDATE ON `app_user`
FOR EACH ROW
BEGIN
    IF OLD.`role` = 'EMPLOYEE' AND NEW.`role` <> 'EMPLOYEE'
       AND (
           EXISTS (SELECT 1 FROM `asset_request` WHERE `employee_id` = OLD.`user_id`)
           OR EXISTS (SELECT 1 FROM `assignment` WHERE `employee_id` = OLD.`user_id`)
           OR EXISTS (SELECT 1 FROM `license_seat` WHERE `assigned_user_id` = OLD.`user_id`)
       ) THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'Cannot change role while employee-dependent records reference this user';
    END IF;
END$$

DELIMITER ;
