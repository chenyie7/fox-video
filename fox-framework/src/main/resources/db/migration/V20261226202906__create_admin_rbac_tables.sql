-- 管理端 RBAC 功能权限体系：角色、菜单/权限点及关联表

CREATE TABLE sys_role (
    id          bigint       NOT NULL,
    role_code   varchar(50)  NOT NULL,
    role_name   varchar(50)  NOT NULL,
    description varchar(255),
    status      smallint     NOT NULL DEFAULT 1,
    is_builtin  smallint     NOT NULL DEFAULT 0,
    sort_order  integer      NOT NULL DEFAULT 0,
    data_scope  varchar(20)  NOT NULL DEFAULT 'ALL',
    is_deleted  boolean      NOT NULL DEFAULT false,
    create_time timestamp    NOT NULL DEFAULT now(),
    update_time timestamp    NOT NULL DEFAULT now(),
    CONSTRAINT pk_sys_role_id PRIMARY KEY (id)
);

CREATE UNIQUE INDEX uk_sys_role_code ON sys_role (role_code) WHERE NOT is_deleted;

COMMENT ON TABLE sys_role IS '管理端角色';
COMMENT ON COLUMN sys_role.id IS '主键，CosId 雪花 ID';
COMMENT ON COLUMN sys_role.role_code IS '角色编码，未删除记录唯一';
COMMENT ON COLUMN sys_role.role_name IS '角色名称';
COMMENT ON COLUMN sys_role.description IS '角色描述';
COMMENT ON COLUMN sys_role.status IS '状态：1 启用，0 禁用';
COMMENT ON COLUMN sys_role.is_builtin IS '是否内置：1 是，0 否';
COMMENT ON COLUMN sys_role.sort_order IS '排序值';
COMMENT ON COLUMN sys_role.data_scope IS '数据权限范围，预留字段：ALL 全部数据';
COMMENT ON COLUMN sys_role.is_deleted IS '是否删除：false 未删除，true 已删除';
COMMENT ON COLUMN sys_role.create_time IS '创建时间';
COMMENT ON COLUMN sys_role.update_time IS '更新时间';

CREATE TABLE sys_menu (
    id          bigint       NOT NULL,
    parent_id   bigint       NOT NULL DEFAULT 0,
    menu_name   varchar(50)  NOT NULL,
    menu_type   varchar(10)  NOT NULL,
    path        varchar(200),
    component   varchar(200),
    icon        varchar(100),
    perms       varchar(100),
    is_visible  smallint     NOT NULL DEFAULT 1,
    status      smallint     NOT NULL DEFAULT 1,
    sort_order  integer      NOT NULL DEFAULT 0,
    is_deleted  boolean      NOT NULL DEFAULT false,
    create_time timestamp    NOT NULL DEFAULT now(),
    update_time timestamp    NOT NULL DEFAULT now(),
    CONSTRAINT pk_sys_menu_id PRIMARY KEY (id),
    CONSTRAINT ck_sys_menu_type CHECK (menu_type IN ('DIR', 'MENU', 'BUTTON'))
);

CREATE UNIQUE INDEX uk_sys_menu_perms ON sys_menu (perms) WHERE NOT is_deleted;

COMMENT ON TABLE sys_menu IS '管理端菜单与权限点';
COMMENT ON COLUMN sys_menu.id IS '主键，CosId 雪花 ID';
COMMENT ON COLUMN sys_menu.parent_id IS '父节点 ID，0 表示根节点';
COMMENT ON COLUMN sys_menu.menu_name IS '菜单名称';
COMMENT ON COLUMN sys_menu.menu_type IS '菜单类型：DIR 目录，MENU 菜单，BUTTON 按钮';
COMMENT ON COLUMN sys_menu.path IS '路由路径';
COMMENT ON COLUMN sys_menu.component IS '前端组件路径';
COMMENT ON COLUMN sys_menu.icon IS '图标';
COMMENT ON COLUMN sys_menu.perms IS '权限标识，未删除记录唯一，可为空';
COMMENT ON COLUMN sys_menu.is_visible IS '是否可见：1 可见，0 隐藏';
COMMENT ON COLUMN sys_menu.status IS '状态：1 启用，0 禁用';
COMMENT ON COLUMN sys_menu.sort_order IS '排序值';
COMMENT ON COLUMN sys_menu.is_deleted IS '是否删除：false 未删除，true 已删除';
COMMENT ON COLUMN sys_menu.create_time IS '创建时间';
COMMENT ON COLUMN sys_menu.update_time IS '更新时间';

CREATE TABLE sys_admin_role (
    id          bigint    NOT NULL,
    admin_id    bigint    NOT NULL,
    role_id     bigint    NOT NULL,
    is_deleted  boolean   NOT NULL DEFAULT false,
    create_time timestamp NOT NULL DEFAULT now(),
    update_time timestamp NOT NULL DEFAULT now(),
    CONSTRAINT pk_sys_admin_role_id PRIMARY KEY (id)
);

CREATE UNIQUE INDEX uk_sys_admin_role_admin_role ON sys_admin_role (admin_id, role_id) WHERE NOT is_deleted;
CREATE INDEX idx_sys_admin_role_role_id ON sys_admin_role (role_id);

COMMENT ON TABLE sys_admin_role IS '管理员-角色关联';
COMMENT ON COLUMN sys_admin_role.id IS '主键，CosId 雪花 ID';
COMMENT ON COLUMN sys_admin_role.admin_id IS '管理员 ID';
COMMENT ON COLUMN sys_admin_role.role_id IS '角色 ID';
COMMENT ON COLUMN sys_admin_role.is_deleted IS '是否删除：false 未删除，true 已删除';
COMMENT ON COLUMN sys_admin_role.create_time IS '创建时间';
COMMENT ON COLUMN sys_admin_role.update_time IS '更新时间';

CREATE TABLE sys_role_menu (
    id          bigint    NOT NULL,
    role_id     bigint    NOT NULL,
    menu_id     bigint    NOT NULL,
    is_deleted  boolean   NOT NULL DEFAULT false,
    create_time timestamp NOT NULL DEFAULT now(),
    update_time timestamp NOT NULL DEFAULT now(),
    CONSTRAINT pk_sys_role_menu_id PRIMARY KEY (id)
);

CREATE UNIQUE INDEX uk_sys_role_menu_role_menu ON sys_role_menu (role_id, menu_id) WHERE NOT is_deleted;
CREATE INDEX idx_sys_role_menu_menu_id ON sys_role_menu (menu_id);

COMMENT ON TABLE sys_role_menu IS '角色-菜单关联';
COMMENT ON COLUMN sys_role_menu.id IS '主键，CosId 雪花 ID';
COMMENT ON COLUMN sys_role_menu.role_id IS '角色 ID';
COMMENT ON COLUMN sys_role_menu.menu_id IS '菜单 ID';
COMMENT ON COLUMN sys_role_menu.is_deleted IS '是否删除：false 未删除，true 已删除';
COMMENT ON COLUMN sys_role_menu.create_time IS '创建时间';
COMMENT ON COLUMN sys_role_menu.update_time IS '更新时间';

-- 系统级内置角色
INSERT INTO sys_role (id, role_code, role_name, description, status, is_builtin, sort_order, data_scope) VALUES
(1, 'super_admin', '超级管理员', '内置角色，拥有全部权限', 1, 1, 1, 'ALL'),
(2, 'operator', '运营', '示例运营角色', 1, 0, 2, 'ALL')
ON CONFLICT DO NOTHING;

-- 系统管理菜单树及按钮权限点
INSERT INTO sys_menu (id, parent_id, menu_name, menu_type, path, component, icon, perms, is_visible, status, sort_order) VALUES
(1, 0, '系统管理', 'DIR', '/system', NULL, 'setting', NULL, 1, 1, 1),
(2, 1, '管理员管理', 'MENU', '/system/account', 'system/account/index', 'user', 'account:list', 1, 1, 1),
(3, 1, '角色管理', 'MENU', '/system/role', 'system/role/index', 'team', 'role:list', 1, 1, 2),
(4, 1, '菜单管理', 'MENU', '/system/menu', 'system/menu/index', 'menu', 'menu:tree', 1, 1, 3),
(101, 2, '管理员详情', 'BUTTON', NULL, NULL, NULL, 'account:detail', 1, 1, 1),
(102, 2, '创建管理员', 'BUTTON', NULL, NULL, NULL, 'account:create', 1, 1, 2),
(103, 2, '更新管理员', 'BUTTON', NULL, NULL, NULL, 'account:update', 1, 1, 3),
(104, 2, '启用管理员', 'BUTTON', NULL, NULL, NULL, 'account:enable', 1, 1, 4),
(105, 2, '禁用管理员', 'BUTTON', NULL, NULL, NULL, 'account:disable', 1, 1, 5),
(106, 2, '重置管理员密码', 'BUTTON', NULL, NULL, NULL, 'account:reset-password', 1, 1, 6),
(107, 2, '分配管理员角色', 'BUTTON', NULL, NULL, NULL, 'account:assign-role', 1, 1, 7),
(111, 3, '角色详情', 'BUTTON', NULL, NULL, NULL, 'role:detail', 1, 1, 1),
(112, 3, '创建角色', 'BUTTON', NULL, NULL, NULL, 'role:create', 1, 1, 2),
(113, 3, '更新角色', 'BUTTON', NULL, NULL, NULL, 'role:update', 1, 1, 3),
(114, 3, '删除角色', 'BUTTON', NULL, NULL, NULL, 'role:delete', 1, 1, 4),
(115, 3, '分配角色菜单', 'BUTTON', NULL, NULL, NULL, 'role:assign-menu', 1, 1, 5),
(116, 3, '启用角色', 'BUTTON', NULL, NULL, NULL, 'role:enable', 1, 1, 6),
(117, 3, '禁用角色', 'BUTTON', NULL, NULL, NULL, 'role:disable', 1, 1, 7),
(121, 4, '菜单详情', 'BUTTON', NULL, NULL, NULL, 'menu:detail', 1, 1, 1),
(122, 4, '创建菜单', 'BUTTON', NULL, NULL, NULL, 'menu:create', 1, 1, 2),
(123, 4, '更新菜单', 'BUTTON', NULL, NULL, NULL, 'menu:update', 1, 1, 3),
(124, 4, '删除菜单', 'BUTTON', NULL, NULL, NULL, 'menu:delete', 1, 1, 4)
ON CONFLICT DO NOTHING;

-- operator 角色示例权限：查看管理员列表（含上级目录与菜单节点）
INSERT INTO sys_role_menu (id, role_id, menu_id) VALUES (1, 2, 1), (2, 2, 2)
ON CONFLICT DO NOTHING;
