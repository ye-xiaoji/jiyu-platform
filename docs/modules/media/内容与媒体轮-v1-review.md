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
5. `MediaController.java`：核对登录上传、公开读取、Content-Length/MIME/nosniff、Range 206 与无 Range 200。
6. `AdminMediaController.java` → `AdminMediaView.vue`：核对每个管理接口的 `@PreAuthorize`、AdminShell、筛选分页与先预览再清理。
7. `MediaIntegrationTest.java`：核对原字节、负例无残留、公开/受保护边界和 Range 断言。
8. `shared/index.ts` → `api-client/index.ts`：核对响应类型、FormData、稳定 URL 只写入既有字段。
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

- 视频当前按容器 magic bytes 校验，不解析编码；管理端关联内容展示为引用状态摘要，未扩展关联表或操作日志。
- WebP 在 JDK ImageIO 不提供解码器时使用 VP8X 尺寸头校验；若评审环境上传 VP8/VP8L WebP，需继续补齐无依赖解析覆盖。
- 管理端浏览器手测与真实 SSE 日志需评审方复核；未把“接口成功”冒充 UI 验收结论。
