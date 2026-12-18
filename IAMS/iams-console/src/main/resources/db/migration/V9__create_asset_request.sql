CREATE TABLE asset_request (
    request_id BIGINT NOT NULL AUTO_INCREMENT,
    asset_id BIGINT NOT NULL,
    employee_id BIGINT UNSIGNED NOT NULL,
    request_date DATE NOT NULL,
    justification VARCHAR(2000) NULL,
    required_by_date DATE NULL,
    status VARCHAR(20) CHARACTER SET ascii COLLATE ascii_bin
        NOT NULL DEFAULT 'PENDING',
    decision_manager_id BIGINT UNSIGNED NULL,
    decision_at TIMESTAMP(6) NULL,
    rejection_reason VARCHAR(1000) NULL,
    CONSTRAINT pk_asset_request PRIMARY KEY (request_id),
    CONSTRAINT fk_asset_request_asset
        FOREIGN KEY (asset_id) REFERENCES asset (asset_id)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_asset_request_employee
        FOREIGN KEY (employee_id) REFERENCES app_user (user_id)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_asset_request_decision_manager
        FOREIGN KEY (decision_manager_id) REFERENCES app_user (user_id)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT chk_asset_request_status
        CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED')),
    INDEX ix_asset_request_asset_id (asset_id),
    INDEX ix_asset_request_employee_request (employee_id, request_id),
    INDEX ix_asset_request_status_request (status, request_id)
) ENGINE = InnoDB
  DEFAULT CHARACTER SET = utf8mb4
  COLLATE = utf8mb4_0900_as_ci;

ALTER TABLE assignment
    ADD COLUMN request_id BIGINT NULL,
    ADD CONSTRAINT uq_assignment_request UNIQUE (request_id),
    ADD CONSTRAINT fk_assignment_request
        FOREIGN KEY (request_id) REFERENCES asset_request (request_id)
        ON DELETE RESTRICT ON UPDATE RESTRICT;
