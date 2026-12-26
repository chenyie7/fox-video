package com.chenyie7.fox.framework.config;

import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.core.incrementer.IdentifierGenerator;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.OptimisticLockerInnerInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import me.ahoo.cosid.snowflake.SnowflakeId;
import org.apache.ibatis.annotations.Mapper;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * MyBatis-Plus 配置。
 */
@Configuration
@MapperScan(basePackages = "com.chenyie7.fox.service", annotationClass = Mapper.class)
public class MybatisPlusConfig {

    /**
     * 单页最大条数限制
     */
    private static final long MAX_PAGE_LIMIT = 500L;

    /**
     * 将 MyBatis-Plus 的主键生成委托给 CosId 雪花算法。
     */
    @Bean
    public IdentifierGenerator identifierGenerator(SnowflakeId snowflakeId) {
        return entity -> snowflakeId.generate();
    }

    /**
     * MyBatis-Plus 拦截器：乐观锁与分页插件。
     */
    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        interceptor.addInnerInterceptor(new OptimisticLockerInnerInterceptor());
        PaginationInnerInterceptor pagination = new PaginationInnerInterceptor(DbType.POSTGRE_SQL);
        pagination.setMaxLimit(MAX_PAGE_LIMIT);
        interceptor.addInnerInterceptor(pagination);
        return interceptor;
    }
}
