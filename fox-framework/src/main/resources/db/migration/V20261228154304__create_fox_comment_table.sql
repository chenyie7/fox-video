-- 视频评论表（两级结构：一级评论 + 楼中楼回复）

CREATE TABLE fox_comment (
    id               bigint        NOT NULL,
    video_id         bigint        NOT NULL,
    user_id          bigint        NOT NULL,
    root_id          bigint,
    reply_to_id      bigint,
    reply_to_user_id bigint,
    content          varchar(1000) NOT NULL,
    reply_count      bigint        NOT NULL DEFAULT 0,
    is_deleted       boolean       NOT NULL DEFAULT false,
    create_time      timestamp     NOT NULL DEFAULT now(),
    update_time      timestamp     NOT NULL DEFAULT now(),
    CONSTRAINT pk_fox_comment_id PRIMARY KEY (id),
    CONSTRAINT ck_fox_comment_refs CHECK (
        (root_id IS NULL AND reply_to_id IS NULL AND reply_to_user_id IS NULL)
        OR (root_id IS NOT NULL
            AND ((reply_to_id IS NULL AND reply_to_user_id IS NULL)
                 OR (reply_to_id IS NOT NULL AND reply_to_user_id IS NOT NULL)))
    ),
    CONSTRAINT ck_fox_comment_reply_count CHECK (reply_count >= 0)
);

CREATE INDEX idx_fox_comment_root_list
    ON fox_comment (video_id, create_time DESC, id DESC)
    WHERE root_id IS NULL AND is_deleted = false;

CREATE INDEX idx_fox_comment_reply_list
    ON fox_comment (root_id, create_time ASC, id ASC)
    WHERE root_id IS NOT NULL;

CREATE INDEX idx_fox_comment_video_count
    ON fox_comment (video_id)
    WHERE is_deleted = false;

CREATE INDEX idx_fox_comment_reply_to_live
    ON fox_comment (reply_to_id)
    WHERE is_deleted = false;

COMMENT ON TABLE fox_comment IS '视频评论';
COMMENT ON COLUMN fox_comment.id IS '主键，CosId 雪花 ID';
COMMENT ON COLUMN fox_comment.video_id IS '视频 ID';
COMMENT ON COLUMN fox_comment.user_id IS '评论作者用户 ID';
COMMENT ON COLUMN fox_comment.root_id IS '一级评论 ID；一级评论为 NULL，回复为所属一级评论 ID';
COMMENT ON COLUMN fox_comment.reply_to_id IS '被回复的二级评论 ID；直接回复一级评论时为 NULL';
COMMENT ON COLUMN fox_comment.reply_to_user_id IS '被回复回复的作者用户 ID，与 reply_to_id 同时有值';
COMMENT ON COLUMN fox_comment.content IS '纯文本评论内容，逻辑删除时置为空串';
COMMENT ON COLUMN fox_comment.reply_count IS '一级评论所属未删除回复数（不含已删除占位）';
COMMENT ON COLUMN fox_comment.is_deleted IS '是否删除：false 未删除，true 已删除';
COMMENT ON COLUMN fox_comment.create_time IS '创建时间';
COMMENT ON COLUMN fox_comment.update_time IS '更新时间';
