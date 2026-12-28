-- 视频分类表

CREATE TABLE fox_category (
    id          bigint       NOT NULL,
    name        varchar(50)  NOT NULL,
    sort_order  integer      NOT NULL DEFAULT 0,
    is_deleted  boolean      NOT NULL DEFAULT false,
    create_time timestamp    NOT NULL DEFAULT now(),
    update_time timestamp    NOT NULL DEFAULT now(),
    CONSTRAINT pk_fox_category_id PRIMARY KEY (id)
);

CREATE UNIQUE INDEX uk_fox_category_name ON fox_category (name) WHERE NOT is_deleted;

COMMENT ON TABLE fox_category IS '视频分类';
COMMENT ON COLUMN fox_category.id IS '主键，CosId 雪花 ID';
COMMENT ON COLUMN fox_category.name IS '分类名称，未删除记录唯一';
COMMENT ON COLUMN fox_category.sort_order IS '排序值，升序展示';
COMMENT ON COLUMN fox_category.is_deleted IS '是否删除：false 未删除，true 已删除';
COMMENT ON COLUMN fox_category.create_time IS '创建时间';
COMMENT ON COLUMN fox_category.update_time IS '更新时间';
