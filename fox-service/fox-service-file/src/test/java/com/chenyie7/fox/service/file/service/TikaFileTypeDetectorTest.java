package com.chenyie7.fox.service.file.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.nio.charset.StandardCharsets;
import org.apache.tika.Tika;
import org.junit.jupiter.api.Test;

/**
 * {@link TikaFileTypeDetector} 单元测试。
 *
 * @author chenyie7
 * @date 2026/12/27
 */
class TikaFileTypeDetectorTest {

    private final TikaFileTypeDetector detector = new TikaFileTypeDetector();

    @Test
    void shouldDetectPngJpegAndWebpByMagicBytes() {
        byte[] png = bytes(0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A,
                0, 0, 0, 0x0D, 'I', 'H', 'D', 'R', 0, 0, 0, 1, 0, 0, 0, 1, 8, 6, 0, 0, 0);
        byte[] jpeg = bytes(0xFF, 0xD8, 0xFF, 0xE0, 0, 0x10, 'J', 'F', 'I', 'F', 0,
                1, 1, 0, 0, 1, 0, 1, 0, 0, 0xFF, 0xD9);
        byte[] webp = bytes('R', 'I', 'F', 'F', 0x1A, 0, 0, 0, 'W', 'E', 'B', 'P', 'V', 'P', '8', ' ',
                0x0E, 0, 0, 0, 0x30, 0x01, 0, 0x9D, 0x01, 0x2A, 1, 0, 1, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0);

        assertEquals("image/png", detector.detect(png));
        assertEquals("image/jpeg", detector.detect(jpeg));
        assertEquals("image/webp", detector.detect(webp));
    }

    @Test
    void shouldDetectMp4AndMovByFtypBrand() {
        byte[] mp4 = bytes(0, 0, 0, 0x18, 'f', 't', 'y', 'p', 'i', 's', 'o', 'm',
                0, 0, 0x02, 0, 'i', 's', 'o', 'm', 'm', 'p', '4', '1');
        byte[] mov = bytes(0, 0, 0, 0x14, 'f', 't', 'y', 'p', 'q', 't', ' ', ' ',
                0, 0, 0, 0, 'q', 't', ' ', ' ');

        assertEquals("video/mp4", detector.detect(mp4));
        assertEquals("video/quicktime", detector.detect(mov));
    }

    @Test
    void shouldDetectWebmFromEbmlDocType() {
        byte[] webm = bytes(0x1A, 0x45, 0xDF, 0xA3, 0x9F, 0x42, 0x86, 0x81, 0x01, 0x42, 0xF7, 0x81,
                0x01, 0x42, 0xF2, 0x81, 0x04, 0x42, 0xF3, 0x81, 0x08, 0x42, 0x82, 0x84,
                'w', 'e', 'b', 'm', 0x42, 0x87, 0x81, 0x02, 0x42, 0x85, 0x81, 0x02);

        assertEquals("video/webm", detector.detect(webm));
    }

    @Test
    void shouldDetectTextAndReturnDefaultForUnknownOrEmptyContent() {
        assertEquals("text/plain", detector.detect("hello world".getBytes(StandardCharsets.UTF_8)));
        assertEquals("application/octet-stream", detector.detect(bytes(0x00, 0x01, 0x02, 0xFE, 0xFF, 0x7F)));
        assertEquals("application/octet-stream", detector.detect(new byte[0]));
        assertEquals("application/octet-stream", detector.detect(null));
    }

    @Test
    void shouldNormalizeTikaTypeAndStripParameters() {
        Tika tika = mock(Tika.class);
        when(tika.detect(any(byte[].class))).thenReturn("Text/Plain; charset=UTF-8");
        TikaFileTypeDetector mockedDetector = new TikaFileTypeDetector(tika);

        assertEquals("text/plain", mockedDetector.detect("hello".getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    void shouldReturnDefaultWhenTikaReturnsBlankType() {
        Tika tika = mock(Tika.class);
        when(tika.detect(any(byte[].class))).thenReturn("  ");
        TikaFileTypeDetector mockedDetector = new TikaFileTypeDetector(tika);

        assertEquals("application/octet-stream", mockedDetector.detect("hello".getBytes(StandardCharsets.UTF_8)));
    }

    private byte[] bytes(int... values) {
        byte[] content = new byte[values.length];
        for (int i = 0; i < values.length; i++) {
            content[i] = (byte) values[i];
        }
        return content;
    }
}
