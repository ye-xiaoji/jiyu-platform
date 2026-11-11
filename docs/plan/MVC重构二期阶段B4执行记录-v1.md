# MVC 重构二期阶段 B4 执行记录 v1

日期：2026-11-11。执行前 HEAD：`06f7d58b55b3a719e8a4ad53d70760dd855137db`。

本轮仅实施 B4，保留 E1 尚未提交的媒体引用、服务调用、测试、V27 及文档更新；未 stage、commit 或 push。本文记录执行事实，等待 Claude 审核，不自评通过。

## 1. 范围与行为边界

- 四个内存 Store 移到测试源集，包名、存储算法和断言不变；只移除 Spring `@Component`、`@Profile("test")` 及相应 import。
- 控制器统一用户 ID 解析；端点、校验、鉴权注解、DTO、响应封装与安全链不变。
- 仅抽取直接 IPage 记录映射；排序 SQL、分页字段和空页行为保持。没有跨模块 Mapper 边界改造或新数据库修改。
- 既有 145 条测试保留，新增 4 条工具单测。没有改动 E1 测试断言或其他既有测试主体。

## 2. 完整移动清单及 Bean 装配

以下路径均以 `app/backend/src/` 为前缀：

| 原位置 | 新位置 |
| --- | --- |
| `main/java/com/jiyu/auth/store/InMemoryAuthRateLimitStore.java` | `test/java/com/jiyu/auth/store/InMemoryAuthRateLimitStore.java` |
| `main/java/com/jiyu/auth/store/InMemoryRefreshTokenStore.java` | `test/java/com/jiyu/auth/store/InMemoryRefreshTokenStore.java` |
| `main/java/com/jiyu/auth/store/InMemoryVerificationCodeStore.java` | `test/java/com/jiyu/auth/store/InMemoryVerificationCodeStore.java` |
| `main/java/com/jiyu/ai/store/InMemoryAiQuotaStore.java` | `test/java/com/jiyu/ai/store/InMemoryAiQuotaStore.java` |

新增 `app/backend/src/test/java/com/jiyu/TestStoreConfiguration.java`，使用 `@TestConfiguration(proxyBeanMethods = false)`；四个 `@Bean` 方法均返回对应具体类型，因此接口和具体类型均可按类型注入。

测试上下文装配修改清单：

- `app/backend/src/test/java/com/jiyu/AbstractIntegrationTest.java`：与 `AiTestConfiguration` 一同显式 `@Import`。
- `app/backend/src/test/java/com/jiyu/ai/AiConfigurationGuardTest.java`：独立 SpringBootTest 上下文显式导入。
- `app/backend/src/test/java/com/jiyu/cart/CartConcurrencyIntegrationTest.java`：独立 SpringBootTest 上下文显式导入。

`AiTestConfiguration` 本身保持不变，仍提供 FakeChatModel；`AiQuotaStore` 的测试 Bean 实际为 `InMemoryAiQuotaStore`，接口类型注入由显式配置提供。AI 25 条及配置守卫测试均运行成功。`VerificationCodeTestAccess` 未修改，仍读取同包名的内存验证码实现；账号、认证及内存 Store 并发测试运行成功。所有 Redis Store 的 `@Profile("!test")` 保持原样。

## 3. 当前用户解析替换清单

新增 `app/backend/src/main/java/com/jiyu/common/security/CurrentUser.java`（final 工具类）：

- `optionalId` 对 null、未认证和 Spring 匿名令牌返回 null；已认证用户名仍用 `Long.valueOf` 解析。
- `requireId` 对无可用身份抛 `BizException(ErrorCode.AUTH_REQUIRED)`；非法已认证用户名仍保留数字解析异常。

以下文件均以 `app/backend/src/main/java/com/jiyu/` 为前缀，删除重复私有辅助方法并替换调用：

- `ai/controller/AiController.java`
- `cart/controller/CartController.java`
- `community/controller/CommunityController.java`
- `intent/controller/PurchaseIntentController.java`
- `interaction/controller/InteractionController.java`
- `interaction/controller/MeController.java`
- `order/controller/OrderController.java`
- `product/controller/ProductController.java`

核对结果：原必需身份辅助方法均直接 `Long.valueOf(authentication.getName())`，没有其他错误码分支；原可选身份方法只对 null 放行。正常 HTTP 匿名边界仍由现有安全链处理；新增工具的直接无身份调用按本轮要求返回 AUTH_REQUIRED，不能把原辅助方法描述成已有这一守卫。

## 4. 分页转换替换清单

新增 `app/backend/src/main/java/com/jiyu/common/web/PageResults.java`：`of(IPage<T>, Function<T,R>)` 使用原有 stream/map/toList，保留 current、size、total。

以下文件均以 `app/backend/src/main/java/com/jiyu/` 为前缀，共 10 个 Service、13 处直接转换：

| 文件 | 替换方法 |
| --- | --- |
| `admin/service/AdminUserService.java` | list |
| `ai/service/AiService.java` | listSessions |
| `community/service/AdminContentService.java` | listPosts、listArticles、listComments |
| `community/service/ArticleService.java` | listArticles |
| `community/service/CommentService.java` | listComments |
| `community/service/PostService.java` | listPosts |
| `intent/service/PurchaseIntentService.java` | listMine、adminList |
| `interaction/service/MeService.java` | comments |
| `product/service/AdminProductService.java` | page |
| `product/service/ProductQueryService.java` | page |

保留 OrderService 预先构建 items 的转换、InteractionService 原样传记录、MeService 收藏过滤及 MediaService 自定义 total 等手写场景。E1 在 ArticleService、PostService、MeService 中的既有变更基于工作区内容保留。

对 Service import 作源码引用检查，未发现需删除的无用 import；AdminProductService 的 LambdaQueryWrapper、JsonNodeFactory、RequestValidationException 等仍有实际调用，保留。未执行全仓格式化。

## 5. 新增测试、命令和真实结果

新增文件：

- `app/backend/src/test/java/com/jiyu/common/security/CurrentUserTest.java`：2 条测试，覆盖 null、未认证、匿名令牌、已认证 ID、AUTH_REQUIRED 及非法名称原有解析行为。
- `app/backend/src/test/java/com/jiyu/common/web/PageResultsTest.java`：2 条测试，覆盖记录映射与顺序、分页字段保留、空页不触发 mapper 并保留元数据。

定向命令（从仓库根运行，PowerShell 中整个 `-Dtest` 参数加引号）：

```text
mvn -q -f app/backend/pom.xml -Dtest=CurrentUserTest,PageResultsTest,InMemoryAuthStoreConcurrencyTest,AiIntegrationTest,AiConfigurationGuardTest,AuthIntegrationTest,AccountIntegrationTest,CartConcurrencyIntegrationTest test
```

结果 exit 0，47/0/0/0：CurrentUser 2、PageResults 2、内存 Store 并发 2、AI 25、AI 配置守卫 1、认证 9、账号 5、购物车并发 1。

最终命令：

```text
mvn -q -f app/backend/pom.xml clean verify
```

结果 **exit 0，29 份 Surefire XML，149 tests / 0 failures / 0 errors / 0 skipped**。原 145 条测试加本轮 4 条；没有本轮 Surefire 权限阻塞。

全量分布：账号5、管理员用户3、AI配置1、AI25、架构5、管理员初始化1、认证9、Redis键1、Store并发2、购物车并发1、购物车3、CurrentUser2、JWT6、异常处理6、PageResults2、后台内容2、社区7、作者解析1、SchemaHardening6、购买意向4、互动8、媒体分页2、媒体22、媒体引用2、后台订单3、订单11、后台商品4、商品3、UserMapper2。来源为 `app/backend/target/surefire-reports/TEST-*.xml`。

环境：Java 21；测试连接现有 `jiyu_test` PostgreSQL 18.6，Flyway 校验 27 份迁移、当前 V27，无需执行新迁移；B4 没有新增或修改迁移。AI 使用现有 FakeChatModel，未调用真实模型。

## 6. 静态核对、生产打包与风险

- 对比执行前快照：四个 Store 除删除组件注解/import 外全文一致；既有测试源码仅上述三个装配位置变化，断言不动。
- 生产源码扫描不再包含四个内存 Store 或其引用。
- clean verify 后检查 `app/backend/target/jiyu-backend-0.1.0-SNAPSHOT.jar` ZIP entries：四个内存 Store 及其内部类条目为 0。它们只出现在测试源集/测试类路径。
- `git diff --check` exit 0，仅有既有换行提示；暂存区仍为空。
- 本地执行前源码快照位于 `tmp/b4-before/`，最终命令日志位于 `tmp/b4-clean-verify.log`，仅为本地证据，不提交、不复制日志正文到文档。
- 测试上下文风险：后续新增独立 `@SpringBootTest` 若使用 test profile，需显式导入 Store 测试配置或继承基类；不能恢复生产组件扫描来掩盖缺失装配。
- 打包风险：生产不再提供这些内存实现；不通过 test sources 启动的应用即便误设 test profile，也不应期待它们可用。Redis 实现仍仅在非 test profile 生效。
- 单元/集成与 JAR 条目核对不等于真实 Redis、全站浏览器或生产部署验证；本轮未扩大这些验证范围。

## 7. 推荐阅读顺序及交接

先读四个 Store 的旧→新清单与 TestStoreConfiguration，再看三个上下文导入；之后阅读 CurrentUser 及单测、8 个控制器替换；最后阅读 PageResults 及单测、13 个 Service 调用和最终报告分布。

本轮另有本执行记录一个新增文档；其余 E1 文档、审核结论、用户资产保持。完成后停止，交 Claude 审核；不自动提交或推送，不创建后续阶段任务。
