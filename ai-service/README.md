# Python AI 服务

Python 3.12 + FastAPI + LangGraph；模型走 OpenAI 兼容接口，业务事实由 Java 只读工具提供，
厂商手册由本服务做本地向量检索。默认 `AI_ENGINE=echo`，不配模型也能启动。

```powershell
cd ai-service
uv sync --frozen
$env:INTERNAL_HMAC_SECRET="local-development-only-change-me"
$env:JAVA_INTERNAL_BASE_URL="http://127.0.0.1:8084"
$env:JAVA_INTERNAL_SECRET="local-development-only-change-me"
# 本地手册检索可选；不配 DATABASE_URL 时只关闭手册召回。
$env:DATABASE_URL="postgresql://postgres:<password>@127.0.0.1:5432/jiyu"
$env:AI_ENGINE="openai"
$env:MODEL_BASE_URL="https://api.xiaomimimo.com"
$env:MODEL_API_KEY="<key>"
$env:MODEL_NAME="mimo-v2.6-flash"
uv run uvicorn app.main:app --host 127.0.0.1 --port 8000 --no-access-log
uv run pytest
```

## 环境变量

| 变量 | 说明 |
| --- | --- |
| `INTERNAL_HMAC_SECRET` | 必填；入站 `/internal/**` 校验，需与 Java 一致 |
| `JAVA_INTERNAL_BASE_URL`、`JAVA_INTERNAL_SECRET` | Java 只读工具与出站 HMAC；未配置时检索降级 |
| `AI_ENGINE`、`MODEL_BASE_URL`、`MODEL_API_KEY`、`MODEL_NAME` | 模型配置；`echo` 或空配置不调用上游 |
| `DATABASE_URL` | PostgreSQL 连接串；为空时关闭手册检索 |
| `EMBEDDING_MODEL` | 默认 `BAAI/bge-small-zh-v1.5`（512 维） |
| `FASTEMBED_CACHE_PATH` | 模型缓存目录，默认 `ai-service/models/fastembed` |
| `MANUAL_TOP_K`、`MANUAL_MIN_SCORE` | 手册召回条数与最低余弦分，默认 5 / 0.32 |
| `MAX_TOOL_CALLS` | 单轮 Java 工具预算，默认 3；本地手册检索不占此预算 |

`/health`、`/ready` 不调用上游；`/ready` 额外返回 `manualsConfigured`、`manualsLoaded`。
HF 下载不通时可设 `HF_ENDPOINT=https://hf-mirror.com`。部署示例见 `../deploy/.env.example`。

## 手册 RAG

语料分层与采集清单见 `data/rag/README.md`。本服务只读 `ai_chunk`，不写业务表。

```bash
# 1. 生成 L2 文档 / L3 元数据
uv run python data/tools/build_rag_layer.py
# 2. 切块（520 字以内，适配 512 token 的 BGE）
uv run python data/tools/build_chunks.py
# 3. 向量入库（需先由后端 Flyway 建好 ai_chunk）
DATABASE_URL=... uv run python data/tools/ingest_chunks.py
# 4. 32 条种子问题的召回评测
DATABASE_URL=... uv run python data/tools/eval_retrieval.py --out data/rag/eval/retrieval-report.json
# 5. 15 题答案级评测（需 Java + 模型 + 本服务都在运行）
INTERNAL_HMAC_SECRET=... uv run python data/tools/eval_agent.py
# 6. 10 类安全回归
INTERNAL_HMAC_SECRET=... uv run python data/tools/eval_security.py
```

检索流程：问题 → 型号/品牌识别并过滤 → BGE 查询向量 → 进程内余弦排序 → 同一来源最多 2 条 →
注入 `MANUAL` 引用；电池/保养类问题回填父块窗口并单独抽取关键短句；售前对比会按识别出的型号逐个查商品，避免长问句漏召回。当前约 8k 切块、512 维，进程内矩阵乘法足够；后续如需 ANN，可在部署库启用
pgvector 并把 `embedding` 迁移为 `vector(512)`，调用方无需改动。

答案级基线见 `data/rag/eval/README.md`：15 题真实链路多轮 13/15–15/15，最新 15/15、平均要点 0.97、负样本拒答 2/2；召回 hit@1 80.6%、hit@3 96.8%、hit@5 100%、MRR 0.883。错误码查询走 BM25，其余以向量为主；真正的父块表仍是下一步。

## 售后诊断状态机

`workflow=support` 时先做确定性槽位抽取，再决定是否调用模型：

- 槽位：型号、现象、错误码（`0x...`）、安全等级；
- 缺型号/缺现象时只问一个最关键问题，不调用工具和模型；
- 冒烟、焦味、鼓包、漏液等高危词直接返回停机/断电/撤离建议；
- 其余情况把「型号 + 现象 + 错误码 + 安全等级」注入售后提示词，再检索手册按步骤回答；
- 状态每轮从当前消息 + Java 历史重建，不使用 Checkpointer，避免与 Java 会话双写。

## 端点

- `POST /internal/v1/chat`、`/chat/stream`：普通问答，SSE 事件为 `delta` / `done` / `error`。
- `POST /internal/v1/agent/run`：同一图的结果快照，带 `workflow`、`intent`、`toolCalls`。
- `/internal/**` 使用 HMAC-SHA256；用户身份只来自签名上下文。

只读工具：商品搜索/详情、文章搜索、购物车、最近订单、管理端概览、手册检索。
写操作只返回 `requires_confirmation` 提案，不直接执行；售后工单提案为
`create_service_ticket`，由前端确认后调用 Java `/api/service-tickets` 落单。
