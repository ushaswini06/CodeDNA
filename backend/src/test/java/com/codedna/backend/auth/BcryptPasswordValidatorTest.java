package com.codedna.backend.auth;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class BcryptPasswordValidatorTest {

    private record Holder(@ValidBcryptPassword String password) {
    }

    private Validator validator;

    @BeforeEach
    void setUp() {
        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    @Test
    void acceptsValidStandardPassword() {
        Set<ConstraintViolation<Holder>> violations = validator.validate(new Holder("StrongPass123!"));
        assertThat(violations).isEmpty();
    }

    @Test
    void acceptsExact72Utf8ByteAsciiPassword() {
        String exactly72 = "a".repeat(72);
        assertThat(exactly72.getBytes(StandardCharsets.UTF_8)).hasSize(72);
        assertThat(validator.validate(new Holder(exactly72))).isEmpty();
    }

    @Test
    void rejects73Utf8ByteAsciiPassword() {
        String tooLong = "a".repeat(73);
        assertThat(tooLong.getBytes(StandardCharsets.UTF_8)).hasSize(73);
        assertThat(validator.validate(new Holder(tooLong))).isNotEmpty();
    }

    @Test
    void rejectsMultiByteEmojiPasswordUnder72CharsButOver72Utf8Bytes() {
        // 20 rocket emojis = 20 code points (40 UTF-16 chars) but 80 UTF-8 bytes!
        String emojis = "\uD83D\uDE80".repeat(20);
        assertThat(emojis.length()).isLessThan(72);
        assertThat(emojis.getBytes(StandardCharsets.UTF_8).length).isGreaterThan(72);

        assertThat(validator.validate(new Holder(emojis))).isNotEmpty();
    }

    @Test
    void acceptsMultiBytePasswordExactly72Utf8Bytes() {
        // 18 rocket emojis = 18 * 4 = 72 UTF-8 bytes.
        String emojis = "\uD83D\uDE80".repeat(18);
        assertThat(emojis.getBytes(StandardCharsets.UTF_8)).hasSize(72);
        assertThat(validator.validate(new Holder(emojis))).isEmpty();
    }

    @Test
    void rejectsNullBlankAndShortPasswords() {
        assertThat(validator.validate(new Holder(null))).isNotEmpty();
        assertThat(validator.validate(new Holder("        "))).isNotEmpty();
        assertThat(validator.validate(new Holder("short1"))).isNotEmpty();
    }
}

