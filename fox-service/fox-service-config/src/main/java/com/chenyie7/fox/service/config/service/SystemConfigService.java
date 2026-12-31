package com.chenyie7.fox.service.config.service;

import com.chenyie7.fox.common.exception.BizException;
import com.chenyie7.fox.common.exception.CommonErrorCodeEnum;
import com.chenyie7.fox.service.config.api.CoinGiveConfig;
import com.chenyie7.fox.service.config.api.SystemConfigApi;
import com.chenyie7.fox.service.config.cache.SystemConfigCache;
import com.chenyie7.fox.service.config.dto.SystemConfigUpdateRequest;
import com.chenyie7.fox.service.config.entity.SystemConfig;
import com.chenyie7.fox.service.config.enums.SystemConfigKeyEnum;
import com.chenyie7.fox.service.config.enums.SystemConfigValueTypeEnum;
import com.chenyie7.fox.service.config.mapper.SystemConfigMapper;
import com.chenyie7.fox.service.config.vo.SystemConfigVO;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 系统配置服务：类型化读取（缓存优先、查库回填、缺行或值非法回退默认值）与管理端查询/更新。
 *
 * @author chenyie7
 * @since 2026-12-31
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SystemConfigService implements SystemConfigApi {

    /**
     * 系统配置 Mapper
     */
    private final SystemConfigMapper systemConfigMapper;

    /**
     * 系统配置缓存
     */
    private final SystemConfigCache systemConfigCache;

    /**
     * 查询配置项列表，可按分组过滤，按分组、ID 升序排列。
     */
    public List<SystemConfigVO> list(String group) {
        String normalizedGroup = StringUtils.trimToNull(group);
        List<SystemConfig> configs = systemConfigMapper.selectListByGroup(normalizedGroup);
        List<SystemConfigVO> result = new ArrayList<>(configs == null ? 0 : configs.size());
        if (configs != null) {
            for (SystemConfig config : configs) {
                if (config != null) {
                    result.add(SystemConfigVO.from(config));
                }
            }
        }
        return result;
    }

    /**
     * 读取整数配置，缓存优先，未命中查库回填；缺行或值非法回退默认值。
     */
    @Override
    public int getInt(SystemConfigKeyEnum key) {
        requireType(key, SystemConfigValueTypeEnum.INT);
        return Integer.parseInt(resolveRawValue(key));
    }

    /**
     * 读取小数配置，缓存优先，未命中查库回填；缺行或值非法回退默认值。
     */
    @Override
    public BigDecimal getDecimal(SystemConfigKeyEnum key) {
        requireType(key, SystemConfigValueTypeEnum.DECIMAL);
        return new BigDecimal(resolveRawValue(key));
    }

    /**
     * 读取投币参数快照：一次解析投币跨字段组（单次上下限、单目标累计上限）与作者收益比例，
     * 组内任一跨字段约束不满足时投币限额整组回退枚举默认值。
     */
    @Override
    public CoinGiveConfig getCoinGiveConfig() {
        Map<SystemConfigKeyEnum, String> giveValues =
                resolveCrossGroupOrDefaults(SystemConfigKeyEnum.COIN_GIVE_MIN_AMOUNT);
        String earnRate = resolveSingleValue(SystemConfigKeyEnum.COIN_AUTHOR_EARN_RATE);
        return CoinGiveConfig.builder()
                .minAmount(Integer.valueOf(giveValues.get(SystemConfigKeyEnum.COIN_GIVE_MIN_AMOUNT)))
                .maxAmount(Integer.valueOf(giveValues.get(SystemConfigKeyEnum.COIN_GIVE_MAX_AMOUNT)))
                .maxCoinsPerTarget(Integer.valueOf(
                        giveValues.get(SystemConfigKeyEnum.COIN_GIVE_MAX_COINS_PER_TARGET)))
                .earnRate(new BigDecimal(earnRate))
                .build();
    }

    /**
     * 更新已有配置项的值：事务内按 ID 顺序锁定当前项及其跨字段关联项，基于锁定行的数据库值校验单值与跨字段约束，
     * 非法抛参数错误；更新数据库后在事务提交后删除缓存，并重新查询返回落库结果。
     */
    @Transactional(rollbackFor = Exception.class)
    public SystemConfigVO update(SystemConfigUpdateRequest request) {
        if (request == null) {
            throw new BizException(CommonErrorCodeEnum.BAD_REQUEST);
        }
        SystemConfigKeyEnum key = request.getConfigKey();
        if (key == null) {
            throw new BizException(CommonErrorCodeEnum.BAD_REQUEST);
        }
        String normalizedValue = key.normalize(request.getConfigValue());
        if (normalizedValue == null) {
            throw new BizException(CommonErrorCodeEnum.BAD_REQUEST);
        }
        Map<String, SystemConfig> lockedRows = lockConfigRows(key);
        SystemConfig existing = lockedRows.get(key.getKey());
        if (existing == null) {
            throw new BizException(CommonErrorCodeEnum.NOT_FOUND);
        }
        validateCrossRules(key, normalizedValue, lockedRows);
        int updated = systemConfigMapper.updateValueByConfigKey(key.getKey(), normalizedValue);
        if (updated == 0) {
            throw new BizException(CommonErrorCodeEnum.NOT_FOUND);
        }
        systemConfigCache.evictAfterCommit(key.getKey());
        SystemConfig latest = systemConfigMapper.selectByConfigKey(key.getKey());
        if (latest == null) {
            existing.setConfigValue(normalizedValue);
            return SystemConfigVO.from(existing);
        }
        return SystemConfigVO.from(latest);
    }

    /**
     * 按配置键锁定当前项及跨字段关联项（按 ID 升序加行锁，避免并发更新产生违反跨字段约束的结果）。
     */
    private Map<String, SystemConfig> lockConfigRows(SystemConfigKeyEnum key) {
        List<String> configKeys = new ArrayList<>();
        for (SystemConfigKeyEnum item : key.getCrossGroupKeys()) {
            configKeys.add(item.getKey());
        }
        List<SystemConfig> rows = systemConfigMapper.selectByConfigKeysForUpdate(configKeys);
        Map<String, SystemConfig> result = new HashMap<>();
        if (rows != null) {
            for (SystemConfig row : rows) {
                if (row != null && row.getConfigKey() != null) {
                    result.put(row.getConfigKey(), row);
                }
            }
        }
        return result;
    }

    /**
     * 跨字段校验：候选值按 BigDecimal 与锁定行的数据库值比较；关联行缺失或非法时按枚举默认值参与比较。
     */
    private void validateCrossRules(SystemConfigKeyEnum key, String normalizedValue,
                                    Map<String, SystemConfig> lockedRows) {
        List<SystemConfigKeyEnum.CrossRule> rules = key.getCrossRules();
        if (rules.isEmpty()) {
            return;
        }
        BigDecimal candidate = toNumeric(key, normalizedValue);
        for (SystemConfigKeyEnum.CrossRule rule : rules) {
            SystemConfigKeyEnum otherKey = rule.getOtherKey();
            BigDecimal otherValue = resolveLockedNumeric(otherKey, lockedRows);
            int comparison = candidate.compareTo(otherValue);
            boolean violated = rule.isSelfLessOrEqual() ? comparison > 0 : comparison < 0;
            if (violated) {
                log.warn("系统配置跨字段校验失败, key={}, value={}, otherKey={}, otherValue={}",
                        key.getKey(), normalizedValue, otherKey.getKey(), otherValue.toPlainString());
                throw new BizException(CommonErrorCodeEnum.BAD_REQUEST);
            }
        }
    }

    private BigDecimal resolveLockedNumeric(SystemConfigKeyEnum key, Map<String, SystemConfig> lockedRows) {
        SystemConfig row = lockedRows.get(key.getKey());
        String normalized = row == null ? null : key.normalize(row.getConfigValue());
        if (normalized == null) {
            log.warn("关联系统配置行缺失或值非法，跨字段校验按默认值处理, key={}, defaultValue={}",
                    key.getKey(), key.getDefaultValue());
            normalized = key.getDefaultValue();
        }
        return toNumeric(key, normalized);
    }

    private String resolveRawValue(SystemConfigKeyEnum key) {
        if (!key.getCrossRules().isEmpty()) {
            return resolveCrossCheckedValue(key);
        }
        return resolveSingleValue(key);
    }

    /**
     * 读取带跨字段约束的配置：整组解析后若违反任一跨字段约束，则整组回退枚举默认值，避免降级后业务参数不可用。
     */
    private String resolveCrossCheckedValue(SystemConfigKeyEnum key) {
        return resolveCrossGroupOrDefaults(key).get(key);
    }

    /**
     * 解析带跨字段约束的整组配置：逐个解析组内配置项后校验组内全部跨字段规则，
     * 若任一约束不满足则整组回退枚举默认值。
     */
    private Map<SystemConfigKeyEnum, String> resolveCrossGroupOrDefaults(SystemConfigKeyEnum key) {
        Map<SystemConfigKeyEnum, String> resolvedValues = new EnumMap<>(SystemConfigKeyEnum.class);
        for (SystemConfigKeyEnum item : key.getCrossGroupKeys()) {
            resolvedValues.put(item, resolveSingleValue(item));
        }
        for (Map.Entry<SystemConfigKeyEnum, String> entry : resolvedValues.entrySet()) {
            SystemConfigKeyEnum item = entry.getKey();
            BigDecimal left = toNumeric(item, entry.getValue());
            for (SystemConfigKeyEnum.CrossRule rule : item.getCrossRules()) {
                BigDecimal right = toNumeric(rule.getOtherKey(), resolvedValues.get(rule.getOtherKey()));
                int comparison = left.compareTo(right);
                if (rule.isSelfLessOrEqual() ? comparison > 0 : comparison < 0) {
                    log.warn("系统配置跨字段约束不满足，整组回退默认值, requestedKey={}, violatedKey={}, otherKey={}",
                            key.getKey(), item.getKey(), rule.getOtherKey().getKey());
                    Map<SystemConfigKeyEnum, String> defaults = new EnumMap<>(SystemConfigKeyEnum.class);
                    for (SystemConfigKeyEnum groupKey : key.getCrossGroupKeys()) {
                        defaults.put(groupKey, groupKey.getDefaultValue());
                    }
                    return defaults;
                }
            }
        }
        return resolvedValues;
    }

    /**
     * 解析单个配置原始值：缓存命中且合法直接返回；缓存值非法时回源数据库，数据库合法则回填缓存；
     * 数据库缺失或值非法时回退默认值，若存在非法缓存同时驱逐该缓存 key。
     */
    private String resolveSingleValue(SystemConfigKeyEnum key) {
        String configKey = key.getKey();
        String cached = systemConfigCache.get(configKey);
        if (cached != null) {
            String normalizedCache = key.normalize(cached);
            if (normalizedCache != null) {
                return normalizedCache;
            }
            log.warn("系统配置缓存值非法，忽略缓存并查询数据库, key={}, value={}", configKey, cached);
        }
        SystemConfig config = systemConfigMapper.selectByConfigKey(configKey);
        if (config == null) {
            log.warn("系统配置缺失，使用默认值, key={}, defaultValue={}", configKey, key.getDefaultValue());
            evictDirtyCache(configKey, cached);
            return key.getDefaultValue();
        }
        String dbValue = config.getConfigValue();
        String normalized = key.normalize(dbValue);
        if (normalized == null) {
            log.warn("系统配置值非法，使用默认值, key={}, value={}, defaultValue={}",
                    configKey, dbValue, key.getDefaultValue());
            evictDirtyCache(configKey, cached);
            return key.getDefaultValue();
        }
        systemConfigCache.put(configKey, normalized);
        return normalized;
    }

    private void evictDirtyCache(String configKey, String cached) {
        if (cached != null) {
            systemConfigCache.evict(configKey);
        }
    }

    private static BigDecimal toNumeric(SystemConfigKeyEnum key, String normalizedValue) {
        SystemConfigValueTypeEnum type = key.getValueType();
        if (type != SystemConfigValueTypeEnum.INT && type != SystemConfigValueTypeEnum.DECIMAL) {
            throw new IllegalStateException("跨字段校验仅支持整数/小数类型配置, key=" + key.getKey());
        }
        return new BigDecimal(normalizedValue);
    }

    private static void requireType(SystemConfigKeyEnum key, SystemConfigValueTypeEnum expectedType) {
        Objects.requireNonNull(key, "key 不能为空");
        if (key.getValueType() != expectedType) {
            throw new IllegalArgumentException("配置项类型不匹配, key=" + key.getKey()
                    + ", expectedType=" + expectedType.name() + ", actualType=" + key.getValueType().name());
        }
    }
}
