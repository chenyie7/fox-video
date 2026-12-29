package com.chenyie7.fox.service.auth.controller;

import com.chenyie7.fox.common.result.Result;
import com.chenyie7.fox.service.auth.dto.CodeLoginRequest;
import com.chenyie7.fox.service.auth.dto.PasswordLoginRequest;
import com.chenyie7.fox.service.auth.dto.RegisterRequest;
import com.chenyie7.fox.service.auth.dto.ResetPasswordRequest;
import com.chenyie7.fox.service.auth.dto.SendSmsCodeRequest;
import com.chenyie7.fox.service.auth.service.AuthService;
import com.chenyie7.fox.service.auth.vo.LoginVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 用户端认证接口。
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Tag(name = "认证", description = "用户端注册、登录、验证码与密码管理")
public class AuthController {

    private final AuthService authService;

    @PostMapping("/sms-code")
    @Operation(summary = "发送验证码",
            description = "同一手机号同一场景 60 秒内只能发送一次，验证码 5 分钟内有效；"
                    + "单 IP 每小时最多 10 次、单手机号每 24 小时最多 10 次、全局每小时最多 300 次")
    @SecurityRequirements
    public Result<Void> sendSmsCode(@Valid @RequestBody SendSmsCodeRequest request,
                                    HttpServletRequest httpRequest) {
        authService.sendSmsCode(request, httpRequest.getRemoteAddr());
        return Result.ok();
    }

    @PostMapping("/register")
    @Operation(summary = "注册账号",
            description = "需先获取 REGISTER 场景验证码；手机号已注册时返回业务错误；昵称为空时默认取「用户」+ 手机号后四位；"
                    + "用户、登录凭证与硬币账户在同一事务内创建，成功后自动登录并返回 token，"
                    + "同时发放每日登录硬币（发放失败不影响登录）")
    @SecurityRequirements
    public Result<LoginVO> register(@Valid @RequestBody RegisterRequest request,
                                    HttpServletRequest httpRequest) {
        return Result.ok(authService.register(request, httpRequest.getRemoteAddr()));
    }

    @PostMapping("/login/code")
    @Operation(summary = "使用验证码登录",
            description = "需先获取 LOGIN 场景验证码；手机号未注册时自动注册并登录，并发注册冲突时回查已有账号幂等登录；"
                    + "被禁用账号拒绝登录；登录成功后发放每日登录硬币（发放失败不影响登录）")
    @SecurityRequirements
    public Result<LoginVO> loginByCode(@Valid @RequestBody CodeLoginRequest request,
                                       HttpServletRequest httpRequest) {
        return Result.ok(authService.loginByCode(request, httpRequest.getRemoteAddr()));
    }

    @PostMapping("/login/password")
    @Operation(summary = "使用密码登录",
            description = "验证码自动注册的账号未设置密码，无法使用密码登录；账号不存在或密码错误统一返回登录失败；"
                    + "被禁用账号拒绝登录；登录成功后发放每日登录硬币（发放失败不影响登录）")
    @SecurityRequirements
    public Result<LoginVO> loginByPassword(@Valid @RequestBody PasswordLoginRequest request) {
        return Result.ok(authService.loginByPassword(request));
    }

    @PostMapping("/password/reset")
    @Operation(summary = "重置密码",
            description = "需先获取 RESET_PASSWORD 场景验证码；仅已注册账号可重置，手机号未注册时返回业务错误；重置后旧密码失效")
    @SecurityRequirements
    public Result<Void> resetPassword(@Valid @RequestBody ResetPasswordRequest request,
                                      HttpServletRequest httpRequest) {
        authService.resetPassword(request, httpRequest.getRemoteAddr());
        return Result.ok();
    }

    @PostMapping("/logout")
    @Operation(summary = "退出登录")
    public Result<Void> logout() {
        authService.logout();
        return Result.ok();
    }
}
