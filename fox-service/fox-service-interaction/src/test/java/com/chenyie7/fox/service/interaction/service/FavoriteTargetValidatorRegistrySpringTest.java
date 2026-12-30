package com.chenyie7.fox.service.interaction.service;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.chenyie7.fox.service.interaction.enums.FavoriteTargetTypeEnum;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

/**
 * 未注册任何 FavoriteTargetValidator 时应用上下文仍可正常启动。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
class FavoriteTargetValidatorRegistrySpringTest {

    @Test
    void shouldStartContextAndTreatTargetMissingWhenNoValidatorBeanRegistered() {
        try (AnnotationConfigApplicationContext context =
                     new AnnotationConfigApplicationContext(FavoriteTargetValidatorRegistry.class)) {
            FavoriteTargetValidatorRegistry registry = context.getBean(FavoriteTargetValidatorRegistry.class);

            assertNotNull(registry);
            assertFalse(registry.isFavoritable(FavoriteTargetTypeEnum.VIDEO, 100L));
        }
    }
}
