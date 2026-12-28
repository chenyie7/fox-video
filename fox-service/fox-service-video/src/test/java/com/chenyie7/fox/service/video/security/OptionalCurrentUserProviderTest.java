package com.chenyie7.fox.service.video.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import cn.dev33.satoken.stp.StpLogic;
import org.junit.jupiter.api.Test;

/**
 * {@link OptionalCurrentUserProvider} 单元测试。
 *
 * @author chenyie7
 * @since 2026-12-28
 */
class OptionalCurrentUserProviderTest {

    @Test
    void shouldReturnNullWhenNotLoggedIn() {
        StpLogic stpLogic = mock(StpLogic.class);
        when(stpLogic.isLogin()).thenReturn(false);
        OptionalCurrentUserProvider provider = new OptionalCurrentUserProvider(stpLogic);

        assertNull(provider.getUserIdOrNull());
        verify(stpLogic, never()).getLoginIdAsLong();
    }

    @Test
    void shouldReturnUserIdWhenLoggedIn() {
        StpLogic stpLogic = mock(StpLogic.class);
        when(stpLogic.isLogin()).thenReturn(true);
        when(stpLogic.getLoginIdAsLong()).thenReturn(88L);
        OptionalCurrentUserProvider provider = new OptionalCurrentUserProvider(stpLogic);

        assertEquals(88L, provider.getUserIdOrNull());
    }
}
