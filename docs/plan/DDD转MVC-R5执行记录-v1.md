# DDD 转 MVC R5 执行记录

## 1. 范围、基线与限制

- 依据：`docs/plan/DDD转MVC重构行动指南-v1.md` R5，以及 `docs/plan/DDD转MVC-R4执行记录-v1-review.md` 第 5 节。
- 本轮仅迁移 `auth`、`user`、`admin`，不重做 R0-R4，不进入 R6。
- 基线 HEAD：`a641be60347a9a236e26d4e944576318da0d47a7`。保留所有既有未提交改动、评审文档和用户资产，不执行整仓 reset/clean，不自动 commit/push。
- 当前权限不能写入 `.git/index.lock`，因此使用文件系统移动而不是 `git mv`；未写入 Git 索引。旧路径删除、新路径未跟踪的状态属于当前未提交迁移状态。
- 未创建账号、修改密码、启动容器或共享服务、安装依赖、修改 Maven ACL/settings、调用真实模型或改变环境。

## 2. 完整 Java 移动清单

### auth（19 个）

| 原路径 | 新路径 |
| --- | --- |
| `app/backend/src/main/java/com/jiyu/auth/application/AuthAuditService.java` | `app/backend/src/main/java/com/jiyu/auth/service/AuthAuditService.java` |
| `app/backend/src/main/java/com/jiyu/auth/application/AuthRateLimitStore.java` | `app/backend/src/main/java/com/jiyu/auth/store/AuthRateLimitStore.java` |
| `app/backend/src/main/java/com/jiyu/auth/application/AuthService.java` | `app/backend/src/main/java/com/jiyu/auth/service/AuthService.java` |
| `app/backend/src/main/java/com/jiyu/auth/application/ConsoleEmailSender.java` | `app/backend/src/main/java/com/jiyu/auth/mail/ConsoleEmailSender.java` |
| `app/backend/src/main/java/com/jiyu/auth/application/EmailSender.java` | `app/backend/src/main/java/com/jiyu/auth/mail/EmailSender.java` |
| `app/backend/src/main/java/com/jiyu/auth/application/RefreshTokenStore.java` | `app/backend/src/main/java/com/jiyu/auth/store/RefreshTokenStore.java` |
| `app/backend/src/main/java/com/jiyu/auth/application/VerificationCodeCheck.java` | `app/backend/src/main/java/com/jiyu/auth/store/VerificationCodeCheck.java` |
| `app/backend/src/main/java/com/jiyu/auth/application/VerificationCodeService.java` | `app/backend/src/main/java/com/jiyu/auth/service/VerificationCodeService.java` |
| `app/backend/src/main/java/com/jiyu/auth/application/VerificationCodeStore.java` | `app/backend/src/main/java/com/jiyu/auth/store/VerificationCodeStore.java` |
| `app/backend/src/main/java/com/jiyu/auth/domain/CodePurpose.java` | `app/backend/src/main/java/com/jiyu/auth/enums/CodePurpose.java` |
| `app/backend/src/main/java/com/jiyu/auth/infrastructure/storage/AuthRedisKeys.java` | `app/backend/src/main/java/com/jiyu/auth/store/AuthRedisKeys.java` |
| `app/backend/src/main/java/com/jiyu/auth/infrastructure/storage/InMemoryAuthRateLimitStore.java` | `app/backend/src/main/java/com/jiyu/auth/store/InMemoryAuthRateLimitStore.java` |
| `app/backend/src/main/java/com/jiyu/auth/infrastructure/storage/InMemoryRefreshTokenStore.java` | `app/backend/src/main/java/com/jiyu/auth/store/InMemoryRefreshTokenStore.java` |
| `app/backend/src/main/java/com/jiyu/auth/infrastructure/storage/InMemoryVerificationCodeStore.java` | `app/backend/src/main/java/com/jiyu/auth/store/InMemoryVerificationCodeStore.java` |
| `app/backend/src/main/java/com/jiyu/auth/infrastructure/storage/RedisAuthRateLimitStore.java` | `app/backend/src/main/java/com/jiyu/auth/store/RedisAuthRateLimitStore.java` |
| `app/backend/src/main/java/com/jiyu/auth/infrastructure/storage/RedisRefreshTokenStore.java` | `app/backend/src/main/java/com/jiyu/auth/store/RedisRefreshTokenStore.java` |
| `app/backend/src/main/java/com/jiyu/auth/infrastructure/storage/RedisVerificationCodeStore.java` | `app/backend/src/main/java/com/jiyu/auth/store/RedisVerificationCodeStore.java` |
| `app/backend/src/main/java/com/jiyu/auth/web/AuthController.java` | `app/backend/src/main/java/com/jiyu/auth/controller/AuthController.java` |
| `app/backend/src/main/java/com/jiyu/auth/web/AuthDtos.java` | `app/backend/src/main/java/com/jiyu/auth/dto/AuthDtos.java` |

`auth/config/AdminAccountInitializer.java`、`AdminProperties.java`、`AuthPropertiesConfiguration.java`、`AuthSecurityProperties.java` 是 R1 已归位配置，本轮保留不重复迁移；`common.security` 与 `common.web` 未动。

### user（5 个）

| 原路径 | 新路径 |
| --- | --- |
| `app/backend/src/main/java/com/jiyu/user/application/UserAccountService.java` | `app/backend/src/main/java/com/jiyu/user/service/UserAccountService.java` |
| `app/backend/src/main/java/com/jiyu/user/domain/UserRole.java` | `app/backend/src/main/java/com/jiyu/user/enums/UserRole.java` |
| `app/backend/src/main/java/com/jiyu/user/domain/UserStatus.java` | `app/backend/src/main/java/com/jiyu/user/enums/UserStatus.java` |
| `app/backend/src/main/java/com/jiyu/user/infrastructure/persistence/UserDO.java` | `app/backend/src/main/java/com/jiyu/user/entity/UserDO.java` |
| `app/backend/src/main/java/com/jiyu/user/infrastructure/persistence/UserMapper.java` | `app/backend/src/main/java/com/jiyu/user/mapper/UserMapper.java` |

### admin（9 个）

| 原路径 | 新路径 |
| --- | --- |
| `app/backend/src/main/java/com/jiyu/admin/application/AdminOverviewService.java` | `app/backend/src/main/java/com/jiyu/admin/service/AdminOverviewService.java` |
| `app/backend/src/main/java/com/jiyu/admin/application/AdminUserService.java` | `app/backend/src/main/java/com/jiyu/admin/service/AdminUserService.java` |
| `app/backend/src/main/java/com/jiyu/admin/infrastructure/persistence/AdminOverviewMapper.java` | `app/backend/src/main/java/com/jiyu/admin/mapper/AdminOverviewMapper.java` |
| `app/backend/src/main/java/com/jiyu/admin/infrastructure/persistence/AdminOverviewRow.java` | `app/backend/src/main/java/com/jiyu/admin/projection/AdminOverviewRow.java` |
| `app/backend/src/main/java/com/jiyu/admin/infrastructure/persistence/AdminUserPageRow.java` | `app/backend/src/main/java/com/jiyu/admin/projection/AdminUserPageRow.java` |
| `app/backend/src/main/java/com/jiyu/admin/web/AdminOverviewController.java` | `app/backend/src/main/java/com/jiyu/admin/controller/AdminOverviewController.java` |
| `app/backend/src/main/java/com/jiyu/admin/web/AdminUserController.java` | `app/backend/src/main/java/com/jiyu/admin/controller/AdminUserController.java` |
| `app/backend/src/main/java/com/jiyu/admin/web/AdminOverviewDtos.java` | `app/backend/src/main/java/com/jiyu/admin/dto/AdminOverviewDtos.java` |
| `app/backend/src/main/java/com/jiyu/admin/web/AdminUserDtos.java` | `app/backend/src/main/java/com/jiyu/admin/dto/AdminUserDtos.java` |

共移动 33 个主代码 Java 文件；各模块 `package-info.java` 留在模块根包。

## 3. 测试、调用方和 XML 引用清单

- `app/backend/src/main/java/com/jiyu/auth/config/AdminAccountInitializer.java`：更新 user Service/entity/mapper/enum FQCN，配置行为不改。
- `app/backend/src/main/java/com/jiyu/interaction/service/MeService.java`、`interaction/controller/MeController.java`、`community/service/*Service.java`：更新 auth/user FQCN，保留原跨模块调用关系。
- `app/backend/src/main/java/com/jiyu/user/mapper/UserMapper.java`：更新 admin projection、community enum、user entity/enum 引用。
- `app/backend/src/main/java/com/jiyu/admin/service/AdminOverviewService.java`、`AdminUserService.java`：更新 mapper/projection/DTO/entity/enum 引用。
- 测试路径同步：`app/backend/src/test/java/com/jiyu/user/mapper/UserMapperIntegrationTest.java`、`app/backend/src/test/java/com/jiyu/auth/store/AuthRedisKeysTest.java`、`app/backend/src/test/java/com/jiyu/auth/store/InMemoryAuthStoreConcurrencyTest.java`；其余 `AuthIntegrationTest`、`AccountIntegrationTest`、`AdminUserIntegrationTest`、`AdminAccountInitializerTest` 更新完整类名，断言和测试行为不变。
- XML：`app/backend/src/main/resources/mapper/user/UserMapper.xml`、`app/backend/src/main/resources/mapper/admin/AdminOverviewMapper.xml` 仅更新 namespace、projection type 与 `javaType`；SQL、字段、条件、排序、结果映射和构造器参数顺序保持不变。
- 全局扫描 `app/backend/src/main`、`src/test`、`scripts` 未发现旧的 `com.jiyu.(auth|user|admin).(web|application|domain|infrastructure...)` FQCN 或旧包声明。

## 4. 行为不变项与静态证据

- `common.security`、`common.web` 未迁移或改写；RS256 签名、claims 校验、刷新轮换/吊销、限流、验证码次数/冷却/惩罚、反枚举、禁用账号、强制改密、方法级与 URL 级权限保持。
- auth Store 接口、内存实现、Redis 实现和 `AuthRedisKeys` 统一归 `auth.store`；EmailSender/ConsoleEmailSender 归 `auth.mail`；profile 条件装配和 Bean 关系保持。
- UserMapper 与 admin projection 的 Java/XML 引用已同步；DTO、HTTP 路由、错误码、日志、密码流程、Redis key、数据库结构和 SQL 未改。
- 本轮移动的 33 个 Java 主体在移动时以原文件快照比对，去除 package/import 并归一化 FQCN 后 `33/33` 一致；UserMapper/AdminOverview XML 的 FQCN 归一化检查通过。
- `git diff --check` 退出码 0，仅保留既有 LF/CRLF 提示；当前 Git 暂存路径为 0。

## 5. 命令与测试结果（分层记录）

环境：Windows，cwd `E:\projectfamily\web-project\robotdemo1`；Maven 本地仓库为 `E:\apache-maven-3.9.11\mvn_repo`。本轮未改变 ACL、settings、仓库或共享服务。

### 编译证据

- `mvn -q -DskipTests compile`：通过。
- 最终 `mvn clean verify` 的 clean、主代码编译（185 个 Java）和 testCompile（26 个 Java）均通过。

### 自动化测试尝试

按指南执行：

```text
mvn -q -Dtest=AuthIntegrationTest,AccountIntegrationTest,AdminUserIntegrationTest,UserMapperIntegrationTest,AuthRedisKeysTest,InMemoryAuthStoreConcurrencyTest,JwtTokenProviderTest,GlobalExceptionHandlerTest test
```

初次 testCompile 发现旧测试包声明，已仅将 3 个测试类归位到 `user.mapper`/`auth.store` 并重跑。重跑已通过 testCompile，但 Surefire 尚未执行用例，即因无法写入：

```text
E:\apache-maven-3.9.11\mvn_repo\org\apache\maven\surefire\surefire-junit-platform\3.5.3\surefire-junit-platform-3.5.3.pom.lastUpdated
```

返回 `Access denied`。因此本轮没有可报告的测试用例数、Failures、Errors 或 Skipped；未将 R4 审核方的 `113/0/0/0` 结果计入 R5。

### 最终验收尝试

```text
mvn clean verify
```

执行到 Surefire provider 解析时以同一 tracking file 权限错误退出 1；clean、compile、testCompile 已完成，测试未执行。未使用提权、换仓库、修改 ACL 或安装依赖绕过阻塞。

## 6. 推荐阅读顺序与待验项

推荐顺序：行动指南 R5 → R4 审核记录第 5 节 → 本记录第 4、5 节 → `auth/config` 与 `common.security/common.web` → `auth/enums` → `auth/store`/`auth/mail` → `user/enums`/`entity`/`mapper` → `admin/projection`/`mapper` → DTO → service → controller → UserMapper/Admin XML → 调用方与测试。

待验项：Maven Surefire provider 的本地仓库权限或可用仓库恢复后，需重新执行上述 8 类定向测试和完整 `mvn clean verify`，再记录真实测试数量及匿名/本人/他人/管理员/禁用/强制改密矩阵覆盖。当前没有真实 Redis、真实邮件、浏览器、外部模型或共享服务证据，不作通过推断。

R5 到此停止，等待 Claude 审核；不进入 R6，不自动提交或推送。
