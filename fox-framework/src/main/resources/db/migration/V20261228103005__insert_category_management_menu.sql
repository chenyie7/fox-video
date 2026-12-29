-- 分类管理菜单及按钮权限点

INSERT INTO sys_menu (id, parent_id, menu_name, menu_type, path, component, icon, perms, is_visible, status, sort_order) VALUES
(5, 0, '内容管理', 'DIR', '/content', NULL, 'video-camera', NULL, 1, 1, 2),
(6, 5, '分类管理', 'MENU', '/content/category', 'content/category/index', 'tag', 'category:list', 1, 1, 1),
(131, 6, '创建分类', 'BUTTON', NULL, NULL, NULL, 'category:create', 1, 1, 1),
(132, 6, '更新分类', 'BUTTON', NULL, NULL, NULL, 'category:update', 1, 1, 2),
(133, 6, '删除分类', 'BUTTON', NULL, NULL, NULL, 'category:delete', 1, 1, 3);

-- 给现有运营角色分配分类管理权限（含上级目录）
INSERT INTO sys_role_menu (id, role_id, menu_id) VALUES
(21, 2, 5),
(22, 2, 6),
(23, 2, 131),
(24, 2, 132),
(25, 2, 133);
