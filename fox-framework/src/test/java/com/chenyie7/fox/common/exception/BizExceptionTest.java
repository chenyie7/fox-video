package com.chenyie7.fox.common.exception;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/**
 * {@link BizException} 单元测试。
 *
 * @author chenyie7
 * @since 2026-12-31
 */
class BizExceptionTest {

    @Test
    void shouldFormatEnumMessageWithPlaceholderArgs() {
        BizException ex = BizException.of(TestBizErrorCodeEnum.MESSAGE_WITH_ARG, "3");

        assertEquals("分片 3 尚未上传", ex.getMessage());
        assertEquals(TestBizErrorCodeEnum.MESSAGE_WITH_ARG.getCode(), ex.getCode());
        assertEquals(TestBizErrorCodeEnum.MESSAGE_WITH_ARG, ex.getErrorCode());
        assertArrayEquals(new Object[]{"3"}, ex.getArgs());
    }

    @Test
    void shouldUseEnumMessageWithoutArgs() {
        BizException ex = new BizException(TestBizErrorCodeEnum.PLAIN);

        assertEquals("枚举默认文案", ex.getMessage());
        assertEquals(0, ex.getArgs().length);
    }

    @Test
    void shouldNormalizeNumericArgsToPlainStringsWithoutGrouping() {
        BizException ex = BizException.of(TestBizErrorCodeEnum.MESSAGE_WITH_ARG, 1000L);

        assertEquals("分片 1000 尚未上传", ex.getMessage());
        assertArrayEquals(new Object[]{"1000"}, ex.getArgs());
    }

    @Test
    void shouldNormalizeArgsInFormatMessage() {
        String message = BizException.formatMessage("数量 {0}，比例 {1}", new Object[]{1000, 0.5});

        assertEquals("数量 1000，比例 0.5", message);
    }

    @Test
    void shouldReturnPatternUnchangedWhenNoArgs() {
        assertEquals("原样 {0}", BizException.formatMessage("原样 {0}", new Object[0]));
        assertEquals("原样", BizException.formatMessage("原样", null));
    }

    private enum TestBizErrorCodeEnum implements ErrorCode {

        PLAIN("T10001", "枚举默认文案"),

        MESSAGE_WITH_ARG("T10002", "分片 {0} 尚未上传");

        private final String code;

        private final String message;

        TestBizErrorCodeEnum(String code, String message) {
            this.code = code;
            this.message = message;
        }

        @Override
        public String getCode() {
            return code;
        }

        @Override
        public String getMessage() {
            return message;
        }
    }
}
