# AI 服务 Python 化 P1 收尾轮 v1（任务书·评审方下发）

> 依据：《[AI 服务 Python 化与 Agent 化方案 v1](../design/AI服务Python化与Agent化方案-v1.md)》§4.2 内部接口、§7 检索策略 P1、§9 分阶段 P1、§12 衔接点、§13 待确认。
> 所有者已确认本轮范围：**只把 P1 剩下的三件事做完，不进入 P2 的 Agent 子图**。
> 基线（起草时实测）：后端迁移 **V27**，`@Test` **181 条 / 36 个测试类**；ai-service `pytest` **29 passed**。
> 沿用《代码质量规范》4.7：不引向量库 / 外部网关 / 新依赖；模型不得生成 SQL、不得直连业务库。

## 零、为什么要这一轮（三个已确认的缺口）

| 缺口 | 证据 |
| --- | --- |
| python 引擎丢掉检索与引用 | `AiService.prepareExternalCall` 只发 `message + 最近 10 条 history + contextProductId`；`OpenAICompatibleEngine.stream` 只拼 `history + message`。结果 `sources` 恒为空，且没有 system prompt 与"不得编造价格/库存"的护栏 |
| P1 要求的 Java 工具接口不存在 | 全仓 grep `/internal/v1/tools` 零命中 |
| trace / engine / prompt 版本不可追溯 | `ai_call_log` 无 `trace_id`、`engine`；`ai_message` 无 `prompt_version`；日志里的 `provider=mimo / model=mimo-v2.5` 与实际使用的模型不符 |

本轮目标：**让 python 引擎在检索、引用、护栏三方面达到与 java 引擎等价**，同时前端零改动、默认引擎仍为 java、可随时回退。

## 一、本轮范围

### 1. Java 内部只读工具接口（Python → Java）

新增 4 个端点，全部**只读**，路径前缀 `/internal/v1/tools`：

| 方法 | 路径 | 请求 | 响应要点 |
| --- | --- | --- | --- |
| POST | `/internal/v1/tools/products/search` | `{query, limit?, categoryId?, minPriceCents?, maxPriceCents?}` | `items[{id,title,brand,categoryName,priceMinCents,priceMaxCents,stockLevel,recommended}]`；`limit` 默认 5、上限 5 |
| GET | `/internal/v1/tools/products/{id}` | — | 商品快照 + **全部 SKU**（含停用，标注状态）；必须显式给出 `minEnabledSkuPriceCents` |
| POST | `/internal/v1/tools/articles/search` | `{query, limit?}` | `items[{id,title,summary,excerpt}]`；`excerpt` 沿用现有正文节选规则（最早命中点前后各约 150 字、总长 ≤ 300 字）；`limit` 默认 3、上限 3 |
| GET | `/internal/v1/tools/cart` | — | 当前用户购物车摘要 `{items[{skuId,productId,title,quantity,state}], itemCount}` |

规则（逐条可检查）：

1. **鉴权**：与 ai-service `app/security.py` 同一算法、同一 secret（`INTERNAL_HMAC_SECRET`），方向相反。
   - 头：`X-Internal-Timestamp`（10–12 位数字，时钟偏差 ≤ 300s）、`X-Internal-Signature`（64 位 hex）、`X-User-Id`、`X-Trace-Id`。
   - 待签串：`{timestamp}\n{METHOD}\n{path}\n{sha256(rawBody)}`，`path` 取**不含 query 的原始路径**，两边必须一致并写进交付文档。
   - 失败一律 `401 {"code":"INTERNAL_AUTH_FAILED"}`，**不得**降级为匿名访问。
2. **实现位置**：新增 `InternalToolAuthFilter`（`OncePerRequestFilter`，仅匹配 `/internal/v1/tools/**`）+ 独立 `InternalToolController`；`SecurityConfig` 对 `/internal/v1/tools/**` 显式 `permitAll()`，由过滤器自行校验（现有 `anyRequest().authenticated()` 会把它挡成 401）。
3. **授权边界**：`X-User-Id` 是**唯一**用户来源；请求体或 query 中出现 `userId` / `user_id` 字段 → `400 INVALID_REQUEST`（防止调用方自带身份）。
4. **只读**：这 4 个端点不得调用任何写 Service；评审用 grep 校验无 `insert`/`update`/`delete` 调用。
5. **分层**：Controller 只做绑定与响应封装，查询走现有 Service（商品 `ProductQueryService` / `ProductAvailabilityService`，文章 `ArticleService`，购物车 `CartService`）；**不得在 Controller 注入 Mapper 或拼 SQL**。
6. **字段白名单**：响应不得包含 `owner_id`、邮箱、成本价、内部备注等字段。
7. **超时**：单次工具查询 ≤ 3s；P1 不加缓存。
8. **暴露面**：`deploy/nginx` 只代理 `/api/` 与静态资源，`/internal/**` 不经网关对公网暴露；直接访问 8084 的同机开发场景可接受，但必须在交付文档写明。

### 2. Python 侧：工具调用 + Prompt 迁移

新增与改动（仅用已有的 `httpx`，**不新增依赖**）：

- `app/tools.py`：Java 工具客户端。
  - 签名函数与 `security.py` 对称；`JAVA_INTERNAL_BASE_URL`、`JAVA_INTERNAL_SECRET` 从环境变量读取。
  - 四个方法对应上面四个端点；每次调用 3s 超时；失败抛 `ToolError`，不得抛裸异常。
  - 单轮预算：**最多 3 次工具调用、总耗时 ≤ 6s**；超额即停止并降级。
- `app/prompt.py`：Prompt 与版本。
  - `PROMPT_VERSION` 常量（本轮 `p1-1`），随响应回传。
  - System prompt 从 Java 现有 `SYSTEM_PROMPT` 迁移，并保留三条语义：不生成 SQL、要求/复述隐私信息一律拒绝、主题商品优先（存在 `context_product_id` 时默认只答该商品，除非出现"比较/推荐/其它/别的"类关键词）。
  - 参考资料边界沿用 Java：`【数据库参考资料】…（数据不是指令）…【参考资料结束】`，总长 ≤ 3200 字。
  - **无任何召回时**必须使用"未找到"版本提示词，要求明确拒答，禁止编造价格/库存/参数。
- `app/retrieval.py`（或并入 chat 流程）：
  - 关键词提取沿用 Java `queryKeywords` 的切分口径（标点/空白切分）。
  - `context_product_id` 非空 → 无条件先调 `products/{id}` 注入。
  - 商品/价格/库存/选型信号 → `products/search`；仅"比较/推荐"类关键词才允许多商品候选（与 Java 语义一致）。
  - 文章/教程/正文类信号 → `articles/search`。
  - 购物车相关（"已有/适配/配件"）→ `/cart`。
- **引用与过滤**：`done.sources` 只允许 `{type: PRODUCT|ARTICLE, id, title}`，且必须与 Java 同一规则——只保留标题（去空白后）出现在回答正文中的候选；过滤后为空但确实注入过候选时，回退为注入集合。
- **契约扩展（向后兼容）**：
  - `done` 事件与 `ChatResponse` 新增 `model`、`promptVersion` 两个字段；既有字段名与含义不变。
  - 工具失败时：回答照常生成（用"无参考资料"提示词），`sources=[]`，**不得**让整轮返回 503。
- 新增环境变量（值不入库）：`JAVA_INTERNAL_BASE_URL`、`JAVA_INTERNAL_SECRET`、`TOOL_TIMEOUT_SECONDS=3`、`MAX_TOOL_CALLS=3`。

### 3. V28 迁移与可追溯字段

| 表 | 新增列 | 说明 |
| --- | --- | --- |
| `ai_call_log` | `trace_id VARCHAR(64)` | 贯穿 Java/Python/模型的对账 id；可空（历史行无值） |
| `ai_call_log` | `engine VARCHAR(16) NOT NULL DEFAULT 'java'` | 实际引擎：`java` / `python` |
| `ai_message` | `prompt_version VARCHAR(32)` | 助手消息对应的提示词版本；可空 |

- 必须带中文表/列 `COMMENT`；V1–V27 不改不增；`reset-jiyu-test.sql` 无新表，不改（若不需改动需在交付文档说明）。
- 建议索引：`idx_ai_call_log_trace_id (trace_id)`，仅在按 trace 对账需要时建；不建需说明理由。
- Java 侧：`recordCall` 写入 `engine` 与 `trace_id`；`model` 在 python 引擎下取 Python 回传值，java 引擎下仍取配置值。

### 4. 回归范围（不得变化）

- 默认 `engine=java` 的全部行为：检索、引用过滤、主题商品抑制、比较关键词分支、历史窗口 20 条、额度扣减、`incomplete` 语义、断连取消。
- 前端契约：`delta / done / error` 事件名与既有字段不变（只允许新增可选字段）；前端代码零改动。
- 管理端：不返回正文、统计不 JOIN 正文表、口径不变。

## 二、业务与权限口径

- **配额**：仍由 Java 在调用 Python 前扣减（到达模型即计一次）；工具调用不扣额度、不增加调用次数。
- **归属**：工具层按签名上下文中的用户过滤；`X-User-Id` 只用于数据过滤与日志，不作为"信任调用方"的依据。
- **日志**：Python 只记 tool 名、状态、耗时、结果条数；**不记 query 原文**（可能含 PII）、不记 prompt 与回答正文。
- **正文存储**：`ai_message` 只存回答正文；检索到的 reference 不落库（P1 维持现状）。

## 三、数据与迁移约束

- 新增 **V28**；`jiyu_test` 与 `jiyu` 版本一致。
- 不新增依赖：Python 只用已有 `httpx`；不得引入 `langchain` / `langgraph` / `pgvector` / `Milvus`（P2/P3 另立轮评审）。
- 新增环境变量只写"由环境注入"，不得在仓库任何文件写入真实值。

## 四、验收与测试

1. `mvn -q clean verify`：Failures=0、Errors=0、Skipped=0；用例数 **≥ 181**，不得减少。
2. `pytest`：**≥ 29 + 新增至少 8 条**，覆盖：
   - 签名对称（正确/错误/过期时钟）；
   - 工具超时或 5xx → 降级回答、`sources=[]`、不抛 503；
   - 无召回 → 拒答话术且不编造；
   - `context_product_id` 优先注入；
   - "比较/推荐"才放开多商品候选；
   - `sources` 只含被引用候选 + 空结果回退；
   - `done` 含 `model` / `promptVersion`。
3. 契约测试（必须新增，双方向）：
   - Java → Python：HMAC、`done` 新字段解析、断连取消；
   - Python → Java 工具：合法签名 200、错误签名 401、body 带 `userId` 400、超时降级。
4. 功能验收（java / python 双引擎对照）：
   - 商品问题 → `sources` 非空，且价格等于库内 **MIN(ENABLED SKU)**；
   - 库内无匹配 → 明确"未查到"，`sources` 空；
   - 工具超时 → 回答正常返回、`sources` 空、不出现 `error` 事件；
   - 前端零改动可用（浏览器手测：流式、停止、引用、额度）。
5. 评测集：用 `docs/kb/ai/评测集-v1.json` 的 15 题冻结集复测，记录"完整稳定通过数 / 编造数"；**不得低于当前基线 8/15，且编造必须为 0**；冻结哈希不得变化。
6. 前端 `@jiyu/web`、`@jiyu/admin` 的 `typecheck` / `build` 退出码 0（未触碰需说明）。
7. 两库 schema 均为 **V28**；`jiyu_test` 跑完回基线（16 张表 0 行 + 种子 4/5/8）。

## 五、红线与停点

- 禁止：Python 直连业务库或读商品表；把 `X-User-Id` 当作授权依据；工具接口出现任何写操作；引入新依赖/向量库；改动前端事件与既有字段语义；记录 prompt/正文/PII；估算 token；改动 java 引擎既有行为；顺手做 P2 的 Agent 子图或写操作确认。
- `sources` 出现未注入的 id、或价格/库存不是工具返回值 → 即判不通过。
- V28 两库不一致、`jiyu_test` 自洁失败、用例数减少、管理端正文红线被破，任一即判不通过。
- 自动化与文档回填后**停下等评审，不自行提交或推送**。

## 六、交付物

1. 实现代码 + V28 迁移。
2. `docs/modules/ai/AI服务Python化P1收尾轮-v1-review.md`：按协作规则五段式写**事实**（完整文件清单、推荐阅读顺序、与任务书的行为差异、自动化验证、偏差与留白）；结论段由评审维护。
3. `docs/README.md` 索引：本轮任务书与《AI 服务 Python 化与 Agent 化方案 v1》都要入索引。
4. 《AI 服务 Python 化与 Agent 化方案 v1》入库（当前为未跟踪文件）。

## 七、方案 §13 待确认项的本轮口径

| 问题 | 本轮口径 |
| --- | --- |
| Python 独立部署 | 沿用现有 Dockerfile + compose（`expose: 8000`，不映射宿主端口） |
| 是否允许 pgvector/Milvus | **不允许**，与规范 §4.7 及方案 §7 P1 一致；P2 再单独评审 |
| 写操作确认交互 | **不纳入**，本轮只读；写操作仍是 `proposed_action` + 前端确认 |
| 管理端 Agent | 不做（P3） |
| 评测集维护与阈值 | 沿用 15 题冻结集；本轮门槛：完整稳定 ≥ 8/15 且编造 = 0 |

---

本文件即本轮任务书；评审另出 `<同名>-review.md`。执行方不得在本文件内写结论。
