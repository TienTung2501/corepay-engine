-- Bảng lưu trữ Lệnh thanh toán hóa đơn
CREATE TABLE payment_orders (
    id VARCHAR(36) PRIMARY KEY,
    wallet_id VARCHAR(36) NOT NULL,
    provider VARCHAR(50) NOT NULL,         -- Ví dụ: EVN (Điện lực), VIETTEL
    bill_code VARCHAR(100) NOT NULL,       -- Mã hóa đơn khách hàng nhập
    amount DECIMAL(19, 4) NOT NULL,
    status VARCHAR(20) NOT NULL,           -- INIT, PROCESSING, SUCCESS, FAILED
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Bảng Outbox để lưu event bắn lên Kafka một cách an toàn
CREATE TABLE outbox_events (
    id VARCHAR(36) PRIMARY KEY,
    aggregate_type VARCHAR(50) NOT NULL,   -- Ví dụ: PAYMENT_ORDER
    aggregate_id VARCHAR(36) NOT NULL,     -- ID của payment order
    event_type VARCHAR(50) NOT NULL,       -- Ví dụ: PaymentCompletedEvent
    payload TEXT NOT NULL,                 -- Nội dung event dạng JSON
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING', -- PENDING, PUBLISHED
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX idx_outbox_status ON outbox_events(status);