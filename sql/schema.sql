CREATE TABLE IF NOT EXISTS fox_user (
    id              bigint       NOT NULL PRIMARY KEY,
    nickname        varchar(50)  NOT NULL,
    avatar_url      varchar(500),
    status          smallint     NOT NULL DEFAULT 1,
    last_login_time timestamp,
    create_time     timestamp    NOT NULL DEFAULT now(),
    update_time     timestamp    NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS fox_user_auth (
    id          bigint       NOT NULL PRIMARY KEY,
    user_id     bigint       NOT NULL,
    area_code   varchar(10)  NOT NULL DEFAULT '+86',
    phone       varchar(20)  NOT NULL,
    password    varchar(100),
    create_time timestamp    NOT NULL DEFAULT now(),
    update_time timestamp    NOT NULL DEFAULT now(),
    CONSTRAINT uk_fox_user_auth_user_id UNIQUE (user_id),
    CONSTRAINT uk_fox_user_auth_phone UNIQUE (area_code, phone)
);

CREATE TABLE IF NOT EXISTS fox_admin (
    id              bigint       NOT NULL PRIMARY KEY,
    username        varchar(50)  NOT NULL,
    password        varchar(100) NOT NULL,
    nickname        varchar(50)  NOT NULL,
    avatar_url      varchar(500),
    status          smallint     NOT NULL DEFAULT 1,
    last_login_time timestamp,
    create_time     timestamp    NOT NULL DEFAULT now(),
    update_time     timestamp    NOT NULL DEFAULT now(),
    CONSTRAINT uk_fox_admin_username UNIQUE (username)
);

-- 初始超级管理员（密码以 BCrypt 密文保存）
INSERT INTO fox_admin (id, username, password, nickname, status)
VALUES (1, 'admin', '$2a$10$/Ur0racUpsC60ZfU/LDcluObBYC9mzTceKlLFI/Soc1m87Fk0qnqO', '超级管理员', 1)
ON CONFLICT (id) DO NOTHING;

CREATE TABLE IF NOT EXISTS fox_file (
    id           bigint       NOT NULL PRIMARY KEY,
    file_no      varchar(32)  NOT NULL,
    user_id      bigint       NOT NULL,
    scene        varchar(32)  NOT NULL,
    file_name    varchar(255) NOT NULL,
    content_type varchar(100) NOT NULL,
    file_size    bigint       NOT NULL,
    storage_path varchar(500) NOT NULL,
    upload_id    varchar(200) NOT NULL,
    part_size    bigint       NOT NULL,
    part_count   integer      NOT NULL,
    status       smallint     NOT NULL DEFAULT 1,
    expire_time  timestamp    NOT NULL,
    version      integer      NOT NULL DEFAULT 0,
    create_time  timestamp    NOT NULL DEFAULT now(),
    update_time  timestamp    NOT NULL DEFAULT now(),
    CONSTRAINT uk_fox_file_file_no UNIQUE (file_no)
);

CREATE INDEX IF NOT EXISTS idx_fox_file_user_id ON fox_file (user_id);
CREATE INDEX IF NOT EXISTS idx_fox_file_status_expire_time ON fox_file (status, expire_time);
