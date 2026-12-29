package com.chenyie7.fox.service.interaction.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import java.util.List;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 一级评论返回结果。
 */
@Getter
@Setter
@ToString
@Schema(description = "一级评论返回结果")
public class RootCommentVO {

    /**
     * 评论 ID（字符串）
     */
    @Schema(description = "评论 ID（字符串）", example = "10001", requiredMode = Schema.RequiredMode.REQUIRED)
    private String commentId;

    /**
     * 作者对外 userId（uid 字符串）
     */
    @Schema(description = "作者对外 userId（uid 字符串）；可空，作者已注销或用户信息缺失时为 null", example = "20001",
            requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    private String userId;

    /**
     * 作者昵称
     */
    @Schema(description = "作者昵称，作者已注销时为「已注销用户」", example = "小狐狸",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String nickname;

    /**
     * 作者头像访问地址
     */
    @Schema(description = "作者头像访问地址（由配置的 base-url 拼接相对路径得到的展示地址），未设置或作者已注销时为空字符串",
            example = "https://cdn.example.com/avatar/20001.png", requiredMode = Schema.RequiredMode.REQUIRED)
    private String avatarUrl;

    /**
     * 评论内容
     */
    @Schema(description = "评论内容", example = "这个视频真不错", requiredMode = Schema.RequiredMode.REQUIRED)
    private String content;

    /**
     * 创建时间
     */
    @Schema(description = "创建时间", example = "2026-12-25T10:00:00",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private LocalDateTime createTime;

    /**
     * 该楼未删除回复数（不含已删除占位）
     */
    @Schema(description = "该楼未删除回复数（不含已删除占位）", example = "3",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private Long replyCount;

    /**
     * 前 2 条可见回复预览（按时间正序）
     */
    @Schema(description = "前 2 条可见回复预览（按时间正序），无回复时为空数组",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private List<ReplyCommentVO> previewReplies;
}
