package com.chenyie7.fox.service.user.api;

import com.chenyie7.fox.service.user.entity.User;
import com.chenyie7.fox.service.user.mapper.UserMapper;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 用户模块跨模块接口实现。
 *
 * @author chenyie7
 * @date 2026/12/28
 */
@Service
@RequiredArgsConstructor
public class UserApiImpl implements UserApi {

    private final UserMapper userMapper;

    @Override
    public List<UserBriefVO> getUserBriefList(Collection<Long> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return new ArrayList<>();
        }
        LinkedHashSet<Long> distinctIds = new LinkedHashSet<>();
        for (Long userId : userIds) {
            if (userId != null) {
                distinctIds.add(userId);
            }
        }
        if (distinctIds.isEmpty()) {
            return new ArrayList<>();
        }
        List<User> users = userMapper.selectBatchIds(distinctIds);
        if (users == null || users.isEmpty()) {
            return new ArrayList<>();
        }
        Map<Long, User> userMap = new HashMap<>(users.size() * 2);
        for (User user : users) {
            if (user != null && user.getId() != null) {
                userMap.put(user.getId(), user);
            }
        }
        if (userMap.isEmpty()) {
            return new ArrayList<>();
        }
        List<UserBriefVO> result = new ArrayList<>(userMap.size());
        for (Long userId : distinctIds) {
            User user = userMap.get(userId);
            if (user == null) {
                continue;
            }
            UserBriefVO vo = new UserBriefVO();
            vo.setUserId(user.getId());
            vo.setNickname(user.getNickname());
            vo.setAvatarUrl(user.getAvatarUrl());
            result.add(vo);
        }
        return result;
    }
}
