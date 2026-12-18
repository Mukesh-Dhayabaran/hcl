CREATE TABLE assignment (
    assignment_id INT NOT NULL AUTO_INCREMENT,
    asset_id BIGINT NOT NULL,
    employee_id BIGINT UNSIGNED NOT NULL,
    assignment_date DATE NOT NULL,
    return_date DATE NULL,
    active_asset_id BIGINT
        GENERATED ALWAYS AS (
            CASE WHEN return_date IS NULL THEN asset_id ELSE NULL END
        ) STORED,
    CONSTRAINT pk_assignment PRIMARY KEY (assignment_id),
    CONSTRAINT uq_assignment_active_asset UNIQUE (active_asset_id),
    CONSTRAINT fk_assignment_asset
        FOREIGN KEY (asset_id) REFERENCES asset (asset_id)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_assignment_employee
        FOREIGN KEY (employee_id) REFERENCES app_user (user_id)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT chk_assignment_dates
        CHECK (return_date IS NULL OR return_date >= assignment_date),
    INDEX ix_assignment_employee_id (employee_id),
    INDEX ix_assignment_employee_return_asset
        (employee_id, return_date, asset_id)
) ENGINE = InnoDB
  DEFAULT CHARACTER SET = utf8mb4
  COLLATE = utf8mb4_0900_as_ci;
