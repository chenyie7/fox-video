package com.chenyie7.fox.service.user.api;

import com.chenyie7.fox.framework.config.AvatarUrlResolver;
import com.chenyie7.fox.service.user.entity.User;
import com.chenyie7.fox.service.user.mapper.UserMapper;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 用户查询接口实现。
 */
@Service
@RequiredArgsConstructor
public class UserQueryApiImpl implements UserQueryApi {

    private final UserMapper userMapper;

    private final AvatarUrlResolver avatarUrlResolver;

    @Override
    public Map<Long, UserBrief> batchGetByIds(Collection<Long> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return Collections.emptyMap();
        }
        Set<Long> distinctIds = new LinkedHashSet<>();
        for (Long userId : userIds) {
            if (userId != null) {
                distinctIds.add(userId);
            }
        }
        if (distinctIds.isEmpty()) {
            return Collections.emptyMap();
        }
        List<User> users = userMapper.selectBatchIds(distinctIds);
        if (users == null || users.isEmpty()) {
            return Collections.emptyMap();
        }
        Map<Long, UserBrief> result = new LinkedHashMap<>();
        for (User user : users) {
            if (user == null || user.getId() == null) {
                continue;
            }
            UserBrief brief = new UserBrief();
            brief.setUid(user.getUid());
            brief.setNickname(user.getNickname());
            brief.setAvatarUrl(avatarUrlResolver.resolve(user.getAvatarUrl()));
            result.put(user.getId(), brief);
        }
        return result;
    }
}
