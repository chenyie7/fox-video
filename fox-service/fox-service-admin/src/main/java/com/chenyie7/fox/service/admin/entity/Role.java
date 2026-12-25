package com.chenyie7.fox.service.admin.entity;

import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.chenyie7.fox.common.entity.BaseEntity;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 管理端角色。
 *
 * @author chenyie7
 * @since 2026-12-25
 */
@Getter
@Setter
@ToString(callSuper = true)
@TableName("sys_role")
public class Role extends BaseEntity {

    /**
     * 角色编码（唯一）
     */
    private String roleCode;

    /**
     * 角色名称
     */
    private String roleName;

    /**
     * 角色描述
     */
    private String description;

    /**
     * 状态：1 启用，0 禁用
     */
    private Integer status;

    /**
     * 是否内置：1 是，0 否
     */
    private Integer isBuiltin;

    /**
     * 排序值
     */
    private Integer sortOrder;

    /**
     * 数据权限范围，默认 ALL（预留，本轮不参与过滤）
     */
    private String dataScope;

    /**
     * 逻辑删除标记：0 未删除，1 已删除
     */
    @TableLogic
    private Integer isDeleted;
}
