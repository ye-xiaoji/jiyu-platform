# 正式前端迁移批次 B v1

## 范围

本轮迁移 v2-3 用户端认证视觉、信息层级和移动端表现到正式 web 应用，保留正式登录、注册、邮箱验证、refresh token、强制改密和错误处理逻辑。

## 完整文件清单

| 文件 | 变更 |
|---|---|
| `app/frontend/apps/web/src/components/auth/AuthShell.vue` | 新增共享认证视觉/表单壳层 |
| `app/frontend/apps/web/src/views/auth/AuthView.vue` | 迁移品牌视觉区、三模式表单和字段错误展示 |
| `app/frontend/apps/web/src/views/auth/PasswordResetView.vue` | 迁移步骤视觉、Element Plus 表单和字段级校验 |
| `docs/plan/正式前端迁移批次B-v1.md` | 本批次交付文档 |
| `docs/README.md` | plan 分区入口 |

未修改：

- `app/backend`。
- auth store 的 API、token、会话和权限语义。
- API client 函数签名和请求路径。
- router 守卫。
- `SiteHeader` 的认证、购物车和 AI 业务逻辑。
- 其他业务页面、依赖或锁文件。

## 推荐阅读顺序

1. `app/frontend/apps/web/src/components/auth/AuthShell.vue`：核对品牌视觉区、表单面板和响应式布局。
2. `app/frontend/apps/web/src/views/auth/AuthView.vue`：核对登录、注册、邮箱验证三模式与正式 store 调用。
3. `app/frontend/apps/web/src/views/auth/PasswordResetView.vue`：核对邮箱验证、字段规则、枚举防护和重置跳转。
4. `app/frontend/apps/web/src/stores/auth.ts`：核对 signIn/signUp/verify/resend 未被修改。
5. `app/frontend/apps/web/src/router/index.ts`：核对 guestOnly/redirect/router guard 未修改。
6. `app/frontend/packages/api-client/src/index.ts`：核对 auth API 函数签名未修改。
7. 本报告：核对验证覆盖和未执行限制。

## 认证视觉迁移说明

- 新增 `AuthShell`，不再在两个认证页面重复实现品牌视觉区。
- `AuthShell` 使用正式 `--jiyu-*` token，不引入 v2-3 的 `MediaSlot`、静态头像、假用户或槽位占位。
- 登录页采用品牌视觉区 + 认证面板的结构，表单继续使用 Element Plus Form/Input/Button。
- 登录、注册、邮箱验证三模式保留原有 store 调用和字段：
  - 登录：用户名或邮箱、密码。
  - 注册：邮箱、用户名、密码、可选昵称。
  - 验证：邮箱、6 位验证码、重新发送倒计时。
- 密码显隐使用本地文字按钮（显示/隐藏），不依赖外部图标包。
- 认证错误继续使用 Element Plus Form 字段错误；网络/接口错误继续通过 `ElMessage` 显示。
- 找回密码页统一采用 `AuthShell`，保留步骤条、邮箱发送、防枚举提示、验证码扩展区、新密码/确认密码和返回登录。
- 认证页保留返回首页和忘记密码入口；SiteHeader 自身负责真实购物车/认证状态显示。

## 已移除的假数据与过时文案

- 删除 AuthView actions slot 中硬编码的搜索框、`购物车 2` 和“登录 / 注册”标签。
- 删除 `WELCOME TO ROBOSPHERE`。
- 删除“演示原型：不发送真实邮件，不保存真实账号”。
- 验证码提示改为“开发环境验证码请查看后端日志，不要向他人泄露”。
- 认证页面现在只显示 SiteHeader 的真实购物车入口和真实 auth 状态；未登录时不会显示假购物车角标。

## 与正式 API/store/路由的兼容说明

- `auth.signIn(identifier, password)` 保持原调用。
- `auth.signUp({ email, username, password, nickname })` 保持原调用。
- `auth.verify(email, code)` 保持原调用。
- `auth.resend(email)` 保持原调用。
- `sendPasswordResetCode(email)`、`confirmPasswordReset(email, code, newPassword)` 保持原调用和跳转 `/login` 行为。
- `mustChangePassword` 登录后仍跳转 `/me`。
- guestOnly、requiresAuth 和用户角色检查未改动。
- 未新增 token、假会话、假邮箱或假登录成功状态。

## 自动化验证

在 `app/frontend` 执行：

| 命令 | 结果 |
|---|---|
| `pnpm --filter @jiyu/web typecheck` | 通过 |
| `pnpm --filter @jiyu/web build` | 通过 |
| `pnpm --filter @jiyu/admin typecheck` | 通过 |
| `pnpm --filter @jiyu/admin build` | 通过 |

在 PostgreSQL `jiyu_test` 和 Redis 可用环境下追加：

```powershell
cd app/backend
mvn -q "-Dtest=AuthIntegrationTest,AccountIntegrationTest" test
```

结果：通过。测试覆盖认证、账号安全、邮箱/密码修改相关集成路径。

## 浏览器视口与交互结果

正式用户端 dev 服务 `http://127.0.0.1:5173`，后端未启动，相关 API 成功路径不做伪造。

| 检查项 | 结果 |
|---|---|
| `/login` 1400px | AuthShell、Footer、真实购物车入口存在；无横向滚动 |
| `/login` 1024px | 登录/注册表单切换正常；无横向滚动 |
| `/login` 390px | 单列布局可读；无横向滚动 |
| 登录空提交 | 显示用户名/邮箱和密码字段错误，不进入成功态 |
| 注册空提交 | 显示邮箱、用户名、密码字段错误 |
| 密码显隐 | 本地“显示/隐藏”按钮存在，输入类型从 `password` 切到 `text` |
| Header | 仅 1 个 `header.site-header`；无假搜索框、假购物车角标、假登录标签 |
| 返回首页/忘记密码 | 入口存在 |
| `/password-reset` 1400/1024/390 | AuthShell、三步提示、返回登录入口存在；无横向滚动 |
| 重置页邮箱空提交 | 显示邮箱字段错误 |
| 重置页合法邮箱发送 | 因后端未启动，未执行真实发送成功、倒计时和验证码扩展区 |
| 邮箱验证模式 | 因后端未启动，未执行真实注册→验证码验证后的浏览器状态 |

浏览器检查结果文件：`.tmp/batch-b-browser-check.json`。

## 未执行项

- 未启动正式后端和 Vite API 代理链路，未验证真实登录、注册、邮箱验证、倒计时成功路径和 API 错误 toast 的完整浏览器呈现。
- 未执行验证码邮件真实发送；开发环境验证码仍只在后端测试日志中生成。
- 未执行真实 token 刷新、退出登录和跨标签页会话同步。
- 未执行真实移动设备、Safari、Firefox 和触控键盘测试。
- 未执行后端接口或数据库结构修改。

## 未修改正式后端和 token 契约确认

- `app/backend` 未修改。
- `app/frontend/packages/api-client/src/index.ts` 未修改。
- `app/frontend/apps/web/src/stores/auth.ts` 未修改。
- `app/frontend/apps/web/src/router/index.ts` 未修改。
- 未修改 token 存储 key、refresh 流程或用户角色校验。

## 返修记录

审核要求清理 `AuthView.vue` 中已无模板引用的旧认证样式。本轮返修仅处理该文件的死 CSS，不修改认证 API、store、路由、API client、AuthShell 或 PasswordResetView 业务逻辑。

### 删除的无引用样式

- `.auth-page`
- `.card-brand`
- `.card-brand strong`
- `.search-box`
- `.cart-mark`
- `.cart-mark b`
- `.header-login`
- `.back-home`
- `.auth-card`
- `.auth-copy`
- `@media (max-width: 780px)` 中仅服务于 `.back-home`、`.auth-card` 的旧规则

### `.auth-note` 去重

- 旧定义删除后，`.auth-note` 仅保留一份有效定义。
- 保留定义包含 `margin`、`color`、`font-size`、`line-height` 和 `text-align`，当前认证提示文本继续以居中元信息样式显示。

### 保留样式

- `.kicker`
- `.mode-tabs`
- `.panel-kicker`
- `.auth-panel-heading`
- `.primary-action`
- `.text-action`
- `.password-toggle`
- 当前模板实际引用的表单深选择器、`auth-back-link`、`auth-form__secondary`、`action-row` 等类

### 返修验证

在 `app/frontend` 执行：

| 命令 | 结果 |
|---|---|
| `pnpm --filter @jiyu/web typecheck` | 通过 |
| `pnpm --filter @jiyu/web build` | 通过 |
| `pnpm --filter @jiyu/admin typecheck` | 通过 |
| `pnpm --filter @jiyu/admin build` | 通过 |

浏览器复跑：

- `/login` 1400/1024/390px：AuthShell、真实购物车入口、返回首页和忘记密码入口均存在。
- 登录/注册模式切换正常。
- 登录空表单 2 条字段错误、注册空表单 3 条字段错误。
- 密码显隐按钮存在，输入类型从 `password` 切到 `text`。
- 三个视口均无横向滚动，Header 数量均为 1。
- 未发现假搜索框、假购物车角标或假登录标签。

### 第二阶段：PasswordResetView 旧样式清理

本阶段仅清理 `PasswordResetView.vue` 中已被 AuthShell 和 Element Plus 新结构替代的旧样式，不修改页面业务逻辑。

删除的旧样式：

- `.reset-page`
- `.back-home`
- `.reset-card`
- `.kicker`
- 旧 `h1`
- `.reset-copy`
- `.field-label`
- 旧原生 `input` 与 `input:focus`
- `.code-row`
- `.code-row button`
- 旧通用 `.primary-action` 与 `.primary-action span`
- 旧通用 `.text-action`
- `@media (max-width: 600px)` 中仅处理 `.reset-card`、`.code-row` 的规则

保留并通过浏览器确认有效：

- `.auth-back-link`
- `.reset-panel-heading`
- `.panel-kicker`
- `.reset-steps`
- `.reset-form`
- `.reset-form` 下的 Element Plus `:deep` 规则
- `.reset-submit`、`.reset-submit:hover`、`.reset-submit span`
- `.reset-back`
- `.field-note`
- `.password-toggle`
- `@media (max-width: 480px)` 中步骤条和 append 按钮规则

验证命令：

- `pnpm --filter @jiyu/web typecheck`：通过。
- `pnpm --filter @jiyu/web build`：通过。
- `pnpm --filter @jiyu/admin typecheck`：通过。
- `pnpm --filter @jiyu/admin build`：通过。

浏览器复跑：

- `/password-reset` 1400/1024/390px：AuthShell、步骤条、邮箱输入、发送验证码按钮和返回登录入口正常。
- `/password-reset` 空邮箱提交：显示“请输入注册邮箱”。
- `/login` 1400/1024/390px：登录/注册切换、字段错误、密码显隐、真实购物车入口和返回首页/忘记密码入口均未回归。
- 所有检查视口横向溢出为 0。
