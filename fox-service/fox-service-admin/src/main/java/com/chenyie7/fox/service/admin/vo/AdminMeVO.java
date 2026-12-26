package com.chenyie7.fox.service.admin.vo;

import java.util.List;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 当前管理员信息：资料、角色码与权限码。
 *
 * @author chenyie7
 * @since 2026-12-25
 */
@Getter
@Setter
@ToString
public class AdminMeVO {

    private Long id;

    private String username;

    private String nickname;

    private String avatarUrl;

    private List<String> roles;

    private List<String> perms;
}
