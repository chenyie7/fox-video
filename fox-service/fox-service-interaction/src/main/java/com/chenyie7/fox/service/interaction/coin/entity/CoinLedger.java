package com.chenyie7.fox.service.interaction.coin.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.chenyie7.fox.common.entity.BaseEntity;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 硬币流水，所有余额变动一行一条，金额带符号。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
@Getter
@Setter
@ToString(callSuper = true)
@TableName("fox_coin_ledger")
public class CoinLedger extends BaseEntity {

    /**
     * 余额变动所属用户
     */
    private Long userId;

    /**
     * 业务类型：REGISTER_BONUS / DAILY_LOGIN / COIN_SPEND / AUTHOR_EARN
     */
    private String bizType;

    /**
     * 带符号变动额
     */
    private BigDecimal coinAmount;

    /**
     * 投币目标类型，发放类流行为空
     */
    private String targetType;

    /**
     * 投币目标 ID，发放类流行为空
     */
    private Long targetId;

    /**
     * 对手方用户 ID：COIN_SPEND 记作者，AUTHOR_EARN 记投币人，发放类流行为空
     */
    private Long counterpartUserId;
}
