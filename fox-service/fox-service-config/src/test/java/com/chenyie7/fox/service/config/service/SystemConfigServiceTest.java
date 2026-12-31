package com.chenyie7.fox.service.config.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.chenyie7.fox.common.exception.BizException;
import com.chenyie7.fox.common.exception.CommonErrorCodeEnum;
import com.chenyie7.fox.service.config.cache.SystemConfigCache;
import com.chenyie7.fox.service.config.dto.SystemConfigUpdateRequest;
import com.chenyie7.fox.service.config.entity.SystemConfig;
import com.chenyie7.fox.service.config.enums.SystemConfigKeyEnum;
import com.chenyie7.fox.service.config.mapper.SystemConfigMapper;
import com.chenyie7.fox.service.config.vo.SystemConfigVO;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * {@link SystemConfigService} 单元测试。
 *
 * @author chenyie7
 * @since 2026-12-31
 */
class SystemConfigServiceTest {

    private static final String MAX_AMOUNT_KEY = "coin.give.max-amount";

    private static final String MIN_AMOUNT_KEY = "coin.give.min-amount";

    private static final String MAX_PER_TARGET_KEY = "coin.give.max-coins-per-target";

    private static final LocalDateTime OLD_UPDATE_TIME = LocalDateTime.of(2026, 12, 30, 10, 0);

    private SystemConfigMapper systemConfigMapper;

    private SystemConfigCache systemConfigCache;

    private SystemConfigService systemConfigService;

    @BeforeEach
    void setUp() {
        systemConfigMapper = mock(SystemConfigMapper.class);
        systemConfigCache = mock(SystemConfigCache.class);
        systemConfigService = new SystemConfigService(systemConfigMapper, systemConfigCache);
    }

    // ---------- 读取 ----------

    @Test
    void shouldReturnCachedIntWithoutQueryingDbWhenCacheHit() {
        when(systemConfigCache.get(MAX_AMOUNT_KEY)).thenReturn("3");

        int value = systemConfigService.getInt(SystemConfigKeyEnum.COIN_GIVE_MAX_AMOUNT);

        assertEquals(3, value);
        verifyNoInteractions(systemConfigMapper);
        verify(systemConfigCache, never()).put(anyString(), anyString());
    }

    @Test
    void shouldQueryDbAndBackfillCacheWhenCacheMiss() {
        when(systemConfigCache.get(MAX_AMOUNT_KEY)).thenReturn(null);
        when(systemConfigMapper.selectByConfigKey(MAX_AMOUNT_KEY))
                .thenReturn(config(MAX_AMOUNT_KEY, "2"));

        int value = systemConfigService.getInt(SystemConfigKeyEnum.COIN_GIVE_MAX_AMOUNT);

        assertEquals(2, value);
        verify(systemConfigCache).put(MAX_AMOUNT_KEY, "2");
    }

    @Test
    void shouldCacheNormalizedDbValueWhenBackfill() {
        when(systemConfigCache.get(MAX_AMOUNT_KEY)).thenReturn(null);
        when(systemConfigMapper.selectByConfigKey(MAX_AMOUNT_KEY))
                .thenReturn(config(MAX_AMOUNT_KEY, " 04 "));

        int value = systemConfigService.getInt(SystemConfigKeyEnum.COIN_GIVE_MAX_AMOUNT);

        assertEquals(4, value);
        verify(systemConfigCache).put(MAX_AMOUNT_KEY, "4");
    }

    @Test
    void shouldReturnCachedDecimalWhenCacheHit() {
        when(systemConfigCache.get("coin.author.earn-rate")).thenReturn("0.25");

        BigDecimal value = systemConfigService.getDecimal(SystemConfigKeyEnum.COIN_AUTHOR_EARN_RATE);

        assertEquals(new BigDecimal("0.25"), value);
        verifyNoInteractions(systemConfigMapper);
    }

    @Test
    void shouldQueryDbAndBackfillCacheWhenDecimalMiss() {
        when(systemConfigCache.get("coin.author.earn-rate")).thenReturn(null);
        when(systemConfigMapper.selectByConfigKey("coin.author.earn-rate"))
                .thenReturn(config("coin.author.earn-rate", "0.5"));

        BigDecimal value = systemConfigService.getDecimal(SystemConfigKeyEnum.COIN_AUTHOR_EARN_RATE);

        assertEquals(new BigDecimal("0.5"), value);
        verify(systemConfigCache).put("coin.author.earn-rate", "0.5");
    }

    @Test
    void shouldFallbackToDefaultWithoutCachingWhenDbRowMissing() {
        when(systemConfigCache.get(MAX_AMOUNT_KEY)).thenReturn(null);
        when(systemConfigMapper.selectByConfigKey(MAX_AMOUNT_KEY)).thenReturn(null);

        int value = systemConfigService.getInt(SystemConfigKeyEnum.COIN_GIVE_MAX_AMOUNT);

        assertEquals(2, value);
        verify(systemConfigCache, never()).put(anyString(), anyString());
    }

    @Test
    void shouldFallbackToDefaultWithoutCachingWhenDbValueInvalid() {
        when(systemConfigCache.get(MAX_AMOUNT_KEY)).thenReturn(null);
        when(systemConfigMapper.selectByConfigKey(MAX_AMOUNT_KEY)).thenReturn(config(MAX_AMOUNT_KEY, "abc"));

        int value = systemConfigService.getInt(SystemConfigKeyEnum.COIN_GIVE_MAX_AMOUNT);

        assertEquals(2, value);
        verify(systemConfigCache, never()).put(anyString(), anyString());
    }

    @Test
    void shouldFallbackToDefaultWhenDbDecimalValueOutOfRange() {
        when(systemConfigCache.get("coin.author.earn-rate")).thenReturn(null);
        when(systemConfigMapper.selectByConfigKey("coin.author.earn-rate"))
                .thenReturn(config("coin.author.earn-rate", "1.5"));

        BigDecimal value = systemConfigService.getDecimal(SystemConfigKeyEnum.COIN_AUTHOR_EARN_RATE);

        assertEquals(new BigDecimal("0.1"), value);
        verify(systemConfigCache, never()).put(anyString(), anyString());
    }

    @Test
    void shouldIgnoreInvalidCachedValueAndReloadFromDb() {
        when(systemConfigCache.get(MAX_AMOUNT_KEY)).thenReturn("bad");
        when(systemConfigMapper.selectByConfigKey(MAX_AMOUNT_KEY)).thenReturn(config(MAX_AMOUNT_KEY, "4"));

        int value = systemConfigService.getInt(SystemConfigKeyEnum.COIN_GIVE_MAX_AMOUNT);

        assertEquals(4, value);
        verify(systemConfigCache).put(MAX_AMOUNT_KEY, "4");
    }

    @Test
    void shouldFallbackToDefaultWhenCachedAndDbValuesInvalid() {
        when(systemConfigCache.get(MAX_AMOUNT_KEY)).thenReturn("bad");
        when(systemConfigMapper.selectByConfigKey(MAX_AMOUNT_KEY)).thenReturn(config(MAX_AMOUNT_KEY, "-1"));

        int value = systemConfigService.getInt(SystemConfigKeyEnum.COIN_GIVE_MAX_AMOUNT);

        assertEquals(2, value);
        verify(systemConfigCache, never()).put(anyString(), anyString());
    }

    @Test
    void shouldRejectTypeMismatchWhenReading() {
        assertThrows(IllegalArgumentException.class,
                () -> systemConfigService.getDecimal(SystemConfigKeyEnum.COIN_GIVE_MAX_AMOUNT));
        assertThrows(IllegalArgumentException.class,
                () -> systemConfigService.getInt(SystemConfigKeyEnum.COIN_AUTHOR_EARN_RATE));
        assertThrows(IllegalArgumentException.class,
                () -> systemConfigService.getString(SystemConfigKeyEnum.COIN_GIVE_MAX_AMOUNT));
        assertThrows(IllegalArgumentException.class,
                () -> systemConfigService.getBoolean(SystemConfigKeyEnum.COIN_GIVE_MAX_AMOUNT));
        verifyNoInteractions(systemConfigCache, systemConfigMapper);
    }

    @Test
    void shouldThrowNpeWhenKeyNull() {
        assertThrows(NullPointerException.class, () -> systemConfigService.getInt(null));
        verifyNoInteractions(systemConfigCache, systemConfigMapper);
    }

    // ---------- 列表 ----------

    @Test
    void shouldListConfigsAndMapFields() {
        when(systemConfigMapper.selectListByGroup(null)).thenReturn(Arrays.asList(
                config(MAX_AMOUNT_KEY, "2"), null, config("comment.content.max-length", "1000")));

        List<SystemConfigVO> result = systemConfigService.list("  ");

        assertEquals(2, result.size());
        SystemConfigVO first = result.get(0);
        assertEquals(5L, first.getId());
        assertEquals(MAX_AMOUNT_KEY, first.getConfigKey());
        assertEquals("2", first.getConfigValue());
        assertEquals(1, first.getValueType());
        assertEquals("coin", first.getConfigGroup());
        assertEquals("单次投币最多硬币数", first.getConfigName());
        assertEquals("备注", first.getRemark());
        assertEquals(OLD_UPDATE_TIME, first.getUpdateTime());
        assertEquals("comment.content.max-length", result.get(1).getConfigKey());
        verify(systemConfigMapper).selectListByGroup(null);
    }

    @Test
    void shouldListConfigsByTrimmedGroup() {
        when(systemConfigMapper.selectListByGroup("coin")).thenReturn(Collections.emptyList());

        List<SystemConfigVO> result = systemConfigService.list(" coin ");

        assertTrue(result.isEmpty());
        verify(systemConfigMapper).selectListByGroup("coin");
    }

    @Test
    void shouldReturnEmptyListWhenMapperReturnsNull() {
        when(systemConfigMapper.selectListByGroup(null)).thenReturn(null);

        List<SystemConfigVO> result = systemConfigService.list(null);

        assertTrue(result.isEmpty());
    }

    // ---------- 更新 ----------

    @Test
    void shouldUpdateConfigAndEvictCacheAfterCommit() {
        when(systemConfigCache.get(MIN_AMOUNT_KEY)).thenReturn("1");
        when(systemConfigCache.get(MAX_PER_TARGET_KEY)).thenReturn("4");
        when(systemConfigMapper.selectByConfigKey(MAX_AMOUNT_KEY)).thenReturn(config(MAX_AMOUNT_KEY, "2"));
        when(systemConfigMapper.updateValueByConfigKey(MAX_AMOUNT_KEY, "4")).thenReturn(1);

        SystemConfigVO vo = systemConfigService.update(updateRequest(MAX_AMOUNT_KEY, " 04 "));

        assertEquals(MAX_AMOUNT_KEY, vo.getConfigKey());
        assertEquals("4", vo.getConfigValue());
        assertEquals(1, vo.getValueType());
        verify(systemConfigMapper).updateValueByConfigKey(MAX_AMOUNT_KEY, "4");
        verify(systemConfigCache).evictAfterCommit(MAX_AMOUNT_KEY);
    }

    @Test
    void shouldAllowUpdatingMinAmountWhenNotGreaterThanMaxAmount() {
        when(systemConfigCache.get(MAX_AMOUNT_KEY)).thenReturn("2");
        when(systemConfigMapper.selectByConfigKey(MIN_AMOUNT_KEY)).thenReturn(config(MIN_AMOUNT_KEY, "1"));
        when(systemConfigMapper.updateValueByConfigKey(MIN_AMOUNT_KEY, "2")).thenReturn(1);

        SystemConfigVO vo = systemConfigService.update(updateRequest(MIN_AMOUNT_KEY, "2"));

        assertEquals("2", vo.getConfigValue());
        verify(systemConfigCache).evictAfterCommit(MIN_AMOUNT_KEY);
    }

    @Test
    void shouldUpdateConfigWithoutCrossRules() {
        String key = "video.tag.max-count";
        when(systemConfigMapper.selectByConfigKey(key)).thenReturn(config(key, "5"));
        when(systemConfigMapper.updateValueByConfigKey(key, "6")).thenReturn(1);

        SystemConfigVO vo = systemConfigService.update(updateRequest(key, "6"));

        assertEquals("6", vo.getConfigValue());
        verify(systemConfigCache, never()).get(anyString());
        verify(systemConfigCache).evictAfterCommit(key);
    }

    @Test
    void shouldRejectNullRequestWhenUpdating() {
        assertBadRequest(() -> systemConfigService.update(null));
        verifyNoInteractions(systemConfigMapper, systemConfigCache);
    }

    @Test
    void shouldRejectUnknownOrBlankKeyWhenUpdating() {
        assertBadRequest(() -> systemConfigService.update(updateRequest("unknown.key", "1")));
        assertBadRequest(() -> systemConfigService.update(updateRequest("  ", "1")));
        assertBadRequest(() -> systemConfigService.update(updateRequest(null, "1")));

        verifyNoInteractions(systemConfigMapper, systemConfigCache);
    }

    @Test
    void shouldRejectInvalidValueWhenUpdating() {
        assertBadRequest(() -> systemConfigService.update(updateRequest(MAX_AMOUNT_KEY, "abc")));
        assertBadRequest(() -> systemConfigService.update(updateRequest(MAX_AMOUNT_KEY, "0")));
        assertBadRequest(() -> systemConfigService.update(updateRequest(MAX_AMOUNT_KEY, "101")));
        assertBadRequest(() -> systemConfigService.update(updateRequest("coin.author.earn-rate", "0.12345")));

        verifyNoInteractions(systemConfigMapper, systemConfigCache);
    }

    @Test
    void shouldRejectWhenMinAmountGreaterThanMaxAmount() {
        when(systemConfigCache.get(MAX_AMOUNT_KEY)).thenReturn("2");

        assertBadRequest(() -> systemConfigService.update(updateRequest(MIN_AMOUNT_KEY, "3")));

        verify(systemConfigMapper, never()).updateValueByConfigKey(anyString(), anyString());
        verify(systemConfigCache, never()).evictAfterCommit(anyString());
    }

    @Test
    void shouldRejectWhenMaxAmountLessThanMinAmount() {
        when(systemConfigCache.get(MIN_AMOUNT_KEY)).thenReturn("3");

        assertBadRequest(() -> systemConfigService.update(updateRequest(MAX_AMOUNT_KEY, "2")));

        verify(systemConfigMapper, never()).updateValueByConfigKey(anyString(), anyString());
        verify(systemConfigCache, never()).evictAfterCommit(anyString());
    }

    @Test
    void shouldRejectWhenMaxAmountGreaterThanMaxCoinsPerTarget() {
        when(systemConfigCache.get(MIN_AMOUNT_KEY)).thenReturn("1");
        when(systemConfigCache.get(MAX_PER_TARGET_KEY)).thenReturn("2");

        assertBadRequest(() -> systemConfigService.update(updateRequest(MAX_AMOUNT_KEY, "5")));

        verify(systemConfigMapper, never()).updateValueByConfigKey(anyString(), anyString());
        verify(systemConfigCache, never()).evictAfterCommit(anyString());
    }

    @Test
    void shouldRejectWhenMaxCoinsPerTargetLessThanMaxAmount() {
        when(systemConfigCache.get(MAX_AMOUNT_KEY)).thenReturn("2");

        assertBadRequest(() -> systemConfigService.update(updateRequest(MAX_PER_TARGET_KEY, "1")));

        verify(systemConfigMapper, never()).updateValueByConfigKey(anyString(), anyString());
        verify(systemConfigCache, never()).evictAfterCommit(anyString());
    }

    @Test
    void shouldRejectWhenCrossFieldOtherKeyFallsBackToDefault() {
        when(systemConfigCache.get(MIN_AMOUNT_KEY)).thenReturn(null);
        when(systemConfigMapper.selectByConfigKey(MIN_AMOUNT_KEY)).thenReturn(null);
        when(systemConfigCache.get(MAX_PER_TARGET_KEY)).thenReturn("2");

        assertBadRequest(() -> systemConfigService.update(updateRequest(MAX_AMOUNT_KEY, "3")));

        verify(systemConfigMapper, never()).updateValueByConfigKey(anyString(), anyString());
    }

    @Test
    void shouldThrowNotFoundWhenConfigRowMissingOnUpdate() {
        String key = "video.tag.max-count";
        when(systemConfigMapper.selectByConfigKey(key)).thenReturn(null);

        BizException ex = assertThrows(BizException.class,
                () -> systemConfigService.update(updateRequest(key, "6")));

        assertEquals(CommonErrorCodeEnum.NOT_FOUND.getCode(), ex.getCode());
        verify(systemConfigMapper, never()).updateValueByConfigKey(anyString(), anyString());
        verify(systemConfigCache, never()).evictAfterCommit(anyString());
    }

    @Test
    void shouldThrowNotFoundWhenUpdateAffectsNoRow() {
        String key = "video.tag.max-count";
        when(systemConfigMapper.selectByConfigKey(key)).thenReturn(config(key, "5"));
        when(systemConfigMapper.updateValueByConfigKey(key, "6")).thenReturn(0);

        BizException ex = assertThrows(BizException.class,
                () -> systemConfigService.update(updateRequest(key, "6")));

        assertEquals(CommonErrorCodeEnum.NOT_FOUND.getCode(), ex.getCode());
        verify(systemConfigCache, never()).evictAfterCommit(anyString());
    }

    private static void assertBadRequest(org.junit.jupiter.api.function.Executable executable) {
        BizException ex = assertThrows(BizException.class, executable);
        assertEquals(CommonErrorCodeEnum.BAD_REQUEST.getCode(), ex.getCode());
    }

    private static SystemConfigUpdateRequest updateRequest(String configKey, String configValue) {
        SystemConfigUpdateRequest request = new SystemConfigUpdateRequest();
        request.setConfigKey(configKey);
        request.setConfigValue(configValue);
        return request;
    }

    private static SystemConfig config(String key, String value) {
        SystemConfig config = new SystemConfig();
        config.setId(5L);
        config.setConfigKey(key);
        config.setConfigValue(value);
        config.setValueType(1);
        config.setConfigGroup("coin");
        config.setConfigName("单次投币最多硬币数");
        config.setRemark("备注");
        config.setUpdateTime(OLD_UPDATE_TIME);
        return config;
    }
}
