package com.chenyie7.fox.service.admin.entity;

import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.chenyie7.fox.common.entity.BaseEntity;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 管理员-角色关联。
 *
 * @author chenyie7
 * @since 2026-12-25
 */
@Getter
@Setter
@ToString(callSuper = true)
@TableName("sys_admin_role")
public class AdminRole extends BaseEntity {

    /**
     * 管理员 ID
     */
    private Long adminId;

    /**
     * 角色 ID
     */
    private Long roleId;

    /**
     * 逻辑删除标记：0 未删除，1 已删除
     */
    @TableLogic
    private Integer isDeleted;
}
