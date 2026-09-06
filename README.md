# 机域

面向机器人软硬件的商城、技术社区与 AI 探索平台。

## 项目结构

- `frontend/apps/web`：用户端，默认端口 `5173`
- `frontend/apps/admin`：管理端，默认端口 `5174`
- `frontend/packages/shared`：前端公共类型和常量
- `frontend/packages/api-client`：前端 API 请求基础封装
- `backend`：Spring Boot 模块化单体后端
- `ui-prototype`：独立 UI 原型，仅作视觉与交互参考
- `docs/README.md`：文档地图、分类索引与各模块最新指针
- `docs/rules`：治理、规范与工程骨架
- `docs/design`：产品需求、UI 规范与原型参考
- `docs/modules/auth`：登录鉴权域的任务书、API 与 Review 记录
- `docs/archive`：历史阶段与交接背景，仅供追溯

## 开发边界

正式前端不会直接修改 `ui-prototype`。用户端、管理端和后端独立启动，但统一放在本仓库中维护。

开始文档阅读请先打开 [`docs/README.md`](docs/README.md)，按其中“给新会话/新 Codex 的阅读顺序”执行。
