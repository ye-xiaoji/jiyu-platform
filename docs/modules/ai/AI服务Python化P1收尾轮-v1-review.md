# AI 服务 Python 化 P1 收尾轮 v1（Review 记录）

> 本文件只记录事实、覆盖与留白；"通过/返修"结论由评审给出，执行方不自评。
> 对应任务书：[AI服务Python化P1收尾轮-v1](AI服务Python化P1收尾轮-v1.md)

## 一、完整文件清单

### 迁移

- 新增 `app/backend/src/main/resources/db/migration/V28__add_ai_call_trace_and_engine.sql`

### 后端 · 持久化与配置

- 修改 `app/backend/src/main/java/com/jiyu/ai/entity/AiCallLogDO.java`（`engine`、`traceId`）
- 修改 `app/backend/src/main/java/com/jiyu/ai/entity/AiMessageDO.java`（`promptVersion`）
- 修改 `app/backend/src/main/java/com/jiyu/ai/mapper/AiMessageMapper.java`（`insertMessage` 增加 `prompt_version`）
- 修改 `app/backend/src/main/resources/application.yml`（新增 `jiyu.internal.secret`）
- 新增 `app/backend/src/main/java/com/jiyu/common/security/InternalAuthProperties.java`

### 后端 · 内部工具与鉴权

- 新增 `app/backend/src/main/java/com/jiyu/common/security/InternalToolAuthFilter.java`
- 修改 `app/backend/src/main/java/com/jiyu/common/security/SecurityConfig.java`（`permitAll` + 独立过滤器注册）
- 新增 `app/backend/src/main/java/com/jiyu/ai/dto/InternalToolDtos.java`
- 新增 `app/backend/src/main/java/com/jiyu/ai/service/InternalToolService.java`
- 新增 `app/backend/src/main/java/com/jiyu/ai/service/AiSearchTerms.java`
- 新增 `app/backend/src/main/java/com/jiyu/ai/controller/InternalToolController.java`

### 后端 · AI 服务调整

- 修改 `app/backend/src/main/java/com/jiyu/ai/service/AiService.java`（`recordCall` 写 engine/trace/model、助手消息写 prompt_version、`articleExcerpt`/`queryKeywords` 委托 `AiSearchTerms`）
- 修改 `app/backend/src/main/java/com/jiyu/ai/service/PythonAiClient.java`（`Result` 增加 `model`/`promptVersion`）
- 修改 `app/backend/src/main/java/com/jiyu/ai/dto/AiDtos.java`（`StreamDone` 增加 `model`/`promptVersion`）

### 后端 · 测试

- 新增 `app/backend/src/test/java/com/jiyu/ai/InternalToolIntegrationTest.java`（6 用例）
- 修改 `app/backend/src/test/java/com/jiyu/ai/AiPythonEngineIntegrationTest.java`（模拟响应带 model/promptVersion；新增 1 用例）
- 修改 `app/backend/src/test/java/com/jiyu/database/SchemaHardeningIntegrationTest.java`（版本断言 V27→V28，并断言新列与索引）

### Python 服务

- 修改 `ai-service/app/config.py`（`java_internal_base_url`、`java_internal_secret`、`tool_timeout_seconds`、`max_tool_calls`、`tools_configured`）
- 新增 `ai-service/app/tools.py`（Java 工具客户端 + HMAC 签名 + 预算）
- 新增 `ai-service/app/prompt.py`（`PROMPT_VERSION=p1-1`、system prompt、参考资料边界）
- 新增 `ai-service/app/retrieval.py`（召回编排、参考文档装配、来源过滤）
- 修改 `ai-service/app/schemas.py`（`ChatResponse` 增加 `model`/`promptVersion`）
- 修改 `ai-service/app/engines.py`（`complete`/`stream` 接受 system 提示词）
- 修改 `ai-service/app/main.py`（召回装配、done 事件新字段、来源过滤、复用连接）
- 修改 `ai-service/tests/test_service.py`（两处精确断言补新字段）
- 新增 `ai-service/tests/test_tools_and_retrieval.py`（9 用例）

### 文档

- 修改 `docs/README.md`（design 分区与 modules/ai 索引、最新指针）
- 新增本文件；任务书见同目录 `AI服务Python化P1收尾轮-v1.md`

## 二、推荐阅读顺序

1. **`V28__add_ai_call_trace_and_engine.sql`**：三列 + 一个索引 + 中文 COMMENT；确认列宽与 `AI服务Python化P1收尾轮-v1.md` §1.3 一致，历史行 `engine` 默认 `java`。
2. **`InternalToolAuthFilter`**（安全边界）：待签串 `timestamp\nMETHOD\npath\nsha256(body)`、300s 偏差、64KB 体上限、`userId` 出现在 body 即 400、请求体缓存包装。重点核对与 Python `security.py` 的算法对称性。
3. **`SecurityConfig`**：`/internal/v1/tools/**` 的 `permitAll` 与独立 `FilterRegistrationBean`（`HIGHEST_PRECEDENCE`、URL 模式）。核对"为什么没有放进安全链"的注释。
4. **`InternalAuthProperties` + `application.yml`**：同一环境变量 `JIYU_AI_PYTHON_INTERNAL_SECRET` 分别绑定入站与出站两个键。
5. **`InternalToolDtos` → `InternalToolController` → `InternalToolService` → `AiSearchTerms`**：四个只读端点的入参上限、字段白名单、库存只输出档位、`minEnabledSkuPriceCents` 口径。
6. **Python `tools.py`**：签名、信封解包、`ToolError` 语义、预算。
7. **Python `retrieval.py`**：召回分支（主题商品优先、比较关键词才放开多商品、文章/购物车）、参考文档装配与截断、`collect_sources` 过滤与回退。
8. **Python `prompt.py`**：提示词语义与 Java `AiService.systemPrompt` 的逐句对应关系。
9. **`AiService` / `PythonAiClient` / `AiDtos` 差异**：`recordCall` 的重载与 `engine`/`trace`/`model` 写入点、`StreamDone` 兼容性。
10. **测试**：`InternalToolIntegrationTest`、`AiPythonEngineIntegrationTest`、`test_tools_and_retrieval.py`。

## 三、与任务书的行为差异与兼容影响

### 已实现

- 4 个只读工具端点，全部带 HMAC 校验；`X-User-Id` 为唯一身份来源，body 出现 `userId`/`user_id` 返回 400。
- Python 侧工具客户端、提示词迁移、召回编排、来源过滤，`done`/`ChatResponse` 新增 `model`、`promptVersion`。
- 工具调用审计只记工具名、状态、耗时与结果条数（不含查询原文）。
- V28 三列与索引；调用日志写 `engine`、`trace_id`、实际 `model`；助手消息写 `prompt_version`。
- 前端零改动；java 引擎既有行为保持不变。

### 偏差（需评审确认）

1. **工具响应使用 `ApiResponse` 信封**。任务书 §1 描述为裸字段；实现遵循《代码质量规范》§4.2（Controller 只返回 `ApiResponse`），Python 侧按 `data` 解包，非 `OK` 信封按 `ToolError` 处理。
2. **内部密钥绑定拆成两处**：入站 `jiyu.internal.secret`、出站 `jiyu.ai.python-internal-secret`，由同一环境变量注入。任务书只写了"同一密钥"，未规定绑定方式。
3. **过滤器不进入 Security 过滤链**。原因：`JwtAuthenticationFilter` 是自定义过滤器、没有注册顺序，不能作为 `addFilterBefore` 的锚点（实测会抛 `does not have a registered order`）。改为独立 Servlet 过滤器，按 URL 模式只匹配 `/internal/v1/tools/*`，顺序 `HIGHEST_PRECEDENCE`。
4. **未实现"单轮总耗时 ≤ 6s"的硬计时**。实现为"最多 3 次调用 + 每次 3s 超时"，最坏路径约 9s。任务书 §1.2 同时写了"最多 3 次 / 总耗时 ≤ 6s"。
5. **System prompt 在 Java 与 Python 各存一份**。java 引擎仍用 `AiService.SYSTEM_PROMPT`，Python 用 `prompt.py` 的 `p1-1`；两份文案当前逐句一致，属方案 §11.2 所述过渡期双份逻辑。
6. **`ai_call_log.provider` 仍为配置值（mimo）**，只有 `model` 改为实际回传值。任务书只要求 `model`。
7. **java 引擎的 `trace_id` 为空**（只有 python 链路有跨服务追踪 ID）。

### 明确未做（任务书列明的范围外）

- `/internal/v1/agent/run` 接线、Agent 子图、写操作确认交互、管理端 Copilot。
- 向量检索 / pgvector / Milvus；新增依赖（Python 仅用已有 `httpx`）。
- `reset-jiyu-test.sql` 未改：V28 无新表。

## 四、自动化验证

| 命令 | 结果 |
| --- | --- |
| `mvn -q clean verify`（工作副本） | **186 用例 / 0 失败 / 0 错误 / 0 跳过 / 36 个测试类**（基线 181） |
| `pytest`（ai-service） | **39 passed**（基线 29，新增 10） |
| `pnpm typecheck`（前端，未改动） | 退出码 0 |
| `pnpm build`（前端，未改动） | 退出码 0 |
| Flyway（jiyu_test） | 日志显示 `Current version of schema "public": 28` |

新增/变更用例分布：`InternalToolIntegrationTest` 6 条（签名通过、无签名 401、错签名 401、过期 401、body 带 userId 400、购物车 GET 签名）；`AiPythonEngineIntegrationTest` 新增 1 条（engine/trace/model/prompt_version 落库）；`SchemaHardeningIntegrationTest` 改为 V28 并断言新列与 `idx_ai_call_log_trace_id`；Python 10 条（签名与解包、非 OK 信封、超时降级、主题商品抑制商品搜索、比较关键词放开搜索、预算上限、提示词切换、来源过滤与回退、工具审计不含查询原文、流式 done 字段）。

### 未执行（如实标注）

- **浏览器手测**：流式、停止、引用展示、额度显示均未在浏览器中复核。
- **真实模型 + 真实 Java 工具的端到端联调**：仅用 `httpx.MockTransport` 与环回 Python 替身验证，未调用真实模型。
- **15 题冻结评测集复测**：未执行，因此本记录不声称检索质量变化。
- **dev 库 `jiyu` 迁移**：仅 `jiyu_test` 达到 V28；`jiyu` 需在后端下次启动时由 Flyway 迁移，版本一致性待补。
- **`jiyu_test` 回基线（16 表 0 行 + 种子 4/5/8）**：未执行 `reset-jiyu-test.sql` 校验。

## 五、偏差与已知留白

- 见第三节偏差 1–7；其中第 4 条（总耗时上限）与第 1 条（响应信封）建议评审明确口径后再定是否返修。
- `InternalToolService` 与 `AiService` 的参考文档行格式（商品/文章/主题商品）由两处各自拼装，当前语义一致但未共用一个构建器；后续可抽取。
- `ai_call_log.trace_id` 无唯一约束，重复 trace 无法区分同一次问答内的多次调用（P1 一次问答一次调用，暂不影响）。
- 检索质量相关的前置（MIN SKU 价格、`stockLevel`）已进入工具契约，但提示词尚未利用这些字段做解释，留给后续轮。
