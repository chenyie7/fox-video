package com.chenyie7.fox.service.admin.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chenyie7.fox.service.admin.entity.RoleMenu;
import org.apache.ibatis.annotations.Mapper;

/**
 * 角色-菜单关联 Mapper。
 *
 * @author chenyie7
 * @since 2026-12-25
 */
@Mapper
public interface RoleMenuMapper extends BaseMapper<RoleMenu> {
}
