package com.chenyie7.fox.service.auth.controller;

import com.chenyie7.fox.common.result.Result;
import com.chenyie7.fox.service.auth.dto.CodeLoginRequest;
import com.chenyie7.fox.service.auth.dto.PasswordLoginRequest;
import com.chenyie7.fox.service.auth.dto.RegisterRequest;
import com.chenyie7.fox.service.auth.dto.ResetPasswordRequest;
import com.chenyie7.fox.service.auth.dto.SendSmsCodeRequest;
import com.chenyie7.fox.service.auth.service.AuthService;
import com.chenyie7.fox.service.auth.vo.LoginVO;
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
public class AuthController {

    private final AuthService authService;

    @PostMapping("/sms-code")
    public Result<Void> sendSmsCode(@Valid @RequestBody SendSmsCodeRequest request,
                                    HttpServletRequest httpRequest) {
        authService.sendSmsCode(request, httpRequest.getRemoteAddr());
        return Result.ok();
    }

    @PostMapping("/register")
    public Result<LoginVO> register(@Valid @RequestBody RegisterRequest request,
                                    HttpServletRequest httpRequest) {
        return Result.ok(authService.register(request, httpRequest.getRemoteAddr()));
    }

    @PostMapping("/login/code")
    public Result<LoginVO> loginByCode(@Valid @RequestBody CodeLoginRequest request,
                                       HttpServletRequest httpRequest) {
        return Result.ok(authService.loginByCode(request, httpRequest.getRemoteAddr()));
    }

    @PostMapping("/login/password")
    public Result<LoginVO> loginByPassword(@Valid @RequestBody PasswordLoginRequest request) {
        return Result.ok(authService.loginByPassword(request));
    }

    @PostMapping("/password/reset")
    public Result<Void> resetPassword(@Valid @RequestBody ResetPasswordRequest request,
                                      HttpServletRequest httpRequest) {
        authService.resetPassword(request, httpRequest.getRemoteAddr());
        return Result.ok();
    }

    @PostMapping("/logout")
    public Result<Void> logout() {
        authService.logout();
        return Result.ok();
    }
}
