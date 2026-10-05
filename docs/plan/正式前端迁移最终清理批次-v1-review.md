# 正式前端迁移最终清理批次 v1 Review

> 提交：`7b8dfc7 refactor(admin): 收敛管理端页级重复样式并补齐列表竞态保护`（`HEAD` == `origin/dev`）
> 评审基线：`223b014`（批次 H2 Review）
> 本批次无数据库迁移，不涉及两库 schema 口径。

## 一、结论

**通过。**

迁移收尾批次完成四件事，工程门禁与浏览器复验均独立通过：

1. **冻结原型路由对照**：新建 `docs/plan/正式前端迁移路由对照-v1.md`，以迁移后正式代码为唯一事实源，更正审计快照 `4550936` 的两条过期事实（正式用户端 18 → 19 条；`/ai` 由"无独立路由"变为已有独立路由）。计数自校验 32 = 19(web) + 12(admin) + 1(原型专用 `/home-brand`)。
2. **管理端页级重复样式收敛**：新增共享样式表 `apps/admin/src/styles/admin-page.css`，10 个页面共移出 **40 条规则实例**，**逐字命中、零删除**；页面内的刻意差异声明、`@media` 覆写、`:deep(...)` 与裸元素/后代规则全部原样保留。收敛为**零视觉变化**（三档视口逐像素 A/B 复验 33/33 一致）。
3. **请求竞态保护补齐**：`/media`（`AdminMediaView.vue`）与 `/content`（`AdminContentView.vue`）按订单/商品/用户/购买意愿四页既有写法补 `requestSeq`；经 CDP 拦裁定性实验确认陈旧成功与陈旧失败均不再污染界面，且错误路径未被吞掉。
4. **文档同代码一致**：`app/frontend/README.md` 的端口/代理/路由边界与 `vite.config.ts`、两侧 router 逐条一致；`docs/README.md` 索引补齐两条。

未改动路由行为、接口契约、业务逻辑、类名与模板结构；未引入依赖；未改动 `AdminShell.vue`、`AdminAuthShell.vue`、`router/index.ts`、`stores/auth.ts`、`packages/**`、`prototypes/**`、`app/backend/**`。

## 二、完整文件清单与推荐阅读顺序

### 新增（3）

| 文件 | 说明 |
| --- | --- |
| `app/frontend/apps/admin/src/styles/admin-page.css` | 管理端页面级公共样式表（8 条规则；仅引用 `--jiyu-*` token）
| `docs/plan/正式前端迁移路由对照-v1.md` | 冻结版路由对照（任务 1 交付物）
| `docs/plan/正式前端迁移最终清理批次-v1.md` | 本批次执行记录（执行者产出）

### 修改（13）

| 文件 | 变更 |
| --- | --- |
| `app/frontend/apps/admin/src/main.ts` | 于 `@jiyu/theme/tokens.css` 之后新增 `import "./styles/admin-page.css";` |
| `app/frontend/apps/admin/src/views/ai/AdminAiView.vue` | 移出 `.eyebrow`（变体 `.page-heading` 保留） |
| `app/frontend/apps/admin/src/views/content/AdminContentView.vue` | 移出 6 条（`.page-heading`/`.eyebrow`/`.heading-meta`/`.toolbar`/`.filter-note`/`.pagination-row`）+ `load()` 补 `requestSeq` |
| `app/frontend/apps/admin/src/views/intents/AdminPurchaseIntentView.vue` | 移出 6 条 |
| `app/frontend/apps/admin/src/views/login/AdminLoginView.vue` | 移出 `.form-heading`/`.primary-action` |
| `app/frontend/apps/admin/src/views/login/AdminPasswordChangeView.vue` | 移出 `.form-heading`/`.primary-action` |
| `app/frontend/apps/admin/src/views/media/AdminMediaView.vue` | 移出 5 条 + `load()` 补 `requestSeq` |
| `app/frontend/apps/admin/src/views/orders/AdminOrderListView.vue` | 移出 6 条 |
| `app/frontend/apps/admin/src/views/products/AdminProductEditView.vue` | 移出 `.eyebrow`（变体 `.page-heading` 保留） |
| `app/frontend/apps/admin/src/views/products/AdminProductListView.vue` | 移出 5 条 |
| `app/frontend/apps/admin/src/views/users/AdminUserListView.vue` | 移出 6 条 |
| `app/frontend/README.md` | 新增「端口与代理」「路由与边界」「原型边界」三节，修正代理口径 |
| `docs/README.md` | `plan/` 分区新增两条索引 |

**明确未改动（不在提交内）**：`views/orders/AdminOrderDetailView.vue`、`views/home/AdminHomeView.vue`（无符合条件的重复规则）、`components/AdminShell.vue`、`components/admin/AdminAuthShell.vue`、`App.vue`、`router/index.ts`、`stores/auth.ts`。

### 推荐阅读顺序

1. `docs/plan/正式迁移路由对照-v1.md`：先建立路由事实源；核对两条更正（用户端 19 条、`/ai` 独立路由）、`/home-brand` 原型专用结论，以及两侧守卫集合的划分是否与 router 一致。
2. `app/frontend/apps/admin/src/styles/admin-page.css`：8 条规则的范围与"只引用 token"约束；核对注释里声明的"不收纳"清单（复合/后代/裸元素/`:deep`/差异项）。
3. `app/frontend/apps/admin/src/main.ts`：引入点必须在 `@jiyu/theme/tokens.css` 之后、`App.vue` 之前。
4. `views/media/AdminMediaView.vue`、`views/content/AdminContentView.vue`：`load()` 的 `sequence === requestSeq` 判断位置（赋值、错误、`finally` 三处）；`AdminContentView` 的三类列表共用同一 `load()`，风险点在于旧响应覆盖新一类数据。
5. `views/orders/AdminOrderListView.vue`：`requestSeq` 的既有参考实现（本批次未改，用于对照写法）。
6. 任一移出页面（如 `views/users/AdminUserListView.vue`）：核对 `<style>` 段只剩差异声明、`@media` 与 `:deep` 完好。
7. `app/frontend/README.md`：端口/代理/公开路由集合与 `vite.config.ts`、router 的一致性。

## 三、行为差异与兼容影响

- **路由行为**：零变化。未改 `router/index.ts`、store 或任何路由声明；新增的两份文档中，路由对照文档是描述性冻结，两条事实更正仅落在文档口径（18 → 19、`/ai` 独立路由）。
- **接口契约**：零变化。未改任何请求参数、响应处理分支或错误文案；`api-client` 未改动。
- **视觉**：零变化，且**本次由评审独立复现**（见第四节 4）。收敛机制上：
  - 被搬移的 40 条规则实例在页面内是 scoped（`.x[data-v-…]`，特异度 0,2,0），移入共享表后为全局单类（0,1,0）；对**没有任何竞争规则**的页面，两者渲染结果相同。
  - 保留差异的页面（`ai` / `products-edit` / `orders-detail` 的 `.page-heading` 变体）其页面内声明特异度更高，依然覆写全局基线——`orders-detail` 的变体本身已声明完整 flex 属性仅 `margin-bottom` 不同；`ai` / `products-edit` 的变体只声明 `margin-bottom`，全局基线**确实会补上 `display:flex` 等属性**，但因该容器为单子元素，实测渲染像素与收敛前完全一致。
  - `@media` 内的 `.page-heading` / `.pagination-row` / `.toolbar` 覆写（700/760px 断点）为 scoped 规则，特异度高于全局，响应式行为不变。
- **运行时行为**：唯一变化是 `/media`、`/content` 在**并发**场景下不再出现陈旧覆盖（陈旧成功被丢弃、陈旧失败不再置错误态）；串行场景无变化。
- **未迁移项（有理由，非遗漏）**：`.table-panel`（`radius-card` 与 `radius-md` 两种、`overflow` 写法不同）、`.state-panel`（`min-height` 280/260、圆角不同、products-list 无 `gap`）、`.status-badge`（两种文本）、`.panel`（类名在 11 个文件出现但仅 2 处有规则，全局化会给其余页面凭空加样式 = 越界）、`.security-note`（含裸长度 `3px`，不符合共享表"只引用 token"约束）、`:deep(...)`（全局化会越界影响 `AdminShell` 内表格）、所有裸元素/后代/伪元素选择器——一律留在页面内。
- **依赖**：未新增依赖，未改锁文件。

## 四、独立验证

1. **提交一致性**：`git rev-parse HEAD` == `git rev-parse origin/dev` == `7b8dfc7`；`git show --name-only` 恰为 16 个文件，未混入清单外文件；工作区干净。
2. **内容与审核时一致**：提交后重新计算 `AdminMediaView.vue` SHA-256 前缀 `aeefc5ffc700`、`AdminContentView.vue` `d1aa940837eb`，与执行者文档声明的"变异对照后按 SHA-256 还原"逐位相符——即审核对象就是其最终还原版本，未留临时改动。
3. **样式搬移的机械证明（评审自建脚本）**：解析改前（`git show HEAD~1:<file>`）与改后 `<style>` 段规则集合，得到：
   - 10 页共移除 **40 条规则实例**，**40/40 在 `admin-page.css` 中逐字命中，0 条未匹配**；
   - 各页**无新增规则**；无任何页面变体声明被删除；
   - 逐文件 `@media` 数量**不变**（1→1 / 2→2 / 0→0）；
   - 除两个竞态文件外，`</style>` 之前的 `<script>` + `<template>` 文本**逐字未变**。
4. **零视觉变化（评审独立复现）**：方法为"关闭全局共享表 + 原样重新注入同一份 CSS 文本"精确还原改前状态，与现状做逐像素比对。**先做方法自校验**：同态连拍（不做任何修改）确认视口截图 `captureScreenshot` 100% 确定（33/33）；用整页 `captureBeyondViewport` 时发现存在非确定性（18/33 假差异），故改用高视口视口截图。最终在 1440 / 1024 / 390 三档、`/login` + 10 个业务路由上：**同态连拍确定 33/33，A(现状) ≡ B(还原改前) 逐像素一致 33/33，复位回 A 33/33**（含两个"全局会补 flex"的变体页 `ai`、`products/1`）。
5. **越界审计（评审自建脚本）**：对 8 个共享选择器逐一核对"模板使用该类"与"该页原本是否有规则"的集合关系，**8/8 无越界**；各页残留的同名 `.page-heading`/`.pagination-row` 经定位确认**全部位于 `@media` 块内**（合规响应式覆写）。共享表内容扫描：无十六进制颜色、无裸长度（唯一命中位于注释文本）。
6. **门禁（评审实跑，工作目录 `app/frontend`）**：`pnpm --filter @jiyu/admin typecheck` ✅、`pnpm --filter @jiyu/admin build` ✅（`✓ built in 1.03s`）、`pnpm --filter @jiyu/web typecheck` ✅、`pnpm --filter @jiyu/web build` ✅（`✓ built in 1.95s`）。
7. **浏览器三档扫描（评审自建隔离实例：后端 `18085` → `jiyu_test`，管理端 `5174` → `VITE_API_PROXY_TARGET=http://localhost:18085`）**：真实 UI 登录 `review_admin` 成功落在 `/`；`/login` + 10 个业务路由 × 1440/1024/390 = **33 行全部零横向溢出**；已登录 10 页均为**单一** `.admin-shell`（`/login` 走 `AdminAuthShell`，`.admin-shell` 计数 0 属预期）；各页读取到真实业务标题（订单管理/商品管理/内容管理/购买意愿/用户管理/AI 管理/文件管理/编辑商品/订单详情/工作台）；除评审故意注入的两次 `ERR_FAILED` 外**无控制台错误**。
8. **竞态保护的行为复验（CDP `Fetch` 拦裁定性实验，`/content`）**：
   - 场景 A（陈旧成功覆盖）：同一 Tab 连点两次造两次重叠请求，先放行新请求（真实 `total=0`）、再把**旧请求**伪造成 `total=999` 最后到达 → `.heading-meta strong` 显示 **`0`**（陈旧成功被丢弃）。
   - 场景 B（陈旧失败后到）：新请求成功、**旧请求**失败 → 仅显示空态，**无错误态**。
   - 控制组（敏感性）：令**最新请求**失败 → 确实出现「网络连接失败」+「重新加载」按钮，证明错误路径未被吞掉、场景 B 的"无错误"不是判定失灵。
9. **守卫与文档一致性**：`/change-password` 在 `mustChangePassword=false` 账号下被守卫正确送回 `/`；`app/frontend/README.md` 的 `VITE_API_PROXY_TARGET ?? "http://localhost:8084"` 与两个 `vite.config.ts` 逐字一致，端口 5173/5174 与各自 `package.json` 一致；路由对照文档的 web 19 条、admin 12 条、公开 7 + `requiresAuth` 10 + `guestOnly` 2 = 19、admin 11 `requiresAuth` + 1 `guestOnly` = 12 均与两侧 `router/index.ts` 逐条一致（其中包括文档主动指出"任务书措辞 admin 全部 requiresAuth"与代码的一处口径差异，属诚实记录）。
10. **隔离库状态**：经 API 独立确认无残留种子数据（`admin/content/posts|articles|comments`、`admin/media`、`admin/orders`、`admin/purchase-intents` 的 `total` 全为 0；`admin/products` = 5 为既有种子）；`admin/users` = 2，仍是既有的 `review_admin` 与 `h2-review-admin`，本批次未新增临时账号。

## 五、偏差与留白

- **未复现 `/media` 的翻页重叠竞态**：隔离库已清空、无分页数据，且该页"刷新"按钮在加载态不可二次点击，故 `/media` 未能构造出可与执行者一致的 UI 重叠时序。`/media` 的守卫与该页四页既有实现同一写法、源码层面已证正确；本记录中的**行为证据以 `/content` 为准**，不将 `/media` 写成"已实测重叠"。
- **写操作路径未单独构造竞态**：`/media` 删除、`/content` 隐藏/删除后的 `load()` 复用同一函数与同一保护，但未单独构造重叠；写操作本身亦未在浏览器执行（避免污染隔离库）。
- **`/change-password` 页面自身的视觉复核**：隔离账号无强制改密标记（守卫会把该页送回 `/`），本评审未临时置位该标记，故未对该页做独立三档视觉复核；其两条被搬移规则（`.form-heading`/`.primary-action`）与 `/login` 相同，已由 `/login` 的像素 A/B 覆盖。
- **审计文档仍保留快照口径**：`docs/plan/正式前端迁移差距审计-v1.md` 正文仍写"正式用户端路由 18 条"与"`/ai` 无独立路由"。该文档自述以提交 `4550936` 为快照、且本轮任务书约定"不改写历史"，更正已落在新的路由对照文档与索引条目；如需彻底一致，可在后续为该文档补一行指向冻结版对照的指针（**不属本轮缺陷**）。
- **仓库根 `README.md`** 仍写参考原型为 `prototypes/v1`（实际参考原型为 `v2-3`）；该文件不在本轮允许改动清单内，执行者已如实记录，留待后续单独收口。
- **执行者任务书 §4.1 的逐文件规则计数**（如 `43/42`）与评审脚本的计数口径不同（评审按"纯选择器规则"计，得到 `47/46` 等），但两者汇总的**"40 条规则实例"完全一致**，字节级移动证明由评审独立给出，结论不受计数口径影响。
- **未执行**：`pnpm format:check`（按批次约定不做格式基线统一，另开一轮）；移动真机、Safari/Firefox、触控与辅助技术测试；真实写操作（发货/完成、商品保存、内容隐藏删除、用户禁用、媒体删除与孤立清理）。
- **环境提示**：复验期间发现一个**此前复验遗留的隔离后端仍占用 `18084`**（与 IDEA 的 `8084` 无关，未予终止）；本评审自建的 `18085` 后端与 `5174` 管理端已在复验结束后停止。
