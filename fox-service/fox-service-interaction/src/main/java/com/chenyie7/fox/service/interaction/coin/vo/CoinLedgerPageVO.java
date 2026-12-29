package com.chenyie7.fox.service.interaction.coin.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.ToString;

/**
 * 硬币流水分页结果。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
@Getter
@ToString
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@Schema(description = "硬币流水分页结果")
public class CoinLedgerPageVO {

    /**
     * 当前页流水
     */
    @Schema(description = "当前页流水，按创建时间倒序，无数据时为空数组", requiredMode = Schema.RequiredMode.REQUIRED)
    private final List<CoinLedgerVO> records;

    /**
     * 总条数
     */
    @Schema(description = "总条数", example = "30", requiredMode = Schema.RequiredMode.REQUIRED)
    private final long total;

    /**
     * 当前页码
     */
    @Schema(description = "当前页码，从 1 开始", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private final long pageNum;

    /**
     * 每页条数
     */
    @Schema(description = "每页条数", example = "20", requiredMode = Schema.RequiredMode.REQUIRED)
    private final long pageSize;

    public static CoinLedgerPageVO of(List<CoinLedgerVO> records, long total, long pageNum, long pageSize) {
        return new CoinLedgerPageVO(records, total, pageNum, pageSize);
    }
}
