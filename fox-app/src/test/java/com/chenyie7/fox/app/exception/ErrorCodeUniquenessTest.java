package com.chenyie7.fox.app.exception;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.chenyie7.fox.common.exception.ErrorCode;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.type.filter.AssignableTypeFilter;

/**
 * 全量错误码唯一性校验，防止不同模块或枚举之间错误码撞号。
 *
 * @author chenyie7
 * @since 2026-12-30
 */
class ErrorCodeUniquenessTest {

    @Test
    void shouldUseGloballyUniqueErrorCodes() throws Exception {
        ClassPathScanningCandidateComponentProvider scanner =
                new ClassPathScanningCandidateComponentProvider(false);
        scanner.addIncludeFilter(new AssignableTypeFilter(ErrorCode.class));

        Map<String, String> owners = new HashMap<>();
        Set<String> foundTypes = new HashSet<>();
        List<String> duplicates = new ArrayList<>();
        for (BeanDefinition candidate : scanner.findCandidateComponents("com.chenyie7.fox")) {
            Class<?> type = Class.forName(candidate.getBeanClassName());
            if (!type.isEnum() || !ErrorCode.class.isAssignableFrom(type)) {
                continue;
            }
            foundTypes.add(type.getSimpleName());
            for (Object constant : type.getEnumConstants()) {
                ErrorCode errorCode = (ErrorCode) constant;
                String owner = type.getSimpleName() + "." + ((Enum<?>) constant).name();
                String previous = owners.putIfAbsent(errorCode.getCode(), owner);
                if (previous != null) {
                    duplicates.add(errorCode.getCode() + " (" + previous + ", " + owner + ")");
                }
            }
        }

        List<String> expectedTypes = Arrays.asList(
                "CommonErrorCodeEnum", "AuthErrorCodeEnum", "AdminAuthErrorCodeEnum", "UserErrorCodeEnum",
                "VideoErrorCodeEnum", "FavoriteErrorCodeEnum", "CommentErrorCodeEnum", "CoinErrorCodeEnum",
                "LikeErrorCodeEnum", "FileErrorCodeEnum", "AdminErrorCodeEnum");
        assertTrue(foundTypes.containsAll(expectedTypes),
                "Missing ErrorCode implementations: " + foundTypes);
        assertFalse(owners.isEmpty(), "No ErrorCode implementations found");
        assertTrue(duplicates.isEmpty(), "Duplicate error codes: " + duplicates);
    }
}
