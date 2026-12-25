package com.codedna.backend.auth;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.nio.charset.StandardCharsets;

/**
 * Enforces minimum character length and BCrypt's strict 72-byte UTF-8 limit.
 * Prevents multi-byte characters (such as emojis) from exceeding 72 bytes
 * and being silently truncated by BCrypt.
 */
public class BcryptPasswordValidator implements ConstraintValidator<ValidBcryptPassword, String> {

    private int minChars;
    private int maxBytes;

    @Override
    public void initialize(ValidBcryptPassword constraintAnnotation) {
        this.minChars = constraintAnnotation.minChars();
        this.maxBytes = constraintAnnotation.maxBytes();
    }

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        if (value == null || value.isBlank()) {
            return false;
        }
        if (value.length() < minChars) {
            return false;
        }
        int utf8ByteLength = value.getBytes(StandardCharsets.UTF_8).length;
        return utf8ByteLength <= maxBytes;
    }
}

