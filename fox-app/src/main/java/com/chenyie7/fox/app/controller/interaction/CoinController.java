package com.chenyie7.fox.app.controller.interaction;

import com.chenyie7.fox.common.result.Result;
import com.chenyie7.fox.service.interaction.constant.CoinConstants;
import com.chenyie7.fox.service.interaction.dto.CoinGiveRequest;
import com.chenyie7.fox.service.interaction.dto.CoinLedgerQuery;
import com.chenyie7.fox.service.interaction.service.CoinService;
import com.chenyie7.fox.service.interaction.vo.CoinAccountVO;
import com.chenyie7.fox.service.interaction.vo.CoinGiveVO;
import com.chenyie7.fox.service.interaction.vo.CoinLedgerPageVO;
import com.chenyie7.fox.service.interaction.vo.CoinTargetVO;
import com.chenyie7.fox.service.user.security.CurrentUserProvider;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 用户端投币接口：投币、硬币账户、目标投币统计与流水分页。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
@Tag(name = "投币", description = "投币、硬币账户、投币目标统计与硬币流水查询，均需用户登录态")
@RestController
@RequestMapping("/api/coin")
@RequiredArgsConstructor
public class CoinController {

    private final CoinService coinService;

    private final CurrentUserProvider currentUserProvider;

    /**
     * 给目标投币。
     */
    @Operation(summary = "投币",
            description = "目标类型目前仅支持 VIDEO，目标须存在且可投，否则返回 A14001；不能给自己投币（A14002）；"
                    + "同一用户对同一目标累计投币上限由系统配置 coin.give.max-coins-per-target 控制（默认 2），超出返回 A14003；"
                    + "投币人余额不足返回 A14004；单次投币数量取值范围由系统配置 coin.give.min-amount ~ coin.give.max-amount 控制"
                    + "（默认 1~2），非法返回参数错误；投币人扣除对应硬币，视频作者按 coin.author.earn-rate（默认 10%）获得收益"
                    + "（保留 1 位小数，四舍五入）。")
    @PostMapping("/give")
    public Result<CoinGiveVO> give(@Valid @RequestBody CoinGiveRequest request) {
        Long userId = currentUserProvider.getUserId();
        return Result.ok(coinService.giveCoin(userId, request));
    }

    /**
     * 查询当前用户硬币余额。
     */
    @Operation(summary = "查询硬币余额",
            description = "当前用户尚未创建硬币账户时余额返回 0.0。")
    @GetMapping("/account")
    public Result<CoinAccountVO> account() {
        Long userId = currentUserProvider.getUserId();
        return Result.ok(coinService.getAccount(userId));
    }

    /**
     * 查询目标累计总投币数与当前用户已投数。
     */
    @Operation(summary = "查询目标投币数",
            description = "返回目标累计总投币数与当前用户对该目标累计已投硬币数；"
                    + "targetType 去除首尾空白后最长 32 位，targetId 须为正数。")
    @GetMapping("/target")
    public Result<CoinTargetVO> target(
            @Parameter(description = "投币目标类型，目前仅支持 VIDEO（视频），最长 32 位",
                    example = "VIDEO", required = true)
            @RequestParam("targetType") @NotBlank
            @Size(max = CoinConstants.MAX_TARGET_TYPE_LENGTH)
            String targetType,
            @Parameter(description = "投币目标 ID，须为正数", example = "10001", required = true)
            @RequestParam("targetId") @NotNull
            @Positive Long targetId) {
        Long userId = currentUserProvider.getUserId();
        return Result.ok(coinService.getTargetCoins(userId, targetType, targetId));
    }

    /**
     * 分页查询当前用户硬币流水（倒序）。
     */
    @Operation(summary = "查询硬币流水",
            description = "按流水创建时间倒序分页返回当前用户全部流水，包含注册赠送、每日登录赠送、投币支出与作者收益；"
                    + "流水金额带符号，发放类流水 targetType、targetId、counterpartUserId 为空。")
    @GetMapping("/ledger")
    public Result<CoinLedgerPageVO> ledger(@Valid @ParameterObject CoinLedgerQuery query) {
        Long userId = currentUserProvider.getUserId();
        return Result.ok(coinService.listLedger(userId, query));
    }
}
