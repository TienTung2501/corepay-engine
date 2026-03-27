package com.corepay.modules.notification.application.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class NotificationService {
    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    public void sendPaymentSuccessNotification(String eventPayload) {
        // Mô phỏng việc gửi Email hoặc Push Notification (bất đồng bộ)
        log.info(">>>>> [EMAIL SENDER] Đang gửi Email biên lai thanh toán cho user. Payload: {} <<<<<", eventPayload);
        // Thread.sleep or actual logic here
    }
}