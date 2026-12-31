package com.chenyie7.fox.service.config.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * 系统配置项定义：配置键、值类型、分组、展示名、默认值、单值校验规则及跨字段约束。
 * <p>
 * 默认值与种子迁移脚本 {@code V20261231094930__insert_sys_config_items.sql} 保持一致，有单测校验一致性；
 * 读取时数据库缺行或值非法均回退默认值。
 * <p>
 * 当前预置配置项仅使用 INT / DECIMAL 类型；规范化能力同时支持 STRING（trim 后非空且不超过 config_value 列长度 500）
 * 与 BOOLEAN（true/false，忽略大小写，规范化为小写），与 sys_config.value_type 定义（1 整数 / 2 小数 / 3 字符串 / 4 布尔）一致，
 * 便于后续新增 STRING / BOOLEAN 类型配置项。
 *
 * @author chenyie7
 * @since 2026-12-31
 */
public enum SystemConfigKeyEnum {

    /**
     * 注册赠送硬币数
     */
    COIN_REGISTER_BONUS("coin.register.bonus", SystemConfigValueTypeEnum.DECIMAL, "coin", "注册赠送硬币数",
            "10.0", new BigDecimal("0"), new BigDecimal("100000"), 1),

    /**
     * 每日登录赠送硬币数
     */
    COIN_DAILY_LOGIN_BONUS("coin.daily-login.bonus", SystemConfigValueTypeEnum.DECIMAL, "coin",
            "每日登录赠送硬币数", "1.0", new BigDecimal("0"), new BigDecimal("10000"), 1),

    /**
     * 作者收益比例（0~1）
     */
    COIN_AUTHOR_EARN_RATE("coin.author.earn-rate", SystemConfigValueTypeEnum.DECIMAL, "coin", "作者收益比例",
            "0.1", new BigDecimal("0"), new BigDecimal("1"), 4),

    /**
     * 单次投币最少硬币数
     */
    COIN_GIVE_MIN_AMOUNT("coin.give.min-amount", SystemConfigValueTypeEnum.INT, "coin", "单次投币最少硬币数",
            "1", new BigDecimal("1"), new BigDecimal("100")),

    /**
     * 单次投币最多硬币数
     */
    COIN_GIVE_MAX_AMOUNT("coin.give.max-amount", SystemConfigValueTypeEnum.INT, "coin", "单次投币最多硬币数",
            "2", new BigDecimal("1"), new BigDecimal("100")),

    /**
     * 同一用户对同一目标累计最多可投硬币数
     */
    COIN_GIVE_MAX_COINS_PER_TARGET("coin.give.max-coins-per-target", SystemConfigValueTypeEnum.INT, "coin",
            "单目标累计投币上限", "2", new BigDecimal("1"), new BigDecimal("1000")),

    /**
     * 评论内容最大长度（与 fox_comment.content 列长度一致）
     */
    COMMENT_CONTENT_MAX_LENGTH("comment.content.max-length", SystemConfigValueTypeEnum.INT, "comment",
            "评论内容最大长度", "1000", new BigDecimal("1"), new BigDecimal("1000")),

    /**
     * 单稿件最大标签数
     */
    VIDEO_TAG_MAX_COUNT("video.tag.max-count", SystemConfigValueTypeEnum.INT, "video", "单稿件最大标签数",
            "5", new BigDecimal("1"), new BigDecimal("20")),

    /**
     * 单标签最大长度（与 fox_video_tag.tag_name 列长度一致）
     */
    VIDEO_TAG_MAX_LENGTH("video.tag.max-length", SystemConfigValueTypeEnum.INT, "video", "单标签最大长度",
            "20", new BigDecimal("1"), new BigDecimal("20"));

    /**
     * 整数格式：可选负号 + 数字
     */
    private static final Pattern INT_PATTERN = Pattern.compile("^-?\\d+$");

    /**
     * 小数字面量格式：可选负号 + 数字 + 可选小数部分，拒绝科学计数法与省略整数位写法
     */
    private static final Pattern DECIMAL_PATTERN = Pattern.compile("^-?\\d+(\\.\\d+)?$");

    /**
     * 字符串配置值最大长度，与 sys_config.config_value 列长度一致
     */
    private static final int STRING_MAX_LENGTH = 500;

    /**
     * int 上界，用于整数解析前的范围预检
     */
    private static final BigDecimal INT_MAX = BigDecimal.valueOf(Integer.MAX_VALUE);

    /**
     * int 下界，用于整数解析前的范围预检
     */
    private static final BigDecimal INT_MIN = BigDecimal.valueOf(Integer.MIN_VALUE);

    /**
     * 配置键（数据库 config_key 唯一键）
     */
    private final String key;

    /**
     * 值类型，决定规范化与校验方式
     */
    private final SystemConfigValueTypeEnum valueType;

    /**
     * 配置分组：coin / comment / video
     */
    private final String group;

    /**
     * 配置展示名
     */
    private final String name;

    /**
     * 枚举内默认值，数据库缺行或值非法时回退
     */
    private final String defaultValue;

    /**
     * 数值下限（含），null 表示不限制
     */
    private final BigDecimal min;

    /**
     * 数值上限（含），null 表示不限制
     */
    private final BigDecimal max;

    /**
     * 小数最大位数，仅 DECIMAL 类型生效，null 表示不限制
     */
    private final Integer maxScale;

    SystemConfigKeyEnum(String key, SystemConfigValueTypeEnum valueType, String group, String name,
                        String defaultValue, BigDecimal min, BigDecimal max, Integer maxScale) {
        this.key = key;
        this.valueType = valueType;
        this.group = group;
        this.name = name;
        this.defaultValue = defaultValue;
        this.min = min;
        this.max = max;
        this.maxScale = maxScale;
    }

    SystemConfigKeyEnum(String key, SystemConfigValueTypeEnum valueType, String group, String name,
                        String defaultValue, BigDecimal min, BigDecimal max) {
        this(key, valueType, group, name, defaultValue, min, max, null);
    }

    @JsonValue
    public String getKey() {
        return key;
    }

    public SystemConfigValueTypeEnum getValueType() {
        return valueType;
    }

    public String getGroup() {
        return group;
    }

    public String getName() {
        return name;
    }

    public String getDefaultValue() {
        return defaultValue;
    }

    /**
     * 按配置键查找枚举，未知或为空时返回 null；同时作为 JSON 反序列化入口。
     */
    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static SystemConfigKeyEnum fromKey(String key) {
        if (key == null || key.isEmpty()) {
            return null;
        }
        for (SystemConfigKeyEnum item : values()) {
            if (item.key.equals(key)) {
                return item;
            }
        }
        return null;
    }

    /**
     * 校验并规范化配置值（不抛异常）：按值类型解析，检查取值范围与小数位。
     *
     * @param rawValue 原始配置值
     * @return 规范化后的配置值（整数去掉前导零、小数保留原小数位）；非法时返回 null
     */
    public String normalize(String rawValue) {
        if (rawValue == null) {
            return null;
        }
        String trimmed = rawValue.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        switch (valueType) {
            case INT:
                return normalizeInt(trimmed);
            case DECIMAL:
                return normalizeDecimal(trimmed);
            case STRING:
                return normalizeString(trimmed);
            case BOOLEAN:
                return normalizeBoolean(trimmed);
            default:
                return null;
        }
    }

    /**
     * 返回当前配置项参与校验的跨字段约束。
     */
    public List<CrossRule> getCrossRules() {
        switch (this) {
            case COIN_GIVE_MIN_AMOUNT:
                return Collections.singletonList(new CrossRule(COIN_GIVE_MAX_AMOUNT, true));
            case COIN_GIVE_MAX_AMOUNT:
                return Arrays.asList(new CrossRule(COIN_GIVE_MIN_AMOUNT, false),
                        new CrossRule(COIN_GIVE_MAX_COINS_PER_TARGET, true));
            case COIN_GIVE_MAX_COINS_PER_TARGET:
                return Collections.singletonList(new CrossRule(COIN_GIVE_MAX_AMOUNT, false));
            default:
                return Collections.emptyList();
        }
    }

    /**
     * 返回与当前配置项通过跨字段约束直接或间接关联的全部配置项（含自身），用于加锁与整组降级校验。
     */
    public Set<SystemConfigKeyEnum> getCrossGroupKeys() {
        EnumSet<SystemConfigKeyEnum> group = EnumSet.of(this);
        List<SystemConfigKeyEnum> pending = new ArrayList<>();
        pending.add(this);
        while (!pending.isEmpty()) {
            SystemConfigKeyEnum current = pending.remove(0);
            for (CrossRule rule : current.getCrossRules()) {
                if (group.add(rule.getOtherKey())) {
                    pending.add(rule.getOtherKey());
                }
            }
        }
        return group;
    }

    private String normalizeInt(String raw) {
        if (!INT_PATTERN.matcher(raw).matches()) {
            return null;
        }
        BigDecimal value = new BigDecimal(raw);
        if (!inRange(value) || value.compareTo(INT_MAX) > 0 || value.compareTo(INT_MIN) < 0) {
            return null;
        }
        return String.valueOf(value.intValue());
    }

    private String normalizeDecimal(String raw) {
        if (!DECIMAL_PATTERN.matcher(raw).matches()) {
            return null;
        }
        BigDecimal value = new BigDecimal(raw);
        if (!inRange(value)) {
            return null;
        }
        if (maxScale != null && value.scale() > maxScale) {
            return null;
        }
        return value.toPlainString();
    }

    /**
     * 规范化字符串配置值：须为非空且长度不超过 500（与 config_value 列长度一致）。
     *
     * @param trimmed 去除首尾空白后的原始值
     * @return 规范化后的配置值，非法时返回 null
     */
    static String normalizeString(String trimmed) {
        if (trimmed.isEmpty() || trimmed.length() > STRING_MAX_LENGTH) {
            return null;
        }
        return trimmed;
    }

    /**
     * 规范化布尔配置值：仅接受 true / false（忽略大小写），返回小写形式。
     *
     * @param trimmed 去除首尾空白后的原始值
     * @return 规范化后的 "true" / "false"，非法时返回 null
     */
    static String normalizeBoolean(String trimmed) {
        if ("true".equalsIgnoreCase(trimmed)) {
            return "true";
        }
        if ("false".equalsIgnoreCase(trimmed)) {
            return "false";
        }
        return null;
    }

    private boolean inRange(BigDecimal value) {
        if (min != null && value.compareTo(min) < 0) {
            return false;
        }
        return max == null || value.compareTo(max) <= 0;
    }

    /**
     * 跨字段约束：当前配置项与另一配置项之间的大小关系。
     */
    public static final class CrossRule {

        /**
         * 关联的另一配置项
         */
        private final SystemConfigKeyEnum otherKey;

        /**
         * true 表示当前配置值须小于等于另一配置值，false 表示须大于等于
         */
        private final boolean selfLessOrEqual;

        public CrossRule(SystemConfigKeyEnum otherKey, boolean selfLessOrEqual) {
            this.otherKey = otherKey;
            this.selfLessOrEqual = selfLessOrEqual;
        }

        public SystemConfigKeyEnum getOtherKey() {
            return otherKey;
        }

        /**
         * 是否当前配置值须小于等于另一配置值。
         */
        public boolean isSelfLessOrEqual() {
            return selfLessOrEqual;
        }
    }
}
