package com.chenyie7.fox.service.admin.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfo;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.chenyie7.fox.common.exception.BizException;
import com.chenyie7.fox.service.admin.constant.AdminStatus;
import com.chenyie7.fox.service.admin.entity.Admin;
import com.chenyie7.fox.service.admin.exception.AdminErrorCodeEnum;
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
    void shouldReturnAdminWhenUsernameFound() {
        Admin admin = new Admin();
        admin.setId(1L);
        admin.setUsername("admin");
        when(adminMapper.selectOne(any())).thenReturn(admin);

        Admin result = adminService.findByUsername("admin");

        assertSame(admin, result);
    }

    @Test
    void shouldReturnNullWhenUsernameNotFound() {
        when(adminMapper.selectOne(any())).thenReturn(null);

        Admin result = adminService.findByUsername("nobody");

        assertNull(result);
    }

    @Test
    void shouldThrowNotFoundWhenRequireActiveAndAdminMissing() {
        when(adminMapper.selectById(1L)).thenReturn(null);

        BizException ex = assertThrows(BizException.class, () -> adminService.requireActive(1L));

        assertEquals(AdminErrorCodeEnum.ADMIN_NOT_FOUND.getCode(), ex.getCode());
    }

    @Test
    void shouldThrowDisabledWhenRequireActiveAndAdminStatusIsNull() {
        Admin admin = new Admin();
        admin.setId(2L);
        when(adminMapper.selectById(2L)).thenReturn(admin);

        BizException ex = assertThrows(BizException.class, () -> adminService.requireActive(2L));

        assertEquals(AdminErrorCodeEnum.ADMIN_DISABLED.getCode(), ex.getCode());
    }

    @Test
    void shouldThrowDisabledWhenRequireActiveAndAdminDisabled() {
        Admin admin = new Admin();
        admin.setId(2L);
        admin.setStatus(AdminStatus.DISABLED);
        when(adminMapper.selectById(2L)).thenReturn(admin);

        BizException ex = assertThrows(BizException.class, () -> adminService.requireActive(2L));

        assertEquals(AdminErrorCodeEnum.ADMIN_DISABLED.getCode(), ex.getCode());
    }

    @Test
    void shouldReturnAdminWhenRequireActiveAndAdminNormal() {
        Admin admin = new Admin();
        admin.setId(3L);
        admin.setStatus(AdminStatus.NORMAL);
        when(adminMapper.selectById(3L)).thenReturn(admin);

        Admin result = adminService.requireActive(3L);

        assertSame(admin, result);
    }

    @Test
    void shouldEnableLogicalDeleteWithIsDeletedColumnOnAdminEntity() {
        TableInfo tableInfo = TableInfoHelper.getTableInfo(Admin.class);

        assertTrue(tableInfo.isWithLogicDelete());
        assertEquals("deleted", tableInfo.getLogicDeleteFieldInfo().getProperty());
        assertEquals("is_deleted", tableInfo.getLogicDeleteFieldInfo().getColumn());
        assertEquals("true", tableInfo.getLogicDeleteFieldInfo().getLogicDeleteValue());
        assertEquals("false", tableInfo.getLogicDeleteFieldInfo().getLogicNotDeleteValue());
    }

    @Test
    void shouldUpdateOnlyIdAndLastLoginTimeWhenUpdatingLastLoginTime() {
        adminService.updateLastLoginTime(9L);

        ArgumentCaptor<Admin> captor = ArgumentCaptor.forClass(Admin.class);
        verify(adminMapper).updateById(captor.capture());
        assertEquals(9L, captor.getValue().getId());
        assertNotNull(captor.getValue().getLastLoginTime());
        assertNull(captor.getValue().getUsername());
    }
}
