package com.chenyie7.fox.service.admin.entity;

import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.chenyie7.fox.common.entity.BaseEntity;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 角色-菜单关联。
 *
 * @author chenyie7
 * @since 2026-12-25
 */
@Getter
@Setter
@ToString(callSuper = true)
@TableName("sys_role_menu")
public class RoleMenu extends BaseEntity {

    /**
     * 角色 ID
     */
    private Long roleId;

    /**
     * 菜单 ID
     */
    private Long menuId;

    /**
     * 逻辑删除标记：0 未删除，1 已删除
     */
    @TableLogic
    private Integer isDeleted;
}
