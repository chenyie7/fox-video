package com.chenyie7.fox.service.video.service;

import com.chenyie7.fox.common.exception.BizException;
import com.chenyie7.fox.service.video.exception.VideoErrorCodeEnum;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;

/**
 * 视频标签清洗与校验规则。
 *
 * @author chenyie7
 * @since 2026-12-28
 */
public final class VideoTagRules {

    /**
     * 单稿件最大标签数
     */
    public static final int MAX_TAGS = 5;

    /**
     * 单个标签最大长度
     */
    public static final int MAX_TAG_LENGTH = 20;

    private VideoTagRules() {
    }

    /**
     * 清洗并校验标签：trim 后为空忽略；1~20 字；去重后最多 5 个；
     * 除首尾空白外按原样保留。
     */
    public static List<String> normalize(List<String> tags) {
        if (tags == null) {
            return null;
        }
        LinkedHashSet<String> normalized = new LinkedHashSet<>();
        for (String raw : tags) {
            if (raw == null) {
                continue;
            }
            String trimmed = raw.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            if (!isValidTag(trimmed)) {
                throw new BizException(VideoErrorCodeEnum.VIDEO_TAG_INVALID);
            }
            normalized.add(trimmed);
            if (normalized.size() > MAX_TAGS) {
                throw new BizException(VideoErrorCodeEnum.VIDEO_TAG_COUNT_EXCEEDED);
            }
        }
        return new ArrayList<>(normalized);
    }

    /**
     * 校验已存储的标签是否仍符合规则（用于提交稿件前复核）。
     */
    public static void validateStored(Collection<String> tags) {
        if (tags == null || tags.isEmpty()) {
            return;
        }
        if (tags.size() > MAX_TAGS) {
            throw new BizException(VideoErrorCodeEnum.VIDEO_TAG_COUNT_EXCEEDED);
        }
        for (String tag : tags) {
            if (tag == null || !isValidTag(tag)) {
                throw new BizException(VideoErrorCodeEnum.VIDEO_TAG_INVALID);
            }
        }
    }

    private static boolean isValidTag(String tag) {
        if (tag.isEmpty() || tag.length() > MAX_TAG_LENGTH) {
            return false;
        }
        for (int i = 0; i < tag.length(); i++) {
            char c = tag.charAt(i);
            if (Character.isISOControl(c)) {
                return false;
            }
        }
        return true;
    }
}
