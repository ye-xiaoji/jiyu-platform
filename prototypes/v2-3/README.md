# 机域 UI V2-1 原型

这是阶段二 2-2c 的全量页面原型，采用已确定的方向 A：克制、清晰、工程感。使用 Vue 3 + Vite + TypeScript，所有视觉占位由 CSS 与本地 SVG 生成，不请求外部图片、图标或 CDN。批次 1 完成 AI/媒体骨架，批次 2 完成内容与信息架构，批次 3 完成动效、一致性与可达性收口。

## 启动与路由约定

```powershell
cd E:\projectfamily\web-project\robotdemo1\prototypes\v2-1
pnpm install
pnpm dev -- --port 5177
```

用户端沿用正式路由；为避免与同一原型应用的用户端 `/login`、`/` 冲突，管理端在本原型中统一使用 `/admin/*` 前缀。管理端侧栏可以到达全部管理页。

访问任意页面时默认只显示槽位小角标（`.media-slot__badge`，内容就是槽位名，例如 `home-hero`）；追加 `?slots=1` 展开完整说明层（用途、槽位名、比例、建议尺寸/时长），例如 `http://localhost:5177/mall?slots=1`——素材准备依据以这一层为准。

## 页面清单

页面状态：`完整` 表示主流程和关键区块齐全；`变体` 表示复用同一发布页表达编辑态；`骨架` 表示用静态示意表达尚未接入的真实数据。

### 用户端

| 路由 | 状态 | 相对现状的变化 | 使用槽位 |
| --- | --- | --- | --- |
| `/login` | 完整 | 将登录、注册切换与安全提示放入统一认证工作区 | 无 |
| `/password-reset` | 完整 | 补齐找回密码步骤与验证码状态 | 无 |
| `/` | 完整 | 默认使用本地 hero 图片（`?hero=video` 进入 home-hero-video 占位分支），其后依次是商城、社区、论坛双向滚动区与世界轮播区 | 本地 human.png / robot.png；`home-hero`、`home-hero-video`（非默认）、`home-product-1..6`、`home-world-carousel-1..3` |
| `/mall` | 完整 | 一级四类 + 选中后展开的二级筛选条，排序、推荐标识与商品分页骨架 | `mall-card-1..6` |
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
| `/forum` | 完整 | 论坛以 9 个领域筛选、搜索、12 篇演示文章与封面为主 | `forum-article-cover-1/2/3` |
| `/ai` | 完整 | 沉浸式全屏对话：会话列表收进左侧抽屉（默认收起）、资料引用改为对话内联卡片、输入框 sticky 在对话区底部 | `ai-demo-video`（回答后出现在内联资料卡里） |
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

### 槽位总表（47 个）

| 页面区域 | slot |
| --- | --- |
| 首页与方向样张 | `home-hero`、`brand-hero`、`home-product-1` 至 `home-product-6`、`home-world-carousel-1` 至 `home-world-carousel-3` |
| 商品与商城 | `product-hero`、`product-detail-1`、`product-detail-2`、`mall-card-1`、`mall-card-2`、`mall-card-3`、`mall-card-4`、`mall-card-5`、`mall-card-6` |
| 后台商品 | `admin-product-thumb` |
| 结算与订单 | `checkout-map` |
| 动态 | `post-card-1`、`post-card-2`、`post-card-3`、`community-publish-media-1`、`community-publish-media-2`、`community-publish-media-3`、`post-detail-hero` |
| 文章 | `forum-article-cover-1`、`forum-article-cover-2`、`forum-article-cover-3`、`article-cover`、`article-inline-1`、`article-inline-2` |
| 个人中心 | `me-avatar` |
| 后台内容与运营 | `admin-content-thumb-1`、`admin-content-thumb-2`、`admin-content-thumb-3`、`admin-ai-chart`、`admin-media-thumb-1`、`admin-media-thumb-2`、`admin-media-thumb-3` |
| AI 对话 | `ai-demo-video`（视频，16:9，1280×720，00:42） |
| 首页首屏 | `home-hero-video`（视频，16:9，1920×1080，8–15s；与 `home-hero` 海报帧成套） |
| 商品详情 | `product-demo-video`（视频，16:9，1280×720，20–60s） |
| 动态广场 | `post-video-1`（视频，16:9，1280×720，≤60s） |

当前首页基线的 hero 默认使用 public/media/home/hero/human.png 与 public/media/home/hero/robot.png 两张本地真实图交替渲染；home-hero 与 home-hero-video 槽位暂不作为默认 hero 媒体使用，?hero=video 仅保留 home-hero-video 的占位分支。相关本地素材不入库，缺失时页面会回到占位槽位。

#### v2-3 当前首页素材现状（2026-09-30）

- 已接本地图：hero 默认图 `human.png` / `robot.png`（直接渲染，不占 `MediaSlot`）、商城 `home-product-1..6`（`home/products/*.png`）、首页动态区 13 张本地图（`home/dynamic/*.png`，由 `post-card-1..3` 复用）、论坛区 `forum-article-cover-1..3.webp`，以及世界轮播 `home-world-carousel-1..3`（`home/world/*.webp`，通过 `MediaSlot` + `src` 接入）。
- 仍占位：`home-hero` 槽位本身（默认 hero 走两张真实图）、`home-hero-video`，以及本段未列出的其它 manifest 槽位；缺少本地素材时继续显示占位。
- 候选图清理：13 个带中文、空格和括号的候选原文件已移出 `public/media/home/dynamic/` 并归档到仓库外；页面不引用这批文件名，动态区继续使用已规范化的 ASCII kebab-case 文件名。
- 轮播图说明：当前三张为本地既有候选的 16:9 / 2400×1350 无水印裁切版，用于接通页面与验证布局；待图像生成工具可用后，按 `docs/plan/首页素材与图片提示词-v1.md` 的三条提示词替换，文件名与槽位保持不变。

#### v2-3 当前商城与订单链路素材现状（2026-10-05）

- `/mall` 的六张商品卡继续读取 `fullContent.ts` 的 `media` 映射；`public/media/home/products/` 下六张商品图已原位清理右下角“豆包AI生成”水印，保持 2304×1728 尺寸与文件名不变，原图已备份到仓库外。
- RoboArm M2 在商品详情中的实际图片为：主图 `public/media/home/products/roboarm-m2.png`、细节图 1 `public/media/home/dynamic/roboarm-powered.png`、细节图 2 `public/media/home/dynamic/roboarm-parts.png`；三张均为 RoboArm 语义，主图和细节图不混用其他商品。
- Sense Lite 触觉模组使用独立本地矢量产品图 `public/media/commerce/sense-lite.svg`，不再复用 Grip Mini 或其他商品图；`/cart` 与 `/checkout` 通过 `src/data/commerceMedia.ts` 的 `orderItemMedia` 按商品名映射。
- `src/data/commerceMedia.ts` 集中维护 `product-hero`、`product-detail-1/2`、`checkout-map` 和两件购物车商品的实际本地 `src`；`checkout-map` 使用 `public/media/commerce/checkout-map.svg`，不请求外部图片、图标或 CDN。
- `/orders` 与 `/orders/1` 的 RoboArm 商品图沿用 `product-hero` 主图映射；`?slots=1` 仍保留槽位角标核对入口。
- `product-demo-video` 仍无本地视频源，规格 tab 使用已清理水印的 RoboArm 主图作海报；这不代替商品演示视频终稿。

#### v2-3 当前社区、论坛、文章与个人中心素材现状（2026-10-05）

- `src/data/contentMedia.ts` 集中维护动态卡、动态发布预览、论坛封面、文章媒体和头像的本地 `src`；上述页面不再各自散落同义路径。
- 动态广场九种演示记录按卡片 ID 与媒体索引稳定映射：单图使用 `robot-grip.png`，四足使用 `quadruped-start/turn.png`，无人机使用 `drone-bench-1/2.png`、`drone-repair.png`，机械臂装配使用 `roboarm-parts/wiring/powered/grip.png`，外壳对比使用 `shell-before/after.png`，参数调试使用 `quadruped-tuning.png`；另补一条五图矩阵，5 项和现有九图矩阵单卡内均无重复。
- `post-detail-hero` 使用 `robot-grip.png`；`/posts/1/edit` 复用 `community-publish-media-1/2/3` 的本地预览映射。视频卡没有本地视频源，仅使用 `quadruped-turn.png` 作为 poster，不再写虚构时长。
- `/forum` 的三张封面继续使用 `public/media/forum-article-cover-1..3.webp`；文章封面使用 `forum-article-cover-1.webp`，正文插图 1/2 分别使用 `roboarm-wiring.png`、`roboarm-parts.png`。
- `/me` 头像使用本地无隐私、无水印 SVG：`public/media/profile/me-avatar.svg`。

#### v2-3 当前管理端素材现状（2026-10-05）

- `src/data/adminMedia.ts` 集中维护管理端商品行、内容缩略图、媒体缩略图和 AI 图表映射；订单快照与商品编辑继续复用 `commerceMedia.ts`，不复制已有商品主图路径。
- `/admin/orders/1` 与 `/admin/products/1` 的 `product-hero`、`product-detail-1/2` 均复用用户端商品详情口径：`home/products/roboarm-m2.png`、`home/dynamic/roboarm-powered.png`、`home/dynamic/roboarm-parts.png`。
- `/admin/products` 按 SKU 映射三行缩略图：RoboArm M2 使用 `roboarm-m2.png`，Vision Core 使用视觉标定封面 `forum-article-cover-2.webp`，Drive X2 使用本地控制器矢量图 `admin/drive-x2-controller.svg`；未改商品名称、价格、SKU、状态或推荐状态。
- `/admin/content` 三行分别使用 `roboarm-powered.png`、`forum-article-cover-1.webp`、`forum-article-cover-2.webp`；隐藏/恢复操作仍未接接口。`/admin/media` 三行分别使用商品主图、`quadruped-tuning.png` 和 `shell-after.png`；其中 `admin-media-thumb-2` 在 manifest 中登记为 `video`，视频行仅传 `poster-src`、不传 `src`，默认显示本地 poster，`?slots=1` 显示“视频海报”，不生成或伪造 mp4。
- `/admin/ai` 图表使用本地静态 SVG `public/media/admin/admin-ai-trend.svg`，只表达近 7 日调用量与成功状态的示意趋势；页面继续标注“元数据视图”，不展示 Prompt、回答正文或个人隐私字段。

替换真实照片只需三步：

1. 将小尺寸图片放入约定的本地资源目录，例如 `public/media/`，不要使用外部 CDN。
2. 在对应页面的 `MediaSlot` 传入本地 `src`，或按清单更新 `manifest.json` 的 `replaceWith`。
3. 刷新页面并用 `?slots=1` 和槽位名核对图片是否落在正确位置。

原型不包含真实用户数据、密钥、口令、令牌或二进制图片。`public/media/` 下是**本地演示素材，不入库**，clone 后需自备；素材缺失时页面会走占位槽位。替换时使用本地素材文件，推荐 H.264/MP4，单文件建议不超过 10MB。`home-hero-video` 必须与 `home-hero` 海报帧成套，加载或未提供视频时显示海报占位。

### 批次 2：内容定稿与静态映射

首页默认采用候选 1（工程实践向），可通过 `/?copy=2` 或 `/?copy=3` 对比候选 2/3；三组都保留首屏主张、说明和双 CTA。商品详情的 SKU 是静态假数据联动：规格组选择只切换展示价格（顶部价格与规格摘要同步变化），缺货规格置灰；"库存档位"一行是固定示意文案（恒为"充足，不展示具体数字"），不随选择变化，也不连接后端。

商城分类体系在 **2-2d 批次 3** 重构为两级（一级四类由所有者拍板），当前结构与映射见文末「2-2d 批次 3」小节；商城仍只做分类与分页，不加搜索。

#### 动态卡片矩阵

动态广场静态示例覆盖：纯文字、1 图、2 图、3 图、4 图、5–9 图九宫格、1 视频。图片和视频每个媒体位均使用 `MediaSlot`；视频示例使用 `post-video-1`，封面占位带播放按钮，时长角标显示 manifest 登记的口径 `≤60s`（表示"素材待定、建议不超过 60 秒"）；动态正文 meta 行中的 `00:38` 只是这条示例动态里的虚构时长文案。两者口径不同，素材时长最终以正式素材为准，与图片形态互斥。

#### 论坛领域与搜索

论坛领域为 **9 个**：机械设计与结构、运动控制与标定、嵌入式与驱动、视觉与感知、ROS 与工具链、AI 算法与边缘部署、硬件选型与采购、项目实战与复盘，加上承接未归类帖子的「**其他**」；筛选条首项是「全部领域」。领域清单与空态文案集中在 `src/data/forumCopy.ts`。筛选条里的「全部领域 / 全部」走独立视觉通道（实心胶囊），与描边下划线式的分类项区分开，口径见 2-2d 批次 1 小节。演示文章 12 篇，**9 个领域每个至少 1 篇**（封面槽位 `forum-article-cover-1/2/3` 循环复用），工具栏标注「演示内容」。搜索仅在前端对静态标题、摘要和领域标签过滤，显示结果数；空态按情境给正文：关键词没命中 →「没找到？换个词。」、点「其他」为空 →「其他」的收纳说明、其余领域为空 → 通用文案 +「写一篇」发布入口。

## 2-2c 批次 1：素材清单

`MediaSlot` 以 `src/assets/placeholders/manifest.json` 为单一事实源读取 label、类型、比例和建议尺寸；页面只传 slot，未知 slot 才使用传入 label 作为降级值。默认态只渲染槽位小角标（槽位名），完整说明块仅在 `?slots=1` 时展开；视频占位在小角标之外另带播放按钮与时长角标。首页商城、动态、论坛、世界轮播以及商城订单链路的指定图片槽位已通过本地 `src` 加载演示素材；商品演示视频仍无本地视频源，使用本地商品图作海报，其余未提供素材的槽位继续显示占位。

| 槽位 | 用途 | 类型 | 比例 | 建议分辨率 / 时长 | 替换路径 |
| --- | --- | --- | --- | --- | --- |
| `home-hero` | 首页主视觉（满宽 hero 海报帧） | 图 | 16:9 | 2400×1350 | `public/media/home-hero.webp` |
| `brand-hero` | 品牌主视觉 | 图 | 1:1 | 960×960 | `public/media/brand-hero.webp` |
| `home-product-1..6` | 首页商品卡 | 图 | 4:3 | 640×480 | `public/media/home-product-{n}.webp` |
| `home-world-carousel-1..3` | 首页世界轮播图（自动轮播） | 图 | 16:9 | 2400×1350 | `public/media/home-world-carousel-{n}.webp` |
| `product-hero` | 商品主图 | 图 | 4:3 | 960×720 | `public/media/product-hero.webp` |
| `product-detail-1/2` | 商品细节图 | 图 | 1:1 | 640×640 | `public/media/product-detail-{n}.webp` |
| `admin-product-thumb` | 后台商品缩略图 | 图 | 1:1 | 320×320 | `public/media/admin-product-thumb.webp` |
| `mall-card-1..6` | 商城商品卡 | 图 | 4:3 | 640×480 | `public/media/mall-card-{n}.webp` |
| `checkout-map` | 结算配送示意 | 图 | 16:9 | 960×540 | 本地实现：`public/media/commerce/checkout-map.svg`（manifest 建议名：`public/media/checkout-map.webp`） |
| `post-card-1/2/3` | 动态卡片 | 图 | 4:3 | 640×480 | `public/media/post-card-{n}.webp` |
| `community-publish-media-1/2/3` | 动态发布媒体 | 图 | 4:3 | 640×480 | `public/media/community-publish-media-{n}.webp` |
| `post-detail-hero` | 动态详情媒体 | 图 | 16:9 | 1200×675 | `public/media/post-detail-hero.webp` |
| `forum-article-cover-1/2/3` | 论坛文章封面 | 图 | 16:9 | 960×540 | `public/media/forum-article-cover-{n}.webp` |
| `article-cover` | 文章封面 | 图 | 16:9 | 1200×675 | `public/media/article-cover.webp` |
| `article-inline-1/2` | 文章正文插图 | 图 | 16:9 | 960×540 | `public/media/article-inline-{n}.webp` |
| `me-avatar` | 个人头像 | 图 | 1:1 | 256×256 | `public/media/me-avatar.webp` |
| `admin-content-thumb-1/2/3` | 后台内容缩略图 | 图 | 4:3 | 480×360 | `public/media/admin-content-thumb-{n}.webp` |
| `admin-ai-chart` | AI 统计图表 | 图 | 16:9 | 960×540 | `public/media/admin-ai-chart.webp` |
| `admin-media-thumb-1/2/3` | 后台媒体缩略图 | 图 | 1:1 | 320×320 | `public/media/admin-media-thumb-{n}.webp` |
| `ai-demo-video` | AI 资料示意 | 视频 | 16:9 | 1280×720 / 00:42 | `public/media/ai-demo-video.mp4` |
| `home-hero-video` | 首页首屏视频 | 视频 | 16:9 | 1920×1080 / 8–15s | `public/media/home-hero-video.mp4` |
| `product-demo-video` | 商品演示视频 | 视频 | 16:9 | 1280×720 / 20–60s | `public/media/product-demo-video.mp4` |
| `post-video-1` | 动态视频卡 1 | 视频 | 16:9 | 1280×720 / ≤60s | `public/media/post-video-1.mp4` |

## 2-2c 批次 1：可达性矩阵

原型中新增或改动的可见交互均有真实路由、状态绑定或明确禁用。诚实口径：截至批次 3 收口，全站 86 个 `<button>` 中实测 0 个既无绑定也未 `disabled`（用户端 0 个、管理端 0 个）；其中当前页分页按钮统一 `disabled`，无后端接口的管理端动作明确标注“接口待接入”。按钮统计依据 `_jiyu-review-tmp/count-buttons.cjs`，并以 `pnpm typecheck` 与运行时点击复核为门禁。已接线交互见下表。

| 交互元素 | 目标 / 行为 |
| --- | --- |
| 品牌、首页、商城、技术社区、技术论坛、AI 助手 | `/`、`/mall`、`/community`、`/forum`、`/ai` |
| 头像菜单：个人中心、登录/注册、找回密码、购物车、结算、订单 | `/me`、`/login`、`/password-reset`、`/cart`、`/checkout`、`/orders` |
| 头像菜单：发布动态、写文章、管理端 | `/community/publish`、`/forum/publish`、`/admin/` |
| AI 悬浮入口、关闭、示例问题、发送 | 展开/收起面板；示例写入输入框；发送展示静态原型回应；空输入发送按钮禁用 |
| AI 悬浮窗“进入完整 AI 对话” | `/ai` |
| AI 页返回首页、新会话、会话列表、示例问题、发送问题 | `/`；清空并进入新会话；切换静态会话；写入输入框；展示静态回应；空输入发送按钮禁用 |
| 商品详情“开始咨询”及全站悬浮入口 | 打开悬浮咨询；显示“正在咨询：RoboArm M2 协作机械臂” |
| 原有页面的主流程链接、表单与管理侧栏 | 继续沿用各页真实路由；无后端行为的原型按钮已统一补齐为路由、状态绑定或明确 `disabled` |

## 2-2c 批次边界

批次 1 交付结构与素材体系，批次 2 已完成首页候选文案、商城 11 类、商品 SKU、动态 7 种卡片与论坛搜索；批次 3 收口全站动效、列表过渡、导航收紧、AI 打字机、无障碍降级与按钮可达性。

## 2-2c 批次 3：动效与一致性

- 区块 reveal：`IntersectionObserver`，14px / 450ms / ease-out / 只播一次 / 100ms stagger；`MutationObserver` 补扫异步路由 DOM，基础态保持可见，避免漏扫导致永久隐藏。
- 卡片 hover：3px 抬升，150ms；导航：真实 `.global-header` 从 76px 收紧至 56px，滚动超过 24px 触发，背景实心化。
- AI：主页与右下悬浮面板均使用 22ms 打字机与光标；面板 200ms 淡入位移；管理端指标 600ms 首次滚动。
- MediaSlot：真实媒体 `loading="lazy"` 与 200ms 淡入，占位始终保留比例；商城/论坛筛选使用 180ms 列表淡出淡入。
- `prefers-reduced-motion: reduce`：关闭位移、缩放和列表动画，仅保留透明度；运行时逐页核验 reveal 无隐藏元素。
- 证据目录说明：`assets/ui-v2/home-brand.png` 为 2-2a 遗留样张截图，不属于本批 31 条 capture 路由；其余截图与 `crawl.json` 一一对应。

## 2-2d 批次 1：社区卡片几何、论坛「其他」、商城「全部」

- **社区卡片媒体网格**：媒体列改为 `minmax(0, 1fr)`，媒体容器与媒体位补 `min-width: 0`，占位文案在槽内换行并做两行截断（不再靠撑破容器容纳文案）。修复前 `/community` 在 1440 / 1024 视口各有 14 处几何违规：`community-card--two` 第二张图右边界超出卡片 41.66px，同卡片两图重叠 52.66px，3 图与 9 图卡的相邻媒体位各重叠 6.67px；修复后 1440 / 1024 / 650 三档视口下媒体位全部落在所属卡片内、同卡片媒体位互不重叠、卡片之间互不重叠，20/20 个媒体槽的占位文案也落在槽内。
- **论坛「其他」领域**：归不进 8 个技术方向的帖子落到「其他」。2-2d-1b 已把演示文章补到 12 篇，**9 个领域每个至少 1 篇（含「其他」）**；领域空态仍保留按情境给文案的分支（见上「论坛领域与搜索」）。
- **「全部 / 全部领域」独立视觉通道**：`.tab--all`（`styles/full-pages.css`）用实心胶囊（`--color-brand-dark` 底、白字、999px 圆角、800 字重），分类项保持透明底 + 下划线激活态。运行时实测「全部」`background-color = oklch(0.32 0.08 235)`，普通项为 `rgba(0, 0, 0, 0)`。二级筛选条尚未建立，待商城信息架构重构（2-2d-3）时沿用同一口径。

## 2-2d 批次 2：首页重构与全站页脚

- **首屏 hero**：`home-hero` 作满屏海报帧（`?hero=video` 切到 `home-hero-video`，视频位保留、不作默认），左侧压深色蒙版的定位句 + 一句副文案 + 主 CTA（`/mall`）+ 次 CTA（`/community` 或 `/ai`，随候选文案）。hero 高占比 **0.76**；首页 DOM 中第一个 `<section>` 就是 `.home-hero`。hero 宽度口径在 2-2d 批次 2 时是「等于 `.page-frame` 宽」，2-2d-2b 已改为**破格满宽**（见下节）。
- **首屏文案**：默认候选 1「让机器人开发的每一步，都有据可依」，`?copy=2|3` 保留对比；首屏不再有 `.page-header` 抬头块与「候选 N · 工程实践向首页文案」标注（2-2d-2b 起 `.prototype-badge` 已全站摘除）。hero 内只保留抽象底板与槽位小角标，占位说明文字只在 `?slots=1` 出现。
- **浮现入场**：hero 文案四行按 `--motion-duration-reveal` / `--motion-ease-out` / `--reveal-distance` / `--reveal-stagger` 依次上浮，reduce 下直接静态显示。
- **三大概括**：商城「选对工具，少走弯路」、社区「别人的调试记录，就是你的起点」、AI「问一句，先有方向」，每张卡一句主张 + 一句说明 + 一个入口；其后依次是商城区块（`home-product-1..3` + 查看全部）、社区区块（+ 进入技术社区）、AI 区块。
- **全站页脚**（`components/SiteFooter.vue`，App 壳挂载）：逛机域（商城 / 技术社区 / 技术论坛 / AI 助手，均为真实路由）、关于与法务（4 个按钮 `disabled`）、备案信息（`京ICP备00000000号-1`、`京公网安备 00000000000000号`，全 0 演示号并注明非真实主体）、署名「作者：叶小鸡」。实测用户端 19 条路由全部存在页脚、滚到底后落在视口内且贴文档末尾，每页 4 个真实链接 + 4 个禁用按钮；管理端只保留版权行（`slim`）。

## 2-2d 批次 2b：hero 破格满宽、开发标识摘除、槽位口径统一

- **hero 破格满宽**：`.home-hero` 用 `margin-inline: calc(50% - 50vw)` 吃掉 `.page-frame` 的 1440 版心，再用等量 `padding-inline: calc(50vw - 50%)` 把内容盒拉回版心，使 hero 文案与下方区块左对齐；两侧各约 7.5px 的溢出由 `.app-shell { overflow-x: clip }` 裁掉（`clip` 不建立滚动容器，头部 sticky 不受影响）。**没有使用 `width: 100vw`**。实测四档视口（1440 / 1536 / 1920 / 2560，高 900）：hero 与媒体宽减 `innerWidth` 均为 **0px**，`scrollWidth === clientWidth`，`scrollTo(9999, 0)` 后 `scrollX` 仍为 **0**，hero 高占比 **0.76**；1920 下 hero 文案左边 328.5px 与商品卡左边 328.5px 对齐。
- **开发标识摘除**：`.prototype-badge`（`V2-1 · FULL MAP`）从头部整块移除，没有保留 `?dev=1` 之类的展示开关。实测 31 条路由：`.prototype-badge` 元素 0 个，头部文本不含 `V2-1` / `FULL MAP` / `候选` / `工程实践向` / `原型` / `示意`。
- **槽位标注口径**：默认态只渲染小角标 `.media-slot__badge`（槽位名），完整说明块 `.media-slot__label` 只在 `?slots=1` 渲染。实测 `/mall`、`/community`、`/ai` 默认态说明块 0 个、小角标 6 / 20 / 1 个；`?slots=1` 下完整说明恢复（`/mall` 6 块、宽 193px）。31 条路由默认态均无说明块。
- **素材尺寸连带**：`home-hero` 建议尺寸 1440×810 → **2400×1350（16:9）**，已同步 `manifest.json` 的 `recommended`、上表素材清单与页面说明文案（`?slots=1` 实测「home-hero · 16:9 · 建议 2400×1350」）。
- **证据重拍**：`docs/plan/capture-ui-v2.mjs` 的 base 改为 `process.env.CAPTURE_BASE ?? 'http://localhost:5177'`，不再焊死端口；本次以 `CAPTURE_BASE=http://localhost:5181` 重拍 31 页并更新 `crawl.json`（`routeCount 31 / external 0 / unknownSlots 0 / minTextLength 163 / 重复 MD5 0 / 重复文本 0`）。`assets/ui-v2/home-brand.png` 为 2-2a 遗留样张，保持现状。

## 2-2d 批次 3：商城信息架构重构（一级四类 + 二级筛选）

一级四类（所有者拍板，替换原 11 个扁平分类）：**通用人形 / 机械生命 / 配套组件 / 灵动机甲**，筛选条首项为「全部」。二级在一级选中后于其下方展开，带面包屑 `全部 / 配套组件`：

| 一级 | 二级 | 分法理由 |
| --- | --- | --- |
| 通用人形 | origin、工业生产、运动竞赛、科研教育、服务业、家庭陪护 | 人形整机按**业务场景**选型（任务书 §十） |
| 机械生命 | 四足机械狗、双足/多足仿生、仿生飞禽鱼类 | 仿生整机按**物种形态**分；原「仿生飞禽/鱼类」合并为一档，避免同类两个空档 |
| 配套组件 | 机械手/夹爪、机械臂、关节电机、减速器、传感器、控制器 | 部件与模组按**部件种类**分，保留 6 档 |
| 灵动机甲 | 无人机、扫地机器人、载人机甲 | 单功能整机按**功能品类**分 |

分类清单与二级定义集中在 `src/data/catalogTaxonomy.ts`；商品自身的归类字段是 `catalog[].primary` / `catalog[].secondary`（`src/data/fullContent.ts`），卡片上显示的就是这两个字段。

### 种子商品 → 新分类映射

| 种子商品 | 一级 | 二级 | 映射说明 |
| --- | --- | --- | --- |
| RoboArm M2 协作机械臂 | 配套组件 | 机械臂 | 协作机械臂按所有者定义属**部件类**（2-2d-4 修正：原先错挂在「通用人形 · 工业生产」，是评审判据示例给错，见第八次复核 §三） |
| Vision Core 视觉套件 | 配套组件 | 传感器 | 视觉采集归传感器 |
| Drive X2 运动控制器 | 配套组件 | 控制器 | 控制核心 |
| Sense Lite 触觉模组 | 配套组件 | 传感器 | 触觉模组同归传感器 |
| ROS2 开发套件 | 配套组件 | 控制器 | 开发/控制套件暂归控制器，不单开只有 1 件的空档 |
| Grip Mini 末端夹具 | 配套组件 | 机械手/夹爪 | 夹爪/抓取端 |
| Humanoid H1 人形整机 | 通用人形 | origin | **演示数据**；所有者批准，仅用于展示分类体系 |
| Quadruped Q4 四足机械狗 | 机械生命 | 四足机械狗 | **演示数据**；所有者批准，仅用于展示分类体系 |
| AeroScout D1 无人机 | 灵动机甲 | 无人机 | **演示数据**；所有者批准，仅用于展示分类体系 |

- **演示商品口径（2-2d-5 方案 A）**：商城共 9 件商品（6 件真实种子数据 + 3 件**演示数据**）；三件演示商品均在卡片上显示「演示数据」，价格写“（演示）”、库存写“库存占位”，不代表真实在售库存。这是所有者批准的演示数据，仅用于展示分类体系。
- **与旧“不伪造商品”口径的差别**：旧口径只允许保留已有种子商品，不为填分类新增商品；本批按所有者批准的方案 A 明确新增 3 条展示用演示记录，并通过“演示数据”标识与占位价格/库存和真实商品区分。四个一级类现在分别为：通用人形 1、机械生命 1、配套组件 6、灵动机甲 1；「全部」共 9 件。
- **两级「全部」用两条不同通道**：一级「全部」是实心深色胶囊（`--color-brand-dark` 底、白字、999px 圆角，沿用 2-2d-1 已验收的 `.tab--all`）；二级「全部」是浅牌面小方片（`--color-surface` 底、深字、8px 圆角 + 描边，`.subtab--all`）。实测两级「全部」在激活与非激活两态下 `background-color` 都与同级普通项不同，且一级与二级的 `background-color`、圆角都互不相同。
- **分页与排序保留、不加搜索**：分页 1 / 2 / →（`→` `disabled`），排序为推荐优先 / 最新上架 / 价格从低到高。
- **P3 清理**：删除已无引用的 `components/PageHeader.vue`（批次 2 首页改写后全仓 0 引用）；`App.vue` 里 `.prototype-badge` 的两条死 CSS（独立规则 1 条 + 媒体查询中的隐藏项）一并删除。

## 2-2d 批次 4：AI 页全屏化 + 两条映射/布局修正

### AI 页（2-2d-5 豆包式全窗口聊天）

- **布局**：`/ai` 是全站唯一的沉浸式例外，不渲染常规 `.global-header`、`.site-footer` 或右下悬浮球；仅保留 ≤56px 的品牌/返回首页顶栏，页面总高锁定在视口内。
- **常驻侧栏**：桌面端 260px 默认展开，包含「新对话」、会话列表和底部说明；收起使用相对自身宽度的 `translateX(-100%)`，并配合 `aria-hidden` / `inert`；<900px 改为浮层抽屉。
- **对话面板与输入**：面板取消 840px 上限，桌面端为可用区 `calc(100% - 32px)`（两侧各 16px），窄屏为 `calc(100% - 28px)`；消息文本、示例问题 chip、输入框和底部小字统一放进最大 1040px 的居中内层，消息区独立滚动，输入区固定在视口底部，离线原型移至顶栏角落小字。
- **2-2d-7 内层与输入区修订**：内层改为 `min(1240px, 100%)`，1440 下随面板宽度、1920/2560 下封顶 1240px；`.ai-chat` 去掉左右边框。输入区使用 `--radius-composer` 柔和卡片、surface-alt 填充、token 阴影与 focus-within 品牌反馈，示例问题保持胶囊 chip；发送/停止按钮同卡片右下角，停止态仍为 `■`。
- **会话控件**：顶栏只保留品牌、返回首页和离线原型；展开态在侧栏「CONVERSATIONS / 我的会话」右侧用「←」收起，收起后由对话区左上角「☰」恢复，两个控件互斥。顶部和对话头部均不再提供「重新生成」或文字版「停止生成」按钮；生成中底部主按钮变为「■」停止符，空闲时恢复发送并沿用草稿为空 disabled。
- **资料引用**：`ai-demo-video` 槽位与来源卡片移进对话流，作为回答之后的 `.ai-inline-reference` 内联卡片；不再有第三栏（`.ai-workspace` / `.ai-sessions` / `.ai-reference` 三个旧类名已全仓 0 引用）。
- **高度约束**：`.ai-page` 锁定为视口高度，消息区独立 `overflow-y: auto`，输入区在消息区外固定于底部——长对话只滚消息，页面本身不滚。
- **验收口径**：报告记录 1440 / 1920 / 2560 / 650 四档面板吃满（展开/收起）、内层 1040px、控件收起/展开可逆、生成中「■」点击停止、输入区 bottom、消息滚动前后位置，以及全窗口无导航/页脚/悬浮球的例外结果；旧的 720–860px 对话列上限作废。

### 两条修正

1. **商城映射（评审判据示例给错的连坐）**：`RoboArm M2 协作机械臂` 由 `通用人形 · 工业生产` 移到 **`配套组件 · 机械臂`**；伴随 6 件种子商品全部落在 `配套组件`，`通用人形` 变空，空态正文改成不依赖具体类目的写法（见上批小节）；README 映射表同步。
2. **全站版心回归（本批暴露的既有缺陷）**：`.page-frame` 在批次 2 改成弹性项后，被自身的 `margin: 0 auto` 拿走横向伸缩，退化成 fit-content——内容窄的页面（AI 页）版心只有 637px。补 `.page-frame { width: 100% }` 恢复 1440 版心；其余页面此前恰好内容够宽，所以直到这页才暴露。
