package com.corepay.modules.wallet.domain.port;

import com.corepay.modules.wallet.domain.entity.TransactionHistory;

public interface TransactionHistoryRepository {
    void save(TransactionHistory transactionHistory);
}
