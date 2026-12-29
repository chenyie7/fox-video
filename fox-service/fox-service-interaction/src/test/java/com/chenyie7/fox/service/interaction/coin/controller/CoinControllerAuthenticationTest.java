package com.chenyie7.fox.service.interaction.coin.controller;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import cn.dev33.satoken.context.mock.SaTokenContextMockUtil;
import cn.dev33.satoken.interceptor.SaInterceptor;
import com.chenyie7.fox.framework.exception.GlobalExceptionHandler;
import com.chenyie7.fox.framework.security.StpKit;
import com.chenyie7.fox.service.interaction.coin.service.CoinService;
import com.chenyie7.fox.service.user.security.CurrentUserProvider;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

/**
 * 未登录访问投币接口应被登录拦截器拒绝。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
class CoinControllerAuthenticationTest {

    private MockMvc mockMvc;

    private CoinService coinService;

    private CurrentUserProvider currentUserProvider;

    @BeforeEach
    void setUp() {
        SaTokenContextMockUtil.setMockContext();
        coinService = mock(CoinService.class);
        currentUserProvider = mock(CurrentUserProvider.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new CoinController(coinService, currentUserProvider))
                .addInterceptors(new SaInterceptor(handle -> StpKit.USER.checkLogin()))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @AfterEach
    void tearDown() {
        SaTokenContextMockUtil.clearContext();
    }

    @Test
    void shouldRejectGiveWhenNotLoggedIn() throws Exception {
        mockMvc.perform(post("/api/coin/give").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"targetType\":\"VIDEO\",\"targetId\":100,\"coinAmount\":1}"))
                .andExpect(jsonPath("$.code").value("A11000"));

        verifyNoInteractions(coinService, currentUserProvider);
    }

    @Test
    void shouldRejectAccountWhenNotLoggedIn() throws Exception {
        mockMvc.perform(get("/api/coin/account"))
                .andExpect(jsonPath("$.code").value("A11000"));

        verifyNoInteractions(coinService, currentUserProvider);
    }

    @Test
    void shouldRejectTargetQueryWhenNotLoggedIn() throws Exception {
        mockMvc.perform(get("/api/coin/target")
                        .param("targetType", "VIDEO")
                        .param("targetId", "100"))
                .andExpect(jsonPath("$.code").value("A11000"));

        verifyNoInteractions(coinService, currentUserProvider);
    }

    @Test
    void shouldRejectLedgerQueryWhenNotLoggedIn() throws Exception {
        mockMvc.perform(get("/api/coin/ledger"))
                .andExpect(jsonPath("$.code").value("A11000"));

        verifyNoInteractions(coinService, currentUserProvider);
    }
}
