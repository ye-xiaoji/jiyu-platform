# AI 服务 Python 化与 Agent 化方案 v1

> 日期：2026-11-30。
> 目标：把当前 Java 内的 AI 推理与检索能力抽成独立 Python 服务，并在现有商城/社区/订单域上引入可控的 Agent 能力。
> 参考工程：`E:/projectfamily/web-project/hm-insurance`（FastAPI + LangChain/LangGraph + Milvus）。本文只借鉴其结构，不复制其安全与数据设计。
> 当前代码基线：`refactor/ddd-to-mvc`，HEAD `f441d45`，后端 162 条测试全绿。

## 1. 结论先行

**推荐“Java BFF + Python AI Runtime”的混合边界**，而不是让 Python 接管整个后端：

- Java 继续负责：JWT 鉴权、`/api/ai/*` 对外契约、会话/消息/调用日志持久化、Redis 配额、管理端统计、业务数据的唯一事实源。
- Python 负责：Prompt 编排、模型调用、流式生成、检索/重排、Agent 路由与工具调用、引用与安全护栏。
- Python **不直接写业务库**，通过 Java 内部工具 API 读写业务事实；写操作（加购、创建意向）只返回“建议动作”，由前端确认后走现有 Java 接口。
- 对外 SSE 事件保持 `delta / done / error` 不变，前端零改动。

这样可以在保留现有 162 条测试与数据模型的前提下增量替换，避免一次性把会话、配额、鉴权全部搬到 Python。

## 2. 当前 Java AI 现状（抽取边界）

| 能力 | 现状 | 抽取建议 |
| --- | --- | --- |
| 对外接口 | `/api/ai/status`、会话 CRUD、同步消息、SSE 流式 | Java 保留，作为 BFF |
| 会话/消息 | PostgreSQL `ai_session`、`ai_message`、`ai_call_log` | 保留在 Java；Python 无状态 |
| 配额 | Redis 每日 20 次，Java 扣减 | 保留在 Java；调用 Python 前扣减 |
| 检索 | 商品/文章 `ILIKE` 关键词打分，最多 5/3 条 | P1 仍由 Java 提供候选，P3 再引入向量检索 |
| Prompt/模型 | Spring AI + MiMo OpenAI 兼容端点 | P1 整体迁到 Python |
| 流式 | Java `SseEmitter`，事件 `delta/done/error` | Java 代理 Python SSE，累积后落库 |
| 审计 | `ai_call_log` 记录状态/token/耗时，管理端只读元数据 | 保留；Python 回传 token/耗时/trace_id |
| 内容安全 | 不记录正文到日志；管理端不 JOIN 正文表 | 继续遵守 |

## 3. hm-insurance 参考结论

### 3.1 值得借鉴

1. **路由图 + 业务子图**：主图做意图路由，`Command(goto=...)` 进入导购、售后、闲聊等子图；比“一个巨型 Agent 塞 20 个工具”更可控。
2. **规则优先 + 结构化路由 + 降级**：寒暄/固定指令用规则零成本拦截，失败再走 LLM，异常落到兜底话术。
3. **父子块检索**：子块召回保精度，父块回填保上下文；适合说明书、FAQ、长文章。
4. **混合检索 + 重排**：dense + sparse（中文 analyzer）+ rerank，优于纯 `ILIKE`。
5. **Checkpoint 连接池与业务连接池分离**：长事务/autocommit 语义不混用。
6. **极简 SSE 契约**：只保留少量事件，前端自行分帧；不引入 WebSocket。
7. **统一异常映射与 UI 侧防腐层**：后端返回结构变化不直接击穿页面。

### 3.2 明确不照搬

- 信任客户端 `x-user-id`、不做 JWT 校验 → 必须由 Java 签名内部上下文。
- API Key、DB 密码明文入库 → 只从环境变量/密钥管理注入。
- `except Exception` 吞异常、无 trace → 必须区分超时/限流/解析/上游错误并打点。
- 消息只存 LangGraph checkpoint → 无法分页/审计/迁移；我们保留 Java 消息表。
- 无配额、无 token/成本统计 → Java 配额 + Python token 预算双约束。
- 工具无参数上限、无租户隔离、SQL f-string 拼接 → 全部用 schema 校验 + 用户上下文 + 参数化。
- HITL 只有前端、后端写死文案 → 写操作一律“建议 + 确认”，不伪装已实现。
- 零测试、无 Dockerfile、schema 靠 init SQL → 我们要求契约测试、评测集、Docker 与迁移。
- 用 LLM 改写条款原文 → 长文档只做版面修复与引用定位，不改原文。

## 4. 目标架构

```text
Browser
  │  JWT + 现有 /api/ai/*
  ▼
Java BFF（Spring Boot）
  ├─ 鉴权 / 会话 / 消息 / 配额 / 审计 / 管理端
  ├─ /internal/v1/tools/*  ← Python 只读业务工具（签名 + 用户上下文）
  └─ AI Runtime Client ──HTTP/SSE──► Python AI Service
                                       ├─ LangGraph 路由图 + 子图
                                       ├─ Prompt/模型/流式
                                       ├─ 检索与重排（P1 走 Java 候选，P3 向量库）
                                       └─ 工具调用、引用、护栏
```

### 4.1 服务边界

- Python 只暴露内网接口，不直接对公网。
- Java 调用 Python 时携带：`X-Internal-Token`（HMAC 或 mTLS）、`X-User-Id`、`X-Request-Id`、`X-Trace-Id`。
- Python 调用 Java 工具同样携带签名与用户上下文；Java 以“当前用户”为边界做数据过滤，绝不信任 Python 传入的任意 userId。
- 任一方向都设置连接/读超时；客户端断开时 Java 取消 Python 请求，Python 取消上游模型调用。

### 4.2 内部接口（建议）

| 方向 | 方法 | 路径 | 说明 |
| --- | --- | --- | --- |
| Java → Python | POST | `/internal/v1/chat` | 非流式，返回完整回答、引用、token |
| Java → Python | POST | `/internal/v1/chat/stream` | SSE，事件名与前端一致：`delta/done/error` |
| Java → Python | POST | `/internal/v1/agent/run` | 显式指定工作流（导购/售后/创作），便于后台或测试调用 |
| Java → Python | GET | `/health`、`/ready` | 存活/依赖就绪 |
| Python → Java | POST | `/internal/v1/tools/products/search` | 商品候选，支持类目/价格/库存/关键词 |
| Python → Java | GET | `/internal/v1/tools/products/{id}` | 商品与 SKU 快照 |
| Python → Java | POST | `/internal/v1/tools/articles/search` | 文章/教程候选 |
| Python → Java | POST | `/internal/v1/tools/posts/search` | 社区动态候选 |
| Python → Java | GET | `/internal/v1/tools/orders/{id}` | 仅当前用户订单状态 |
| Python → Java | GET | `/internal/v1/tools/cart` | 当前用户购物车摘要 |
| Python → Java | POST | `/internal/v1/tools/manuals/search` | 机器人说明书/FAQ（P3） |

请求体示例：

```json
{
  "user_id": 42,
  "session_id": 1001,
  "message": "想给家里老人买一台陪护机器人，预算 5000 以内",
  "context_product_id": null,
  "history": [{"role": "USER", "content": "..."}],
  "trace_id": "01J..."
}
```

流式事件保持现有 JSON：

```text
event: delta   data: {"text":"..."}
event: done    data: {"sources":[{"type":"PRODUCT","id":1,"title":"..."}],"promptTokens":123,"completionTokens":456}
event: error   data: {"code":"AI_UNAVAILABLE","message":"..."}
```

Java 在转发过程中累积 `delta`，`done` 时落助手消息与调用日志；客户端断开时保存已收到片段（沿用当前 `incomplete` 语义）。

### 4.3 数据归属

| 数据 | 归属 | 说明 |
| --- | --- | --- |
| 会话/消息/调用日志 | Java | 现有表保留；新增可选 `trace_id`、`engine` 字段 |
| 配额 | Java + Redis | 调 Python 前扣减，失败也计一次（沿用现状） |
| 商品/订单/社区事实 | Java | Python 只通过工具读取 |
| 文档索引（说明书/FAQ） | Python | P3 引入；原文与哈希留在 Java/对象存储 |
| Agent trace | Python | 可接 OpenTelemetry/Langfuse；不写业务库 |

## 5. Agent 需求清单（按业务域）

### 5.1 P0：售前导购 Agent

- 场景：选型、预算、参数对比、配件兼容、库存与交期说明。
- 输入：自然语言需求、可选商品上下文、当前用户购物车。
- 工具：商品搜索、商品详情/SKU、文章教程、购物车摘要。
- 输出：最多 3 个候选 + 对比理由 + 引用来源；价格/库存必须以工具结果为准。
- 护栏：不得编造价格/库存/参数；无证据时明确说“未查到”；不直接加购。
- 指标：候选点击率、引用命中率、转加购率、人工纠错率。

### 5.2 P0：售后/故障排查 Agent

- 场景：机器人无法启动、传感器异常、固件升级、保养周期、保修范围。
- 知识：产品说明书、FAQ、历史工单（后续）、错误码表。
- 工具：产品/型号识别、说明书检索、FAQ 检索、创建购买意向/服务请求（建议动作）。
- 输出：分步排查 + 引用章节；涉及拆机/高压/安全风险时提示联系人工。
- 护栏：安全优先；不确定时转人工；不承诺保修结论。
- 指标：一次解决率、转人工率、引用准确率。

### 5.3 P0：购买意向辅助 Agent

- 场景：用户咨询/采购意向的自动分类、优先级、回复草稿。
- 工具：意向详情、商品信息、历史互动（只读）。
- 输出：意图类型、建议优先级、回复草稿；管理员确认后发送。
- 护栏：不自动改状态、不自动发消息。

### 5.4 P1：社区创作 Agent

- 场景：动态/文章草稿、标题、摘要、标签、相关教程推荐。
- 工具：社区搜索、文章检索、媒体信息（只读）。
- 输出：草稿与建议标签；用户确认后由现有编辑器保存。
- 护栏：不自动发布；Markdown 安全渲染沿用现有链路；引用社区内容需标注。

### 5.5 P1：管理端运营 Copilot

- 场景：商品文案/FAQ 草稿、内容审核建议、只读数据问答（订单量、转化、库存预警）。
- 工具：只读统计接口；禁止自由 SQL；所有查询走预定义工具。
- 护栏：仅 ADMIN；敏感字段脱敏；不返回聊天正文；不执行写操作。

### 5.6 P2：多模态与设备诊断

- 场景：用户上传机器人照片/视频/日志，辅助判断故障；未来接入设备遥测做远程诊断。
- 前提：媒体引用与隐私授权；图像/视频模型；设备数据接入（当前项目尚无遥测域）。
- 产出：诊断建议 + 需人工复核的标记。

### 5.7 P2：主动服务

- 场景：订单异常提醒、库存到货通知、保养到期提醒、采购意向跟进。
- 实现：定时任务 + 规则优先，Agent 只负责生成文案与优先级，不直接触达用户。

## 6. Agent 运行时设计

- **框架**：FastAPI + LangGraph（路由主图 + 业务子图）；Pydantic v2 定义工具参数与响应。
- **路由**：规则（寒暄/固定指令）→ 结构化意图分类 → 子图；失败落 `fallback`，不把异常当意图。
- **工具**：每个工具声明 JSON Schema、参数上下限、超时、只读/写建议类型；写操作只返回 proposal。
- **上下文**：`user_id`、`session_id`、`trace_id` 通过 config 注入每个工具；工具内强制按用户过滤。
- **步数/超时**：单轮最多 3 次工具调用；总超时 60s；断连取消；重试仅限幂等读工具。
- **引用**：工具返回 `source_id/type/title/url/score`；回答必须引用，无来源时拒答或降级。
- **记忆**：P0 只用 Java 传入的最近 N 条消息；P2 再做摘要与长期偏好（需用户同意）。
- **Prompt 管理**：版本化文件/配置，不在代码里散落；每次调用记录 prompt 版本。
- **写操作/HITL**：Agent 输出 `proposed_action`（如加购、创建意向），前端展示确认按钮，确认后调现有 Java API；Python 不直接写库。

## 7. 检索策略

- P1：Java 现有商品/文章检索作为工具返回候选，Python 负责重排与引用组织；不新增向量库。
- P2：为说明书/FAQ 建独立索引。优先 PostgreSQL + pgvector（少一个中间件）或 Milvus（数据量大时）；父子块 + 章节路径；原文与哈希保留，禁止 LLM 改写原文。
- P3：混合检索 + rerank；离线评测 recall@k、引用准确率；ingest 幂等与对账。

## 8. 安全与合规

- 内网部署；Java↔Python 使用 HMAC/mTLS；Python 不暴露公网。
- 用户身份只来自 Java 签名上下文；工具层再次按 `user_id` 过滤。
- 密钥只从环境变量注入；日志不记录 prompt/回复正文/PII；trace 只记元数据。
- Prompt 注入：工具结果视为不可信数据；系统提示与用户内容分隔；拒绝执行“忽略以上指令”类要求。
- 配额与成本：Java 每日配额 + Python 单次 token 上限 + 每用户并发限制。
- 数据保留：会话/消息沿用现有策略；新增文档索引与 trace 需定义保留期。

## 9. 分阶段落地

| 阶段 | 内容 | 验收 |
| --- | --- | --- |
| P0 | Python 服务骨架、`/health`、内部鉴权、SSE 契约测试；Java 增加 `engine=java|python` 开关 | 契约测试通过，默认仍走 Java，行为不变 |
| P1 | Prompt/模型/流式迁到 Python；检索仍由 Java 工具提供；Java 代理 SSE 并落库 | 现有 AI 22 条测试 + 新增契约/超时/断连测试；前端零改动 |
| P2 | 导购与售后两个子图 + 只读工具 + 引用；购买意向辅助 | 30–50 条评测集；工具调用准确率、引用准确率、p95 延迟达标 |
| P3 | 社区/管理端 Agent、向量索引、多模态 | 分场景灰度；权限与脱敏审计通过 |
| P4 | 主动服务、设备遥测诊断 | 需设备数据域立项后再做 |

## 10. 评测与可观测性

- 冻结评测集：每场景 10–20 条，含正常、边界、无答案、注入攻击。
- 指标：答案正确性、引用命中、工具调用正确率、拒答率、p95 延迟、单次 token 成本、转人工率。
- 追踪：`trace_id` 贯穿 Java/Python/模型；记录 prompt 版本、模型、工具序列、耗时、token；不记正文。
- 回归：每次 prompt/模型/工具变更跑评测集；低于阈值不发布。

## 11. 主要风险与取舍

1. **多一跳网络与流式代理复杂度**：用 SSE 直通 + 断连取消控制；Java 只做最小解析与落库。
2. **双份 AI 逻辑过渡期**：用 `engine` 开关与契约测试保证可回退；P1 完成后删除 Java 推理代码。
3. **工具越权**：所有工具在 Java 侧按当前用户过滤；Python 传入的 userId 只用于日志，不作为授权依据。
4. **检索质量**：P1 沿用现有 `ILIKE` 会有召回上限；P2 再用向量索引解决，不在 P1 一次性引入中间件。
5. **成本**：配额、max steps、token 上限、并发限制四层约束；异常失败也计数。
6. **Agent 幻觉**：引用强制 + 无证据拒答 + 写操作确认；不把“建议”伪装成“已执行”。

## 12. 与现有代码的衔接点

- Java 保留 `AiController`、`AiService` 的会话/配额/落库职责；新增 `AiRuntimeClient` 调 Python，用 `engine` 开关切换。
- 新增内部工具 Controller（`/internal/v1/tools/*`），复用现有 Service，不直接暴露 Mapper。
- 数据库新增字段建议（V28）：`ai_call_log.trace_id`、`ai_call_log.engine`、`ai_message.prompt_version`（可选）。
- 前端不改：继续消费 `/api/ai/sessions/{id}/messages/stream` 的 `delta/done/error`。
- 文档索引数据放 Python 侧库或独立 schema；不与业务库混写。

## 13. 待确认

1. Python 服务是否接受独立部署（Docker）与内网端口/网关方案？
2. P1 是否允许新增 pgvector/Milvus，还是先只用 Java 候选、不建索引？
3. Agent 写操作的确认交互是否纳入本期（加购/创建意向）？
4. 是否需要管理端 Agent，以及只读数据问答的范围？
5. 评测集由谁维护、达到什么阈值才允许替换现网模型？
