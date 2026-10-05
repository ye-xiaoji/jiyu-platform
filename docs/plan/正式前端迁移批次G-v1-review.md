# 正式前端迁移批次 G v1 Review

## 一、结论

**通过。** 正式 `/ai` 全屏页已完成，会话、SSE、停止、引用、配额和未完成消息均复用现有 AI store，其他页面保留右下浮层，未形成第二套聊天状态机。

## 二、完整文件清单与推荐阅读顺序

1. `app/frontend/apps/web/src/views/ai/AiPage.vue`：检查全屏壳层、会话侧栏、流式消息、停止、引用和输入区。
2. `app/frontend/apps/web/src/router/index.ts`：检查 `/ai` 动态路由和 requiresAuth。
3. `app/frontend/apps/web/src/App.vue`：检查 AI 页面隐藏 Footer/浮层，其他页面保持。
4. `app/frontend/apps/web/src/components/SiteHeader.vue`：检查 AI 入口改为 `/ai`。
5. `docs/plan/正式前端迁移批次G-v1.md`：执行、SSE 隔离和浏览器证据。
6. `docs/README.md`：文档入口。

关联只读契约：
- `app/frontend/apps/web/src/stores/ai.ts`
- `app/frontend/packages/shared/src/index.ts`
- `app/frontend/packages/api-client/src/index.ts`

## 三、行为差异与兼容影响

- 新增 `/ai` 登录保护路由；其他页面的右下 AI 浮层继续保留。
- Header 的 AI 助手改为 RouterLink，其他页面仍可使用浮层快捷入口。
- `/ai` 使用自己的 56px 顶栏，不重复渲染 SiteHeader、Footer 或浮层。
- 全屏页与浮层共享同一 AI store，不新增 SSE、消息或会话状态。
- 继续使用正式紫色 `--jiyu-color-ai`。
- 停止生成调用正式 AbortController；未完成消息和错误来自 store。
- 消息通过 `renderMarkdown` 安全渲染。
- 未修改 API client、shared、AI store、router guard 或后端。

## 四、独立验证

- 提交：`ee95ed6 feat(web): 新增AI全屏页并复用流式会话`
- `pnpm --filter @jiyu/web typecheck/build`：通过。
- `pnpm --filter @jiyu/admin typecheck/build`：通过。
- `AiIntegrationTest`、`AiConfigurationGuardTest`：通过。
- 未登录 `/ai` 跳转 `/login`。
- `/ai` 页面自有顶栏，SiteHeader、SiteFooter 和 `.ai-fab` 均未渲染。
- 会话创建、切换、删除、SSE 增量、停止、引用和配额状态均有隔离验证。
- 1440、1024、390px 无横向溢出；输入区固定、消息独立滚动、移动会话抽屉可开闭。
- 其他页面 Footer 和右下浮层入口未回归。

## 五、偏差与留白

- 未使用真实模型完成回答成功路径；SSE 使用浏览器隔离事件验证前端解析和渲染。
- 未执行真实 AI 上游网络失败、模型超时和会话删除后的服务端数据核对。
- 未执行移动真机、Safari、Firefox、触控和辅助技术测试。
- AI store 未修改，流式解析和 AbortController 保留正式实现。
