# 正式前端迁移批次 A v1 Review

## 一、结论

**通过。** 设计 token 增量迁移和用户端全局页脚跟已完成，正式 web/admin 构建与用户端壳层检查通过。本结论不包含公开首页边界、AI 色彩和业务页面迁移。

## 二、完整文件清单与推荐阅读顺序

1. `app/frontend/packages/theme/tokens.css`：检查新增 `--jiyu-*` 布局、阴影、圆角和 motion token；旧 token 未删除或改名。
2. `app/frontend/apps/web/src/components/SiteFooter.vue`：检查四栏结构、正式 token、AI 浮层入口与响应式。
3. `app/frontend/apps/web/src/App.vue`：检查纵向 `app-shell`、内容区和页脚位置。
4. `app/frontend/apps/web/src/components/SiteHeader.vue`：检查 header token 和焦点样式，业务行为未改。
5. `app/frontend/README.md`：检查正式前端结构与启动命令已修正。
6. `docs/plan/正式前端迁移批次A-v1.md`：执行报告、命令和浏览器证据。
7. `docs/README.md`：文档入口。

## 三、行为差异与兼容影响

- theme 只增量增加变量，不覆盖和重命名已有 token。
- 用户端新增全局 Footer，位于 RouterView 内容之后，不替换各页面自己的 SiteHeader。
- Footer 的 AI 入口复用现有 AI store；未登录时禁用，不新增路由。
- AI 色继续使用正式紫色，本批次未修改。
- 未修改业务页面、store、API client、路由和管理端业务源码。
- 管理端因高度依赖共享 token，已通过 typecheck/build 验证，但未做浏览器视觉回归。

## 四、独立验证

- 提交：`43f3222 feat(web): 对齐设计令牌并接入全局页脚`
- `pnpm --filter @jiyu/web typecheck`：通过。
- `pnpm --filter @jiyu/web build`：通过。
- `pnpm --filter @jiyu/admin typecheck`：通过。
- `pnpm --filter @jiyu/admin build`：通过。
- `/login` 与 `/mall` 在 1400、1024、390px 均存在 Footer，无横向溢出。
- 两个页面均只有一个 `header.site-header`，未重复渲染 Header。
- Footer 位于 main 内容之后；短页面页脚在文档流底端，长页面位于内容之后。
- 购物车入口、actions slot、AI 浮层绑定未回归。

## 五、偏差与留白

- 正式后端未启动，未验证真实商品、登录、购物车角标、AI 会话及其权限流转。
- 未执行管理端浏览器视觉回归。
- 正式 `/` 的公开首页与登录后工作台边界、AI 最终色、是否保留 `/home-brand` 仍待对应批次裁决。
- 本批次未建立独立 `/ai` 路由，也未迁移任何业务页面。
