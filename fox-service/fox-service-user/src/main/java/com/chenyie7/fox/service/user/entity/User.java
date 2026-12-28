package com.chenyie7.fox.service.user.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.chenyie7.fox.common.entity.BaseEntity;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

/**
 * 用户资料与状态。
 */
@Getter
@Setter
@TableName("fox_user")
public class User extends BaseEntity {

    /**
     * 对外用户 ID（独立雪花生成，与主键不可互相推算）
     */
    private Long uid;

    /**
     * 昵称
     */
    private String nickname;

    /**
     * 头像相对路径
     */
    private String avatarUrl;

    /**
     * 状态：1 正常，0 禁用
     */
    private Integer status;

    /**
     * 最近登录时间，未登录过为 1970-01-01 00:00:00
     */
    private LocalDateTime lastLoginTime;
}
