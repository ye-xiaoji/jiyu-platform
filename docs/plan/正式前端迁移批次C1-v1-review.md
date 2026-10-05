# 正式前端迁移批次 C1 v1 Review

## 一、结论

**通过。** 正式 `/` 已切换为公开首页，旧登录后工作台已移除；首页商品、动态、文章已接入正式公开 API，本地 Hero/世界素材和 fallback 策略符合正式工程边界。

## 二、完整文件清单与推荐阅读顺序

1. `app/frontend/apps/web/src/router/index.ts`：检查 `/` 已公开且没有新增兼容路由。
2. `app/frontend/apps/web/src/views/home/HomeView.vue`：检查 Hero、列表 API、状态、AI 与路由行为。
3. `app/frontend/apps/web/src/components/home/HomeProductCard.vue`：检查商品 API 字段、价格、库存和同源媒体。
4. `app/frontend/apps/web/src/components/home/HomePostCard.vue`：检查动态作者、状态、图片和详情链接。
5. `app/frontend/apps/web/src/components/home/HomeArticleCard.vue`：检查文章分类、摘要、作者和详情链接。
6. `app/frontend/apps/web/src/components/home/homeMedia.ts`：检查同源媒体白名单和外部 URL 拒绝。
7. `app/frontend/apps/web/src/components/SiteHeader.vue`：检查导航、AI 入口和真实用户状态。
8. `.gitignore`：检查 Hero/世界本地大图不入库。
9. `docs/plan/正式前端迁移批次C1-v1.md`：执行、API、视口和状态验证记录。
10. `docs/README.md`：文档入口。

## 三、行为差异与兼容影响

- `/` 从登录后工作台改为公开首页，未登录不再跳转 `/login`。
- 不新增 `/dashboard`、`/home-brand` 或 `/ai` 路由。
- 首页只消费正式 `listProducts`、`listPosts`、`listArticles` API，不复制原型静态数组。
- 商品、动态、文章卡片使用正式详情路由。
- AI 未登录跳登录，已登录调用现有 AI store 浮层。
- Header 导航补齐技术论坛和 AI 助手，并保留真实购物车、订单、我的状态。
- 本地 Hero/世界素材放在正式 web 的忽略目录，页面具备图片失败 fallback。
- 未修改 API client 签名、store 业务语义、后端、依赖或其他业务页面。

## 四、独立验证

- 提交：`0fa1b51 feat(web): 迁移公开首页与首页数据接口`
- `pnpm --filter @jiyu/web typecheck/build`：通过。
- `pnpm --filter @jiyu/admin typecheck/build`：通过。
- `/` 不带 `requiresAuth`，未登录可访问。
- `/dashboard`、`/home-brand`、`/ai` 无独立页面。
- 1400、1024、390px 均只有一个 Header、Footer 正常、无横向溢出。
- 正式 API 证据显示商品、动态、文章列表均返回 200，首页卡片链接有效。
- Hero 自动轮播、reduced-motion、图片 error fallback 均通过。
- 加载态、空态、错误态和重试按钮均有独立浏览器证据。
- 外部图片/CDN 请求为 0，媒体 404 为 0，未发现 broken image。

## 五、偏差与留白

- 本地 Hero、世界大图由本地开发环境提供，不随 Git 提交；缺失时使用 CSS fallback。
- 未执行真实登录用户访问公开首页的浏览器验证，因为当前环境没有可用 USER 会话；未伪造 token。
- 未执行真实移动设备、Safari、Firefox 或辅助技术测试。
- 未执行生产媒体分发和 CDN 策略验证；这些不属于本批次。
