package com.chenyie7.fox.service.interaction.coin.dto;

import com.chenyie7.fox.framework.query.PageQuery;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 我的硬币流水分页查询参数。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
@Schema(description = "我的硬币流水分页查询参数（仅含分页参数）")
public class CoinLedgerQuery extends PageQuery {
}
