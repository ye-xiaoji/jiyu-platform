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

用户端默认使用 `5173`，管理端默认使用 `5174`；两者通过 Vite 将 `/api` 代理到开发后端 `8084`。正式权限最终由后端校验，前端路由守卫只负责交互入口。

`prototypes/v2-3` 仅作为视觉、信息架构和交互参考，不参与正式运行时依赖；迁移时使用 `@jiyu/theme` 的 `--jiyu-*` token 和正式组件体系。
