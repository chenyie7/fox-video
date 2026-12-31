package com.chenyie7.fox.app.controller.interaction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import com.chenyie7.fox.common.exception.BizException;
import com.chenyie7.fox.common.exception.CommonErrorCodeEnum;
import com.chenyie7.fox.framework.exception.GlobalExceptionHandler;
import com.chenyie7.fox.service.interaction.dto.CoinGiveRequest;
import com.chenyie7.fox.service.interaction.dto.CoinLedgerQuery;
import com.chenyie7.fox.service.interaction.exception.CoinErrorCodeEnum;
import com.chenyie7.fox.service.interaction.service.CoinService;
import com.chenyie7.fox.service.interaction.vo.CoinAccountVO;
import com.chenyie7.fox.service.interaction.vo.CoinGiveVO;
import com.chenyie7.fox.service.interaction.vo.CoinLedgerPageVO;
import com.chenyie7.fox.service.interaction.vo.CoinLedgerVO;
import com.chenyie7.fox.service.interaction.vo.CoinTargetVO;
import com.chenyie7.fox.service.user.security.CurrentUserProvider;
import java.math.BigDecimal;
import java.util.Collections;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

/**
 * {@link CoinController} 单元测试。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
class CoinControllerTest {

    private static final long USER_ID = 1L;

    private MockMvc mockMvc;

    private CoinService coinService;

    private CurrentUserProvider currentUserProvider;

    @BeforeEach
    void setUp() {
        coinService = mock(CoinService.class);
        currentUserProvider = mock(CurrentUserProvider.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new CoinController(coinService, currentUserProvider))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void shouldReturnGiveResultWhenGiveRequestValid() throws Exception {
        when(currentUserProvider.getUserId()).thenReturn(USER_ID);
        CoinGiveVO vo = new CoinGiveVO();
        vo.setCoinBalance(new BigDecimal("9.0"));
        vo.setCoinAmount(1);
        vo.setMyCoins(1L);
        vo.setTotalCoins(5L);
        when(coinService.giveCoin(eq(USER_ID), any(CoinGiveRequest.class))).thenReturn(vo);

        mockMvc.perform(post("/api/coin/give").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"targetType\":\"VIDEO\",\"targetId\":100,\"coinAmount\":1}"))
                .andExpect(jsonPath("$.code").value("00000"))
                .andExpect(jsonPath("$.data.coinAmount").value(1))
                .andExpect(jsonPath("$.data.myCoins").value(1))
                .andExpect(jsonPath("$.data.totalCoins").value(5));

        ArgumentCaptor<CoinGiveRequest> captor = ArgumentCaptor.forClass(CoinGiveRequest.class);
        verify(coinService).giveCoin(eq(USER_ID), captor.capture());
        assertEquals("VIDEO", captor.getValue().getTargetType());
        assertEquals(100L, captor.getValue().getTargetId());
        assertEquals(1, captor.getValue().getCoinAmount());
    }

    @Test
    void shouldReturnBadRequestViaServiceWhenGiveCoinAmountOutsideConfiguredRange() throws Exception {
        when(currentUserProvider.getUserId()).thenReturn(USER_ID);
        when(coinService.giveCoin(eq(USER_ID), any(CoinGiveRequest.class)))
                .thenThrow(new BizException(CommonErrorCodeEnum.BAD_REQUEST));

        mockMvc.perform(post("/api/coin/give").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"targetType\":\"VIDEO\",\"targetId\":100,\"coinAmount\":3}"))
                .andExpect(jsonPath("$.code").value("A10000"));

        ArgumentCaptor<CoinGiveRequest> captor = ArgumentCaptor.forClass(CoinGiveRequest.class);
        verify(coinService).giveCoin(eq(USER_ID), captor.capture());
        assertEquals(3, captor.getValue().getCoinAmount());
    }

    @Test
    void shouldReturnBadRequestWhenGiveCoinAmountMissing() throws Exception {
        mockMvc.perform(post("/api/coin/give").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"targetType\":\"VIDEO\",\"targetId\":100}"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(coinService, currentUserProvider);
    }

    @Test
    void shouldReturnBadRequestWhenGiveRequestMissingFields() throws Exception {
        mockMvc.perform(post("/api/coin/give").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"targetId\":100}"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(coinService, currentUserProvider);
    }

    @Test
    void shouldReturnBadRequestWhenGiveTargetTypeTooLong() throws Exception {
        mockMvc.perform(post("/api/coin/give").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"targetType\":\"VIDEO_VIDEO_VIDEO_VIDEO_VIDEO_VIDEO_VIDEO\","
                                + "\"targetId\":100,\"coinAmount\":1}"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(coinService, currentUserProvider);
    }

    @Test
    void shouldReturnBadRequestWhenGiveTargetIdNotPositive() throws Exception {
        mockMvc.perform(post("/api/coin/give").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"targetType\":\"VIDEO\",\"targetId\":0,\"coinAmount\":1}"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(coinService, currentUserProvider);
    }

    @Test
    void shouldReturnBizErrorCodeWhenGiveCoinFails() throws Exception {
        when(currentUserProvider.getUserId()).thenReturn(USER_ID);
        when(coinService.giveCoin(eq(USER_ID), any(CoinGiveRequest.class)))
                .thenThrow(new BizException(CoinErrorCodeEnum.COIN_LIMIT_EXCEEDED));

        mockMvc.perform(post("/api/coin/give").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"targetType\":\"VIDEO\",\"targetId\":100,\"coinAmount\":1}"))
                .andExpect(jsonPath("$.code").value("A14103"));
    }

    @Test
    void shouldReturnAccountBalanceWhenQueryingAccount() throws Exception {
        when(currentUserProvider.getUserId()).thenReturn(USER_ID);
        CoinAccountVO vo = new CoinAccountVO();
        vo.setCoinBalance(new BigDecimal("10.0"));
        when(coinService.getAccount(USER_ID)).thenReturn(vo);

        mockMvc.perform(get("/api/coin/account"))
                .andExpect(jsonPath("$.code").value("00000"))
                .andExpect(jsonPath("$.data.coinBalance").exists());

        verify(coinService).getAccount(USER_ID);
    }

    @Test
    void shouldReturnTargetCoinsWhenQueryingTarget() throws Exception {
        when(currentUserProvider.getUserId()).thenReturn(USER_ID);
        CoinTargetVO vo = new CoinTargetVO();
        vo.setTotalCoins(5L);
        vo.setMyCoins(2L);
        when(coinService.getTargetCoins(USER_ID, "VIDEO", 123L)).thenReturn(vo);

        mockMvc.perform(get("/api/coin/target")
                        .param("targetType", "VIDEO")
                        .param("targetId", "123"))
                .andExpect(jsonPath("$.code").value("00000"))
                .andExpect(jsonPath("$.data.totalCoins").value(5))
                .andExpect(jsonPath("$.data.myCoins").value(2));

        verify(coinService).getTargetCoins(USER_ID, "VIDEO", 123L);
    }

    @Test
    void shouldReturnBadRequestWhenTargetQueryMissingParam() throws Exception {
        mockMvc.perform(get("/api/coin/target").param("targetType", "VIDEO"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(coinService, currentUserProvider);
    }

    @Test
    void shouldReturnBadRequestWhenTargetQueryTargetIdNotPositive() throws Exception {
        mockMvc.perform(get("/api/coin/target")
                        .param("targetType", "VIDEO")
                        .param("targetId", "-1"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(coinService, currentUserProvider);
    }

    @Test
    void shouldReturnLedgerPageWhenQueryingLedger() throws Exception {
        when(currentUserProvider.getUserId()).thenReturn(USER_ID);
        CoinLedgerVO record = new CoinLedgerVO();
        record.setId(99L);
        record.setBizType("DAILY_LOGIN");
        record.setCoinAmount(new BigDecimal("1.0"));
        CoinLedgerPageVO vo = CoinLedgerPageVO.of(Collections.singletonList(record), 1L, 2L, 10L);
        when(coinService.listLedger(eq(USER_ID), any(CoinLedgerQuery.class))).thenReturn(vo);

        mockMvc.perform(get("/api/coin/ledger")
                        .param("pageNum", "2")
                        .param("pageSize", "10"))
                .andExpect(jsonPath("$.code").value("00000"))
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.pageNum").value(2))
                .andExpect(jsonPath("$.data.pageSize").value(10))
                .andExpect(jsonPath("$.data.records[0].bizType").value("DAILY_LOGIN"));

        ArgumentCaptor<CoinLedgerQuery> captor = ArgumentCaptor.forClass(CoinLedgerQuery.class);
        verify(coinService).listLedger(eq(USER_ID), captor.capture());
        assertEquals(2, captor.getValue().getPageNum());
        assertEquals(10, captor.getValue().getPageSize());
    }

    @Test
    void shouldReturnBadRequestWhenLedgerPageSizeExceedsMax() throws Exception {
        mockMvc.perform(get("/api/coin/ledger").param("pageSize", "101"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(coinService, currentUserProvider);
    }
}
