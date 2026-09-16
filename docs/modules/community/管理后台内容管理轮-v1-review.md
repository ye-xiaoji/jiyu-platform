# 管理后台内容管理轮 v1 Review 记录

> 本记录按《开发协作规则-v1》五段式记录事实、验证和留白，不写“评审通过”结论。

## 一、完整文件清单

### 迁移（Flyway）

- `app/backend/src/main/resources/db/migration/V13__add_content_visibility.sql`：新增 V13；仅给 `post`、`article`、`comment` 增加 `visibility_status`，并补中文列级 COMMENT。

### domain

- `app/backend/src/main/java/com/jiyu/community/domain/ContentVisibilityStatus.java`：新增 `VISIBLE/HIDDEN` 状态枚举。

### application

- `app/backend/src/main/java/com/jiyu/community/application/CommunityService.java`：用户侧列表、详情、评论目标和本人编辑/删除增加可见状态边界；抽出动态/文章/评论物理删除级联助手。
- `app/backend/src/main/java/com/jiyu/community/application/AdminContentService.java`：新增管理员全量列表、幂等隐藏/恢复和级联删除用例。
- `app/backend/src/main/java/com/jiyu/interaction/application/InteractionService.java`：点赞/收藏目标校验排除隐藏动态与文章；个人收藏分页与统计过滤历史上已存在的隐藏目标。
- `app/backend/src/main/java/com/jiyu/interaction/application/MeService.java`：统计仅计算可见的本人动态与文章，并复用互动服务的可见收藏结果。

### infrastructure

- `app/backend/src/main/java/com/jiyu/community/infrastructure/persistence/PostDO.java`：新增 `visibilityStatus` 映射字段。
- `app/backend/src/main/java/com/jiyu/community/infrastructure/persistence/ArticleDO.java`：新增 `visibilityStatus` 映射字段。
- `app/backend/src/main/java/com/jiyu/community/infrastructure/persistence/CommentDO.java`：新增 `visibilityStatus` 映射字段。
- `app/backend/src/main/java/com/jiyu/community/infrastructure/persistence/PostMapper.java`：本人更新增加可见条件，新增幂等状态更新 SQL。
- `app/backend/src/main/java/com/jiyu/community/infrastructure/persistence/ArticleMapper.java`：本人更新增加可见条件，新增幂等状态更新 SQL。
- `app/backend/src/main/java/com/jiyu/community/infrastructure/persistence/CommentMapper.java`：新增幂等状态更新 SQL。
- `app/backend/src/main/java/com/jiyu/interaction/infrastructure/persistence/ContentLikeMapper.java`：收到点赞统计排除隐藏内容。

### web

- `app/backend/src/main/java/com/jiyu/community/web/AdminContentDtos.java`：新增管理端动态、文章、评论视图与隐藏请求 DTO。
- `app/backend/src/main/java/com/jiyu/community/web/AdminContentController.java`：新增 `/api/admin/content/**` 九个接口；每个方法显式 `@PreAuthorize("hasRole('ADMIN')")`。

### 测试

- `app/backend/src/test/java/com/jiyu/community/AdminContentIntegrationTest.java`：新增管理内容集成测试，覆盖 USER→403、隐藏/恢复、反枚举、父评论回复可见性、级联清理和重复删除。

### shared/api-client

- `app/frontend/packages/shared/src/index.ts`：新增内容可见状态与管理端动态/文章/评论类型。
- `app/frontend/packages/api-client/src/index.ts`：新增管理端内容列表、隐藏/恢复、删除请求函数。

### 页面组件

- `app/frontend/apps/admin/src/components/AdminShell.vue`：启用内容管理导航；商品、购买意愿、用户管理仍禁用。
- `app/frontend/apps/admin/src/router/index.ts`：新增鉴权路由 `/content`。
- `app/frontend/apps/admin/src/views/content/AdminContentView.vue`：新增动态/文章/评论管理页，含状态筛选、隐藏/恢复、删除、加载/空态/错误态。

### 任务与索引文档（仅文档）

- `docs/modules/community/管理后台内容管理轮-v1.md`：根据本轮交接说明正式落盘任务边界、契约和验收标准。
- `docs/modules/community/管理后台内容管理轮-v1-review.md`：本五段式 Review 记录。
- `docs/README.md`：补充本轮任务书与 Review 入口及社区最新指针。

本轮无删除文件；未修改 V11/V12、`SecurityConfig`、用户端页面、`prototypes/v1/`，未新增依赖。

## 二、推荐阅读顺序

1. `V13__add_content_visibility.sql`：先核对三张既有表只新增 `VISIBLE/HIDDEN` 列、默认值、中文 COMMENT 和 V13-only 边界。
2. `ContentVisibilityStatus.java`、三个 DO：核对数据库字符串与 Java 枚举映射，以及用户端 DTO 不携带隐藏状态。
3. `CommunityService.java`：核对公开列表/详情/评论目标统一过滤 `VISIBLE`，隐藏父评论的直接回复过滤，以及删除级联助手是否仍清理评论和互动关系。
4. `InteractionService.java`、`MeService.java`：核对隐藏内容不能点赞/收藏，`/api/me` 本人动态/文章、收藏与统计不暴露隐藏记录，计数列不因隐藏恢复改变。
5. 三个 Mapper：核对本人编辑/删除的可见边界、状态更新的 `status <> target` 幂等条件和无孤儿行的物理删除路径。
6. `AdminContentDtos.java`、`AdminContentController.java`：核对九个后台端点、请求体、HTTP 200 业务错误模型和每个方法的 ADMIN 注解。
7. `AdminContentService.java`：核对管理员可看全量、隐藏/恢复重复调用不产生版本副作用，删除委托既有级联助手。
8. `AdminContentIntegrationTest.java`：按 USER→403 → 隐藏反枚举 → 父评论 → 删除级联顺序核对证据。
9. `shared/index.ts`、`api-client/index.ts`：核对前端字段与后端 DTO、PATCH/DELETE 路径和状态筛选参数一致。
10. `AdminShell.vue`、`router/index.ts`、`AdminContentView.vue`：核对内容管理入口、后台 UX 状态与动作，确认其它禁用项没有被顺手启用。
11. `管理后台内容管理轮-v1.md`、`docs/README.md`：最后核对任务边界、明确不做项、验收步骤和文档入口。

## 三、与任务书/上一轮差异与兼容影响

- 相比上一轮用户端社区与互动能力，本轮新增 V13 可见状态和后台内容管理；用户端原有接口路径与成功响应结构保持不变，隐藏记录按既有 `CONTENT_NOT_FOUND` 反枚举契约处理。
- 动态、文章、评论隐藏只更新状态和版本/审计字段，不修改 `like_count`、`favorite_count`；恢复也不重算计数。
- 隐藏父评论时未批量改写子回复状态，而是在用户评论列表查询中排除隐藏父评论的直接子回复；这样恢复父评论可恢复原本可见的子回复，且不会覆盖子回复自身的独立隐藏状态。
- 物理删除动态/文章沿用社区事务级联助手，清理评论、`content_like`、`favorite`；删除评论清理其直接子回复。重复删除视为成功。
- 后台内容页采用一个 `/content` 页面内的动态/文章/评论分组，没有新增内容详情页、批量操作或审核工作流；这些均属于本轮明确不做项。
- 任务书文件原先缺失，本轮按交接说明补齐为正式任务书；该文档只记录已明确的硬约束，没有扩展审核、日志或批量管理能力。

## 四、自动化验证与手动步骤

### 自动化验证

- `mvn -q -Dtest=AdminContentIntegrationTest test`：通过，2 个测试。
- `mvn -q verify`：通过；Spotless 通过，全部 30 个测试通过，分布为 auth 5、cart 2、异常处理 3、community admin 2、community 4、interaction 3、order admin 3、order 5、product 1、user mapper 2。
- `pnpm --filter @jiyu/admin typecheck`：通过。
- `pnpm --filter @jiyu/admin build`：通过，Vite 转换 1669 modules；CSS 381.89 kB（gzip 50.96 kB），JS 1084.42 kB（gzip 350.69 kB）。
- `jiyu_test`：`mvn verify` 日志确认 Flyway 从 V12 到 V13，当前 schema version 为 V13。
- `jiyu`：dev 启动日志确认 Flyway 从 V12 到 V13 并成功应用 V13；随后因本机 8084 端口已被既有进程占用，应用 WebServer 启动失败，但迁移已在启动早期提交。两库 schema 版本均为 V13。

### 手动步骤（待评审执行）

1. 管理员登录管理端，进入 `/content`；确认动态、文章、评论三个分组均能加载，状态筛选、空态、错误态和分页可用。
2. 对一条动态执行隐藏两次，再恢复两次；确认操作均成功，后台状态正确，互动计数不变。
3. 用 USER 会话访问被隐藏动态/文章详情、评论列表、点赞和收藏接口；确认 HTTP 200 且业务码 `CONTENT_NOT_FOUND`，不出现“已隐藏”提示。
4. 用作者 USER 会话打开 `/community`、`/forum` 与 `/me`；确认隐藏内容不在公开列表、我的动态、我的文章中；隐藏父评论时直接回复也不显示。
5. 管理员物理删除带评论、点赞、收藏的动态/文章，并删除带直接回复的评论；确认重复点击删除不报错，数据库无残留关系行。
6. 使用 USER 会话请求任一 `/api/admin/content/**` 接口，确认 HTTP 403；确认侧栏商品管理、购买意愿、用户管理仍为禁用状态。

## 五、偏差与已知留白

- 真实浏览器手测：管理端内容管理页与后端契约已由评审在自建环境（headless 浏览器 + 真实 ADMIN/USER token + `jiyu_test`）实测；用户端点击路径、Network 面板观测与响应式布局仍待人工确认。
- **评审实测（2026-09-11，测试库环境，未触碰 `jiyu` 开发库）**：
  1. 后端接口 33 项验收通过：隐藏/恢复/删除 × 动态·文章·评论、隐藏后列表/详情/评论/点赞/收藏全部 `CONTENT_NOT_FOUND`、`/api/me` 不含隐藏内容、重复隐藏与重复删除幂等、恢复后互动关系与计数不变、未登录 401、USER 访问 `/api/admin/content/**` 与执行隐藏/删除均 403、隐藏父评论时父与直接子回复一并消失。
  2. 隐藏/恢复**不改变** `like_count`/`favorite_count`（隐藏中经 admin 列表读回 `1/1`，与隐藏前一致）。
  3. 删除级联 JDBC 复核：`post`、`comment(target=POST)`、`content_like`、`favorite` 残留行均为 **0**。
  4. 两库 `flyway_schema_history` 均成功迁移 13 条，`post`/`article`/`comment` 三表均有 `visibility_status`。
  5. 管理端 `/content` 实测：列表 20 行 → 点「隐藏」→ `PATCH /api/admin/content/posts/{id}/visibility` 返回 200 → 徽标由「公开中」变「已隐藏」并出现「恢复」按钮 → 用户端 `GET /api/posts/{id}` 返回 `CONTENT_NOT_FOUND`；文章/评论分组分别加载 20/16 行。
  6. 顺带补验上一轮遗留手测：文章「编辑→不改内容→保存」真实 HTTP 往返 PUT 200，正文逐字一致、计数/作者/创建时间不变、重复保存幂等；编辑器失败降级为纯文本后提交实测 `POST /api/articles` 200，落库正文与输入完全一致。
- **已知环境约束（本轮决定不修，仅记录）**：dev 代理端口必须是 5173/5174，否则后端 CORS 白名单不放行；前端只会显示「请求失败：403」，排查时需注意这并非权限或代码缺陷。
- **测试数据观察**：集成测试不清理自身数据，`jiyu_test` 会随运行次数累积动态/文章/收藏行，中断的测试可能留下 `HIDDEN` 记录（现场有一条文本为「待隐藏动态」的遗留行，非评审产生）；建议后续补充 teardown 或按 `@Transactional` 回滚。
- dev 启动未能完成 WebServer 启动，原因是 8084 被既有进程占用；Flyway 已在 WebServer 启动前成功把主库迁移到 V13，未停止或改动占用 8084 的既有进程。
- 本轮没有新增操作日志、审核队列、批量动作、内容详情页或用户通知；这是任务书红线/明确留白，不是遗漏实现。
- 个人收藏中的历史隐藏目标通过查询条件过滤，不执行额外物理回收；物理删除仍由既有级联助手清理关系。该选择保持隐藏/恢复不改变互动关系与计数的语义。

本记录只陈述实现、验证和留白事实；完成后停下等待评审，不自行推送。
