package com.chenyie7.fox.service.interaction.like.spi;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.chenyie7.fox.common.exception.BizException;
import com.chenyie7.fox.service.interaction.like.constant.LikeTargetType;
import com.chenyie7.fox.service.interaction.like.exception.LikeErrorCode;
import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

/**
 * {@link LikeTargetValidatorRegistry} 单元测试。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
class LikeTargetValidatorRegistryTest {

    @Test
    void shouldReturnRegisteredValidatorWhenTargetTypeSupported() {
        LikeTargetValidator validator = validator(LikeTargetType.VIDEO);
        LikeTargetValidatorRegistry registry = new LikeTargetValidatorRegistry(List.of(validator));

        assertSame(validator, registry.require(LikeTargetType.VIDEO));
    }

    @Test
    void shouldThrowTargetTypeNotSupportedWhenValidatorMissing() {
        LikeTargetValidatorRegistry registry = new LikeTargetValidatorRegistry(Collections.emptyList());

        BizException ex = assertThrows(BizException.class, () -> registry.require(LikeTargetType.VIDEO));

        assertEquals(LikeErrorCode.TARGET_TYPE_NOT_SUPPORTED.getCode(), ex.getCode());
    }

    @Test
    void shouldThrowTargetTypeNotSupportedWhenTargetTypeNull() {
        LikeTargetValidatorRegistry registry = new LikeTargetValidatorRegistry(List.of(validator(LikeTargetType.VIDEO)));

        BizException ex = assertThrows(BizException.class, () -> registry.require(null));

        assertEquals(LikeErrorCode.TARGET_TYPE_NOT_SUPPORTED.getCode(), ex.getCode());
    }

    @Test
    void shouldThrowIllegalStateWhenDuplicateValidatorRegisteredForSameType() {
        List<LikeTargetValidator> validators = List.of(validator(LikeTargetType.VIDEO), validator(LikeTargetType.VIDEO));

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> new LikeTargetValidatorRegistry(validators));

        assertTrue(ex.getMessage().contains("VIDEO"));
    }

    @Test
    void shouldThrowIllegalStateWhenValidatorTargetTypeNull() {
        LikeTargetValidator validator = validator(null);

        assertThrows(IllegalStateException.class,
                () -> new LikeTargetValidatorRegistry(Collections.singletonList(validator)));
    }

    @Test
    void shouldIgnoreNullValidatorAndAcceptNullList() {
        LikeTargetValidator validator = validator(LikeTargetType.VIDEO);
        LikeTargetValidatorRegistry registry = new LikeTargetValidatorRegistry(
                java.util.Arrays.asList(null, validator));

        assertSame(validator, registry.require(LikeTargetType.VIDEO));
        LikeTargetValidatorRegistry emptyRegistry = new LikeTargetValidatorRegistry((List<LikeTargetValidator>) null);
        assertThrows(BizException.class, () -> emptyRegistry.require(LikeTargetType.VIDEO));
    }

    @Test
    @SuppressWarnings("unchecked")
    void shouldDiscoverValidatorsFromObjectProvider() {
        LikeTargetValidator validator = validator(LikeTargetType.VIDEO);
        ObjectProvider<LikeTargetValidator> provider = mock(ObjectProvider.class);
        when(provider.orderedStream()).thenReturn(Stream.of(validator));

        LikeTargetValidatorRegistry registry = new LikeTargetValidatorRegistry(provider);

        assertSame(validator, registry.require(LikeTargetType.VIDEO));
    }

    @Test
    void shouldCreateRegistryBeanWhenNoValidatorBeansExist() {
        try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext()) {
            context.register(LikeTargetValidatorRegistry.class);
            context.refresh();

            LikeTargetValidatorRegistry registry = context.getBean(LikeTargetValidatorRegistry.class);
            BizException ex = assertThrows(BizException.class, () -> registry.require(LikeTargetType.VIDEO));
            assertEquals(LikeErrorCode.TARGET_TYPE_NOT_SUPPORTED.getCode(), ex.getCode());
        }
    }

    private LikeTargetValidator validator(LikeTargetType targetType) {
        return new LikeTargetValidator() {
            @Override
            public LikeTargetType targetType() {
                return targetType;
            }

            @Override
            public boolean isLikeable(Long targetId) {
                return true;
            }
        };
    }
}
