package com.corepay.modules.wallet.infrastructure.persistence.adapter;

import com.corepay.modules.wallet.domain.entity.TransactionHistory;
import com.corepay.modules.wallet.domain.port.TransactionHistoryRepository;
import com.corepay.modules.wallet.infrastructure.persistence.entity.TransactionHistoryJpaEntity;
import com.corepay.modules.wallet.infrastructure.persistence.repository.SpringDataTransactionHistoryRepository;
import org.springframework.stereotype.Repository;

@Repository
public class TransactionHistoryPersistenceAdapter implements TransactionHistoryRepository {

    private final SpringDataTransactionHistoryRepository repository;

    public TransactionHistoryPersistenceAdapter(SpringDataTransactionHistoryRepository repository) {
        this.repository = repository;
    }

    @Override
    public void save(TransactionHistory transactionHistory) {
        TransactionHistoryJpaEntity entity = new TransactionHistoryJpaEntity();
        entity.setId(transactionHistory.getId());
        entity.setSourceWalletId(transactionHistory.getSourceWalletId());
        entity.setTargetWalletId(transactionHistory.getTargetWalletId());
        entity.setAmount(transactionHistory.getAmount());
        entity.setTransactionType(transactionHistory.getTransactionType());
        entity.setStatus(transactionHistory.getStatus());
        entity.setReferenceKey(transactionHistory.getReferenceKey());
        entity.setCreatedAt(transactionHistory.getCreatedAt());
        repository.save(entity);
    }
}
