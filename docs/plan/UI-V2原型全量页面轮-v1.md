# UI V2 原型全量页面轮 v1（任务书·评审方下发）

- 下发：评审方
- 执行：codex
- 轮次：第二阶段 **2-2b**（恢复原型轮第 3 步）
- 依据：[阶段二路线图-v2](阶段二路线图-v2.md)（**D5：UI 风格采用 v2-1**）、[UI-V2原型轮-v1](UI-V2原型轮-v1.md)、[UI-V2原型轮-v1-review](UI-V2原型轮-v1-review.md)、[UI-V2风格对照轮-v1-review](UI-V2风格对照轮-v1-review.md)
- 所有者决定：**采用 v2-1 方向**；路线 A —— 先把原型铺满全量页面，所有者再审，然后才动正式前端。
- 视觉基准：**`prototypes/v2-1/` 的 tokens 与组件**，本轮**不得改色板、不得改已定结构**。

## 一、本轮目标

把 `prototypes/v2-1` 从 4 个方向样张补成**覆盖全部业务页面的可点击原型**，让所有者能逐页看、逐页提意见；同时保持"图片/图标全部预置占位 + 槽位清单可替换"的体系。**本轮仍不动正式前端**。

## 二、页面清单（按真实路由对齐，必须逐页覆盖）

评审已从正式前端路由表逐条拉取，**不要凭记忆增删**；每页在 README 表格里标注「完整版 / 骨架版 / 变体」。

**用户端（18 页）**

| # | 路由 | 对应正式页面 | 本轮要求 |
| --- | --- | --- | --- |
| 1 | `/login` | AuthView | 完整版（登录/注册双态） |
| 2 | `/password-reset` | PasswordResetView | 骨架版（步骤流） |
| 3 | `/` | HomeView | **已有**（不重做） |
| 4 | `/mall` | MallListView | 完整版（筛选 + 栅格 + 分页） |
| 5 | `/products/1` | ProductDetailView | **已有**（不重做） |
| 6 | `/cart` | CartView | 完整版（含空态） |
| 7 | `/checkout` | CheckoutView | 完整版（联系人 + 明细 + 提交） |
| 8 | `/orders` | OrderListView | 完整版（状态 + 操作 + 分页） |
| 9 | `/orders/1` | OrderDetailView | 完整版（状态时间线 + 快照） |
| 10 | `/me` | MeView | 完整版（资料 + 分区 Tab + 列表） |
| 11 | `/community` | CommunityHomeView | 完整版（含排序筛选组） |
| 12 | `/community/publish` | CommunityPublishView | 完整版（文本 + 媒体占位 + 提交） |
| 13 | `/posts/1` | PostDetailView | 完整版（媒体 + 互动 + 求助状态徽标） |
| 14 | `/posts/1/edit` | CommunityPublishView | 变体（复用发布页，仅标题/按钮文案不同） |
| 15 | `/forum` | ForumView | 完整版（分类筛选 + 文章列表 + 写文章入口） |
| 16 | `/forum/publish` | ArticlePublishView | 完整版（封面 + 正文编辑器区域用占位表示） |
| 17 | `/articles/1` | ArticleDetailView | 完整版（元信息 + 正文 + 互动） |
| 18 | `/articles/1/edit` | ArticlePublishView | 变体（同 16） |

**管理端（12 页）**

| # | 路由 | 对应正式页面 | 本轮要求 |
| --- | --- | --- | --- |
| 1 | `/login` | AdminLoginView | 完整版 |
| 2 | `/change-password` | AdminPasswordChangeView | 骨架版 |
| 3 | `/` | AdminHomeView | 完整版（概览指标卡 + 最近数据） |
| 4 | `/orders` | AdminOrderListView | 完整版 |
| 5 | `/orders/1` | AdminOrderDetailView | 完整版（含状态操作） |
| 6 | `/content` | AdminContentView | 完整版（内容审核/隐藏恢复） |
| 7 | `/products` | AdminProductListView | **已有**（不重做） |
| 8 | `/products/1` | AdminProductEditView | 完整版（表单 + SKU 区） |
| 9 | `/purchase-intents` | AdminPurchaseIntentView | 完整版 |
| 10 | `/users` | AdminUserListView | 完整版 |
| 11 | `/ai` | AdminAiView | 完整版（统计卡片 + 图表占位） |
| 12 | `/media` | AdminMediaView | 完整版（列表 + 筛选 + 孤立清理入口） |

**说明**：
- 用户端与管理端的 `/login`、管理端 `/` 与用户端 `/` 路由相同但在**不同原型基路径**下（建议 `v2-1` 内部用 `/admin/*` 前缀承载管理端页面，保持一个 dev server 即可；若你选择两套路由分组，请在 README 说明）；
- `/home-brand`（v2-1 里的方向对照页）**保留**，但需在页面与 README 标注「**已否决的方向样张（决策 D5）**」，避免被误认为待落地页面。

## 三、必须延续的体系（不得退化）

1. **视觉**：沿用 `v2-1` 的 `styles/tokens.css` 与组件皮肤，**不改色板、不改已定布局骨架**；
2. **占位资源**：所有需要图片的位置**必须用 `MediaSlot`**（禁止裸 `<img>` 指向外部/本地图片文件），并**先在 `manifest.json` 登记槽位**再使用：
   - 需新增的槽位示例（按页面需要扩展，命名保持 `区域-用途` 风格）：`mall-card-1..n`、`community-post-1..n`、`post-detail-hero`、`forum-article-cover-1..n`、`article-cover`、`article-inline-1..2`、`me-avatar`、`admin-content-thumb`、`admin-ai-chart`、`checkout-map` 等；
   - `label` 统一由 `manifest` 提供（沿用上一轮已实现的 `resolvedLabel` 逻辑），**页面不必重复传 label**；
   - `?slots=1` 开关在所有页面生效；
3. **图标**：沿用本地 SVG 图标集；需要新图标（购物车、订单、筛选、上传、搜索、图表等）继续加 `src/assets/icons/*.svg`，**不得引入图标库或 CDN**；
4. **数据**：`src/data/*.ts` 虚构数据，**不得出现真实用户数据/PII**；
5. **导航**：补一个能到达**全部页面**的导航（用户端顶部导航 + 管理端侧栏），便于所有者逐页点击；页面之间用真实路由跳转，不要用锚点假跳；
6. **交互深度**：可切换的筛选/Tab/分页要有可点状态（静态假数据即可）；表单校验与提交只需示意（提示/toast 可省略），**不要假装成真实后端**。

## 四、验收（评审方独立复核）

1. **页面完整性（硬门槛）**：评审会用正式前端路由表逐条核对 —— 原型必须能访问清单里的**每一页**，README 表格标注与实现一致；缺一页即不通过；
2. **槽位体系**：`manifest.json` 合法、字段齐全；评审抽查 6 个页面，确认页面上出现的槽位名**全部在清单内**、且 `?slots=1` 显示一致；页面中不存在指向外部网络的 `<img>`/`url()`；
3. **零外部请求**：评审用 CDP 遍历全部页面，`external` 必须为 0；
4. **构建与类型**：`typecheck` 与 `build` 退出码 0；
5. **无新依赖/二进制**：`package.json` 依赖与 v2-1 保持一致；不引字体、不引图片文件、不提交 `dist`/`node_modules`；
6. **视觉一致性**：与 v2-1 已定 tokens 一致（评审抽查 3 处颜色/圆角/阴影值是否来自 tokens）；
7. **截图**：`docs/plan/assets/ui-v2/` 下按页命名（`mall.png`、`cart.png`、`admin-home.png` …），桌面视口 1440×900；截图内不得含 PII；
8. **端口**：结束时关闭 dev server，`netstat -ano | Select-String ':5177'` 无输出。

## 五、红线

- **不改色板、不改已定结构**（D5 已定 v2-1）；
- 不动 `prototypes/v1`；不动 `prototypes/v2-2`（**未采用、停止维护**，仅可加"未采用"标注）；
- 不动 `apps/web`、`apps/admin`、后端与迁移；
- 不新增依赖、不引字体文件、不引外部图片/CDN；仓库内不新增图片二进制；
- 无真实数据/PII/密钥；不新增任务书外文件（含 `PRODUCT.md` 类）。

## 六、v2-2 标注（顺带，1 分钟）

- `prototypes/README.md` 顶部与 `prototypes/v2-2/README.md` 顶部各加一行声明：**「未采用方向（决策 D5）· 停止维护 · 勿基于此开发」**；
- 对照截图保留在 `docs/plan/assets/ui-v2-compare/`（决策留痕）。

## 七、停点（先停下说明）

1. 某页在原型阶段**必须依赖后端数据**才能表达（例如 AI 统计的真实图表）→ 说明后可用"图表占位/静态示意"替代，不要为此接后端；
2. 认为需要新增组件库或字体才能做某页；
3. 发现 v2-1 的 tokens **不足以覆盖**新增页面（例如缺少表格/表单/图表相关 token）→ 请列清单并停下，由评审决定是"本轮补 token（属规范 v2 增量，可能需要并入 2-3）"还是"用现有 token 近似"；
4. 认为 30 页超出单轮可交付范围 → 给出建议的批次划分（例如先用户端主流程 8 页，管理端下一批），由所有者确认。

## 八、交付物

- `prototypes/v2-1/` 全量页面 + 扩展后的 `manifest.json` + 新增本地图标 + 导航；
- `prototypes/v2-1/README.md`：**页面清单表**（路由 / 完整版-骨架版-变体 / v2 相对现状改了什么 / 使用槽位）+ **槽位总表** + 替换真实照片三步（沿用并更新）；
- `prototypes/README.md`：v2-2 未采用声明 + 三版说明更新；
- `docs/plan/assets/ui-v2/` 全量页面截图；
- `docs/plan/UI-V2原型全量页面轮-v1-review.md`（五段式 + 页面完整性核对结果 + 槽位抽查 + 外部请求证据 + 端口清理）；
- `docs/README.md` 索引：本任务书已由评审预先登记，创建 Review 时补 `-v1-review` 条目。

## 九、后续衔接

- 所有者逐页看原型 → 提调整意见（可逐页批注）→ 评审汇总后下发 **2-3 骨架轮**（按 v2-1 风格写规范 v2 增量 + admin HTML 骨架 + 首屏资产审计 + 布局骨架 + a11y 基线）；
- 2-3 之后进入 **2-4/2-5** 把原型落到正式前端（用户端关键路径 → 管理端与全站走查）。
