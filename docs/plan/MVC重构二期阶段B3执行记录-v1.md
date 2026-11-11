# MVC 重构二期阶段 B3 执行记录 v1

> 日期：2026-11-10。仅执行本会话明确指定的 B3：AI 同步模型调用移出数据库事务。HEAD 为 `331f24dd2c67972d05df9cdb41d83b9b839cc287`，阶段 A/B1/B2 为既有未提交成果，用户提供其已审核基线 126/0/0/0。本记录不代替 Claude 审核，不进入 C 阶段，不 commit/push。

## 1. 事务前后流程

| 路径 | 修改前 | 修改后 |
| --- | --- | --- |
| 已有会话同步发消息 | `sendMessage` 的整体 `@Transactional(noRollbackFor=BizException.class)` 包含准备、模型调用、落库，远程等待期间占用事务连接 | 事务 1 执行并提交 `prepareCall` → 事务外调用 `chatModel.call` 并处理响应 → 事务 2 写助手消息、touch 会话、SUCCESS 日志；模型失败分支仅以短事务写 FAILED 日志，抛原业务异常 |
| 新建会话带首条消息 | `createSession` 整体事务包裹插入和自调用 `sendMessage`，首条模型调用仍在该事务内 | 短事务校验产品上下文、插入并提交会话 → 事务外调用 `sendMessage` → 返回原 SessionDetail |
| 新建会话不带消息 | 只插入会话和读取详情 | 仅插入事务和详情读取，不调用模型 |
| 流式消息、删除等 | 原注解和既有回调短事务 | 本轮不改 |

复用现有 `PlatformTransactionManager` 创建 `TransactionTemplate`，不加依赖、不拆类；`PreparedCall` 使用已取出的 MyBatis DO/Prompt/检索结果快照，没有懒加载实体读取。检索内容、SQL、配额校验及扣减顺序仍由原 `prepareCall` 决定，不改检索或配额规则。

## 2. 完整文件清单与阅读顺序

本轮仅修改/新增以下四个文件：

1. `app/backend/src/main/java/com/jiyu/ai/service/AiService.java`：仅 `createSession`、`sendMessage` 的事务边界；先看会话先提交，再看准备事务、远程等待、结果事务及失败日志。其他方法包含流式实现保持原文。
2. `app/backend/src/test/java/com/jiyu/ai/AiTestConfiguration.java`：FakeChatModel 新增同步调用事务状态列表、只读 getter、调用时采样及 clear 时重置；固定回复、失败探针与 stream 均不改。
3. `app/backend/src/test/java/com/jiyu/ai/AiIntegrationTest.java`：仅新增三条测试、必要 import 和测试数据清理；原测试方法/断言保留。测试用 `NOT_SUPPORTED` 关闭继承的外层测试事务，避免把测试事务当成真实 Controller 入口行为。
4. `docs/plan/MVC重构二期阶段B3执行记录-v1.md`：本记录。

没有修改 HTTP、DTO、SSE 事件、Mapper/XML、POM、数据库结构/迁移、应用配置、Redis 键、前端业务或阶段 A/B1/B2 文档/审核结论。既有未提交业务改动与用户资产保留。

## 3. 新增测试与覆盖

- `synchronousSendCallsModelOutsideTransaction`：已有会话发送，FakeChatModel 同步 call 状态严格为 `[false]`；返回固定回复，SUCCESS 日志落库。
- `firstMessageCallsModelOutsideTransaction`：createSession 首条消息同步 call 状态严格为 `[false]`；返回详情有用户/助手两条消息，助手回复不变。
- `modelFailureCommitsUserMessageAndLogIncludingFirstMessage`：分别执行已有会话失败和首条消息失败；两次调用状态严格为 `[false, false]`，会话均保留、各一条 USER、无 ASSISTANT、FAILED/NETWORK_ERROR 日志均存在，额度累计两次。

新增测试的断言在无外层测试事务下通过 JDBC 读取已提交数据；finally 清理本测试用户、会话与日志。原有长度错误、配额/输入校验、检索/引用、上下文、权限/正文隔离、流式成功/中断/配额/partial 等测试保留，不以替身测试声称真实模型或真实连接取消 E2E 完成。

## 4. 命令与测试结果

执行目录为仓库根 `E:/projectfamily/web-project/robotdemo1`。

- 首次未引用逗号的 `-Dtest` 被 PowerShell 参数解析拒绝，Maven 未启动；随后为整个参数加单引号重跑。
- `mvn -q -f app/backend/pom.xml '-Dtest=AiIntegrationTest,AiConfigurationGuardTest' test`：exit 0；AiIntegrationTest 25/0/0/0，AiConfigurationGuardTest 1/0/0/0，总计 26/0/0/0。
- `mvn -q -f app/backend/pom.xml clean verify`：exit 0；24 份 Surefire XML 报告合计 **129 tests / 0 failures / 0 errors / 0 skipped**（原 126 条 + 新增 3 条）。
- `git diff --check`：exit 0，保留既有 LF/CRLF 提示；暂存区为空。

环境：Windows PowerShell、Java 21、Spring Boot 3.4.5、现有本机 PostgreSQL 18.6 `jiyu_test`，test profile；Flyway 验证 25 份脚本，schema V25，无迁移执行。模型为 FakeChatModel，无外网模型调用；本轮未改 ACL、Maven settings/仓库或安装依赖。定向测试实际可运行，未复现历史 Surefire 权限阻塞。

最终测试来源：`app/backend/target/surefire-reports/TEST-*.xml`；只以本轮 clean 之后的报告求和，不累加定向运行报告。完整类名均以 `com.jiyu` 为前缀，下表列出 24 份报告；失败/错误/跳过全部为 0。

| 报告类（相对 com.jiyu） | tests |
| --- | ---: |
| account.AccountIntegrationTest | 5 |
| admin.AdminUserIntegrationTest | 3 |
| ai.AiConfigurationGuardTest | 1 |
| ai.AiIntegrationTest | 25 |
| architecture.MvcArchitectureTest | 5 |
| auth.AdminAccountInitializerTest | 1 |
| auth.AuthIntegrationTest | 9 |
| auth.store.AuthRedisKeysTest | 1 |
| auth.store.InMemoryAuthStoreConcurrencyTest | 2 |
| cart.CartConcurrencyIntegrationTest | 1 |
| cart.CartIntegrationTest | 3 |
| common.security.JwtTokenProviderTest | 6 |
| common.web.GlobalExceptionHandlerTest | 6 |
| community.AdminContentIntegrationTest | 2 |
| community.CommunityIntegrationTest | 7 |
| community.ContentAuthorResolverTest | 1 |
| intent.PurchaseIntentIntegrationTest | 4 |
| interaction.InteractionIntegrationTest | 8 |
| media.MediaIntegrationTest | 16 |
| order.AdminOrderIntegrationTest | 3 |
| order.OrderIntegrationTest | 11 |
| product.AdminProductIntegrationTest | 4 |
| product.ProductIntegrationTest | 3 |
| user.mapper.UserMapperIntegrationTest | 2 |

全量命令控制台日志仅保存在系统临时目录 `jiyu-b3-clean-verify.log`，不纳入仓库，也不原样外发。保留原有测试环境提示（如 Flyway 对 PostgreSQL 18 的支持版本提醒），本轮不为其改依赖或环境。

## 5. 行为差异、兼容影响与风险

- 模型失败时已提交会话和用户消息保留，失败日志独立提交，不插入助手消息；首次失败不会返回成功详情，调用方仍收到原业务错误，用户可以通过原会话列表找到会话后重试。这符合本轮明确要求及原 BizException 不回滚意图。
- 校验/配额检查在事务 1 的用户消息插入之前；失败不写入用户消息。产品上下文校验在会话插入前，不存在时不建会话。
- 事务拆分后，在模型等待期间其他请求能看到已提交的用户消息；请求间并发/删除可能在事务之间发生。本轮不新增锁、幂等或配额并发策略，不夹带解决原有并发问题。
- 模型成功后的助手消息、touch 和 SUCCESS 日志在同一短事务中原子提交；该事务发生数据库故障会回滚，不承诺补偿已消费的配额或远程调用。数据库故障/进程在两事务之间退出、真实慢模型连接占用量尚未做故障注入或性能实测。
- TransactionTemplate 使用默认 REQUIRED；本次已检查 Controller 无外层事务、createSession 已去掉整体事务。今后若其他代码从自己的长事务调用 sendMessage，会加入调用方事务，必须重新评估；本轮不引入全局事务传播策略变更。
- 流式方法和回调全文不改，原 partial/incomplete、取消、配额、错误事件逻辑不动；本次没有新增流式长事务，也不声称消除其既有同步订阅情形的事务风险。

完成后停止，等待 Claude 审核，不进入 C 阶段。
