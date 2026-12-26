-- 收藏夹表

CREATE TABLE fox_favorite_folder (
    id          bigint       NOT NULL,
    user_id     bigint       NOT NULL,
    name        varchar(30)  NOT NULL,
    description varchar(200),
    visibility  smallint     NOT NULL DEFAULT 2,
    is_default  boolean      NOT NULL DEFAULT false,
    sort_order  integer      NOT NULL DEFAULT 0,
    is_deleted  boolean      NOT NULL DEFAULT false,
    create_time timestamp    NOT NULL DEFAULT now(),
    update_time timestamp    NOT NULL DEFAULT now(),
    CONSTRAINT pk_fox_favorite_folder_id PRIMARY KEY (id),
    CONSTRAINT ck_fox_favorite_folder_visibility CHECK (visibility IN (1, 2))
);

CREATE UNIQUE INDEX uk_fox_favorite_folder_user_name
    ON fox_favorite_folder (user_id, name) WHERE NOT is_deleted;

CREATE UNIQUE INDEX uk_fox_favorite_folder_default
    ON fox_favorite_folder (user_id) WHERE is_default AND NOT is_deleted;

CREATE INDEX idx_fox_favorite_folder_user_sort
    ON fox_favorite_folder (user_id, sort_order, id);

COMMENT ON TABLE fox_favorite_folder IS '收藏夹';
COMMENT ON COLUMN fox_favorite_folder.id IS '主键，CosId 雪花 ID';
COMMENT ON COLUMN fox_favorite_folder.user_id IS '所属用户 ID';
COMMENT ON COLUMN fox_favorite_folder.name IS '收藏夹名称，同一用户未删除收藏夹内唯一，长度 1-30 字';
COMMENT ON COLUMN fox_favorite_folder.description IS '收藏夹简介，最长 200 字';
COMMENT ON COLUMN fox_favorite_folder.visibility IS '可见性：1 公开（PUBLIC），2 私密（PRIVATE）';
COMMENT ON COLUMN fox_favorite_folder.is_default IS '是否默认收藏夹：true 是，false 否；每个用户最多一个';
COMMENT ON COLUMN fox_favorite_folder.sort_order IS '排序值，升序展示';
COMMENT ON COLUMN fox_favorite_folder.is_deleted IS '是否删除：false 未删除，true 已删除';
COMMENT ON COLUMN fox_favorite_folder.create_time IS '创建时间';
COMMENT ON COLUMN fox_favorite_folder.update_time IS '更新时间';
