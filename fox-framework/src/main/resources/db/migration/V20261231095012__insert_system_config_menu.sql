-- 系统配置菜单及按钮权限点

INSERT INTO sys_menu (id, parent_id, menu_name, menu_type, path, component, icon, perms, is_visible, status, sort_order) VALUES
(8, 1, '系统配置', 'MENU', '/system/config', 'system/config/index', 'sliders', 'config:list', 1, 1, 4),
(151, 8, '更新系统配置', 'BUTTON', NULL, NULL, NULL, 'config:update', 1, 1, 1);

-- 给现有运营角色分配系统配置权限（上级目录“系统管理”已分配给运营角色）
INSERT INTO sys_role_menu (id, role_id, menu_id) VALUES
(41, 2, 8),
(42, 2, 151);
