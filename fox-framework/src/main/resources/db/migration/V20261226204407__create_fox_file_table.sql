-- 文件上传任务表

CREATE TABLE fox_file (
    id           bigint       NOT NULL,
    file_no      varchar(32)  NOT NULL,
    user_id      bigint       NOT NULL,
    scene        varchar(32)  NOT NULL,
    file_name    varchar(255) NOT NULL,
    content_type varchar(100) NOT NULL,
    file_size    bigint       NOT NULL,
    storage_path varchar(500) NOT NULL,
    upload_id    varchar(200) NOT NULL,
    part_size    bigint       NOT NULL,
    part_count   integer      NOT NULL,
    status       smallint     NOT NULL DEFAULT 1,
    expire_time  timestamp    NOT NULL,
    version      integer      NOT NULL DEFAULT 0,
    is_deleted   boolean      NOT NULL DEFAULT false,
    create_time  timestamp    NOT NULL DEFAULT now(),
    update_time  timestamp    NOT NULL DEFAULT now(),
    CONSTRAINT pk_fox_file_id PRIMARY KEY (id)
);

CREATE UNIQUE INDEX uk_fox_file_file_no ON fox_file (file_no) WHERE NOT is_deleted;
CREATE INDEX idx_fox_file_user_id ON fox_file (user_id);
CREATE INDEX idx_fox_file_status_expire_time ON fox_file (status, expire_time);

COMMENT ON TABLE fox_file IS '文件上传任务';
COMMENT ON COLUMN fox_file.id IS '主键，CosId 雪花 ID';
COMMENT ON COLUMN fox_file.file_no IS '对外业务编号，未删除记录唯一';
COMMENT ON COLUMN fox_file.user_id IS '上传用户 ID';
COMMENT ON COLUMN fox_file.scene IS '上传场景，可配置：VIDEO_SOURCE 视频源文件，VIDEO_COVER 视频封面，AVATAR 头像';
COMMENT ON COLUMN fox_file.file_name IS '原始文件名';
COMMENT ON COLUMN fox_file.content_type IS '文件 MIME 类型';
COMMENT ON COLUMN fox_file.file_size IS '声明文件大小（字节）';
COMMENT ON COLUMN fox_file.storage_path IS '对象存储 key：{scene}/{yyyy}/{MM}/{fileNo}.{ext}';
COMMENT ON COLUMN fox_file.upload_id IS '对象存储分片上传会话 ID';
COMMENT ON COLUMN fox_file.part_size IS '分片大小（字节）';
COMMENT ON COLUMN fox_file.part_count IS '分片数量';
COMMENT ON COLUMN fox_file.status IS '状态：1 上传中，2 已完成，3 已取消，4 失败';
COMMENT ON COLUMN fox_file.expire_time IS '上传任务过期时间';
COMMENT ON COLUMN fox_file.version IS '乐观锁版本号';
COMMENT ON COLUMN fox_file.is_deleted IS '是否删除：false 未删除，true 已删除';
COMMENT ON COLUMN fox_file.create_time IS '创建时间';
COMMENT ON COLUMN fox_file.update_time IS '更新时间';
