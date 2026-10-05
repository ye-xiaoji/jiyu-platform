# 机域正式前端

正式前端采用 pnpm workspace，当前包含：

- `apps/web`：用户端，开发端口 `5173`。
- `apps/admin`：管理端，开发端口 `5174`。
- `packages/api-client`：统一 API 请求与刷新逻辑。
- `packages/shared`：共享类型与展示常量。
- `packages/theme`：全局设计 token 与 Element Plus 主题映射。

## 常用命令

```powershell
cd E:\projectfamily\web-project\robotdemo1\app\frontend
pnpm install
pnpm --filter @jiyu/web dev
pnpm --filter @jiyu/admin dev
pnpm --filter @jiyu/web typecheck
pnpm --filter @jiyu/admin typecheck
pnpm --filter @jiyu/web build
pnpm --filter @jiyu/admin build
```

## 端口与代理

| 应用         | 开发端口 | `/api` 代理目标                                       |
| ------------ | -------- | ----------------------------------------------------- |
| `apps/web`   | `5173`   | `VITE_API_PROXY_TARGET`，缺省 `http://localhost:8084` |
| `apps/admin` | `5174`   | `VITE_API_PROXY_TARGET`，缺省 `http://localhost:8084` |

两侧都用 Vite 把 `/api` 代理到开发后端；需要指向其它后端实例（例如隔离复核实例）时，启动前设置环境变量 `VITE_API_PROXY_TARGET`，不要改动 `vite.config.ts` 的缺省值。

## 路由与边界

- 前端路由守卫**只控制交互入口可达性**（未登录跳登录页、已登录不进访客页、管理端强制改密跳转）；真正的权限与状态裁决始终由后端完成，前端不伪造权限或 token。
- 用户端公开路由为 `/`、`/mall`、`/products/:id`、`/community`、`/posts/:id`、`/forum`、`/articles/:id`；其余业务路由（含 `/ai`）需要登录。
- 管理端除 `/login` 外全部需要登录；具备强制改密标记的账号会被送到 `/change-password`，无强制改密时该页不可直达。
- 用户端与管理端的 catch-all 都重定向到 `/`。
- 逐条路由对照（v2-3 原型 ↔ 正式 web/admin，含守卫集合与计数自校验）见 [`docs/plan/正式前端迁移路由对照-v1.md`](../../../docs/plan/正式前端迁移路由对照-v1.md)。

## 原型边界

`prototypes/v2-3` 仅作为视觉、信息架构和交互参考，不参与正式运行时依赖；迁移时使用 `@jiyu/theme` 的 `--jiyu-*` token 和正式组件体系。
