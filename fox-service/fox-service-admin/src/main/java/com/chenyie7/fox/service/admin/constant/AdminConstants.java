package com.chenyie7.fox.service.admin.constant;

/**
 * 管理端 RBAC 常量。
 *
 * @author chenyie7
 * @since 2026-12-25
 */
public final class AdminConstants {

    /**
     * 超级管理员角色编码
     */
    public static final String SUPER_ADMIN_ROLE_CODE = "super_admin";

    /**
     * 启用状态
     */
    public static final int ENABLED = 1;

    /**
     * 禁用状态
     */
    public static final int DISABLED = 0;

    /**
     * 可见
     */
    public static final int VISIBLE = 1;

    /**
     * 隐藏
     */
    public static final int HIDDEN = 0;

    /**
     * 内置角色
     */
    public static final int BUILTIN = 1;

    /**
     * 非内置角色
     */
    public static final int NOT_BUILTIN = 0;

    /**
     * 默认数据权限范围
     */
    public static final String DEFAULT_DATA_SCOPE = "ALL";

    /**
     * 菜单类型：目录
     */
    public static final String MENU_TYPE_DIR = "DIR";

    /**
     * 菜单类型：菜单
     */
    public static final String MENU_TYPE_MENU = "MENU";

    /**
     * 菜单类型：按钮权限点
     */
    public static final String MENU_TYPE_BUTTON = "BUTTON";

    /**
     * 根节点父菜单 ID
     */
    public static final long ROOT_PARENT_ID = 0L;

    /**
     * 默认排序值
     */
    public static final int DEFAULT_SORT_ORDER = 0;

    /**
     * 最少保留的启用超级管理员数量
     */
    public static final int MIN_ENABLED_SUPER_ADMIN_COUNT = 1;

    /**
     * 批量操作最大条数
     */
    public static final int MAX_BATCH_SIZE = 200;

    /**
     * 角色编码格式：小写字母/数字开头，可包含下划线、短横线
     */
    public static final String ROLE_CODE_REGEX = "^[a-z0-9][a-z0-9_-]{0,49}$";

    /**
     * 角色编码请求格式（允许首尾空白，由服务层 trim 后校验）
     */
    public static final String ROLE_CODE_REQUEST_REGEX = "^\\s*[a-z0-9][a-z0-9_-]{0,49}\\s*$";

    /**
     * 权限标识格式：小写字母/数字开头，可包含冒号、下划线、短横线
     */
    public static final String PERM_CODE_REGEX = "^[a-z0-9][a-z0-9:_-]{0,99}$";

    /**
     * 权限标识请求格式（允许为空或纯空白，表示清空）
     */
    public static final String PERM_CODE_REQUEST_REGEX = "^\\s*$|^[a-z0-9][a-z0-9:_-]{0,99}$";

    /**
     * 头像路径白名单校验失败提示
     */
    public static final String AVATAR_PATH_MESSAGE =
            "头像地址必须为以 / 开头的相对路径，且只能包含字母、数字、._~-/，不能包含 .. 或 //";

    private AdminConstants() {
    }

    /**
     * 是否为合法菜单类型。
     */
    public static boolean isValidMenuType(String menuType) {
        return MENU_TYPE_DIR.equals(menuType)
                || MENU_TYPE_MENU.equals(menuType)
                || MENU_TYPE_BUTTON.equals(menuType);
    }

    /**
     * 是否为合法状态值（0 或 1）。
     */
    public static boolean isValidStatus(Integer status) {
        return status != null && (status == ENABLED || status == DISABLED);
    }
}
