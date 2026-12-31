package com.chenyie7.fox.app.exception;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.chenyie7.fox.common.exception.ErrorCode;
import com.chenyie7.fox.framework.i18n.ErrorMessageResolver;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.type.filter.AssignableTypeFilter;

/**
 * 全量错误码文案覆盖校验：每个 {@link ErrorCode} 必须在 {@code i18n/messages.properties} 中配置
 * {@code error.code.<错误码>}，防止新增错误码漏配文案；同时校验文案 key 无重复、无多余。
 *
 * @author chenyie7
 * @since 2026-12-31
 */
class ErrorMessageCoverageTest {

    private static final String MESSAGES_RESOURCE = "i18n/messages.properties";

    private static final String KEY_PREFIX = ErrorMessageResolver.KEY_PREFIX;

    private static final Map<String, String> ERROR_CODES = new HashMap<>();

    private static Properties messages;

    @BeforeAll
    static void loadResources() throws Exception {
        messages = new Properties();
        try (InputStream in = ErrorMessageCoverageTest.class.getClassLoader()
                .getResourceAsStream(MESSAGES_RESOURCE)) {
            assertNotNull(in, "Missing resource: " + MESSAGES_RESOURCE);
            try (Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                messages.load(reader);
            }
        }
        for (Map.Entry<String, String> entry : scanErrorCodes().entrySet()) {
            ERROR_CODES.put(entry.getKey(), entry.getValue());
        }
    }

    @Test
    void shouldConfigureMessageForEveryErrorCode() {
        List<String> missing = new ArrayList<>();
        for (Map.Entry<String, String> entry : ERROR_CODES.entrySet()) {
            String key = KEY_PREFIX + entry.getKey();
            String message = messages.getProperty(key);
            if (message == null || message.trim().isEmpty()) {
                missing.add(entry.getValue() + " (" + key + ")");
            }
        }
        assertFalse(ERROR_CODES.isEmpty(), "No ErrorCode implementations found");
        assertTrue(missing.isEmpty(), "Missing i18n messages: " + missing);
    }

    @Test
    void shouldNotConfigureUnknownErrorCodeKey() {
        List<String> unknown = new ArrayList<>();
        for (String key : messages.stringPropertyNames()) {
            if (key.startsWith(KEY_PREFIX)) {
                String code = key.substring(KEY_PREFIX.length());
                if (!ERROR_CODES.containsKey(code)) {
                    unknown.add(key);
                }
            }
        }
        assertTrue(unknown.isEmpty(), "Messages configured for unknown error codes: " + unknown);
    }

    @Test
    void shouldNotDuplicateMessageKeys() throws Exception {
        Map<String, Integer> counts = new HashMap<>();
        try (InputStream in = ErrorMessageCoverageTest.class.getClassLoader()
                .getResourceAsStream(MESSAGES_RESOURCE)) {
            assertNotNull(in);
            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(in, StandardCharsets.UTF_8));
            String line;
            while ((line = reader.readLine()) != null) {
                String trimmed = line.trim();
                if (trimmed.startsWith(KEY_PREFIX)) {
                    int idx = trimmed.indexOf('=');
                    String key = idx > 0 ? trimmed.substring(0, idx) : trimmed;
                    counts.merge(key, 1, Integer::sum);
                }
            }
        }
        List<String> duplicated = new ArrayList<>();
        for (Map.Entry<String, Integer> entry : counts.entrySet()) {
            if (entry.getValue() > 1) {
                duplicated.add(entry.getKey());
            }
        }
        assertTrue(duplicated.isEmpty(), "Duplicate i18n message keys: " + duplicated);
    }

    private static Map<String, String> scanErrorCodes() throws Exception {
        ClassPathScanningCandidateComponentProvider scanner =
                new ClassPathScanningCandidateComponentProvider(false);
        scanner.addIncludeFilter(new AssignableTypeFilter(ErrorCode.class));

        Map<String, String> codes = new HashMap<>();
        Set<String> foundTypes = new HashSet<>();
        for (BeanDefinition candidate : scanner.findCandidateComponents("com.chenyie7.fox")) {
            Class<?> type = Class.forName(candidate.getBeanClassName());
            if (!type.isEnum() || !ErrorCode.class.isAssignableFrom(type)) {
                continue;
            }
            foundTypes.add(type.getSimpleName());
            for (Object constant : type.getEnumConstants()) {
                ErrorCode errorCode = (ErrorCode) constant;
                codes.put(errorCode.getCode(), type.getSimpleName() + "." + ((Enum<?>) constant).name());
            }
        }
        List<String> expectedTypes = Arrays.asList(
                "CommonErrorCodeEnum", "AuthErrorCodeEnum", "AdminAuthErrorCodeEnum", "UserErrorCodeEnum",
                "VideoErrorCodeEnum", "FavoriteErrorCodeEnum", "CommentErrorCodeEnum", "CoinErrorCodeEnum",
                "LikeErrorCodeEnum", "FileErrorCodeEnum", "AdminErrorCodeEnum");
        assertTrue(foundTypes.containsAll(expectedTypes),
                "Missing ErrorCode implementations: " + foundTypes);
        assertFalse(foundTypes.isEmpty(), "No ErrorCode implementations found");
        return codes;
    }
}
