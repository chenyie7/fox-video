package com.chenyie7.fox.service.admin.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.chenyie7.fox.common.entity.BaseEntity;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 菜单与权限点（统一建模）。
 *
 * @author chenyie7
 * @since 2026-12-25
 */
@Getter
@Setter
@ToString(callSuper = true)
@TableName("sys_menu")
public class Menu extends BaseEntity {

    /**
     * 父节点 ID，0 表示根节点
     */
    private Long parentId;

    /**
     * 菜单名称
     */
    private String menuName;

    /**
     * 菜单类型：DIR / MENU / BUTTON
     */
    private String menuType;

    /**
     * 路由路径
     */
    private String path;

    /**
     * 前端组件路径
     */
    private String component;

    /**
     * 图标
     */
    private String icon;

    /**
     * 权限标识（唯一，可为空）
     */
    private String perms;

    /**
     * 是否可见：1 可见，0 隐藏
     */
    @TableField("is_visible")
    private Integer visible;

    /**
     * 状态：1 启用，0 禁用
     */
    private Integer status;

    /**
     * 排序值
     */
    private Integer sortOrder;

    /**
     * 逻辑删除标记：0 未删除，1 已删除
     */
    @TableLogic
    private Integer isDeleted;
}
