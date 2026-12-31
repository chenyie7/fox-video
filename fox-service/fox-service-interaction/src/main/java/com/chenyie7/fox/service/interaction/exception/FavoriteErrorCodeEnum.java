package com.chenyie7.fox.service.interaction.exception;

import com.chenyie7.fox.common.exception.ErrorCode;

/**
 * 互动模块收藏错误码（模块编号 14）。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
public enum FavoriteErrorCodeEnum implements ErrorCode {

    FOLDER_NOT_FOUND("A14001", "收藏夹不存在或无权查看"),

    FOLDER_LIMIT_EXCEEDED("A14002", "收藏夹数量已达上限"),

    FOLDER_NAME_DUPLICATE("A14003", "收藏夹名称已存在"),

    DEFAULT_FOLDER_CANNOT_DELETE("A14004", "默认收藏夹不能删除"),

    FOLDER_ITEM_LIMIT_EXCEEDED("A14005", "收藏夹内容已达上限"),

    TARGET_NOT_FOUND("A14007", "收藏目标不存在或暂不可收藏"),

    INVALID_FOLDER_SORT("A14008", "收藏夹排序列表不合法"),

    DEFAULT_FOLDER_CREATE_FAILED("A14009", "默认收藏夹创建失败");

    private final String code;

    private final String message;

    FavoriteErrorCodeEnum(String code, String message) {
        this.code = code;
        this.message = message;
    }

    @Override
    public String getCode() {
        return code;
    }

    @Override
    public String getMessage() {
        return message;
    }
}
