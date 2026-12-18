CREATE TABLE warranty (
    warranty_id INT NOT NULL AUTO_INCREMENT,
    asset_id BIGINT NOT NULL,
    expiry_date DATE NOT NULL,
    CONSTRAINT pk_warranty PRIMARY KEY (warranty_id),
    CONSTRAINT uq_warranty_asset UNIQUE (asset_id),
    CONSTRAINT fk_warranty_asset
        FOREIGN KEY (asset_id) REFERENCES asset (asset_id)
        ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE = InnoDB
  DEFAULT CHARACTER SET = utf8mb4
  COLLATE = utf8mb4_0900_as_ci;
