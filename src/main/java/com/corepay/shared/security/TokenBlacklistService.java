package com.corepay.shared.security;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import java.time.Duration;

@Service
public class TokenBlacklistService {

    private final StringRedisTemplate redisTemplate;
    private static final String BLACKLIST_PREFIX = "jwt:blacklist:";

    public TokenBlacklistService(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    public void addToBlacklist(String token, long expirationTime) {
        // Tính toán xem token này còn sống được bao nhiêu mili-giây nữa
        long ttlMillis = expirationTime - System.currentTimeMillis();
        
        if (ttlMillis > 0) {
            // Đẩy vào Redis. Hết hạn tự động bay màu, không cần Cronjob dọn dẹp (OOM Protection)
            redisTemplate.opsForValue().set(
                    BLACKLIST_PREFIX + token, 
                    "blacklisted", 
                    Duration.ofMillis(ttlMillis)
            );
        }
    }

    public boolean isBlacklisted(String token) {
        // Check siêu tốc độ O(1)
        return Boolean.TRUE.equals(redisTemplate.hasKey(BLACKLIST_PREFIX + token));
    }
}