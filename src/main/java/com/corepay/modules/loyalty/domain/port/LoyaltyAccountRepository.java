package com.corepay.modules.loyalty.domain.port;

import com.corepay.modules.loyalty.domain.entity.LoyaltyAccount;
import java.util.Optional;

public interface LoyaltyAccountRepository {
    LoyaltyAccount save(LoyaltyAccount account);
    Optional<LoyaltyAccount> findByUserId(String userId);
    Optional<LoyaltyAccount> findByUserIdForUpdate(String userId);
}