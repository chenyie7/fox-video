package com.chenyie7.fox.service.interaction.constant;

/**
 * 评论模块通用常量。
 */
public final class CommentConstants {

    /**
     * 评论内容静态安全硬上限，与 fox_comment.content 列长度一致；
     * 实际最大长度由系统配置 comment.content.max-length 动态控制（不大于该硬上限）。
     */
    public static final int MAX_CONTENT_LENGTH = 1000;

    private CommentConstants() {
    }
}
