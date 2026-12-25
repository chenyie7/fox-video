-- 管理端 RBAC 功能权限体系（管理员 - 角色 - 菜单/权限点）
-- 本脚本可重复执行。

-- 1. 管理员表重命名：fox_admin -> sys_admin
DO $$
BEGIN
    IF to_regclass('fox_admin') IS NOT NULL AND to_regclass('sys_admin') IS NULL THEN
        ALTER TABLE fox_admin RENAME TO sys_admin;
    END IF;
END $$;

CREATE TABLE IF NOT EXISTS sys_admin (
    id              bigint       NOT NULL PRIMARY KEY,
    username        varchar(50)  NOT NULL,
    password        varchar(100) NOT NULL,
    nickname        varchar(50)  NOT NULL,
    avatar_url      varchar(500),
    status          smallint     NOT NULL DEFAULT 1,
    last_login_time timestamp,
    create_time     timestamp    NOT NULL DEFAULT now(),
    update_time     timestamp    NOT NULL DEFAULT now(),
    CONSTRAINT uk_sys_admin_username UNIQUE (username)
);

DO $$
BEGIN
    IF to_regclass('sys_admin') IS NOT NULL
        AND EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'uk_fox_admin_username') THEN
        ALTER TABLE sys_admin RENAME CONSTRAINT uk_fox_admin_username TO uk_sys_admin_username;
    END IF;
END $$;

-- 2. 角色表（逻辑删除）
CREATE TABLE IF NOT EXISTS sys_role (
    id          bigint       NOT NULL PRIMARY KEY,
    role_code   varchar(50)  NOT NULL,
    role_name   varchar(50)  NOT NULL,
    description varchar(255),
    status      smallint     NOT NULL DEFAULT 1,
    is_builtin  smallint     NOT NULL DEFAULT 0,
    sort_order  integer      NOT NULL DEFAULT 0,
    data_scope  varchar(20)  NOT NULL DEFAULT 'ALL',
    is_deleted  smallint     NOT NULL DEFAULT 0,
    create_time timestamp    NOT NULL DEFAULT now(),
    update_time timestamp    NOT NULL DEFAULT now()
);

ALTER TABLE sys_role ADD COLUMN IF NOT EXISTS is_deleted smallint NOT NULL DEFAULT 0;
ALTER TABLE sys_role DROP CONSTRAINT IF EXISTS uk_sys_role_code;
DROP INDEX IF EXISTS uk_sys_role_code;
CREATE UNIQUE INDEX IF NOT EXISTS uk_sys_role_code ON sys_role (role_code) WHERE is_deleted = 0;

-- 3. 菜单与权限点表（逻辑删除；visible 字段统一命名为 is_visible）
CREATE TABLE IF NOT EXISTS sys_menu (
    id          bigint       NOT NULL PRIMARY KEY,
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
    is_deleted  smallint     NOT NULL DEFAULT 0,
    create_time timestamp    NOT NULL DEFAULT now(),
    update_time timestamp    NOT NULL DEFAULT now(),
    CONSTRAINT ck_sys_menu_type CHECK (menu_type IN ('DIR', 'MENU', 'BUTTON'))
);

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM information_schema.columns
               WHERE table_schema = current_schema() AND table_name = 'sys_menu'
                 AND column_name = 'visible')
        AND NOT EXISTS (SELECT 1 FROM information_schema.columns
                        WHERE table_schema = current_schema() AND table_name = 'sys_menu'
                          AND column_name = 'is_visible') THEN
        ALTER TABLE sys_menu RENAME COLUMN visible TO is_visible;
    END IF;
END $$;

ALTER TABLE sys_menu ADD COLUMN IF NOT EXISTS is_visible smallint NOT NULL DEFAULT 1;
ALTER TABLE sys_menu ADD COLUMN IF NOT EXISTS is_deleted smallint NOT NULL DEFAULT 0;
ALTER TABLE sys_menu DROP CONSTRAINT IF EXISTS uk_sys_menu_perms;
DROP INDEX IF EXISTS uk_sys_menu_perms;
CREATE UNIQUE INDEX IF NOT EXISTS uk_sys_menu_perms ON sys_menu (perms)
    WHERE perms IS NOT NULL AND is_deleted = 0;

-- 4. 管理员-角色、角色-菜单关联表（逻辑删除）
CREATE TABLE IF NOT EXISTS sys_admin_role (
    id          bigint    NOT NULL PRIMARY KEY,
    admin_id    bigint    NOT NULL,
    role_id     bigint    NOT NULL,
    is_deleted  smallint  NOT NULL DEFAULT 0,
    create_time timestamp NOT NULL DEFAULT now(),
    update_time timestamp NOT NULL DEFAULT now()
);

ALTER TABLE sys_admin_role ADD COLUMN IF NOT EXISTS is_deleted smallint NOT NULL DEFAULT 0;
ALTER TABLE sys_admin_role DROP CONSTRAINT IF EXISTS uk_sys_admin_role;
DROP INDEX IF EXISTS uk_sys_admin_role;
DROP INDEX IF EXISTS idx_sys_admin_role_admin_id;
CREATE UNIQUE INDEX IF NOT EXISTS uk_sys_admin_role ON sys_admin_role (admin_id, role_id)
    WHERE is_deleted = 0;
CREATE INDEX IF NOT EXISTS idx_sys_admin_role_role_id ON sys_admin_role (role_id);

CREATE TABLE IF NOT EXISTS sys_role_menu (
    id          bigint    NOT NULL PRIMARY KEY,
    role_id     bigint    NOT NULL,
    menu_id     bigint    NOT NULL,
    is_deleted  smallint  NOT NULL DEFAULT 0,
    create_time timestamp NOT NULL DEFAULT now(),
    update_time timestamp NOT NULL DEFAULT now()
);

ALTER TABLE sys_role_menu ADD COLUMN IF NOT EXISTS is_deleted smallint NOT NULL DEFAULT 0;
ALTER TABLE sys_role_menu DROP CONSTRAINT IF EXISTS uk_sys_role_menu;
DROP INDEX IF EXISTS uk_sys_role_menu;
DROP INDEX IF EXISTS idx_sys_role_menu_role_id;
CREATE UNIQUE INDEX IF NOT EXISTS uk_sys_role_menu ON sys_role_menu (role_id, menu_id)
    WHERE is_deleted = 0;
CREATE INDEX IF NOT EXISTS idx_sys_role_menu_menu_id ON sys_role_menu (menu_id);

-- 5. 初始化数据（ON CONFLICT DO NOTHING 保证可重复执行）
INSERT INTO sys_admin (id, username, password, nickname, status)
VALUES (1, 'admin', '$2a$10$/Ur0racUpsC60ZfU/LDcluObBYC9mzTceKlLFI/Soc1m87Fk0qnqO', '超级管理员', 1)
ON CONFLICT DO NOTHING;

INSERT INTO sys_role (id, role_code, role_name, description, status, is_builtin, sort_order, data_scope) VALUES
(1, 'super_admin', '超级管理员', '内置角色，拥有全部权限', 1, 1, 1, 'ALL'),
(2, 'operator', '运营', '示例运营角色', 1, 0, 2, 'ALL')
ON CONFLICT DO NOTHING;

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

-- 初始管理员 admin 绑定 super_admin
INSERT INTO sys_admin_role (id, admin_id, role_id) VALUES (1, 1, 1)
ON CONFLICT DO NOTHING;

-- operator 角色示例权限：查看管理员列表（含上级目录与菜单节点）
INSERT INTO sys_role_menu (id, role_id, menu_id) VALUES (1, 2, 1), (2, 2, 2)
ON CONFLICT DO NOTHING;
