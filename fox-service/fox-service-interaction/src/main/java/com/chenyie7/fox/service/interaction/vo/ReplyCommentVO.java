package com.chenyie7.fox.service.interaction.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 二级回复返回结果。
 */
@Getter
@Setter
@ToString
@Schema(description = "二级回复返回结果")
public class ReplyCommentVO {

    /**
     * 评论 ID（字符串）
     */
    @Schema(description = "评论 ID（字符串）", example = "10001", requiredMode = Schema.RequiredMode.REQUIRED)
    private String commentId;

    /**
     * 所属一级评论 ID（字符串）
     */
    @Schema(description = "所属一级评论 ID（字符串）", example = "10001",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String rootId;

    /**
     * 被回复的二级评论 ID（字符串），直接回复一级评论时为 null
     */
    @Schema(description = "被回复的二级评论 ID（字符串）；可空，直接回复一级评论时为 null", example = "10002",
            requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    private String replyToId;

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
     * 评论内容，已删除占位为 null
     */
    @Schema(description = "评论内容；可空，已删除占位（deleted=true）时为 null", example = "同意你的观点",
            requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    private String content;

    /**
     * 是否为已删除占位
     */
    @Schema(description = "是否为已删除占位", example = "false", requiredMode = Schema.RequiredMode.REQUIRED)
    private Boolean deleted;

    /**
     * 被回复人对外 userId（uid 字符串）
     */
    @Schema(description = "被回复人对外 userId（uid 字符串）；可空，直接回复一级评论时为 null", example = "20002",
            requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    private String replyToUserId;

    /**
     * 被回复人昵称
     */
    @Schema(description = "被回复人昵称，被回复人已注销时为「已注销用户」；可空，直接回复一级评论时为 null",
            example = "小浣熊", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    private String replyToNickname;

    /**
     * 创建时间
     */
    @Schema(description = "创建时间", example = "2026-12-25T10:00:00",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private LocalDateTime createTime;
}
