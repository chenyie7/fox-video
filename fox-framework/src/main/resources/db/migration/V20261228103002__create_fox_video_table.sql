-- 视频稿件表

CREATE TABLE fox_video (
    id              bigint        NOT NULL,
    user_id         bigint        NOT NULL,
    title           varchar(100)  NOT NULL DEFAULT '',
    intro           varchar(2000) NOT NULL DEFAULT '',
    cover_path      varchar(500)  NOT NULL DEFAULT '',
    source_path     varchar(500)  NOT NULL DEFAULT '',
    category_id     bigint        NOT NULL DEFAULT 0,
    status          smallint      NOT NULL DEFAULT 0,
    review_admin_id bigint        NOT NULL DEFAULT 0,
    review_time     timestamp     NOT NULL DEFAULT '1970-01-01 00:00:00',
    reject_reason   varchar(500)  NOT NULL DEFAULT '',
    view_count      bigint        NOT NULL DEFAULT 0,
    publish_time    timestamp     NOT NULL DEFAULT '1970-01-01 00:00:00',
    version         integer       NOT NULL DEFAULT 0,
    is_deleted      boolean       NOT NULL DEFAULT false,
    create_time     timestamp     NOT NULL DEFAULT now(),
    update_time     timestamp     NOT NULL DEFAULT now(),
    CONSTRAINT pk_fox_video_id PRIMARY KEY (id)
);

CREATE INDEX idx_fox_video_user_id_status ON fox_video (user_id, status);
CREATE INDEX idx_fox_video_user_id_status_publish_time ON fox_video (user_id, status, publish_time);
CREATE INDEX idx_fox_video_status_create_time ON fox_video (status, create_time);

COMMENT ON TABLE fox_video IS '视频稿件';
COMMENT ON COLUMN fox_video.id IS '主键，CosId 雪花 ID';
COMMENT ON COLUMN fox_video.user_id IS '作者用户 ID';
COMMENT ON COLUMN fox_video.title IS '标题';
COMMENT ON COLUMN fox_video.intro IS '简介';
COMMENT ON COLUMN fox_video.cover_path IS '封面对象存储相对路径';
COMMENT ON COLUMN fox_video.source_path IS '视频源对象存储相对路径';
COMMENT ON COLUMN fox_video.category_id IS '分类 ID，0 表示未选择';
COMMENT ON COLUMN fox_video.status IS '状态：0 草稿，1 待审核，2 已通过，3 已驳回，4 已下架';
COMMENT ON COLUMN fox_video.review_admin_id IS '最近一次审核管理员 ID，未审核为 0';
COMMENT ON COLUMN fox_video.review_time IS '最近一次审核时间，未审核为 1970-01-01 00:00:00';
COMMENT ON COLUMN fox_video.reject_reason IS '驳回或下架原因';
COMMENT ON COLUMN fox_video.view_count IS '播放次数';
COMMENT ON COLUMN fox_video.publish_time IS '最近一次审核通过发布时间，未发布为 1970-01-01 00:00:00';
COMMENT ON COLUMN fox_video.version IS '乐观锁版本号';
COMMENT ON COLUMN fox_video.is_deleted IS '是否删除：false 未删除，true 已删除';
COMMENT ON COLUMN fox_video.create_time IS '创建时间';
COMMENT ON COLUMN fox_video.update_time IS '更新时间';
