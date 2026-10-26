# 登录鉴权基础 v1：代码 Review 跟进指南

> 目的：帮助评审者按固定顺序阅读本模块，先建立整体认识，再验证安全边界、业务规则、数据一致性和测试覆盖。
>
> 本文件对应当前两个提交：
> - `e0016dc docs: 补充登录鉴权设计文档与验收记录`
> - `3c26f0c feat: 新增登录鉴权与邮箱验证基础`

## 一、先看哪些文件

建议按下面顺序阅读。每一步都先确认“看到了什么”，再进入下一步。

### 1. 先看任务书，确定评审边界

文件：

- `docs/modules/auth/登录鉴权基础-v1.md`

重点看：

- 第八节：七个接口的请求、响应和错误码契约。
- 第九节：密码、JWT、刷新令牌、CORS、管理员初始化等安全要求。
- 第十节：测试清单。
- 第十一节：明确不做的内容。
- 第十二节：验收标准和已记录偏差。

预期结果：

- 评审只针对本轮后端鉴权范围，不把前端、改密、忘记密码、SMTP 等下一轮内容当作缺陷。
- 先记住统一规则：业务失败通常是 HTTP 200 + 业务 `code`；鉴权失败是 HTTP 401/403 + `ApiResponse`。

### 2. 再看依赖和配置

文件：

- `app/backend/pom.xml`
- `app/backend/src/main/resources/application.yml`
- `app/backend/src/test/resources/application-test.yml`

重点看：

- 是否引入 Spring Security、JJWT、springdoc，以及版本是否与任务书记录一致。
- `JWT_PRIVATE_KEY`、`JWT_PUBLIC_KEY` 是否必须通过环境变量提供；代码和文档中不得出现真实私钥。
- `DB_PASSWORD`、`ADMIN_INITIAL_PASSWORD` 是否仍为环境变量配置。
- 测试 profile 是否使用 test-only 临时 RSA 密钥对，测试是否不会误连 Redis。

预期结果：

- 正式配置不硬编码真实凭据。
- 测试可以独立启动，使用 `jiyu_test` 和内存令牌/验证码存储。
- `V1__create_user_table.sql`、`V2__comment_user_table.sql` 不在本轮变更中。

### 3. 看安全链：先看“请求能否进入系统”

文件：

- `app/backend/src/main/java/com/jiyu/common/security/SecurityConfig.java`
- `app/backend/src/main/java/com/jiyu/common/security/JwtAuthenticationFilter.java`
- `app/backend/src/main/java/com/jiyu/common/security/RestAuthenticationEntryPoint.java`
- `app/backend/src/main/java/com/jiyu/common/security/RestAccessDeniedHandler.java`
- `app/backend/src/main/java/com/jiyu/common/security/JwtProperties.java`

阅读顺序：

1. `SecurityConfig`：确认无状态、CSRF 关闭、CORS 白名单、放行清单和其余请求必须认证。
2. `JwtAuthenticationFilter`：确认只解析 Bearer token，不查数据库；解析成功后只建立 SecurityContext。
3. `JwtTokenProvider`：确认 HS256、`sub`、`role`、`type=access`、`iat`、`exp`，以及过期和非法 token 的分类。
4. 两个响应处理器：确认 401/403 的状态码、JSON 结构、中文消息和 UTF-8。

特别注意：

- `SecurityConfig` 不应放行 `/test/**` 或 `/test/admin`。
- 测试管理员接口只存在于 `src/test`，并通过 `@PreAuthorize("hasRole('ADMIN')")` 验证方法级权限。
- 当前方法级拒绝由 `GlobalExceptionHandler` 的 `AuthorizationDeniedException` 分支转成 403；URL 级拒绝由 `RestAccessDeniedHandler` 转成 403。两者形状应保持一致。
- `role` 来自已签发 token，不能因此推断账号当前仍有效；`me` 仍需查库，这是本轮明确的即时性取舍。

### 4. 看领域规则：账号状态和唯一性

文件：

- `app/backend/src/main/java/com/jiyu/user/application/UserAccountService.java`
- `app/backend/src/main/java/com/jiyu/user/infrastructure/persistence/UserMapper.java`
- `app/backend/src/main/java/com/jiyu/user/infrastructure/persistence/UserDO.java`
- `app/backend/src/main/java/com/jiyu/user/domain/UserRole.java`
- `app/backend/src/main/java/com/jiyu/user/domain/UserStatus.java`
- `app/backend/src/main/java/com/jiyu/common/error/ErrorCode.java`

重点核对：

- email 是否 trim 后转小写；username 是否保留原输入。
- 登录查询是否先按 `LOWER(username)`，未命中再按 `LOWER(email)`。
- `UNVERIFIED`、`NORMAL`、`DISABLED`、`DELETED` 的登录判定顺序是否符合任务书。
- 密码是否只保存 BCrypt 哈希，不进入日志、响应或 DTO。
- `DuplicateKeyException` 是否根据 PostgreSQL 约束名区分 `USERNAME_TAKEN` 和 `EMAIL_TAKEN`。
- `NORMAL` 与 `email_verified=true` 是否保持一致。

预期结果：

- 用户名和邮箱大小写变体能够登录。
- 不存在用户、已删除用户、错误密码不会泄露账号是否存在。
- 禁用和未验证账号返回各自约定的业务码。

### 5. 看用例编排和存储抽象

文件：

- `app/backend/src/main/java/com/jiyu/auth/application/AuthService.java`
- `app/backend/src/main/java/com/jiyu/auth/application/VerificationCodeService.java`
- `app/backend/src/main/java/com/jiyu/auth/application/EmailSender.java`
- `app/backend/src/main/java/com/jiyu/auth/application/ConsoleEmailSender.java`
- `app/backend/src/main/java/com/jiyu/auth/application/RefreshTokenStore.java`
- `app/backend/src/main/java/com/jiyu/auth/application/VerificationCodeStore.java`

重点核对：

- `register → 验证码 → verify-email → login` 的状态变化。
- refresh 是否是 32 字节安全随机值，而非 JWT。
- refresh 是否轮换：成功使用后旧 token 立即删除。
- 验证码是否有 6 位、TTL、重发冷却和错误码。
- 邮件发送是否只是日志模拟，且没有真实 SMTP 范围外实现。

### 6. 看 Redis 与测试内存实现是否遵守同一契约

文件：

- `app/backend/src/main/java/com/jiyu/auth/infrastructure/storage/RedisRefreshTokenStore.java`
- `app/backend/src/main/java/com/jiyu/auth/infrastructure/storage/RedisVerificationCodeStore.java`
- `app/backend/src/main/java/com/jiyu/auth/infrastructure/storage/InMemoryRefreshTokenStore.java`
- `app/backend/src/main/java/com/jiyu/auth/infrastructure/storage/InMemoryVerificationCodeStore.java`

重点核对：

- refresh key 是否为 `auth:refresh:{sha256(refreshToken)}`，value 是否为 userId，TTL 是否为 7 天。
- 验证码、尝试次数和冷却 key 是否有 TTL。
- 测试 profile 是否只使用内存实现，生产 profile 是否使用 Redis 实现。
- 内存实现与 Redis 实现的行为是否一致，尤其是过期、删除和轮换。

已知留白：

- 本轮未实现 refresh 重用检测、登录限流、防爆破、access 黑名单和真实 SMTP。
- 验证码错误 5 次作废与 TTL 过期暂未单独自动化覆盖，任务书已记录为可接受留白。

### 7. 看 Web 层和 DTO

文件：

- `app/backend/src/main/java/com/jiyu/auth/web/AuthController.java`
- `app/backend/src/main/java/com/jiyu/auth/web/AuthDtos.java`
- `app/backend/src/main/java/com/jiyu/common/web/GlobalExceptionHandler.java`

重点核对：

- Controller 是否只做参数接收和服务调用，没有把业务规则散落在 Web 层。
- 请求 DTO 是否为 record，并使用 Jakarta Validation。
- `me` 是否从认证主体取得 userId，再查询最新用户资料。
- 密码、哈希、内部异常和 Redis 内容是否不会出现在响应中。
- 业务异常是否仍由统一异常处理器输出 HTTP 200；参数异常是否 HTTP 400。

### 8. 最后看管理员初始化

文件：

- `app/backend/src/main/java/com/jiyu/auth/application/AdminProperties.java`
- `app/backend/src/main/java/com/jiyu/auth/application/AuthPropertiesConfiguration.java`
- `app/backend/src/main/java/com/jiyu/auth/application/AdminAccountInitializer.java`

重点核对：

- 配置属性位于 auth 模块，不让 common 反向依赖 auth。
- 空初始口令只 WARN 并跳过，不生成魔法口令。
- 已有账号时幂等跳过。
- 初始口令只从环境变量读取，数据库只保存 BCrypt 哈希。

## 二、测试 Review 顺序

文件：

- `app/backend/src/test/java/com/jiyu/auth/AuthIntegrationTest.java`
- `app/backend/src/test/java/com/jiyu/auth/TestAdminController.java`
- `app/backend/src/test/java/com/jiyu/common/web/GlobalExceptionHandlerTest.java`
- `app/backend/src/test/java/com/jiyu/user/infrastructure/persistence/UserMapperIntegrationTest.java`

建议按以下顺序看：

1. 先看 `AuthIntegrationTest` 的测试名，确认注册、验证码、登录矩阵、refresh/logout、401/403 和哈希断言都存在。
2. 再看每条断言是否同时检查 HTTP 状态和业务 `code`。
3. 看大写 username、大小写 email 和 me 成功路径是否真的经过 HTTP MockMvc。
4. 看 `TestAdminController` 是否只有测试源码，并使用 `@PreAuthorize`。
5. 看旧异常测试为什么使用 `@WithMockUser`：它们测试的是全局异常处理，不是匿名鉴权。

执行验证：

```powershell
$env:DB_PASSWORD = "<本地 PG 口令>"
$env:JWT_PRIVATE_KEY = "<PKCS#8 PEM>"
$env:JWT_PUBLIC_KEY = "<X.509 PEM>"
$env:SPRING_PROFILES_ACTIVE = "test"
Set-Location E:\projectfamily\web-project\robotdemo1\app\backend
mvn -q verify
```

预期结果：

- Spotless 检查通过。
- 当前测试分布为：`AuthIntegrationTest` 5、`GlobalExceptionHandlerTest` 3、`UserMapperIntegrationTest` 2，共 10 项，失败 0、错误 0、跳过 0。
- 测试库为 `jiyu_test`，不依赖 Redis；手动链路才使用 Redis。

## 三、手动链路 Review 顺序

使用 8084；若被既有进程占用，不要杀未知进程，改用 8085 并记录偏差。

按以下顺序记录响应摘要：

1. `POST /api/auth/register` → `OK`。
2. 从日志的 `【机域】` 行取得验证码。
3. `POST /api/auth/verify-email` → `OK`。
4. 使用大写 username 或大写 email 调用 login → `OK`，得到 access/refresh。
5. 携带 Bearer access 调用 `/api/auth/me` → HTTP 200、`code=OK`、用户名匹配。
6. refresh → `OK`，并确认旧 refresh 再用 → `REFRESH_TOKEN_INVALID`。
7. logout → `OK`，确认 logout 后 refresh → `REFRESH_TOKEN_INVALID`。
8. 无 token 或伪造 token 调用 me → HTTP 401，JSON `code` 正确。
9. 访问 `/v3/api-docs` → HTTP 200。
10. 设置临时 `ADMIN_INITIAL_PASSWORD` 启动一次，确认管理员登录成功；随后更换或清理临时口令。

## 四、Review 结论记录模板

```text
Review 提交：<commit hash> <commit message>
Review 日期：<YYYY-MM-DD>

阻塞问题：无 / <问题及文件、行号>
非阻塞问题：无 / <问题及文件、行号>
测试结果：<通过数量>/<总数量>
手动链路：通过 / 未通过（说明端口和偏差）
安全检查：无明文口令和 JWT secret / <发现项>
迁移检查：V1/V2 未修改 / <发现项>
结论：通过 / 返修后复审
```

## 五、后续每次 Git 提交的跟进规则

以后每产生一个新的 Git commit，都生成一个对应的 Review Markdown 文件，文件名建议：

```text
docs/modules/auth/代码Review跟进-<commit短哈希>-<模块名>.md
```

每个文件必须包含：

- commit hash、提交信息、提交日期。
- 本次提交的完整文件清单；新增、修改、删除要区分。
- 推荐阅读顺序，以及每组文件要验证的结果。
- 与上一个 commit 的行为变化和兼容性影响。
- 测试文件、测试命令、测试分布和预期结果。
- 配置、口令、secret、迁移和外部服务检查项。
- 已知留白、风险等级和最终 Review 结论。

生成新文件时，不能只描述“核心代码”；本次 commit 的每一个变更文件都必须在“完整文件清单”或“关联文件”中出现。若某文件只是格式调整，也要注明“仅格式变化”。

## 六、知识要点速查

- Spring Security 的过滤链负责请求级认证和授权；`@PreAuthorize` 属于方法级授权，异常传播路径可能不同，因此两种 403 都要测试。
- JWT 是签名令牌，不是加密令牌；payload 中不要放密码、敏感资料或不必要的个人信息。
- access token 无状态、短时有效；refresh token 是服务端可撤销的随机凭据，必须哈希后作为 Redis key。
- `LOWER(column) = LOWER(input)` 是应用查询契约；数据库唯一索引是并发竞态下的最后一道兜底。
- HTTP 状态和业务 code 是两层语义：不要只看 HTTP 200，也不要把正常业务失败误认为 HTTP 500。
- 测试 hermetic 的核心是：测试输入、数据库、令牌存储和外部服务都可控，测试不能依赖开发 Redis 中已有数据。
- `DELETED` 是软删除状态；登录对外应按凭据错误处理，避免账号枚举。

\n