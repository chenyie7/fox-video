package com.chenyie7.fox.service.admin.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.chenyie7.fox.common.exception.BizException;
import com.chenyie7.fox.service.admin.constant.AdminStatus;
import com.chenyie7.fox.service.admin.entity.Admin;
import com.chenyie7.fox.service.admin.exception.AdminErrorCode;
import com.chenyie7.fox.service.admin.mapper.AdminMapper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AdminServiceTest {

    @Mock
    private AdminMapper adminMapper;

    @InjectMocks
    private AdminService adminService;

    @BeforeAll
    static void initTableInfo() {
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""), Admin.class);
    }

    @Test
    @SuppressWarnings("unchecked")
    void findByUsernameMatchesExactUsername() {
        Admin admin = new Admin();
        admin.setId(1L);
        admin.setUsername("admin");
        when(adminMapper.selectOne(any())).thenReturn(admin);

        assertSame(admin, adminService.findByUsername("admin"));

        ArgumentCaptor<LambdaQueryWrapper<Admin>> captor = ArgumentCaptor.forClass(LambdaQueryWrapper.class);
        verify(adminMapper).selectOne(captor.capture());
        String sqlSegment = captor.getValue().getSqlSegment();
        assertTrue(sqlSegment.contains("username = "), sqlSegment);
        assertFalse(sqlSegment.toUpperCase().contains("LIKE"), sqlSegment);
        assertTrue(captor.getValue().getParamNameValuePairs().containsValue("admin"));
    }

    @Test
    void requireActiveThrowsWhenAdminNotFound() {
        when(adminMapper.selectById(1L)).thenReturn(null);

        BizException ex = assertThrows(BizException.class, () -> adminService.requireActive(1L));

        assertEquals(AdminErrorCode.ADMIN_NOT_FOUND.getCode(), ex.getCode());
    }

    @Test
    void requireActiveThrowsWhenAdminDisabled() {
        Admin admin = new Admin();
        admin.setId(2L);
        admin.setStatus(AdminStatus.DISABLED);
        when(adminMapper.selectById(2L)).thenReturn(admin);

        BizException ex = assertThrows(BizException.class, () -> adminService.requireActive(2L));

        assertEquals(AdminErrorCode.ADMIN_DISABLED.getCode(), ex.getCode());
    }

    @Test
    void requireActiveReturnsNormalAdmin() {
        Admin admin = new Admin();
        admin.setId(3L);
        admin.setStatus(AdminStatus.NORMAL);
        when(adminMapper.selectById(3L)).thenReturn(admin);

        assertSame(admin, adminService.requireActive(3L));
    }

    @Test
    void updateLastLoginTimeUpdatesOnlyIdAndTime() {
        adminService.updateLastLoginTime(9L);

        ArgumentCaptor<Admin> captor = ArgumentCaptor.forClass(Admin.class);
        verify(adminMapper).updateById(captor.capture());
        assertEquals(9L, captor.getValue().getId());
        assertNotNull(captor.getValue().getLastLoginTime());
    }
}
