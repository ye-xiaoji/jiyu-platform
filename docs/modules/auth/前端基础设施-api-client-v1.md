# 前端 api-client 基础设施轮 v1（任务书）

> 决策已与项目所有者/评审确认：api-client 切换 axios、token 自动附加（注入式，不反向依赖 pinia）、401 单飞刷新、目录结构整理（参考 vue-rabbit，按 monorepo 裁剪）。本文档为 codex 落地任务书与评审验收依据。
> 原则：不改后端、不改 `prototypes/v1`、不改 shared 类型契约、不引入除 axios 以外的新依赖、不动页面视觉（AuthView 一处已批准的一行修复除外）。

## 一、本轮范围

1. `@jiyu/api-client` 由原生 fetch 切换为 **axios**，并保持对外函数名/返回类型不变（除两处签名简化，见 3.2）。
2. 新增 **`configureAuth` 注入机制**：client 不 import pinia/vue，token 由应用启动时注入的 getter 提供。
3. 新增 **401 单飞刷新**：并发多个请求 401 时只发起一次 refresh，成功后原请求自动重放；失败统一清理会话。
4. 目录结构整理（web/admin 两 App），抽出共享 `SiteHeader`。
5. 会话失效处理集中化：刷新失败 / `me` 返回 401/403/`ACCOUNT_DISABLED`/`AUTH_REQUIRED` → 清存储并跳 `/login`。

## 二、背景契约（不要破坏）

- 后端语义：业务失败 = HTTP 200 + 非 `OK` 的 code；鉴权失败 = HTTP 401（`TOKEN_INVALID`/`TOKEN_EXPIRED`/`AUTH_REQUIRED`）/403（`FORBIDDEN`）；`/api/auth/refresh` 刷新令牌失效时返回 **HTTP 200 + `REFRESH_TOKEN_INVALID`**。
- 前端错误形态：`ApiError { message, status, code }`，现有 store/视图大量依赖 `instanceof ApiError` 与 `.status/.code/.message`，**必须保持同名字段与抛出行为**。
- 成功响应形态：现有函数返回完整 `ApiResponse<T>`，调用方取 `.data`；保持返回 `ApiResponse<T>` 不变（axios 层做内部解包即可）。
- `packages/api-client` 保持无框架依赖：**禁止 import pinia/vue/vue-router**（评审会 grep 验证）。

## 三、任务明细

### 3.1 api-client：axios 实例与拦截器

- `packages/api-client/package.json` 增加 `axios`（选当前最新稳定 1.x，版本记入验收结果）。
- 建议文件拆分（保持公共入口 `index.ts` re-export）：
  ```text
  packages/api-client/src/
    http.ts      # axios 实例 + configureAuth + 拦截器 + refreshSession
    index.ts     # ApiError + 各业务函数（register/verify/login/refresh/logout/me 等）
  ```
- **configureAuth（关键设计）**：
  ```ts
  export type AuthContext = {
    getAccessToken: () => string | null;
    getRefreshToken: () => string | null;
    onTokensRefreshed: (tokens: TokenResponse) => void; // 由 store 持久化
    onUnauthorized: () => void; // 由应用层负责清存储+跳登录
  };
  export function configureAuth(ctx: AuthContext): void;
  ```
- **请求拦截器**：每个请求自动附加 `Authorization: Bearer <getAccessToken()>`（对登录/注册/刷新等放行接口无副作用，后端会忽略无效头）。
- **响应处理**：
  - HTTP 2xx：返回完整 `ApiResponse`；若 `code !== "OK"` → reject `ApiError(code 业务码, status, message)`（业务失败分支，不触发刷新）。
  - HTTP 401（仅对非 refresh 请求）：触发单飞刷新（见下），成功后以新 token 重放原请求一次；刷新失败/不可行 → `onUnauthorized()` 并 reject 原 `ApiError`。
  - HTTP 401 来自 refresh 请求本身：直接视为刷新失败（不递归刷新）。
  - 其他错误（网络/5xx/4xx 非 401）：尝试解析响应体为 `ApiResponse` 取 message，否则给通用文案，reject `ApiError`。
- **单飞刷新实现要点**：模块级共享 `refreshPromise`；并发 401 复用同一 Promise；内部调用 refresh 接口取得新 `TokenResponse` → `onTokensRefreshed` 持久化 → resolve；只允许重放一次（标记原请求 config，防死循环）。
- 导出 `refreshSession(): Promise<boolean>`：显式刷新入口，供 store 的 renew 与未来守卫复用（成功经 `onTokensRefreshed` 已持久化，失败返回 false 并触发 `onUnauthorized`）。

### 3.2 业务函数签名（两处简化，其余不变）

- `me()`：不再传 accessToken（拦截器自动附加）。
- `logout(refreshToken: string)`：不再传 accessToken。
- 其余（register/sendVerificationCode/verifyEmail/login/refresh）签名不变，内部改走 axios 实例。

### 3.3 双端 main.ts 接线（configureAuth）

- 两 App `main.ts`：`createPinia` 后、`mount` 前调用 `configureAuth`，闭包引用 store 实例与 router：
  - `getAccessToken/getRefreshToken` → 读对应 store 的 `session`；
  - `onTokensRefreshed` → `store.save(tokens)`；
  - `onUnauthorized` → `store.clear()` + `router.push("/login")`。
- 顺序注意：用 `useAuthStore(pinia)` 取实例再 configure，避免在 store 模块顶层 import router/pinia。

### 3.4 双端 store 适配

- `loadMe()`：无参调用 `me()`；catch 中会话失效判定扩展为：`status===401/403` **或** `code===ACCOUNT_DISABLED` **或** `code===AUTH_REQUIRED` → `clear()` 后 rethrow（角色不符逻辑保留）。
- `renew()`：改为 `return refreshSession()`（持久化已在回调内完成；失败时 store 已被 onUnauthorized 清理，renew 仅返回布尔）。
- `signOut()`：`logout(session.refreshToken)`（access 由拦截器附加）。
- web/admin 两套 store 同步修改，保持行为一致。

### 3.5 视图层收敛

- web `HomeView.vue`、admin `AdminHomeView.vue`：`onMounted` 改为 `await auth.loadMe().catch(() => undefined); if (!auth.isAuthenticated) await router.push("/login");`——删除原先按 401/403 分支的跳转逻辑（已集中到失效处理）。
- `AuthView.vue`：顺手应用已批准的一行修复——`submit()` 中 `formRef.value?.validate()` 改为 `.validate().catch(() => false)`。
- 其余视图不动。

### 3.6 目录结构整理（参考 vue-rabbit，按 monorepo 裁剪）

目标结构（web 与 admin 同构，示例为 web）：

```text
apps/web/src/
  main.ts            # 保持
  env.d.ts           # 保持
  stores/auth.ts     # 由 auth.ts 移入
  router/index.ts    # 由 router.ts 移入
  components/SiteHeader.vue   # 抽出两页共用的站点头（品牌标+导航+actions 插槽）
  views/auth/AuthView.vue
  views/home/HomeView.vue
```

- `SiteHeader.vue`：品牌标（旋转 R + 机域 + ROBOTICS & AI COMMUNITY）+ 主导航 + **actions 具名插槽**；AuthView 传入搜索/购物车/登录胶囊，HomeView 传入退出按钮；两页视觉必须与现状完全一致（纯抽取，禁止改样式值）。
- 可选（不强制，做了要在验收注明）：`composables/useResendCountdown.ts` 抽出倒计时逻辑。
- admin 端：`stores/auth.ts`、`router/index.ts`、`views/login/AdminLoginView.vue`、`views/home/AdminHomeView.vue`；侧栏只有一个页面在用，**本轮不抽 AdminLayout**（等商品管理页出现再抽，避免为单实例抽象）。
- 所有 import 路径随移动更新；行为与样式零变化（纯搬迁+SiteHeader 抽取），diff 应清晰可分。

## 四、明确不做（红线）

1. 不引入测试框架/不新增除 axios 外的依赖（`onUnauthorized`/单飞逻辑的手动验收步骤见下）。
2. 不引入"每次路由 await me()"的 async 守卫——401 单飞已覆盖过期主路径；避免每导航多发请求。
3. 不改后端、不改 shared 类型、不改 `prototypes/v1`、不动页面视觉（除 3.5 已批准的一行）。
4. 不在 api-client 内 import pinia/vue/router（注入式解耦是硬性要求）。

## 五、验收标准（全部满足）

1. 代码层：`packages/api-client` 内 grep 无 `pinia|vue-router|from "vue"`；`configureAuth` 为唯一 token 来源（store/视图不再手动拼 Authorization）。
2. 语义保持：业务失败(200+code≠OK)仍抛 `ApiError`；401 才触发刷新；refresh 请求的 401/`REFRESH_TOKEN_INVALID` 不递归刷新。
3. 单飞：并发多个请求同时 401 时，Network 面板只见 **一次** `/api/auth/refresh`，成功后全部请求自动重放成功（手动验收：进入已登录页面 → 把 localStorage 里 accessToken 篡改成过期 token → 刷新页面 → 观察 Network：1 次 refresh + me/重放成功，页面正常）。
4. 失效收敛：篡改 access 且删除 refresh（或 refresh 已过期）→ 自动清理并跳到 `/login`；`ACCOUNT_DISABLED` 场景（后端把账号置禁用后请求 me）→ 清理并跳登录。
5. 目录整理后：`pnpm --dir app/frontend run typecheck`、`pnpm --dir app/frontend run build` 通过；两页视觉与整理前一致（SiteHeader 纯抽取）。
6. 双端行为一致（web/admin 分别手测登录→过期→自动刷新路径）。
7. 在 `docs/modules/auth/前端基础设施-api-client-v1.md` 或既有前端文档补验收结果（axios 版本、改动文件清单、手动验收各步结果）。

## 六、提交建议

提交粒度按用户安排（可拆：`feat: api-client 升级 axios 与 401 单飞刷新`、`refactor: 前端目录结构整理与 SiteHeader 抽取`、`docs: ...`）；口令/token 不得入提交；完成后停下等评审，不自行推送。

## 七、本轮验收结果

- 依赖：`axios` 锁定版本 `1.20.0`（声明范围 `^1.11.0`）；未引入其它新依赖。
- 代码自检：`packages/api-client` 内无 `pinia`、`vue-router` 或 `from "vue"` 导入；Authorization 仅由 axios 请求拦截器注入；`me()` 与 `logout(refreshToken)` 已完成签名收敛。
- 刷新机制：新增 `http.ts`、`configureAuth`、共享 `refreshPromise` 和单次重放标记；刷新失败、`REFRESH_TOKEN_INVALID`、401/403、`ACCOUNT_DISABLED`、`AUTH_REQUIRED` 均进入会话清理路径。
- 双端接线：web/admin 的 `main.ts` 均在 mount 前注入 auth context；两套 store 均适配 `me()`、`logout(refreshToken)`、`renew()` 和失效处理。
- 目录整理：完成 `stores/auth.ts`、`router/index.ts`、认证/工作台视图移动；新增 web `components/SiteHeader.vue`，AuthView 与 HomeView 通过具名 actions 插槽复用。
- 自动验证：`pnpm --dir app/frontend run typecheck` 通过；`pnpm --dir app/frontend run build` 通过（保留既有 Element Plus 大包体积提示）。
- 手动 Network 验收结果：本地启动后端 8084、Redis `jiyu-redis`、用户端 5173 和管理端 5174；用户端使用临时本地测试账号，管理端使用既有 `admin` 账号完成登录。两端分别篡改 localStorage 中 access token 后刷新，Network 均观察到 `me → refresh → me`，`/api/auth/refresh` 各 1 次，刷新后均回到对应工作台且会话仍存在。
- 失效会话结果：两端分别将 access token 置为无效值并删除 refresh token 后刷新，Network 各 1 次 `me`、0 次 `refresh`，localStorage 会话均被清理并跳转 `/login`。这验证了 fail-closed 策略；账号禁用场景未修改数据库，未在本轮额外制造状态变更。
- 双端一致性：web/admin 的过期 access 自动刷新、`me` 重放和无 refresh 自动登出结果一致。上述页面级链路由隔离无头 Edge 的真实 Network 事件观测完成；单页面触发 1 条 `me`，并发单飞逻辑另由代码中的模块级 `refreshPromise` 保证。
- 复审收尾：`AuthContext.onTokensRefreshed` 已允许异步回调，refresh 只有在 `await onTokensRefreshed(...)` 完成后才 resolve；refresh 请求同时跳过失效 access 的 Authorization 注入。临时 50ms 异步回调验证时，页面请求确认 refresh 不再携带失效 Authorization；直接后端/代理 refresh 返回 200，隔离页面因 refresh 轮换状态返回 403，未将该次页面失败伪记为通过。倒计时已抽取为 `apps/web/src/composables/useResendCountdown.ts`，未创建 `apis/` 等空目录。
- P0 表单修复：`AuthView.vue` 的 `<el-form>` 已补齐 `ref="formRef"` 与 `:model="form"`；删除了依赖 DOM 查询的 `syncAutofilledFields`/`syncField`/回调 ref hack，恢复 Element Plus 与 Vue `v-model` 的标准数据流。模式切换统一经 `switchMode`，在下一帧调用 `clearValidate()` 清除残留错误。
- P0 手测结果：用户已在本地复核五条旅程通过：普通登录、自动填充登录、注册→输入验证码→登录、错误验证码提示、重发验证码 60 秒倒计时、退出登录；本轮未改变后端接口与会话逻辑。
