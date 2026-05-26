CREATE TABLE IF NOT EXISTS merchant_settlement_account
(
    id                   BIGINT UNSIGNED AUTO_INCREMENT COMMENT 'Primary key'
        PRIMARY KEY,
    merchant_id          BIGINT UNSIGNED                           NOT NULL COMMENT 'Merchant ID',
    available_balance    DECIMAL(10, 2) DEFAULT 0.00              NOT NULL COMMENT 'Available settlement balance',
    total_settled_amount DECIMAL(10, 2) DEFAULT 0.00              NOT NULL COMMENT 'Lifetime settled order amount',
    created_at           DATETIME       DEFAULT CURRENT_TIMESTAMP NOT NULL COMMENT 'Creation time',
    updated_at           DATETIME       DEFAULT CURRENT_TIMESTAMP NOT NULL ON UPDATE CURRENT_TIMESTAMP COMMENT 'Update time',
    CONSTRAINT uk_merchant_settlement_account_merchant
        UNIQUE (merchant_id),
    CONSTRAINT fk_merchant_settlement_account_merchant
        FOREIGN KEY (merchant_id) REFERENCES merchant (id)
)
    COMMENT 'Merchant settlement balance account' CHARSET = utf8mb4;

CREATE TABLE IF NOT EXISTS merchant_settlement_ledger
(
    id              BIGINT UNSIGNED AUTO_INCREMENT COMMENT 'Primary key'
        PRIMARY KEY,
    merchant_id     BIGINT UNSIGNED                           NOT NULL COMMENT 'Merchant ID',
    order_id        BIGINT UNSIGNED                           NOT NULL COMMENT 'Source meal order ID',
    settlement_type VARCHAR(32)    DEFAULT 'ORDER_COMPLETED'  NOT NULL COMMENT 'ORDER_COMPLETED',
    amount          DECIMAL(10, 2)                            NOT NULL COMMENT 'Settlement amount',
    balance_after   DECIMAL(10, 2)                            NOT NULL COMMENT 'Merchant balance after settlement',
    settled_at      DATETIME                                  NOT NULL COMMENT 'Settlement time',
    created_at      DATETIME       DEFAULT CURRENT_TIMESTAMP  NOT NULL COMMENT 'Creation time',
    CONSTRAINT uk_merchant_settlement_ledger_order
        UNIQUE (order_id),
    CONSTRAINT fk_merchant_settlement_ledger_merchant
        FOREIGN KEY (merchant_id) REFERENCES merchant (id),
    CONSTRAINT fk_merchant_settlement_ledger_order
        FOREIGN KEY (order_id) REFERENCES meal_order (id)
)
    COMMENT 'Merchant settlement ledger' CHARSET = utf8mb4;

CREATE INDEX idx_merchant_settlement_ledger_merchant_time
    ON merchant_settlement_ledger (merchant_id, settled_at);
