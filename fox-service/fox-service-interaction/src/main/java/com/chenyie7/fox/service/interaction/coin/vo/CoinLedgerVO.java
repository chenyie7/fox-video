package com.chenyie7.fox.service.interaction.coin.vo;

import com.chenyie7.fox.service.interaction.coin.entity.CoinLedger;
import io.swagger.v3.oas.annotations.media.Schema;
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
@Schema(description = "硬币流水条目")
public class CoinLedgerVO {

    /**
     * 流水 ID
     */
    @Schema(description = "流水 ID", example = "10001", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long id;

    /**
     * 业务类型
     */
    @Schema(description = "业务类型：REGISTER_BONUS（注册赠送）、DAILY_LOGIN（每日登录赠送）、COIN_SPEND（投币支出）、AUTHOR_EARN（作者收益）",
            example = "COIN_SPEND", requiredMode = Schema.RequiredMode.REQUIRED)
    private String bizType;

    /**
     * 带符号变动额
     */
    @Schema(description = "带符号变动额，保留 1 位小数；支出为负、收入为正", example = "-2.0",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private BigDecimal coinAmount;

    /**
     * 投币目标类型
     */
    @Schema(description = "投币目标类型（如 VIDEO）；可空，注册赠送、每日登录赠送等发放类流水为 null", example = "VIDEO",
            requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    private String targetType;

    /**
     * 投币目标 ID
     */
    @Schema(description = "投币目标 ID；可空，发放类流水为 null", example = "10001",
            requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    private Long targetId;

    /**
     * 对手方用户 ID
     */
    @Schema(description = "对手方用户 ID：COIN_SPEND 为视频作者，AUTHOR_EARN 为投币人；可空，发放类流水为 null",
            example = "10001", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    private Long counterpartUserId;

    /**
     * 创建时间
     */
    @Schema(description = "创建时间", example = "2026-12-25T10:00:00",
            requiredMode = Schema.RequiredMode.REQUIRED)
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
