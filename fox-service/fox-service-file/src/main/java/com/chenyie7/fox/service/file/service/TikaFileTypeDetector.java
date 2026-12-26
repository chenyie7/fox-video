package com.chenyie7.fox.service.file.service;

import java.util.Locale;
import org.apache.tika.Tika;

/**
 * 基于 Apache Tika 的文件真实类型检测实现。
 * <p>
 * 只把内容字节交给 Tika 检测，不传文件名，避免扩展名提示干扰结果。
 * Tika 对 MP4（ftyp isom 等非 mp41/mp42 brand）会返回 video/quicktime，
 * 对 WebM 会返回 Matroska 类型，这里根据 ftyp brand 与 EBML DocType 做一次细分，
 * 使其与扩展名白名单中的 video/mp4、video/quicktime、video/webm 对齐。
 *
 * @author chenyie7
 * @date 2026/12/27
 */
public class TikaFileTypeDetector implements FileTypeDetector {

    private static final String DEFAULT_CONTENT_TYPE = "application/octet-stream";

    private static final String VIDEO_MP4 = "video/mp4";

    private static final String VIDEO_QUICKTIME = "video/quicktime";

    private static final String VIDEO_WEBM = "video/webm";

    private static final String APPLICATION_X_MATROSKA = "application/x-matroska";

    private static final String VIDEO_X_MATROSKA = "video/x-matroska";

    private static final int FTYP_OFFSET = 4;

    private static final int FTYP_BRAND_OFFSET = 8;

    private static final int FTYP_BRAND_LENGTH = 4;

    private static final int EBML_HEADER_SIZE = 4;

    private static final int WEBM_DOC_TYPE_SCAN_LIMIT = 64;

    private static final byte[] FTYP = {'f', 't', 'y', 'p'};

    private static final byte[] QUICKTIME_BRAND = {'q', 't', ' ', ' '};

    private static final byte[] EBML_HEADER = {0x1A, 0x45, (byte) 0xDF, (byte) 0xA3};

    private static final byte[] WEBM_DOC_TYPE = {'w', 'e', 'b', 'm'};

    private final Tika tika;

    public TikaFileTypeDetector() {
        this(new Tika());
    }

    TikaFileTypeDetector(Tika tika) {
        this.tika = tika;
    }

    @Override
    public String detect(byte[] content) {
        if (content == null || content.length == 0) {
            return DEFAULT_CONTENT_TYPE;
        }
        String normalized = normalize(tika.detect(content));
        if (normalized.isEmpty()) {
            return DEFAULT_CONTENT_TYPE;
        }
        return refineContainerType(content, normalized);
    }

    private String refineContainerType(byte[] content, String detected) {
        if (VIDEO_QUICKTIME.equals(detected) && isMp4Ftyp(content)) {
            return VIDEO_MP4;
        }
        if (isMatroskaType(detected) && isWebmDocument(content)) {
            return VIDEO_WEBM;
        }
        return detected;
    }

    private boolean isMp4Ftyp(byte[] content) {
        if (!matchesAt(content, FTYP_OFFSET, FTYP)) {
            return false;
        }
        return !matchesAt(content, FTYP_BRAND_OFFSET, QUICKTIME_BRAND);
    }

    private boolean isWebmDocument(byte[] content) {
        if (!matchesAt(content, 0, EBML_HEADER)) {
            return false;
        }
        int scanEnd = Math.min(content.length, WEBM_DOC_TYPE_SCAN_LIMIT);
        for (int offset = EBML_HEADER_SIZE; offset <= scanEnd - WEBM_DOC_TYPE.length; offset++) {
            if (matchesAt(content, offset, WEBM_DOC_TYPE)) {
                return true;
            }
        }
        return false;
    }

    private boolean isMatroskaType(String detected) {
        return APPLICATION_X_MATROSKA.equals(detected) || VIDEO_X_MATROSKA.equals(detected);
    }

    private boolean matchesAt(byte[] content, int offset, byte[] expected) {
        if (offset < 0 || offset + expected.length > content.length) {
            return false;
        }
        for (int i = 0; i < expected.length; i++) {
            if (content[offset + i] != expected[i]) {
                return false;
            }
        }
        return true;
    }

    private String normalize(String contentType) {
        if (contentType == null) {
            return "";
        }
        String normalized = contentType.trim().toLowerCase(Locale.ROOT);
        int semicolon = normalized.indexOf(';');
        if (semicolon >= 0) {
            normalized = normalized.substring(0, semicolon).trim();
        }
        return normalized;
    }
}
