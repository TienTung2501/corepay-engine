package com.corepay.modules.payment.presentation.controller;

import com.corepay.modules.payment.application.dto.request.PayBillRequest;
import com.corepay.modules.payment.application.service.PaymentService;
import com.corepay.modules.payment.domain.entity.PaymentOrder;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping("/pay-bill")
    @com.corepay.shared.annotation.Idempotent(keyArg = "billCode", timeout = 30)
    public ResponseEntity<PaymentOrder> payBill(@Valid @RequestBody PayBillRequest request) {
        String currentUserId = SecurityContextHolder.getContext().getAuthentication().getName();

        PaymentOrder order = paymentService.payBill(
            currentUserId,
            request.getWalletId(), 
            request.getProvider(), 
            request.getBillCode(), 
            request.getAmount()
        );
        return ResponseEntity.ok(order);
    }
}