package com.chenyie7.fox.service.interaction.api;

import com.chenyie7.fox.common.exception.BizException;
import com.chenyie7.fox.service.interaction.constant.LikeTargetTypeEnum;
import com.chenyie7.fox.service.interaction.exception.LikeErrorCodeEnum;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * 点赞目标校验器注册表：按目标类型路由到对应业务模块的校验实现。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
@Component
public class LikeTargetValidatorRegistry {

    private final Map<LikeTargetTypeEnum, LikeTargetValidator> validators;

    @Autowired
    public LikeTargetValidatorRegistry(ObjectProvider<LikeTargetValidator> validatorProvider) {
        this(validatorProvider.orderedStream().collect(Collectors.toList()));
    }

    /**
     * 直接使用校验器列表构造，供单元测试与手动注册使用。
     */
    public LikeTargetValidatorRegistry(List<LikeTargetValidator> validatorList) {
        Map<LikeTargetTypeEnum, LikeTargetValidator> map = new EnumMap<>(LikeTargetTypeEnum.class);
        if (validatorList != null) {
            for (LikeTargetValidator validator : validatorList) {
                if (validator == null) {
                    continue;
                }
                LikeTargetTypeEnum targetType = validator.targetType();
                if (targetType == null) {
                    throw new IllegalStateException("点赞目标校验器缺少目标类型");
                }
                LikeTargetValidator previous = map.putIfAbsent(targetType, validator);
                if (previous != null) {
                    throw new IllegalStateException("重复注册点赞目标校验器: " + targetType);
                }
            }
        }
        this.validators = Collections.unmodifiableMap(map);
    }

    /**
     * 获取目标类型对应的校验器；未注册时抛出业务异常。
     */
    public LikeTargetValidator require(LikeTargetTypeEnum targetType) {
        LikeTargetValidator validator = targetType == null ? null : validators.get(targetType);
        if (validator == null) {
            throw new BizException(LikeErrorCodeEnum.TARGET_TYPE_NOT_SUPPORTED);
        }
        return validator;
    }
}
