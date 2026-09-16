# 前端登录鉴权基础 v1：代码 Review 跟进指南

## 推荐检查顺序

1. 先看 `packages/api-client/src/index.ts`，确认所有接口都走统一响应解析，业务错误不会被误判为成功。
2. 再看 `packages/shared/src/index.ts`，确认角色和用户状态使用联合类型，不散落字符串常量。
3. 看用户端 `apps/web/src/auth.ts` 与 `router.ts`，确认 Token 持久化、`/me` 刷新用户资料和未登录重定向。
4. 看用户端 `AuthView.vue`，按注册 → 日志取验证码 → 邮箱验证 → 登录 → 工作台 → 登出顺序手测。
5. 看管理端 `apps/admin/src/auth.ts` 与 `router.ts`，确认前端只做体验层角色拦截，真正权限仍由后端判断。
6. 最后运行 `pnpm run typecheck`、`pnpm run build` 和 `pnpm run format:check`。

视觉地基复审时，再检查 `packages/theme/tokens.css` 是否为两端唯一样式源，并 grep 四个页面确认没有新增十六进制色值、裸字号或重复品牌 token。

## 视觉一致性收尾记录

- 用户端登录/注册页已按 `prototypes/v1` 收敛为浅色工作台背景、站点导航、居中白色卡片、登录/注册标签和统一品牌层级。
- 管理端登录页已统一为浅色白卡结构；用户端与管理端工作台补齐原型风格的导航、侧栏、概览卡片和空状态层。
- 收尾清理：删除 `AuthView.vue` 中旧分屏布局遗留的死 CSS 与重复 `.kicker`，移除尚未有后端流程支持且语义错误的“忘记密码？”按钮。
- 验证：前端 `typecheck`、`build`、Prettier 检查通过；构建仍保留 Element Plus 大包体积提示。

## 重点风险

- access token 和 refresh token 当前存于 `localStorage`，后续需评估 XSS 防护和更安全的 Cookie 方案。
- 当前已实现 Token 轮换调用，但尚未加入请求失败后的自动刷新重试拦截器。
- Element Plus 被两个应用初始加载，构建有大 chunk 警告，后续可做路由懒加载和组件按需拆分。
- 管理端的角色检查不能替代后端 `ADMIN` 权限校验。
