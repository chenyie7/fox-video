-- 系统配置表：可动态调整的业务参数，统一以字符串存储并按类型解析

CREATE TABLE sys_config (
    id           bigint       NOT NULL,
    config_key   varchar(100) NOT NULL,
    config_value varchar(500) NOT NULL,
    value_type   smallint     NOT NULL,
    config_group varchar(50)  NOT NULL,
    config_name  varchar(100) NOT NULL,
    remark       varchar(500) NOT NULL DEFAULT '',
    is_deleted   boolean      NOT NULL DEFAULT false,
    create_time  timestamp    NOT NULL DEFAULT now(),
    update_time  timestamp    NOT NULL DEFAULT now(),
    CONSTRAINT pk_sys_config_id PRIMARY KEY (id),
    CONSTRAINT ck_sys_config_value_type CHECK (value_type IN (1, 2, 3, 4)),
    CONSTRAINT ck_sys_config_config_value_not_blank CHECK (length(btrim(config_value)) > 0)
);

CREATE UNIQUE INDEX uk_sys_config_config_key ON sys_config (config_key) WHERE NOT is_deleted;

COMMENT ON TABLE sys_config IS '系统配置，可动态调整的业务参数';
COMMENT ON COLUMN sys_config.id IS '主键，CosId 雪花 ID';
COMMENT ON COLUMN sys_config.config_key IS '配置键，未删除记录唯一，如 coin.give.max-amount';
COMMENT ON COLUMN sys_config.config_value IS '配置值，统一以字符串存储，读取时按 value_type 解析';
COMMENT ON COLUMN sys_config.value_type IS '值类型：1 整数，2 小数，3 字符串，4 布尔';
COMMENT ON COLUMN sys_config.config_group IS '配置分组：coin 投币，comment 评论，video 视频';
COMMENT ON COLUMN sys_config.config_name IS '配置名称（管理端展示名）';
COMMENT ON COLUMN sys_config.remark IS '备注说明';
COMMENT ON COLUMN sys_config.is_deleted IS '是否删除：false 未删除，true 已删除';
COMMENT ON COLUMN sys_config.create_time IS '创建时间';
COMMENT ON COLUMN sys_config.update_time IS '更新时间';
