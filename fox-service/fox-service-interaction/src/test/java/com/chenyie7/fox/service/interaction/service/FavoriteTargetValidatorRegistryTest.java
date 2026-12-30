package com.chenyie7.fox.service.interaction.service;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.chenyie7.fox.service.interaction.api.FavoriteTargetValidator;
import com.chenyie7.fox.service.interaction.enums.FavoriteTargetTypeEnum;
import java.util.Arrays;
import java.util.Collections;
import org.junit.jupiter.api.Test;

/**
 * FavoriteTargetValidatorRegistryTest。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
class FavoriteTargetValidatorRegistryTest {

    @Test
    void shouldReturnTrueWhenRegisteredValidatorAcceptsTarget() {
        FavoriteTargetValidator validator = mock(FavoriteTargetValidator.class);
        when(validator.targetType()).thenReturn(FavoriteTargetTypeEnum.VIDEO);
        when(validator.isFavoritable(100L)).thenReturn(true);
        FavoriteTargetValidatorRegistry registry = new FavoriteTargetValidatorRegistry(
                Collections.singletonList(validator));

        assertTrue(registry.isFavoritable(FavoriteTargetTypeEnum.VIDEO, 100L));
        verify(validator).isFavoritable(100L);
    }

    @Test
    void shouldReturnFalseWhenValidatorRejectsTarget() {
        FavoriteTargetValidator validator = mock(FavoriteTargetValidator.class);
        when(validator.targetType()).thenReturn(FavoriteTargetTypeEnum.VIDEO);
        when(validator.isFavoritable(100L)).thenReturn(false);
        FavoriteTargetValidatorRegistry registry = new FavoriteTargetValidatorRegistry(
                Collections.singletonList(validator));

        assertFalse(registry.isFavoritable(FavoriteTargetTypeEnum.VIDEO, 100L));
    }

    @Test
    void shouldReturnFalseWhenNoValidatorRegistered() {
        assertFalse(new FavoriteTargetValidatorRegistry(Collections.emptyList())
                .isFavoritable(FavoriteTargetTypeEnum.VIDEO, 100L));
        assertFalse(new FavoriteTargetValidatorRegistry(null)
                .isFavoritable(FavoriteTargetTypeEnum.VIDEO, 100L));
    }

    @Test
    void shouldReturnFalseWhenValidatorThrows() {
        FavoriteTargetValidator validator = mock(FavoriteTargetValidator.class);
        when(validator.targetType()).thenReturn(FavoriteTargetTypeEnum.VIDEO);
        when(validator.isFavoritable(100L)).thenThrow(new IllegalStateException("down"));
        FavoriteTargetValidatorRegistry registry = new FavoriteTargetValidatorRegistry(
                Collections.singletonList(validator));

        assertFalse(registry.isFavoritable(FavoriteTargetTypeEnum.VIDEO, 100L));
    }

    @Test
    void shouldReturnFalseWhenTypeOrTargetIdNull() {
        FavoriteTargetValidator validator = mock(FavoriteTargetValidator.class);
        FavoriteTargetValidatorRegistry registry = new FavoriteTargetValidatorRegistry(
                Collections.singletonList(validator));

        assertFalse(registry.isFavoritable(null, 100L));
        assertFalse(registry.isFavoritable(FavoriteTargetTypeEnum.VIDEO, null));
    }

    @Test
    void shouldKeepFirstValidatorAndContinueWhenDuplicateTargetTypeRegistered() {
        FavoriteTargetValidator first = mock(FavoriteTargetValidator.class);
        when(first.targetType()).thenReturn(FavoriteTargetTypeEnum.VIDEO);
        when(first.isFavoritable(100L)).thenReturn(true);
        FavoriteTargetValidator duplicate = mock(FavoriteTargetValidator.class);
        when(duplicate.targetType()).thenReturn(FavoriteTargetTypeEnum.VIDEO);
        FavoriteTargetValidatorRegistry registry = new FavoriteTargetValidatorRegistry(
                Arrays.asList(first, duplicate));

        assertTrue(registry.isFavoritable(FavoriteTargetTypeEnum.VIDEO, 100L));
        verify(first).isFavoritable(100L);
        verify(duplicate, never()).isFavoritable(100L);
    }

    @Test
    void shouldIgnoreNullValidatorAndValidatorWithoutType() {
        FavoriteTargetValidator nullTypeValidator = mock(FavoriteTargetValidator.class);
        when(nullTypeValidator.targetType()).thenReturn(null);
        FavoriteTargetValidator validValidator = mock(FavoriteTargetValidator.class);
        when(validValidator.targetType()).thenReturn(FavoriteTargetTypeEnum.VIDEO);
        when(validValidator.isFavoritable(100L)).thenReturn(true);
        FavoriteTargetValidatorRegistry registry = new FavoriteTargetValidatorRegistry(
                Arrays.asList(null, nullTypeValidator, validValidator));

        assertTrue(registry.isFavoritable(FavoriteTargetTypeEnum.VIDEO, 100L));
    }
}
