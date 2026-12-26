-- fox_user 新增对外展示的独立 uid（40 位毫秒时间戳 + 10 位机器号 + 13 位序列号，epoch 2026-01-01）

ALTER TABLE fox_user ADD COLUMN uid bigint NOT NULL;

ALTER TABLE fox_user ADD CONSTRAINT uk_fox_user_uid UNIQUE (uid);

COMMENT ON COLUMN fox_user.uid IS '对外用户 ID，独立雪花生成，与主键不可互相推算';
