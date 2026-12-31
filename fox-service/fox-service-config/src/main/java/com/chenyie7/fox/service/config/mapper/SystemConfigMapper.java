package com.chenyie7.fox.service.config.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chenyie7.fox.service.config.entity.SystemConfig;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 系统配置 Mapper。
 *
 * @author chenyie7
 * @since 2026-12-31
 */
@Mapper
public interface SystemConfigMapper extends BaseMapper<SystemConfig> {

    /**
     * 按配置键查询未删除的配置项。
     *
     * @param configKey 配置键
     * @return 配置项，不存在返回 null
     */
    SystemConfig selectByConfigKey(@Param("configKey") String configKey);

    /**
     * 按配置键锁定未删除的配置项（SELECT ... FOR UPDATE），按 ID 升序加锁避免死锁。
     *
     * @param configKeys 配置键集合（非空）
     * @return 被锁定的配置项列表
     */
    List<SystemConfig> selectByConfigKeysForUpdate(@Param("configKeys") List<String> configKeys);

    /**
     * 查询配置项列表，可按分组过滤，按分组、ID 升序排列。
     *
     * @param group 配置分组，为空时查询全部
     * @return 配置项列表
     */
    List<SystemConfig> selectListByGroup(@Param("group") String group);

    /**
     * 按配置键更新配置值。
     *
     * @param configKey   配置键
     * @param configValue 新配置值
     * @return 更新行数
     */
    int updateValueByConfigKey(@Param("configKey") String configKey,
                               @Param("configValue") String configValue);
}
