package com.chenyie7.fox.service.user.service;

import com.chenyie7.fox.common.exception.BizException;
import com.chenyie7.fox.framework.config.AvatarProperties;
import com.chenyie7.fox.framework.id.UidGenerator;
import com.chenyie7.fox.service.user.constant.UserStatus;
import com.chenyie7.fox.service.user.dto.UpdateProfileRequest;
import com.chenyie7.fox.service.user.entity.User;
import com.chenyie7.fox.service.user.exception.UserErrorCodeEnum;
import com.chenyie7.fox.service.user.mapper.UserMapper;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 用户资料与状态服务。
 */
@Service
@RequiredArgsConstructor
public class UserService {

    private static final int NICKNAME_PHONE_SUFFIX_LENGTH = 4;

    private final UserMapper userMapper;

    private final AvatarProperties avatarProperties;

    private final UidGenerator uidGenerator;

    /**
     * 创建默认用户：昵称取手机号后四位，状态正常。
     */
    public User createDefaultUser(String phone) {
        return createDefaultUser(phone, null);
    }

    /**
     * 创建用户：传入非空昵称时使用该昵称，否则取手机号后四位。
     */
    public User createDefaultUser(String phone, String nickname) {
        User user = new User();
        if (nickname == null || nickname.isBlank()) {
            String suffix = phone.substring(Math.max(0, phone.length() - NICKNAME_PHONE_SUFFIX_LENGTH));
            user.setNickname("用户" + suffix);
        } else {
            user.setNickname(nickname.trim());
        }
        user.setUid(uidGenerator.generate());
        user.setAvatarUrl(avatarProperties.getDefaultPath());
        user.setStatus(UserStatus.NORMAL);
        userMapper.insert(user);
        return user;
    }

    /**
     * 按 ID 逻辑删除用户。仅处理 fox_user，调用方需同时逻辑删除 fox_user_auth 凭证。
     */
    public void deleteById(Long id) {
        userMapper.deleteById(id);
    }

    /**
     * 按 ID 查询用户。
     */
    public User getById(Long id) {
        return userMapper.selectById(id);
    }

    /**
     * 查询用户并校验存在且未被禁用。
     */
    public User requireActive(Long id) {
        User user = getById(id);
        if (user == null) {
            throw new BizException(UserErrorCodeEnum.USER_NOT_FOUND);
        }
        if (user.getStatus() == null || user.getStatus() != UserStatus.NORMAL) {
            throw new BizException(UserErrorCodeEnum.USER_DISABLED);
        }
        return user;
    }

    /**
     * 查看用户资料，仅返回正常状态的用户。
     */
    public User getProfile(Long id) {
        return requireActive(id);
    }

    /**
     * 修改用户资料，仅更新请求中非空的字段。
     */
    public User updateProfile(Long id, UpdateProfileRequest request) {
        User user = requireActive(id);
        User update = new User();
        update.setId(id);
        if (request.getNickname() != null) {
            update.setNickname(request.getNickname().trim());
        }
        if (request.getAvatarUrl() != null) {
            update.setAvatarUrl(request.getAvatarUrl());
        }
        if (update.getNickname() == null && update.getAvatarUrl() == null) {
            return user;
        }
        userMapper.updateById(update);
        if (update.getNickname() != null) {
            user.setNickname(update.getNickname());
        }
        if (update.getAvatarUrl() != null) {
            user.setAvatarUrl(update.getAvatarUrl());
        }
        return user;
    }

    /**
     * 更新最近登录时间。
     */
    public void updateLastLoginTime(Long id) {
        User update = new User();
        update.setId(id);
        update.setLastLoginTime(LocalDateTime.now());
        userMapper.updateById(update);
    }
}
