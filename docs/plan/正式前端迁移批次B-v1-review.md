# 正式前端迁移批次 B v1 Review

## 一、结论

**通过。** 用户端认证与账号安全视觉已迁入正式 web 应用，认证 API、store、路由守卫和 token 契约保持不变；返修后的死 CSS 清理已完成。

## 二、完整文件清单与推荐阅读顺序

1. `app/frontend/apps/web/src/components/auth/AuthShell.vue`：检查认证品牌视觉区、表单面板和响应式结构。
2. `app/frontend/apps/web/src/views/auth/AuthView.vue`：检查登录、注册、邮箱验证三模式及正式 store 调用。
3. `app/frontend/apps/web/src/views/auth/PasswordResetView.vue`：检查邮箱验证、密码规则、防枚举提示和重置跳转。
4. `docs/plan/正式前端迁移批次B-v1.md`：执行、返修与验证记录。
5. `docs/README.md`：文档入口。

## 三、行为差异与兼容影响

- 认证页新增共享 AuthShell，使用正式 `--jiyu-*` token 和 Element Plus Form/Input/Button。
- 登录、注册、邮箱验证、发送验证码倒计时和密码显隐保持现有正式行为。
- 找回密码保留 API 防枚举提示、冷却倒计时、验证码、新密码和确认密码校验。
- 移除了 AuthView 中硬编码的假搜索框、假购物车数字 `2`、假登录标签及过时原型文案。
- `auth.signIn/signUp/verify/resend`、密码重置 API、auth store、router guard 和 API client 未修改。
- 未修改后端、依赖、锁文件、AdminShell 或其他业务页面。

## 四、独立验证

- 提交：`7f030a7 feat(web): 迁移用户端认证与账号安全视觉`
- `pnpm --filter @jiyu/web typecheck/build`：通过。
- `pnpm --filter @jiyu/admin typecheck/build`：通过。
- `mvn -q "-Dtest=AuthIntegrationTest,AccountIntegrationTest" test`：通过。
- `/login`、`/password-reset` 在 1400、1024、390px 下 AuthShell、表单面板、Footer 正常，无横向滚动。
- 两个认证页均只有一个 SiteHeader；未发现假购物车数字或假搜索框。
- 登录/注册切换、密码显隐、字段错误、找回密码步骤和返回登录入口通过。
- `AuthView.vue` 与 `PasswordResetView.vue` 均无未引用样式，`auth-note` 仅一份定义。

## 五、偏差与留白

- 浏览器成功路径仍依赖真实后端；本轮未伪造登录、注册、邮件验证或密码重置成功。
- 未执行真实移动设备、Safari、Firefox、触控键盘和跨标签 token 同步测试。
- 未执行正式公开首页与登录后首页边界的产品裁决。
