package com.corepay.modules.wallet.presentation.controller;

import com.corepay.modules.wallet.application.dto.request.DepositRequest;
import com.corepay.modules.wallet.application.dto.request.TransferRequest;
import com.corepay.modules.wallet.application.service.DepositMoneyService;
import com.corepay.modules.wallet.application.service.TransferMoneyService;
import com.corepay.modules.wallet.domain.entity.Wallet;
import com.corepay.modules.wallet.domain.port.WalletRepository;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/wallets")
public class WalletController {

    private final DepositMoneyService depositService;
    private final TransferMoneyService transferService;
    private final WalletRepository walletRepository;

    public WalletController(DepositMoneyService depositService,
                            TransferMoneyService transferService,
                            WalletRepository walletRepository) {
        this.depositService = depositService;
        this.transferService = transferService;
        this.walletRepository = walletRepository;
    }

    @GetMapping("/{id}")
    public ResponseEntity<Wallet> getWallet(@PathVariable String id) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String currentUserId = authentication.getName();
        boolean isAdmin = authentication.getAuthorities().stream()
            .anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority()));

        return walletRepository.findById(id)
            .filter(wallet -> isAdmin || wallet.getUserId().equals(currentUserId))
                .map(ResponseEntity::ok)
            .orElse(ResponseEntity.status(HttpStatus.FORBIDDEN).build());
    }

    @PostMapping("/{id}/deposit")
    @com.corepay.shared.annotation.Idempotent(keyArg = "requestId", timeout = 120)
    public ResponseEntity<Void> deposit(@PathVariable String id, @Valid @RequestBody DepositRequest request) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String currentUserId = authentication.getName();
        boolean isAdmin = authentication.getAuthorities().stream()
            .anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority()));

        boolean authorized = walletRepository.findById(id)
                .map(wallet -> isAdmin || wallet.getUserId().equals(currentUserId))
                .orElse(false);
        if (!authorized) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        depositService.deposit(id, request.getAmount());
        return ResponseEntity.ok().build();
    }

    @PostMapping("/transfer")
    public ResponseEntity<Void> transfer(@Valid @RequestBody TransferRequest request) {
        // Get userId from SecurityContext (set by JwtAuthenticationFilter)
        String currentUserId = SecurityContextHolder.getContext().getAuthentication().getName();
        
        transferService.transfer(currentUserId, request.getFromId(), request.getToId(), request.getAmount(), request.getPinCode());
        return ResponseEntity.ok().build();
    }
}