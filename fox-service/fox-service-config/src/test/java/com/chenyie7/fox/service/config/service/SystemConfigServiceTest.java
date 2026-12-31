package com.chenyie7.fox.service.config.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.chenyie7.fox.common.exception.BizException;
import com.chenyie7.fox.common.exception.CommonErrorCodeEnum;
import com.chenyie7.fox.service.config.api.CoinGiveConfig;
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
import org.mockito.ArgumentCaptor;

/**
 * {@link SystemConfigService} 单元测试。
 *
 * @author chenyie7
 * @since 2026-12-31
 */
class SystemConfigServiceTest {

    private static final String REGISTER_BONUS_KEY = "coin.register.bonus";

    private static final String EARLY_RATE_KEY = "coin.author.earn-rate";

    private static final String MIN_AMOUNT_KEY = "coin.give.min-amount";

    private static final String MAX_AMOUNT_KEY = "coin.give.max-amount";

    private static final String MAX_PER_TARGET_KEY = "coin.give.max-coins-per-target";

    private static final String TAG_MAX_COUNT_KEY = "video.tag.max-count";

    private static final LocalDateTime OLD_UPDATE_TIME = LocalDateTime.of(2026, 12, 30, 10, 0);

    private static final LocalDateTime NEW_UPDATE_TIME = LocalDateTime.of(2026, 12, 31, 11, 0);

    private SystemConfigMapper systemConfigMapper;

    private SystemConfigCache systemConfigCache;

    private SystemConfigService systemConfigService;

    @BeforeEach
    void setUp() {
        systemConfigMapper = mock(SystemConfigMapper.class);
        systemConfigCache = mock(SystemConfigCache.class);
        systemConfigService = new SystemConfigService(systemConfigMapper, systemConfigCache);
    }

    // ---------- 读取：缓存 / 数据库 / 默认值 ----------

    @Test
    void shouldReturnCachedIntWithoutQueryingDbWhenCacheHit() {
        when(systemConfigCache.get(TAG_MAX_COUNT_KEY)).thenReturn("7");

        int value = systemConfigService.getInt(SystemConfigKeyEnum.VIDEO_TAG_MAX_COUNT);

        assertEquals(7, value);
        verifyNoInteractions(systemConfigMapper);
        verify(systemConfigCache, never()).put(anyString(), anyString());
    }

    @Test
    void shouldQueryDbAndBackfillCacheWhenCacheMiss() {
        when(systemConfigCache.get(TAG_MAX_COUNT_KEY)).thenReturn(null);
        when(systemConfigMapper.selectByConfigKey(TAG_MAX_COUNT_KEY)).thenReturn(config(TAG_MAX_COUNT_KEY, "7"));

        int value = systemConfigService.getInt(SystemConfigKeyEnum.VIDEO_TAG_MAX_COUNT);

        assertEquals(7, value);
        verify(systemConfigCache).put(TAG_MAX_COUNT_KEY, "7");
    }

    @Test
    void shouldCacheNormalizedDbValueWhenBackfill() {
        when(systemConfigCache.get(TAG_MAX_COUNT_KEY)).thenReturn(null);
        when(systemConfigMapper.selectByConfigKey(TAG_MAX_COUNT_KEY)).thenReturn(config(TAG_MAX_COUNT_KEY, " 07 "));

        int value = systemConfigService.getInt(SystemConfigKeyEnum.VIDEO_TAG_MAX_COUNT);

        assertEquals(7, value);
        verify(systemConfigCache).put(TAG_MAX_COUNT_KEY, "7");
    }

    @Test
    void shouldReturnCachedDecimalWhenCacheHit() {
        when(systemConfigCache.get(REGISTER_BONUS_KEY)).thenReturn("5.5");

        BigDecimal value = systemConfigService.getDecimal(SystemConfigKeyEnum.COIN_REGISTER_BONUS);

        assertEquals(0, new BigDecimal("5.5").compareTo(value));
        verifyNoInteractions(systemConfigMapper);
    }

    @Test
    void shouldQueryDbAndBackfillCacheWhenDecimalMiss() {
        when(systemConfigCache.get(EARLY_RATE_KEY)).thenReturn(null);
        when(systemConfigMapper.selectByConfigKey(EARLY_RATE_KEY)).thenReturn(config(EARLY_RATE_KEY, "0.5"));

        BigDecimal value = systemConfigService.getDecimal(SystemConfigKeyEnum.COIN_AUTHOR_EARN_RATE);

        assertEquals(0, new BigDecimal("0.5").compareTo(value));
        verify(systemConfigCache).put(EARLY_RATE_KEY, "0.5");
    }

    @Test
    void shouldFallbackToDefaultWithoutCachingWhenDbRowMissing() {
        when(systemConfigCache.get(TAG_MAX_COUNT_KEY)).thenReturn(null);
        when(systemConfigMapper.selectByConfigKey(TAG_MAX_COUNT_KEY)).thenReturn(null);

        int value = systemConfigService.getInt(SystemConfigKeyEnum.VIDEO_TAG_MAX_COUNT);

        assertEquals(5, value);
        verify(systemConfigCache, never()).put(anyString(), anyString());
        verify(systemConfigCache, never()).evict(anyString());
    }

    @Test
    void shouldFallbackToDefaultWithoutCachingWhenDbValueInvalid() {
        when(systemConfigCache.get(TAG_MAX_COUNT_KEY)).thenReturn(null);
        when(systemConfigMapper.selectByConfigKey(TAG_MAX_COUNT_KEY)).thenReturn(config(TAG_MAX_COUNT_KEY, "abc"));

        int value = systemConfigService.getInt(SystemConfigKeyEnum.VIDEO_TAG_MAX_COUNT);

        assertEquals(5, value);
        verify(systemConfigCache, never()).put(anyString(), anyString());
    }

    @Test
    void shouldFallbackToDefaultWhenDbDecimalValueOutOfRange() {
        when(systemConfigCache.get(EARLY_RATE_KEY)).thenReturn(null);
        when(systemConfigMapper.selectByConfigKey(EARLY_RATE_KEY)).thenReturn(config(EARLY_RATE_KEY, "1.5"));

        BigDecimal value = systemConfigService.getDecimal(SystemConfigKeyEnum.COIN_AUTHOR_EARN_RATE);

        assertEquals(0, new BigDecimal("0.1").compareTo(value));
        verify(systemConfigCache, never()).put(anyString(), anyString());
    }

    @Test
    void shouldIgnoreInvalidCachedValueAndBackfillDbValue() {
        when(systemConfigCache.get(TAG_MAX_COUNT_KEY)).thenReturn("bad");
        when(systemConfigMapper.selectByConfigKey(TAG_MAX_COUNT_KEY)).thenReturn(config(TAG_MAX_COUNT_KEY, "4"));

        int value = systemConfigService.getInt(SystemConfigKeyEnum.VIDEO_TAG_MAX_COUNT);

        assertEquals(4, value);
        verify(systemConfigCache).put(TAG_MAX_COUNT_KEY, "4");
        verify(systemConfigCache, never()).evict(anyString());
    }

    @Test
    void shouldEvictDirtyCacheWhenCachedValueInvalidAndDbRowMissing() {
        when(systemConfigCache.get(TAG_MAX_COUNT_KEY)).thenReturn("bad");
        when(systemConfigMapper.selectByConfigKey(TAG_MAX_COUNT_KEY)).thenReturn(null);

        int value = systemConfigService.getInt(SystemConfigKeyEnum.VIDEO_TAG_MAX_COUNT);

        assertEquals(5, value);
        verify(systemConfigCache).evict(TAG_MAX_COUNT_KEY);
        verify(systemConfigCache, never()).put(anyString(), anyString());
    }

    @Test
    void shouldEvictDirtyCacheWhenCachedValueInvalidAndDbValueInvalid() {
        when(systemConfigCache.get(TAG_MAX_COUNT_KEY)).thenReturn("bad");
        when(systemConfigMapper.selectByConfigKey(TAG_MAX_COUNT_KEY)).thenReturn(config(TAG_MAX_COUNT_KEY, "-1"));

        int value = systemConfigService.getInt(SystemConfigKeyEnum.VIDEO_TAG_MAX_COUNT);

        assertEquals(5, value);
        verify(systemConfigCache).evict(TAG_MAX_COUNT_KEY);
        verify(systemConfigCache, never()).put(anyString(), anyString());
    }

    @Test
    void shouldRejectTypeMismatchWhenReading() {
        assertThrows(IllegalArgumentException.class,
                () -> systemConfigService.getDecimal(SystemConfigKeyEnum.COIN_GIVE_MAX_AMOUNT));
        assertThrows(IllegalArgumentException.class,
                () -> systemConfigService.getInt(SystemConfigKeyEnum.COIN_AUTHOR_EARN_RATE));
        verifyNoInteractions(systemConfigCache, systemConfigMapper);
    }

    @Test
    void shouldThrowNpeWhenKeyNull() {
        assertThrows(NullPointerException.class, () -> systemConfigService.getInt(null));
        assertThrows(NullPointerException.class, () -> systemConfigService.getDecimal(null));
        verifyNoInteractions(systemConfigCache, systemConfigMapper);
    }

    // ---------- 读取：跨字段约束分组 ----------

    @Test
    void shouldReturnCachedValueWhenCrossGroupValid() {
        when(systemConfigCache.get(MIN_AMOUNT_KEY)).thenReturn("1");
        when(systemConfigCache.get(MAX_AMOUNT_KEY)).thenReturn("2");
        when(systemConfigCache.get(MAX_PER_TARGET_KEY)).thenReturn("4");

        int value = systemConfigService.getInt(SystemConfigKeyEnum.COIN_GIVE_MIN_AMOUNT);

        assertEquals(1, value);
        verifyNoInteractions(systemConfigMapper);
        verify(systemConfigCache, never()).put(anyString(), anyString());
    }

    @Test
    void shouldBackfillCrossGroupFromDbWhenCacheMiss() {
        when(systemConfigCache.get(MIN_AMOUNT_KEY)).thenReturn("1");
        when(systemConfigCache.get(MAX_AMOUNT_KEY)).thenReturn(null);
        when(systemConfigMapper.selectByConfigKey(MAX_AMOUNT_KEY)).thenReturn(config(MAX_AMOUNT_KEY, "3"));
        when(systemConfigCache.get(MAX_PER_TARGET_KEY)).thenReturn("5");

        int value = systemConfigService.getInt(SystemConfigKeyEnum.COIN_GIVE_MAX_AMOUNT);

        assertEquals(3, value);
        verify(systemConfigCache).put(MAX_AMOUNT_KEY, "3");
    }

    @Test
    void shouldFallbackToDefaultWhenCrossGroupViolatesAfterDbFallback() {
        when(systemConfigCache.get(MIN_AMOUNT_KEY)).thenReturn(null);
        when(systemConfigMapper.selectByConfigKey(MIN_AMOUNT_KEY)).thenReturn(config(MIN_AMOUNT_KEY, "3"));
        when(systemConfigCache.get(MAX_AMOUNT_KEY)).thenReturn(null);
        when(systemConfigMapper.selectByConfigKey(MAX_AMOUNT_KEY)).thenReturn(null);
        when(systemConfigCache.get(MAX_PER_TARGET_KEY)).thenReturn("5");

        int minValue = systemConfigService.getInt(SystemConfigKeyEnum.COIN_GIVE_MIN_AMOUNT);
        int maxValue = systemConfigService.getInt(SystemConfigKeyEnum.COIN_GIVE_MAX_AMOUNT);

        assertEquals(1, minValue);
        assertEquals(2, maxValue);
        verify(systemConfigCache, atLeastOnce()).put(MIN_AMOUNT_KEY, "3");
        verify(systemConfigCache, never()).put(MAX_AMOUNT_KEY, "2");
    }

    @Test
    void shouldFallbackToDefaultWhenMaxExceedsMaxCoinsPerTarget() {
        when(systemConfigCache.get(MIN_AMOUNT_KEY)).thenReturn("1");
        when(systemConfigCache.get(MAX_AMOUNT_KEY)).thenReturn("5");
        when(systemConfigCache.get(MAX_PER_TARGET_KEY)).thenReturn("2");

        assertEquals(1, systemConfigService.getInt(SystemConfigKeyEnum.COIN_GIVE_MIN_AMOUNT));
        assertEquals(2, systemConfigService.getInt(SystemConfigKeyEnum.COIN_GIVE_MAX_AMOUNT));
        assertEquals(2, systemConfigService.getInt(SystemConfigKeyEnum.COIN_GIVE_MAX_COINS_PER_TARGET));
        verifyNoInteractions(systemConfigMapper);
    }

    @Test
    void shouldEvictDirtyCacheInCrossGroupWhenDbRowMissing() {
        when(systemConfigCache.get(MIN_AMOUNT_KEY)).thenReturn("bad");
        when(systemConfigMapper.selectByConfigKey(MIN_AMOUNT_KEY)).thenReturn(null);
        when(systemConfigCache.get(MAX_AMOUNT_KEY)).thenReturn("2");
        when(systemConfigCache.get(MAX_PER_TARGET_KEY)).thenReturn("2");

        int value = systemConfigService.getInt(SystemConfigKeyEnum.COIN_GIVE_MIN_AMOUNT);

        assertEquals(1, value);
        verify(systemConfigCache).evict(MIN_AMOUNT_KEY);
    }

    // ---------- 读取：投币参数快照 ----------

    @Test
    void shouldReturnCoinGiveConfigSnapshotFromCache() {
        when(systemConfigCache.get(MIN_AMOUNT_KEY)).thenReturn("1");
        when(systemConfigCache.get(MAX_AMOUNT_KEY)).thenReturn("3");
        when(systemConfigCache.get(MAX_PER_TARGET_KEY)).thenReturn("5");
        when(systemConfigCache.get(EARLY_RATE_KEY)).thenReturn("0.1");

        CoinGiveConfig snapshot = systemConfigService.getCoinGiveConfig();

        assertEquals(1, snapshot.getMinAmount());
        assertEquals(3, snapshot.getMaxAmount());
        assertEquals(5, snapshot.getMaxCoinsPerTarget());
        assertEquals(0, new BigDecimal("0.1").compareTo(snapshot.getEarnRate()));
        verifyNoInteractions(systemConfigMapper);
        verify(systemConfigCache, never()).put(anyString(), anyString());
    }

    @Test
    void shouldQueryDbOncePerKeyWhenBuildingCoinGiveConfigSnapshot() {
        when(systemConfigCache.get(MIN_AMOUNT_KEY)).thenReturn(null);
        when(systemConfigMapper.selectByConfigKey(MIN_AMOUNT_KEY)).thenReturn(config(MIN_AMOUNT_KEY, "1"));
        when(systemConfigCache.get(MAX_AMOUNT_KEY)).thenReturn(null);
        when(systemConfigMapper.selectByConfigKey(MAX_AMOUNT_KEY)).thenReturn(config(MAX_AMOUNT_KEY, "3"));
        when(systemConfigCache.get(MAX_PER_TARGET_KEY)).thenReturn(null);
        when(systemConfigMapper.selectByConfigKey(MAX_PER_TARGET_KEY)).thenReturn(config(MAX_PER_TARGET_KEY, "5"));
        when(systemConfigCache.get(EARLY_RATE_KEY)).thenReturn(null);
        when(systemConfigMapper.selectByConfigKey(EARLY_RATE_KEY)).thenReturn(config(EARLY_RATE_KEY, "0.5"));

        CoinGiveConfig snapshot = systemConfigService.getCoinGiveConfig();

        assertEquals(1, snapshot.getMinAmount());
        assertEquals(3, snapshot.getMaxAmount());
        assertEquals(5, snapshot.getMaxCoinsPerTarget());
        assertEquals(0, new BigDecimal("0.5").compareTo(snapshot.getEarnRate()));
        verify(systemConfigCache).put(MIN_AMOUNT_KEY, "1");
        verify(systemConfigCache).put(MAX_AMOUNT_KEY, "3");
        verify(systemConfigCache).put(MAX_PER_TARGET_KEY, "5");
        verify(systemConfigCache).put(EARLY_RATE_KEY, "0.5");
    }

    @Test
    void shouldFallbackCoinGiveLimitsToDefaultsWhenCrossGroupViolates() {
        when(systemConfigCache.get(MIN_AMOUNT_KEY)).thenReturn("3");
        when(systemConfigCache.get(MAX_AMOUNT_KEY)).thenReturn(null);
        when(systemConfigMapper.selectByConfigKey(MAX_AMOUNT_KEY)).thenReturn(null);
        when(systemConfigCache.get(MAX_PER_TARGET_KEY)).thenReturn("5");
        when(systemConfigCache.get(EARLY_RATE_KEY)).thenReturn("0.2");

        CoinGiveConfig snapshot = systemConfigService.getCoinGiveConfig();

        assertEquals(1, snapshot.getMinAmount());
        assertEquals(2, snapshot.getMaxAmount());
        assertEquals(2, snapshot.getMaxCoinsPerTarget());
        assertEquals(0, new BigDecimal("0.2").compareTo(snapshot.getEarnRate()));
    }

    // ---------- 列表 ----------

    @Test
    void shouldListConfigsAndMapFields() {
        when(systemConfigMapper.selectListByGroup(null)).thenReturn(Arrays.asList(
                config(MAX_AMOUNT_KEY, "2"), null, config(TAG_MAX_COUNT_KEY, "5")));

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
        assertEquals(TAG_MAX_COUNT_KEY, result.get(1).getConfigKey());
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

    // ---------- 更新：正常路径 ----------

    @Test
    void shouldUpdateCrossFieldConfigBasedOnLockedRowsAndEvictCacheAfterCommit() {
        when(systemConfigMapper.selectByConfigKeysForUpdate(anyList())).thenReturn(Arrays.asList(
                config(MIN_AMOUNT_KEY, "1"), config(MAX_AMOUNT_KEY, "2"), config(MAX_PER_TARGET_KEY, "4")));
        when(systemConfigMapper.updateValueByConfigKey(MAX_AMOUNT_KEY, "4")).thenReturn(1);
        when(systemConfigMapper.selectByConfigKey(MAX_AMOUNT_KEY))
                .thenReturn(config(MAX_AMOUNT_KEY, "4", NEW_UPDATE_TIME));

        SystemConfigVO vo = systemConfigService.update(
                updateRequest(SystemConfigKeyEnum.COIN_GIVE_MAX_AMOUNT, " 04 "));

        assertEquals(MAX_AMOUNT_KEY, vo.getConfigKey());
        assertEquals("4", vo.getConfigValue());
        assertEquals(NEW_UPDATE_TIME, vo.getUpdateTime());
        verify(systemConfigMapper).updateValueByConfigKey(MAX_AMOUNT_KEY, "4");
        verify(systemConfigCache).evictAfterCommit(MAX_AMOUNT_KEY);
        verify(systemConfigCache, never()).get(anyString());
    }

    @Test
    @SuppressWarnings("unchecked")
    void shouldLockCrossGroupInIdOrderQueryAndAllowMinAmountEqualToMaxAmount() {
        when(systemConfigMapper.selectByConfigKeysForUpdate(anyList())).thenReturn(Arrays.asList(
                config(MIN_AMOUNT_KEY, "1"), config(MAX_AMOUNT_KEY, "2"), config(MAX_PER_TARGET_KEY, "2")));
        when(systemConfigMapper.updateValueByConfigKey(MIN_AMOUNT_KEY, "2")).thenReturn(1);
        when(systemConfigMapper.selectByConfigKey(MIN_AMOUNT_KEY))
                .thenReturn(config(MIN_AMOUNT_KEY, "2", NEW_UPDATE_TIME));

        SystemConfigVO vo = systemConfigService.update(
                updateRequest(SystemConfigKeyEnum.COIN_GIVE_MIN_AMOUNT, "2"));

        assertEquals("2", vo.getConfigValue());
        ArgumentCaptor<List<String>> keysCaptor = ArgumentCaptor.forClass(List.class);
        verify(systemConfigMapper).selectByConfigKeysForUpdate(keysCaptor.capture());
        assertEquals(3, keysCaptor.getValue().size());
        assertTrue(keysCaptor.getValue().containsAll(
                Arrays.asList(MIN_AMOUNT_KEY, MAX_AMOUNT_KEY, MAX_PER_TARGET_KEY)));
        verify(systemConfigCache, never()).get(anyString());
    }

    @Test
    void shouldUpdateConfigWithoutCrossRules() {
        when(systemConfigMapper.selectByConfigKeysForUpdate(anyList()))
                .thenReturn(Collections.singletonList(config(TAG_MAX_COUNT_KEY, "5")));
        when(systemConfigMapper.updateValueByConfigKey(TAG_MAX_COUNT_KEY, "6")).thenReturn(1);
        when(systemConfigMapper.selectByConfigKey(TAG_MAX_COUNT_KEY))
                .thenReturn(config(TAG_MAX_COUNT_KEY, "6", NEW_UPDATE_TIME));

        SystemConfigVO vo = systemConfigService.update(
                updateRequest(SystemConfigKeyEnum.VIDEO_TAG_MAX_COUNT, "6"));

        assertEquals("6", vo.getConfigValue());
        assertEquals(NEW_UPDATE_TIME, vo.getUpdateTime());
        verify(systemConfigMapper).selectByConfigKeysForUpdate(Collections.singletonList(TAG_MAX_COUNT_KEY));
        verify(systemConfigCache, never()).get(anyString());
        verify(systemConfigCache).evictAfterCommit(TAG_MAX_COUNT_KEY);
    }

    @Test
    void shouldUpdateDecimalConfig() {
        when(systemConfigMapper.selectByConfigKeysForUpdate(anyList()))
                .thenReturn(Collections.singletonList(config(REGISTER_BONUS_KEY, "10.0")));
        when(systemConfigMapper.updateValueByConfigKey(REGISTER_BONUS_KEY, "5.5")).thenReturn(1);
        when(systemConfigMapper.selectByConfigKey(REGISTER_BONUS_KEY))
                .thenReturn(config(REGISTER_BONUS_KEY, "5.5", NEW_UPDATE_TIME));

        SystemConfigVO vo = systemConfigService.update(
                updateRequest(SystemConfigKeyEnum.COIN_REGISTER_BONUS, " 5.5 "));

        assertEquals("5.5", vo.getConfigValue());
        assertEquals(NEW_UPDATE_TIME, vo.getUpdateTime());
        verify(systemConfigMapper).updateValueByConfigKey(REGISTER_BONUS_KEY, "5.5");
    }

    @Test
    void shouldReturnUpdatedReloadedRowWhenReloadSucceeds() {
        when(systemConfigMapper.selectByConfigKeysForUpdate(anyList()))
                .thenReturn(Collections.singletonList(config(TAG_MAX_COUNT_KEY, "5")));
        when(systemConfigMapper.updateValueByConfigKey(TAG_MAX_COUNT_KEY, "6")).thenReturn(1);
        when(systemConfigMapper.selectByConfigKey(TAG_MAX_COUNT_KEY))
                .thenReturn(config(TAG_MAX_COUNT_KEY, "6", NEW_UPDATE_TIME));

        SystemConfigVO vo = systemConfigService.update(
                updateRequest(SystemConfigKeyEnum.VIDEO_TAG_MAX_COUNT, "6"));

        assertEquals("6", vo.getConfigValue());
        assertEquals(NEW_UPDATE_TIME, vo.getUpdateTime());
        verify(systemConfigMapper).selectByConfigKey(TAG_MAX_COUNT_KEY);
    }

    @Test
    void shouldFallbackToLockedRowWhenReloadReturnsNull() {
        when(systemConfigMapper.selectByConfigKeysForUpdate(anyList()))
                .thenReturn(Collections.singletonList(config(TAG_MAX_COUNT_KEY, "5")));
        when(systemConfigMapper.updateValueByConfigKey(TAG_MAX_COUNT_KEY, "6")).thenReturn(1);
        when(systemConfigMapper.selectByConfigKey(TAG_MAX_COUNT_KEY)).thenReturn(null);

        SystemConfigVO vo = systemConfigService.update(
                updateRequest(SystemConfigKeyEnum.VIDEO_TAG_MAX_COUNT, "6"));

        assertEquals("6", vo.getConfigValue());
        assertEquals(OLD_UPDATE_TIME, vo.getUpdateTime());
    }

    // ---------- 更新：参数校验 ----------

    @Test
    void shouldRejectNullRequestWhenUpdating() {
        assertBadRequest(() -> systemConfigService.update(null));
        verifyNoInteractions(systemConfigMapper, systemConfigCache);
    }

    @Test
    void shouldRejectNullConfigKeyWhenUpdating() {
        SystemConfigUpdateRequest request = updateRequest(SystemConfigKeyEnum.VIDEO_TAG_MAX_COUNT, "6");
        request.setConfigKey(null);

        assertBadRequest(() -> systemConfigService.update(request));
        verifyNoInteractions(systemConfigMapper, systemConfigCache);
    }

    @Test
    void shouldRejectInvalidValueWhenUpdating() {
        assertBadRequest(() -> systemConfigService.update(
                updateRequest(SystemConfigKeyEnum.COIN_GIVE_MAX_AMOUNT, "abc")));
        assertBadRequest(() -> systemConfigService.update(
                updateRequest(SystemConfigKeyEnum.COIN_GIVE_MAX_AMOUNT, "0")));
        assertBadRequest(() -> systemConfigService.update(
                updateRequest(SystemConfigKeyEnum.COIN_GIVE_MAX_AMOUNT, "101")));
        assertBadRequest(() -> systemConfigService.update(
                updateRequest(SystemConfigKeyEnum.COIN_AUTHOR_EARN_RATE, "0.12345")));
        assertBadRequest(() -> systemConfigService.update(
                updateRequest(SystemConfigKeyEnum.VIDEO_TAG_MAX_COUNT, null)));

        verifyNoInteractions(systemConfigMapper, systemConfigCache);
    }

    // ---------- 更新：跨字段约束 ----------

    @Test
    void shouldRejectWhenMinAmountGreaterThanMaxAmount() {
        when(systemConfigMapper.selectByConfigKeysForUpdate(anyList())).thenReturn(Arrays.asList(
                config(MIN_AMOUNT_KEY, "1"), config(MAX_AMOUNT_KEY, "2"), config(MAX_PER_TARGET_KEY, "2")));

        assertBadRequest(() -> systemConfigService.update(
                updateRequest(SystemConfigKeyEnum.COIN_GIVE_MIN_AMOUNT, "3")));

        verifyUpdateNotExecuted();
        verify(systemConfigCache, never()).get(anyString());
    }

    @Test
    void shouldRejectWhenMaxAmountLessThanMinAmount() {
        when(systemConfigMapper.selectByConfigKeysForUpdate(anyList())).thenReturn(Arrays.asList(
                config(MIN_AMOUNT_KEY, "3"), config(MAX_AMOUNT_KEY, "2"), config(MAX_PER_TARGET_KEY, "5")));

        assertBadRequest(() -> systemConfigService.update(
                updateRequest(SystemConfigKeyEnum.COIN_GIVE_MAX_AMOUNT, "2")));

        verifyUpdateNotExecuted();
    }

    @Test
    void shouldRejectWhenMaxAmountGreaterThanMaxCoinsPerTarget() {
        when(systemConfigMapper.selectByConfigKeysForUpdate(anyList())).thenReturn(Arrays.asList(
                config(MIN_AMOUNT_KEY, "1"), config(MAX_AMOUNT_KEY, "2"), config(MAX_PER_TARGET_KEY, "2")));

        assertBadRequest(() -> systemConfigService.update(
                updateRequest(SystemConfigKeyEnum.COIN_GIVE_MAX_AMOUNT, "5")));

        verifyUpdateNotExecuted();
    }

    @Test
    void shouldRejectWhenMaxCoinsPerTargetLessThanMaxAmount() {
        when(systemConfigMapper.selectByConfigKeysForUpdate(anyList())).thenReturn(Arrays.asList(
                config(MIN_AMOUNT_KEY, "1"), config(MAX_AMOUNT_KEY, "2"), config(MAX_PER_TARGET_KEY, "2")));

        assertBadRequest(() -> systemConfigService.update(
                updateRequest(SystemConfigKeyEnum.COIN_GIVE_MAX_COINS_PER_TARGET, "1")));

        verifyUpdateNotExecuted();
    }

    @Test
    void shouldRejectWhenMissingRelatedRowDefaultValueViolatesCrossRule() {
        when(systemConfigMapper.selectByConfigKeysForUpdate(anyList()))
                .thenReturn(Collections.singletonList(config(MIN_AMOUNT_KEY, "1")));

        assertBadRequest(() -> systemConfigService.update(
                updateRequest(SystemConfigKeyEnum.COIN_GIVE_MIN_AMOUNT, "3")));

        verifyUpdateNotExecuted();
    }

    @Test
    void shouldAllowUpdateWhenMissingRelatedRowDefaultValueSatisfiesCrossRule() {
        when(systemConfigMapper.selectByConfigKeysForUpdate(anyList()))
                .thenReturn(Collections.singletonList(config(MIN_AMOUNT_KEY, "1")));
        when(systemConfigMapper.updateValueByConfigKey(MIN_AMOUNT_KEY, "2")).thenReturn(1);
        when(systemConfigMapper.selectByConfigKey(MIN_AMOUNT_KEY))
                .thenReturn(config(MIN_AMOUNT_KEY, "2", NEW_UPDATE_TIME));

        SystemConfigVO vo = systemConfigService.update(
                updateRequest(SystemConfigKeyEnum.COIN_GIVE_MIN_AMOUNT, "2"));

        assertEquals("2", vo.getConfigValue());
        verify(systemConfigCache).evictAfterCommit(MIN_AMOUNT_KEY);
    }

    @Test
    void shouldTreatInvalidRelatedRowAsDefaultValueWhenCrossChecking() {
        when(systemConfigMapper.selectByConfigKeysForUpdate(anyList())).thenReturn(Arrays.asList(
                config(MIN_AMOUNT_KEY, "1"), config(MAX_AMOUNT_KEY, "2"),
                config(MAX_PER_TARGET_KEY, "bad")));

        assertBadRequest(() -> systemConfigService.update(
                updateRequest(SystemConfigKeyEnum.COIN_GIVE_MAX_AMOUNT, "3")));

        verifyUpdateNotExecuted();
    }

    @Test
    void shouldRejectMaxAmountWhenMissingCapRowDefaultsToTwo() {
        when(systemConfigMapper.selectByConfigKeysForUpdate(anyList())).thenReturn(Arrays.asList(
                config(MIN_AMOUNT_KEY, "1"), config(MAX_AMOUNT_KEY, "2")));

        assertBadRequest(() -> systemConfigService.update(
                updateRequest(SystemConfigKeyEnum.COIN_GIVE_MAX_AMOUNT, "3")));

        verifyUpdateNotExecuted();
    }

    // ---------- 更新：记录缺失 / 更新失败 ----------

    @Test
    void shouldThrowNotFoundWhenCurrentRowMissingFromLockedRows() {
        when(systemConfigMapper.selectByConfigKeysForUpdate(anyList()))
                .thenReturn(Collections.singletonList(config(MIN_AMOUNT_KEY, "1")));

        BizException ex = assertThrows(BizException.class, () -> systemConfigService.update(
                updateRequest(SystemConfigKeyEnum.VIDEO_TAG_MAX_COUNT, "6")));

        assertEquals(CommonErrorCodeEnum.NOT_FOUND.getCode(), ex.getCode());
        verifyUpdateNotExecuted();
    }

    @Test
    void shouldThrowNotFoundWhenLockedRowsNullOrContainNull() {
        when(systemConfigMapper.selectByConfigKeysForUpdate(anyList())).thenReturn(null);

        BizException nullEx = assertThrows(BizException.class, () -> systemConfigService.update(
                updateRequest(SystemConfigKeyEnum.VIDEO_TAG_MAX_COUNT, "6")));
        assertEquals(CommonErrorCodeEnum.NOT_FOUND.getCode(), nullEx.getCode());

        when(systemConfigMapper.selectByConfigKeysForUpdate(anyList())).thenReturn(Arrays.asList((SystemConfig) null));
        BizException nullRowEx = assertThrows(BizException.class, () -> systemConfigService.update(
                updateRequest(SystemConfigKeyEnum.VIDEO_TAG_MAX_COUNT, "6")));
        assertEquals(CommonErrorCodeEnum.NOT_FOUND.getCode(), nullRowEx.getCode());
        verifyUpdateNotExecuted();
    }

    @Test
    void shouldThrowNotFoundWhenUpdateAffectsNoRow() {
        when(systemConfigMapper.selectByConfigKeysForUpdate(anyList()))
                .thenReturn(Collections.singletonList(config(TAG_MAX_COUNT_KEY, "5")));
        when(systemConfigMapper.updateValueByConfigKey(TAG_MAX_COUNT_KEY, "6")).thenReturn(0);

        BizException ex = assertThrows(BizException.class, () -> systemConfigService.update(
                updateRequest(SystemConfigKeyEnum.VIDEO_TAG_MAX_COUNT, "6")));

        assertEquals(CommonErrorCodeEnum.NOT_FOUND.getCode(), ex.getCode());
        verify(systemConfigCache, never()).evictAfterCommit(anyString());
        verify(systemConfigMapper, never()).selectByConfigKey(anyString());
    }

    @Test
    void shouldNotEvictCacheWhenUpdateThrowsException() {
        when(systemConfigMapper.selectByConfigKeysForUpdate(anyList()))
                .thenReturn(Collections.singletonList(config(TAG_MAX_COUNT_KEY, "5")));
        when(systemConfigMapper.updateValueByConfigKey(TAG_MAX_COUNT_KEY, "6"))
                .thenThrow(new IllegalStateException("db error"));

        IllegalStateException ex = assertThrows(IllegalStateException.class, () -> systemConfigService.update(
                updateRequest(SystemConfigKeyEnum.VIDEO_TAG_MAX_COUNT, "6")));

        assertEquals("db error", ex.getMessage());
        verify(systemConfigCache, never()).evictAfterCommit(anyString());
    }

    private void verifyUpdateNotExecuted() {
        verify(systemConfigMapper, never()).updateValueByConfigKey(anyString(), anyString());
        verify(systemConfigCache, never()).evictAfterCommit(anyString());
        verify(systemConfigMapper, never()).selectByConfigKey(anyString());
    }

    private static void assertBadRequest(org.junit.jupiter.api.function.Executable executable) {
        BizException ex = assertThrows(BizException.class, executable);
        assertEquals(CommonErrorCodeEnum.BAD_REQUEST.getCode(), ex.getCode());
    }

    private static SystemConfigUpdateRequest updateRequest(SystemConfigKeyEnum configKey, String configValue) {
        SystemConfigUpdateRequest request = new SystemConfigUpdateRequest();
        request.setConfigKey(configKey);
        request.setConfigValue(configValue);
        return request;
    }

    private static SystemConfig config(String key, String value) {
        return config(key, value, OLD_UPDATE_TIME);
    }

    private static SystemConfig config(String key, String value, LocalDateTime updateTime) {
        SystemConfig config = new SystemConfig();
        config.setId(5L);
        config.setConfigKey(key);
        config.setConfigValue(value);
        config.setValueType(1);
        config.setConfigGroup("coin");
        config.setConfigName("单次投币最多硬币数");
        config.setRemark("备注");
        config.setUpdateTime(updateTime);
        return config;
    }
}
