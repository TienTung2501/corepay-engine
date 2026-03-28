package com.corepay.modules.account.application.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public class ChangePinRequest {

    @NotBlank(message = "Current PIN is required")
    @Pattern(regexp = "^\\d{6}$", message = "Current PIN must be exactly 6 digits")
    private String currentPinCode;

    @NotBlank(message = "New PIN is required")
    @Pattern(regexp = "^\\d{6}$", message = "New PIN must be exactly 6 digits")
    private String newPinCode;

    public String getCurrentPinCode() {
        return currentPinCode;
    }

    public void setCurrentPinCode(String currentPinCode) {
        this.currentPinCode = currentPinCode;
    }

    public String getNewPinCode() {
        return newPinCode;
    }

    public void setNewPinCode(String newPinCode) {
        this.newPinCode = newPinCode;
    }

    @Override
    public String toString() {
        return "ChangePinRequest{" +
                "currentPinCode='***'" +
                ", newPinCode='***'" +
                '}';
    }
}
