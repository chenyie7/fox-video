package com.chenyie7.fox.service.config.api;

import java.math.BigDecimal;
import lombok.Builder;
import lombok.Getter;
import lombok.ToString;

/**
 * 投币功能参数快照：由系统配置一次解析得到，保证同一笔投币事务内使用的参数来自同一份配置快照。
 * <p>
 * 字段均使用包装类型，不可变；当投币跨字段配置约束不满足时，整组回退枚举默认值后再构造本快照。
 *
 * @author chenyie7
 * @since 2026-12-31
 */
@Getter
@ToString
public class CoinGiveConfig {

    /**
     * 单次投币最少硬币数
     */
    private final Integer minAmount;

    /**
     * 单次投币最多硬币数
     */
    private final Integer maxAmount;

    /**
     * 同一用户对同一目标累计最多可投硬币数
     */
    private final Integer maxCoinsPerTarget;

    /**
     * 作者收益比例（0~1）
     */
    private final BigDecimal earnRate;

    @Builder
    public CoinGiveConfig(Integer minAmount, Integer maxAmount, Integer maxCoinsPerTarget, BigDecimal earnRate) {
        this.minAmount = minAmount;
        this.maxAmount = maxAmount;
        this.maxCoinsPerTarget = maxCoinsPerTarget;
        this.earnRate = earnRate;
    }
}
