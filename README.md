# 机域

面向机器人软硬件的商城、技术社区与 AI 探索平台。

## 项目结构

- `app/frontend/apps/web`：用户端，默认端口 `5173`
- `app/frontend/apps/admin`：管理端，默认端口 `5174`
- `app/frontend/packages/shared`：前端公共类型和常量
- `app/frontend/packages/api-client`：前端 API 请求基础封装
- `app/backend`：Spring Boot 模块化单体后端（业务模块采用 `controller → service → mapper` MVC 分层）
- `prototypes/v2-3`：当前参考原型；`v1`、`v2-1`、`v2-2` 为归档与未采用版本（`v2-2` 曾在风格对照轮评估后未采用）
- `docs/README.md`：文档地图、分类索引与各模块最新指针
- `docs/rules`：治理、规范与工程骨架
- `docs/design`：产品需求、UI 规范与原型参考
- `docs/modules/auth`：登录鉴权域的任务书、API 与 Review 记录
- `docs/archive`：历史阶段与交接背景，仅供追溯

## 开发边界

当前参考原型是 `prototypes/v2-3`；正式前端不直接修改 `prototypes/` 下的原型工程。用户端、管理端和后端独立启动，但统一放在本仓库中维护。

开始文档阅读请先打开 [`docs/README.md`](docs/README.md)，按其中“给新会话/新 Codex 的阅读顺序”执行。

## 快速开始

1. 安装 JDK 21、Maven、Node.js/pnpm、PostgreSQL 18、Redis，并确认 `java -version`、`mvn -version`、`node --version`、`pnpm --version`、`psql --version`、`redis-cli ping` 可用。
2. 创建 `jiyu` 与 `jiyu_test` 数据库；首次启动后端会由 Flyway 自动迁移到 `app/backend/src/main/resources/db/migration/` 下的最新版本（当前 V25），不需手工执行迁移 SQL。
3. 复制 `.env.example` 作为填写模板，将变量导入 shell/IDE 运行配置（Spring Boot 不会自动读取 `.env`）；不要提交 `.env`。
4. 在 `app/backend` 下执行 `mvn spring-boot:run`（必须在此目录启动，避免媒体目录落到仓库根）。
5. 在 `app/frontend` 执行 `pnpm install`，再分别执行 `pnpm dev:web`（5173）和 `pnpm dev:admin`（5174）。
6. 详细依赖、环境变量、排查和演示步骤见 [`docs/modules/ops/运行手册-v1.md`](docs/modules/ops/运行手册-v1.md) 与 [`docs/modules/ops/演示动线-v1.md`](docs/modules/ops/演示动线-v1.md)。
