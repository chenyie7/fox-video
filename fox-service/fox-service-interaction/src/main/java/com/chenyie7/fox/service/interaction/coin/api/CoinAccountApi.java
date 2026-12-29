package com.chenyie7.fox.service.interaction.coin.api;

/**
 * 硬币账户对外能力，供认证模块在注册、登录成功后调用。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
public interface CoinAccountApi {

    /**
     * 注册成功后初始化硬币账户：建账户、送 10 个硬币并写注册赠送流水，
     * 同时把当日标记为已领每日登录币，按用户幂等。
     *
     * @param userId 用户 ID
     */
    void initOnRegister(Long userId);

    /**
     * 每日首次登录发放 1 个硬币，同一自然日幂等；账户不存在时先创建。
     *
     * @param userId 用户 ID
     */
    void grantDailyLoginCoin(Long userId);
}
