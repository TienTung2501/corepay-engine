package com.corepay.modules.payment.domain.port;

public interface BillingClientPort {
    boolean payBill(String provider, String billCode);
}