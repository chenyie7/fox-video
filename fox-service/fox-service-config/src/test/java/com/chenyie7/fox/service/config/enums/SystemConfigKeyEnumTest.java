package com.chenyie7.fox.service.config.enums;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.chenyie7.fox.common.exception.BizException;
import com.chenyie7.fox.common.exception.CommonErrorCodeEnum;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * {@link SystemConfigKeyEnum} 单元测试。
 *
 * @author chenyie7
 * @since 2026-12-31
 */
class SystemConfigKeyEnumTest {

    @Test
    void shouldHaveValidDefaultValueForEveryConfigKey() {
        for (SystemConfigKeyEnum key : SystemConfigKeyEnum.values()) {
            assertDoesNotThrow(() -> key.validateAndNormalize(key.getDefaultValue()), key.getKey());
        }
        assertEquals("10.0", SystemConfigKeyEnum.COIN_REGISTER_BONUS.getDefaultValue());
        assertEquals("1.0", SystemConfigKeyEnum.COIN_DAILY_LOGIN_BONUS.getDefaultValue());
        assertEquals("0.1", SystemConfigKeyEnum.COIN_AUTHOR_EARN_RATE.getDefaultValue());
        assertEquals("1", SystemConfigKeyEnum.COIN_GIVE_MIN_AMOUNT.getDefaultValue());
        assertEquals("2", SystemConfigKeyEnum.COIN_GIVE_MAX_AMOUNT.getDefaultValue());
        assertEquals("2", SystemConfigKeyEnum.COIN_GIVE_MAX_COINS_PER_TARGET.getDefaultValue());
        assertEquals("1000", SystemConfigKeyEnum.COMMENT_CONTENT_MAX_LENGTH.getDefaultValue());
        assertEquals("5", SystemConfigKeyEnum.VIDEO_TAG_MAX_COUNT.getDefaultValue());
        assertEquals("20", SystemConfigKeyEnum.VIDEO_TAG_MAX_LENGTH.getDefaultValue());
    }

    @Test
    void shouldFindConfigKeyByKey() {
        assertEquals(SystemConfigKeyEnum.COIN_GIVE_MAX_AMOUNT,
                SystemConfigKeyEnum.fromKey("coin.give.max-amount"));
        assertEquals(SystemConfigKeyEnum.VIDEO_TAG_MAX_LENGTH,
                SystemConfigKeyEnum.fromKey("video.tag.max-length"));
        assertNull(SystemConfigKeyEnum.fromKey("unknown.key"));
        assertNull(SystemConfigKeyEnum.fromKey(null));
        assertNull(SystemConfigKeyEnum.fromKey(""));
    }

    @Test
    void shouldValidateIntRangeAndNormalize() {
        SystemConfigKeyEnum key = SystemConfigKeyEnum.COIN_GIVE_MIN_AMOUNT;

        assertEquals("1", key.validateAndNormalize("1"));
        assertEquals("100", key.validateAndNormalize("100"));
        assertEquals("3", key.validateAndNormalize(" 03 "));
        assertBadRequest(() -> key.validateAndNormalize("0"));
        assertBadRequest(() -> key.validateAndNormalize("101"));
        assertBadRequest(() -> key.validateAndNormalize("-1"));
        assertBadRequest(() -> key.validateAndNormalize("1.5"));
        assertBadRequest(() -> key.validateAndNormalize("abc"));
        assertBadRequest(() -> key.validateAndNormalize("1e2"));
        assertBadRequest(() -> key.validateAndNormalize("99999999999999999999"));
        assertBadRequest(() -> key.validateAndNormalize(""));
        assertBadRequest(() -> key.validateAndNormalize("   "));
        assertBadRequest(() -> key.validateAndNormalize(null));
    }

    @Test
    void shouldValidateDecimalScaleAndRange() {
        SystemConfigKeyEnum bonus = SystemConfigKeyEnum.COIN_REGISTER_BONUS;

        assertEquals("10.0", bonus.validateAndNormalize("10.0"));
        assertEquals("0", bonus.validateAndNormalize("0"));
        assertEquals("100000", bonus.validateAndNormalize("100000"));
        assertEquals("1.5", bonus.validateAndNormalize(" 1.5 "));
        assertEquals("0.0", bonus.validateAndNormalize("0.0"));
        assertBadRequest(() -> bonus.validateAndNormalize("10.00"));
        assertBadRequest(() -> bonus.validateAndNormalize("100000.1"));
        assertBadRequest(() -> bonus.validateAndNormalize("-0.1"));
        assertBadRequest(() -> bonus.validateAndNormalize("1e1"));
        assertBadRequest(() -> bonus.validateAndNormalize(".5"));
        assertBadRequest(() -> bonus.validateAndNormalize("abc"));
    }

    @Test
    void shouldValidateEarnRateBetweenZeroAndOne() {
        SystemConfigKeyEnum rate = SystemConfigKeyEnum.COIN_AUTHOR_EARN_RATE;

        assertEquals("0", rate.validateAndNormalize("0"));
        assertEquals("1", rate.validateAndNormalize("1"));
        assertEquals("0.125", rate.validateAndNormalize("0.125"));
        assertEquals("0.1234", rate.validateAndNormalize("0.1234"));
        assertBadRequest(() -> rate.validateAndNormalize("1.0001"));
        assertBadRequest(() -> rate.validateAndNormalize("0.12345"));
        assertBadRequest(() -> rate.validateAndNormalize("1.1"));
        assertBadRequest(() -> rate.validateAndNormalize("-0.1"));
    }

    @Test
    void shouldDescribeCrossRules() {
        List<SystemConfigKeyEnum.CrossRule> minRules =
                SystemConfigKeyEnum.COIN_GIVE_MIN_AMOUNT.getCrossRules();
        assertEquals(1, minRules.size());
        assertEquals(SystemConfigKeyEnum.COIN_GIVE_MAX_AMOUNT, minRules.get(0).getOtherKey());
        assertTrue(minRules.get(0).isSelfLessOrEqual());

        List<SystemConfigKeyEnum.CrossRule> maxRules =
                SystemConfigKeyEnum.COIN_GIVE_MAX_AMOUNT.getCrossRules();
        assertEquals(2, maxRules.size());
        assertEquals(SystemConfigKeyEnum.COIN_GIVE_MIN_AMOUNT, maxRules.get(0).getOtherKey());
        assertFalse(maxRules.get(0).isSelfLessOrEqual());
        assertEquals(SystemConfigKeyEnum.COIN_GIVE_MAX_COINS_PER_TARGET, maxRules.get(1).getOtherKey());
        assertTrue(maxRules.get(1).isSelfLessOrEqual());

        List<SystemConfigKeyEnum.CrossRule> perTargetRules =
                SystemConfigKeyEnum.COIN_GIVE_MAX_COINS_PER_TARGET.getCrossRules();
        assertEquals(1, perTargetRules.size());
        assertEquals(SystemConfigKeyEnum.COIN_GIVE_MAX_AMOUNT, perTargetRules.get(0).getOtherKey());
        assertFalse(perTargetRules.get(0).isSelfLessOrEqual());

        assertEquals(Collections.emptyList(), SystemConfigKeyEnum.COMMENT_CONTENT_MAX_LENGTH.getCrossRules());
        assertEquals(Collections.emptyList(), SystemConfigKeyEnum.COIN_REGISTER_BONUS.getCrossRules());
    }

    @Test
    void shouldExposeConfigMetadata() {
        SystemConfigKeyEnum key = SystemConfigKeyEnum.COMMENT_CONTENT_MAX_LENGTH;

        assertEquals("comment.content.max-length", key.getKey());
        assertEquals(SystemConfigValueTypeEnum.INT, key.getValueType());
        assertEquals("comment", key.getGroup());
        assertEquals("评论内容最大长度", key.getName());
        assertEquals(SystemConfigValueTypeEnum.DECIMAL,
                SystemConfigKeyEnum.COIN_REGISTER_BONUS.getValueType());
    }

    @Test
    void shouldResolveValueTypeFromCode() {
        assertEquals(SystemConfigValueTypeEnum.INT, SystemConfigValueTypeEnum.fromCode(1));
        assertEquals(SystemConfigValueTypeEnum.DECIMAL, SystemConfigValueTypeEnum.fromCode(2));
        assertEquals(SystemConfigValueTypeEnum.STRING, SystemConfigValueTypeEnum.fromCode(3));
        assertEquals(SystemConfigValueTypeEnum.BOOLEAN, SystemConfigValueTypeEnum.fromCode(4));
        assertNull(SystemConfigValueTypeEnum.fromCode(5));
        assertNull(SystemConfigValueTypeEnum.fromCode(null));
        assertEquals(1, SystemConfigValueTypeEnum.INT.getCode());
        assertEquals("整数", SystemConfigValueTypeEnum.INT.getDescription());
    }

    private static void assertBadRequest(org.junit.jupiter.api.function.Executable executable) {
        BizException ex = assertThrows(BizException.class, executable);
        assertEquals(CommonErrorCodeEnum.BAD_REQUEST.getCode(), ex.getCode());
    }
}
