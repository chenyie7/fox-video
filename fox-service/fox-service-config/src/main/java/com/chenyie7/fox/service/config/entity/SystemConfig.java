package com.chenyie7.fox.service.config.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.chenyie7.fox.common.entity.BaseEntity;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 系统配置项：可动态调整的业务参数，配置值统一以字符串存储。
 *
 * @author chenyie7
 * @since 2026-12-31
 */
@Getter
@Setter
@ToString(callSuper = true)
@TableName("sys_config")
public class SystemConfig extends BaseEntity {

    /**
     * 配置键，未删除记录唯一
     */
    private String configKey;

    /**
     * 配置值，按 valueType 解析
     */
    private String configValue;

    /**
     * 值类型：1 整数，2 小数，3 字符串，4 布尔
     */
    private Integer valueType;

    /**
     * 配置分组：coin / comment / video
     */
    private String configGroup;

    /**
     * 配置名称（管理端展示名）
     */
    private String configName;

    /**
     * 备注说明
     */
    private String remark;
}
