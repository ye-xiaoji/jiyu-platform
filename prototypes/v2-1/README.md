# 机域 UI V2-1 原型

这是阶段二 2-2b 的全量页面原型，采用已确定的方向 A：克制、清晰、工程感。使用 Vue 3 + Vite + TypeScript，所有视觉占位由 CSS 与本地 SVG 生成，不请求外部图片、图标或 CDN。

## 启动与路由约定

```powershell
cd E:\projectfamily\web-project\robotdemo1\prototypes\v2-1
pnpm install
pnpm dev -- --port 5177
```

用户端沿用正式路由；为避免与同一原型应用的用户端 `/login`、`/` 冲突，管理端在本原型中统一使用 `/admin/*` 前缀。管理端侧栏可以到达全部管理页。

访问任意页面时默认显示用途占位；追加 `?slots=1` 强制显示槽位标签层，例如 `http://localhost:5177/mall?slots=1`。

## 页面清单

页面状态：`完整` 表示主流程和关键区块齐全；`变体` 表示复用同一发布页表达编辑态；`骨架` 表示用静态示意表达尚未接入的真实数据。

### 用户端

| 路由 | 状态 | 相对现状的变化 | 使用槽位 |
| --- | --- | --- | --- |
| `/login` | 完整 | 将登录、注册切换与安全提示放入统一认证工作区 | 无 |
| `/password-reset` | 完整 | 补齐找回密码步骤与验证码状态 | 无 |
| `/` | 完整 | 首页按社区、商品推荐、AI 入口分层组织 | `home-hero`、`home-product-1/2/3` |
| `/mall` | 完整 | 增加分类、排序、推荐标识与商品分页骨架 | `mall-card-1..6` |
| `/products/1` | 完整 | 强化推荐标签、库存语义、技术咨询和规格信息 | `product-hero`、`product-detail-1/2` |
| `/cart` | 完整 | 将选中商品、数量调整和价格摘要集中呈现 | `product-hero`、`product-detail-1` |
| `/checkout` | 完整 | 用地址、商品快照、支付方式三段式表达结算 | `checkout-map`、`product-hero` |
| `/orders` | 完整 | 增加状态筛选、订单摘要与下一步动作 | `product-hero` |
| `/orders/1` | 完整 | 用时间线和订单明细呈现履约过程 | `product-hero`、`product-detail-1` |
| `/me` | 完整 | 个人资料、内容、收藏和安全操作归入个人工作台 | `me-avatar` |
| `/community` | 完整 | 动态广场以标签、状态、媒体和回应数为核心 | `post-card-1/2/3` |
| `/community/publish` | 完整 | 将发布动态拆成内容、媒体和可见范围 | `community-publish-media-1/2/3` |
| `/posts/1` | 完整 | 动态详情补充求助状态、互动和评论结构 | `post-detail-hero` |
| `/posts/1/edit` | 变体 | 复用发布动态页，切换为编辑态 | `community-publish-media-1/2/3` |
| `/forum` | 完整 | 论坛以领域筛选、文章摘要与封面为主 | `forum-article-cover-1/2/3` |
| `/forum/publish` | 完整 | 以标题、分类、摘要和正文槽位表达写文章 | `article-cover`、`article-inline-1/2` |
| `/articles/1` | 完整 | 文章详情加入目录感、来源区和讨论入口 | `article-cover`、`article-inline-1/2` |
| `/articles/1/edit` | 变体 | 复用写文章页，切换为编辑态 | `article-cover`、`article-inline-1/2` |

### 管理端（原型前缀 `/admin`）

| 路由 | 状态 | 相对现状的变化 | 使用槽位 |
| --- | --- | --- | --- |
| `/admin/login` | 完整 | 用独立认证入口表达后台安全边界 | 无 |
| `/admin/change-password` | 完整 | 提供首次登录强制改密流程 | 无 |
| `/admin/` | 完整 | 用真实数字示意工作台概览与快捷入口 | 无 |
| `/admin/orders` | 完整 | 增加订单筛选、状态和履约动作 | 无 |
| `/admin/orders/1` | 完整 | 以订单时间线和快照信息表达详情 | `product-hero` |
| `/admin/content` | 完整 | 将动态、文章、隐藏/恢复/删除动作集中管理 | `admin-content-thumb-1/2/3` |
| `/admin/products` | 完整 | 保留既有商品列表方向样张并接入全局管理导航 | `admin-product-thumb` |
| `/admin/products/1` | 完整 | 补充文案、分类、上下架与 SKU 编辑区 | `product-hero`、`product-detail-1/2` |
| `/admin/purchase-intents` | 完整 | 以筛选表格表达线索留痕与状态流转 | 无 |
| `/admin/users` | 完整 | 补齐用户筛选、分页和禁用语义 | 无 |
| `/admin/ai` | 骨架 | 用静态趋势图表达仅看元数据、不看正文的管理口径 | `admin-ai-chart` |
| `/admin/media` | 完整 | 补齐类型筛选、关联状态、预览与孤立清理入口 | `admin-media-thumb-1/2/3` |

`/home-brand` 仍保留作为 **已否决的方向样张（D5）**，只用于回看对照，不纳入当前主线开发；当前采用方向为 v2-1。

## 槽位与本地资源

`src/assets/placeholders/manifest.json` 是槽位的单一事实源。`MediaSlot` 根据 `slot` 从 manifest 读取中文 `label`，页面传入的 label 只作为未知槽位的降级值；因此页面展示文案与槽位清单不会分叉。新增槽位必须先登记，再在页面使用。占位图形、导航图标和操作图标均来自 CSS 或 `src/assets/icons/*.svg`，不发起外部请求。

### 槽位总表（37 个）

| 页面区域 | slot |
| --- | --- |
| 首页与方向样张 | `home-hero`、`brand-hero`、`home-product-1`、`home-product-2`、`home-product-3` |
| 商品与商城 | `product-hero`、`product-detail-1`、`product-detail-2`、`mall-card-1`、`mall-card-2`、`mall-card-3`、`mall-card-4`、`mall-card-5`、`mall-card-6` |
| 后台商品 | `admin-product-thumb` |
| 结算与订单 | `checkout-map` |
| 动态 | `post-card-1`、`post-card-2`、`post-card-3`、`community-publish-media-1`、`community-publish-media-2`、`community-publish-media-3`、`post-detail-hero` |
| 文章 | `forum-article-cover-1`、`forum-article-cover-2`、`forum-article-cover-3`、`article-cover`、`article-inline-1`、`article-inline-2` |
| 个人中心 | `me-avatar` |
| 后台内容与运营 | `admin-content-thumb-1`、`admin-content-thumb-2`、`admin-content-thumb-3`、`admin-ai-chart`、`admin-media-thumb-1`、`admin-media-thumb-2`、`admin-media-thumb-3` |

替换真实照片只需三步：

1. 将小尺寸图片放入约定的本地资源目录，例如 `public/media/`，不要使用外部 CDN。
2. 在对应页面的 `MediaSlot` 传入本地 `src`，或按清单更新 `manifest.json` 的 `replaceWith`。
3. 刷新页面并用 `?slots=1` 和槽位名核对图片是否落在正确位置。

原型不包含真实用户数据、密钥、口令、令牌或二进制图片。
