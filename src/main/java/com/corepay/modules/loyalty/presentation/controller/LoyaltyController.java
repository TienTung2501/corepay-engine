package com.corepay.modules.loyalty.presentation.controller;

import com.corepay.modules.loyalty.domain.entity.LoyaltyAccount;
import com.corepay.modules.loyalty.domain.port.LoyaltyAccountRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/loyalty")
public class LoyaltyController {

    private final LoyaltyAccountRepository repository;

    public LoyaltyController(LoyaltyAccountRepository repository) {
        this.repository = repository;
    }

    @GetMapping("/{userId}")
    public ResponseEntity<LoyaltyAccount> getLoyaltyPoints(@PathVariable String userId) {
        return repository.findByUserId(userId)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }
}