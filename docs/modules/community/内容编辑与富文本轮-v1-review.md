# 内容编辑与富文本轮 v1 Review 记录

## 一、完整文件清单

本轮无 Flyway 迁移、无删除文件；未修改 `SecurityConfig`、admin 与 `prototypes/v1`，未新增错误码。以下逐项列出本轮新增/修改文件；标注“仅文档”的文件不包含运行时代码变更。

### 迁移

- 无迁移文件：本轮复用既有 `post.text`、`article.content` 字段，不改变数据库 schema。

### domain

- 无 domain 文件变更：继续复用既有 `PostType`、`ArticleCategory` 等枚举。

### application

- `app/backend/src/main/java/com/jiyu/community/application/CommunityService.java`：新增动态/文章编辑用例；复用创建时的动态媒体互斥校验；通过本人条件更新后重读详情，保留作者、创建时间、点赞/收藏计数。

### infrastructure

- `app/backend/src/main/java/com/jiyu/community/infrastructure/persistence/PostMapper.java`：新增按 `id + user_id` 条件更新动态的 SQL，仅更新 type/text/images/video/updated_at/version。
- `app/backend/src/main/java/com/jiyu/community/infrastructure/persistence/ArticleMapper.java`：新增按 `id + user_id` 条件更新文章的 SQL，仅更新 category/title/summary/cover/content/updated_at/version。

### web

- `app/backend/src/main/java/com/jiyu/community/web/CommunityController.java`：新增 `PUT /api/posts/{id}` 与 `PUT /api/articles/{id}`，沿用 Bearer 鉴权、请求 DTO 和统一响应。
- `app/backend/src/main/java/com/jiyu/community/web/CommunityDtos.java`：为文章 content 增加 `@Size(max = 20000, message = "正文过长")`；创建与编辑复用同一请求类型。

### 测试

- `app/backend/src/test/java/com/jiyu/community/CommunityIntegrationTest.java`：新增编辑集成测试，覆盖本人动态/文章编辑、他人编辑 `CONTENT_NOT_FOUND`、未登录 PUT 401、文章正文超长 400，以及编辑后点赞/收藏计数和作者/创建时间保持不变。

### shared / api-client

- `app/frontend/packages/api-client/src/index.ts`：新增 `updatePost(id, payload)`、`updateArticle(id, payload)`，请求体复用既有创建类型；未修改 shared 类型。
- `app/frontend/apps/web/package.json`：新增允许范围内的 `md-editor-v3@^6.5.6`、`markdown-it@^15.0.1`、`dompurify@^3.4.15` 和必要的 `@types/markdown-it@^14.2.0`。
- `app/frontend/pnpm-lock.yaml`：锁定上述依赖及其传递依赖；本轮未新增其它直接依赖。

### 页面组件

- `app/frontend/apps/web/src/router/index.ts`：新增鉴权路由 `/posts/:id/edit`、`/articles/:id/edit`。
- `app/frontend/apps/web/src/views/community/CommunityPublishView.vue`：支持发布/编辑双模式，编辑时读取详情并按 `isOwner` 预填，保存走 PUT。
- `app/frontend/apps/web/src/views/forum/ArticlePublishView.vue`：支持发布/编辑双模式；动态懒加载 `MdEditor`，支持中文工具栏、预览、代码块/表格、图片 URL 回调和 20000 字前端限制。
- `app/frontend/apps/web/src/views/community/CommunityHomeView.vue`：本人动态卡增加编辑入口。
- `app/frontend/apps/web/src/views/community/PostDetailView.vue`：本人动态详情增加编辑入口；动态正文仍使用纯文本渲染。
- `app/frontend/apps/web/src/views/forum/ForumView.vue`：本人文章卡增加编辑入口。
- `app/frontend/apps/web/src/views/forum/ArticleDetailView.vue`：本人文章详情增加编辑入口；只使用消毒后的 Markdown HTML 渲染。
- `app/frontend/apps/web/src/utils/markdown.ts`：新增 `markdown-it({ html: false, linkify: true, breaks: true })` → `DOMPurify.sanitize` 统一渲染管道，并说明 XSS 双重防线与历史纯文本换行兼容。

### 文档与索引

- `docs/modules/community/内容编辑与富文本轮-v1.md`：回填本轮验收结果，仅文档。
- `docs/modules/community/内容编辑与富文本轮-v1-review.md`：本 Review 记录，仅文档。
- `docs/README.md`：补充本轮 community 任务书/Review 文件清单与最新指针，仅文档。

工作区另有既存未跟踪文件 `docs/design/SpringSecurity认知参考-v1.md`，以及既存修改 `docs/rules/代码质量规范-v1.md`；两者均未被本轮修改，也不纳入本轮文件清单。`app/frontend/PRODUCT.md` 未恢复，遵守仓库杂散文件规则。

## 二、推荐阅读顺序

1. 迁移：确认“无迁移”及复用 `post.text`/`article.content` 的边界，核对本轮没有隐式 schema 变更。
2. domain：确认“无 domain 改动”，继续使用既有枚举值，避免前后端分类/类型契约漂移。
3. `CommunityDtos.java`：先看请求体与同源校验，重点核对动态媒体互斥、文章字段上限及 content ≤20000。
4. `CommunityService.java`：看创建/编辑两条路径，重点核对本人条件更新、更新后重读、计数/作者/createdAt 不变和 `CONTENT_NOT_FOUND` 防枚举。
5. `PostMapper.java`、`ArticleMapper.java`：看实际 UPDATE 列清单与 `id + user_id` 条件，核对没有误更新计数、作者、创建时间。
6. `CommunityController.java`：看 PUT 路径、鉴权注入、`@Valid` 绑定与响应类型，确认没有改放行清单。
7. `CommunityIntegrationTest.java`：看本人编辑、越权、未登录、超长正文及计数/作者/时间不变量的真实 MockMvc 证据。
8. `shared`：本轮无类型改动；确认编辑体与创建体有意复用既有 `PostCreateRequest`、`ArticleCreateRequest`。
9. `api-client/src/index.ts`：核对 `updatePost`/`updateArticle` 使用 PUT、路径参数和响应类型。
10. `utils/markdown.ts`：核对 `html:false`、`linkify:true`、`breaks:true`、DOMPurify 顺序及唯一 HTML 输出边界。
11. `router/index.ts`：核对两个编辑路由均 `requiresAuth`，以及详情路由仍保持原有公开访问。
12. `ArticlePublishView.vue`：看编辑器动态 import、中文语言、预览、代码/表格工具和图片 URL callback；核对保存 busy 与 content 长度限制。
13. `CommunityPublishView.vue`：看动态双模式预填与保存，确认动态仍是 textarea/纯文本，没有走 Markdown 渲染。
14. `CommunityHomeView.vue`、`PostDetailView.vue`、`ForumView.vue`、`ArticleDetailView.vue`：最后核对编辑入口只由 `isOwner` 显示、详情 Markdown 只使用 `renderMarkdown` 输出，以及非本人直达编辑页的二次防线。

## 三、与任务书/上一轮的差异、兼容影响与已知留白

- 相比上一轮技术社区基础闭环，本轮新增用户本人编辑动态/文章、文章 Markdown 源码编辑与安全渲染；评论、点赞、收藏、作者、创建时间和既有列表/详情接口字段保持兼容。
- 后端新增两个 PUT 接口，均默认鉴权；未改 `SecurityConfig`，因此 `/api/posts/**`、`/api/articles/**` 的写请求不会进入公开 GET 放行规则。
- 动态仍按纯文本 `pre-wrap` 展示；只有文章详情使用 `v-html`，且唯一输出来自 `DOMPurify.sanitize(markdownIt.render(...))`。没有未消毒 `v-html`。
- Markdown 正文以源码继续存储在既有 `article.content`；`html:false` 禁止原始 HTML，DOMPurify 作为二次兜底，`breaks:true` 兼容历史纯文本文章的换行。
- 图片仍只记录 URL，不实现真实上传；编辑器图片按钮通过浏览器输入 URL 后生成 Markdown 图片语法。未新增语法高亮库，代码块使用编辑器/页面浅色背景和等宽字体。
- 未实现可选的离开未保存改动确认；本轮保存 busy 防连点、前后端权限双兜底已实现。
- 本轮依赖直接新增：`md-editor-v3 6.5.6`、`markdown-it 15.0.1`、`dompurify 3.4.15`、`@types/markdown-it 14.2.0`；`dompurify` 自带类型，未保留不必要的 `@types/dompurify`。
- 本次构建产物实际统计为 121 个 asset、约 3.60 MB 未压缩；主入口约 1,244.05 KB、gzip 421.66 KB，编辑器组件通过动态 `import()` 拆分。未保留上一版产物基线，因此不能声称精确增量；构建仅出现既有 chunk 大小提示。

## 四、自动化验证与手动步骤

### 自动化验证

- `mvn -q spotless:apply`：通过。
- `mvn -q verify`：通过；共 25 个测试，分布为 Auth 5、Cart 2、GlobalExceptionHandler 3、Community 4、Interaction 3、AdminOrder 3、Order 5、Product 1、UserMapper 2；0 failures、0 errors、0 skipped。测试上下文 Flyway 校验既有 12 个迁移，未产生新迁移。
- `pnpm --filter @jiyu/web typecheck`：通过。
- `pnpm --filter @jiyu/web build`：通过；`vue-tsc -b` 与 Vite 构建均通过，只有 chunk 大小提示；编辑器组件由 `defineAsyncComponent(() => import("md-editor-v3"))` 懒加载。
- 依赖核对：直接依赖仅为任务书允许的 `md-editor-v3`、`markdown-it`、`dompurify` 及必要类型包；未增加其它直接依赖。

### 手动步骤（未执行，待评审）

以下浏览器步骤本轮未由执行环境实际点击，不能视为已验收：

1. 登录后进入 `/forum/publish`，写含代码块、表格和图片 URL 的文章；确认编辑器预览、保存成功，详情的代码块/图片/段落换行正常。
2. 打开本人文章详情，点击编辑；确认分类、标题、摘要、封面、Markdown 源码预填，修改保存后详情更新，点赞/收藏计数不变。
3. 打开本人动态卡片/详情，确认编辑入口、type/text/images/videoUrl 预填和保存后详情更新；确认动态仍按纯文本显示。
4. 使用他人账号确认列表/详情不显示编辑入口；直接访问 `/articles/{他人id}/edit` 与 `/posts/{他人id}/edit`，确认提示后跳回详情；直接调用 PUT 应得到 `CONTENT_NOT_FOUND`。
5. 在文章正文输入 `<img src=x onerror=alert(1)>` 与 `[x](javascript:alert(1))`，打开详情确认无弹窗；原始 HTML 不执行，危险链接不生成可执行链接。
6. 打开本轮前创建的历史纯文本文章，确认单换行仍可读；未登录访问编辑路由确认被导航到登录页。

## 五、偏差与已知留白

- 未执行浏览器手测、XSS 实际探针和历史数据页面点击，因此这些验收项仍需评审环境确认；自动化只验证后端接口与前端可构建性。
- 未实现任务书标注为可选的 `onBeforeRouteLeave` 未保存确认；如后续评审要求，再单独补充，不扩大本轮范围。
- 构建体积只记录当前产物快照，没有上一轮同环境基线，不能据此给出精确增量；Vite 已将编辑器运行时代码拆为异步 chunk。
- 本轮无迁移，所以不存在“两库 schema 版本变化”；两库继续保持此前 V12 版本，未执行任何数据库写变更。

本记录只陈述实现、验证和留白事实；不写评审通过结论，完成后停下等待评审。
