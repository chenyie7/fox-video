package com.chenyie7.fox.service.interaction.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.chenyie7.fox.common.exception.BizException;
import com.chenyie7.fox.service.interaction.constant.LikeTargetTypeEnum;
import com.chenyie7.fox.service.interaction.exception.LikeErrorCodeEnum;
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
        LikeTargetValidator validator = validator(LikeTargetTypeEnum.VIDEO);
        LikeTargetValidatorRegistry registry = new LikeTargetValidatorRegistry(List.of(validator));

        assertSame(validator, registry.require(LikeTargetTypeEnum.VIDEO));
    }

    @Test
    void shouldThrowTargetTypeNotSupportedWhenValidatorMissing() {
        LikeTargetValidatorRegistry registry = new LikeTargetValidatorRegistry(Collections.emptyList());

        BizException ex = assertThrows(BizException.class, () -> registry.require(LikeTargetTypeEnum.VIDEO));

        assertEquals(LikeErrorCodeEnum.TARGET_TYPE_NOT_SUPPORTED.getCode(), ex.getCode());
    }

    @Test
    void shouldThrowTargetTypeNotSupportedWhenTargetTypeNull() {
        LikeTargetValidatorRegistry registry = new LikeTargetValidatorRegistry(List.of(validator(LikeTargetTypeEnum.VIDEO)));

        BizException ex = assertThrows(BizException.class, () -> registry.require(null));

        assertEquals(LikeErrorCodeEnum.TARGET_TYPE_NOT_SUPPORTED.getCode(), ex.getCode());
    }

    @Test
    void shouldThrowIllegalStateWhenDuplicateValidatorRegisteredForSameType() {
        List<LikeTargetValidator> validators = List.of(validator(LikeTargetTypeEnum.VIDEO), validator(LikeTargetTypeEnum.VIDEO));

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
        LikeTargetValidator validator = validator(LikeTargetTypeEnum.VIDEO);
        LikeTargetValidatorRegistry registry = new LikeTargetValidatorRegistry(
                java.util.Arrays.asList(null, validator));

        assertSame(validator, registry.require(LikeTargetTypeEnum.VIDEO));
        LikeTargetValidatorRegistry emptyRegistry = new LikeTargetValidatorRegistry((List<LikeTargetValidator>) null);
        assertThrows(BizException.class, () -> emptyRegistry.require(LikeTargetTypeEnum.VIDEO));
    }

    @Test
    @SuppressWarnings("unchecked")
    void shouldDiscoverValidatorsFromObjectProvider() {
        LikeTargetValidator validator = validator(LikeTargetTypeEnum.VIDEO);
        ObjectProvider<LikeTargetValidator> provider = mock(ObjectProvider.class);
        when(provider.orderedStream()).thenReturn(Stream.of(validator));

        LikeTargetValidatorRegistry registry = new LikeTargetValidatorRegistry(provider);

        assertSame(validator, registry.require(LikeTargetTypeEnum.VIDEO));
    }

    @Test
    void shouldCreateRegistryBeanWhenNoValidatorBeansExist() {
        try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext()) {
            context.register(LikeTargetValidatorRegistry.class);
            context.refresh();

            LikeTargetValidatorRegistry registry = context.getBean(LikeTargetValidatorRegistry.class);
            BizException ex = assertThrows(BizException.class, () -> registry.require(LikeTargetTypeEnum.VIDEO));
            assertEquals(LikeErrorCodeEnum.TARGET_TYPE_NOT_SUPPORTED.getCode(), ex.getCode());
        }
    }

    private LikeTargetValidator validator(LikeTargetTypeEnum targetType) {
        return new LikeTargetValidator() {
            @Override
            public LikeTargetTypeEnum targetType() {
                return targetType;
            }

            @Override
            public boolean isLikeable(Long targetId) {
                return true;
            }
        };
    }
}
