CREATE TABLE IF NOT EXISTS loyalty_processed_events (
    payment_id VARCHAR(36) PRIMARY KEY,
    user_id VARCHAR(36) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_loyalty_processed_events_user
    ON loyalty_processed_events(user_id);
