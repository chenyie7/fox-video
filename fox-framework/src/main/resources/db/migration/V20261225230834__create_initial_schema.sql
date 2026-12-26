-- 基线迁移：用户、用户认证凭证、管理员账号

CREATE TABLE fox_user (
    id              bigint       NOT NULL,
    nickname        varchar(50)  NOT NULL,
    avatar_url      varchar(500) NOT NULL,
    status          smallint     NOT NULL DEFAULT 1,
    is_deleted      boolean      NOT NULL DEFAULT false,
    last_login_time timestamp    NOT NULL DEFAULT '1970-01-01 00:00:00',
    create_time     timestamp    NOT NULL DEFAULT now(),
    update_time     timestamp    NOT NULL DEFAULT now(),
    CONSTRAINT pk_fox_user_id PRIMARY KEY (id)
);

COMMENT ON TABLE fox_user IS '用户资料';
COMMENT ON COLUMN fox_user.id IS '主键，CosId 雪花 ID';
COMMENT ON COLUMN fox_user.nickname IS '昵称';
COMMENT ON COLUMN fox_user.avatar_url IS '头像相对路径，返回前端时拼接访问地址前缀';
COMMENT ON COLUMN fox_user.status IS '状态：1 正常，0 禁用';
COMMENT ON COLUMN fox_user.is_deleted IS '是否删除：false 未删除，true 已删除';
COMMENT ON COLUMN fox_user.last_login_time IS '最近登录时间，未登录过为 1970-01-01 00:00:00';
COMMENT ON COLUMN fox_user.create_time IS '创建时间';
COMMENT ON COLUMN fox_user.update_time IS '更新时间';

CREATE TABLE fox_user_auth (
    id          bigint       NOT NULL,
    user_id     bigint       NOT NULL,
    area_code   varchar(10)  NOT NULL DEFAULT '+86',
    phone       varchar(20)  NOT NULL,
    password    varchar(100) NOT NULL,
    is_deleted  boolean      NOT NULL DEFAULT false,
    create_time timestamp    NOT NULL DEFAULT now(),
    update_time timestamp    NOT NULL DEFAULT now(),
    CONSTRAINT pk_fox_user_auth_id PRIMARY KEY (id)
);

CREATE UNIQUE INDEX uk_fox_user_auth_user_id ON fox_user_auth (user_id) WHERE NOT is_deleted;
CREATE UNIQUE INDEX uk_fox_user_auth_phone ON fox_user_auth (area_code, phone) WHERE NOT is_deleted;

COMMENT ON TABLE fox_user_auth IS '用户认证凭证';
COMMENT ON COLUMN fox_user_auth.id IS '主键，CosId 雪花 ID';
COMMENT ON COLUMN fox_user_auth.user_id IS '用户 ID';
COMMENT ON COLUMN fox_user_auth.area_code IS '手机区号';
COMMENT ON COLUMN fox_user_auth.phone IS '手机号';
COMMENT ON COLUMN fox_user_auth.password IS 'BCrypt 密码密文';
COMMENT ON COLUMN fox_user_auth.is_deleted IS '是否删除：false 未删除，true 已删除';
COMMENT ON COLUMN fox_user_auth.create_time IS '创建时间';
COMMENT ON COLUMN fox_user_auth.update_time IS '更新时间';

CREATE TABLE sys_admin (
    id              bigint       NOT NULL,
    username        varchar(50)  NOT NULL,
    password        varchar(100) NOT NULL,
    nickname        varchar(50)  NOT NULL,
    avatar_url      varchar(500) NOT NULL,
    status          smallint     NOT NULL DEFAULT 1,
    is_deleted      boolean      NOT NULL DEFAULT false,
    last_login_time timestamp    NOT NULL DEFAULT '1970-01-01 00:00:00',
    create_time     timestamp    NOT NULL DEFAULT now(),
    update_time     timestamp    NOT NULL DEFAULT now(),
    CONSTRAINT pk_sys_admin_id PRIMARY KEY (id)
);

CREATE UNIQUE INDEX uk_sys_admin_username ON sys_admin (username) WHERE NOT is_deleted;

COMMENT ON TABLE sys_admin IS '管理员账号';
COMMENT ON COLUMN sys_admin.id IS '主键，CosId 雪花 ID';
COMMENT ON COLUMN sys_admin.username IS '登录用户名';
COMMENT ON COLUMN sys_admin.password IS 'BCrypt 密码密文';
COMMENT ON COLUMN sys_admin.nickname IS '昵称';
COMMENT ON COLUMN sys_admin.avatar_url IS '头像相对路径，返回前端时拼接访问地址前缀';
COMMENT ON COLUMN sys_admin.status IS '状态：1 正常，0 禁用';
COMMENT ON COLUMN sys_admin.is_deleted IS '是否删除：false 未删除，true 已删除';
COMMENT ON COLUMN sys_admin.last_login_time IS '最近登录时间，未登录过为 1970-01-01 00:00:00';
COMMENT ON COLUMN sys_admin.create_time IS '创建时间';
COMMENT ON COLUMN sys_admin.update_time IS '更新时间';
