package com.chenyie7.fox.service.user.api;

import java.util.Map;
import java.util.Collection;

/**
 * 用户查询接口，供其他业务模块批量获取用户展示信息。
 */
public interface UserQueryApi {

    /**
     * 按用户主键批量查询展示信息。
     * <p>key 为用户主键 ID，不返回不存在或未传入的用户，不过滤禁用状态。</p>
     *
     * @param userIds 用户主键 ID 集合
     * @return 用户主键 ID 到展示信息的映射
     */
    Map<Long, UserBrief> batchGetByIds(Collection<Long> userIds);
}
