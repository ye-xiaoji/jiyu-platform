# 前端基础设施 api-client v1：代码 Review 跟进指南

## 推荐检查顺序

1. 先看 `packages/api-client/src/http.ts`，确认 axios 实例、token 注入、业务错误转换和非 JSON 响应兜底。
2. 再看 `packages/api-client/src/index.ts`，确认业务函数对外签名保持稳定，`me()` 和 `logout(refreshToken)` 已按任务书收敛。
3. 检查 `packages/api-client/package.json` 与 `pnpm-lock.yaml`，确认只有 axios 是本轮新增依赖，并核对实际版本。
4. 看 web/admin 两端 `main.ts`，确认 createPinia 后、mount 前完成 `configureAuth` 注入，且 api-client 没有反向依赖 pinia、vue 或 router。
5. 看 web/admin 两套 `stores/auth.ts`，确认 `loadMe`、`renew`、`signOut` 使用新 api-client 接口，并在失效状态下清理本地会话。
6. 看 web/admin 两端视图，确认 `loadMe` 失败后统一依据 `isAuthenticated` 跳转，不再在视图层重复判断 HTTP 状态。
7. 最后检查目录移动和 `SiteHeader.vue`：确认旧文件已移除、import 路径正确、具名 `actions` 插槽覆盖登录页搜索/购物车/登录胶囊和工作台退出按钮。
8. 运行 `pnpm --dir app/frontend run typecheck`、`pnpm --dir app/frontend run build`，再进行浏览器 Network 手测。

## 重点 Review 项

### api-client 解耦

- `packages/api-client` 内禁止出现 `pinia`、`vue-router` 或 `from "vue"` 导入。
- token 唯一来源是 `configureAuth` 注入的 getter；业务 store 和视图不应手动拼接 `Authorization`。
- `ApiError` 必须保留 `message`、`status`、`code`，并保持 `instanceof ApiError` 可用。

### 401 单飞刷新

- 普通请求返回 401 时才进入刷新流程；业务失败（HTTP 200 且 `code !== "OK"`）不能触发刷新。
- refresh 请求必须标记为不可刷新，避免 refresh 401 或 `REFRESH_TOKEN_INVALID` 递归刷新。
- 模块级 `refreshPromise` 保证并发 401 共用一次 refresh；原请求只允许自动重放一次。
- 刷新失败采用 fail-closed 策略：清理本地会话并由应用层跳转 `/login`。这是有意取舍，避免继续使用无法可信续期的会话。
- `onTokensRefreshed` 允许返回 Promise，刷新流程必须等待 token 持久化完成后才允许原请求重放；refresh 请求不附带失效 access token。

### 双端会话边界

- `loadMe()` 的 401/403、`ACCOUNT_DISABLED`、`AUTH_REQUIRED` 均应清理会话并重新抛出。
- 角色不符仍由对应 store 判定并返回 403 语义；生产安全边界仍以后端为准。
- `renew()` 只返回 `refreshSession()` 结果，token 持久化由 `onTokensRefreshed` 统一完成。

## 本轮改动文件

- `app/frontend/packages/api-client/package.json`
- `app/frontend/packages/api-client/src/http.ts`
- `app/frontend/packages/api-client/src/index.ts`
- `app/frontend/pnpm-lock.yaml`
- `app/frontend/apps/web/src/main.ts`
- `app/frontend/apps/web/src/stores/auth.ts`
- `app/frontend/apps/web/src/router/index.ts`
- `app/frontend/apps/web/src/components/SiteHeader.vue`
- `app/frontend/apps/web/src/views/auth/AuthView.vue`
- `app/frontend/apps/web/src/views/home/HomeView.vue`
- `app/frontend/apps/web/src/composables/useResendCountdown.ts`
- `app/frontend/apps/admin/src/main.ts`
- `app/frontend/apps/admin/src/stores/auth.ts`
- `app/frontend/apps/admin/src/router/index.ts`
- `app/frontend/apps/admin/src/views/login/AdminLoginView.vue`
- `app/frontend/apps/admin/src/views/home/AdminHomeView.vue`
- `docs/modules/auth/前端基础设施-api-client-v1.md`

## 验收记录

- axios 实际锁定版本：`1.20.0`。
- `pnpm --dir app/frontend run typecheck`：通过。
- `pnpm --dir app/frontend run build`：通过；仅保留 Element Plus 大包体积提示。
- 用户端 Network：篡改 access token、保留 refresh token 后观察到 `me → refresh → me`，refresh 1 次、me 2 次，刷新后留在工作台。
- 管理端 Network：同样观察到 `me → refresh → me`，refresh 1 次、me 2 次，刷新后留在管理工作台。
- 用户端失效会话：删除 refresh token 后，me 1 次、refresh 0 次，localStorage 清理并跳转 `/login`。
- 管理端失效会话：删除 refresh token 后，me 1 次、refresh 0 次，localStorage 清理并跳转 `/login`。
- 账号禁用场景未在本轮额外修改数据库；并发请求的单飞约束由模块级 `refreshPromise` 实现，页面 Network 验收采用真实隔离 Edge 页面观测。
- 复审收尾：临时将双端 `onTokensRefreshed` 包装为 50ms 异步回调进行验证后已还原；refresh 请求已确认不再携带失效 Authorization。由于隔离页面 refresh token 轮换状态导致页面侧 403，该次异步页面验收不记为通过；直接后端和 Vite 代理 refresh 请求均返回 200。最终代码已通过 typecheck/build。

## P0 表单复测记录

- 已修复 `AuthView.vue` 的 Element Plus 必需绑定：`<el-form ref="formRef" :model="form" :rules="rules">`。此前缺少 `:model` 会使输入值未进入校验模型，表现为输入后仍提示“请输入”、提交无请求。
- 已删除 `syncAutofilledFields`、`syncField`、`setFormRef` 及相关 `blur` DOM hack；输入值统一由 `v-model` 写入 `form`。模式切换改经 `switchMode`，统一 `nextTick` 后 `clearValidate()`。
- `vue-tsc --noEmit -p app/frontend/apps/web/tsconfig.json`：通过。
- 用户已在本地复核五条浏览器旅程通过：普通登录、自动填充登录、注册→输入验证码→登录、错误验证码提示、重发验证码 60 秒倒计时、退出登录。

## 后续风险与留意事项

- 当前 token 仍存于 `localStorage`，后续需评估 XSS 风险和更安全的 Cookie 方案。
- 当前未实现 refresh 自动重试之外的请求队列、登录限流、防爆破、access 黑名单和 refresh 重用检测。
- 两端仍各自加载 Element Plus，构建存在大 chunk 警告；后续可做路由懒加载和组件按需拆分。
- `SiteHeader` 当前只抽取用户端公共头部；管理端侧栏暂不抽象，待商品/订单等页面出现后再评估布局组件。
