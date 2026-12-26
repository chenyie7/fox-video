package com.chenyie7.fox.service.interaction.coin.api;

/**
 * 投币目标解析扩展点：由具体业务模块（如视频）按目标类型实现，
 * 解析目标作者 ID 并校验目标是否存在、是否可投。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
public interface CoinTargetResolver {

    /**
     * 支持的目标类型，如 VIDEO。
     *
     * @return 目标类型
     */
    String targetType();

    /**
     * 解析目标作者 ID。
     *
     * @param targetId 目标 ID
     * @return 作者用户 ID；目标不存在或不可投时返回 null
     */
    Long resolveAuthorId(Long targetId);
}
