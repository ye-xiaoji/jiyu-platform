# 正式前端迁移批次 H2 v1 Review

## 一、结论

**通过。** 管理端剩余四页 —— 购买意愿、用户管理、AI 管理、文件管理 —— 完成 v2-3 视觉迁移与管理端一致性收口；购买意愿状态机、用户状态接口、AI 统计口径、媒体孤立清理两段式流程和后端权限边界均保持不变。四页全部复用唯一 `AdminShell`，筛选下拉不再泄漏英文 "Select"。

## 二、完整文件清单与推荐阅读顺序

1. `app/frontend/apps/admin/src/views/intents/AdminPurchaseIntentView.vue`：页头、筛选工具条、中文占位、真实状态推进、空/错态与表格视觉。
2. `app/frontend/apps/admin/src/views/users/AdminUserListView.vue`：页头、关键词/状态/排序筛选、用户表、真实禁用/解禁、管理员保护、空/错态。
3. `app/frontend/apps/admin/src/views/ai/AdminAiView.vue`：四统计卡、统计口径、用量/失败码面板、真实 trend 轻量条形趋势。
4. `app/frontend/apps/admin/src/views/media/AdminMediaView.vue`：页头、类型/关联/排序筛选、同源预览、真实两段式孤立清理、空/错态。
5. `docs/plan/正式前端迁移批次H2-v1.md`：执行、接口映射、自测与边界。
6. `docs/README.md`：文档入口。

关联只读契约：`app/frontend/packages/api-client/src/index.ts`（本批次未改动）、`@jiyu/shared` 既有类型、`AdminShell.vue`。

## 三、行为差异与兼容影响

- 四页继续复用唯一 `AdminShell.vue`，未新增第二个管理壳层、页面级 rail，也未改动 AdminShell 的 props/slot；页面级动作放在页面内容区右上角。
- 购买意愿：沿用 `adminListPurchaseIntents(status/type/productId)` 与 `adminUpdatePurchaseIntentStatus`；状态推进严格 `PENDING → CONTACTED → CLOSED`，成功后以服务端返回替换行数据；保留 `requestSeq` 防竞态。
- 用户管理：沿用 `adminListUsers(keyword/status/sort)` 与 `adminUpdateUserStatus`；`requestSeq` 防竞态；ADMIN 角色不显示禁用/解禁入口；禁用确认明确提示 access token 剩余 TTL 内仍可能访问；不提供删除。
- AI 管理：沿用 `adminGetAiStats`，只消费调用元数据；统计卡、用量、失败码分布与 `trend` 均来自服务端；趋势用 CSS 条形呈现，未引入图表库或外部图片；`maxTrendValue` 含除零保护。
- 文件管理：沿用 `adminListMedia(type/orphan/sort)`、`adminDeleteMedia`、`adminPreviewMediaCleanup`、`adminCleanupMedia`；预览经 `safeMediaUrl` 过滤；仅 `orphan === true` 行可删除；孤立清理保持"先 preview 数量、确认后 cleanup"两段式。
- 原型缺口正确未迁移：购买意愿的"搜索商品/导出线索"、文件管理的"搜索文件名"在正式 API 中无对应参数，未新增；AI 原型的静态图表图未复制。
- 未修改 `app/backend`、`api-client`、`@jiyu/shared` 类型、auth store、router guard、用户端 web 业务页面或 `AdminShell.vue`。

## 四、独立验证

- 提交：`10d0ccc feat(admin): 迁移管理端剩余页面视觉`；已推送 `origin/dev`。
- `pnpm --filter @jiyu/admin typecheck/build`：通过（退出码 0）。
- 评审自建隔离实例（`jiyu_test` 库 + 临时 ADMIN，后端 18084 + 管理端 5174）：真实登录成功进入 `/` 工作台。
- `/purchase-intents`、`/users`、`/ai`、`/media` 在 1440 / 1024 / 390 三档宽度：12/12 组合均单一 `.admin-shell`、无横向溢出、零外部资源请求、零运行时错误。
- 四页筛选下拉读取到中文占位（全部状态 / 全部类型 / 全部关联状态 / 最近创建 / 最新上传），无英文 "Select"。
- 数据态复核：购买意愿/文件管理为空数据 `el-empty`；用户管理渲染真实用户（ADMIN 行无禁用入口）；AI 管理渲染真实零值元数据。
- 未伪造成功写入：未执行购买意愿推进、用户禁用/解禁、媒体删除或孤立清理等写操作浏览器复核（避免污染隔离库）；这些写边界由服务端集成测试与源码审阅覆盖。
- 本批次无后端改动，故未重复运行后端集成测试；批次 H1 已覆盖的 admin 接口契约不变。

## 五、偏差与留白

- 未在浏览器执行购买意愿状态推进、用户禁用/解禁、媒体删除与孤立清理的真实成功路径（需可写测试数据）；前端映射经代码审阅，后端为最终校验。
- 非阻塞建议：`AdminMediaView.vue` 的 `load()` 未加 H1 其它列表页同款的 `requestSeq` 竞态保护，快速切换筛选时理论上旧响应可能覆盖新结果；无可见症状，建议留待管理端最终清理轮统一补齐。
- 管理端只读/写边界与原型静态数据的差异以上文第三节为准；原型禁用按钮、静态图表、无接口搜索均未迁移。
- 未执行移动真机、Safari、Firefox、触控和辅助技术测试。
- **推送状态**：代码提交 `10d0ccc` 与本 Review 提交均已推送，`HEAD` 与 `origin/dev` 一致；推送过程中曾遇 github.com:443 短暂中断，网络恢复后重试成功。


