package com.chenyie7.fox.service.config.integration;

import com.baomidou.mybatisplus.autoconfigure.MybatisPlusAutoConfiguration;
import com.chenyie7.fox.framework.concurrent.ThreadPoolConfig;
import com.chenyie7.fox.framework.config.JacksonConfig;
import com.chenyie7.fox.framework.config.RedisConfig;
import com.chenyie7.fox.framework.util.RedisUtils;
import com.chenyie7.fox.service.config.cache.SystemConfigCache;
import com.chenyie7.fox.service.config.mapper.SystemConfigMapper;
import com.chenyie7.fox.service.config.service.SystemConfigService;
import org.apache.ibatis.annotations.Mapper;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.data.redis.autoconfigure.DataRedisAutoConfiguration;
import org.springframework.boot.flyway.autoconfigure.FlywayAutoConfiguration;
import org.springframework.boot.jackson.autoconfigure.JacksonAutoConfiguration;
import org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration;
import org.springframework.boot.jdbc.autoconfigure.DataSourceTransactionManagerAutoConfiguration;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.EnableTransactionManagement;

/**
 * 系统配置集成测试最小应用上下文：仅启用数据源、Flyway、MyBatis-Plus、Redis、事务管理与系统配置服务。
 *
 * @author chenyie7
 * @since 2026-12-31
 */
@SpringBootConfiguration
@EnableTransactionManagement(proxyTargetClass = true)
@Import({
        DataSourceAutoConfiguration.class,
        DataSourceTransactionManagerAutoConfiguration.class,
        FlywayAutoConfiguration.class,
        JacksonAutoConfiguration.class,
        JacksonConfig.class,
        RedisConfig.class,
        RedisUtils.class,
        DataRedisAutoConfiguration.class,
        MybatisPlusAutoConfiguration.class,
        ThreadPoolConfig.class,
        SystemConfigCache.class,
        SystemConfigService.class
})
@MapperScan(basePackages = "com.chenyie7.fox.service.config.mapper", annotationClass = Mapper.class)
public class SystemConfigIntegrationTestApplication {
}
