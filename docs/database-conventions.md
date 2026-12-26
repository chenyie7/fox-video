# 数据库规范

改动数据库前请先阅读本文档。所有库表变更必须通过 Flyway 迁移脚本进入代码库。

## Flyway 迁移规则

1. 所有库表变更必须通过 Flyway 迁移脚本；禁止手工执行 DDL，禁止继续维护 `sql/schema.sql`。
2. 位置：`fox-framework/src/main/resources/db/migration/`，全仓库只此一份。
   - 仅开发环境的种子数据（如初始管理员）放 `fox-framework/src/main/resources/db/migration-dev/`。应用不设默认 profile，只有显式设置 `SPRING_PROFILES_ACTIVE=dev` 时才加载 `application-dev.yml` 与该目录；未设置 profile 或 `prod` 环境只加载 `db/migration`，不会预置任何账号。
   - 开发库与生产库应分开：若以 `prod` profile 连到已执行过 dev 迁移的库，Flyway 会报 `Detected applied migration not resolved locally`。
3. 命名：`V<yyyyMMddHHmmss>__<英文小写下划线描述>.sql`，时间用 UTC+8（`TZ=Asia/Shanghai date +%Y%m%d%H%M%S`），双下划线分隔，描述用动词开头。
4. 一个脚本只做一件事；不写 `BEGIN`/`COMMIT`。基线迁移（`V<首个时间戳>__create_initial_schema.sql`）作为整体首次建表可包含多张表，属例外。
5. 已合并或已执行的脚本禁止修改、删除、重命名，改错只能新增迁移。
6. 迁移脚本与 Entity、Mapper、XML、测试放在同一个 PR；启动应用验证 `flyway_schema_history` 中 `success = true`。
7. 环境相关的默认值不在脚本中写死，使用 Flyway 占位符，在两个应用的 `spring.flyway.placeholders` 中配置（如 dev 种子管理员的默认头像 `${default_avatar_path}`）；业务写入的默认值只在应用侧配置一处（如默认头像只由 `fox.avatar.default-path` 提供，建表脚本不设 DEFAULT）。
8. 头像等资源字段存储相对路径（如 `/static/avatar/default.png`），不保存完整域名；相对路径统一以 `/` 开头，只允许 `[A-Za-z0-9._~/-]`，不得包含 `..` 路径段、`//`、反斜杠、百分号编码或查询串；对象存储 key 不带前导 `/`，入库 / 接口返回的资源路径为 `/` + key；接口返回时由应用拼接可配置的访问前缀（`fox.avatar.base-url`）。临时预签名 URL（如上传完成返回的 `accessUrl`）不得写入数据库或作为长期展示地址。

## 建表基本规范

- 表名全小写 snake_case、单数。
- 用户端业务表 `fox_` 开头（如 `fox_user`、`fox_video`、`fox_like`），管理端/系统表 `sys_` 开头（如 `sys_admin`、`sys_role`），其他表跟随所属业务前缀。
- 主键 `id bigint NOT NULL`，显式命名主键约束 `CONSTRAINT pk_<表>_id PRIMARY KEY (id)`（PostgreSQL 约束名需同 schema 唯一，遵循手册 `pk_字段名` 并加表前缀），CosId 生成，不用自增。
- 公共字段 `create_time`、`update_time`，`timestamp NOT NULL DEFAULT now()`。
- 状态/枚举用 `smallint` 并注释取值；布尔用 `boolean`，命名 `is_xxx`。
- 字符串用 `varchar(n)` 指定长度，大文本才用 `text`。
- 计数用 `bigint`，金额用 `numeric(18,2)`，时间统一 `timestamp`。
- 字段尽量 `NOT NULL` 并给默认值；业务表统一包含软删除字段 `is_deleted boolean NOT NULL DEFAULT false`，实体继承 `BaseEntity` 后自动带 `@TableLogic`（`false` 未删除 / `true` 已删除），删除统一走逻辑删除。
- 未发生的时间字段用哨兵值 `'1970-01-01 00:00:00'`，不写 `now()`（如 `last_login_time`）。
- 不建物理外键，由应用层保证；关联列建索引。
- 唯一性用 `uk_<表>_<语义>` 唯一约束，普通索引 `idx_<表>_<语义>`；复合索引注意最左前缀，不重复建索引。
- 带软删除的表，业务唯一键使用部分唯一索引 `CREATE UNIQUE INDEX uk_<表>_<语义> ON <表> (...) WHERE NOT is_deleted`，避免已删除记录占用唯一键。
- 删除业务数据必须同步逻辑删除关联表（如删除用户需同时逻辑删除 `fox_user_auth`），由拥有凭证表的模块编排。
- 新表写 `COMMENT ON TABLE`，枚举和关键字段写 `COMMENT ON COLUMN`。
- 避免 PostgreSQL 保留字，表名不超过 63 字符。
