-- 14_weixinpay_notify.sql
-- Add transaction_no column for WeChat payment notifications.
-- Replace single-column order_id unique index with composite (order_id, transaction_no)
-- so both order-completed and wechat-notify settlements can coexist.
-- transaction_no uses '' (empty string) as sentinel instead of NULL so the
-- composite UNIQUE index actually enforces uniqueness (MySQL treats NULL as
-- distinct in unique indexes).
-- The FK on order_id is intentionally not recreated: WeChat payment rows use
-- order_id=0 which has no corresponding meal_order row.

ALTER TABLE merchant_settlement_ledger
    DROP FOREIGN KEY fk_merchant_settlement_ledger_order,
    DROP INDEX uk_merchant_settlement_ledger_order,
    ADD COLUMN transaction_no VARCHAR(64) NOT NULL DEFAULT '' AFTER order_id,
    ADD UNIQUE INDEX uk_merchant_settlement_ledger_order_txn (order_id, transaction_no);
