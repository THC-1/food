USE eatnow;

CREATE TABLE IF NOT EXISTS coupon_template
(
    id                BIGINT UNSIGNED AUTO_INCREMENT COMMENT 'Primary key'
        PRIMARY KEY,
    template_name     VARCHAR(128)                             NOT NULL COMMENT 'Coupon template display name',
    discount_type     VARCHAR(16)                              NOT NULL COMMENT 'AMOUNT/PERCENT',
    threshold_amount  DECIMAL(10, 2) DEFAULT 0.00              NOT NULL COMMENT 'Minimum order amount',
    discount_amount   DECIMAL(10, 2)                           NULL COMMENT 'Fixed discount amount',
    discount_rate     DECIMAL(5, 2)                            NULL COMMENT 'Percent discount rate',
    scope_type        VARCHAR(16)    DEFAULT 'ALL'             NOT NULL COMMENT 'ALL/MERCHANT/DISH',
    scope_merchant_id BIGINT UNSIGNED                          NULL COMMENT 'Merchant scope ID',
    scope_dish_id     BIGINT UNSIGNED                          NULL COMMENT 'Dish scope ID',
    valid_days        INT            DEFAULT 7                 NOT NULL COMMENT 'Validity days after issuance',
    status            VARCHAR(16)    DEFAULT 'ACTIVE'          NOT NULL COMMENT 'ACTIVE/INACTIVE',
    created_at        DATETIME       DEFAULT CURRENT_TIMESTAMP NOT NULL COMMENT 'Creation time',
    updated_at        DATETIME       DEFAULT CURRENT_TIMESTAMP NOT NULL ON UPDATE CURRENT_TIMESTAMP COMMENT 'Update time',
    CONSTRAINT fk_coupon_template_dish
        FOREIGN KEY (scope_dish_id) REFERENCES dish (id),
    CONSTRAINT fk_coupon_template_merchant
        FOREIGN KEY (scope_merchant_id) REFERENCES merchant (id)
)
    COMMENT 'Coupon rule templates' CHARSET = utf8mb4;

CREATE INDEX idx_coupon_template_status
    ON coupon_template (status);

CREATE TABLE IF NOT EXISTS coupon_draw_pool
(
    id         BIGINT UNSIGNED AUTO_INCREMENT COMMENT 'Primary key'
        PRIMARY KEY,
    pool_name  VARCHAR(128)                             NOT NULL COMMENT 'Pool display name',
    status     VARCHAR(16)    DEFAULT 'ACTIVE'          NOT NULL COMMENT 'ACTIVE/INACTIVE',
    created_at DATETIME       DEFAULT CURRENT_TIMESTAMP NOT NULL COMMENT 'Creation time',
    updated_at DATETIME       DEFAULT CURRENT_TIMESTAMP NOT NULL ON UPDATE CURRENT_TIMESTAMP COMMENT 'Update time',
    CONSTRAINT uk_coupon_draw_pool_name
        UNIQUE (pool_name)
)
    COMMENT 'Daily coupon draw pools' CHARSET = utf8mb4;

CREATE INDEX idx_coupon_draw_pool_status
    ON coupon_draw_pool (status);

CREATE TABLE IF NOT EXISTS coupon_draw_pool_item
(
    id                 BIGINT UNSIGNED AUTO_INCREMENT COMMENT 'Primary key'
        PRIMARY KEY,
    pool_id            BIGINT UNSIGNED                          NOT NULL COMMENT 'Pool ID',
    result_type        VARCHAR(32)                              NOT NULL COMMENT 'COUPON/POINT_COMPENSATION',
    coupon_template_id BIGINT UNSIGNED                          NULL COMMENT 'Coupon template ID for prize result',
    point_amount       INT            DEFAULT 0                 NOT NULL COMMENT 'Point amount for compensation result',
    weight             INT                                      NOT NULL COMMENT 'Draw weight',
    remaining_stock    INT                                      NULL COMMENT 'Null means unlimited stock',
    status             VARCHAR(16)    DEFAULT 'ACTIVE'          NOT NULL COMMENT 'ACTIVE/INACTIVE',
    sort_order         INT            DEFAULT 0                 NOT NULL COMMENT 'Display order',
    created_at         DATETIME       DEFAULT CURRENT_TIMESTAMP NOT NULL COMMENT 'Creation time',
    updated_at         DATETIME       DEFAULT CURRENT_TIMESTAMP NOT NULL ON UPDATE CURRENT_TIMESTAMP COMMENT 'Update time',
    CONSTRAINT fk_coupon_draw_item_pool
        FOREIGN KEY (pool_id) REFERENCES coupon_draw_pool (id),
    CONSTRAINT fk_coupon_draw_item_template
        FOREIGN KEY (coupon_template_id) REFERENCES coupon_template (id)
)
    COMMENT 'Weighted coupon draw pool items' CHARSET = utf8mb4;

CREATE INDEX idx_coupon_draw_item_pool_status
    ON coupon_draw_pool_item (pool_id, status, sort_order);

CREATE TABLE IF NOT EXISTS coupon_draw_record
(
    id             BIGINT UNSIGNED AUTO_INCREMENT COMMENT 'Primary key'
        PRIMARY KEY,
    user_id        BIGINT UNSIGNED                          NOT NULL COMMENT 'Student user ID',
    pool_id        BIGINT UNSIGNED                          NOT NULL COMMENT 'Pool ID',
    pool_item_id   BIGINT UNSIGNED                          NOT NULL COMMENT 'Selected pool item ID',
    draw_date      DATE                                     NOT NULL COMMENT 'Local draw day',
    result_type    VARCHAR(32)                              NOT NULL COMMENT 'COUPON/POINT_COMPENSATION',
    user_coupon_id BIGINT UNSIGNED                          NULL COMMENT 'Issued user coupon ID',
    point_amount   INT            DEFAULT 0                 NOT NULL COMMENT 'Compensation points',
    created_at     DATETIME       DEFAULT CURRENT_TIMESTAMP NOT NULL COMMENT 'Creation time',
    updated_at     DATETIME       DEFAULT CURRENT_TIMESTAMP NOT NULL ON UPDATE CURRENT_TIMESTAMP COMMENT 'Update time',
    CONSTRAINT uk_coupon_draw_record_user_day
        UNIQUE (user_id, draw_date),
    CONSTRAINT fk_coupon_draw_record_coupon
        FOREIGN KEY (user_coupon_id) REFERENCES user_coupon (id),
    CONSTRAINT fk_coupon_draw_record_item
        FOREIGN KEY (pool_item_id) REFERENCES coupon_draw_pool_item (id),
    CONSTRAINT fk_coupon_draw_record_pool
        FOREIGN KEY (pool_id) REFERENCES coupon_draw_pool (id),
    CONSTRAINT fk_coupon_draw_record_user
        FOREIGN KEY (user_id) REFERENCES sys_user (id)
)
    COMMENT 'Daily coupon draw results' CHARSET = utf8mb4;

CREATE INDEX idx_coupon_draw_record_user_created_at
    ON coupon_draw_record (user_id, created_at);

CREATE TABLE IF NOT EXISTS point_account
(
    id         BIGINT UNSIGNED AUTO_INCREMENT COMMENT 'Primary key'
        PRIMARY KEY,
    user_id    BIGINT UNSIGNED                          NOT NULL COMMENT 'User ID',
    balance    INT            DEFAULT 0                 NOT NULL COMMENT 'Current point balance',
    created_at DATETIME       DEFAULT CURRENT_TIMESTAMP NOT NULL COMMENT 'Creation time',
    updated_at DATETIME       DEFAULT CURRENT_TIMESTAMP NOT NULL ON UPDATE CURRENT_TIMESTAMP COMMENT 'Update time',
    CONSTRAINT uk_point_account_user
        UNIQUE (user_id),
    CONSTRAINT fk_point_account_user
        FOREIGN KEY (user_id) REFERENCES sys_user (id)
)
    COMMENT 'User point balance' CHARSET = utf8mb4;

CREATE TABLE IF NOT EXISTS point_ledger
(
    id            BIGINT UNSIGNED AUTO_INCREMENT COMMENT 'Primary key'
        PRIMARY KEY,
    user_id       BIGINT UNSIGNED                    NOT NULL COMMENT 'User ID',
    change_amount INT                                NOT NULL COMMENT 'Signed point change',
    balance_after INT                                NOT NULL COMMENT 'Balance after this change',
    source_type   VARCHAR(32)                        NOT NULL COMMENT 'COUPON_DRAW_MISS/COUPON_EXCHANGE/etc.',
    source_id     BIGINT UNSIGNED                    NULL COMMENT 'Source record ID',
    remark        VARCHAR(255)                       NULL COMMENT 'Ledger note',
    created_at    DATETIME DEFAULT CURRENT_TIMESTAMP NOT NULL COMMENT 'Creation time',
    CONSTRAINT fk_point_ledger_user
        FOREIGN KEY (user_id) REFERENCES sys_user (id)
)
    COMMENT 'Point balance ledger' CHARSET = utf8mb4;

CREATE INDEX idx_point_ledger_user_created_at
    ON point_ledger (user_id, created_at);

CREATE TABLE IF NOT EXISTS coupon_exchange_item
(
    id                 BIGINT UNSIGNED AUTO_INCREMENT COMMENT 'Primary key'
        PRIMARY KEY,
    coupon_template_id BIGINT UNSIGNED                          NOT NULL COMMENT 'Redeemable coupon template ID',
    point_cost         INT                                      NOT NULL COMMENT 'Point cost',
    remaining_stock    INT                                      NULL COMMENT 'Null means unlimited stock',
    status             VARCHAR(16)    DEFAULT 'ACTIVE'          NOT NULL COMMENT 'ACTIVE/INACTIVE',
    sort_order         INT            DEFAULT 0                 NOT NULL COMMENT 'Display order',
    created_at         DATETIME       DEFAULT CURRENT_TIMESTAMP NOT NULL COMMENT 'Creation time',
    updated_at         DATETIME       DEFAULT CURRENT_TIMESTAMP NOT NULL ON UPDATE CURRENT_TIMESTAMP COMMENT 'Update time',
    CONSTRAINT fk_coupon_exchange_template
        FOREIGN KEY (coupon_template_id) REFERENCES coupon_template (id)
)
    COMMENT 'Coupon point exchange shelf' CHARSET = utf8mb4;

CREATE INDEX idx_coupon_exchange_item_status
    ON coupon_exchange_item (status, sort_order);

INSERT INTO coupon_template
    (id, template_name, discount_type, threshold_amount, discount_amount, scope_type, valid_days, status)
VALUES
    (1001, 'Daily luck 3', 'AMOUNT', 12.00, 3.00, 'ALL', 7, 'ACTIVE'),
    (1002, 'Daily luck 5', 'AMOUNT', 20.00, 5.00, 'ALL', 7, 'ACTIVE'),
    (1003, 'Weekend treat 8', 'AMOUNT', 30.00, 8.00, 'ALL', 7, 'ACTIVE')
ON DUPLICATE KEY UPDATE
    template_name = VALUES(template_name),
    discount_type = VALUES(discount_type),
    threshold_amount = VALUES(threshold_amount),
    discount_amount = VALUES(discount_amount),
    scope_type = VALUES(scope_type),
    valid_days = VALUES(valid_days),
    status = VALUES(status);

INSERT INTO coupon_draw_pool (id, pool_name, status)
VALUES (2001, 'Daily coupon draw', 'ACTIVE')
ON DUPLICATE KEY UPDATE
    status = VALUES(status);

INSERT INTO coupon_draw_pool_item
    (id, pool_id, result_type, coupon_template_id, point_amount, weight, remaining_stock, status, sort_order)
VALUES
    (2101, 2001, 'COUPON', 1001, 0, 45, NULL, 'ACTIVE', 1),
    (2102, 2001, 'COUPON', 1002, 0, 20, NULL, 'ACTIVE', 2),
    (2103, 2001, 'COUPON', 1003, 0, 5, NULL, 'ACTIVE', 3),
    (2104, 2001, 'POINT_COMPENSATION', NULL, 20, 30, NULL, 'ACTIVE', 4)
ON DUPLICATE KEY UPDATE
    weight = VALUES(weight),
    point_amount = VALUES(point_amount),
    remaining_stock = VALUES(remaining_stock),
    status = VALUES(status),
    sort_order = VALUES(sort_order);

INSERT INTO coupon_exchange_item
    (id, coupon_template_id, point_cost, remaining_stock, status, sort_order)
VALUES
    (3001, 1001, 60, NULL, 'ACTIVE', 1),
    (3002, 1002, 100, NULL, 'ACTIVE', 2),
    (3003, 1003, 160, NULL, 'ACTIVE', 3)
ON DUPLICATE KEY UPDATE
    point_cost = VALUES(point_cost),
    remaining_stock = VALUES(remaining_stock),
    status = VALUES(status),
    sort_order = VALUES(sort_order);
