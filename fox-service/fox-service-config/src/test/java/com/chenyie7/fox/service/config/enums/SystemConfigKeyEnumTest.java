package com.chenyie7.fox.service.config.enums;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

/**
 * {@link SystemConfigKeyEnum} 单元测试。
 *
 * @author chenyie7
 * @since 2026-12-31
 */
class SystemConfigKeyEnumTest {

    private static final String SEED_MIGRATION = "db/migration/V20261231094930__insert_sys_config_items.sql";

    private static final Pattern SEED_ROW_PATTERN = Pattern.compile(
            "\\(\\d+, '([a-z0-9.\\-]+)', '([^']*)', (\\d+), '([a-z]+)', '([^']*)', '([^']*)'\\)");

    @Test
    void shouldHaveValidDefaultValueForEveryConfigKey() {
        for (SystemConfigKeyEnum key : SystemConfigKeyEnum.values()) {
            assertEquals(key.getDefaultValue(), key.normalize(key.getDefaultValue()), key.getKey());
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
    void shouldKeepEnumConsistentWithSeedMigrationScript() throws Exception {
        String sql;
        try (InputStream inputStream = getClass().getClassLoader().getResourceAsStream(SEED_MIGRATION)) {
            assertNotNull(inputStream, "种子迁移脚本不在 classpath: " + SEED_MIGRATION);
            sql = new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
        }
        Matcher matcher = SEED_ROW_PATTERN.matcher(sql);
        Map<String, String[]> rows = new HashMap<>();
        while (matcher.find()) {
            rows.put(matcher.group(1), new String[]{matcher.group(2), matcher.group(3),
                    matcher.group(4), matcher.group(5)});
        }

        assertEquals(SystemConfigKeyEnum.values().length, rows.size());
        for (SystemConfigKeyEnum key : SystemConfigKeyEnum.values()) {
            String[] row = rows.get(key.getKey());
            assertNotNull(row, "种子脚本缺少配置项: " + key.getKey());
            assertEquals(key.getDefaultValue(), row[0], key.getKey() + " 默认值不一致");
            assertEquals(String.valueOf(key.getValueType().getCode()), row[1], key.getKey() + " 值类型不一致");
            assertEquals(key.getGroup(), row[2], key.getKey() + " 分组不一致");
            assertEquals(key.getName(), row[3], key.getKey() + " 展示名不一致");
        }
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
    void shouldSerializeAndDeserializeConfigKeyByKeyString() throws Exception {
        JsonMapper mapper = JsonMapper.builder().build();

        assertEquals("\"coin.give.max-amount\"",
                mapper.writeValueAsString(SystemConfigKeyEnum.COIN_GIVE_MAX_AMOUNT));
        assertEquals(SystemConfigKeyEnum.COIN_GIVE_MAX_AMOUNT,
                mapper.readValue("\"coin.give.max-amount\"", SystemConfigKeyEnum.class));
        assertNull(mapper.readValue("\"unknown.key\"", SystemConfigKeyEnum.class));
    }

    @Test
    void shouldNormalizeIntRangeAndPrecision() {
        SystemConfigKeyEnum key = SystemConfigKeyEnum.COIN_GIVE_MIN_AMOUNT;

        assertEquals("1", key.normalize("1"));
        assertEquals("100", key.normalize("100"));
        assertEquals("3", key.normalize(" 03 "));
        assertNull(key.normalize("0"));
        assertNull(key.normalize("101"));
        assertNull(key.normalize("-1"));
        assertNull(key.normalize("1.5"));
        assertNull(key.normalize("abc"));
        assertNull(key.normalize("1e2"));
        assertNull(key.normalize("99999999999999999999"));
        assertNull(key.normalize("9999999999"));
        assertNull(key.normalize(""));
        assertNull(key.normalize("   "));
        assertNull(key.normalize(null));
    }

    @Test
    void shouldNormalizeDecimalScaleAndRange() {
        SystemConfigKeyEnum bonus = SystemConfigKeyEnum.COIN_REGISTER_BONUS;

        assertEquals("10.0", bonus.normalize("10.0"));
        assertEquals("0", bonus.normalize("0"));
        assertEquals("100000", bonus.normalize("100000"));
        assertEquals("1.5", bonus.normalize(" 1.5 "));
        assertEquals("0.0", bonus.normalize("0.0"));
        assertNull(bonus.normalize("10.00"));
        assertNull(bonus.normalize("100000.1"));
        assertNull(bonus.normalize("-0.1"));
        assertNull(bonus.normalize("1e1"));
        assertNull(bonus.normalize(".5"));
        assertNull(bonus.normalize("abc"));
    }

    @Test
    void shouldNormalizeEarnRateBetweenZeroAndOne() {
        SystemConfigKeyEnum rate = SystemConfigKeyEnum.COIN_AUTHOR_EARN_RATE;

        assertEquals("0", rate.normalize("0"));
        assertEquals("1", rate.normalize("1"));
        assertEquals("0.125", rate.normalize("0.125"));
        assertEquals("0.1234", rate.normalize("0.1234"));
        assertNull(rate.normalize("1.0001"));
        assertNull(rate.normalize("0.12345"));
        assertNull(rate.normalize("1.1"));
        assertNull(rate.normalize("-0.1"));
    }

    @Test
    void shouldNormalizeStringValuesWithColumnLengthLimit() {
        assertEquals("abc", SystemConfigKeyEnum.normalizeString("abc"));
        assertEquals("a".repeat(500), SystemConfigKeyEnum.normalizeString("a".repeat(500)));
        assertNull(SystemConfigKeyEnum.normalizeString(""));
        assertNull(SystemConfigKeyEnum.normalizeString("a".repeat(501)));
    }

    @Test
    void shouldNormalizeBooleanValuesCaseInsensitively() {
        assertEquals("true", SystemConfigKeyEnum.normalizeBoolean("true"));
        assertEquals("true", SystemConfigKeyEnum.normalizeBoolean("TRUE"));
        assertEquals("false", SystemConfigKeyEnum.normalizeBoolean("False"));
        assertNull(SystemConfigKeyEnum.normalizeBoolean("yes"));
        assertNull(SystemConfigKeyEnum.normalizeBoolean("1"));
        assertNull(SystemConfigKeyEnum.normalizeBoolean(""));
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
    void shouldResolveTransitiveCrossGroupKeys() {
        EnumSet<SystemConfigKeyEnum> coinGiveGroup = EnumSet.of(SystemConfigKeyEnum.COIN_GIVE_MIN_AMOUNT,
                SystemConfigKeyEnum.COIN_GIVE_MAX_AMOUNT, SystemConfigKeyEnum.COIN_GIVE_MAX_COINS_PER_TARGET);

        assertEquals(coinGiveGroup, SystemConfigKeyEnum.COIN_GIVE_MIN_AMOUNT.getCrossGroupKeys());
        assertEquals(coinGiveGroup, SystemConfigKeyEnum.COIN_GIVE_MAX_AMOUNT.getCrossGroupKeys());
        assertEquals(coinGiveGroup, SystemConfigKeyEnum.COIN_GIVE_MAX_COINS_PER_TARGET.getCrossGroupKeys());
        assertEquals(EnumSet.of(SystemConfigKeyEnum.VIDEO_TAG_MAX_COUNT),
                SystemConfigKeyEnum.VIDEO_TAG_MAX_COUNT.getCrossGroupKeys());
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
        assertEquals(Arrays.asList(SystemConfigValueTypeEnum.values()),
                Arrays.asList(SystemConfigValueTypeEnum.INT, SystemConfigValueTypeEnum.DECIMAL,
                        SystemConfigValueTypeEnum.STRING, SystemConfigValueTypeEnum.BOOLEAN));
    }

    @Test
    void shouldExposeValueTypeCodes() {
        assertEquals(1, SystemConfigValueTypeEnum.INT.getCode());
        assertEquals(2, SystemConfigValueTypeEnum.DECIMAL.getCode());
        assertEquals(3, SystemConfigValueTypeEnum.STRING.getCode());
        assertEquals(4, SystemConfigValueTypeEnum.BOOLEAN.getCode());
    }
}
