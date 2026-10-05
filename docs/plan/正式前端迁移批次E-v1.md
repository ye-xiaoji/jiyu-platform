# 正式前端迁移批次 E v1

## 范围与结论边界

本轮迁移正式用户端动态广场、动态发布/编辑、动态详情与评论、技术论坛、文章发布/编辑和文章详情视觉，保留正式 API、Markdown 消毒、媒体上传、评论互动、求助状态与权限边界。

本轮不修改 API client 函数签名、shared 类型、auth/AI store 业务语义、router guard、`app/backend`、个人中心或管理端。只新增/修改内容页视觉、评论分页、媒体展示过滤和 Markdown 图片过滤。

带真实值的发布/编辑页面检查使用 CDP 隔离读响应；这仅用于前端结构和权限状态验证，不视为真实发布、编辑、上传或评论成功。

## 完整文件清单

| 文件 | 变更 |
|---|---|
| `app/frontend/apps/web/src/views/community/CommunityHomeView.vue` | 迁移动态标题、排序、卡片矩阵、媒体矩阵、真实评论数和状态视觉 |
| `app/frontend/apps/web/src/views/community/CommunityPublishView.vue` | 迁移发布/编辑表单、媒体预览、权限和可见性说明 |
| `app/frontend/apps/web/src/views/community/PostDetailView.vue` | 迁移动态详情、媒体 fallback、互动和评论层级 |
| `app/frontend/apps/web/src/components/CommunityComments.vue` | 增加评论错误态、分页和加载更多 |
| `app/frontend/apps/web/src/views/forum/ForumView.vue` | 迁移领域筛选、本页搜索、封面 fallback、分页和空态 |
| `app/frontend/apps/web/src/views/forum/ArticlePublishView.vue` | 保留 Vditor、封面上传和表单，增加同源封面预览过滤 |
| `app/frontend/apps/web/src/views/forum/ArticleDetailView.vue` | 迁移文章正文、来源栏、封面 fallback 和安全 Markdown 渲染 |
| `app/frontend/apps/web/src/utils/markdown.ts` | Markdown 图片经过统一媒体白名单后再输出 |
| `docs/plan/正式前端迁移批次E-v1.md` | 本批次交付文档 |
| `docs/README.md` | plan 分区入口 |

## 推荐阅读顺序

1. `app/frontend/apps/web/src/utils/media.ts`：确认唯一媒体白名单。
2. `app/frontend/apps/web/src/utils/markdown.ts`：确认 Markdown 图片只输出同源安全 URL。
3. `app/frontend/apps/web/src/views/community/CommunityHomeView.vue`：核对动态列表、媒体矩阵和真实评论数量。
4. `app/frontend/apps/web/src/views/community/CommunityPublishView.vue`：核对发布/编辑和上传约束。
5. `app/frontend/apps/web/src/views/community/PostDetailView.vue`：核对详情、互动和评论区域。
6. `app/frontend/apps/web/src/components/CommunityComments.vue`：核对评论分页、错误和权限动作。
7. `app/frontend/apps/web/src/views/forum/ForumView.vue`：核对领域筛选、当前页搜索、封面 fallback 和分页。
8. `app/frontend/apps/web/src/views/forum/ArticlePublishView.vue`：核对 Vditor、封面上传和发布状态。
9. `app/frontend/apps/web/src/views/forum/ArticleDetailView.vue`：核对来源栏、Markdown 正文和评论区。

## 动态 API 与交互映射

| 项目 | 正式来源/行为 | 边界 |
|---|---|---|
| 动态列表 | `listPosts(page, 12, sort)` | 不复制原型静态动态 |
| 排序 | `latest`、`hot`、`recommended` | 排序变化重新请求正式 API |
| 卡片媒体 | `images`、`videoUrl` | 使用 `safeMediaUrl`；失败显示 CSS fallback |
| 媒体矩阵 | 1 / 2 / 3-9 图按索引稳定布局 | 最多展示 9 张，不使用重复图片填满 |
| 作者/时间/互动 | `author`、`createdAt`、`likeCount`、`favoriteCount`、`isLiked`、`isFavorited` | 全部来自服务端 |
| 评论数量 | `listComments("POST", id, 1, 1)` 的 `total` | 新增真实评论数量补取；失败显示 `—`，不伪造数字 |
| 求助状态 | `type`、`helpStatus` | 列表显示；作者可通过 `updatePostHelpStatus` 切换 |
| 编辑/删除 | `isOwner` + `deletePost` | 只有作者显示操作 |
| 详情跳转 | `/posts/:id` | 保留正式详情入口 |

## 动态发布/编辑 API 与交互映射

| 项目 | 正式来源/行为 | 边界 |
|---|---|---|
| 读取编辑态 | `getPost(id)` | 非作者跳回详情 |
| 新建 | `createPost(payload)` | 类型、正文、图片或视频 |
| 更新 | `updatePost(id, payload)` | `/posts/:id/edit` 复用同页 |
| 图片上传 | `uploadMedia(file)` | 最多 9 张；与视频二选一 |
| 视频上传 | `uploadMedia(file)` | 最多 1 个；与图片互斥 |
| 预览 | 返回 URL + `safeMediaUrl` | 不上传成功不添加本地假 ID；失效 URL 显示 fallback |
| 取消/保存 | 路由返回或正式保存 | 无权限时不静默绕过 |

## 动态详情、文章、评论 API 与交互映射

| 项目 | 正式来源/行为 | 边界 |
|---|---|---|
| 动态详情 | `getPost(id)` | 作者、时间、正文、媒体来自服务端 |
| 动态互动 | `toggleLike`、`toggleFavorite` | 通过 `ToggleActions` 调用正式 API |
| 动态删除 | `deletePost(id)` | 仅作者入口 |
| 求助状态 | `updatePostHelpStatus(id, status)` | 仅作者可切换 |
| 文章列表 | `listArticles(page, 12, category)` | 不复制原型静态文章 |
| 文章搜索 | 当前页标题、摘要、分类本地过滤 | API client 没有 keyword 参数，明确显示“仅作用于本页已加载文章” |
| 文章分页 | `el-pagination` + `listArticles(page)` | 页码变化重新请求 |
| 文章详情 | `getArticle(id)` | 标题、作者、cover、正文来自服务端 |
| 文章删除/编辑 | `deleteArticle`、`isOwner` | 只有作者显示操作 |
| 文章发布/编辑 | `getArticle`、`createArticle`、`updateArticle`、`uploadMedia` | 继续使用 Vditor，不引入新编辑器 |
| 评论 | `listComments`、`createComment`、`deleteComment` | 分页加载、错误态、作者删除权限 |
| 回复 | `parentId` | 保留顶层评论和回复展示 |

## Markdown 与上传安全边界

- `renderMarkdown` 继续先关闭 Markdown 原生 HTML，再通过 DOMPurify 消毒，最后输出。
- Markdown 图片规则新增 `safeMediaUrl` 过滤：同源 `/media/`、`/api/media/`、data/blob 图片可以输出，外部图片不进入 DOM。
- 社区图片、动态视频、文章封面、发布预览全部使用同一 `utils/media.ts` 白名单。
- `uploadMedia` 返回的 URL 才写入图片/视频状态；上传失败不生成媒体 ID 或伪成功预览。
- 发布页保留上传类型、数量、图片/视频互斥和后端错误反馈。
- Vditor 仍使用正式本地资源，不新增依赖、外部字体或 CDN。

## 行为差异与兼容影响

- 动态列表从单列普通卡片增强为响应式卡片矩阵，单图/双图/多图采用不同网格。
- 动态卡片显示真实评论总数；评论总数通过正式评论接口补取。
- 评论组件增加加载更多和错误态；发布/删除后重置评论列表。
- 论坛增加当前页搜索提示和分页，分类仍由正式 API 参数控制。
- 文章详情增加来源信息栏；正文仍通过 `renderMarkdown` 安全渲染。
- 发布/编辑页保留原有校验、编辑器回退、取消、保存和权限处理。
- 未修改 API client、shared、store、router guard 或后端。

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
mvn -q "-Dtest=CommunityIntegrationTest,InteractionIntegrationTest,MediaIntegrationTest" test
```

结果：通过，退出码 0。Flyway 22 个迁移校验通过；日志中的 PostgreSQL 版本提示和 Mockito/JDK agent 提示不影响结果。

## 浏览器验证结果

环境：Chrome Headless `154.0.8037.97`，Vite `5173`，正式后端 `8084`。

### 公开页面三档视口

| 路由 | 1440 | 1024 | 390 | 破图 | 外部图片 | 横向溢出 |
|---|---:|---:|---:|---:|---:|---:|
| `/community` | 正常 | 正常 | 正常 | 0 | 0 | 0 |
| `/forum` | 正常 | 正常 | 正常 | 0 | 0 | 0 |
| `/posts/7` | 9 图矩阵 | 9 图矩阵 | 9 图矩阵 | 0 | 0 | 0 |
| `/posts/1` | 外部图被过滤 | 外部图被过滤 | 外部图被过滤 | 0 | 0 | 0 |
| `/articles/6` | 正常 | 正常 | 正常 | 0 | 0 | 0 |

### 已实测交互

- `/community`：6 张真实动态卡、1 个求助状态、2 个图片矩阵；最新/热门/推荐排序入口可用；卡片可进入详情。
- `/posts/7`：9 张动态图片形成网格，评论区和互动区可见。
- `/posts/1`：外部图片被同源白名单过滤，无外部请求、无破图。
- `/forum`：真实 5 篇文章、领域筛选、本页搜索说明和文章详情入口正常。
- 分类 `HARDWARE` 最终稳定显示 4 篇文章，服务端分类参数生效。
- 搜索“1121”只显示当前页匹配文章。
- `/articles/6`：Markdown 正文、来源信息栏和评论区正常。
- 安全渲染隔离测试：外部 Markdown 图片未进入 DOM，local `/media/` 图片可以渲染，`<script>` 未成为可执行节点。
- 发布/编辑路由未登录均跳转 `/login`。
- 隔离鉴权编辑页：动态编辑态、文章编辑态、封面 fallback、编辑器区域和发布检查区域正常。
- 隔离上传失败：上传接口返回失败后显示错误，未生成媒体 chip 或伪造媒体 ID。
- 所有三档视口横向溢出均为 0。

## 未执行项与限制

- 未使用真实 USER 会话完成动态/文章发布、编辑成功的业务落库，也未执行真实媒体上传成功、真实评论发布和删除；当前没有可用凭据。
- 发布/编辑态浏览器检查使用 CDP 隔离读响应，不代表真实后端数据已写入。
- 论坛搜索是当前页本地搜索，因为当前 API client 不提供 keyword 参数；页面已明确提示。
- 评论分页通过 API 参数实现，但当前已有数据不足以触发多页加载更多；加载更多分支未在真实数据下执行。
- 未执行移动真机、Safari、Firefox、触控和辅助技术测试。
- 未执行真实 Vditor 失败网络场景，但现有模块加载失败/纯文本回退逻辑未被修改。

## 未修改 API/store/后端确认

- `app/frontend/packages/api-client/src/index.ts` 未修改。
- `app/frontend/packages/shared/src/index.ts` 未修改。
- `app/frontend/apps/web/src/stores/auth.ts`、AI store 和管理端未修改。
- router guard 未修改。
- `app/backend` 业务代码未修改。
- 未新增依赖或锁文件。

## 返修记录

### 评论加载更多错误态

`CommunityComments.vue` 为“加载更多”单独增加可见错误状态：

- 首次加载失败继续使用现有整块错误态和重新加载。
- `loadComments(false)` 失败时保留已有评论，不再清空评论列表。
- 在“加载更多评论”位置显示服务端错误文案和“重试加载”按钮。
- 重试继续请求当前页码的下一页，不重置已有评论。
- 重试成功后清空加载更多错误并追加新评论。
- 评论总数、分页、发布和删除逻辑未修改。

### CommunityPublishView 死 CSS 清理

删除模板无引用的：

```css
.error
```

保留上传、媒体预览、表单、按钮、发布边界和状态样式。复搜 `error` 后，CommunityPublishView 不再包含该无引用 CSS 选择器。

### 复验命令与结果

在 `app/frontend` 执行：

| 命令 | 结果 |
|---|---|
| `pnpm --filter @jiyu/web typecheck` | 通过 |
| `pnpm --filter @jiyu/web build` | 通过 |
| `pnpm --filter @jiyu/admin typecheck` | 通过（E 轮已复跑） |
| `pnpm --filter @jiyu/admin build` | 通过（E 轮已复跑） |

浏览器复验：

- `/posts/7` 首次评论加载正常。
- 隔离让第 2 页评论请求失败：已有 20 条评论保留，显示“第二页评论加载失败”和“重试加载”。
- 点击“重试加载”：评论追加为 21 条，错误提示清除。
- `1400`、`1024`、`390px`：评论页和 CommunityPublishView 横向溢出为 0。
- CommunityPublishView 编辑器、上传控件和发布表单不回归。
