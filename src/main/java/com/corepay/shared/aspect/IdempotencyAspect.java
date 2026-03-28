package com.corepay.shared.aspect;

import com.corepay.shared.annotation.Idempotent;
import com.corepay.shared.exception.BaseException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.type.TypeFactory;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.beans.BeanWrapper;
import org.springframework.beans.BeanWrapperImpl;
import org.springframework.beans.BeanUtils;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.time.Duration;

@Aspect
@Component
public class IdempotencyAspect {

    private static final Logger log = LoggerFactory.getLogger(IdempotencyAspect.class);
    private static final String PROCESSING_VALUE = "processing";
    private static final String RESULT_PREFIX = "result:";

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    public IdempotencyAspect(StringRedisTemplate redisTemplate, ObjectMapper objectMapper) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
    }

    @Around("@annotation(idempotentAnnotation)")
    public Object processToken(ProceedingJoinPoint joinPoint, Idempotent idempotentAnnotation) throws Throwable {
        String keyName = idempotentAnnotation.keyArg();
        long timeout = idempotentAnnotation.timeout();
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();

        String idempotencyKey = extractKey(joinPoint, keyName);
        if (!StringUtils.hasText(idempotencyKey)) {
            // If no idempotency key is resolved, allow request to proceed.
            return joinPoint.proceed();
        }

        String requesterScope = resolveRequesterScope();
        String actionScope = signature.getDeclaringType().getSimpleName() + "." + signature.getMethod().getName();
        String fullRedisKey = "idempotency:" + requesterScope + ":" + actionScope + ":" + idempotencyKey;
        Duration ttl = Duration.ofSeconds(timeout);

        // SETNX: only set when key does not exist.
        Boolean isFirstRequest = redisTemplate.opsForValue().setIfAbsent(fullRedisKey, PROCESSING_VALUE, ttl);

        if (Boolean.FALSE.equals(isFirstRequest)) {
            String existingValue = redisTemplate.opsForValue().get(fullRedisKey);
            if (StringUtils.hasText(existingValue) && existingValue.startsWith(RESULT_PREFIX)) {
                String cachedJson = existingValue.substring(RESULT_PREFIX.length());
                return deserializeCachedResult(signature, cachedJson);
            }

            log.warn("Duplicated request detected for key: {}", idempotencyKey);
            throw new BaseException("Yeu cau cua ban dang duoc xu ly, xin dung thao tac qua nhanh.", HttpStatus.TOO_MANY_REQUESTS, "DUPLICATE_REQUEST");
        }

        try {
            Object result = joinPoint.proceed();
            cacheSuccessfulResult(fullRedisKey, ttl, signature, result);
            return result;
        } catch (Throwable e) {
            if (shouldReleaseKeyOnFailure(e)) {
                redisTemplate.delete(fullRedisKey);
            }
            throw e;
        }
    }

    private void cacheSuccessfulResult(String redisKey,
                                       Duration ttl,
                                       MethodSignature signature,
                                       Object result) {
        try {
            CachedResult cachedResult = buildCachedResult(signature, result);
            String json = objectMapper.writeValueAsString(cachedResult);
            redisTemplate.opsForValue().set(redisKey, RESULT_PREFIX + json, ttl);
        } catch (JsonProcessingException jsonException) {
            log.error("Failed to cache idempotent response for key {}", redisKey, jsonException);
            // Fall back to transient lock only to avoid stale 'processing' value.
            redisTemplate.delete(redisKey);
        }
    }

    private CachedResult buildCachedResult(MethodSignature signature, Object result) {
        if (result instanceof ResponseEntity<?> responseEntity) {
            return new CachedResult(
                    "responseEntity",
                    responseEntity.getStatusCode().value(),
                    objectMapper.valueToTree(responseEntity.getBody())
            );
        }

        return new CachedResult("object", null, objectMapper.valueToTree(result));
    }

    private Object deserializeCachedResult(MethodSignature signature, String cachedJson) throws JsonProcessingException {
        CachedResult cachedResult = objectMapper.readValue(cachedJson, CachedResult.class);

        if ("responseEntity".equals(cachedResult.kind())) {
            TypeFactory typeFactory = objectMapper.getTypeFactory();
            Type responseType = signature.getMethod().getGenericReturnType();

            if (responseType instanceof ParameterizedType parameterizedType
                    && parameterizedType.getActualTypeArguments().length == 1) {
                Type bodyType = parameterizedType.getActualTypeArguments()[0];
                Object body = convertPayload(cachedResult.payload(), typeFactory.constructType(bodyType));
                return ResponseEntity.status(cachedResult.statusCode() == null ? HttpStatus.OK.value() : cachedResult.statusCode())
                        .body(body);
            }

            return ResponseEntity.status(cachedResult.statusCode() == null ? HttpStatus.OK.value() : cachedResult.statusCode())
                    .build();
        }

        return convertPayload(
                cachedResult.payload(),
                objectMapper.getTypeFactory().constructType(signature.getMethod().getGenericReturnType())
        );
    }

    private Object convertPayload(JsonNode payload, com.fasterxml.jackson.databind.JavaType targetType) {
        if (payload == null || payload.isNull()) {
            return null;
        }

        if (Void.class.equals(targetType.getRawClass()) || void.class.equals(targetType.getRawClass())) {
            return null;
        }

        return objectMapper.convertValue(payload, targetType);
    }

    private boolean shouldReleaseKeyOnFailure(Throwable exception) {
        if (exception instanceof BaseException baseException) {
            return baseException.getHttpStatus().is5xxServerError();
        }

        return !(exception instanceof IllegalArgumentException
                || exception instanceof IllegalStateException
                || exception instanceof SecurityException);
    }

    private String extractKey(ProceedingJoinPoint joinPoint, String argName) {
        if (!StringUtils.hasText(argName)) {
            return null;
        }

        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        String[] parameterNames = signature.getParameterNames();
        Object[] args = joinPoint.getArgs();

        for (int i = 0; i < parameterNames.length; i++) {
            if (parameterNames[i].equals(argName) && args[i] != null) {
                return args[i].toString();
            }
        }

        // Fallback: resolve key from request DTO property, e.g. request.billCode or requestId.
        for (Object arg : args) {
            if (arg == null || BeanUtils.isSimpleProperty(arg.getClass())) {
                continue;
            }

            try {
                BeanWrapper beanWrapper = new BeanWrapperImpl(arg);
                if (beanWrapper.isReadableProperty(argName)) {
                    Object value = beanWrapper.getPropertyValue(argName);
                    if (value != null) {
                        return value.toString();
                    }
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

    private record CachedResult(String kind, Integer statusCode, JsonNode payload) {
    }
}