-- 视频审核菜单及按钮权限点

INSERT INTO sys_menu (id, parent_id, menu_name, menu_type, path, component, icon, perms, is_visible, status, sort_order) VALUES
(7, 5, '视频审核', 'MENU', '/content/video', 'content/video/index', 'video', 'video:list', 1, 1, 2),
(141, 7, '视频详情', 'BUTTON', NULL, NULL, NULL, 'video:detail', 1, 1, 1),
(142, 7, '获取播放地址', 'BUTTON', NULL, NULL, NULL, 'video:play-url', 1, 1, 2),
(143, 7, '审核通过', 'BUTTON', NULL, NULL, NULL, 'video:approve', 1, 1, 3),
(144, 7, '审核驳回', 'BUTTON', NULL, NULL, NULL, 'video:reject', 1, 1, 4),
(145, 7, '视频下架', 'BUTTON', NULL, NULL, NULL, 'video:takedown', 1, 1, 5),
(146, 7, '恢复上架', 'BUTTON', NULL, NULL, NULL, 'video:relist', 1, 1, 6);

-- 给现有运营角色分配视频审核权限
INSERT INTO sys_role_menu (id, role_id, menu_id) VALUES
(31, 2, 7),
(32, 2, 141),
(33, 2, 142),
(34, 2, 143),
(35, 2, 144),
(36, 2, 145),
(37, 2, 146);
