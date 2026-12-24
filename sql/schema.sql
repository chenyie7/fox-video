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
