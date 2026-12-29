package com.chenyie7.fox.service.interaction.constant;

/**
 * 评论模块通用常量。
 */
public final class CommentConstants {

    /**
     * 评论内容最大长度
     */
    public static final int MAX_CONTENT_LENGTH = 1000;

    /**
     * 评论内容超长提示
     */
    public static final String CONTENT_TOO_LONG_MESSAGE = "评论内容不能超过 " + MAX_CONTENT_LENGTH + " 字";

    private CommentConstants() {
    }
}
