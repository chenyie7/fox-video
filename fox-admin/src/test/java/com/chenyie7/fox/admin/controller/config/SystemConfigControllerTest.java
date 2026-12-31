package com.chenyie7.fox.admin.controller.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import com.chenyie7.fox.admin.support.MockMvcSupport;
import com.chenyie7.fox.common.exception.BizException;
import com.chenyie7.fox.common.exception.CommonErrorCodeEnum;
import com.chenyie7.fox.service.config.dto.SystemConfigUpdateRequest;
import com.chenyie7.fox.service.config.enums.SystemConfigKeyEnum;
import com.chenyie7.fox.service.config.service.SystemConfigService;
import com.chenyie7.fox.service.config.vo.SystemConfigVO;
import java.time.LocalDateTime;
import java.util.Collections;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/**
 * {@link SystemConfigController} 单元测试。
 *
 * @author chenyie7
 * @since 2026-12-31
 */
class SystemConfigControllerTest {

    private SystemConfigService systemConfigService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        systemConfigService = mock(SystemConfigService.class);
        mockMvc = MockMvcSupport.build(new SystemConfigController(systemConfigService));
    }

    @Test
    void shouldListAllConfigs() throws Exception {
        when(systemConfigService.list(null)).thenReturn(Collections.singletonList(configVO()));

        mockMvc.perform(get("/admin/config/list"))
                .andExpect(jsonPath("$.code").value("00000"))
                .andExpect(jsonPath("$.data[0].id").value("5"))
                .andExpect(jsonPath("$.data[0].configKey").value("coin.give.max-amount"))
                .andExpect(jsonPath("$.data[0].configValue").value("2"))
                .andExpect(jsonPath("$.data[0].valueType").value(1))
                .andExpect(jsonPath("$.data[0].configGroup").value("coin"))
                .andExpect(jsonPath("$.data[0].configName").value("单次投币最多硬币数"))
                .andExpect(jsonPath("$.data[0].remark").value("备注"));
    }

    @Test
    void shouldListConfigsByGroup() throws Exception {
        when(systemConfigService.list("coin")).thenReturn(Collections.singletonList(configVO()));

        mockMvc.perform(get("/admin/config/list").param("group", "coin"))
                .andExpect(jsonPath("$.code").value("00000"))
                .andExpect(jsonPath("$.data[0].configKey").value("coin.give.max-amount"));

        verify(systemConfigService).list("coin");
    }

    @Test
    void shouldUpdateConfig() throws Exception {
        SystemConfigVO updated = configVO();
        updated.setConfigValue("3");
        when(systemConfigService.update(any(SystemConfigUpdateRequest.class))).thenReturn(updated);

        mockMvc.perform(post("/admin/config/update").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"configKey\":\"coin.give.max-amount\",\"configValue\":\"3\"}"))
                .andExpect(jsonPath("$.code").value("00000"))
                .andExpect(jsonPath("$.data.configKey").value("coin.give.max-amount"))
                .andExpect(jsonPath("$.data.configValue").value("3"));

        ArgumentCaptor<SystemConfigUpdateRequest> captor = ArgumentCaptor.forClass(SystemConfigUpdateRequest.class);
        verify(systemConfigService).update(captor.capture());
        assertEquals(SystemConfigKeyEnum.COIN_GIVE_MAX_AMOUNT, captor.getValue().getConfigKey());
        assertEquals("3", captor.getValue().getConfigValue());
    }

    @Test
    void shouldReturnBadRequestWhenUpdateConfigKeyUnknown() throws Exception {
        mockMvc.perform(post("/admin/config/update").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"configKey\":\"unknown.key\",\"configValue\":\"3\"}"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(systemConfigService);
    }

    @Test
    void shouldReturnBadRequestWhenListGroupTooLong() throws Exception {
        mockMvc.perform(get("/admin/config/list").param("group", "a".repeat(51)))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(systemConfigService);
    }

    @Test
    void shouldReturnBadRequestWhenUpdateKeyBlank() throws Exception {
        mockMvc.perform(post("/admin/config/update").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"configKey\":\"  \",\"configValue\":\"3\"}"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(systemConfigService);
    }

    @Test
    void shouldReturnBadRequestWhenUpdateValueBlank() throws Exception {
        mockMvc.perform(post("/admin/config/update").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"configKey\":\"coin.give.max-amount\",\"configValue\":\" \"}"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(systemConfigService);
    }

    @Test
    void shouldReturnBadRequestWhenUpdateBodyEmpty() throws Exception {
        mockMvc.perform(post("/admin/config/update").contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(systemConfigService);
    }

    @Test
    void shouldReturnBadRequestWhenServiceRejectsInvalidValue() throws Exception {
        when(systemConfigService.update(any(SystemConfigUpdateRequest.class)))
                .thenThrow(new BizException(CommonErrorCodeEnum.BAD_REQUEST));

        mockMvc.perform(post("/admin/config/update").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"configKey\":\"coin.give.max-amount\",\"configValue\":\"9\"}"))
                .andExpect(jsonPath("$.code").value("A10000"));
    }

    private static SystemConfigVO configVO() {
        SystemConfigVO vo = new SystemConfigVO();
        vo.setId(5L);
        vo.setConfigKey("coin.give.max-amount");
        vo.setConfigValue("2");
        vo.setValueType(1);
        vo.setConfigGroup("coin");
        vo.setConfigName("单次投币最多硬币数");
        vo.setRemark("备注");
        vo.setUpdateTime(LocalDateTime.of(2026, 12, 30, 10, 0));
        return vo;
    }
}
