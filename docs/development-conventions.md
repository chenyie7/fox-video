# 开发规范

- 接口只用 GET 和 POST：查询用 GET，写操作和动作一律用 POST + JSON body，不使用 PUT/DELETE/PATCH；查询参数超过 3 个时，改用 POST + `@RequestBody` 传递查询 DTO。
- `@RequestParam` 参数不超过 3 个；超过 3 个时必须封装为查询 DTO，并使用 `@RequestBody`（配合 `@Valid`），不得继续堆叠 `@RequestParam`。
- 分页查询参数类统一继承分页基类 `com.chenyie7.fox.framework.query.PageQuery`（`pageNum` 默认 1、`pageSize` 默认 20 且最大 100），通过 `toPage()` 构造 MyBatis-Plus 分页对象，禁止在查询参数类中重复定义分页字段。
- 路径风格：用户端 `/api/{模块}/{动作}`，管理端 `/admin/{模块}/{动作}`，全小写 kebab-case。
- 返回统一 `Result<T>`，HTTP 状态码恒为 200，业务结果看 `code`，异常由 `GlobalExceptionHandler` 统一处理。
- Controller 只做参数校验和转调 Service，不写业务逻辑。
- Java 代码以 Java 8 写法为主，禁止 `record`、`sealed`、`switch` 表达式、模式匹配 `instanceof`、`var`。
- 数据类、DTO、VO、Entity 一律用普通 `class` 加 Lombok（`@Getter`、`@Setter`、`@Builder` 等），不手写 getter/setter。
- 依赖注入用构造器（`@RequiredArgsConstructor` + `final` 字段），不用字段 `@Autowired`。
- 日志统一用 Lombok `@Slf4j`（底层为 SLF4J 的 `org.slf4j.Logger`），占位符用 `{}` 不做字符串拼接，禁止打印密码、验证码、token 等敏感信息。
- 业务异常抛 `BizException` 并配合 `ErrorCode`，不直接返回错误。
- 参数校验用 `jakarta.validation` 约束注解：`@RequestBody` 加 `@Valid`，`@RequestParam`/`@PathVariable` 直接把约束写在参数上，复杂业务校验放 Service 里抛 `BizException`。
- 禁止使用 `@Select` 等 SQL 注解，所有 SQL 统一写在 Mapper XML 文件中。
- 开发桩 / 本地默认实现必须 fail-closed：禁止 `matchIfMissing = true`，禁止未配置时默认落到 dev 实现；只能在 `application-dev.yml`（显式 `SPRING_PROFILES_ACTIVE=dev`）或显式配置下注册。生产漏配应在启动时失败（fail-fast），不得静默降级为日志 / 内存 / 空实现。开发桩同样禁止打印密码、验证码、token 等敏感信息。
- 资源路径统一走白名单校验：新增头像、封面、视频等资源字段复用 `ResourcePathValidator` 的相对路径规则（`/` 开头、字符集 `[A-Za-z0-9._~/-]`、拒绝 `..` / `//` / 反斜杠 / 百分号编码 / 查询串），入库只存相对路径，展示统一由 base-url 拼接；上传完成接口必须直接返回可入库的相对路径，不得让前端用临时签名 URL 回填。
