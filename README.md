# 机域

面向机器人软硬件的商城、技术社区与 AI 探索平台。

## 项目结构

- `frontend/apps/web`：用户端，默认端口 `5173`
- `frontend/apps/admin`：管理端，默认端口 `5174`
- `frontend/packages/shared`：前端公共类型和常量
- `frontend/packages/api-client`：前端 API 请求基础封装
- `backend`：Spring Boot 模块化单体后端
- `ui-prototype`：独立 UI 原型，仅作视觉与交互参考
- `docs`：产品、架构、接口与开发协作文档

## 开发边界

正式前端不会直接修改 `ui-prototype`。用户端、管理端和后端独立启动，但统一放在本仓库中维护。

