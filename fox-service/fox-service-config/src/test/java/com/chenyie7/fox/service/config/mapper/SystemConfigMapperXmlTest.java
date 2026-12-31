package com.chenyie7.fox.service.config.mapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import java.io.InputStream;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.io.Resources;
import org.apache.ibatis.mapping.MappedStatement;
import org.apache.ibatis.mapping.SqlCommandType;
import org.apache.ibatis.session.Configuration;
import org.junit.jupiter.api.Test;

/**
 * 系统配置 Mapper XML 可被 MyBatis 正常解析，语句语义（锁定顺序、更新条件、参数化）符合预期。
 *
 * @author chenyie7
 * @since 2026-12-31
 */
class SystemConfigMapperXmlTest {

    private static final String MAPPER_RESOURCE = "mapper/SystemConfigMapper.xml";

    private static final String NAMESPACE = "com.chenyie7.fox.service.config.mapper.SystemConfigMapper.";

    @Test
    void shouldParseMapperXmlAndRegisterAllStatements() throws Exception {
        Configuration configuration = parse();

        for (String id : Arrays.asList("selectByConfigKey", "selectByConfigKeysForUpdate",
                "selectListByGroup", "updateValueByConfigKey")) {
            assertNotNull(configuration.getMappedStatement(NAMESPACE + id), "缺少语句: " + id);
        }
        assertEquals(SqlCommandType.UPDATE,
                configuration.getMappedStatement(NAMESPACE + "updateValueByConfigKey").getSqlCommandType());
    }

    @Test
    void shouldLockRowsInIdAscendingOrderWithForUpdateAndBindParameters() throws Exception {
        Configuration configuration = parse();
        MappedStatement statement = configuration.getMappedStatement(NAMESPACE + "selectByConfigKeysForUpdate");
        Map<String, Object> param = new HashMap<>();
        param.put("configKeys", Arrays.asList("coin.give.min-amount", "coin.give.max-amount"));

        String sql = normalize(statement.getBoundSql(param).getSql());

        assertTrue(sql.contains("WHERE config_key IN"), sql);
        assertTrue(sql.contains("AND is_deleted = false"), sql);
        assertTrue(sql.contains("ORDER BY id ASC FOR UPDATE"), sql);
        assertFalse(sql.contains("${"), sql);
    }

    @Test
    void shouldUpdateValueWithKeyAndNotDeletedCondition() throws Exception {
        Configuration configuration = parse();
        MappedStatement statement = configuration.getMappedStatement(NAMESPACE + "updateValueByConfigKey");
        Map<String, Object> param = new HashMap<>();
        param.put("configKey", "coin.give.max-amount");
        param.put("configValue", "3");

        String sql = normalize(statement.getBoundSql(param).getSql());

        assertTrue(sql.contains("UPDATE sys_config SET config_value = ?"), sql);
        assertTrue(sql.contains("update_time = now()"), sql);
        assertTrue(sql.contains("WHERE config_key = ? AND is_deleted = false"), sql);
        assertFalse(sql.contains("${"), sql);
    }

    @Test
    void shouldFilterListByGroupOnlyWhenGroupProvided() throws Exception {
        Configuration configuration = parse();
        MappedStatement statement = configuration.getMappedStatement(NAMESPACE + "selectListByGroup");

        Map<String, Object> noGroup = new HashMap<>();
        noGroup.put("group", null);
        String sqlWithoutGroup = normalize(statement.getBoundSql(noGroup).getSql());
        assertFalse(sqlWithoutGroup.contains("config_group ="), sqlWithoutGroup);

        Map<String, Object> withGroup = new HashMap<>();
        withGroup.put("group", "coin");
        String sqlWithGroup = normalize(statement.getBoundSql(withGroup).getSql());
        assertTrue(sqlWithGroup.contains("AND config_group = ?"), sqlWithGroup);
        assertTrue(sqlWithGroup.contains("ORDER BY config_group ASC, id ASC"), sqlWithGroup);
    }

    private Configuration parse() throws Exception {
        Configuration configuration = new MybatisConfiguration();
        configuration.setMapUnderscoreToCamelCase(true);
        try (InputStream inputStream = Resources.getResourceAsStream(MAPPER_RESOURCE)) {
            XMLMapperBuilder builder = new XMLMapperBuilder(inputStream, configuration, MAPPER_RESOURCE,
                    configuration.getSqlFragments());
            builder.parse();
        }
        return configuration;
    }

    private static String normalize(String sql) {
        return sql.replaceAll("\\s+", " ").trim();
    }
}
