CREATE TABLE asset_category (
    category_id BIGINT NOT NULL AUTO_INCREMENT,
    category_name VARCHAR(100) COLLATE utf8mb4_0900_as_ci NOT NULL,
    CONSTRAINT pk_asset_category PRIMARY KEY (category_id),
    CONSTRAINT uq_asset_category_name UNIQUE (category_name),
    CONSTRAINT chk_asset_category_name_nonblank
        CHECK (REGEXP_LIKE(category_name, '[^[:space:]]'))
) ENGINE = InnoDB
  DEFAULT CHARACTER SET = utf8mb4
  COLLATE = utf8mb4_0900_as_ci;
