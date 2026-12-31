package com.chenyie7.fox.service.admin.exception;

import com.chenyie7.fox.common.exception.ErrorCode;

/**
 * 管理后台模块错误码。
 */
public enum AdminErrorCodeEnum implements ErrorCode {

    ADMIN_NOT_FOUND("A16001", "管理员不存在"),

    ADMIN_DISABLED("A16002", "管理员账号已禁用"),

    ADMIN_USERNAME_EXISTS("A16004", "用户名已存在"),

    ROLE_NOT_FOUND("A16010", "角色不存在"),

    ROLE_CODE_EXISTS("A16011", "角色编码已存在"),

    ROLE_BUILTIN("A16012", "内置角色不允许修改、删除或禁用"),

    ROLE_IN_USE("A16013", "角色已分配给管理员，无法删除"),

    MENU_NOT_FOUND("A16020", "菜单不存在"),

    MENU_PARENT_NOT_FOUND("A16021", "父菜单不存在"),

    MENU_PARENT_INVALID("A16022", "父菜单类型不允许包含子节点"),

    MENU_PARENT_CYCLE("A16023", "父菜单不能是自身或子菜单"),

    MENU_PERMS_EXISTS("A16024", "权限标识已存在"),

    MENU_HAS_CHILDREN("A16025", "存在子菜单，无法删除"),

    MENU_TYPE_INVALID("A16026", "菜单类型不正确"),

    SUPER_ADMIN_REQUIRED("A16027", "仅超级管理员可执行该操作"),

    SUPER_ADMIN_ACCOUNT_PROTECTED("A16028", "无权操作超级管理员账号"),

    SUPER_ADMIN_ROLE_ASSIGN_FORBIDDEN("A16029", "无权分配超级管理员角色"),

    CANNOT_DISABLE_SELF("A16030", "不能禁用自己"),

    CANNOT_DISABLE_LAST_SUPER_ADMIN("A16031", "不能禁用最后一个启用的超级管理员"),

    CANNOT_CHANGE_OWN_ROLES("A16032", "不能修改自己的角色分配"),

    CANNOT_REMOVE_LAST_SUPER_ADMIN("A16033", "不能移除最后一个启用的超级管理员"),

    ROLE_UNOWNED_PERMISSION("A16034", "无权分配包含未拥有权限的角色: {0}"),

    PERMISSION_NOT_OWNED("A16035", "无权授予未拥有的权限: {0}");

    private final String code;

    private final String message;

    AdminErrorCodeEnum(String code, String message) {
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
