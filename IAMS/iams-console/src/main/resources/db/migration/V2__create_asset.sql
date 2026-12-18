CREATE TABLE asset (
    asset_id BIGINT NOT NULL AUTO_INCREMENT,
    asset_tag VARCHAR(64) COLLATE utf8mb4_0900_as_ci NOT NULL,
    asset_name VARCHAR(150) NOT NULL,
    category_id BIGINT NOT NULL,
    status VARCHAR(20) COLLATE utf8mb4_0900_as_cs NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_asset PRIMARY KEY (asset_id),
    CONSTRAINT uq_asset_asset_tag UNIQUE (asset_tag),
    CONSTRAINT chk_asset_tag_nonblank
        CHECK (REGEXP_LIKE(asset_tag, '[^[:space:]]')),
    CONSTRAINT chk_asset_name_nonblank
        CHECK (REGEXP_LIKE(asset_name, '[^[:space:]]')),
    CONSTRAINT chk_asset_status
        CHECK (status IN ('AVAILABLE', 'ASSIGNED', 'MAINTENANCE', 'DISPOSED')),
    CONSTRAINT fk_asset_category
        FOREIGN KEY (category_id)
        REFERENCES asset_category (category_id)
        ON DELETE RESTRICT
        ON UPDATE RESTRICT,
    INDEX ix_asset_category_id (category_id)
) ENGINE = InnoDB
  DEFAULT CHARACTER SET = utf8mb4
  COLLATE = utf8mb4_0900_as_ci;
