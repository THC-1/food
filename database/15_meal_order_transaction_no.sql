ALTER TABLE meal_order
    ADD COLUMN transaction_no VARCHAR(64) NOT NULL DEFAULT '' AFTER pay_method;
