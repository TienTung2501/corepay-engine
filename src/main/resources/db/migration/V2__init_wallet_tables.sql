-- Bảng lưu trữ Ví
CREATE TABLE wallets (
    id VARCHAR(36) PRIMARY KEY,       -- Dùng UUID
    user_id VARCHAR(36) NOT NULL,     -- ID của chủ ví
    balance DECIMAL(19, 4) NOT NULL DEFAULT 0.0000, -- Lưu số thập phân chuẩn xác cho tiền tệ
    currency VARCHAR(10) NOT NULL DEFAULT 'VND',
    version BIGINT DEFAULT 0,         -- Dùng cho Optimistic Locking sau này nếu cần
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    
    -- RÀNG BUỘC THÉP: Số dư không bao giờ được phép nhỏ hơn 0
    CONSTRAINT chk_wallet_balance_positive CHECK (balance >= 0)
);

-- Seed system wallet used to hold funds during bill payment processing
INSERT INTO wallets (id, user_id, balance, currency, version, created_at, updated_at)
VALUES ('SYSTEM_WALLET', 'SYSTEM_ADMIN', 0.0000, 'VND', 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

CREATE INDEX idx_wallets_user_id ON wallets(user_id);

-- Bảng lưu trữ Lịch sử giao dịch (Sổ cái)
CREATE TABLE transaction_history (
    id VARCHAR(36) PRIMARY KEY,
    source_wallet_id VARCHAR(36),     -- Null nếu là nạp tiền
    target_wallet_id VARCHAR(36),     -- Null nếu là rút tiền
    amount DECIMAL(19, 4) NOT NULL,
    transaction_type VARCHAR(20) NOT NULL, -- DEPOSIT, WITHDRAW, TRANSFER
    status VARCHAR(20) NOT NULL,           -- PENDING, SUCCESS, FAILED
    reference_key VARCHAR(100) UNIQUE,     -- Mã tham chiếu chống trùng lặp (Idempotency)
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_transactions_source ON transaction_history(source_wallet_id);
CREATE INDEX idx_transactions_target ON transaction_history(target_wallet_id);