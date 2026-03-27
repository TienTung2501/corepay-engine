package com.corepay.modules.wallet.application.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public class TransferRequest {
    @NotBlank(message = "Source wallet ID is required")
    private String fromId;

    @NotBlank(message = "Destination wallet ID is required")
    private String toId;

    @NotNull(message = "Amount is required")
    @DecimalMin(value = "1.0", message = "Transfer amount must be at least 1")
    private BigDecimal amount;

    @NotBlank(message = "Transaction PIN is required")
    @Size(min = 6, max = 6, message = "PIN must be exactly 6 digits")
    private String pinCode;

    public String getFromId() { return fromId; }
    public void setFromId(String fromId) { this.fromId = fromId; }
    public String getToId() { return toId; }
    public void setToId(String toId) { this.toId = toId; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public String getPinCode() { return pinCode; }
    public void setPinCode(String pinCode) { this.pinCode = pinCode; }
}
