package com.chenyie7.fox.service.interaction.mapper;

import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.io.Resources;
import org.apache.ibatis.session.Configuration;
import org.junit.jupiter.api.Test;

/**
 * 收藏 Mapper XML 可被 MyBatis 正常解析并注册全部语句。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
class FavoriteMapperXmlTest {

    @Test
    void shouldParseBothMapperXmlFilesAndRegisterStatements() throws Exception {
        Configuration configuration = new MybatisConfiguration();
        configuration.setMapUnderscoreToCamelCase(true);
        parse(configuration, "mapper/FavoriteFolderMapper.xml");
        parse(configuration, "mapper/FavoriteItemMapper.xml");

        assertNotNull(configuration.getMappedStatement(
                "com.chenyie7.fox.service.interaction.mapper.FavoriteFolderMapper.selectByIdsForUpdate"));
        assertNotNull(configuration.getMappedStatement(
                "com.chenyie7.fox.service.interaction.mapper.FavoriteFolderMapper.insertDefaultFolder"));
        assertNotNull(configuration.getMappedStatement(
                "com.chenyie7.fox.service.interaction.mapper.FavoriteItemMapper.insertIgnore"));
        assertNotNull(configuration.getMappedStatement(
                "com.chenyie7.fox.service.interaction.mapper.FavoriteItemMapper.selectPageByFolderId"));
        assertNotNull(configuration.getMappedStatement(
                "com.chenyie7.fox.service.interaction.mapper.FavoriteItemMapper.countDistinctUsersByTargetIds"));
    }

    private void parse(Configuration configuration, String resource) throws Exception {
        try (java.io.InputStream inputStream = Resources.getResourceAsStream(resource)) {
            XMLMapperBuilder builder = new XMLMapperBuilder(inputStream, configuration, resource,
                    configuration.getSqlFragments());
            builder.parse();
        }
    }
}
