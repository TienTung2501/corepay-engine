package com.corepay.shared.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Annotation dung de chan cac request trung lap (vi du: cao nut chuyen tien)
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface Idempotent {
    /**
     * Ten tham so tren request se dung lam idempotency key
     */
    String keyArg() default "reference";

    /**
     * Thoi gian khoa key (tinh bang giay)
     */
    long timeout() default 10;
}