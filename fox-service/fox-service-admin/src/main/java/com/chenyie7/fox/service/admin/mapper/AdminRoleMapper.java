package com.chenyie7.fox.service.admin.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chenyie7.fox.service.admin.entity.AdminRole;
import org.apache.ibatis.annotations.Mapper;

/**
 * 管理员-角色关联 Mapper。
 *
 * @author chenyie7
 * @since 2026-12-25
 */
@Mapper
public interface AdminRoleMapper extends BaseMapper<AdminRole> {
}
