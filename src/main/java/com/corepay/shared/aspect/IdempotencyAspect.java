package com.corepay.shared.aspect;

import com.corepay.shared.annotation.Idempotent;
import com.corepay.shared.exception.BaseException;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Method;
import java.time.Duration;

@Aspect
@Component
public class IdempotencyAspect {

    private static final Logger log = LoggerFactory.getLogger(IdempotencyAspect.class);
    private final StringRedisTemplate redisTemplate;

    public IdempotencyAspect(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @Around("@annotation(idempotentAnnotation)")
    public Object processToken(ProceedingJoinPoint joinPoint, Idempotent idempotentAnnotation) throws Throwable {
        String keyName = idempotentAnnotation.keyArg();
        long timeout = idempotentAnnotation.timeout();

        String idempotencyKey = extractKey(joinPoint, keyName);
        if (!StringUtils.hasText(idempotencyKey)) {
            // If no idempotency key is resolved, allow request to proceed.
            return joinPoint.proceed();
        }

        String fullRedisKey = "idempotency:" + resolveRequesterScope() + ":" + idempotencyKey;

        // SETNX: only set when key does not exist.
        Boolean isFirstRequest = redisTemplate.opsForValue().setIfAbsent(fullRedisKey, "processing", Duration.ofSeconds(timeout));

        if (Boolean.FALSE.equals(isFirstRequest)) {
            log.warn("Duplicated request detected for key: {}", idempotencyKey);
            throw new BaseException("Yeu cau cua ban dang duoc xu ly, xin dung thao tac qua nhanh.", HttpStatus.TOO_MANY_REQUESTS, "DUPLICATE_REQUEST");
        }

        try {
            return joinPoint.proceed();
        } catch (Exception e) {
            if (shouldReleaseKeyOnFailure(e)) {
                redisTemplate.delete(fullRedisKey);
            }
            throw e;
        }
    }

    private boolean shouldReleaseKeyOnFailure(Exception exception) {
        if (exception instanceof BaseException baseException) {
            return baseException.getHttpStatus().is5xxServerError();
        }

        return !(exception instanceof IllegalArgumentException
                || exception instanceof IllegalStateException
                || exception instanceof SecurityException);
    }

    private String extractKey(ProceedingJoinPoint joinPoint, String argName) {
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        String[] parameterNames = signature.getParameterNames();
        Object[] args = joinPoint.getArgs();

        for (int i = 0; i < parameterNames.length; i++) {
            if (parameterNames[i].equals(argName) && args[i] != null) {
                return args[i].toString();
            }
        }

        // Fallback: resolve key from request DTO getter, e.g. getBillCode().
        String getterName = "get" + Character.toUpperCase(argName.charAt(0)) + argName.substring(1);
        for (Object arg : args) {
            if (arg == null) {
                continue;
            }
            try {
                Method getter = arg.getClass().getMethod(getterName);
                Object value = getter.invoke(arg);
                if (value != null) {
                    return value.toString();
                }
            } catch (Exception ignored) {
                // Ignore and try next arg.
            }
        }

        return null;
    }

    private String resolveRequesterScope() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.isAuthenticated() && StringUtils.hasText(authentication.getName())) {
            return authentication.getName();
        }
        return "anonymous";
    }
}