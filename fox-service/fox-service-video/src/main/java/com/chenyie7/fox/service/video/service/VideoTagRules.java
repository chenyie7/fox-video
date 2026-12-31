package com.chenyie7.fox.service.video.service;

import com.chenyie7.fox.common.exception.BizException;
import com.chenyie7.fox.service.video.exception.VideoErrorCodeEnum;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;

/**
 * 视频标签清洗与校验规则：最大标签数与单标签最大长度由调用方传入（来自系统配置，默认 5 个 / 20 字）。
 *
 * @author chenyie7
 * @since 2026-12-28
 */
public final class VideoTagRules {

    private VideoTagRules() {
    }

    /**
     * 清洗并校验标签：trim 后为空忽略；单标签 1~maxTagLength 字；去重后最多 maxTags 个；
     * 除首尾空白外按原样保留；入参为 null 时返回空列表。
     */
    public static List<String> normalize(List<String> tags, int maxTags, int maxTagLength) {
        if (tags == null) {
            return Collections.emptyList();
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
            if (!isValidTag(trimmed, maxTagLength)) {
                throw new BizException(VideoErrorCodeEnum.VIDEO_TAG_INVALID);
            }
            normalized.add(trimmed);
            if (normalized.size() > maxTags) {
                throw new BizException(VideoErrorCodeEnum.VIDEO_TAG_COUNT_EXCEEDED);
            }
        }
        return new ArrayList<>(normalized);
    }

    /**
     * 校验已存储的标签是否仍符合规则（用于提交稿件前复核）。
     */
    public static void validateStored(Collection<String> tags, int maxTags, int maxTagLength) {
        if (tags == null || tags.isEmpty()) {
            return;
        }
        if (tags.size() > maxTags) {
            throw new BizException(VideoErrorCodeEnum.VIDEO_TAG_COUNT_EXCEEDED);
        }
        for (String tag : tags) {
            if (tag == null || !isValidTag(tag, maxTagLength)) {
                throw new BizException(VideoErrorCodeEnum.VIDEO_TAG_INVALID);
            }
        }
    }

    private static boolean isValidTag(String tag, int maxTagLength) {
        if (tag.isEmpty() || tag.length() > maxTagLength) {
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
