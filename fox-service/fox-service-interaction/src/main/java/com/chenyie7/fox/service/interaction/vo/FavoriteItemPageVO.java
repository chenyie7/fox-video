package com.chenyie7.fox.service.interaction.vo;

import java.util.List;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 收藏夹内容分页结果。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
@Getter
@Setter
@Builder
@ToString
public class FavoriteItemPageVO {

    /**
     * 当前页收藏条目
     */
    private List<FavoriteItemVO> records;

    /**
     * 总条数
     */
    private long total;

    /**
     * 页码
     */
    private long pageNum;

    /**
     * 每页条数
     */
    private long pageSize;

    /**
     * 收藏夹 ID
     */
    private Long folderId;

    /**
     * 收藏夹内明细数
     */
    private long itemCount;
}
