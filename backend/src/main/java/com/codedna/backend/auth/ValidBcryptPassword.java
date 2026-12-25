package com.codedna.backend.auth;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Validates that a password meets minimum length and does NOT exceed
 * BCrypt's 72-byte UTF-8 input limit (not merely 72 characters).
 */
@Documented
@Constraint(validatedBy = BcryptPasswordValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidBcryptPassword {

    String message() default "Password must be at least 8 characters and at most 72 UTF-8 bytes.";

    int minChars() default 8;

    int maxBytes() default 72;

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}

