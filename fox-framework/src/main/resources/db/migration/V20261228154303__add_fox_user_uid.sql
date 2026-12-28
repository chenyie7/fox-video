-- fox_user 新增对外展示的独立 uid（40 位毫秒时间戳 + 10 位机器号 + 13 位序列号，epoch 2026-01-01）
-- 兼容存量数据：先加可空列，按主键顺序回填唯一历史值，再设置非空与唯一约束

ALTER TABLE fox_user ADD COLUMN uid bigint;

UPDATE fox_user
SET uid = backfill.uid
FROM (
    SELECT id, ROW_NUMBER() OVER (ORDER BY id) AS uid
    FROM fox_user
) AS backfill
WHERE fox_user.id = backfill.id;

ALTER TABLE fox_user ALTER COLUMN uid SET NOT NULL;

ALTER TABLE fox_user ADD CONSTRAINT uk_fox_user_uid UNIQUE (uid);

COMMENT ON COLUMN fox_user.uid IS '对外用户 ID，独立雪花生成，与主键不可互相推算';
