USE eatnow;

CREATE TABLE IF NOT EXISTS user_coupon
(
    id                       BIGINT UNSIGNED AUTO_INCREMENT COMMENT 'Primary key'
        PRIMARY KEY,
    user_id                  BIGINT UNSIGNED                       NOT NULL COMMENT 'Student user ID',
    template_id              BIGINT UNSIGNED                       NULL COMMENT 'Reserved coupon template ID',
    coupon_name              VARCHAR(128)                          NOT NULL COMMENT 'Coupon display name',
    discount_type            VARCHAR(16)                           NOT NULL COMMENT 'AMOUNT/PERCENT',
    threshold_amount         DECIMAL(10, 2) DEFAULT 0.00           NOT NULL COMMENT 'Minimum order amount',
    discount_amount          DECIMAL(10, 2)                        NULL COMMENT 'Fixed discount amount',
    discount_rate            DECIMAL(5, 2)                         NULL COMMENT 'Percent discount rate',
    scope_type               VARCHAR(16)    DEFAULT 'ALL'          NOT NULL COMMENT 'ALL/MERCHANT/DISH',
    scope_merchant_id        BIGINT UNSIGNED                       NULL COMMENT 'Merchant scope ID',
    scope_dish_id            BIGINT UNSIGNED                       NULL COMMENT 'Dish scope ID',
    status                   VARCHAR(16)    DEFAULT 'UNUSED'       NOT NULL COMMENT 'UNUSED/USED/EXPIRED',
    source_type              VARCHAR(32)    DEFAULT 'LOTTERY'      NOT NULL COMMENT 'LOTTERY/ACTIVITY/MANUAL',
    source_lottery_record_id BIGINT UNSIGNED                       NULL COMMENT 'Source lottery record ID',
    order_id                 BIGINT UNSIGNED                       NULL COMMENT 'Used order ID',
    received_at              DATETIME       DEFAULT CURRENT_TIMESTAMP NOT NULL COMMENT 'Receive time',
    expire_at                DATETIME                              NULL COMMENT 'Expire time',
    used_at                  DATETIME                              NULL COMMENT 'Use time',
    created_at               DATETIME       DEFAULT CURRENT_TIMESTAMP NOT NULL COMMENT 'Creation time',
    updated_at               DATETIME       DEFAULT CURRENT_TIMESTAMP NOT NULL ON UPDATE CURRENT_TIMESTAMP COMMENT 'Update time',
    CONSTRAINT uk_user_coupon_lottery_record
        UNIQUE (user_id, source_type, source_lottery_record_id),
    CONSTRAINT fk_user_coupon_dish
        FOREIGN KEY (scope_dish_id) REFERENCES dish (id),
    CONSTRAINT fk_user_coupon_lottery_record
        FOREIGN KEY (source_lottery_record_id) REFERENCES lottery_record (id),
    CONSTRAINT fk_user_coupon_merchant
        FOREIGN KEY (scope_merchant_id) REFERENCES merchant (id),
    CONSTRAINT fk_user_coupon_user
        FOREIGN KEY (user_id) REFERENCES sys_user (id)
)
    COMMENT 'User coupons claimed from lottery and platform activities' CHARSET = utf8mb4;

CREATE INDEX idx_user_coupon_user_status
    ON user_coupon (user_id, status, expire_at);

CREATE TABLE IF NOT EXISTS meal_order
(
    id                       BIGINT UNSIGNED AUTO_INCREMENT COMMENT 'Primary key'
        PRIMARY KEY,
    order_no                 VARCHAR(64)                           NOT NULL COMMENT 'Order number',
    user_id                  BIGINT UNSIGNED                       NOT NULL COMMENT 'Student user ID',
    merchant_id              BIGINT UNSIGNED                       NOT NULL COMMENT 'Merchant ID',
    dish_id                  BIGINT UNSIGNED                       NOT NULL COMMENT 'Dish ID',
    source_lottery_record_id BIGINT UNSIGNED                       NULL COMMENT 'Source lottery record ID',
    user_coupon_id           BIGINT UNSIGNED                       NULL COMMENT 'Used coupon ID',
    dish_name                VARCHAR(128)                          NOT NULL COMMENT 'Dish name snapshot',
    merchant_name            VARCHAR(128)                          NOT NULL COMMENT 'Merchant name snapshot',
    canteen_name             VARCHAR(128)                          NOT NULL COMMENT 'Canteen name snapshot',
    unit_price               DECIMAL(10, 2)                        NOT NULL COMMENT 'Unit price snapshot',
    quantity                 INT            DEFAULT 1              NOT NULL COMMENT 'Quantity',
    original_amount          DECIMAL(10, 2)                        NOT NULL COMMENT 'Original amount',
    discount_amount          DECIMAL(10, 2) DEFAULT 0.00           NOT NULL COMMENT 'Discount amount',
    pay_amount               DECIMAL(10, 2)                        NOT NULL COMMENT 'Payable amount',
    remark                   VARCHAR(255)                          NULL COMMENT 'Student remark',
    order_status             VARCHAR(32)    DEFAULT 'WAITING_PAY'  NOT NULL COMMENT 'WAITING_PAY/PREPARING/COMPLETED/CANCELLED',
    pay_status               VARCHAR(16)    DEFAULT 'UNPAID'       NOT NULL COMMENT 'UNPAID/PAID',
    pay_method               VARCHAR(16)                           NULL COMMENT 'MOCK',
    take_no                  VARCHAR(32)                           NULL COMMENT 'Pickup code',
    paid_at                  DATETIME                              NULL COMMENT 'Pay time',
    completed_at             DATETIME                              NULL COMMENT 'Complete time',
    created_at               DATETIME       DEFAULT CURRENT_TIMESTAMP NOT NULL COMMENT 'Creation time',
    updated_at               DATETIME       DEFAULT CURRENT_TIMESTAMP NOT NULL ON UPDATE CURRENT_TIMESTAMP COMMENT 'Update time',
    CONSTRAINT uk_meal_order_no
        UNIQUE (order_no),
    CONSTRAINT fk_meal_order_coupon
        FOREIGN KEY (user_coupon_id) REFERENCES user_coupon (id),
    CONSTRAINT fk_meal_order_dish
        FOREIGN KEY (dish_id) REFERENCES dish (id),
    CONSTRAINT fk_meal_order_lottery_record
        FOREIGN KEY (source_lottery_record_id) REFERENCES lottery_record (id),
    CONSTRAINT fk_meal_order_merchant
        FOREIGN KEY (merchant_id) REFERENCES merchant (id),
    CONSTRAINT fk_meal_order_user
        FOREIGN KEY (user_id) REFERENCES sys_user (id)
)
    COMMENT 'Student meal orders with mock payment support' CHARSET = utf8mb4;

CREATE INDEX idx_meal_order_merchant_status
    ON meal_order (merchant_id, order_status, created_at);

CREATE INDEX idx_meal_order_user_created_at
    ON meal_order (user_id, created_at);
