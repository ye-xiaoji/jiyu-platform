# 正式前端迁移批次 G v1

## 范围与结论边界

本轮迁移正式用户端 AI 全屏页与流式体验，新增 `/ai` 登录保护路由，并保留其他页面右下 AI 浮层快捷入口。

本轮未新增 AI store、SSE 实现或 Markdown 渲染器。全屏页和浮层都直接使用现有 `stores/ai.ts`、正式 API client、`renderMarkdown` 和 `--jiyu-color-ai` 紫色语义。

浏览器完整 AI 会话使用 CDP 隔离鉴权与 SSE 事件验证；这用于验证前端解析、流式显示、停止、会话和引用行为，不代表真实模型成功调用。真实流式成功路径标记未执行。

## 完整文件清单

| 文件 | 变更 |
|---|---|
| `app/frontend/apps/web/src/router/index.ts` | 新增 `/ai` 动态路由和 `requiresAuth` |
| `app/frontend/apps/web/src/views/ai/AiPage.vue` | 新增全屏 AI 对话页 |
| `app/frontend/apps/web/src/App.vue` | `/ai` 隐藏 SiteFooter 和 AiAssistant 浮层 |
| `app/frontend/apps/web/src/components/SiteHeader.vue` | AI 助手入口改为正式 `/ai` 路由 |
| `docs/plan/正式前端迁移批次G-v1.md` | 本批次交付文档 |
| `docs/README.md` | plan 分区入口 |

未修改 API client、shared 类型、AI store、router guard、后端、其他业务页面、依赖或锁文件。

## 推荐阅读顺序

1. `app/frontend/apps/web/src/stores/ai.ts`：核对会话、SSE、AbortController、配额、错误和引用状态。
2. `app/frontend/apps/web/src/views/ai/AiPage.vue`：核对全屏布局、流式消息、停止、会话侧栏和引用。
3. `app/frontend/apps/web/src/router/index.ts`：核对 `/ai` 登录边界。
4. `app/frontend/apps/web/src/App.vue`：核对 `/ai` 隐藏 Footer/浮层。
5. `app/frontend/apps/web/src/components/SiteHeader.vue`：核对其他页面的 `/ai` 入口。
6. `docs/plan/正式前端迁移批次G-v1.md`：核对验证结果与限制。

## 路由与 AI Store/API 映射

| 功能 | 正式来源/行为 |
|---|---|
| `/ai` | 动态 `import("../views/ai/AiPage.vue")`，`requiresAuth: true` |
| 状态/配额 | `getAiStatus`，`AiStore.loadStatus` |
| 会话列表 | `listAiSessions`，`AiStore.loadSessions` |
| 新建会话 | `createAiSession`，`AiStore.createSession` |
| 切换会话 | `getAiSession`，`AiStore.selectSession` |
| 删除会话 | `deleteAiSession`，`AiStore.deleteSession` |
| 发送消息 | `streamAiMessage`，`AiStore.sendMessage` |
| SSE 增量 | store 读取 `delta` 事件并追加到当前 assistant message |
| 完成事件 | store 读取 `done`、消息 ID、token 计数和引用来源 |
| 停止生成 | `AiStore.stopStreaming` / `AbortController.abort` |
| 未完成消息 | `AiMessageView.incomplete` |
| 引用/来源 | `AiMessageView.sources`，链接到 `/products/:id` 或 `/articles/:id` |
| 错误 | `AiStore.error`，页面内可见 |
| Markdown | `renderMarkdown`，继续关闭原生 HTML并使用 DOMPurify |

全屏页没有自己的消息状态和 SSE 解析器；它只调用 store 方法并渲染 store 的响应状态。

## 全屏布局与浮层共存

- `/ai` 使用自己的 `AiPage` 最小顶栏，不渲染 `SiteHeader`。
- `App.vue` 在 `/ai` 隐藏 `SiteFooter` 和 `AiAssistant` 浮层。
- 其他页面继续显示全局 Footer 和右下浮层快捷入口。
- `SiteHeader` 的 AI 助手改为 `RouterLink to="/ai"`。
- 未登录访问 `/ai` 继续由现有 router guard 跳转 `/login`。
- 全屏侧栏使用会话 store 数据，不创建第二套 list state。
- 桌面侧栏可通过顶栏“会话”按钮收起/展开。
- 窄屏侧栏是带遮罩的抽屉，可通过“会话”按钮打开、遮罩或“收起会话列表”关闭。
- 当 `AiSessionDetail.contextProductId` 存在时，页面显示关联商品入口。

## SSE、停止、错误、引用和配额边界

- 流式 HTTP 响应由正式 `streamAiMessage` 发起，`AiPage` 不使用定时器模拟增量。
- `stopStreaming` 只调用正式 AbortController，不伪造停止或完成事件。
- stop 后 store 保留“回答已停止”错误，页面显示该状态。
- `done` 后 store 重新读取会话详情，页面引用卡片来自服务端 source 字段。
- `incomplete: true` 的消息显示“未完成回答”。
- 未配置时显示“AI 助手尚未配置”，不创建假会话。
- 配额来自 `AiStatusView.dailyRemaining`，达到 0 时禁用发送。
- 消息 Markdown 通过 `renderMarkdown` 安全渲染；媒体规则继续使用统一过滤。

## 行为差异与兼容影响

- 新增 `/ai` 后，Header 的 AI 链接不再只打开浮层。
- 其他页面的右下 AI 浮层和商品页 AI 咨询行为保持。
- `/ai` 页面不重复渲染 SiteHeader、Footer、浮层或聊天实例。
- 全屏页引用卡片、会话切换和停止状态直接反映 store 的真实状态。
- 未新增依赖、字体、图标库、CDN、第二套 SSE 或原型打字机。

## 自动化验证

在 `app/frontend` 执行：

| 命令 | 结果 |
|---|---|
| `pnpm --filter @jiyu/web typecheck` | 通过 |
| `pnpm --filter @jiyu/web build` | 通过 |
| `pnpm --filter @jiyu/admin typecheck` | 通过 |
| `pnpm --filter @jiyu/admin build` | 通过 |

在 `app/backend` 执行：

```text
mvn -q "-Dtest=AiIntegrationTest,AiConfigurationGuardTest" test
```

结果：通过，退出码 0；Flyway 22 个迁移校验通过。日志中的 PostgreSQL 版本提示和 Mockito/JDK agent 提示不影响结果。

## 浏览器验证结果

环境：Chrome Headless `154.0.8037.97`，Vite `5173`。AI 会话、配额和 SSE 使用 CDP 隔离事件验证。

| 检查 | 实测 |
|---|---|
| 未登录 `/ai` | 跳转 `/login` |
| `/ai` 壳层 | 自有 topbar 存在；SiteHeader、SiteFooter、`.ai-fab` 均不渲染 |
| 状态/配额 | 显示“今日剩余 18 次” |
| 初始会话 | 1 个会话，显示 2 条消息、未完成标记和 1 个引用来源 |
| SSE 增量 | `delta` 后显示“机械臂选型先看负载，再看重复定位精度。” |
| 引用 | 显示“机械臂选型判断”来源卡片 |
| 新建 | 会话数从 1 变为 2，新会话成为当前会话 |
| 切换 | 成功切回“机械臂选型” |
| 停止 | 停止后显示“回答已停止” |
| 删除 | 会话数从 2 回到 1 |
| 1440/1024 | 无横向溢出，输入区固定可见；1440 桌面侧栏可收起并恢复 |
| 390 | 无横向溢出，输入区固定可见，会话抽屉可打开和关闭 |
| 其他页面 | `/mall` 仍显示 Footer 和右下 AI 浮层入口 |

## 未执行项与限制

- 未使用真实模型完成回答成功路径；SSE 使用 CDP 隔离 frame 验证前端解析和渲染。
- 未执行真实 AI 服务网络失败、模型超时和上游中断的端到端验证。
- 未执行真实会话删除后的服务端数据核对；前端行为使用隔离 API 验证。
- 未执行移动真机、Safari、Firefox、触控和辅助技术测试。
- 未对 AI Store 做修改，流式解析、刷新会话和 AbortController 的正式实现保持原样。

## 未修改 API/store/后端确认

- `app/frontend/packages/api-client/src/index.ts` 未修改。
- `app/frontend/packages/shared/src/index.ts` 未修改。
- `app/frontend/apps/web/src/stores/ai.ts`、auth store 未修改。
- router guard 未修改。
- `app/backend` 业务代码未修改。
- 未新增依赖或锁文件。
