-- 点赞记录表

CREATE TABLE fox_like (
    id          bigint    NOT NULL,
    user_id     bigint    NOT NULL,
    target_type smallint  NOT NULL,
    target_id   bigint    NOT NULL,
    is_deleted  boolean   NOT NULL DEFAULT false,
    create_time timestamp NOT NULL DEFAULT now(),
    update_time timestamp NOT NULL DEFAULT now(),
    CONSTRAINT pk_fox_like_id PRIMARY KEY (id)
);

CREATE UNIQUE INDEX uk_fox_like_user_target ON fox_like (user_id, target_type, target_id) WHERE NOT is_deleted;
CREATE INDEX idx_fox_like_target ON fox_like (target_type, target_id);

COMMENT ON TABLE fox_like IS '点赞记录';
COMMENT ON COLUMN fox_like.id IS '主键，CosId 雪花 ID';
COMMENT ON COLUMN fox_like.user_id IS '点赞用户 ID';
COMMENT ON COLUMN fox_like.target_type IS '目标类型：1 视频';
COMMENT ON COLUMN fox_like.target_id IS '目标 ID';
COMMENT ON COLUMN fox_like.is_deleted IS '是否删除：false 未删除，true 已删除';
COMMENT ON COLUMN fox_like.create_time IS '创建时间';
COMMENT ON COLUMN fox_like.update_time IS '更新时间';
