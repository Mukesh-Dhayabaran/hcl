CREATE TABLE app_user (
    user_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    name VARCHAR(150) NOT NULL,
    email VARCHAR(254) NOT NULL,
    role VARCHAR(30) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    CONSTRAINT pk_app_user PRIMARY KEY (user_id),
    CONSTRAINT uq_app_user_email UNIQUE (email),
    CONSTRAINT chk_app_user_name_nonblank
        CHECK (CHAR_LENGTH(TRIM(name)) > 0),
    CONSTRAINT chk_app_user_email_nonblank
        CHECK (CHAR_LENGTH(TRIM(email)) > 0),
    CONSTRAINT chk_app_user_role
        CHECK (role IN ('EMPLOYEE', 'ADMIN', 'IT_ASSET_MANAGER'))
) ENGINE = InnoDB
  DEFAULT CHARACTER SET = utf8mb4
  COLLATE = utf8mb4_0900_as_ci;

INSERT INTO app_user (user_id, name, email, role) VALUES
(1, 'Avery Adams', 'avery.adams@example.com', 'EMPLOYEE'),
(2, 'Blake Bennett', 'blake.bennett@example.com', 'EMPLOYEE'),
(3, 'Casey Chen', 'casey.chen@example.com', 'EMPLOYEE'),
(4, 'Dakota Diaz', 'dakota.diaz@example.com', 'EMPLOYEE'),
(5, 'Emerson Ellis', 'emerson.ellis@example.com', 'EMPLOYEE'),
(6, 'Finley Flores', 'finley.flores@example.com', 'EMPLOYEE'),
(7, 'Gray Gupta', 'gray.gupta@example.com', 'EMPLOYEE'),
(8, 'Harper Hall', 'harper.hall@example.com', 'EMPLOYEE'),
(9, 'Indigo Iyer', 'indigo.iyer@example.com', 'EMPLOYEE'),
(10, 'Jordan Jones', 'jordan.jones@example.com', 'EMPLOYEE'),
(11, 'Kai Kumar', 'kai.kumar@example.com', 'EMPLOYEE'),
(12, 'Logan Lee', 'logan.lee@example.com', 'EMPLOYEE'),
(13, 'Morgan Martin', 'morgan.martin@example.com', 'EMPLOYEE'),
(14, 'Noel Nguyen', 'noel.nguyen@example.com', 'EMPLOYEE'),
(15, 'Oakley Ortiz', 'oakley.ortiz@example.com', 'EMPLOYEE'),
(16, 'Parker Patel', 'parker.patel@example.com', 'EMPLOYEE'),
(17, 'Quinn Quinn', 'quinn.quinn@example.com', 'EMPLOYEE'),
(18, 'Riley Rao', 'riley.rao@example.com', 'EMPLOYEE'),
(19, 'Sage Singh', 'sage.singh@example.com', 'EMPLOYEE'),
(20, 'Taylor Tran', 'taylor.tran@example.com', 'EMPLOYEE'),
(21, 'Uma Upton', 'uma.upton@example.com', 'EMPLOYEE'),
(22, 'Val Vega', 'val.vega@example.com', 'EMPLOYEE'),
(23, 'Winter Wong', 'winter.wong@example.com', 'EMPLOYEE'),
(24, 'Xen Xavier', 'xen.xavier@example.com', 'EMPLOYEE'),
(25, 'Yael Young', 'yael.young@example.com', 'EMPLOYEE'),
(26, 'Zion Zhang', 'zion.zhang@example.com', 'EMPLOYEE');
