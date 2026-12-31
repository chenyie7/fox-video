# 开发规范

- 包结构统一采用 **Package by Layer（按层分包）**：`controller / service / mapper / entity / dto / vo`（以及 `api / constant / cache / exception / enums / model / support` 等层），非 Controller 层的业务类平铺在同一模块的对应层包下，用类名前缀区分功能，不再按功能拆分子包（如 `interaction/coin/**`、`interaction/like/**`）。本项目 `auth`、`user`、`video`、`admin`、`interaction` 的评论/收藏夹均为这种方式。跨模块契约（如 `*QueryApi`、`*TargetResolver`、`*TargetValidator`）统一放在模块的 `api` 包下。Controller 层例外：只能位于 `fox-app` / `fox-admin` 应用模块，按业务域分组成子包（如 `controller/account`、`controller/interaction`）。
- 开发前先拉取最新 `main`：先执行 `git checkout main && git pull` 同步远程 `main` 内容，再基于最新 `main` 新建分支进行开发（`git checkout -b <branch>`），禁止基于滞后的本地 `main` 切分支。
- 分支命名根据 Issue 内容命名，格式 `<type>/<简短描述>`（`type` 与 Issue 标题的 Conventional Commits 类型一致，如 `feature`、`fix`、`refactor`、`chore`），描述用全小写 kebab-case，例如 Issue「refactor(interaction): 统一包结构为 Package by Layer」对应分支 `refactor/interaction-package-by-layer`。
- 接口只用 GET 和 POST：查询用 GET，写操作和动作一律用 POST + JSON body，不使用 PUT/DELETE/PATCH；查询参数超过 3 个时，改用 POST + `@RequestBody` 传递查询 DTO。
- `@RequestParam` 参数不超过 3 个；超过 3 个时必须封装为查询 DTO，并使用 `@RequestBody`（配合 `@Valid`），不得继续堆叠 `@RequestParam`。
- 分页查询参数类统一继承分页基类 `com.chenyie7.fox.framework.query.PageQuery`（`pageNum` 默认 1、`pageSize` 默认 20 且最大 100），通过 `toPage()` 构造 MyBatis-Plus 分页对象，禁止在查询参数类中重复定义分页字段。
- 路径风格：用户端 `/api/{模块}/{动作}`，管理端 `/admin/{模块}/{动作}`，全小写 kebab-case。
- 返回统一 `Result<T>`，HTTP 状态码恒为 200，业务结果看 `code`，异常由 `GlobalExceptionHandler` 统一处理。
- Controller 只做参数校验和转调 Service，不写业务逻辑。
- Controller 只能写在 fox-app 与 fox-admin 应用模块中，按业务域分组成子包；fox-service-* 领域模块禁止编写任何 Controller。
- Java 代码以 Java 8 写法为主，禁止 `record`、`sealed`、`switch` 表达式、模式匹配 `instanceof`、`var`。
- 数据类、DTO、VO、Entity 一律用普通 `class` 加 Lombok（`@Getter`、`@Setter`、`@Builder` 等），不手写 getter/setter。
- 依赖注入用构造器（`@RequiredArgsConstructor` + `final` 字段），不用字段 `@Autowired`。
- 日志统一用 Lombok `@Slf4j`（底层为 SLF4J 的 `org.slf4j.Logger`），占位符用 `{}` 不做字符串拼接，禁止打印密码、验证码、token 等敏感信息。
- 业务异常抛 `BizException` 并配合 `ErrorCode`，不直接返回错误。
- 禁止为了测试在业务或工具代码中添加无意义的方法、开关或分支（例如仅供测试调用的 `reset` 方法、测试专用标记等）；测试隔离应通过测试代码自身解决（如 `@BeforeEach` 初始化），只有生产代码本身也需要的能力才可添加公共 API。
- 推荐使用 `TransactionTemplate` 编程式事务（统一通过 `TransactionUtils` 封装）显式控制事务边界：`TransactionUtils` 支持事务开始前（`beforeTransaction`）、提交后（`afterCommit`）与事务结束后（`afterCompletion`，含提交/回滚状态）回调，提交后与结束后回调在 `TransactionTemplate.execute` 返回后执行，此时事务已结束且数据库连接已归还连接池；编程式事务禁止在已有活动事务中嵌套调用（会抛出 `IllegalStateException`）。使用 `@Transactional` 时必须显式声明 `rollbackFor = Exception.class`，禁止只写 `@Transactional` 或 `@Transactional(readOnly = true)`；只读事务同样写成 `@Transactional(readOnly = true, rollbackFor = Exception.class)`。`@Transactional` 内需要延迟回调时使用 `TransactionUtils.beforeCommit` / `TransactionUtils.afterCommit` / `TransactionUtils.afterCompletion` 注册同步回调，其基于 `TransactionSynchronization` 执行时连接可能尚未归还连接池，只应处理轻量非数据库操作；需要确保连接已归还后再执行时改用编程式事务回调。
- 参数校验用 `jakarta.validation` 约束注解：`@RequestBody` 加 `@Valid`，`@RequestParam`/`@PathVariable` 直接把约束写在参数上，复杂业务校验放 Service 里抛 `BizException`。校验注解不写自定义 `message`，参数校验失败统一返回通用参数错误信息（`A10000` + `请求参数错误`），不返回字段级自定义提示。
- 所有枚举类名统一以 `Enum` 结尾（如 `FavoriteTargetTypeEnum`、`FavoriteVisibilityEnum`、`CommonErrorCodeEnum`），枚举成员名称全大写、单词间用下划线分隔。
- 枚举类型的请求参数直接使用枚举类型，不再用 `String` 接收后在代码中手动转换。投币目标类型（`CoinGiveRequest.targetType`、`CoinController` 的 `targetType` 参数）因通过 `CoinTargetResolver` SPI 支持扩展，暂保留 `String`，作为例外。
- 禁止使用 `@Select` 等 SQL 注解，所有 SQL 统一写在 Mapper XML 文件中。
- 开发桩 / 本地默认实现必须 fail-closed：禁止 `matchIfMissing = true`，禁止未配置时默认落到 dev 实现；只能在 `application-dev.yml`（显式 `SPRING_PROFILES_ACTIVE=dev`）或显式配置下注册。生产漏配应在启动时失败（fail-fast），不得静默降级为日志 / 内存 / 空实现。开发桩同样禁止打印密码、验证码、token 等敏感信息。
- 资源路径统一走白名单校验：新增头像、封面、视频等资源字段复用 `ResourcePathValidator` 的相对路径规则（`/` 开头、字符集 `[A-Za-z0-9._~/-]`、拒绝 `..` / `//` / 反斜杠 / 百分号编码 / 查询串），入库只存相对路径，展示统一由 base-url 拼接；上传完成接口必须直接返回可入库的相对路径，不得让前端用临时签名 URL 回填。
- 接口文档统一使用 OpenAPI3 注解（`io.swagger.v3.oas.annotations.*`），禁用 Swagger2 旧注解（`io.swagger.annotations.*`）及 springfox。
- Controller 加 `@Tag` 标注模块，接口方法加 `@Operation`：summary 以动词开头简短描述，description 写特殊规则（状态前置、幂等性、权限码等）。
- 参数与 DTO/VO 字段用 `@Schema` / `@Parameter` 补充说明、示例与是否必填；必填与 `jakarta.validation` 约束保持一致，GET 查询 DTO 参数加 `@ParameterObject`。
- 统一返回体复用 `Result<T>` / `PageVO<T>` 的 Schema 定义，不重复声明包装结构；响应码按 HTTP 200 + 业务 `code` 约定，免登录接口用空 `@SecurityRequirements` 覆盖全局鉴权。
- 公共工具白名单：`commons-lang3`（如 `org.apache.commons.lang3.StringUtils`）、`JsonUtils`、`RedisUtils`、`TransactionUtils`、`ResourcePathValidator`、`FoxTaskScheduler`、`PageQuery`、`Result`。禁止在业务模块自建 `*Utils` 工具类；确需新增公共工具时沉淀到 `fox-common` / `fox-framework` 并更新本白名单。
- 异步/延迟任务统一通过 `fox-framework` 的 `FoxTaskScheduler`（由 `ThreadPoolConfig` 管理的统一线程池）提交，业务模块禁止自行创建线程池或线程（禁止 `Executors.new*` 工厂方法与裸建 `new Thread`）；确需调整线程池参数时在 `fox-framework` 的统一配置中修改。
- JSON 序列化与反序列化统一走 `JsonUtils`（复用 Spring Boot 自动配置的 Jackson 3 `JsonMapper`），禁止 `new ObjectMapper()` / `new JsonMapper()`。在构造器、`@PostConstruct` 或 `@Bean` 方法中调用 `JsonUtils` 时，必须加 `@DependsOn(JsonUtils.INITIALIZER_BEAN_NAME)` 保证初始化顺序。
- 业务模块（`fox-service-*`）禁止直接注入 `RedisTemplate` / `StringRedisTemplate`，统一通过 `RedisUtils` 访问缓存、Hash、Set 与 Lua 脚本；需要 Redis 异常降级或失败语义时由调用方在 `RedisUtils` 调用处处理。
- 错误码必须全局唯一，按模块号段新增，禁止复用已有编号或跨功能复用编号（唯一性由 `ErrorCodeUniquenessTest` 校验）。各模块号段如下，新增错误码需同步更新本表：

| 号段 | 模块/功能 | 错误码枚举 |
| --- | --- | --- |
| 00000 | 成功 | `CommonErrorCodeEnum` |
| A10xxx | 通用请求 | `CommonErrorCodeEnum` |
| A11xxx | 认证 | `AuthErrorCodeEnum`、`CommonErrorCodeEnum`（未登录/无权限） |
| A12xxx | 用户 | `UserErrorCodeEnum` |
| A13xxx | 视频 | `VideoErrorCodeEnum` |
| A140xx | 互动-收藏 | `FavoriteErrorCodeEnum` |
| A141xx | 互动-投币 | `CoinErrorCodeEnum` |
| A142xx | 互动-评论 | `CommentErrorCodeEnum` |
| A143xx | 互动-点赞 | `LikeErrorCodeEnum` |
| A16xxx | 管理后台（认证/账号/角色/菜单） | `AdminAuthErrorCodeEnum`、`AdminErrorCodeEnum` |
| A17xxx | 文件 | `FileErrorCodeEnum` |
| B90xxx | 系统 | `CommonErrorCodeEnum` |

  已用编号：管理后台 `A16001`、`A16002`、`A16003`、`A16004`、`A16010`-`A16013`、`A16020`-`A16035`；文件 `A17001`-`A17032`；收藏 `A14001`-`A14005`、`A14007`-`A14009`；投币 `A14101`-`A14105`；评论 `A14201`-`A14203`；点赞 `A14301`-`A14303`。
- 错误码文案国际化：所有 `ErrorCode`（含成功码 `00000`）必须同步在 `fox-framework/src/main/resources/i18n/messages.properties` 配置 `error.code.<错误码>=文案`（默认中文 UTF-8，占位符用 `{0}`、`{1}`，禁止遗漏或重复 key，由 `ErrorMessageCoverageTest` 校验）。新增语言只需增加对应 locale 文件（如 `messages_en.properties`），缺失的 key 自动回落到默认文件。响应 `message` 由 `ErrorMessageResolver` 按 `Accept-Language` 解析，解析不到时回落到枚举自带 `message`。
- 业务异常禁止写死中文文案：禁止 `new BizException(errorCode, "自定义中文")`，应新增独立错误码并同步配置文案表，动态部分通过 `BizException.of(errorCode, args...)` 传入占位符参数（如 `BizException.of(FileErrorCodeEnum.PART_NOT_UPLOADED, String.valueOf(partNumber))`）；占位符按 `MessageFormat` 规则解析，文案中单引号写作 `''`。
