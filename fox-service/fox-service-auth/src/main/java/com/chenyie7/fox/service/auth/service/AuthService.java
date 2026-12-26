package com.chenyie7.fox.service.auth.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.chenyie7.fox.common.exception.BizException;
import com.chenyie7.fox.framework.config.AvatarUrlResolver;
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
import com.chenyie7.fox.service.interaction.coin.api.CoinAccountApi;
import com.chenyie7.fox.service.user.entity.User;
import com.chenyie7.fox.service.user.service.UserService;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.bcrypt.BCrypt;
import org.springframework.stereotype.Service;

/**
 * 用户端认证服务：验证码登录/自动注册、密码登录、重置密码、退出登录。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserAuthMapper userAuthMapper;

    private final UserService userService;

    private final SmsCodeService smsCodeService;

    private final UserSessionManager userSessionManager;

    private final SecurityProperties securityProperties;

    private final AvatarUrlResolver avatarUrlResolver;

    private final CoinAccountApi coinAccountApi;

    /**
     * 发送短信验证码。
     */
    public void sendSmsCode(SendSmsCodeRequest request, String clientIp) {
        smsCodeService.sendCode(request.getAreaCode(), request.getPhone(), request.getScene(), clientIp);
    }

    /**
     * 注册：校验注册场景验证码，创建用户和带密码的登录凭证，并直接登录。
     * 并发注册触发唯一键冲突时清理新建用户并返回手机号已注册。
     */
    public LoginVO register(RegisterRequest request, String clientIp) {
        String areaCode = request.getAreaCode();
        String phone = request.getPhone();
        smsCodeService.verifyCode(areaCode, phone, SmsScene.REGISTER, request.getCode(), clientIp);
        if (findAuth(areaCode, phone) != null) {
            throw new BizException(AuthErrorCode.PHONE_ALREADY_REGISTERED);
        }
        User user = userService.createDefaultUser(phone, request.getNickname());
        try {
            UserAuth auth = new UserAuth();
            auth.setUserId(user.getId());
            auth.setAreaCode(areaCode);
            auth.setPhone(phone);
            auth.setPassword(BCrypt.hashpw(request.getPassword(), BCrypt.gensalt()));
            userAuthMapper.insert(auth);
        } catch (DuplicateKeyException ex) {
            deleteCreatedUserQuietly(user.getId());
            throw new BizException(AuthErrorCode.PHONE_ALREADY_REGISTERED);
        } catch (RuntimeException ex) {
            deleteCreatedUserQuietly(user.getId());
            throw ex;
        }
        coinAccountApi.initOnRegister(user.getId());
        return doLogin(user);
    }

    /**
     * 验证码登录；手机号未注册时自动注册并登录，并发注册冲突时回查已有账号幂等登录。
     */
    public LoginVO loginByCode(CodeLoginRequest request, String clientIp) {
        String areaCode = request.getAreaCode();
        String phone = request.getPhone();
        smsCodeService.verifyCode(areaCode, phone, SmsScene.LOGIN, request.getCode(), clientIp);
        UserAuth auth = findAuth(areaCode, phone);
        User user;
        if (auth == null) {
            user = registerOrLoadExisting(areaCode, phone);
        } else {
            user = userService.requireActive(auth.getUserId());
        }
        return doLogin(user);
    }

    /**
     * 注册新用户；若并发请求已抢先注册（唯一键冲突），清理新建用户后回查已有凭证并沿用其用户。
     */
    private User registerOrLoadExisting(String areaCode, String phone) {
        User created = userService.createDefaultUser(phone);
        try {
            UserAuth newAuth = new UserAuth();
            newAuth.setUserId(created.getId());
            newAuth.setAreaCode(areaCode);
            newAuth.setPhone(phone);
            // 验证码自动注册的账号没有用户设置的密码，写入随机密码密文，保证非空且无法用密码登录
            newAuth.setPassword(BCrypt.hashpw(UUID.randomUUID().toString(), BCrypt.gensalt()));
            userAuthMapper.insert(newAuth);
        } catch (DuplicateKeyException ex) {
            deleteCreatedUserQuietly(created.getId());
            UserAuth existing = findAuth(areaCode, phone);
            if (existing == null) {
                throw ex;
            }
            return userService.requireActive(existing.getUserId());
        } catch (RuntimeException ex) {
            deleteCreatedUserQuietly(created.getId());
            throw ex;
        }
        coinAccountApi.initOnRegister(created.getId());
        return created;
    }

    /**
     * 清理并发冲突或写入失败时新建的用户：同步逻辑删除凭证与用户，失败仅记录日志不覆盖原始异常。
     */
    private void deleteCreatedUserQuietly(Long userId) {
        try {
            userAuthMapper.delete(Wrappers.<UserAuth>lambdaQuery().eq(UserAuth::getUserId, userId));
            userService.deleteById(userId);
        } catch (RuntimeException cleanupError) {
            log.warn("注册失败后清理新建用户失败, userId={}", userId, cleanupError);
        }
    }

    /**
     * 密码登录。
     */
    public LoginVO loginByPassword(PasswordLoginRequest request) {
        UserAuth auth = findAuth(request.getAreaCode(), request.getPhone());
        String storedHash = auth == null ? null : auth.getPassword();
        boolean matched = PasswordVerification.matches(request.getPassword(), storedHash);
        if (auth == null || !matched) {
            throw new BizException(AuthErrorCode.LOGIN_FAILED);
        }
        User user = userService.requireActive(auth.getUserId());
        return doLogin(user);
    }

    /**
     * 通过短信验证码重置/设置密码。
     */
    public void resetPassword(ResetPasswordRequest request, String clientIp) {
        smsCodeService.verifyCode(request.getAreaCode(), request.getPhone(),
                SmsScene.RESET_PASSWORD, request.getCode(), clientIp);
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
        grantDailyLoginCoinQuietly(user.getId());
        LoginVO vo = new LoginVO();
        vo.setToken(token);
        vo.setTokenName(securityProperties.getUser().getTokenName());
        vo.setUser(UserVO.from(user, avatarUrlResolver.resolve(user.getAvatarUrl())));
        return vo;
    }

    /**
     * 每日登录送币尽力而为：失败只记录 warn，不影响登录。
     */
    private void grantDailyLoginCoinQuietly(Long userId) {
        try {
            coinAccountApi.grantDailyLoginCoin(userId);
        } catch (RuntimeException ex) {
            log.warn("发放每日登录硬币失败, userId={}", userId, ex);
        }
    }
}
