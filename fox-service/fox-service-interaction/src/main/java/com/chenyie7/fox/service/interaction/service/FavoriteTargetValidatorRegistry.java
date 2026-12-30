package com.chenyie7.fox.service.interaction.service;

import com.chenyie7.fox.service.interaction.api.FavoriteTargetValidator;
import com.chenyie7.fox.service.interaction.enums.FavoriteTargetTypeEnum;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 收藏目标校验器注册表。未注册校验器或校验失败时均视为目标不存在。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
@Slf4j
@Component
public class FavoriteTargetValidatorRegistry {

    private final Map<FavoriteTargetTypeEnum, FavoriteTargetValidator> validators;

    public FavoriteTargetValidatorRegistry(List<FavoriteTargetValidator> validators) {
        Map<FavoriteTargetTypeEnum, FavoriteTargetValidator> registered = new EnumMap<>(FavoriteTargetTypeEnum.class);
        if (validators != null) {
            for (FavoriteTargetValidator validator : validators) {
                if (validator == null || validator.targetType() == null) {
                    continue;
                }
                FavoriteTargetValidator previous = registered.putIfAbsent(validator.targetType(), validator);
                if (previous != null) {
                    log.warn("收藏目标校验器重复注册, targetType={}, existing={}, duplicate={}",
                            validator.targetType(), previous.getClass().getName(), validator.getClass().getName());
                }
            }
        }
        this.validators = registered;
    }

    /**
     * 目标是否可收藏。未注册校验器、校验返回 false 或校验抛异常时均返回 false。
     */
    public boolean isFavoritable(FavoriteTargetTypeEnum type, Long targetId) {
        if (type == null || targetId == null) {
            return false;
        }
        FavoriteTargetValidator validator = validators.get(type);
        if (validator == null) {
            return false;
        }
        try {
            return validator.isFavoritable(targetId);
        } catch (RuntimeException ex) {
            log.warn("收藏目标校验失败, targetType={}, targetId={}", type, targetId, ex);
            return false;
        }
    }
}
