package com.chenyie7.fox.service.interaction.coin.vo;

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
public class CoinLedgerPageVO {

    /**
     * 当前页流水
     */
    private final List<CoinLedgerVO> records;

    /**
     * 总条数
     */
    private final long total;

    /**
     * 当前页码
     */
    private final long pageNum;

    /**
     * 每页条数
     */
    private final long pageSize;

    public static CoinLedgerPageVO of(List<CoinLedgerVO> records, long total, long pageNum, long pageSize) {
        return new CoinLedgerPageVO(records, total, pageNum, pageSize);
    }
}
