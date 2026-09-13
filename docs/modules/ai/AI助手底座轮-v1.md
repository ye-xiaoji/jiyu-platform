# AI 助手底座轮 v1（任务书·评审方下发）

> **修订 1（所有者决策变更，以本版为准）**：原方案为"用 `RestClient` 直连 OpenAI 兼容 HTTP、不引任何新依赖"。经所有者与评审讨论后**改为采用 Spring AI**：`spring-ai-bom:1.0.3` + `spring-ai-starter-model-openai`（走 OpenAI 兼容端点，非流式）。
> 变更理由：Spring AI 1.0 GA 已于 2025-05 发布、与 Spring Boot 3.4/3.5 同代、本机 `.m2` 已缓存 1.0.0/1.0.3（离线可构建），且 AI-2 的检索/工具/记忆/可观测正是框架主场，手写会变成"自造一个更差的框架"。
> 配套治理动作：《代码质量规范》已新增 **4.7 AI 能力与依赖约定**，并修订约束块第 6 条（"不引新依赖"对 AI 放开为"仅允许 Spring AI + BOM 锁定"，仍禁止向量库与外部 AI 网关）。
> 仍不变的四项决策：**拆两轮先做底座**、**非流式**、**用户删除为硬删且统计与正文分表**、**检索增强留 AI-2**。

## 零、前置轮 P0：依赖与兼容性验证（必须先做，带停点）

在写任何 AI 业务代码之前，先只做依赖与装配验证，并给出结论：

1. `pom.xml` 引入 `org.springframework.ai:spring-ai-bom:1.0.3`（`dependencyManagement`）+ `org.springframework.ai:spring-ai-starter-model-openai`，**版本由 BOM 锁定**，不得写死随机版本。
2. 配置项落到 `jiyu.ai.*` 与 `spring.ai.openai.*`：`base-url`（OpenAI 兼容端点）、`api-key`（环境变量）、`chat.options.model`、`temperature`、`max-tokens`；重试与超时按 Spring AI 1.0.x 实际提供的配置项设置（**以现场 API 为准，不得凭记忆写**）。
3. **必须实测并记录**：
   - `mvn -q clean verify` 全绿（含既有 **16 类 / 49 用例**，不得减少）；
   - **未配置 `AI_API_KEY` 时应用仍能正常启动**（占位默认值 + 应用层守卫；启动日志无异常栈）；
   - 启动时间与打包体积变化（记录改造前后数值，作为依赖足迹证据）；
   - 是否引入 Reactor/WebClient 等响应式栈（如实记录）；
   - `base-url` 的路径拼接方式（Spring AI 是否自动追加 `/v1`）**必须用一次真实 HTTP 调用核实**，并在文档写清正确写法。
4. **停点与回退**：若 1.0.3 与 Spring Boot 3.4.5 不兼容、或"无 Key 可启动"无法优雅实现，**停下来报告评审**，不得自行升级 Spring Boot、不得硬撑绕过。回退方案为原 RestClient 直连（评审已备好该版本口径）。

### 0.1 已由评审实测确认的 provider 事实（codex 不必重查，直接按此实现）

所有者指定用小米 MiMo（`mimo.mi.com` 开放平台），评审已用环境变量中的密钥完成真实调用验证：

| 事实 | 实测结论 |
| --- | --- |
| 端点 | OpenAI 兼容：`POST https://api.xiaomimimo.com/v1/chat/completions`；`GET /v1/models` 可用 |
| 模型 id | **`mimo-v2.5`**（`/v1/models` 另返回 `mimo-v2.5-pro`、`mimo-v2.5-asr/tts` 系列） |
| 密钥来源 | 环境变量 **`MIMO_KEY`**（评审实测：Windows 机器级作用域、长度 51、`sk-` 前缀，用其调用 `/v1/models` 返回 200）；**该变量为机器级，部分子进程不继承，启动时需显式注入** |
| **推理模型陷阱** | `mimo-v2.5` 是推理模型：`max_tokens` 偏小会被 `reasoning_tokens` 吃光，返回 `content` 为**空字符串**且 `finish_reason: "length"`（评审用 96 复现） |
| 响应结构 | `choices[0].message` 含 `content`、`reasoning_content`、`role`、`tool_calls`；**`reasoning_content` 是思考过程，不得作为回答内容使用、不得展示、不得入库** |
| usage 字段 | `prompt_tokens`、`completion_tokens`、`total_tokens`、`completion_tokens_details.reasoning_tokens`、`prompt_tokens_details.cached_tokens`；推理 token 占比实测 64%–75% |
| 错误结构 | 不存在的模型 → **HTTP 400** + `{"error":{"code":"400","message":"Unsupported model ..."}}` |
| 耗时现实 | 非流式中文问答实测 **2.8s–8.7s**（含推理），因此读取超时不得短 |
| 流式 | 支持 SSE（`data:` 行 + `[DONE]`），留到 AI-2 |
| 编码 | 必须端到端 UTF-8：评审实测把请求体误按 ASCII 写出后，中文变成 `?`，模型收到乱码并**答非所问**（用英文回答"问号"）。Spring AI/Jackson 默认 UTF-8，但仍需实测断言 |

P0 通过后再进入下面的主体范围。

## 一、本轮范围

### 1. 模型接入（Spring AI）

- 新增 `com.jiyu.ai` 模块，按既有分层：`domain` / `application` / `infrastructure` / `web`。
- 用 **`ChatClient`** 发起**非流式**对话（`prompt().user(...).call()`），模型与端点全部走配置；业务代码不出现 provider 专有 HTTP 细节。
- **配置取值**（按第 0.1 节实测事实）：`spring.ai.openai.base-url=https://api.xiaomimimo.com`（Spring AI 是否自动补 `/v1/chat/completions` **必须实测确认**）、`chat.options.model=mimo-v2.5`、`api-key: ${MIMO_KEY:not-configured}`（**环境变量名固定为 `MIMO_KEY`**，缺省用占位值触发守卫；密钥不得出现在任何仓库文件里）、读取超时 ≥60s、`max-tokens` 默认 **2048**（推理模型需为思考过程留出预算）。
- **推理模型的两条硬要求**：
  1. **`content` 为空且 `finish_reason` 为 `length` 时视为生成失败**：不得落一条空的助手消息，须记失败 `ai_call_log` 并给用户可重试的明确提示；
  2. **不得使用 `reasoning_content`** 作为回答、不得展示、不得入库（它只是思考过程，可能回显用户输入）。
- 用量落库：`prompt_tokens`、`completion_tokens`、`reasoning_tokens`；取不到时如实记 0，不得编造。
- token 用量从 Spring AI 的响应元数据读取（**字段名以现场 API 为准**）并落库；取不到时如实记 0 而不是编造。
- **未配置密钥**：应用层守卫返回业务码 `AI_NOT_CONFIGURED`（不得 500、不得静默失败、不得阻止启动）。
- 失败与超时：网络/超时/非 2xx 统一映射 `AI_UNAVAILABLE`；**仅对网络类错误重试 1 次**；重试与超时用 Spring AI 提供的配置项，不手写 HTTP 客户端。
- 测试隔离：`test` profile 提供**假 `ChatModel`**（或 `@MockitoBean ChatModel`），返回固定文本与固定 usage；`test` 配置给占位 key，保证自动装配不报错。真实模型仅用于手测，绝不出现在自动化里。

### 2. 三张表（V17）

| 表 | 关键字段 | 说明 |
| --- | --- | --- |
| `ai_session` | `id`、`user_id`、`title`、`created_at`、`updated_at` | `title` 取首条用户消息前 30 字（不发额外模型请求） |
| `ai_message` | `id`、`session_id`、`role`（USER/ASSISTANT）、`content`、`prompt_tokens`、`completion_tokens`、`created_at` | 正文 |
| `ai_call_log` | `id`、`user_id`、`session_id`、`provider`、`model`、`status`（SUCCESS/FAILED）、`error_code`、`prompt_tokens`、`completion_tokens`、`reasoning_tokens`、`latency_ms`、`created_at` | **零正文**；管理端统计的唯一数据源；`reasoning_tokens` 用于解释成本与耗时（推理模型占比可达 75%） |

- 建表迁移带中文表/列 `COMMENT`（状态取值写清）；V1–V16 不改不增。
- **统计与正文分表的目的是物理保障**：管理端接口只查 `ai_call_log`，任何管理端 SQL 都不得 JOIN `ai_message`。
- **必须同步更新 `app/backend/scripts/reset-jiyu-test.sql`**：把三张新表加入清空列表，否则测试库残留、自洁验收失败。

### 3. 用户侧接口（全部按 token 中的 userId 归属，不接受 userId 入参）

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/api/ai/status` | 是否已配置、当日已用/剩余额度（前端据此禁用输入或提示） |
| POST | `/api/ai/sessions` | 新建会话（请求体可带首条消息） |
| GET | `/api/ai/sessions` | 我的会话列表（`PageQuery`） |
| GET | `/api/ai/sessions/{id}` | 会话详情（含消息，按时间正序） |
| POST | `/api/ai/sessions/{id}/messages` | 发送消息，**非流式**返回助手回复 |
| DELETE | `/api/ai/sessions/{id}` | **物理删除**会话及其消息 |

- 访问他人会话一律 **404**（不泄露存在性）。
- 事务边界：**用户消息先落库**；模型成功后再落助手消息并回写会话 `updated_at`；模型失败**不落助手消息**，仅记失败 `ai_call_log`，返回 `AI_UNAVAILABLE`（用户可原样重试，不丢输入）。
- 限额：每用户每日调用次数上限（Redis 计数，键 `jiyu:ai:quota:{userId}:{yyyyMMdd}`，TTL 到当日结束）；超限返回 `AI_QUOTA_EXCEEDED`，且不消耗额度、不落消息。
- 单条消息长度上限（如 2000 字）与单会话消息数上限（如 50 条）在应用层校验，超限返回校验错误。

### 4. 管理端

- `GET /api/admin/ai/stats`（ADMIN）：调用次数、会话数、成功/失败数、错误码分布、近 7 天趋势、平均耗时与总 token。**只读 `ai_call_log` 与 `ai_session` 计数，绝不返回正文。**
- 工作台 `GET /api/admin/overview` 新增 AI 数字（今日调用、累计调用、会话数、失败数），沿用"一个接口返回概览全部数字"的既有约定。
- 启用 `AdminShell` 中原本禁用的「AI 助手」入口，页面命名为**「AI 管理」**（对应规格 §5.7），复用 `AdminShell`；「文件管理」保持禁用。

### 5. 前端

- **用户端**：右下角悬浮入口（本轮唯一入口）→ 对话面板：新建会话、切换历史会话、发送消息、加载态、失败与额度提示、"AI 未配置"的明确提示。个人中心新增**「我的 AI 会话」**页签：列表、打开、删除（二次确认）、空态。
- 请求走 `packages/api-client`，类型放 `packages/shared`，沿用既有组件与主题 token。
- **管理端**：概览新增 AI 卡片；新增 AI 管理页（数字 + 错误分布 + 近 7 天趋势），复用 `AdminShell`。
- 本轮**不做**：流式输出、顶部导航入口、商品详情页快捷咨询、检索增强（属 AI-2）。

### 6. 一处必要的小重构

- 把 `RedisStringStore` 从 `com.jiyu.auth.infrastructure.storage` **移动到 `com.jiyu.common.infrastructure.redis`**（纯移动：不改行为、不改键名、不改方法签名），使 AI 域额度计数复用同一门面而不产生 `ai → auth.infrastructure` 反向依赖；`AuthRedisKeys` 留在 auth 域不动。
- AI 域 Redis 键遵守《代码质量规范》4.6：`jiyu:ai:...` 小写分层、显式 TTL、不放 PII。

## 二、业务与权限口径

- **聊天正文只有本人可见**：管理端任何接口不得返回正文，这是结构约束（分表 + 无 JOIN），不是 UI 隐藏。
- 删除会话为**物理删除**（会话行 + 消息行）；删除后再查 404、列表不再出现。
- 会话与消息严格按 token 归属；接口不得接受 `userId` 参数。
- **日志只记 provider/model/状态/错误码/token/耗时**；不得记录 prompt、回复正文与密钥。
- 发给模型的上下文只含必要对话内容，**不得携带邮箱等 PII**；系统提示词写在配置/常量中，不做用户可控拼接。
- 模型**不得生成 SQL、不得直接访问数据库**（本轮无工具调用；AI-2 的检索同样由服务端固定查询召回）。
- Spring AI 的日志级别不得抬高到打印请求正文（如把 `org.springframework.ai` 设为 DEBUG 并输出 body 视为违规）。

## 三、数据与迁移约束

- 新增 **V17**（三张表 + 中文 COMMENT）；V1–V16 不改不增。
- 验收记录注明 **`jiyu_test` 与 `jiyu` 两库 schema 版本一致**。
- **`reset-jiyu-test.sql` 必须同步加入三张新表**。
- AI 相关新增依赖仅限 Spring AI BOM + 模型 starter；**不装数据库扩展**（不装 pgvector）。

## 四、验收与测试

1. P0 前置项全部通过（见第零节）。
2. 自动化（`test` profile + 假 `ChatModel`，不依赖外网）：
   - 新建会话 → 发消息 → 助手回复落库 → 详情可读；
   - 他人会话访问与删除均为 404；
   - 删除后会话与消息**物理消失**（直接查库断言行数为 0）；
   - 模型失败时**不落助手消息**、写入失败 `ai_call_log`、返回 `AI_UNAVAILABLE`；
   - 额度耗尽返回 `AI_QUOTA_EXCEEDED` 且不落消息；
   - 未配置密钥返回 `AI_NOT_CONFIGURED`；
   - **中文提问得到中文回答**（端到端 UTF-8；评审实测过编码错误会导致答非所问）；
   - **`content` 为空且 `finish_reason=length` 时按生成失败处理**：不落空助手消息、记失败日志、可重试；
   - `reasoning_content` **不出现在**任何入库内容、接口响应与页面上；
   - 错误分类：4xx（配置/参数类，如模型名错误）与 5xx/超时/网络错误区分记录，429 视为限流；
   - 长耗时（实测 2.8–8.7s）下前端有明确加载态，超时按 `AI_UNAVAILABLE` 处理且不留半条消息；
   - 管理端统计数字与 `ai_call_log` 一致；
   - **管理端无任何接口返回正文**（对 AI 管理接口与 SQL 双向断言）。
3. `mvn -q clean verify`：Failures=0、Errors=0、Skipped=0；测试类与用例数不得减少（当前 **16 类 / 49 用例**，P0 后仍须如此）。
4. 跑完 `jiyu_test` 回到基线（业务表 0 行，种子 product 5 / product_category 4 / product_sku 8）；**三张新表也须为 0 行**。
5. `pnpm --filter @jiyu/web typecheck|build`、`pnpm --filter @jiyu/admin typecheck|build` 全部退出码 0。
6. 所有者手测（浏览器，记录浏览器名称与版本）：
   - 未配置 Key 时悬浮入口给出明确提示、不崩；
   - 配置 Key 后：悬浮入口新建会话 → 提问 → 得到回复 → 刷新后历史仍在 → 个人中心可见并可删除；
   - 管理端 AI 管理页数字随调用变化，且**页面上找不到任何聊天正文**。

## 五、红线与停点

- 禁止：除 Spring AI（BOM 锁定）+ 模型 starter 外引入任何新依赖；引入向量库或外部 AI 网关；管理端返回聊天正文；软删代替物理删除；日志记录正文或密钥；把密钥写进仓库/文档/测试；模型侧生成 SQL 或直连数据库；把 PII 传给模型；把 Spring AI 日志开到打印正文。
- **P0 不通过必须停下报告**，不得自行升级 Spring Boot、不得硬撑。
- 禁止顺手做 AI-2 内容（流式、检索增强、顶部导航入口、商品页入口）。
- `RedisStringStore` 移动必须"只挪位置"：键名、TTL、方法签名、行为一律不变，`AuthRedisKeys` 不动。
- `reset-jiyu-test.sql` 未同步、两库版本不一致、自洁失败、管理端正文红线被破，任一项即判不通过。
- 未配置密钥时**不得**让应用启动失败。
- 自动化与文档回填后停下等评审，**不自行提交或推送**。
- 本文件即本轮任务书；评审另出 `AI助手底座轮-v1-review.md`。AI-2 与文件管理轮排队在后。