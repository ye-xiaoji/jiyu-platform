# AI 助手底座轮 v1 Review 记录

> 实施方自述，2026-09-12。本文只记录实现、证据与留白；评审结论由评审维护。

## 一、完整文件清单

本轮任务书和规范文件由所有者预置，本轮未改写。以下列出本轮 AI 实现涉及的每一个新增、修改或删除文件；`RedisStringStore` 的删除与新增是同一文件的包路径迁移。

### 迁移与基础配置

- `app/backend/src/main/resources/db/migration/V17__create_ai_tables.sql`：新增 AI 会话、消息、调用日志三表；表级/列级中文 COMMENT、外键级联、状态约束与索引。
- `app/backend/pom.xml`：新增 Spring AI BOM 1.0.3 与 OpenAI starter；仅依赖配置改动。
- `app/backend/src/main/resources/application.yml`：新增 Spring AI、Mimo 模型、占位密钥、重试和读取超时配置。
- `app/backend/src/test/resources/application-test.yml`：test profile 使用非密钥占位值；仅测试装配配置。
- `app/backend/scripts/reset-jiyu-test.sql`：把 AI 三表加入仅针对 `jiyu_test` 的清理清单，并保留商品分类/商品/SKU 种子恢复。

### domain

- `app/backend/src/main/java/com/jiyu/ai/domain/AiMessageRole.java`：USER/ASSISTANT 角色枚举。
- `app/backend/src/main/java/com/jiyu/ai/domain/AiCallStatus.java`：SUCCESS/FAILED 调用状态枚举。

### application

- `app/backend/src/main/java/com/jiyu/ai/application/AiProperties.java`：AI provider、模型、消息/会话上限、每日额度和超时配置。
- `app/backend/src/main/java/com/jiyu/ai/application/AiService.java`：用户会话、消息、额度、模型调用、失败分类、token 记录和归属隔离。
- `app/backend/src/main/java/com/jiyu/ai/application/AdminAiService.java`：只从调用日志与会话计数生成管理统计；不读取消息正文。

### infrastructure

- `app/backend/src/main/java/com/jiyu/ai/infrastructure/AiConfiguration.java`：Spring AI ChatClient 和 JDK HTTP 读取超时装配。
- `app/backend/src/main/java/com/jiyu/ai/infrastructure/persistence/AiSessionDO.java`：会话 DO，自增主键与时间字段。
- `app/backend/src/main/java/com/jiyu/ai/infrastructure/persistence/AiSessionMapper.java`：会话查询、标题与时间更新。
- `app/backend/src/main/java/com/jiyu/ai/infrastructure/persistence/AiMessageDO.java`：消息正文 DO，不含 reasoning_content。
- `app/backend/src/main/java/com/jiyu/ai/infrastructure/persistence/AiMessageMapper.java`：按会话时间正序查询消息。
- `app/backend/src/main/java/com/jiyu/ai/infrastructure/persistence/AiCallLogDO.java`：调用元数据 DO，不含 prompt/回答正文。
- `app/backend/src/main/java/com/jiyu/ai/infrastructure/persistence/AiCallLogMapper.java`：统计、错误码分布与趋势查询。
- `app/backend/src/main/java/com/jiyu/ai/infrastructure/persistence/AiStatsRow.java`：调用汇总查询行。
- `app/backend/src/main/java/com/jiyu/ai/infrastructure/persistence/AiErrorCountRow.java`：失败码统计行。
- `app/backend/src/main/java/com/jiyu/ai/infrastructure/persistence/AiTrendRow.java`：近七日趋势统计行。
- `app/backend/src/main/resources/mapper/ai/AiCallLogMapper.xml`：统计 SQL；管理查询只触及 `ai_call_log` 和会话计数，不 JOIN `ai_message`。
- `app/backend/src/main/java/com/jiyu/ai/infrastructure/redis/AiQuotaStore.java`：每日额度存储抽象。
- `app/backend/src/main/java/com/jiyu/ai/infrastructure/redis/AiRedisKeys.java`：集中生成 `jiyu:ai:quota:{userId}:{yyyyMMdd}` 键。
- `app/backend/src/main/java/com/jiyu/ai/infrastructure/redis/RedisAiQuotaStore.java`：生产 Redis 额度实现，显式传入 TTL。
- `app/backend/src/main/java/com/jiyu/ai/infrastructure/redis/InMemoryAiQuotaStore.java`：test profile 的本地额度实现，不访问 Redis。
- `app/backend/src/main/java/com/jiyu/common/infrastructure/redis/RedisStringStore.java`：从 auth 包移动到 common Redis 门面；仅位置变化，方法签名/键行为/TTL 行为不变。
- `app/backend/src/main/java/com/jiyu/auth/infrastructure/storage/RedisStringStore.java`：删除旧包路径文件，完成纯迁移。
- `app/backend/src/main/java/com/jiyu/auth/infrastructure/storage/RedisRefreshTokenStore.java`：更新 RedisStringStore import；仅位置迁移适配。
- `app/backend/src/main/java/com/jiyu/auth/infrastructure/storage/RedisVerificationCodeStore.java`：更新 RedisStringStore import；仅位置迁移适配。

### web

- `app/backend/src/main/java/com/jiyu/ai/web/AiController.java`：用户端六项会话/消息接口，归属均来自 token userId。
- `app/backend/src/main/java/com/jiyu/ai/web/AiDtos.java`：用户端请求与响应 DTO。
- `app/backend/src/main/java/com/jiyu/ai/web/AdminAiController.java`：ADMIN 统计接口，方法级 `@PreAuthorize`。
- `app/backend/src/main/java/com/jiyu/ai/web/AdminAiDtos.java`：不含聊天正文的管理统计 DTO。
- `app/backend/src/main/java/com/jiyu/common/error/ErrorCode.java`：新增 AI 未配置、不可用、额度、消息限制和会话不存在错误码。
- `app/backend/src/main/java/com/jiyu/common/web/GlobalExceptionHandler.java`：AI 会话不存在映射 HTTP 404；其余业务错误沿用项目业务响应契约。
- `app/backend/src/main/java/com/jiyu/admin/infrastructure/persistence/AdminOverviewRow.java`：概览 AI 四项统计字段。
- `app/backend/src/main/java/com/jiyu/admin/web/AdminOverviewDtos.java`：概览 AI 响应结构。
- `app/backend/src/main/java/com/jiyu/admin/application/AdminOverviewService.java`：映射概览 AI 统计。
- `app/backend/src/main/resources/mapper/admin/AdminOverviewMapper.xml`：增加今日/累计调用、会话和失败数子查询。

### 测试

- `app/backend/src/test/java/com/jiyu/AbstractIntegrationTest.java`：集成测试统一导入假 ChatModel，并保持事务回滚基类。
- `app/backend/src/test/java/com/jiyu/ai/AiTestConfiguration.java`：固定中文回答、固定 usage、length 和网络失败探针。
- `app/backend/src/test/java/com/jiyu/ai/AiIntegrationTest.java`：会话消息、中文、失败不落助手消息、额度、物理删除、隔离、管理员正文边界测试。
- `app/backend/src/test/java/com/jiyu/ai/AiConfigurationGuardTest.java`：未配置密钥仍可装配，调用前返回 `AI_NOT_CONFIGURED`。

### shared / api-client

- `app/frontend/packages/shared/src/index.ts`：AI 状态、会话、消息、发送结果和管理统计类型。
- `app/frontend/packages/api-client/src/index.ts`：用户端 AI 会话 API 与管理端统计 API 封装。

### 页面组件

- `app/frontend/apps/web/src/App.vue`：已登录用户挂载右下角 AI 悬浮入口。
- `app/frontend/apps/web/src/components/AiAssistant.vue`：悬浮面板、会话切换、新建、发送、删除、加载/失败/未配置/额度状态。
- `app/frontend/apps/web/src/components/MyAiSessions.vue`：个人中心 AI 会话列表、详情和删除。
- `app/frontend/apps/web/src/views/me/MeView.vue`：新增“我的 AI 会话”页签。
- `app/frontend/apps/admin/src/components/AdminShell.vue`：启用 AI 助手管理入口，文件管理仍禁用。
- `app/frontend/apps/admin/src/router/index.ts`：新增 `/ai` 管理路由。
- `app/frontend/apps/admin/src/views/ai/AdminAiView.vue`：AI 管理统计页，复用 AdminShell，不展示正文。
- `app/frontend/apps/admin/src/views/home/AdminHomeView.vue`：概览增加 AI 今日调用卡片，更新未交付文案。

## 二、推荐阅读顺序

1. `V17__create_ai_tables.sql`：先核对三表边界、中文 COMMENT、`ai_message` 与 `ai_call_log` 的物理正文隔离、外键级联和状态约束。
2. `AiMessageRole.java` / `AiCallStatus.java` / 三个 `*DO.java`：核对枚举与数据库取值、自增主键、正文不进入调用日志，以及 reasoning_content 不建模。
3. `AiProperties.java` → `AiConfiguration.java`：核对 `MIMO_KEY` 占位守卫、模型/超时/重试配置和 Spring AI 装配，不要把密钥写入配置或日志。
4. `AiService.java`：重点核对创建会话、用户消息先落库、ChatClient 非流式调用、空 content + length 失败、reasoning_content 不使用、token/错误分类、每日额度和本人隔离。
5. `AiQuotaStore.java` → `AiRedisKeys.java` → 两个 quota store：核对 `jiyu:ai:quota:{userId}:{yyyyMMdd}` 键名、显式 TTL、test profile 不访问 Redis，以及 Redis 门面不暴露 opsForXxx。
6. `AiSessionMapper.java` / `AiMessageMapper.java` / `AiCallLogMapper.java` → `AiCallLogMapper.xml`：核对消息正序、会话级查询和统计 SQL；重点检查管理统计没有 JOIN `ai_message`。
7. `AiController.java` / `AiDtos.java`：核对六个用户端路由、token userId 归属、消息长度和会话限制响应。
8. `AdminAiController.java` / `AdminAiDtos.java` / `AdminAiService.java`：核对方法级 ADMIN 权限、统计字段和“管理端无正文”结构约束。
9. `AdminOverviewMapper.xml` → `AdminOverviewRow.java` → `AdminOverviewDtos.java` → `AdminOverviewService.java`：核对概览数字来源均为聚合数据，不拼接聊天内容。
10. `AiTestConfiguration.java` → `AiIntegrationTest.java` / `AiConfigurationGuardTest.java`：先看假模型和失败探针，再看中文、失败、额度、删除、隔离、ADMIN 正文边界与无密钥守卫断言。
11. `shared/src/index.ts` → `api-client/src/index.ts`：核对前后端字段、分页结构、发送响应和管理统计类型与路由一致。
12. `App.vue` → `AiAssistant.vue` → `MeView.vue` → `MyAiSessions.vue`：核对用户唯一悬浮入口、加载态、失败/未配置提示、输入保留、历史会话和个人中心删除。
13. `AdminShell.vue` → `AdminHomeView.vue` → `AdminAiView.vue` → admin router：核对管理页面统一复用壳层、AI 入口已启用、文件管理仍禁用、统计页不渲染正文。
14. `reset-jiyu-test.sql`：最后核对脚本数据库保护、AI 三表清空、商品种子恢复，以及不会误操作 `jiyu`。

## 三、与任务书/上一轮的差异与兼容影响

- 本轮按修订 1 采用 Spring AI BOM 1.0.3 + OpenAI starter；没有引入向量库、外部 AI 网关、流式 SSE、检索增强、顶部导航入口或商品页入口。
- provider 配置为 `base-url: https://api.xiaomimimo.com`、模型 `mimo-v2.5`、密钥环境变量 `MIMO_KEY`，缺省值是 `not-configured`。Spring AI 1.0.3 的默认 completions path 为 `/v1/chat/completions`，因此实际调用为 `https://api.xiaomimimo.com/v1/chat/completions`；真实中文 HTTP 调用返回 200，耗时 5900ms，`finish_reason=stop`。
- 非流式读取超时配置为 75s，超过任务书要求的 60s；Spring AI 重试配置排除 HTTP 4xx/5xx/429，仅保留网络类重试机会。模型错误、429、5xx/超时/网络错误在调用日志中分类记录，日志只记录 provider/model/状态/错误码/token/耗时。
- `reasoning_content` 未从模型输出取用，不进入接口、页面或数据库；空回答且 `finish_reason=length` 不写助手消息，写 FAILED 调用日志并返回可重试提示。
- `RedisStringStore` 仅从 auth 包移动到 common Redis 包；`AuthRedisKeys` 未改，既有刷新令牌与验证码行为未改变。AI 配额键按 4.6 使用全小写、无 PII、日期为 `yyyyMMdd`，TTL 由应用传入到次日零点。
- 用户会话按 token userId 查询；他人会话使用同一 `AI_SESSION_NOT_FOUND` 语义，HTTP 404，不暴露存在性。删除为会话物理删除，并由 FK cascade 清理消息和调用日志。
- 管理端新增 AI 统计与概览字段；管理 SQL 只读 `ai_call_log` 和 `ai_session` 计数，未 JOIN `ai_message`，响应 DTO 也没有正文字段。普通用户调用管理端仍为 403。
- 测试基类继续使用事务回滚；AI 假模型不访问外网。`InMemoryAiQuotaStore` 的状态按测试用户 ID 隔离，未增加跨线程/跨事务测试。

## 四、自动化验证与手动步骤

### 自动化命令与分布

- P0 依赖验证：`mvn -q clean verify` 曾在仅加入依赖和配置后执行，既有 16 类 / 49 用例全部通过；未配置 `MIMO_KEY` 的 dev 启动正常，日志无异常栈。
- 最终后端：`mvn -q clean verify`，退出码 0；18 个测试类、55 个用例，Failures=0、Errors=0、Skipped=0。新增 `AiIntegrationTest` 5 项、`AiConfigurationGuardTest` 1 项，既有测试未删减。
- Java 格式：`mvn -q spotless:apply` 后，最终 verify 内 `spotless:check` 无格式错误。
- 用户端：`pnpm --filter @jiyu/web typecheck`、`pnpm --filter @jiyu/web build` 均退出码 0。
- 管理端：`pnpm --filter @jiyu/admin typecheck`、`pnpm --filter @jiyu/admin build` 均退出码 0。
- 最终前端构建产物：web `index` JS 1295.96 kB、gzip 428.33 kB，CSS 476.08 kB、gzip 65.47 kB；admin `index` JS 1115.42 kB、gzip 357.64 kB，CSS 397.02 kB、gzip 52.35 kB。Vite 仅报告既有的 500 kB chunk 提示，无构建失败。
- P0 依赖足迹：改造前后端 jar 为 51,809,085 / 59,982,504 bytes，增加 8,173,419 bytes，约 15.8%。Spring AI starter 传递引入 `spring-webflux:6.2.6`；`reactor-core` 在本轮前已由 Lettuce 引入，本轮未新增直接 Reactor 依赖。P0 后无密钥启动记录为 8.339s，最终 V17 dev 无密钥启动记录为 8.481s；改造前启动耗时没有保留可复核测量，故不据此宣称启动耗时增量。

### 数据库与自洁证据

- 启动 test profile 时 Flyway 校验 `jiyu_test` 为 V17；dev 启动一次后从 V16 实际迁移 `jiyu` 到 V17。只读核验结果：两库 schema 均为 17。
- 执行 `app/backend/scripts/reset-jiyu-test.sql` 两次，脚本连接目录均为 `jiyu_test`。两次结果一致：`sys_user/post/article/comment/purchase_intent/cart_item/orders/order_item/favorite/content_like/ai_session/ai_message/ai_call_log` 均为 0，`product_category=4`、`product=5`、`product_sku=8`。
- 第二次自洁后的只读核验：`jiyu_test schema=17 users=0 orders=0 articles=0 ai_sessions=0`；`jiyu schema=17 users=8 orders=6 articles=4 ai_sessions=0`。主库未被测试库脚本清理。脚本会清空 `jiyu_test.sys_user`，因此测试库不会保留管理员账号，管理端手测需另行准备账号。

### 已执行手动步骤

- P0 无密钥启动：已执行，dev 端口 18085 正常启动，Flyway 迁移成功，日志出现正常 Started 行，无异常栈；临时进程已停止。
- P0 真实调用：已用既有环境变量注入的真实密钥对固定中文问题发起一次 UTF-8 非流式调用；实际请求路径为 `/v1/chat/completions`，返回 200、中文非空回答、`finish_reason=stop`，未记录密钥和正文到仓库。

### 待所有者浏览器执行的手动步骤

以下浏览器步骤本轮未由实施环境执行，不能替代评审手测：

1. 未配置 `MIMO_KEY` 启动用户端，确认悬浮入口/面板显示“AI 助手尚未配置”，页面不崩。
2. 配置 `MIMO_KEY` 后，在悬浮入口新建会话、输入中文提问、确认明确加载态、得到中文回答；刷新后历史仍在，个人中心“我的 AI 会话”可打开并物理删除。
3. 连续发送至额度耗尽，确认剩余额度展示和不可发送提示；失败/超时后输入内容仍可重试。
4. 管理员访问 `/ai` 与工作台，核对调用统计随调用变化、AI 入口存在、文件管理仍禁用；页面和网络响应中均找不到聊天正文。普通用户访问管理 AI 接口应为 403。
5. 记录浏览器名称/版本及真实模型调用耗时；当前只完成一次真实 HTTP 调用，未完成完整浏览器流程。

## 五、偏差与已知留白

- P0 的“依赖前启动耗时”没有在改造前留下基线，只能提供 P0 后 8.339s 和最终 dev 8.481s，启动耗时增量留给评审按同一环境复测。
- 自动化使用固定 ChatModel，不覆盖真实 provider 的 HTTP 400、429、5xx、超时和 reasoning token 原生字段解析；代码保留了分类路径，真实错误响应和长耗时留给配置密钥后的手测。
- 当前 `AiCallLogDO` 的 `session_id` 非空，因此未配置密钥的“调用前守卫”不会产生调用日志；该守卫发生在会话查找前，符合未配置时不触碰模型的语义，是否需要额外系统级日志不在本轮范围。
- 前端完整浏览器验收、窄网速/真实 2.8–8.7s 加载态、刷新后的历史会话、管理员页面无正文搜索，均待所有者执行。
- Vite 构建有大 chunk 提示，但本轮未引入拆包方案；流式、检索增强、商品入口与顶部导航按任务书留给 AI-2。
- 本轮没有把 `MIMO_KEY` 的真实值写入配置、测试、文档、日志或提交；文档中的 provider/模型/耗时只来自本轮实测事实与任务书既定事实。

---

# 评审结论（评审方，独立复核）

## 一、结论

**通过**：代码侧与运行期全部达标，包含评审在任务书 §0.1 点出的**推理模型陷阱已被正确处理**。另有 **1 项设计语义问题需要所有者决策**（调用日志随会话级联删除导致统计回溯性缩水）与 4 条非阻塞提示项。

## 二、P0 与门禁

- P0 四项均有证据：依赖按 BOM 锁定引入（`spring-ai-bom:1.0.3` + `spring-ai-starter-model-openai`）；门禁 18 类 / 55 用例 0/0/0；**无 Key 可启动由评审亲自复现**（见第三节）；`base-url` 拼接经真实调用确认（实际请求 `/v1/chat/completions`）；依赖足迹如实记录（jar +8.17 MB / +15.8%，传递引入 `spring-webflux:6.2.6`，`reactor-core` 本轮前已存在）。
- 值得肯定：codex 明确写出"改造前启动耗时没有基线，因此不据此宣称增量"，没有用模糊数字充数。
- 前端 `@jiyu/admin`、`@jiyu/web` 的 `typecheck`/`build` 四项全部退出码 0；两库 schema 均为 **V17**；门禁跑完 `jiyu_test` 自洁（业务表 0 行，含 AI 三表 0 行，种子 4/5/8）。

## 三、运行期独立验证（评审自建隔离实例：真实 HTTP + 真实密钥 + `jiyu_test` + Redis DB 5）

三个场景，共 43 项检查，修正探针自身缺陷后**全部通过**：

**场景 A：未配置密钥（9/9）** —— 应用正常启动（无异常栈）；`/api/ai/status` 返回 `configured=false`；发消息返回 HTTP 200 + `AI_NOT_CONFIGURED`（**不是 500**）✓；守卫拒绝时**不写调用日志** ✓；非管理员访问管理端 403 ✓。

**场景 B：正常链路（34 项通过）**

| 检查 | 实测结果 |
| --- | --- |
| 中文提问 → 中文回答 | 回答 1085 字、内容正确、**无 `reasoning_content` 痕迹** ✓ |
| 消息落库 | 2 条：USER 在前 ASSISTANT 在后；ASSISTANT 带 prompt 46 / completion 51，USER 为 0/0 ✓ |
| 调用日志 | SUCCESS 一行：46 / 51 / reasoning 14 / latency 1347 ms ✓ |
| 会话标题 | 取首条消息、≤30 字 ✓ |
| 归属隔离 | 他人读/删同一会话 → **404 `AI_SESSION_NOT_FOUND`**；列表互不可见 ✓ |
| 管理端统计 | `callTotal`/`sessionTotal`/`successTotal`/`failedTotal` **逐项等于 SQL** ✓ |
| 概览 AI 数字 | `ai.callTotal` 等于 SQL ✓ |
| **管理端正文边界** | 以**真实回答文本前 20 字**为探针，`/api/admin/ai/stats` 响应体**不含该文本**、也无 `content` 字段 ✓ |
| 权限 | 普通用户 403、匿名 401 ✓ |
| 物理删除 | 删会话后 `ai_message` / `ai_session` 均 0 行 ✓ |

**场景 C：推理预算耗尽 + 额度=1** —— 这是我在 P0 发现的坑，验证实现是否真的挡住了：

| 检查 | 实测结果 |
| --- | --- |
| `max-tokens=64` + 中文提问 | `AI_UNAVAILABLE`「模型未完成回答，请重试」✓ |
| 调用日志 | FAILED / `GENERATION_LENGTH`，completion 64（正好等于预算上限）/ reasoning 63 ✓ |
| **助手消息** | **没有落库**（`role='ASSISTANT'` 计数为 0）✓ |
| 额度消耗 | `remaining` 1 → 0 ✓ |
| 额度拒绝 | `AI_QUOTA_EXCEEDED`「今日 AI 调用次数已用完，请明天再试」，且**不落消息、不记日志** ✓ |
| Redis 额度键 | `jiyu:ai:quota:{userId}:20260913`，全小写、无 PII（仅内部 userId）、TTL 85750s（到次日零点）✓ |

**密钥零泄漏**：全仓库 `sk-[A-Za-z0-9]{20,}` 无命中；`MIMO_KEY` 仅出现于 `application.yml` 的 `${MIMO_KEY:not-configured}`；test 配置用 `test-placeholder-not-a-secret`。评审探针目录在删除前逐一比对确认不含密钥值。

## 四、需所有者决策的设计语义问题（1 项）

**`ai_call_log.session_id` 为 NOT NULL 且 `ON DELETE CASCADE`，导致用户删除会话时调用日志一并被删，管理端的"累计调用次数/错误统计"会回溯性缩水。** 实测证据：删除会话前 `ai_call_log` 1 行、删除后 0 行。

这与"统计与正文分表"的初衷（统计不受用户删除影响）不一致——分表的意义正是让元数据统计与正文生命周期解耦。两个选项：

1. **新增 V18**：把 `session_id` 改为可空 + `ON DELETE SET NULL`，**元数据日志留存**、正文仍物理删除（日志本就不含正文，隐私不受影响）。注意：V17 已在两库执行，**不能改写**（Flyway 校验和会失配），必须新增迁移。
2. **明确接受统计缩水**，并写进文档与 AI 管理页说明（让使用者知道"累计"只统计现存会话）。

评审建议选 1。

## 五、提示项（非阻塞）

1. **失败的模型调用仍消耗当日额度**（实测：`GENERATION_LENGTH` 那次失败占掉了唯一额度）。口径可接受（token 确实消耗了），但建议要么写进文档，要么改为失败退还——当前用户会感知为"没回答却少了一次"。
2. `jiyu.ai.daily-quota` 实现为 **20**（任务书 P0 段落写的是 50），偏严、可接受，记录为有意偏差。
3. **上下文不裁剪**：`callModel` 把整段会话历史（上限 50 条 × 2000 字）全部发给模型，成本与延迟随会话增长；建议 AI-2 做窗口/摘要裁剪。
4. `classifyFailure` 用正则从异常消息里抠 HTTP 状态码，略脆；已做到分类记录，AI-2 可改为读取 provider 原生错误结构。
5. codex 自述的留白评审认可：无改造前启动耗时基线（不宣称增量）、真实 provider 的 400/429/5xx/超时未进自动化（评审已用真实密钥覆盖正常与失败两条路径，其余仍待补）。

## 六、待所有者浏览器手测（唯一未闭环的验收面）

1. 未配置 `MIMO_KEY` 时，悬浮入口给出"AI 助手尚未配置"提示且页面不崩；
2. 配置后：悬浮入口新建会话 → 中文提问 → 有明确加载态 → 得到中文回答；刷新后历史仍在；个人中心「我的 AI 会话」可打开并删除；
3. 额度耗尽时的剩余额度展示与不可发送提示；失败后输入内容仍可重试；
4. 管理端 `/ai` 与工作台统计随调用变化，**页面与网络响应中找不到聊天正文**；「文件管理」仍为禁用态。

## 七、评审方过程留痕（如实记录）

评审探针第一版有 4 处自身缺陷，导致的 10 项"失败"全部逐一复核为**探针问题**，被审代码无一项因此受影响：① 状态字段名猜成 `dailyQuota`（实际 `dailyLimit`）；② psql 布尔返回 `t` 而我写 `'true'`；③ 忘记上一轮"首登强制改密"导致管理员被 403（这恰好证明上轮功能在生效）；④ **PowerShell 5.1 按 ANSI 解析含中文字面量的脚本**（第四次踩同一坑，已改为纯 ASCII + `curl` + `[System.IO.File]::WriteAllText` 写 UTF-8 无 BOM）。

## 八、状态

- HEAD 仍在 `c8fe1ad`；工作区含本轮 AI 实现与规则/索引改动，未提交。
- 建议：所有者完成第六节浏览器手测后提交；第四节那一项请先给结论，评审可按结论把它并入 AI-2 或安排一次小修。

