package com.chenyie7.fox.service.config.mapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import java.io.InputStream;
import java.util.Arrays;
import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.io.Resources;
import org.apache.ibatis.mapping.SqlCommandType;
import org.apache.ibatis.session.Configuration;
import org.junit.jupiter.api.Test;

/**
 * 系统配置 Mapper XML 可被 MyBatis 正常解析并注册全部语句。
 *
 * @author chenyie7
 * @since 2026-12-31
 */
class SystemConfigMapperXmlTest {

    private static final String MAPPER_RESOURCE = "mapper/SystemConfigMapper.xml";

    private static final String NAMESPACE = "com.chenyie7.fox.service.config.mapper.SystemConfigMapper.";

    @Test
    void shouldParseMapperXmlAndRegisterAllStatements() throws Exception {
        Configuration configuration = new MybatisConfiguration();
        configuration.setMapUnderscoreToCamelCase(true);
        try (InputStream inputStream = Resources.getResourceAsStream(MAPPER_RESOURCE)) {
            XMLMapperBuilder builder = new XMLMapperBuilder(inputStream, configuration, MAPPER_RESOURCE,
                    configuration.getSqlFragments());
            builder.parse();
        }

        for (String id : Arrays.asList("selectByConfigKey", "selectByConfigKeysForUpdate",
                "selectListByGroup", "updateValueByConfigKey")) {
            assertNotNull(configuration.getMappedStatement(NAMESPACE + id), "缺少语句: " + id);
        }
        assertEquals(SqlCommandType.UPDATE,
                configuration.getMappedStatement(NAMESPACE + "updateValueByConfigKey").getSqlCommandType());
    }
}
