package com.chenyie7.fox.service.interaction.coin.vo;

import com.chenyie7.fox.service.interaction.coin.entity.CoinLedger;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 硬币流水条目。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
@Getter
@Setter
@ToString
public class CoinLedgerVO {

    /**
     * 流水 ID
     */
    private Long id;

    /**
     * 业务类型
     */
    private String bizType;

    /**
     * 带符号变动额
     */
    private BigDecimal coinAmount;

    /**
     * 投币目标类型
     */
    private String targetType;

    /**
     * 投币目标 ID
     */
    private Long targetId;

    /**
     * 对手方用户 ID
     */
    private Long counterpartUserId;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    /**
     * 从流水实体转换。
     */
    public static CoinLedgerVO from(CoinLedger ledger) {
        CoinLedgerVO vo = new CoinLedgerVO();
        vo.setId(ledger.getId());
        vo.setBizType(ledger.getBizType());
        vo.setCoinAmount(ledger.getCoinAmount());
        vo.setTargetType(ledger.getTargetType());
        vo.setTargetId(ledger.getTargetId());
        vo.setCounterpartUserId(ledger.getCounterpartUserId());
        vo.setCreateTime(ledger.getCreateTime());
        return vo;
    }
}
