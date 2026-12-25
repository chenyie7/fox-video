package com.chenyie7.fox.service.auth.service;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mockStatic;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.MockedStatic;
import org.springframework.security.crypto.bcrypt.BCrypt;

class PasswordVerificationTest {

    private static final String RAW_PASSWORD = "password123";

    @Test
    void shouldReturnTrueWhenRawPasswordMatchesStoredHash() {
        String storedHash = BCrypt.hashpw(RAW_PASSWORD, BCrypt.gensalt());

        boolean matched = PasswordVerification.matches(RAW_PASSWORD, storedHash);

        assertTrue(matched);
    }

    @Test
    void shouldReturnFalseWhenRawPasswordDoesNotMatchStoredHash() {
        String storedHash = BCrypt.hashpw(RAW_PASSWORD, BCrypt.gensalt());

        boolean matched = PasswordVerification.matches("wrongpass", storedHash);

        assertFalse(matched);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "   "})
    void shouldReturnFalseAndStillRunBcryptWhenStoredHashMissing(String storedHash) {
        try (MockedStatic<BCrypt> bcrypt = mockStatic(BCrypt.class)) {
            bcrypt.when(() -> BCrypt.checkpw(eq(RAW_PASSWORD), anyString())).thenReturn(true);

            boolean matched = PasswordVerification.matches(RAW_PASSWORD, storedHash);

            assertFalse(matched, "存储哈希缺失时不能校验通过");
            bcrypt.verify(() -> BCrypt.checkpw(eq(RAW_PASSWORD),
                    argThat(hash -> hash != null && !hash.isBlank())));
        }
    }
}
