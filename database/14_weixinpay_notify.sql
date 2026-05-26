-- 14_weixinpay_notify.sql
-- Add transaction_no column for WeChat payment notifications.
-- Replace single-column order_id unique index with composite (order_id, transaction_no)
-- so both order-completed and wechat-notify settlements can coexist.

ALTER TABLE merchant_settlement_ledger
    DROP FOREIGN KEY fk_merchant_settlement_ledger_order,
    DROP INDEX uk_merchant_settlement_ledger_order,
    ADD COLUMN transaction_no VARCHAR(64) NULL AFTER order_id,
    ADD UNIQUE INDEX uk_merchant_settlement_ledger_order_txn (order_id, transaction_no);
