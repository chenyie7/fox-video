package com.chenyie7.fox.admin.controller.config;

import com.chenyie7.fox.common.result.Result;
import com.chenyie7.fox.service.config.dto.SystemConfigUpdateRequest;
import com.chenyie7.fox.service.config.service.SystemConfigService;
import com.chenyie7.fox.service.config.vo.SystemConfigVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理端系统配置管理接口。
 *
 * @author chenyie7
 * @since 2026-12-31
 */
@Tag(name = "系统配置", description = "管理端系统配置管理接口：查询配置列表、更新配置值，均需管理员登录及对应权限码")
@RestController
@RequestMapping("/admin/config")
@RequiredArgsConstructor
public class SystemConfigController {

    /**
     * 系统配置服务
     */
    private final SystemConfigService systemConfigService;

    /**
     * 查询系统配置列表，可按分组过滤。
     */
    @Operation(summary = "查询系统配置列表",
            description = "需要权限码：config:list；返回全部未删除配置项，可按分组（coin / comment / video）过滤，按分组、ID 升序排列。")
    @GetMapping("/list")
    public Result<List<SystemConfigVO>> list(
            @Parameter(description = "配置分组：coin 投币，comment 评论，video 视频，最长 50 位", example = "coin")
            @RequestParam(value = "group", required = false) @Size(max = 50) String group) {
        return Result.ok(systemConfigService.list(group));
    }

    /**
     * 更新系统配置项。
     */
    @Operation(summary = "更新系统配置项",
            description = "需要权限码：config:update；仅允许修改已有配置项的值，按配置项类型校验取值范围、小数位及跨字段约束，非法返回参数错误；"
                    + "更新成功后清除缓存，新值无需重启即时生效。")
    @PostMapping("/update")
    public Result<SystemConfigVO> update(@Valid @RequestBody SystemConfigUpdateRequest request) {
        return Result.ok(systemConfigService.update(request));
    }
}
