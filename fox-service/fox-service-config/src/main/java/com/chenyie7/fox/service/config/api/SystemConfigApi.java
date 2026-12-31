package com.chenyie7.fox.service.config.api;

import com.chenyie7.fox.service.config.enums.SystemConfigKeyEnum;
import java.math.BigDecimal;

/**
 * 系统配置只读契约：供其他业务模块读取可调业务参数。
 * <p>
 * 读取实现需保证缓存优先、查库回填，数据库缺行或值非法时回退枚举默认值，且 Redis 异常不阻断业务主流程。
 *
 * @author chenyie7
 * @since 2026-12-31
 */
public interface SystemConfigApi {

    /**
     * 读取整数配置。
     *
     * @param key 配置项（须为 INT 类型）
     * @return 配置值，非法或缺失时返回枚举默认值
     */
    int getInt(SystemConfigKeyEnum key);

    /**
     * 读取小数配置。
     *
     * @param key 配置项（须为 DECIMAL 类型）
     * @return 配置值，非法或缺失时返回枚举默认值
     */
    BigDecimal getDecimal(SystemConfigKeyEnum key);

    /**
     * 读取投币参数快照：一次解析单次投币上下限、单目标累计上限（跨字段组）与作者收益比例，
     * 组内任一跨字段约束不满足时投币限额整组回退枚举默认值。
     *
     * @return 投币参数快照，各字段均非空
     */
    CoinGiveConfig getCoinGiveConfig();
}
