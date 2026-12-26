-- 硬币流水表：所有余额变动一行一条，带符号

CREATE TABLE fox_coin_ledger (
    id                  bigint        NOT NULL,
    user_id             bigint        NOT NULL,
    biz_type            varchar(32)   NOT NULL,
    coin_amount         numeric(12,1) NOT NULL,
    target_type         varchar(32),
    target_id           bigint,
    counterpart_user_id bigint,
    is_deleted          boolean       NOT NULL DEFAULT false,
    create_time         timestamp     NOT NULL DEFAULT now(),
    update_time         timestamp     NOT NULL DEFAULT now(),
    CONSTRAINT pk_fox_coin_ledger_id PRIMARY KEY (id),
    CONSTRAINT ck_fox_coin_ledger_biz_type CHECK (
        biz_type IN ('REGISTER_BONUS', 'DAILY_LOGIN', 'COIN_SPEND', 'AUTHOR_EARN')
    ),
    CONSTRAINT ck_fox_coin_ledger_biz_fields CHECK (
        (biz_type IN ('REGISTER_BONUS', 'DAILY_LOGIN')
             AND coin_amount > 0
             AND target_type IS NULL AND target_id IS NULL AND counterpart_user_id IS NULL)
        OR (biz_type = 'COIN_SPEND'
             AND coin_amount < 0
             AND target_type IS NOT NULL AND target_id IS NOT NULL AND counterpart_user_id IS NOT NULL)
        OR (biz_type = 'AUTHOR_EARN'
             AND coin_amount > 0
             AND target_type IS NOT NULL AND target_id IS NOT NULL AND counterpart_user_id IS NOT NULL)
    )
);

CREATE INDEX idx_fox_coin_ledger_user_time ON fox_coin_ledger (user_id, create_time DESC, id DESC);
CREATE INDEX idx_fox_coin_ledger_user_target ON fox_coin_ledger (user_id, target_type, target_id, biz_type);
CREATE INDEX idx_fox_coin_ledger_target ON fox_coin_ledger (target_type, target_id, biz_type);

COMMENT ON TABLE fox_coin_ledger IS '硬币流水，所有余额变动均记录';
COMMENT ON COLUMN fox_coin_ledger.id IS '主键，CosId 雪花 ID';
COMMENT ON COLUMN fox_coin_ledger.user_id IS '余额变动所属用户：支出为投币人，收益为作者，发放为本人';
COMMENT ON COLUMN fox_coin_ledger.biz_type IS '业务类型：REGISTER_BONUS 注册赠送 / DAILY_LOGIN 每日登录 / COIN_SPEND 投币支出 / AUTHOR_EARN 作者收益';
COMMENT ON COLUMN fox_coin_ledger.coin_amount IS '带符号变动额：收入为正（10.0、1.0、0.1），投币支出为负（-1.0、-2.0）';
COMMENT ON COLUMN fox_coin_ledger.target_type IS '投币目标类型，本期为 VIDEO，后续加 ARTICLE；发放类流行为空';
COMMENT ON COLUMN fox_coin_ledger.target_id IS '投币目标 ID；发放类流行为空';
COMMENT ON COLUMN fox_coin_ledger.counterpart_user_id IS '对手方用户 ID 冗余：COIN_SPEND 记作者 ID，AUTHOR_EARN 记投币人 ID；发放类流行为空';
COMMENT ON COLUMN fox_coin_ledger.is_deleted IS '是否删除：false 未删除，true 已删除';
COMMENT ON COLUMN fox_coin_ledger.create_time IS '创建时间';
COMMENT ON COLUMN fox_coin_ledger.update_time IS '更新时间';
