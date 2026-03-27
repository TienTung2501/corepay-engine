package com.corepay.modules.wallet.application.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public class DepositRequest {
    @NotBlank(message = "Request ID is required")
    private String requestId;

    @NotNull(message = "Amount is required")
    @DecimalMin(value = "1.0", message = "Deposit amount must be at least 1")
    private BigDecimal amount;

    public String getRequestId() { return requestId; }
    public void setRequestId(String requestId) { this.requestId = requestId; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
}