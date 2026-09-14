# 内容与媒体轮 v1 Review 记录

## 一、范围与实现结果

本轮按《内容与媒体轮-v1》实施。新增 V21 `media_file`，补齐 `MediaStorage`/`LocalMediaStorage`、图片/视频扩展名与 magic bytes 校验、图片尺寸和像素上限、临时文件清理、稳定媒体 URL、公开读取与视频 Range；用户端已接入动态图片/视频、文章封面与 Vditor 图片上传、个人头像上传，管理端新增复用 `AdminShell` 的文件管理页、筛选、分页、孤立预览与清理。

V21 表包含公共持久化所需的 `version`/`updated_at`，全部表/列均有中文 COMMENT；V1–V20 未改。配置项为 `jiyu.media.root`（默认 `var/media`）、图片 5MB、视频 50MB、5000 万像素和 24 小时孤立宽限期。`app/backend/var/media/` 已加入 `.gitignore`，仓库未加入媒体二进制。

## 二、完整变更文件清单

- `docs/modules/media/内容与媒体轮-v1.md`：本轮唯一口径任务书，已与 Review 成对登记。

### 迁移

- `app/backend/src/main/resources/db/migration/V21__create_media_file.sql`：新增 V21；含表/列注释、索引。

### domain

- `app/backend/src/main/java/com/jiyu/media/domain/MediaType.java`：新增 IMAGE/VIDEO 枚举。

### application

- `app/backend/src/main/java/com/jiyu/media/application/MediaService.java`：上传校验、存取、引用判定、删除、孤立清理和分页筛选。

### infrastructure

- `app/backend/src/main/java/com/jiyu/media/infrastructure/MediaConfiguration.java`：注册媒体配置。
- `app/backend/src/main/java/com/jiyu/media/infrastructure/MediaProperties.java`：媒体根目录、大小、像素和宽限期配置。
- `app/backend/src/main/java/com/jiyu/media/infrastructure/persistence/MediaFileDO.java`：媒体元数据 DO。
- `app/backend/src/main/java/com/jiyu/media/infrastructure/persistence/MediaReferenceRow.java`：引用扫描结果行，供管理端展示类型、目标 ID、标题和 URL。
- `app/backend/src/main/java/com/jiyu/media/infrastructure/persistence/MediaFileMapper.java`：活动记录、引用计数、列表和软删 SQL。
- `app/backend/src/main/java/com/jiyu/media/infrastructure/storage/MediaStorage.java`：存储抽象。
- `app/backend/src/main/java/com/jiyu/media/infrastructure/storage/LocalMediaStorage.java`：规范化前缀与真实路径安全校验、本地原子移动。

### web

- `app/backend/src/main/java/com/jiyu/media/web/MediaController.java`：登录上传、公开读取、视频 Range、本人/管理员删除。
- `app/backend/src/main/java/com/jiyu/media/web/AdminMediaController.java`：管理员列表、删除、孤立预览/清理，方法级 ADMIN 权限。
- `app/backend/src/main/java/com/jiyu/media/web/MediaDtos.java`：用户/管理端响应 DTO。
- `app/backend/src/main/java/com/jiyu/common/error/ErrorCode.java`：新增六个媒体错误码。
- `app/backend/src/main/java/com/jiyu/common/security/SecurityConfig.java`：公开放行 GET `/api/media/**`；仅增加 ASYNC/ERROR dispatcher 放行，不改变 REQUEST 权限。
- `app/backend/src/main/resources/application.yml`：新增 `jiyu.media.*` 配置。

### 测试

- `app/backend/src/test/java/com/jiyu/media/MediaIntegrationTest.java`：临时目录上传/公开读取原字节、伪装扩展名无残留、公开/鉴权边界、视频 Range。
- `app/backend/src/test/java/com/jiyu/ai/AiIntegrationTest.java`：将会话删除后的日志断言改为按本次会话日志 ID 集合核对，避免全表 NULL 计数脆弱性。

### shared / api-client

- `app/frontend/packages/shared/src/index.ts`：新增 MediaType、MediaView、AdminMediaView。
- `app/frontend/packages/api-client/src/index.ts`：新增上传、管理列表/删除、孤立预览/清理 API。
- `app/backend/scripts/reset-jiyu-test.sql`：清理 `media_file` 并在汇总中列出；脚本硬编码保护 `jiyu_test`，不会作用于 `jiyu`。
- `.gitignore`：忽略 `app/backend/var/media/`。
- `docs/README.md`：补登记 AI-3 Review，并新增 `modules/media/` 分区，任务书与 Review 成对登记。

### 页面组件

- `app/frontend/apps/web/src/views/community/CommunityPublishView.vue`：图片/视频文件上传、预览和移除。
- `app/frontend/apps/web/src/views/forum/ArticlePublishView.vue`：封面上传与 Vditor 上传 hook；Vditor 4.0 hook 直接上传后插入稳定 URL，不依赖外部响应结构。
- `app/frontend/apps/web/src/views/me/MeView.vue`：头像上传与即时预览。
- `app/frontend/apps/web/src/views/community/CommunityHomeView.vue`：图片懒加载、原生视频播放。
- `app/frontend/apps/web/src/views/community/PostDetailView.vue`：图片懒加载、原生视频播放。
- `app/frontend/apps/web/src/views/forum/ForumView.vue`：文章封面懒加载。
- `app/frontend/apps/web/src/views/forum/ArticleDetailView.vue`：文章封面懒加载。
- `app/frontend/apps/web/src/utils/markdown.ts`：Markdown 输出图片增加懒加载属性，保留既有消毒管道。
- `app/frontend/apps/admin/src/router/index.ts`：新增 `/media` 路由。
- `app/frontend/apps/admin/src/components/AdminShell.vue`：启用文件管理入口。
- `app/frontend/apps/admin/src/views/media/AdminMediaView.vue`：管理端媒体列表、筛选、孤立清理和删除。

## 三、推荐阅读顺序

1. `V21__create_media_file.sql`：核对字段、`version/updated_at`、COMMENT、索引和用户删除后的 `owner_id SET NULL`。
2. `MediaType.java` → `MediaFileDO.java`：核对枚举入库、稳定 `storage_key` 与软删字段。
3. `MediaProperties.java` → `MediaStorage.java` → `LocalMediaStorage.java`：核对配置默认值、临时文件/原子移动、规范化前缀和 symlink 防逃逸。
4. `MediaService.java`：核对扩展名与 magic bytes 双校验、ImageIO 尺寸/像素上限、临时文件清理、引用扫描和 24 小时宽限期。
5. `MediaController.java` → `GlobalExceptionHandler.java`：核对登录上传、公开读取、Content-Length/MIME/nosniff、Range 206/416、multipart 超限业务码。
6. `AdminMediaController.java` → `MediaDtos.java` → `MediaReferenceRow.java` → `AdminMediaView.vue`：核对 ADMIN 权限、关联详情/链接、上传者用户名、筛选分页与先预览再清理。
7. `MediaIntegrationTest.java` → `GlobalExceptionHandlerTest.java`：核对原字节、负例无残留、前缀边界、引用删除、清理宽限期、路径穿越和 Range 断言。
8. `shared/index.ts`：核对管理端响应类型与引用详情字段。
9. `CommunityPublishView.vue` → `ArticlePublishView.vue` → `MeView.vue`：核对三处上传、预览、移除、Vditor 4.0 hook 和即时头像预览。
10. `CommunityHomeView.vue` → `PostDetailView.vue` → `ForumView.vue` → `ArticleDetailView.vue` → `markdown.ts`：核对懒加载、原生视频、Markdown 消毒不回退。

## 四、自动化验证与手动验收

- `mvn -q clean verify`：通过；当前 19 个测试类、77 个用例，Failures=0、Errors=0。测试 profile 自动将 `jiyu_test` 迁移到 V21，媒体测试使用 JUnit `@TempDir`，不写真实上传目录。
- `pnpm --filter @jiyu/web typecheck`：通过。
- `pnpm --filter @jiyu/web build`：通过；web CSS 477.38 kB，JS 1,303.13 kB + 291.13 kB；构建时复制 Vditor 本地运行时资源。
- `pnpm --filter @jiyu/admin typecheck`：通过。
- `pnpm --filter @jiyu/admin build`：通过；admin CSS 399.12 kB，JS 1,120.89 kB。
- dev 启动评审端口 8086：成功，Flyway 日志显示 `jiyu` 从 V20 到 V21；测试日志显示 `jiyu_test` 从 V20 到 V21。两库 schema 版本均为 V21。
- `app/backend/scripts/reset-jiyu-test.sql`：已在数据库名检查通过后执行，`jiyu_test` 恢复 4 分类/5 商品/8 SKU，用户与业务表（含 `media_file`）为 0；`jiyu` 未执行、原有数据未触碰。
- 浏览器完整手测：本轮执行员未替代评审方执行，动态 9 图/视频拖动、文章封面与正文插图、头像即时更新、后台孤立清理，以及真实 SSE 日志复核待评审方复核。

## 五、附带修复：SSE 异步派发 403 日志噪声

现象是 SSE 完成后同一请求的 Tomcat ASYNC 派发再次进入 Spring Security，出现 `AuthorizationDeniedException: Access Denied` 与 `response is already committed`；客户端 done、配额和落库未受影响。根因栈为 `CoyoteAdapter.asyncDispatch → AsyncContextImpl.doInternalDispatch → ApplicationDispatcher.dispatch → FilterChainProxy → AuthorizationFilter`。

选择首选方案：在 `authorizeHttpRequests` 增加 `dispatcherTypeMatchers(DispatcherType.ASYNC, DispatcherType.ERROR).permitAll()`。ASYNC/ERROR 是已通过初始 REQUEST 的同一请求续接，放行续接不会让未认证请求取得数据；未认证 REQUEST 仍走原有 401，普通用户访问管理接口仍走原有 403，公开媒体 GET 仍可读。没有放宽任何 REQUEST 路径。

修复前原始日志片段：

```text
CoyoteAdapter.asyncDispatch → ... → AuthorizationFilter.doFilter
AuthorizationDeniedException: Access Denied
Unable to handle the Spring Security Exception because the response is already committed
```

修复后本轮自动化与启动日志中未出现该异常；本轮未取得真实评审端 SSE 日志原文，真实浏览器日志仍待评审复核。权限回归已有安全测试保持全绿；媒体自动化另验证未登录上传 401、未登录公开读取可进入业务处理。

### 已知留白

- 视频当前按容器 magic bytes 校验，不解析编码；本轮未扩展操作日志。
- WebP 在 JDK ImageIO 不提供解码器时使用 VP8X 尺寸头校验；若评审环境上传 VP8/VP8L WebP，需继续补齐无依赖解析覆盖。
- 管理端浏览器手测与真实 SSE 日志需评审方复核；未把“接口成功”冒充 UI 验收结论。

## 八、返修自评与验收证据（执行员，2026-09-14）

### 1. 针对评审项的修复

- **B1**：新增 `spring.servlet.multipart.max-file-size: 60MB` 与 `max-request-size: 60MB`，并在 `GlobalExceptionHandler` 将 `MaxUploadSizeExceededException` 映射为 HTTP 200 + `MEDIA_TOO_LARGE`。这里采用 60MB 的全局单文件上限是为了让 50MB 视频先进入媒体域校验；若全局单文件上限写成 5MB，Spring 会在控制器之前把视频拒绝，`jiyu.media.image-max-size=5MB` / `video-max-size=50MB` 两个按类型业务上限就无法同时成立。当前关系是：multipart 负责覆盖最大合法请求，媒体服务负责图片 5MB、视频 50MB 的分型上限；超出分型上限不会移动到正式目录，且返回 `MEDIA_TOO_LARGE`。
- **B2**：`MediaFileMapper.countReferences` 及引用详情查询均改为 `/api/media/{id}([^0-9]|$)` 数字边界正则，保留 `video_url`、`cover_url`、`avatar_url` 的等值判断；没有改为关联表、没有新增迁移。管理端列表响应新增 `ownerUsername` 与 `references`（类型、目标 ID、标题、URL），前端将动态/文章/用户引用渲染为可点击链接并显示多引用数量；R2 已从已知留白移除。
- **R1**：视频 Range 解析现在拒绝畸形、越界和多区间请求为 416，并返回 `Content-Range: bytes */length`；合法区间使用 `skipNBytes`，不再让 `NumberFormatException` 落到 500。

### 2. 自动化验证

- `mvn -q clean verify`：退出码 `0`。Surefire 报告汇总原始属性为 `classes=19 tests=84 failures=0 errors=0`；未删除或跳过既有用例。`MediaIntegrationTest` 当前 11 个用例，覆盖图片 >5MB、视频 >50MB 的 `MEDIA_TOO_LARGE` 与无残留、`bytes=abc` / `bytes=999999-` / 多区间 Range 416、2/26 前缀冲突双向、真实引用删除 `MEDIA_IN_USE`、24 小时宽限期（宽限期内不动、超期删除、文件消失、重复清理幂等）、路径穿越；`GlobalExceptionHandlerTest` 另有 multipart 异常映射断言。
- `pnpm --filter @jiyu/web typecheck`：退出码 `0`；`pnpm --filter @jiyu/web build`：退出码 `0`，产物 CSS 477.38 kB，JS 1,303.13 kB + 291.13 kB。
- `pnpm --filter @jiyu/admin typecheck`：退出码 `0`；`pnpm --filter @jiyu/admin build`：退出码 `0`，产物 CSS 399.27 kB，JS 1,121.30 kB。
- 测试和构建均未新增依赖；工作区没有媒体二进制。

### 3. 数据库与自洁证据

- Flyway 查询：`jiyu_test schema=21`、`jiyu schema=21`；本轮没有新增或改写 V1–V21。
- 执行仓库 `app/backend/scripts/reset-jiyu-test.sql` 前，连接目标固定为 `jiyu_test`，脚本内的数据库名保护也通过；结果为 `sys_user/post/article/comment/purchase_intent/cart_item/orders/order_item/favorite/content_like/ai_session/ai_message/ai_call_log/media_file = 0`，种子为 `product_category/product/product_sku = 4/5/8`。该操作只针对测试库，未连接 `jiyu`；同次只读核对 `jiyu` 为 `users=8 post=2 article=4 comment=1 intent=4 cart=2 orders=6 order_item=6 favorite=1 like=1 media=0`。
- 迁移、重置脚本和目录忽略规则均保持 V21 口径；失败路径的临时文件通过测试前后文件数断言确认无残留。

### 4. 手动验收状态

本轮执行员未在浏览器内替代评审执行以下五项，因此不把接口/自动化结果写成 UI 通过：动态发图（≤9）、动态视频播放及拖动进度、文章封面与正文插图、头像即时更新、管理端筛选与“先预览数量再清理”。真实 SSE 日志的无 `AuthorizationDeniedException` / `response is already committed` 证据沿用上一轮评审独立复核；本轮未改鉴权配置，待评审按原步骤复验。

### 5. 留白与方法说明

- 保留 R3 记账：`sniffMime` 仍会完整读取文件字节，管理端引用扫描仍是全表载入加逐行查询；本轮不扩展为流式嗅探、批量 SQL 或关联表。
- 非法 Range 采用 416，而不是忽略 Range 返回 200 全量；这是明确的 RFC 失败路径，客户端可据 `Content-Range` 重新请求。
- `MaxUploadSizeExceededException` 由框架在控制器前抛出，处理器只返回业务码，不记录文件名、正文、二进制或密钥。

---

# 评审结论（评审方，独立复核）

## 一、结论

**不通过，需返修。** 媒体底座的骨架与安全边界做得扎实（见第五节，多项实测通过），但有 **2 项阻断级缺陷**、1 项未达标、1 项稳健性问题，且现有测试覆盖不到任务书第四节列出的负例。

## 二、实测环境与方法

评审实例：8086 / `jiyu_test` / Redis DB 5 / `JIYU_MEDIA_ROOT` 指向仓库外目录；真实模型调用（MiMo）；curl + PowerShell 探针（脚本与素材均在仓库外，未入库）。`jiyu`（dev）与 `jiyu_test` 均已在 V21。
说明：实测前在 8086 上发现**执行员遗留的 `spring-boot:run` 孤儿进程**（20:26 启动）占用端口，已由评审清理；建议约定 8086 归评审、执行员另用端口。

## 三、阻断级缺陷

### B1 上传大小上限完全失效，且超限直接 500

- 证据：2,097,272B 的 PNG → `HTTP 500 {"code":"INTERNAL_ERROR","message":"系统内部错误"}`；12,787,712B 的 MP4 → 同样 500。
- 日志根因（原文）：`org.springframework.web.multipart.MaxUploadSizeExceededException: Maximum upload size exceeded` ← `SizeLimitExceededException: the request was rejected because its size (12787909) exceeds the configured maximum`。
- 根因：`application.yml` 只配了 `jiyu.media.image-max-size: 5MB` / `video-max-size: 50MB`，**没有配 `spring.servlet.multipart.max-file-size` / `max-request-size`**，Spring Boot 默认 1MB / 10MB 先生效 —— 配置的 5MB / 50MB **永远不可达**；且 `MaxUploadSizeExceededException` 未在 `GlobalExceptionHandler` 映射为业务码。
- 影响：手机照片（普遍 2–5MB）一律上传失败；任务书验收第 3 条（大小负例）与第 4 条（真实视频）在有真实素材时必挂。
- 返修：补 `spring.servlet.multipart.max-file-size: 5MB`、`max-request-size: 60MB`（给 50MB 视频留余量），把超限映射为 `MEDIA_TOO_LARGE`；补超限用例。

### B2 引用判定数字前缀冲突 → 误判"已关联"、孤儿永远清不掉

- 证据：动态引用了 `/api/media/26`；**没有任何内容引用**的 `/api/media/2` 在管理端显示 `refCount=1 orphan=false 已关联`；`DELETE /api/media/2` 返回 `MEDIA_IN_USE` 被拒；把它时间提前 25 小时后，孤立预览**也不会**把它算进去。
- 根因：`MediaFileMapper.countReferences` 使用 `LIKE CONCAT('%/api/media/', #{id}, '%')`，`2` 命中 `26`（同理 `1` 命中 `10–19`、`100+`；`a.content` 与 `post.images` 两条路径同样）。
- 返修：改为数字边界匹配，例如 `content ~ ('/api/media/' || #{id} || '([^0-9]|$)')`（JSON 数组与 HTML 属性两种落点都要覆盖），并补用例：只引用 26 时 2 必须 `refCount=0 / orphan=true` 且**可删**，反向亦然。若改成关联表，请先说明同步与迁移方案（任务书停点已列）。

## 四、稳健性与未达标项

- **R1**：`Range: bytes=abc` → `NumberFormatException` → 500（日志 `未预期的接口异常`）。按 RFC，非法 Range 应忽略（返回 200 全量）或返回 416，不得 500。
- **R2 未达标**：任务书要求管理端"关联内容（**能跳转到对应动态/文章**）"，当前只显示"已关联/未关联"文字，`ownerId` 直接输出数字。这属未达标，不应写在"已知留白"里（口径需修正）。
- **R3 建议（不阻断）**：`sniffMime` 用 `Files.readAllBytes` 全量读入内存（50MB 视频 = 每请求 50MB 堆），建议只读文件头；管理端列表与孤立判定全表载入 + 每行一次 `countReferences`（N+1）、分页在内存完成；Range 用 `stream.skip()` 可能少跳，建议 `skipNBytes`；空文件报 `MEDIA_TOO_LARGE` 语义不贴。

## 五、实测通过项（逐条留证）

- 迁移与工程：V21 结构/中文 COMMENT/索引/CHECK/`ON DELETE SET NULL`/软删 ✓；`.gitignore` 增 `app/backend/var/media/` ✓；重置脚本纳入 `media_file` ✓；两库均 V21 ✓。
- 存储安全：`storage_key` 由服务端生成（`yyyy/MM/uuid.ext`，与原始文件名无关）✓；`LocalMediaStorage` 的 `normalize` + `toRealPath` 前缀校验可防目录穿越与符号链接 ✓。
- 校验：扩展名白名单 + 各类魔数嗅探，伪装 `.jpg` → `MEDIA_INVALID_IMAGE` ✓；图片 `ImageIO` 尺寸 + 像素上限 ✓；WebP 有 VP8X 兜底 ✓。
- **失败零残留**：连续负例后上传目录 `temp=0`，只有成功项落盘 ✓（本项是任务书重点，实测达标）。
- 读取：`Content-Type` 取自库、`X-Content-Type-Options: nosniff`、`Accept-Ranges: bytes`、`Cache-Control` ✓；`Range: bytes=0-99` → `206` + `Content-Range: bytes 0-99/204800` + `Content-Length: 100` ✓；不可满足 → `416` ✓；缺失/软删 → `MEDIA_NOT_FOUND` ✓；匿名可读公开媒体 ✓。
- 权限：匿名上传/删除 → `401 AUTH_REQUIRED`（媒体放行**仅限 `HttpMethod.GET`**，此处比评审预期更严谨）✓；普通用户访问 `/api/admin/media` → `403` ✓。
- 删除与清理：文件删成功才软删、被真正引用的 `id=26` 返回 `MEDIA_IN_USE` ✓；宽限期内不清理（预览 0）✓；把两条孤儿时间提前 25 小时后 `preview=1 / cleanup=1`，上传目录文件数 24→23 ✓（只删该删的）。
- 管理端页：类型/关联状态/时间筛选、先预览再二次确认、仅孤立可删 ✓。
- 上轮遗留：`docs/README.md` 已补登 `AI助手流式与检索深化轮-v1-review` 与 media 两份文档 ✓；脆弱断言已改为按会话日志 id 集合（`SELECT id ... WHERE session_id = ?` + 逐条 `session_id IS NULL`）✓。
- **附带修复（SSE 异步派发）通过**：`dispatcherTypeMatchers(ASYNC, ERROR).permitAll()` 已落地；评审实例真实流式调用返回 `Content-Type: text/event-stream` 且以 `event:done`（含 tokens）结束，调用后日志 `AuthorizationDenied=0 / already committed=0`，对照 AI-3 轮同端口实例修复前的 3 条 ERROR 栈；同时未放宽 REQUEST 路径（匿名上传仍 401、非管理员仍 403）。越权论证成立。

## 六、测试覆盖缺口（门禁为何没抓到 B1/B2）

`MediaIntegrationTest` 现有 5 个用例（成功上传+公开读、伪装扩展名被拒且无残留、常见格式嗅探、公开读开放+上传需鉴权、视频 Range happy path）。**缺**任务书第四节明确列出的：超限大小、畸形 Range、引用前缀冲突（2 vs 26）、被引用不可删、孤立清理与宽限期、路径穿越。返修时随 B1/B2/R1 一并补齐。

## 七、评审方自身探针缺陷（本轮全部披露）

1. 账号流程顺序错：`send-verification-code` 只对"已存在且 `UNVERIFIED`"的用户发信（防枚举，非缺陷），正确顺序是 `register → 取码 → verify-email`；我按"先发码"跑，白等两轮 90s。
2. 流式事件计数正则写成 `event: delta`，服务端实际输出 `event:done`（无空格）→ 误判"流式返回空"。
3. 探针脚本含中文，在 Windows PowerShell 5.1 下按 ANSI 解析失败（脚本须纯 ASCII 或存为 UTF-8 BOM）。
4. `curl.exe -d "{...}"` 在 PS 5.1 下引号被吞 → 服务端 `VALIDATION_ERROR`（改用 `Invoke-RestMethod` 或 `-d "@file"`）。
5. `Invoke-WebRequest` 未加 `-UseBasicParsing` → 触发 IE 首次运行提示而失败。
6. 发帖端点写成 `/api/community/posts`（实为 `/api/posts`）、`AdminView` 字段名写成 `references`（实为 `referenceCount`），导致一轮误判。

## 八、返修要求与复验口径

1. 必须修：B1、B2、R1、R2（含测试）；R3 可本轮修或明确记账。
2. 复验时按任务书第四节补齐自动化，并**在浏览器内**完成五条手测（动态发图 / 视频可拖动进度 / 文章封面与正文插图 / 头像 / 管理端孤立清理），逐条给原始证据。
3. 本轮评审**未做**浏览器端到端：既有阻断缺陷，返修后再验更省成本；因此**不声称**前端交付已通过。
4. 复验时评审将独立重跑：2MB 图片、12MB 与 60MB 视频、`Range: bytes=abc`、id 前缀冲突的删除、真实 SSE 日志四项。
5. 环境已复位：评审实例已停；`jiyu_test` 用仓库脚本清回（业务表 0 行 + 种子 4/5/8）；`jiyu` 未触碰。
