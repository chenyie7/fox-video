package com.chenyie7.fox.service.config.vo;

import com.chenyie7.fox.service.config.entity.SystemConfig;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 系统配置项展示结果。
 *
 * @author chenyie7
 * @since 2026-12-31
 */
@Schema(description = "系统配置项展示结果")
@Getter
@Setter
@ToString
public class SystemConfigVO {

    /**
     * 配置 ID
     */
    @Schema(description = "配置 ID", example = "10001", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long id;

    /**
     * 配置键
     */
    @Schema(description = "配置键", example = "coin.give.max-amount", requiredMode = Schema.RequiredMode.REQUIRED)
    private String configKey;

    /**
     * 配置值（统一字符串表示）
     */
    @Schema(description = "配置值（统一字符串表示）", example = "2", requiredMode = Schema.RequiredMode.REQUIRED)
    private String configValue;

    /**
     * 值类型编码：1 整数，2 小数，3 字符串，4 布尔
     */
    @Schema(description = "值类型：1 整数，2 小数，3 字符串，4 布尔", example = "1",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer valueType;

    /**
     * 配置分组：coin 投币，comment 评论，video 视频
     */
    @Schema(description = "配置分组：coin 投币，comment 评论，video 视频", example = "coin",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String configGroup;

    /**
     * 配置名称
     */
    @Schema(description = "配置名称", example = "单次投币最多硬币数", requiredMode = Schema.RequiredMode.REQUIRED)
    private String configName;

    /**
     * 备注说明
     */
    @Schema(description = "备注说明", example = "单次投币允许的最多硬币数", requiredMode = Schema.RequiredMode.REQUIRED)
    private String remark;

    /**
     * 更新时间（数据库落库时间）
     */
    @Schema(description = "更新时间", example = "2026-12-31T10:00:00")
    private LocalDateTime updateTime;

    /**
     * 由实体转换为展示结果。
     */
    public static SystemConfigVO from(SystemConfig config) {
        SystemConfigVO vo = new SystemConfigVO();
        vo.setId(config.getId());
        vo.setConfigKey(config.getConfigKey());
        vo.setConfigValue(config.getConfigValue());
        vo.setValueType(config.getValueType());
        vo.setConfigGroup(config.getConfigGroup());
        vo.setConfigName(config.getConfigName());
        vo.setRemark(config.getRemark());
        vo.setUpdateTime(config.getUpdateTime());
        return vo;
    }
}
