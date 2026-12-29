-- 收藏明细表

CREATE TABLE fox_favorite_item (
    id          bigint    NOT NULL,
    folder_id   bigint    NOT NULL,
    user_id     bigint    NOT NULL,
    target_type smallint  NOT NULL,
    target_id   bigint    NOT NULL,
    is_deleted  boolean   NOT NULL DEFAULT false,
    create_time timestamp NOT NULL DEFAULT now(),
    update_time timestamp NOT NULL DEFAULT now(),
    CONSTRAINT pk_fox_favorite_item_id PRIMARY KEY (id)
);

CREATE UNIQUE INDEX uk_fox_favorite_item_folder_target
    ON fox_favorite_item (folder_id, target_type, target_id) WHERE NOT is_deleted;

CREATE INDEX idx_fox_favorite_item_target_user
    ON fox_favorite_item (target_type, target_id, is_deleted, user_id);

CREATE INDEX idx_fox_favorite_item_user_target
    ON fox_favorite_item (user_id, target_type, target_id);

CREATE INDEX idx_fox_favorite_item_folder_time
    ON fox_favorite_item (folder_id, is_deleted, create_time DESC, id DESC);

COMMENT ON TABLE fox_favorite_item IS '收藏明细：同一收藏夹内同一目标仅一条未删除记录';
COMMENT ON COLUMN fox_favorite_item.id IS '主键，CosId 雪花 ID';
COMMENT ON COLUMN fox_favorite_item.folder_id IS '收藏夹 ID';
COMMENT ON COLUMN fox_favorite_item.user_id IS '所属用户 ID，冗余自收藏夹属主，用于去重计数与状态查询';
COMMENT ON COLUMN fox_favorite_item.target_type IS '收藏目标类型：1 视频（VIDEO）';
COMMENT ON COLUMN fox_favorite_item.target_id IS '收藏目标 ID';
COMMENT ON COLUMN fox_favorite_item.is_deleted IS '是否删除：false 未删除，true 已删除';
COMMENT ON COLUMN fox_favorite_item.create_time IS '收藏时间';
COMMENT ON COLUMN fox_favorite_item.update_time IS '更新时间';
