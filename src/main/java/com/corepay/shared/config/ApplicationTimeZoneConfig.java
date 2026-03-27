package com.corepay.shared.config;

import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

import java.time.ZoneId;
import java.util.TimeZone;

@Configuration
public class ApplicationTimeZoneConfig {

    private final String appTimeZone;

    public ApplicationTimeZoneConfig(@Value("${app.timezone:Asia/Ho_Chi_Minh}") String appTimeZone) {
        this.appTimeZone = appTimeZone;
    }

    @PostConstruct
    public void init() {
        TimeZone.setDefault(TimeZone.getTimeZone(ZoneId.of(appTimeZone)));
    }
}
