# 技术社区基础轮 v1 Review 记录

## 一、完整文件清单

本轮只新增 Flyway V11；未修改 V1–V10，未修改 `admin` 与 `prototypes/v1`，未删除文件。以下按依赖顺序列出本轮新增/修改文件；其中标注“仅文档”的文件不包含运行时代码变更。

### 迁移（Flyway）

- `app/backend/src/main/resources/db/migration/V11__create_community_tables.sql`：新增 `post`、`article`、`comment` 三表及索引；含表级、列级中文 COMMENT，纯迁移变更。

### community domain

- `app/backend/src/main/java/com/jiyu/community/domain/PostType.java`：新增动态类型枚举及中文展示语义。
- `app/backend/src/main/java/com/jiyu/community/domain/ArticleCategory.java`：新增文章分类枚举及中文展示语义。
- `app/backend/src/main/java/com/jiyu/community/domain/CommentTargetType.java`：新增统一评论目标枚举。

### community application

- `app/backend/src/main/java/com/jiyu/community/application/CommunityService.java`：新增动态、文章、统一评论用例；含分页、本人标记、媒体互斥、一级回复校验和事务级联删除。
- `app/backend/src/main/java/com/jiyu/common/error/RequestValidationException.java`：新增通用请求结构校验异常，使父评论目标不符/多级回复按 HTTP 400 返回。

### community infrastructure

- `app/backend/src/main/java/com/jiyu/community/infrastructure/persistence/PostDO.java`：新增动态持久化对象。
- `app/backend/src/main/java/com/jiyu/community/infrastructure/persistence/PostMapper.java`：新增动态 Mapper；图片 JSON 字符串写入 JSONB 时显式 CAST。
- `app/backend/src/main/java/com/jiyu/community/infrastructure/persistence/ArticleDO.java`：新增文章持久化对象。
- `app/backend/src/main/java/com/jiyu/community/infrastructure/persistence/ArticleMapper.java`：新增文章 Mapper。
- `app/backend/src/main/java/com/jiyu/community/infrastructure/persistence/CommentDO.java`：新增统一评论持久化对象。
- `app/backend/src/main/java/com/jiyu/community/infrastructure/persistence/CommentMapper.java`：新增评论 Mapper 及按目标级联删除 SQL。

### community web 与公共契约

- `app/backend/src/main/java/com/jiyu/community/web/CommunityDtos.java`：新增请求、作者、动态、文章、评论 DTO 及参数校验。
- `app/backend/src/main/java/com/jiyu/community/web/CommunityController.java`：新增动态、文章、评论公开 GET 与登录写接口。
- `app/backend/src/main/java/com/jiyu/common/error/ErrorCode.java`：新增 `CONTENT_NOT_FOUND`，统一内容删除/不存在防枚举语义。
- `app/backend/src/main/java/com/jiyu/common/security/SecurityConfig.java`：追加动态、文章、评论 GET 放行，写操作仍要求认证。
- `app/backend/src/main/java/com/jiyu/common/web/GlobalExceptionHandler.java`：新增社区结构校验异常的 HTTP 400 统一响应处理。

### 测试

- `app/backend/src/test/java/com/jiyu/community/CommunityIntegrationTest.java`：新增 3 个集成测试，覆盖公开浏览、动态与文章发布、分类筛选、图片/视频互斥、一级回复/多级回复校验、本人删除、他人删除统一 `CONTENT_NOT_FOUND`、内容级联清理和匿名写操作 401。

### shared / api-client

- `app/frontend/packages/shared/src/index.ts`：新增社区枚举类型、中文文案映射、作者/动态/文章/评论视图和请求类型。
- `app/frontend/packages/api-client/src/index.ts`：新增动态、文章、评论列表/详情/发布/删除接口函数。

### 页面组件

- `app/frontend/apps/web/src/components/SiteHeader.vue`：将“技术社区”接为 `/community` 路由入口。
- `app/frontend/apps/web/src/components/CommunityComments.vue`：新增动态/文章复用评论区，支持评论、一级回复、本人删除和登录引导。
- `app/frontend/apps/web/src/router/index.ts`：新增六个用户端社区路由，其中两个发布页要求登录。
- `app/frontend/apps/web/src/views/community/CommunityHomeView.vue`：新增动态广场。
- `app/frontend/apps/web/src/views/community/CommunityPublishView.vue`：新增发动态页，支持类型、纯文本、图片 URL chips 和视频 URL 互斥。
- `app/frontend/apps/web/src/views/community/PostDetailView.vue`：新增动态详情及评论页。
- `app/frontend/apps/web/src/views/forum/ForumView.vue`：新增技术论坛及分类筛选。
- `app/frontend/apps/web/src/views/forum/ArticlePublishView.vue`：新增纯文本文章发布页。
- `app/frontend/apps/web/src/views/forum/ArticleDetailView.vue`：新增文章详情及评论页。

### 文档与索引

- `docs/modules/community/技术社区基础轮-v1.md`：本轮任务书和验收结果回填，仅文档。
- `docs/modules/community/技术社区基础轮-v1-review.md`：本 Review 记录，仅文档。
- `docs/README.md`：新增 community 文档分区、文件清单和最新指针，仅文档。

工作区另有既存未跟踪文件 `docs/design/SpringSecurity认知参考-v1.md`，本轮未修改、未纳入本轮文件清单。

## 二、推荐阅读顺序

1. `V11__create_community_tables.sql`：先核对三张表字段、索引和中文 COMMENT 是否覆盖状态、媒体 JSONB、评论目标与一级回复语义。
2. `PostType.java`、`ArticleCategory.java`、`CommentTargetType.java`：核对数据库保存枚举 name 与前端中文文案映射的一致性。
3. `PostDO.java`、`ArticleDO.java`、`CommentDO.java`：核对 BaseDO 审计/版本字段、驼峰映射以及 `post.images` 的 JSONB 字符串边界。
4. `CommunityService.java`：按创建动态/文章→公开分页详情→评论/回复→本人删除阅读；重点核对图片 0–9、视频互斥、父评论同目标且一级、事务级联和 `isOwner`。
5. `PostMapper.java`、`ArticleMapper.java`、`CommentMapper.java`：核对普通 CRUD 与 `images` 显式 JSONB CAST、按目标删除 SQL，确认数据库访问只在 infrastructure。
6. `CommunityDtos.java`、`CommunityController.java`：核对 10+ 个接口的 HTTP 方法、路径、参数绑定、匿名 principal 处理、登录写操作和响应包装。
7. `ErrorCode.java`、`RequestValidationException.java`、`SecurityConfig.java`、`GlobalExceptionHandler.java`：核对公开 GET 放行范围、写操作认证、`CONTENT_NOT_FOUND` 防枚举及社区结构校验的 400/业务错误 200 分界。
8. `CommunityIntegrationTest.java`：核对真实 MockMvc + `jiyu_test` 流程，特别是他人删除、内容级联、一级回复/多级回复和匿名权限。
9. `shared/src/index.ts`：核对后端枚举 name、作者字段、`isOwner` 和请求类型是否与页面消费一致。
10. `api-client/src/index.ts`：核对各 GET/POST/DELETE 路径、分页参数、分类参数及统一 axios token 注入。
11. `SiteHeader.vue`、`router/index.ts`：核对社区入口、六个路由和发布页登录保护。
12. `CommunityHomeView.vue`、`CommunityPublishView.vue`、`PostDetailView.vue`：核对动态广场、发布、详情评论及删除确认。
13. `ForumView.vue`、`ArticlePublishView.vue`、`ArticleDetailView.vue`：核对分类筛选、纯文本文章发布、详情评论及删除确认。
14. `CommunityComments.vue`：最后核对动态/文章两处复用、登录引导、一级回复平铺、本人删除入口和错误提示。

## 三、与任务书/上一轮的行为差异与兼容影响

- 相比上一轮管理后台订单管理，本轮仅新增 community 业务和 V11；用户端原有商城、购物车、订单行为保持不变，admin 端未改动。
- 新增公开浏览：`GET /api/posts/**`、`GET /api/articles/**`、`GET /api/comments/**`；写入和删除仍依赖 Bearer 认证，匿名写操作由安全链返回 401。
- 动态/文章详情和列表均返回作者信息与当前视角 `isOwner`；他人内容删除和不存在内容统一返回 `CONTENT_NOT_FOUND`，避免通过 ID 枚举内容。
- 评论目标不存在统一使用 `CONTENT_NOT_FOUND`，未新增 `COMMENT_TARGET_INVALID`；目标错配或多级回复属于请求结构错误，返回 HTTP 400 + `VALIDATION_ERROR`。
- 文章正文和动态正文按纯文本多行存取/展示；图片和视频只接受 URL，不引入上传、Markdown 或富文本依赖。
- 明确未实现：点赞、收藏、编辑、动态类型筛选/热门、求助解决状态、自定义标签、富文本、视频/文件上传、管理员内容管理；未预留空接口。
- V11 建表已带表级/列级中文 COMMENT；`jiyu_test` 由 `mvn verify` 迁移，`jiyu` 由 dev 启动迁移，两库 schema 版本均为 V11。

## 四、自动化验证与手动步骤

### 自动化验证

- `mvn -q spotless:apply`：通过，按项目 google-java-format 整理 Java。
- `mvn -q verify`：通过；共 24 个测试，分布为 Auth 5、Cart 2、GlobalExceptionHandler 3、Community 3、AdminOrder 3、Order 5、Product 1、UserMapper 2；0 failures、0 errors、0 skipped。
- `pnpm --filter @jiyu/web typecheck`：通过。
- `pnpm --filter @jiyu/web build`：通过；Vite 构建完成，仅有既有的 chunk 大小提示，无构建失败。
- 测试库迁移记录：启动测试上下文连接 `jdbc:postgresql://localhost:5432/jiyu_test`，Flyway 校验 11 个迁移并确认 schema version 11。
- 主库迁移记录：使用 dev profile、临时端口 `18084` 启动一次，连接 `jdbc:postgresql://localhost:5432/jiyu`，Flyway 从 version 10 执行 V11 并记录 `now at version v11`；随后已停止临时进程。
- 两库 schema 版本：`jiyu_test=V11`、`jiyu=V11`。

### 手动步骤（本轮未执行，待浏览器验收）

以下浏览器链路尚未由执行环境实际点击，不能视为已验收：

1. 匿名打开 `/community`、`/posts/:id`、`/forum`、`/articles/:id`，确认列表/详情可浏览，评论输入或发布入口引导 `/login?redirect=`。
2. 登录后发布动态（图片 URL）→ 广场可见 → 动态详情评论 → 回复一级评论 → 删除本人动态，确认评论一并消失。
3. 登录后发布文章并选择分类 → 论坛按分类筛选可见 → 文章详情评论 → 删除本人文章，确认评论一并消失。
4. 使用他人账号浏览内容，确认无删除入口；直接调用删除接口，确认响应 code 为 `CONTENT_NOT_FOUND`。
5. 在 DevTools Network 核对上述请求分别命中 `/api/posts`、`/api/articles`、`/api/comments`，并确认发布/删除请求携带 Bearer token。

## 五、偏差与已知留白

- 本轮没有自动化浏览器截图或真实登录态 UI 点击记录；页面的路由、组件和构建已验证，视觉与完整手动链路仍需评审/验收环境执行。
- `post.images` 采用 Java 字符串 + Mapper 显式 CAST 写入 JSONB，读取时损坏数据降为空数组；任务书要求的正常 URL 数组路径已覆盖，未增加媒体内容探测或远程 URL 可用性校验。
- 列表作者信息按记录调用用户 Mapper，当前数据量下契约清晰；后续若社区规模扩大，可在不改接口的前提下优化批量作者查询。
- 评论列表按时间正序平铺返回，前端依据 `parentId` 展示一级回复；本轮不做评论分页加载更多之外的树形、多级或编辑能力。
- 后续轮次可补充管理员内容隐藏/删除、点赞收藏、编辑、标签、富文本与上传等二期能力；本轮不实现也不预留接口。

本记录只陈述实现、验证和留白事实；评审结论由评审给出。
