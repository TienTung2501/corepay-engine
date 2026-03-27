CREATE INDEX IF NOT EXISTS idx_payment_orders_status_created_at
    ON payment_orders(status, created_at);
