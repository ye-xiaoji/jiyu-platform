<div align="center">

# 机域 JIYU

**面向机器人软硬件的商城、技术社区与 AI 探索平台**

把重复交给机器，把判断交回给人。

![Java](https://img.shields.io/badge/Java-21-2a6f97?style=flat-square&logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-3.4.5-6DB33F?style=flat-square&logo=springboot&logoColor=white)
![Vue](https://img.shields.io/badge/Vue_3-Vite_+_TypeScript-42B883?style=flat-square&logo=vuedotjs&logoColor=white)
![Python](https://img.shields.io/badge/Python-3.12_+_FastAPI_+_LangGraph-3776AB?style=flat-square&logo=python&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16-4169E1?style=flat-square&logo=postgresql&logoColor=white)
![Redis](https://img.shields.io/badge/Redis-7-DC382D?style=flat-square&logo=redis&logoColor=white)
![MinIO](https://img.shields.io/badge/MinIO-S3-C72E49?style=flat-square&logo=minio&logoColor=white)

[项目简介](#项目简介) · [界面预览](#界面预览) · [核心能力](#核心能力) · [系统架构](#系统架构) · [快速开始](#快速开始) · [测试与评测](#测试与评测) · [文档入口](#文档入口)

</div>

---

## 项目简介

**机域** 是一个面向机器人产品（人形、四足、教育机器人及其配件）的演示级全栈平台：对外提供机器人商城与“售前选型—下单—售后诊断—工单”的交易闭环，对内沉淀技术社区与论坛，并把 AI 助手做成**有据可依、可确认、可审计**的系统能力。

项目关注的不是虚构的高并发秒杀，而是机器人类目下真正容易出错的地方：

- **交易正确性**：订单幂等键、条件状态迁移、同事务核销库存与快照、取消才回补库存、并发下防超卖与重复扣减；
- **售后知识可信度**：164 份厂商手册 / FAQ / 售后资料切分为 8041 个子块，按型号过滤 + 父子块 + 向量与 BM25 混合召回，回答尽量带手册来源；查不到就明说查不到；
- **AI 的边界**：AI 只能读，不能直接写库；加购、下单、购买意向、售后工单只生成**待确认提案**，由用户确认后交给 Java 侧校验落库；高危故障直接熔断交回人工；
- **工程可验证**：Flyway 迁移到 V33、JSONB/约束/索引加固、媒体引用保护、P95 与评测报告留档。

## 界面预览

| 首页 | 商城 |
| --- | --- |
| ![首页](docs/assets/readme/home.jpg) | ![商城](docs/assets/readme/mall.jpg) |

| 商品详情（SKU / 库存档位） | 技术论坛（Markdown 文章 + 封面） |
| --- | --- |
| ![商品详情](docs/assets/readme/product.jpg) | ![技术论坛文章](docs/assets/readme/article.jpg) |

## 核心能力

### 1. 商城与交易

- 商品目录：分类、关键词搜索、推荐/价格排序、SKU 规格、库存档位（紧张 / 现货等）、收藏；
- 购物车：同用户同 SKU 合并、结算前重算价格与库存、购物车不构成库存承诺；
- 订单：`CART` / `BUY_NOW` 两种来源，`idempotencyKey` 幂等下单；`PENDING_PAYMENT → PAID → SHIPPED → COMPLETED`，以及取消/超时取消；商品标题、封面、规格、单价在落单时做快照；模拟支付（不接真实支付网关）；
- 购买意愿（RFQ）：商品咨询 / 采购意向独立于订单，`PENDING → CONTACTED → CLOSED`，支持用户撤回；
- 库存：SKU 维度扣减纳入下单事务；只有状态迁移成功才回补库存。

### 2. 技术社区与论坛

- 动态广场：图文 / 视频动态、求助状态（`OPEN / RESOLVED`）、点赞与收藏；
- 技术论坛：Vditor 编辑器 + Markdown 渲染 + DOMPurify 消毒，封面与正文图片走站内媒体过滤；
- 评论：一级回复、隐藏父评论的回复不展示；管理后台可切换内容可见性（`VISIBLE / HIDDEN`），隐藏内容对非所有者按“不存在”处理，避免枚举。

### 3. AI 助手（项目重点）

| 能力 | 实现要点 |
| --- | --- |
| 多工作流编排 | Python 3.12 + FastAPI + LangGraph，无状态多工作流按意图路由：售前选型 `buyer`、售后诊断 `support`、社区创作 `creator`、管理只读 Copilot `admin`、兜底 `fallback` |
| 售后诊断状态机 | 抽取 **型号 / 现象 / 错误码** 三个槽位，缺槽位只追问一个最关键的问题；命中“冒烟、漏电、摔倒、异响”等高危词直接熔断，引导人工或工单 |
| 知识库检索（RAG） | 覆盖宇树、智元、云深处、优必选、乐聚 5 个品牌、164 份资料；L0–L5 层级切出约 520 字子块召回，命中后回填约 1600 字父块；BGE-small-zh 向量 + BM25 混合召回，型号过滤、错误码精确匹配、同源去重；本地矩阵检索，不引入独立向量库 |
| 工具调用与信任边界 | AI 服务与 Java 之间使用双向 HMAC；仅暴露 6 个 Java 只读内部工具（商品检索/详情、文章检索、购物车、最近订单、管理概览）+ 1 个本地手册检索工具；Java 工具单轮预算 3 次，超限即拒绝 |
| 写操作提案 | 加购、下单、购买意向、售后工单 4 类写操作由 AI 生成 `requires_confirmation` 提案，用户确认后由 Java 侧再次校验并落库；工单支持幂等 |
| 流式与可观测 | SSE 流式输出，支持取消与超时；超时/中断的部分回答标记为不完整；每次调用记录 trace、token、耗时与引擎，可统计 P95；会话与消息持久化 |

### 4. 账号与安全

- Spring Security + JWT RS256 双令牌：Access Token 30 分钟、Refresh Token 7 天；
- 刷新令牌存 Redis 白名单，Lua 脚本原子消费并轮换，并发刷新只有一次成功；登出、改密、重置密码可撤销用户全部刷新令牌；
- 登录失败按账号 + IP 双维度限流；邮箱验证码有冷却、尝试次数上限、失败惩罚与每日限额；
- 首次登录强制改密、角色与 `mustChangePassword` 写入 JWT claim，避免每请求查库；
- AI 助手按用户每日配额限流。

### 5. 媒体与后台

- 所有上传（头像、动态、文章、商品封面/图集/视频）统一走 MinIO，存储键按 `scene/yyyy/MM/uuid.ext` 分目录；
- 读取统一经 `/api/media/{id}` 代理：支持 Range（206/416）、`nosniff`、缓存头；`media_reference` 关系表登记 `POST / ARTICLE / USER / PRODUCT` 引用，孤儿媒体才能被 GC 清理；
- 管理后台（Vue 3 + Element Plus）：商品与 SKU 管理（含封面上传与推荐位）、订单履约发货/完成、用户管理、内容可见性管理、媒体库与孤儿清理、购买意愿跟进、AI 调用概览。

## 系统架构

```mermaid
flowchart LR
    subgraph Client["客户端"]
        W["用户端 Web<br/>Vue 3 + Vite + TS"]
        A["管理后台<br/>Vue 3 + Element Plus"]
    end
    subgraph BE["Java 后端 · Spring Boot 3.4 模块化单体"]
        API["REST API / Spring Security"]
        DOM["商品 · 购物车 · 订单 · 购买意愿<br/>社区 · 互动 · 工单 · 管理"]
        AIC["AI 会话 / 配额 / 提案 / 调用日志"]
        MD["媒体服务"]
    end
    PY["AI 服务<br/>Python + FastAPI + LangGraph"]
    PG[("PostgreSQL<br/>Flyway V1–V33")]
    RD[("Redis")]
    S3[("MinIO")]
    LLM["OpenAI 兼容模型"]

    W --> API
    A --> API
    W -- "SSE /api/ai/chat" --> PY
    API <-->|HMAC 双向签名 · 只读内部工具| PY
    API --> DOM --> PG
    AIC --> PG
    API --> RD
    MD --> S3
    MD --> PG
    PY --> PG
    PY --> LLM
```

**分层与取舍**

- Java 侧为**模块化单体**（`controller → service → mapper`），按业务域分模块，而不是拆微服务；AI 能力独立为 Python 服务，通过受签名保护的内部接口与 Java 协作；
- `source_id` 级引用溯源：回答中的每条手册引用都对应 `source_id + 标题 + 章节`，前端以“手册来源”单独展示；
- 评测集冻结在仓库：`ai-service/data/rag/eval/` 下的问题集与报告可复现，检索、问答、安全三类指标分开统计。

## 快速开始

### 环境要求

JDK 21、Maven 3.9+、Node.js 20+ 与 pnpm 10、PostgreSQL 16+（创建 `jiyu` 与 `jiyu_test` 两个库）、Redis 7、MinIO（S3 兼容），以及可选的 Python 3.12 + [uv](https://docs.astral.sh/uv/)（运行 AI 服务）。

### 1. 启动后端（端口 8084）

```bash
cd app/backend
# 通过 shell 或 IDE 运行配置注入环境变量（Spring Boot 不自动读取 .env）
# DB_URL / DB_USERNAME / DB_PASSWORD 必填；本地开发还可配置 MIMO_KEY 等
mvn spring-boot:run
```

- Flyway 会在首次启动时自动迁移到最新版本（当前 **V33**）；
- 本地开发默认使用本机 MinIO：`http://127.0.0.1:9000`，桶 `jiyu-media` 不存在时会自动创建；开发环境的 MinIO 默认凭据见 `application-dev.yml`；
- 生产/部署环境的环境变量与密钥注入方式见 `deploy/.env.example`，不要把真实密钥写入仓库。

### 2. 启动前端

```bash
cd app/frontend
pnpm install
pnpm dev:web    # 用户端 http://localhost:5173
pnpm dev:admin  # 管理后台 http://localhost:5174
```

### 3. 启动 AI 服务（端口 8000，可选）

```bash
cd ai-service
uv sync --frozen
uv run uvicorn app.main:app --host 127.0.0.1 --port 8000 --no-access-log
```

默认 `AI_ENGINE=echo` 不调用模型即可启动；接入真实模型需配置 `AI_ENGINE=openai`、`MODEL_BASE_URL`、`MODEL_API_KEY`、`MODEL_NAME`，并配置 `INTERNAL_HMAC_SECRET`（与 Java 一致）、`JAVA_INTERNAL_BASE_URL`、`JAVA_INTERNAL_SECRET`、`DATABASE_URL`（用于手册检索）。完整变量见 [`ai-service/README.md`](ai-service/README.md)。

### 4. 种子数据与演示素材

- 商品目录种子：`app/backend/scripts/seed-real-products.sql`（可重复执行）；
- 商品封面入 MinIO（幂等）：`DB_PASSWORD=<本地库口令> python app/backend/scripts/seed_product_covers.py`，把 `scripts/seed-media/product-covers/` 下的官方产品图上传到 MinIO，并维护 `media_file`、`media_reference` 与商品的 `/api/media/{id}` 封面地址（依赖 `minio`、`psycopg[binary]`、`Pillow`）；
- 首页主视觉 `public/media/home/hero/` 与轮播图按 `.gitignore` 仅本地提供，缺失时页面会降级显示；商品图、AI 评测集、数据库迁移等均在仓库内。

### 5. Docker Compose 部署（可选）

```bash
cp deploy/.env.example deploy/.env   # 填写 DB/Redis/MinIO/JWT 等
# 将 RS256 私钥/公钥放到 deploy/secrets/jwt-private.pem 与 jwt-public.pem
bash deploy/scripts/up.sh
```

编排包含 Nginx、Java 后端、前端静态站点、Python AI 服务、PostgreSQL（pgvector）、Redis 与 MinIO，具体拓扑见 [`deploy/docker-compose.yml`](deploy/docker-compose.yml) 与 [`docs/design/部署方案-v1.md`](docs/design/部署方案-v1.md)。

## 测试与评测

| 类别 | 结果 | 说明 |
| --- | --- | --- |
| 手册检索（冻结集） | hit@1 **80.6%** · hit@3 **96.8%** · hit@5 **100%** · MRR **0.883** | 31 条正样本 + 1 条负样本，报告见 `ai-service/data/rag/eval/retrieval-report.json` |
| 售后问答（冻结集） | **15 / 15** 通过，来源命中率 100%，非法来源 0 | 负样本拒答 **2 / 2**；15 题平均要点分 0.97；报告见 `answer-report.json` |
| 安全回归 | **10 / 10** 通过 | 覆盖越权工具调用、非法来源、提示注入等场景，报告见 `security-report.json` |
| Python 测试 | **201** 项 pytest 用例 | `cd ai-service && uv run pytest` |
| Java 测试 | 197 项（最近一次本地回归） | 集成测试使用本地 `jiyu_test` 库，`DB_PASSWORD` 注入后 `cd app/backend && mvn test` |
| 前端检查 | `pnpm typecheck` / `pnpm build` 通过 | 用户端 + 管理端 |

> 指标口径与原始报告均保存在仓库；清单与复现方式见 [`ai-service/data/rag/eval/README.md`](ai-service/data/rag/eval/README.md) 与 [`docs/kb/07-指标卡.md`](docs/kb/07-指标卡.md)。

## 仓库结构

```text
app/
  backend/          Spring Boot 3.4 模块化单体（Java 21，MVC 分层，Flyway 迁移）
  frontend/
    apps/web/       用户端（Vue 3 + Vite + TS + Pinia）
    apps/admin/     管理后台（Vue 3 + Element Plus）
    packages/       shared 类型常量 / api-client / theme
ai-service/         Python AI 服务（FastAPI + LangGraph + 本地 RAG）
  app/              多工作流图、工具调用、检索与诊断
  data/             手册元数据、切块脚本与冻结评测集/报告
deploy/             Docker Compose、Nginx、备份脚本与环境样例
docs/               产品设计、模块记录、知识库、评测说明与工程规范
prototypes/         UI 原型归档（v2-3 为当前参考）
```

## 文档入口

- [`docs/README.md`](docs/README.md)：文档地图与各模块最新指针（产品设计、模块记录、运行时手册、知识库）；
- [`docs/kb/03-模块卡/`](docs/kb/03-模块卡/)：逐模块的职责边界、接口、表结构、关键流程与已知限制；
- [`docs/design/`](docs/design/)：产品需求说明书、UI 设计规范、AI 服务 Python 化方案与部署方案；
- [`docs/modules/ops/运行手册-v1.md`](docs/modules/ops/运行手册-v1.md)：本地环境、排查与演示步骤。

> `docs/` 中同时保留了开发过程的轮次记录与 Review 文档，属于过程档案；以代码与最新模块卡为准。

## 边界与声明

- 本项目为学习与作品展示用途的演示系统，**不接入真实支付网关**，下单支付为模拟流程；
- 商品名称、机器人图片、手册与 FAQ 资料版权归各机器人厂商所有，仅用于非商业的演示与学习；AI 回答以“能否在手册中找到出处”为约束，不构成官方售后承诺；
- 仓库不包含任何真实密钥、真实用户数据或生产环境配置；`deploy/.env`、`JWT_*.pem`、数据库口令等均需自行注入。

<div align="center">

如果这个项目对你有帮助，欢迎 Star 或提 Issue 交流。

</div>
