# 正式前端迁移批次 H1 v1 Review

## 一、结论

**通过。** 管理端统一 Shell、登录/强制改密、概览、订单、商品和内容六块视觉迁移完成；保留 ADMIN 权限、订单状态机、内容物理删除、商品乐观锁和 API client 契约。发现并修复 1 处筛选下拉英文默认文案 "Select" 的可见瑕疵后，返修复验通过。

## 二、完整文件清单与推荐阅读顺序

1. `app/frontend/apps/admin/src/components/AdminShell.vue`：统一侧栏/顶栏、导航配置、窄屏抽屉、当前账号与退出。
2. `app/frontend/apps/admin/src/components/admin/AdminAuthShell.vue`：新增认证双栏壳层。
3. `app/frontend/apps/admin/src/views/login/AdminLoginView.vue`：ADMIN 登录、错误反馈、强制改密跳转。
4. `app/frontend/apps/admin/src/views/login/AdminPasswordChangeView.vue`：强制改密、清理登录态、返回登录。
5. `app/frontend/apps/admin/src/views/home/AdminHomeView.vue`：服务端概览指标、关注区、快捷入口。
6. `app/frontend/apps/admin/src/views/orders/AdminOrderListView.vue`：订单筛选、分页、状态与错误/空态。
7. `app/frontend/apps/admin/src/views/orders/AdminOrderDetailView.vue`：状态时间线、快照缩略图、真实履约动作。
8. `app/frontend/apps/admin/src/views/products/AdminProductListView.vue`：商品筛选、封面安全过滤、推荐与上下架。
9. `app/frontend/apps/admin/src/views/products/AdminProductEditView.vue`：商品/媒体预览、校验、版本冲突刷新、SKU 保存。
10. `app/frontend/apps/admin/src/views/content/AdminContentView.vue`：动态/文章/评论三类列表、状态筛选、显隐与物理删除。
11. `app/frontend/packages/shared/src/media.ts`：新增共享 `safeMediaUrl` / `safeServerMediaUrl`。
12. `app/frontend/packages/shared/src/index.ts`：导出共享媒体 helper，不修改既有共享类型。
13. `app/frontend/apps/web/src/utils/media.ts`：改为共享 helper 兼容出口。
14. `app/frontend/apps/admin/index.html`：补回标准 HTML 文档骨架与 viewport。
15. `docs/plan/正式前端迁移批次H1-v1.md`：执行、验证与边界说明。
16. `docs/README.md`：文档入口。

关联只读契约：`app/frontend/packages/api-client/src/index.ts`、`@jiyu/shared` 既有类型、admin auth store、router guard。

## 三、行为差异与兼容影响

- 所有目标业务页继续通过唯一 `AdminShell` 渲染，未新增第二个管理端 shell；窄屏为带遮罩抽屉，路由切换自动收起。
- 登录仍走 store `auth.signIn`，ADMIN 角色检查、token 保存、`mustChangePassword` 跳转与错误反馈不变；强制改密仍调用正式 `changePassword`，成功后 `auth.clear()` 返回 `/login`。
- 订单发货/完成仅从合法状态发起，成功后以服务端详情替换本地状态，不做乐观切换。
- 商品推荐/上下架与 SKU 保存均提交真实 `version`，`VERSION_CONFLICT` 提示并刷新，不显示假成功。
- 内容隐藏/恢复与物理删除调用正式写 API，删除保留二次确认和真实影响说明。
- 媒体语义收口到 `packages/shared`：`safeMediaUrl` 用于预览（保留既有 web 语义），`safeServerMediaUrl` 用于持久化写入（仅接受 `/media/...`、`/api/media/...` 同源路径）。`apps/web/src/utils/media.ts` 保留原路径作兼容出口，不再有第二份实现。
- `apps/admin/index.html` 补标准 HTML 骨架，修复既有裸片段缺陷，保证 390px 响应式验收有效。
- 未修改 `app/backend`、`api-client`、`@jiyu/shared` 类型、auth/AI store、router guard 或用户端业务页面。

## 四、独立验证

- 提交：`ac35285 feat(admin): 迁移管理端核心业务视觉`；`HEAD` 与 `origin/dev` 一致。
- `pnpm --filter @jiyu/admin typecheck/build`：通过。
- `pnpm --filter @jiyu/web typecheck/build`：通过。
- `AdminProductIntegrationTest`、`AdminOrderIntegrationTest`、`AdminContentIntegrationTest`：7/7 通过（审批者本地实跑；执行文档原"缺 DB_PASSWORD、未执行"的说法不成立，已据实更正）。
- 评审自建隔离实例（`jiyu_test` 库 + 临时 ADMIN），真实端到端：初始密码登录 → 强制改密 → 新密码重新登录 → 进入工作台，全程走通。
- `/`、`/products`、`/orders`、`/content` 在 1440 / 1024 / 390 三档宽度：单一 `.admin-shell`、8 个导航项、无横向溢出、零外部资源请求、零运行时错误。
- 未登录访问 `/`、`/change-password`、`/products` 均正确重定向 `/login`。
- 概览、商品列表渲染真实接口数据；订单/内容为空态，与 `jiyu_test` 数据一致。
- 返修项：商品（状态/推荐）、订单（状态）、内容（状态）共 4 处 `el-select` 补 `placeholder`，修复中文后台泄漏英文 "Select" 的问题，已浏览器复验渲染为「全部分类 / 全部状态 / 全部推荐状态」。

## 五、偏差与留白

- 未在浏览器执行发货/完成、商品推荐/上下架/编辑、内容显隐/删除的真实成功路径（需可写测试数据）；这些写边界由对应后端集成测试覆盖，前端映射经代码审阅。
- 概览"商品目录"卡大数字为 `onSale` 口径，与其小字「上架 N」一致，非缺陷。
- 购买意愿、用户、AI、媒体管理页面不在本轮范围，留待批次 H2。
- 未执行移动真机、Safari、Firefox、触控和辅助技术测试。
- 仓库 `format:check` 基线本就不 clean（多个未改动文件同样未过 prettier），非本批次引入；建议后续单开一轮统一格式化。
