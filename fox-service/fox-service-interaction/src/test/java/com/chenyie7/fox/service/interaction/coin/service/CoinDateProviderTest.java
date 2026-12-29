package com.chenyie7.fox.service.interaction.coin.service;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;

/**
 * {@link CoinDateProvider} 单元测试。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
class CoinDateProviderTest {

    @Test
    void shouldReturnSystemCurrentDateWhenTodayCalled() {
        LocalDate before = LocalDate.now();
        LocalDate today = new CoinDateProvider().today();
        LocalDate after = LocalDate.now();

        assertNotNull(today);
        assertFalse(today.isBefore(before));
        assertFalse(today.isAfter(after));
    }
}
