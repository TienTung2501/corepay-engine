CREATE UNIQUE INDEX IF NOT EXISTS uq_payment_orders_success_bill_code
    ON payment_orders (bill_code)
    WHERE status = 'SUCCESS';
