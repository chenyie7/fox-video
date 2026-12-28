package com.chenyie7.fox.service.interaction.coin.controller;

import com.chenyie7.fox.common.result.Result;
import com.chenyie7.fox.service.interaction.coin.constant.CoinConstants;
import com.chenyie7.fox.service.interaction.coin.dto.CoinGiveRequest;
import com.chenyie7.fox.service.interaction.coin.dto.CoinLedgerQuery;
import com.chenyie7.fox.service.interaction.coin.service.CoinService;
import com.chenyie7.fox.service.interaction.coin.vo.CoinAccountVO;
import com.chenyie7.fox.service.interaction.coin.vo.CoinGiveVO;
import com.chenyie7.fox.service.interaction.coin.vo.CoinLedgerPageVO;
import com.chenyie7.fox.service.interaction.coin.vo.CoinTargetVO;
import com.chenyie7.fox.service.user.security.CurrentUserProvider;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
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
@RestController
@RequestMapping("/api/coin")
@RequiredArgsConstructor
public class CoinController {

    private final CoinService coinService;

    private final CurrentUserProvider currentUserProvider;

    /**
     * 给目标投币。
     */
    @PostMapping("/give")
    public Result<CoinGiveVO> give(@Valid @RequestBody CoinGiveRequest request) {
        Long userId = currentUserProvider.getUserId();
        return Result.ok(coinService.giveCoin(userId, request));
    }

    /**
     * 查询当前用户硬币余额。
     */
    @GetMapping("/account")
    public Result<CoinAccountVO> account() {
        Long userId = currentUserProvider.getUserId();
        return Result.ok(coinService.getAccount(userId));
    }

    /**
     * 查询目标累计总投币数与当前用户已投数。
     */
    @GetMapping("/target")
    public Result<CoinTargetVO> target(
            @RequestParam("targetType") @NotBlank(message = "目标类型不能为空")
            @Size(max = CoinConstants.MAX_TARGET_TYPE_LENGTH, message = "目标类型长度不能超过 32 位")
            String targetType,
            @RequestParam("targetId") @NotNull(message = "目标ID不能为空")
            @Positive(message = "目标ID必须为正数") Long targetId) {
        Long userId = currentUserProvider.getUserId();
        return Result.ok(coinService.getTargetCoins(userId, targetType, targetId));
    }

    /**
     * 分页查询当前用户硬币流水（倒序）。
     */
    @GetMapping("/ledger")
    public Result<CoinLedgerPageVO> ledger(@Valid CoinLedgerQuery query) {
        Long userId = currentUserProvider.getUserId();
        return Result.ok(coinService.listLedger(userId, query));
    }
}
