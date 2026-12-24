package com.chenyie7.fox.service.auth.service;

import cn.dev33.satoken.secure.BCrypt;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.chenyie7.fox.common.exception.BizException;
import com.chenyie7.fox.framework.config.SecurityProperties;
import com.chenyie7.fox.service.auth.dto.CodeLoginRequest;
import com.chenyie7.fox.service.auth.dto.PasswordLoginRequest;
import com.chenyie7.fox.service.auth.dto.RegisterRequest;
import com.chenyie7.fox.service.auth.dto.ResetPasswordRequest;
import com.chenyie7.fox.service.auth.dto.SendSmsCodeRequest;
import com.chenyie7.fox.service.auth.entity.UserAuth;
import com.chenyie7.fox.service.auth.enums.SmsScene;
import com.chenyie7.fox.service.auth.exception.AuthErrorCode;
import com.chenyie7.fox.service.auth.mapper.UserAuthMapper;
import com.chenyie7.fox.service.auth.security.UserSessionManager;
import com.chenyie7.fox.service.auth.vo.LoginVO;
import com.chenyie7.fox.service.auth.vo.UserVO;
import com.chenyie7.fox.service.user.entity.User;
import com.chenyie7.fox.service.user.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 用户端认证服务：验证码登录/自动注册、密码登录、重置密码、退出登录。
 */
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserAuthMapper userAuthMapper;

    private final UserService userService;

    private final SmsCodeService smsCodeService;

    private final UserSessionManager userSessionManager;

    private final SecurityProperties securityProperties;

    /**
     * 发送短信验证码。
     */
    public void sendSmsCode(SendSmsCodeRequest request) {
        smsCodeService.sendCode(request.getAreaCode(), request.getPhone(), request.getScene());
    }

    /**
     * 注册：校验注册场景验证码，创建用户和带密码的登录凭证，并直接登录。
     */
    @Transactional
    public LoginVO register(RegisterRequest request) {
        String areaCode = request.getAreaCode();
        String phone = request.getPhone();
        smsCodeService.verifyCode(areaCode, phone, SmsScene.REGISTER, request.getCode());
        if (findAuth(areaCode, phone) != null) {
            throw new BizException(AuthErrorCode.PHONE_ALREADY_REGISTERED);
        }
        User user = userService.createDefaultUser(phone, request.getNickname());
        UserAuth auth = new UserAuth();
        auth.setUserId(user.getId());
        auth.setAreaCode(areaCode);
        auth.setPhone(phone);
        auth.setPassword(BCrypt.hashpw(request.getPassword(), BCrypt.gensalt()));
        userAuthMapper.insert(auth);
        return doLogin(user);
    }

    /**
     * 验证码登录；手机号未注册时自动注册并登录。
     */
    @Transactional
    public LoginVO loginByCode(CodeLoginRequest request) {
        String areaCode = request.getAreaCode();
        String phone = request.getPhone();
        smsCodeService.verifyCode(areaCode, phone, SmsScene.LOGIN, request.getCode());
        UserAuth auth = findAuth(areaCode, phone);
        User user;
        if (auth == null) {
            user = userService.createDefaultUser(phone);
            UserAuth newAuth = new UserAuth();
            newAuth.setUserId(user.getId());
            newAuth.setAreaCode(areaCode);
            newAuth.setPhone(phone);
            userAuthMapper.insert(newAuth);
        } else {
            user = userService.requireActive(auth.getUserId());
        }
        return doLogin(user);
    }

    /**
     * 密码登录。
     */
    public LoginVO loginByPassword(PasswordLoginRequest request) {
        UserAuth auth = findAuth(request.getAreaCode(), request.getPhone());
        if (auth == null) {
            throw new BizException(AuthErrorCode.LOGIN_FAILED);
        }
        if (auth.getPassword() == null || auth.getPassword().isBlank()) {
            throw new BizException(AuthErrorCode.PASSWORD_NOT_SET);
        }
        if (!BCrypt.checkpw(request.getPassword(), auth.getPassword())) {
            throw new BizException(AuthErrorCode.LOGIN_FAILED);
        }
        User user = userService.requireActive(auth.getUserId());
        return doLogin(user);
    }

    /**
     * 通过短信验证码重置/设置密码。
     */
    public void resetPassword(ResetPasswordRequest request) {
        smsCodeService.verifyCode(request.getAreaCode(), request.getPhone(),
                SmsScene.RESET_PASSWORD, request.getCode());
        UserAuth auth = findAuth(request.getAreaCode(), request.getPhone());
        if (auth == null) {
            throw new BizException(AuthErrorCode.ACCOUNT_NOT_FOUND);
        }
        UserAuth update = new UserAuth();
        update.setId(auth.getId());
        update.setPassword(BCrypt.hashpw(request.getNewPassword(), BCrypt.gensalt()));
        userAuthMapper.updateById(update);
    }

    /**
     * 退出登录。
     */
    public void logout() {
        userSessionManager.logout();
    }

    private UserAuth findAuth(String areaCode, String phone) {
        return userAuthMapper.selectOne(Wrappers.<UserAuth>lambdaQuery()
                .eq(UserAuth::getAreaCode, areaCode)
                .eq(UserAuth::getPhone, phone));
    }

    private LoginVO doLogin(User user) {
        String token = userSessionManager.login(user.getId());
        userService.updateLastLoginTime(user.getId());
        LoginVO vo = new LoginVO();
        vo.setToken(token);
        vo.setTokenName(securityProperties.getUser().getTokenName());
        vo.setUser(UserVO.from(user));
        return vo;
    }
}
