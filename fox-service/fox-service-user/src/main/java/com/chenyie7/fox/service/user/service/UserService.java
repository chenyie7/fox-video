package com.chenyie7.fox.service.user.service;

import com.chenyie7.fox.common.exception.BizException;
import com.chenyie7.fox.service.user.constant.UserStatus;
import com.chenyie7.fox.service.user.entity.User;
import com.chenyie7.fox.service.user.exception.UserErrorCode;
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

    /**
     * 创建默认用户：昵称取手机号后四位，状态正常。
     */
    public User createDefaultUser(String phone) {
        User user = new User();
        String suffix = phone.substring(Math.max(0, phone.length() - NICKNAME_PHONE_SUFFIX_LENGTH));
        user.setNickname("用户" + suffix);
        user.setStatus(UserStatus.NORMAL);
        userMapper.insert(user);
        return user;
    }

    /**
     * 按 ID 删除用户。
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
            throw new BizException(UserErrorCode.USER_NOT_FOUND);
        }
        if (user.getStatus() == null || user.getStatus() != UserStatus.NORMAL) {
            throw new BizException(UserErrorCode.USER_DISABLED);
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
