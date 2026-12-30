package com.chenyie7.fox.service.admin.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.chenyie7.fox.common.exception.BizException;
import com.chenyie7.fox.service.admin.constant.AdminStatus;
import com.chenyie7.fox.service.admin.entity.Admin;
import com.chenyie7.fox.service.admin.exception.AdminErrorCodeEnum;
import com.chenyie7.fox.service.admin.mapper.AdminMapper;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 管理员账号与状态服务。
 */
@Service
@RequiredArgsConstructor
public class AdminService {

    private final AdminMapper adminMapper;

    /**
     * 按用户名查询管理员。
     */
    public Admin findByUsername(String username) {
        return adminMapper.selectOne(Wrappers.<Admin>lambdaQuery()
                .eq(Admin::getUsername, username));
    }

    /**
     * 查询管理员并校验存在且未被禁用。
     */
    public Admin requireActive(Long id) {
        Admin admin = adminMapper.selectById(id);
        if (admin == null) {
            throw new BizException(AdminErrorCodeEnum.ADMIN_NOT_FOUND);
        }
        if (admin.getStatus() == null || admin.getStatus() != AdminStatus.NORMAL) {
            throw new BizException(AdminErrorCodeEnum.ADMIN_DISABLED);
        }
        return admin;
    }

    /**
     * 更新最近登录时间。
     */
    public void updateLastLoginTime(Long id) {
        Admin update = new Admin();
        update.setId(id);
        update.setLastLoginTime(LocalDateTime.now());
        adminMapper.updateById(update);
    }
}
