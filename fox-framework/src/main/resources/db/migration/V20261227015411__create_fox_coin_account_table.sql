-- 硬币账户表：每个用户一行，存余额与每日登录送币标记

CREATE TABLE fox_coin_account (
    id                     bigint        NOT NULL,
    user_id                bigint        NOT NULL,
    coin_balance           numeric(12,1) NOT NULL DEFAULT 0.0,
    last_daily_reward_date date,
    is_deleted             boolean       NOT NULL DEFAULT false,
    create_time            timestamp     NOT NULL DEFAULT now(),
    update_time            timestamp     NOT NULL DEFAULT now(),
    CONSTRAINT pk_fox_coin_account_id PRIMARY KEY (id),
    CONSTRAINT ck_fox_coin_account_balance CHECK (coin_balance >= 0)
);

CREATE UNIQUE INDEX uk_fox_coin_account_user_id ON fox_coin_account (user_id) WHERE NOT is_deleted;

COMMENT ON TABLE fox_coin_account IS '用户硬币账户';
COMMENT ON COLUMN fox_coin_account.id IS '主键，CosId 雪花 ID';
COMMENT ON COLUMN fox_coin_account.user_id IS '用户 ID，一个用户一个账户，未删除记录唯一';
COMMENT ON COLUMN fox_coin_account.coin_balance IS '硬币余额，一位小数（作者收益可为小数，消费按整数个币扣）';
COMMENT ON COLUMN fox_coin_account.last_daily_reward_date IS '最近一次每日登录送币的自然日（用于同一天幂等）';
COMMENT ON COLUMN fox_coin_account.is_deleted IS '是否删除：false 未删除，true 已删除';
COMMENT ON COLUMN fox_coin_account.create_time IS '创建时间';
COMMENT ON COLUMN fox_coin_account.update_time IS '更新时间';
