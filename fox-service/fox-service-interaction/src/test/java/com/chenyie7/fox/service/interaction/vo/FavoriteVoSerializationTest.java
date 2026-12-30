package com.chenyie7.fox.service.interaction.vo;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.chenyie7.fox.framework.config.JacksonConfig;
import com.chenyie7.fox.service.interaction.enums.FavoriteVisibilityEnum;
import java.util.Arrays;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

/**
 * 收藏响应 VO 在 Long 转字符串序列化配置下的数值类型测试。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
class FavoriteVoSerializationTest {

    private final JsonMapper mapper = buildMapper();

    @Test
    void shouldSerializeFolderIdAsStringAndCountAsNumberAndOmitNullContainsTarget() {
        FavoriteFolderVO folder = FavoriteFolderVO.builder()
                .folderId(927309179838791681L)
                .name("默认收藏夹")
                .visibility(FavoriteVisibilityEnum.PRIVATE)
                .defaultFlag(true)
                .sortOrder(0)
                .itemCount(3L)
                .containsTarget(null)
                .build();

        String json = mapper.writeValueAsString(folder);

        assertTrue(json.contains("\"folderId\":\"927309179838791681\""));
        assertTrue(json.contains("\"itemCount\":3"));
        assertFalse(json.contains("\"itemCount\":\"3\""));
        assertTrue(json.contains("\"isDefault\":true"));
        assertFalse(json.contains("defaultFlag"));
        assertTrue(json.contains("\"visibility\":\"PRIVATE\""));
        assertFalse(json.contains("containsTarget"));
    }

    @Test
    void shouldSerializeStatusCountAsNumberAndFolderIdsAsStrings() {
        FavoriteStatusVO status = FavoriteStatusVO.builder()
                .favorited(true)
                .favoriteCount(5L)
                .folderIds(Arrays.asList(927309179838791681L, 2L))
                .build();

        String json = mapper.writeValueAsString(status);

        assertTrue(json.contains("\"favorited\":true"));
        assertTrue(json.contains("\"favoriteCount\":5"));
        assertFalse(json.contains("\"favoriteCount\":\"5\""));
        assertTrue(json.contains("\"folderIds\":[\"927309179838791681\",\"2\"]"));
    }

    @Test
    void shouldSerializeItemTargetIdAsStringAndPageCountsAsNumbers() {
        FavoriteItemPageVO page = FavoriteItemPageVO.builder()
                .records(Arrays.asList(FavoriteItemVO.builder()
                        .targetType("VIDEO")
                        .targetId(927309179838791681L)
                        .build()))
                .total(1L)
                .pageNum(1L)
                .pageSize(20L)
                .folderId(927309179838791681L)
                .itemCount(1L)
                .build();

        String json = mapper.writeValueAsString(page);

        assertTrue(json.contains("\"targetId\":\"927309179838791681\""));
        assertTrue(json.contains("\"folderId\":\"927309179838791681\""));
        assertTrue(json.contains("\"total\":1"));
        assertTrue(json.contains("\"itemCount\":1"));
    }

    private static JsonMapper buildMapper() {
        JsonMapper.Builder builder = JsonMapper.builder();
        JacksonConfig.configureLongToString(builder);
        return builder.build();
    }
}
