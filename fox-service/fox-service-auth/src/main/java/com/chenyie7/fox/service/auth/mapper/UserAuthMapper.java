package com.chenyie7.fox.service.auth.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chenyie7.fox.service.auth.entity.UserAuth;
import org.apache.ibatis.annotations.Mapper;

/**
 * 用户凭证表 Mapper。
 */
@Mapper
public interface UserAuthMapper extends BaseMapper<UserAuth> {
}
