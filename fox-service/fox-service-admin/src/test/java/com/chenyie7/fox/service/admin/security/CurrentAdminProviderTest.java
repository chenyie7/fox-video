package com.chenyie7.fox.service.admin.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import cn.dev33.satoken.stp.StpLogic;
import org.junit.jupiter.api.Test;

/**
 * CurrentAdminProviderTest。
 *
 * @author chenyie7
 * @since 2026-12-25
 */
class CurrentAdminProviderTest {

    @Test
    void shouldReturnCurrentAdminIdFromStpLogic() {
        StpLogic adminStpLogic = mock(StpLogic.class);
        when(adminStpLogic.getLoginIdAsLong()).thenReturn(5L);
        CurrentAdminProvider provider = new CurrentAdminProvider(adminStpLogic);

        assertEquals(5L, provider.getAdminId());
    }
}
