package com.chenyie7.fox.service.interaction.coin.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.chenyie7.fox.service.interaction.coin.entity.CoinLedger;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 硬币流水 Mapper。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
@Mapper
public interface CoinLedgerMapper extends BaseMapper<CoinLedger> {

    /**
     * 汇总某用户对某目标累计已投硬币数（按业务类型取支出流水绝对值之和）。
     *
     * @param userId     投币人用户 ID
     * @param targetType 目标类型
     * @param targetId   目标 ID
     * @param bizType    流水业务类型
     * @return 累计已投硬币数
     */
    long sumUserTargetCoins(@Param("userId") Long userId,
                            @Param("targetType") String targetType,
                            @Param("targetId") Long targetId,
                            @Param("bizType") String bizType);

    /**
     * 汇总某目标累计总投币数。
     *
     * @param targetType 目标类型
     * @param targetId   目标 ID
     * @param bizType    流水业务类型
     * @return 累计总投币数
     */
    long sumTargetCoins(@Param("targetType") String targetType,
                        @Param("targetId") Long targetId,
                        @Param("bizType") String bizType);

    /**
     * 分页查询用户流水，按创建时间倒序。
     *
     * @param page   分页参数
     * @param userId 用户 ID
     * @return 流水分页结果
     */
    Page<CoinLedger> selectLedgerPage(Page<CoinLedger> page, @Param("userId") Long userId);
}
