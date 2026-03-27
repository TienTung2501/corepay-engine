package com.corepay.modules.wallet.domain.exception;

import com.corepay.shared.exception.BaseException; // (Gia dinh ban da co class nay o shared)

public class InsufficientBalanceException extends RuntimeException {
    public InsufficientBalanceException(String message) {
        super(message);
    }
}