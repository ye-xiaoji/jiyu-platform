# UI V2 原型全量页面轮 v1 Review 自述

## 一、范围与依据

本轮按 `docs/plan/UI-V2原型全量页面轮-v1.md` 执行，视觉基准为 D5 已确定的 `prototypes/v2-1/`。仅改原型与本轮交付证据，未改 `apps/web`、`apps/admin`、后端、数据库迁移、`prototypes/v1` 或 `prototypes/v2-2` 内容。

交付结果：用户端 18 页、管理端 12 页全部有可访问路由；管理端因与用户端共用一个 Vite 原型应用，使用 `/admin/*` 前缀承载，侧栏可到达全部管理页面。`/home-brand` 保留为“已否决的方向样张（D5）”，不作为当前主线。

## 二、文件清单

### 原型壳、数据与资源

- `prototypes/v2-1/src/App.vue`：用户端顶部导航、管理端入口、路由出口。
- `prototypes/v2-1/src/router.ts`：新增 30 条全量页面路由，编辑页复用发布页组件。
- `prototypes/v2-1/src/main.ts`：接入全量页面公共样式。
- `prototypes/v2-1/src/data/fullContent.ts`：虚构商品、内容、订单、用户和意向数据，无真实 PII。
- `prototypes/v2-1/src/styles/full-pages.css`：表单、列表、订单、社区、管理端等公共页面样式。
- `prototypes/v2-1/src/assets/placeholders/manifest.json`：由 9 个扩展为 37 个槽位，均含 `slot/label/ratio/recommended/placeholder/replaceWith`。
- `prototypes/v2-1/src/components/AdminShell.vue`：管理端统一侧栏壳。
- `prototypes/v2-1/src/components/IconSlot.vue`：扩展本地导航、筛选、操作和状态图标名。
- `prototypes/v2-1/src/components/MediaSlot.vue`：按 slot 从 manifest 读取 label，`?slots=1` 标签开关保持一致。
- `prototypes/v2-1/src/assets/icons/cart.svg`、`search.svg`、`filter.svg`、`edit.svg`、`chart.svg`、`comment.svg`、`upload.svg`、`shield.svg`、`heart.svg`：本地 SVG 图标，无外部依赖。
- `prototypes/v2-1/README.md`：30 页清单、37 个槽位总表、路由约定和真实照片替换步骤。

### 用户端页面

- 新增：`LoginPage.vue`、`PasswordResetPage.vue`、`MallPage.vue`、`CartPage.vue`、`CheckoutPage.vue`、`OrdersPage.vue`、`OrderDetailPage.vue`、`MePage.vue`、`CommunityPage.vue`、`CommunityPublishPage.vue`、`PostDetailPage.vue`、`ForumPage.vue`、`ArticlePublishPage.vue`、`ArticleDetailPage.vue`。
- 保留并接入导航：`HomePage.vue`、`ProductDetailPage.vue`。
- 编辑变体：`/posts/1/edit` 与 `/articles/1/edit` 分别复用动态发布页与文章发布页。
- `HomeBrandPage.vue`：补充“已否决的方向样张（D5）”页面标识。

### 管理端页面

- 新增：`AdminLoginPage.vue`、`AdminPasswordChangePage.vue`、`AdminHomePage.vue`、`AdminOrderListPage.vue`、`AdminOrderDetailPage.vue`、`AdminContentPage.vue`、`AdminProductEditPage.vue`、`AdminPurchaseIntentPage.vue`、`AdminUserListPage.vue`、`AdminAiPage.vue`、`AdminMediaPage.vue`。
- `AdminProductListPage.vue`：沿用原有方向样张，通过路由和管理端导航纳入全量页面地图，未重做其既有主体。

### 文档与证据

- `docs/README.md`：登记本轮 `UI-V2原型全量页面轮-v1-review`。
- `docs/plan/assets/ui-v2/`：30 张 1440×900 页面截图与 `crawl.json` 巡检记录。

## 三、验收与证据

### 页面、槽位与网络

使用 `app/frontend/scripts/perf/cdp.mjs` 打开的单个 Chromium 会话，设置 `1440×900` 视口，逐条访问 30 个路由并追加 `?slots=1`。结果写入 `docs/plan/assets/ui-v2/crawl.json`：

```text
routeCount=30
externalRequestCount=0
unknownSlotCount=0
emptyPages=[]
png_count=30
bad_dimensions=[]
manifest_count=37
manifest_fields_ok=true
```

页面截图文件名与路由一一对应：用户端含 `login.png`、`home.png`、`mall.png`、`product-detail.png`、`cart.png`、`checkout.png`、`orders.png`、`order-detail.png`、`me.png`、`community.png`、`community-publish.png`、`post-detail.png`、`post-edit.png`、`forum.png`、`article-publish.png`、`article-detail.png`、`article-edit.png` 等；管理端含 `admin-login.png`、`admin-home.png`、`admin-orders.png`、`admin-content.png`、`admin-products.png`、`admin-product-edit.png`、`admin-purchase-intents.png`、`admin-users.png`、`admin-ai.png`、`admin-media.png` 等。

CDP 的 `performance.getEntriesByType('resource')` 只保留当前 origin；30 页外部请求总数为 0。`rg` 检查源码中的 `<img>` 仅命中 `IconSlot` 本地图标和 `MediaSlot` 的真实图片分支，页面图片位置未绕过 `MediaSlot`。manifest 的 37 个 slot 均被页面抽查或登记，未知槽位数为 0。

### 类型与构建

在 `prototypes/v2-1` 执行：

```text
pnpm typecheck
$ vue-tsc --noEmit

pnpm build
$ vue-tsc -b && vite build
✓ 143 modules transformed.
✓ built in 866ms
TYPECHECK_EXIT=0 BUILD_EXIT=0
```

构建输出有一条 lightningcss 对公共 CSS 中历史 `:deep` 写法的提示，但不影响构建退出码；本轮没有引入新依赖、字体、外部图片或 CDN。`dist` 与 `node_modules` 未作为交付文件加入截图或文档清单。

### 端口清理

截图巡检后已停止 5177 dev server；停止后检查监听状态：

```text
5177_LISTENING=0
```

此前产生的连接仅有短暂 `TIME_WAIT`，没有 `LISTENING` 进程。

## 四、偏差与已知留白

1. 管理端正式产品与用户端共用同一原型入口，无法同时占用相同的 `/login` 与 `/`，所以原型采用任务书允许的 `/admin/*` 路由分组；侧栏与 README 已明确该取法。
2. `/admin/ai` 的趋势图是静态示意，未接后端统计；页面文案明确只展示调用元数据与趋势、不展示聊天正文。
3. 本轮仍是原型，不实现真实登录、筛选请求、提交、分页和后端动作；可点击状态仅用于表达交互方向。
4. 构建工具对全局公共样式中的 `:deep` 产生提示，typecheck/build 均为 0；它来自全局样式的占位选择器，不改变页面运行结果，后续骨架轮可统一整理公共 CSS 写法。
5. `prototypes/v2-2` 只保留 D5“未采用、停止维护”声明，本轮没有复制全量页面，也没有改动其视觉内容。

## 五、建议处理

建议所有者先按截图逐页确认用户主流程、社区文章区和管理端数据密度；确认后再将 2-3 骨架轮的规范增量落到正式前端。若进入骨架轮，优先把本轮已验证的 `MediaSlot`/manifest 单一事实源、管理端 `AdminShell`、表格/表单公共节奏和无外部请求约束作为基线，并在处理公共 `:deep` 提示时保持现有视觉不变。
