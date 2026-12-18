CREATE TABLE maintenance (
    maintenance_id INT NOT NULL AUTO_INCREMENT,
    asset_id BIGINT NOT NULL,
    description VARCHAR(500) NOT NULL,
    maintenance_date DATE NOT NULL DEFAULT (CURRENT_DATE),
    status VARCHAR(20) CHARACTER SET ascii COLLATE ascii_bin
        NOT NULL DEFAULT 'IN_PROGRESS',
    CONSTRAINT pk_maintenance PRIMARY KEY (maintenance_id),
    CONSTRAINT fk_maintenance_asset
        FOREIGN KEY (asset_id) REFERENCES asset (asset_id)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT chk_maintenance_description_nonblank
        CHECK (CHAR_LENGTH(TRIM(description)) > 0),
    CONSTRAINT chk_maintenance_status
        CHECK (status IN ('IN_PROGRESS', 'COMPLETED')),
    INDEX ix_maintenance_asset_id (asset_id),
    INDEX ix_maintenance_date_asset_status
        (maintenance_date, asset_id, status)
) ENGINE = InnoDB
  DEFAULT CHARACTER SET = utf8mb4
  COLLATE = utf8mb4_0900_as_ci;
