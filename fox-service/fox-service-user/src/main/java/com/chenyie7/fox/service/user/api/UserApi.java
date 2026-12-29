package com.chenyie7.fox.service.user.api;

import java.util.Collection;
import java.util.List;

/**
 * 用户模块跨模块接口：批量获取用户简要信息。
 *
 * @author chenyie7
 * @date 2026/12/28
 */
public interface UserApi {

    /**
     * 批量获取用户简要信息。
     * <p>
     * 空集合返回空列表；重复 ID 去重；不存在的 ID 跳过；不返回手机号等敏感字段。
     *
     * @param userIds 用户 ID 集合
     * @return 用户简要信息列表
     */
    List<UserBriefVO> getUserBriefList(Collection<Long> userIds);
}
