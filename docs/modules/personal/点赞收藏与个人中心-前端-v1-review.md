# 点赞/收藏与个人中心（前端）v1 Review 记录

> 本文只记录本轮前端变更、契约、验证与留白；不写“评审通过/返修”结论，结论由评审给出。

## 一、完整文件清单

以下按迁移 → domain → application → infrastructure → web → 测试 → 前端 shared/api-client → 页面组件的依赖顺序列出本轮文件。本轮没有数据库、后端、admin 或 `prototypes/v1` 变更。

### 1. 迁移（Flyway）

- 无文件变更；后端 V12 契约沿用上一轮实现。

### 2. domain

- 无文件变更；本轮枚举来自 `@jiyu/shared` 的前端类型扩展。

### 3. application

- 无文件变更；页面通过 api-client 调用既有后端接口。

### 4. infrastructure

- 无文件变更；未修改后端、数据库或管理端。

### 5. web

- 无文件变更；后端路由与鉴权策略保持不动。

### 6. 测试

- 无新增自动化测试文件；本轮以用户端 typecheck/build 及任务书要求的浏览器手测清单为验收入口。

### 7. 前端 shared/api-client

- `app/frontend/packages/shared/src/index.ts`：新增点赞/收藏目标与响应类型、个人资料/改密/收藏/统计类型，并向商品、动态、文章视图补充计数与 `isX` 字段。
- `app/frontend/packages/api-client/src/index.ts`：新增 `toggleLike`、`toggleFavorite`、`getMyProfile`、`updateMyProfile`、`changePassword`、`getMyPosts`、`getMyArticles`、`getMyFavorites`、`getMyStats`。

### 8. 页面/组件

- `app/frontend/apps/web/src/components/ToggleActions.vue`：新增通用点赞/收藏操作组件；未登录引导到带当前完整路径的登录页，登录后以服务端响应更新状态和计数，busy 期间禁用并提供 `aria-pressed`。
- `app/frontend/apps/web/src/components/ProductCard.vue`：商品卡右上角挂收藏按钮，使用 `@click.stop.prevent` 避免触发整卡 RouterLink。
- `app/frontend/apps/web/src/components/SiteHeader.vue`：登录用户增加“我的”入口。
- `app/frontend/apps/web/src/router/index.ts`：新增鉴权路由 `/me`。
- `app/frontend/apps/web/src/views/product/ProductDetailView.vue`：商品详情挂收藏操作。
- `app/frontend/apps/web/src/views/community/CommunityHomeView.vue`：动态卡挂点赞/收藏操作，保留原卡片跳转与删除行为。
- `app/frontend/apps/web/src/views/community/PostDetailView.vue`：动态详情挂点赞/收藏操作。
- `app/frontend/apps/web/src/views/forum/ForumView.vue`：文章卡挂点赞/收藏操作，保留整卡跳转。
- `app/frontend/apps/web/src/views/forum/ArticleDetailView.vue`：文章详情挂点赞/收藏操作。
- `app/frontend/apps/web/src/views/me/MeView.vue`：新增个人中心，包含资料编辑、改密清会话重登、我的动态/文章/三类收藏、收藏取消移除、统计及 initial/refreshing/序号守卫加载态。

### 9. 前端工具上下文（仅设计上下文）

- `app/frontend/PRODUCT.md`：依据仓库既有产品需求与 UI 规范新增的前端产品上下文；仅用于保持界面 register、可访问性与交互原则一致。
- `app/frontend/.impeccable/live/config.json`：本地界面检查工具配置，未进入 Git 变更清单（被工作区忽略）。

### 10. 交付文档与索引（仅文档）

- `docs/README.md`：更新个人中心模块的任务书、Review 文档索引与最新阅读入口。
- `docs/modules/personal/点赞收藏与个人中心-前端-v1.md`：补写本轮前端验收结果、自动化验证结果、手测待执行状态与停下等评审说明。
- `docs/modules/personal/点赞收藏与个人中心-前端-v1-review.md`：本文件，按五段式记录文件清单、阅读顺序、差异、验证、手测与留白。

另有原先已存在的未跟踪文件 `docs/design/SpringSecurity认知参考-v1.md`，本轮未修改、未纳入交付。

## 二、推荐阅读顺序

### 1. 前端 shared/api-client

1. `packages/shared/src/index.ts`：核对后端字段名、枚举目标范围、nullable 资料字段，以及既有视图只追加字段的兼容性。
2. `packages/api-client/src/index.ts`：核对所有新请求走既有 `http`、自动带 token、401 刷新和业务错误 message 传播；重点检查 toggle 请求体与 `/api/me/*` 分页参数。

### 2. 可复用组件

3. `ToggleActions.vue`：核对未登录 redirect、服务端响应回写、单一 busy 锁、失败不改初值、`aria-pressed` 和计数为 0 时的展示规则。
4. `ProductCard.vue`：核对 RouterLink 内嵌按钮的 `@click.stop.prevent`，以及商品只显示收藏、不误调用点赞。

### 3. 现有页面挂载点

5. `ProductDetailView.vue`：核对商品详情收藏初值来自 DTO，交互不触发额外详情刷新。
6. `CommunityHomeView.vue`、`PostDetailView.vue`：核对动态列表卡/详情的 POST 类型、计数和原有卡片/删除/评论链路。
7. `ForumView.vue`、`ArticleDetailView.vue`：核对文章列表卡/详情的 ARTICLE 类型和整卡跳转不被按钮拦截。
8. `SiteHeader.vue`、`router/index.ts`：核对仅登录用户显示“我的”，`/me` 默认鉴权，其他主导航行为不变。

### 4. 个人中心

9. `MeView.vue`：按资料与统计 → tabs → 内容请求的顺序阅读；核对个人数据均由 `/api/me/*` 返回、列表刷新保留旧数据、请求序号只渲染最后响应、密码成功后清会话跳登录、收藏取消使用实际目标类型并即时移除。

### 5. 任务与工具上下文

10. `点赞收藏与个人中心-前端-v1.md`：对照第五节手测流程和不做项。
11. `PRODUCT.md` 与既有 `packages/theme/tokens.css`：核对页面沿用浅色、专业、科技、开放的 token 和可访问性原则；不把工具配置当作业务代码。

## 三、与任务书/上一轮的行为差异与兼容影响

- 本轮只改 `app/frontend` 与 personal 前端交付文档/索引；后端、数据库、admin、`prototypes/v1` 均未改。
- shared 类型仅新增字段和类型；商品、动态、文章原有字段保持不变，页面按后端已返回的计数和 `isLiked/isFavorited` 初始化。
- api-client 所有新函数复用现有 axios/http，未新增依赖；业务错误继续由既有 `ApiError` 携带后端 message 展示。
- 点赞/收藏不做乐观更新：请求成功后才采用服务端状态和计数；请求期间两个按钮共同禁用，避免连续点击造成重复请求。
- 匿名点击互动会提示登录并跳转 `/login?redirect=当前完整路径`；商品卡额外阻止 RouterLink 默认跳转，详情/社区卡沿用原有导航行为。
- `/me` 使用 `meta.requiresAuth`，未改 SecurityConfig；SiteHeader 只给已登录用户展示“我的”。
- 个人中心资料、密码、我的动态、文章、收藏和统计全部通过 `/api/me/*`；收藏使用商品/动态/文章三类切换，取消成功后前端立即移除当前行并同步减少本页统计。
- 密码修改成功后清理本地 Pinia/localStorage 会话并跳 `/login`，与后端未批量吊销 refresh token 的既定语义一致。
- 个人中心列表使用 `initialLoading`/`refreshing`、稳定最小高度和请求序号守卫；刷新期间保留当前列表，新响应到达后替换。

## 四、自动化验证

### 命令与结果

- `pnpm --filter @jiyu/web typecheck`：通过。
- `pnpm --filter @jiyu/web build`：通过，Vite 完成 production build；出现 bundle 超过 500 kB 的提示性 warning，未阻断构建。
- 本轮未运行 `mvn`，因为任务书要求后端零改动。

### 手动验证步骤与结果

本轮未执行浏览器手测，以下步骤待所有者/评审执行并记录实际响应：

1. 匿名浏览商品、动态、文章，点击点赞/收藏，确认提示登录并带当前路径回跳。
2. 登录后在商品卡/详情、动态卡/详情、文章卡/详情分别点赞和收藏，确认每次 Network 只有一个请求、busy 期间不能连点，计数以响应变化。
3. 进入 `/me`，编辑昵称、头像 URL、简介；验证非法 URL/超长输入提示；确认资料和统计展示。
4. 修改密码，确认成功提示、会话清理并回登录页；用旧密码登录应失败。
5. 在我的动态、文章、商品/动态/文章收藏三类 tab 中核对本人隔离、分页、空态、加载态、错误态，以及取消收藏即时移除。
6. 从个人中心进入商品、帖子、文章详情，核对返回目标和详情按钮高亮；刷新或切换 tab 后核对状态来自最新 DTO。

## 五、偏差与已知留白

- 浏览器手测尚未执行，因此登录回跳、连续快点 Network 请求数、真实视觉布局和移动端折叠行为仍待手工确认。
- 未新增前端自动化测试框架或测试依赖；本轮用 typecheck/build 覆盖编译与打包层面。
- `FavoriteItemView` 后端简化 DTO 不包含目标总收藏数，因此个人中心收藏行只展示已收藏状态并隐藏计数；取消操作仍按真实 `targetType` 请求。
- 个人中心资料更新成功后只更新本页 profile；登录快照没有强制广播到所有已挂载页面，符合任务书允许的“本页更新”策略。
- 未实现评论点赞、公开他人主页、头像文件上传、复杂收藏筛选、admin 端和其他任务书明确不做项。
- Vite 提示主 bundle 大于 500 kB；本轮未引入依赖，也未进行代码分割，列为后续性能优化项。
- `PRODUCT.md` 与本地界面工具配置是为本轮前端界面规范初始化的上下文文件，不属于业务接口或运行时依赖。
