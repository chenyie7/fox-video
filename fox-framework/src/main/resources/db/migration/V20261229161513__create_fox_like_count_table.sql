-- 点赞计数表

CREATE TABLE fox_like_count (
    id          bigint    NOT NULL,
    target_type smallint  NOT NULL,
    target_id   bigint    NOT NULL,
    like_count  bigint    NOT NULL DEFAULT 0,
    is_deleted  boolean   NOT NULL DEFAULT false,
    create_time timestamp NOT NULL DEFAULT now(),
    update_time timestamp NOT NULL DEFAULT now(),
    CONSTRAINT pk_fox_like_count_id PRIMARY KEY (id)
);

CREATE UNIQUE INDEX uk_fox_like_count_target ON fox_like_count (target_type, target_id) WHERE NOT is_deleted;

COMMENT ON TABLE fox_like_count IS '点赞计数';
COMMENT ON COLUMN fox_like_count.id IS '主键，CosId 雪花 ID';
COMMENT ON COLUMN fox_like_count.target_type IS '目标类型：1 视频';
COMMENT ON COLUMN fox_like_count.target_id IS '目标 ID';
COMMENT ON COLUMN fox_like_count.like_count IS '点赞数';
COMMENT ON COLUMN fox_like_count.is_deleted IS '是否删除：false 未删除，true 已删除';
COMMENT ON COLUMN fox_like_count.create_time IS '创建时间';
COMMENT ON COLUMN fox_like_count.update_time IS '更新时间';
