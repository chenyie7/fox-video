package com.chenyie7.fox.service.config.service;

import com.chenyie7.fox.common.exception.BizException;
import com.chenyie7.fox.common.exception.CommonErrorCodeEnum;
import com.chenyie7.fox.service.config.cache.SystemConfigCache;
import com.chenyie7.fox.service.config.dto.SystemConfigUpdateRequest;
import com.chenyie7.fox.service.config.entity.SystemConfig;
import com.chenyie7.fox.service.config.enums.SystemConfigKeyEnum;
import com.chenyie7.fox.service.config.enums.SystemConfigValueTypeEnum;
import com.chenyie7.fox.service.config.mapper.SystemConfigMapper;
import com.chenyie7.fox.service.config.vo.SystemConfigVO;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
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
public class SystemConfigService {

    private final SystemConfigMapper systemConfigMapper;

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
    public int getInt(SystemConfigKeyEnum key) {
        requireType(key, SystemConfigValueTypeEnum.INT);
        return Integer.parseInt(resolveRawValue(key));
    }

    /**
     * 读取小数配置，缓存优先，未命中查库回填；缺行或值非法回退默认值。
     */
    public BigDecimal getDecimal(SystemConfigKeyEnum key) {
        requireType(key, SystemConfigValueTypeEnum.DECIMAL);
        return new BigDecimal(resolveRawValue(key));
    }

    /**
     * 读取字符串配置，缓存优先，未命中查库回填；缺行或值非法回退默认值。
     */
    public String getString(SystemConfigKeyEnum key) {
        requireType(key, SystemConfigValueTypeEnum.STRING);
        return resolveRawValue(key);
    }

    /**
     * 读取布尔配置，缓存优先，未命中查库回填；缺行或值非法回退默认值。
     */
    public boolean getBoolean(SystemConfigKeyEnum key) {
        requireType(key, SystemConfigValueTypeEnum.BOOLEAN);
        return Boolean.parseBoolean(resolveRawValue(key));
    }

    /**
     * 更新已有配置项的值：按配置项类型校验取值范围/小数位及跨字段约束，非法抛参数错误；
     * 更新数据库后在事务提交后删除缓存。
     */
    @Transactional(rollbackFor = Exception.class)
    public SystemConfigVO update(SystemConfigUpdateRequest request) {
        if (request == null) {
            throw new BizException(CommonErrorCodeEnum.BAD_REQUEST);
        }
        SystemConfigKeyEnum key = SystemConfigKeyEnum.fromKey(StringUtils.trimToNull(request.getConfigKey()));
        if (key == null) {
            throw new BizException(CommonErrorCodeEnum.BAD_REQUEST);
        }
        String normalizedValue = key.validateAndNormalize(request.getConfigValue());
        validateCrossRules(key, normalizedValue);
        SystemConfig existing = systemConfigMapper.selectByConfigKey(key.getKey());
        if (existing == null) {
            throw new BizException(CommonErrorCodeEnum.NOT_FOUND);
        }
        int updated = systemConfigMapper.updateValueByConfigKey(key.getKey(), normalizedValue);
        if (updated == 0) {
            throw new BizException(CommonErrorCodeEnum.NOT_FOUND);
        }
        systemConfigCache.evictAfterCommit(key.getKey());
        existing.setConfigValue(normalizedValue);
        existing.setUpdateTime(LocalDateTime.now());
        return SystemConfigVO.from(existing);
    }

    private String resolveRawValue(SystemConfigKeyEnum key) {
        String configKey = key.getKey();
        String cached = systemConfigCache.get(configKey);
        if (cached != null) {
            try {
                return key.validateAndNormalize(cached);
            } catch (BizException ex) {
                log.warn("系统配置缓存值非法，忽略缓存并查询数据库, key={}, value={}", configKey, cached);
            }
        }
        SystemConfig config = systemConfigMapper.selectByConfigKey(configKey);
        if (config == null) {
            log.warn("系统配置缺失，使用默认值, key={}, defaultValue={}", configKey, key.getDefaultValue());
            return key.getDefaultValue();
        }
        String dbValue = config.getConfigValue();
        try {
            String normalized = key.validateAndNormalize(dbValue);
            systemConfigCache.put(configKey, normalized);
            return normalized;
        } catch (BizException ex) {
            log.warn("系统配置值非法，使用默认值, key={}, value={}, defaultValue={}",
                    configKey, dbValue, key.getDefaultValue());
            return key.getDefaultValue();
        }
    }

    private void validateCrossRules(SystemConfigKeyEnum key, String normalizedValue) {
        List<SystemConfigKeyEnum.CrossRule> rules = key.getCrossRules();
        if (rules.isEmpty()) {
            return;
        }
        int candidate = Integer.parseInt(normalizedValue);
        for (SystemConfigKeyEnum.CrossRule rule : rules) {
            int otherValue = getInt(rule.getOtherKey());
            boolean violated = rule.isSelfLessOrEqual() ? candidate > otherValue : candidate < otherValue;
            if (violated) {
                log.warn("系统配置跨字段校验失败, key={}, value={}, otherKey={}, otherValue={}",
                        key.getKey(), candidate, rule.getOtherKey().getKey(), otherValue);
                throw new BizException(CommonErrorCodeEnum.BAD_REQUEST);
            }
        }
    }

    private static void requireType(SystemConfigKeyEnum key, SystemConfigValueTypeEnum expectedType) {
        Objects.requireNonNull(key, "key 不能为空");
        if (key.getValueType() != expectedType) {
            throw new IllegalArgumentException("配置项类型不匹配, key=" + key.getKey()
                    + ", expectedType=" + expectedType.name() + ", actualType=" + key.getValueType().name());
        }
    }
}
