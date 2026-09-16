# 点赞收藏与个人中心（后端）v1 Review 记录

> 本文只记录本轮变更、契约、验证与留白；不写“评审通过/返修”结论，结论由评审给出。

## 一、完整文件清单

以下按迁移 → domain → application → infrastructure → web → 测试 → shared/api-client → 页面组件的依赖顺序列出本轮文件。未列出的前端文件、`prototypes/v1/` 均未改动。

### 1. 迁移（Flyway）

- `app/backend/src/main/resources/db/migration/V12__add_interaction_and_personal_data.sql`：新增 V12；给 `sys_user`、`post`、`article`、`product` 增加资料/计数列，新增 `content_like`、`favorite`、唯一约束、索引，并为新增表及全部新增列写中文 COMMENT。

### 2. domain

- `app/backend/src/main/java/com/jiyu/interaction/domain/LikeTargetType.java`：新增动态/文章点赞目标枚举。
- `app/backend/src/main/java/com/jiyu/interaction/domain/FavoriteTargetType.java`：新增动态/文章/商品收藏目标枚举。

### 3. application

- `app/backend/src/main/java/com/jiyu/interaction/application/InteractionService.java`：新增目标校验、toggle、原子计数调用、本人视角批查、收藏分页、获赞统计及内容级联清理。
- `app/backend/src/main/java/com/jiyu/interaction/application/MeService.java`：新增本人资料、改密、我的动态/文章/收藏、统计；收藏内容按目标类型批量加载。
- `app/backend/src/main/java/com/jiyu/community/application/CommunityService.java`：修改列表 authorId 过滤、互动视角字段映射和动态/文章删除级联；其余社区行为保持原契约。
- `app/backend/src/main/java/com/jiyu/product/application/ProductQueryService.java`：修改商品列表/详情查询，补收藏计数和当前用户收藏视角。

### 4. infrastructure

- `app/backend/src/main/java/com/jiyu/interaction/infrastructure/persistence/ContentLikeDO.java`：新增点赞关系持久化对象。
- `app/backend/src/main/java/com/jiyu/interaction/infrastructure/persistence/ContentLikeMapper.java`：新增点赞关系插入防重、用户目标删除、内容级联删除、获赞统计查询。
- `app/backend/src/main/java/com/jiyu/interaction/infrastructure/persistence/FavoriteDO.java`：新增收藏关系持久化对象。
- `app/backend/src/main/java/com/jiyu/interaction/infrastructure/persistence/FavoriteMapper.java`：新增收藏关系插入防重、用户目标删除、内容级联删除。
- `app/backend/src/main/java/com/jiyu/community/infrastructure/persistence/PostDO.java`：增加动态点赞/收藏计数字段。
- `app/backend/src/main/java/com/jiyu/community/infrastructure/persistence/PostMapper.java`：增加点赞/收藏原子增减 SQL，递减以 0 为下界。
- `app/backend/src/main/java/com/jiyu/community/infrastructure/persistence/ArticleDO.java`：增加文章点赞/收藏计数字段。
- `app/backend/src/main/java/com/jiyu/community/infrastructure/persistence/ArticleMapper.java`：增加点赞/收藏原子增减 SQL，递减以 0 为下界。
- `app/backend/src/main/java/com/jiyu/product/infrastructure/persistence/ProductDO.java`：增加商品收藏计数字段。
- `app/backend/src/main/java/com/jiyu/product/infrastructure/persistence/ProductMapper.java`：增加商品收藏原子增减 SQL，递减以 0 为下界。
- `app/backend/src/main/java/com/jiyu/product/infrastructure/persistence/ProductPageRow.java`：增加商品分页收藏计数投影字段。
- `app/backend/src/main/resources/mapper/product/ProductPageQuery.xml`：增加 `favorite_count` 投影及结果映射；仅扩展字段。
- `app/backend/src/main/java/com/jiyu/user/infrastructure/persistence/UserDO.java`：增加头像 URL、个人简介字段。
- `app/backend/src/main/java/com/jiyu/user/infrastructure/persistence/UserMapper.java`：增加本人资料更新、密码哈希更新 SQL。

### 5. web

- `app/backend/src/main/java/com/jiyu/interaction/web/InteractionDtos.java`：新增点赞/收藏请求与结果 DTO。
- `app/backend/src/main/java/com/jiyu/interaction/web/InteractionController.java`：新增 `/api/likes/toggle`、`/api/favorites/toggle`；默认鉴权。
- `app/backend/src/main/java/com/jiyu/interaction/web/MeDtos.java`：新增个人资料、改密、收藏项、统计 DTO 及校验约束。
- `app/backend/src/main/java/com/jiyu/interaction/web/MeController.java`：新增 `/api/me/profile`、`/password`、`/posts`、`/articles`、`/favorites`、`/stats`；默认鉴权。
- `app/backend/src/main/java/com/jiyu/community/web/CommunityController.java`：增加公共动态/文章列表可选 `authorId`，保留现有公开 GET。
- `app/backend/src/main/java/com/jiyu/community/web/CommunityDtos.java`：向动态/文章列表及详情响应追加计数和 `isLiked/isFavorited` 字段。
- `app/backend/src/main/java/com/jiyu/product/web/ProductController.java`：向公开商品列表/详情传入可选登录用户视角，不改变公开访问权限。
- `app/backend/src/main/java/com/jiyu/product/web/ProductDtos.java`：向商品列表/详情响应追加 `favoriteCount/isFavorited` 字段。
- `app/backend/src/main/java/com/jiyu/common/web/GlobalExceptionHandler.java`：仅扩展不可读请求体/非法枚举的 400 校验异常归类。

### 6. 测试

- `app/backend/src/test/java/com/jiyu/interaction/InteractionIntegrationTest.java`：新增 3 个集成测试，覆盖 toggle/计数/匿名与登录视角、个人中心隔离/资料/改密/收藏/统计/删除级联、未登录/不存在目标/非法枚举。

### 7. shared/api-client

- 本轮无文件变更。前端 shared 类型、api-client 未修改；任务书明确要求前端零改动。

### 8. 页面组件

- 本轮无文件变更；未修改 `app/frontend/` 与 `prototypes/v1/`。

### 9. 文档与索引（仅文档）

- `docs/README.md`：仅文档/索引，新增 personal 模块入口与最新指针。
- `docs/modules/personal/点赞收藏与个人中心-后端-v1.md`：仅文档，回填验收结果。
- `docs/modules/personal/点赞收藏与个人中心-后端-v1-review.md`：本 Review 文档，仅文档。

另有工作区中原先已存在的未跟踪文件 `docs/design/SpringSecurity认知参考-v1.md`，本轮未读取、未修改、未纳入本轮交付清单。

## 二、推荐阅读顺序

### 1. 迁移

1. `V12__add_interaction_and_personal_data.sql`：先核对只新增 V12、两类关系表的唯一约束/索引、计数默认值，以及新增表和新增列是否全部带中文 COMMENT。

### 2. domain

2. `LikeTargetType`、`FavoriteTargetType`：核对目标类型与接口枚举契约；点赞仅允许 POST/ARTICLE，收藏另含 PRODUCT。

### 3. application

3. `InteractionService`：核对目标存在性校验、关系唯一约束防重、插入/删除 affected rows 与原子计数的配对、计数不回负、级联删除与本人批查。
4. `MeService`：核对所有查询以 token userId 为边界、收藏先分页关系再按类型批量加载、删除内容后的防御性跳过，以及改密旧密码校验。
5. `CommunityService`：核对列表 `authorId` 过滤、当前用户视角批查、删除评论与互动关系同事务级联。
6. `ProductQueryService`：核对公开商品查询仍可匿名、计数始终返回、登录时只补当前用户收藏状态。

### 4. infrastructure

7. `ContentLikeDO/Mapper`、`FavoriteDO/Mapper`：核对关系表字段映射、`ON CONFLICT DO NOTHING`、目标删除条件与获赞统计 join。
8. `PostDO/Mapper`、`ArticleDO/Mapper`、`ProductDO/Mapper`：核对新增计数映射以及 `GREATEST(..., 0)` 原子递减。
9. `ProductPageRow`、`ProductPageQuery.xml`：核对商品分页投影与构造参数顺序，确认原有筛选/分页字段没有改名。
10. `UserDO`、`UserMapper`：核对资料列映射、局部更新语义和密码只写哈希。

### 5. web

11. `InteractionDtos`、`InteractionController`：核对请求体枚举、响应状态/计数字段和默认鉴权。
12. `MeDtos`、`MeController`：核对 `/api/me/*` 参数校验、分页参数、`targetType/category` 可选过滤和当前 principal 注入。
13. `CommunityDtos`、`CommunityController`：核对既有公开 GET 保持可用，仅追加可选 `authorId` 与响应字段。
14. `ProductDtos`、`ProductController`：核对商品响应只追加字段，匿名 `isFavorited=false`，登录用户按关系返回。
15. `GlobalExceptionHandler`：核对非法枚举/不可读 JSON 返回 HTTP 400 `VALIDATION_ERROR`，不改变业务错误 200+code 规则。

### 6. 测试

16. `InteractionIntegrationTest`：按测试方法顺序核对关系切换、视角字段、本人隔离、批量收藏展示、级联清理、未登录 401、目标不存在和非法枚举 400。

### 7. shared/api-client 与页面组件

17. 本轮无前端文件，核对点是确认前端零改动和后端新增字段向后兼容，后续前端轮再消费 `/api/me/*` 与互动字段。

## 三、与任务书/上一轮的行为差异与兼容影响

- 数据库只新增 V12；V1–V11 未改。V12 在测试上下文迁移 `jiyu_test`，dev 启动迁移 `jiyu`，两库最终均为 V12。
- `sys_user` 仅增加 `avatar_url`、`bio`；`post/article/product` 仅追加计数列，默认 0，历史数据可直接读取。
- 新增 `content_like`、`favorite` 关系表，目标不建数据库外键，由应用层校验目标存在并在社区内容物理删除事务中级联清理。
- 社区/商品既有响应字段和公开 GET 路径保留，只在响应末尾追加互动字段；匿名视角状态为 false，计数仍返回。社区列表新增可选 `authorId`，不传时行为保持原列表。
- `/api/likes/toggle`、`/api/favorites/toggle` 和 `/api/me/*` 没有加入 SecurityConfig 放行清单，默认要求登录；既有商品/社区 GET 放行策略保留。
- 计数写入与关系变化在同一事务中，唯一约束防止同一用户同一目标重复关系；删除关系仅在 affected=1 时递减，数据库原子递减以 0 为下界。
- 本轮没有新增依赖；前端 shared、api-client、页面与 `prototypes/v1` 均未改动。
- “toggle 幂等”按现有无 desired-state/idempotencyKey 接口解释为关系唯一防重与 affected-row 计数幂等：同一关系的重复插入不会重复加计数；端点下一次调用仍是显式取消操作，取消后再调用为重新建立关系。若评审要求网络重试级幂等，需要下一轮补充请求幂等键或明确 desired state，当前接口契约没有该输入。

## 四、自动化验证

### 命令与结果

- `mvn -q spotless:apply`：执行完成，统一本轮 Java 格式。
- `mvn -q verify`（工作目录 `app/backend`）：成功。
- 测试总计 27 个：
  - `AuthIntegrationTest` 5
  - `CartIntegrationTest` 2
  - `GlobalExceptionHandlerTest` 3
  - `CommunityIntegrationTest` 3
  - `InteractionIntegrationTest` 3
  - `AdminOrderIntegrationTest` 3
  - `OrderIntegrationTest` 5
  - `ProductIntegrationTest` 1
  - `UserMapperIntegrationTest` 2
  - failures/errors/skipped 均为 0。
- Flyway 测试日志：`jiyu_test` 校验 12 个迁移，当前 schema version 12。
- Flyway dev 日志：`jiyu` 从 version 11 应用 `12 - add interaction and personal data`，最终为 v12。

### 手动验证步骤与结果

本轮未执行浏览器或 curl 手测，以下步骤待评审/所有者执行并记录实际响应：

1. 登录用户分别对动态、文章执行点赞→取消→再次点赞；对动态、文章、商品执行收藏→取消，并核对返回状态、计数及重复请求时计数不重复增加。
2. 以登录用户访问 `/api/posts`、`/api/articles`、`/api/products` 及对应详情，核对本人 `isLiked/isFavorited` 和计数；匿名访问核对状态均为 false。
3. 访问 `/api/me/profile`，PATCH 资料；用错误旧密码和弱新密码验证错误码，再用正确密码修改并重新登录验证旧密码失效。
4. 访问 `/api/me/posts`、`/api/me/articles`、`/api/me/favorites`（分别筛选三类）和 `/api/me/stats`，核对只返回当前用户数据、收藏顺序和统计。
5. 删除本人动态/文章后，核对对应 `content_like`/`favorite` 行被清理；未登录调用互动与 `/api/me/*` 应为 401，非法枚举应为 400。

## 五、偏差与已知留白

- 任务书要求的浏览器/HTTP 手动验收尚未执行，本轮只完成 MockMvc 集成验证与 Flyway 启动迁移记录。
- 本轮没有前端个人中心、点赞收藏按钮、API client 或类型扩展；这是任务书明确的前端零改动边界，不是遗漏实现。
- 修改密码后没有服务端批量吊销既有 refresh token；现有任务书已将其列为后续安全项，接口注释要求前端清会话重新登录。
- 未实现评论点赞、公开他人主页、头像文件上传、改邮箱、忘记密码以及互动通知等任务书红线/后续项。
- 当前 toggle 请求没有 request id 或 desired state 字段，因此无法区分“重复网络重试”与“用户再次点击取消”；当前实现保证关系唯一、计数原子且不回负。若产品要求网络重试绝对幂等，需另立接口契约后补充。
- 计数关系依赖现有数据与应用事务保持同步；V12 对历史行以 0 初始化，未做历史关系回填，因为关系表为本轮新建且没有既有互动数据。

