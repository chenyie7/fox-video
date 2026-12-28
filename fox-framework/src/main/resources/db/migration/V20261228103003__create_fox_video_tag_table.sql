-- 视频标签表

CREATE TABLE fox_video_tag (
    id          bigint      NOT NULL,
    video_id    bigint      NOT NULL,
    tag_name    varchar(20) NOT NULL,
    is_deleted  boolean     NOT NULL DEFAULT false,
    create_time timestamp   NOT NULL DEFAULT now(),
    update_time timestamp   NOT NULL DEFAULT now(),
    CONSTRAINT pk_fox_video_tag_id PRIMARY KEY (id)
);

CREATE INDEX idx_fox_video_tag_video_id ON fox_video_tag (video_id);
CREATE UNIQUE INDEX uk_fox_video_tag_video_id_tag_name ON fox_video_tag (video_id, tag_name) WHERE NOT is_deleted;

COMMENT ON TABLE fox_video_tag IS '视频标签';
COMMENT ON COLUMN fox_video_tag.id IS '主键，CosId 雪花 ID';
COMMENT ON COLUMN fox_video_tag.video_id IS '视频稿件 ID';
COMMENT ON COLUMN fox_video_tag.tag_name IS '标签名称，同一稿件未删除记录唯一';
COMMENT ON COLUMN fox_video_tag.is_deleted IS '是否删除：false 未删除，true 已删除';
COMMENT ON COLUMN fox_video_tag.create_time IS '创建时间';
COMMENT ON COLUMN fox_video_tag.update_time IS '更新时间';
