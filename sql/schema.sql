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
