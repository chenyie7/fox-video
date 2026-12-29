-- 视频审核流水表

CREATE TABLE fox_video_review_log (
    id            bigint       NOT NULL,
    video_id      bigint       NOT NULL,
    action        smallint     NOT NULL,
    operator_type smallint     NOT NULL,
    operator_id   bigint       NOT NULL,
    reason        varchar(500) NOT NULL DEFAULT '',
    is_deleted    boolean      NOT NULL DEFAULT false,
    create_time   timestamp    NOT NULL DEFAULT now(),
    update_time   timestamp    NOT NULL DEFAULT now(),
    CONSTRAINT pk_fox_video_review_log_id PRIMARY KEY (id)
);

CREATE INDEX idx_fox_video_review_log_video_id ON fox_video_review_log (video_id, create_time);

COMMENT ON TABLE fox_video_review_log IS '视频审核流水';
COMMENT ON COLUMN fox_video_review_log.id IS '主键，CosId 雪花 ID';
COMMENT ON COLUMN fox_video_review_log.video_id IS '视频稿件 ID';
COMMENT ON COLUMN fox_video_review_log.action IS '动作：1 提交，2 通过，3 驳回，4 下架，5 恢复上架，6 撤回';
COMMENT ON COLUMN fox_video_review_log.operator_type IS '操作人类型：1 用户，2 管理员';
COMMENT ON COLUMN fox_video_review_log.operator_id IS '操作人 ID';
COMMENT ON COLUMN fox_video_review_log.reason IS '审核意见或驳回/下架原因';
COMMENT ON COLUMN fox_video_review_log.is_deleted IS '是否删除：false 未删除，true 已删除';
COMMENT ON COLUMN fox_video_review_log.create_time IS '创建时间';
COMMENT ON COLUMN fox_video_review_log.update_time IS '更新时间';
