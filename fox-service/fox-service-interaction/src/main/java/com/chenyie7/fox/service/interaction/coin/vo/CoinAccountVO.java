package com.chenyie7.fox.service.interaction.coin.vo;

import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 硬币账户信息。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
@Getter
@Setter
@ToString
public class CoinAccountVO {

    /**
     * 硬币余额
     */
    private BigDecimal coinBalance;
}
