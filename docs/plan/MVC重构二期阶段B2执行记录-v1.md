# MVC 重构二期阶段 B2 执行记录 v1

> 日期：2026-11-10。仅执行 B2，保留阶段 A/B1 已审核的未提交改动及全部未跟踪资产。基线 HEAD 为 `331f24d`；本文仅记录执行事实，审核结论由 Claude 给出。不进入 AI 拆分或阶段 C，不提交或推送。

## 1. 职责映射与调用方

拆分基于本轮开始时的 426 行 `CommunityService`，不是回退至 Git HEAD 的旧实现。

| 原职责 | 新归属 | 保留点 |
| --- | --- | --- |
| listPosts/postDetail/createPost/updatePost/updateHelpStatus/deletePost/deletePostCascade | PostService | 原签名、readOnly/默认 REQUIRED 事务、可见性、计数、图片读写、错误码 |
| listArticles/articleDetail/createArticle/updateArticle/deleteArticle/deleteArticleCascade | ArticleService | 原签名、事务、分类/作者过滤、正文及可见性 |
| listComments/createComment/deleteComment/deleteCommentCascade/ensureTarget | CommentService | ensureTarget 仍为 private；目标/父评论可见性、回复层级及删除顺序 |
| authors/author | ContentAuthorResolver（@Component） | 空集合不查 SQL，去重后一次 selectBatchIds，缺失用户返回原 id/unknown/未知用户，单条仍 selectById |

- 动态/文章删除仍依次清理评论、互动关系、目标内容；评论删除仍先删直接子回复再删父评论。没有将直接 Mapper 调用改成跨服务调用。
- 原 public 方法名、参数、返回类型及事务注解原样保留；内部自调用仍为原行为，后台级联调用继续经 Spring 代理加入原事务。
- CommunityController 注入三个服务，各 HTTP 方法只替换服务接收者，路由/HTTP/参数和返回 DTO 不变。
- AdminContentService 注入三个服务调用对应级联删除，统一通过 resolver 加载列表/单条作者。
- MeService 注入 PostService/ArticleService，保留本人列表的参数和身份范围。
- 新服务只依赖 Mapper、resolver 和原 InteractionService；InteractionService 不依赖新服务，没有形成跨服务循环。
- `rg -n 'CommunityService|communityService' app/backend/src` 无匹配；删除前检查没有测试或其他代码直接依赖原服务。

## 2. 完整文件清单（本轮 12 个路径）

以下主代码路径均以 `app/backend/src/main/java/com/jiyu/` 为前缀：

| 操作 | 路径 | 内容 |
| --- | --- | --- |
| 删除 | community/service/CommunityService.java | 原方法分别迁入三个服务与作者 resolver |
| 新增 | community/service/PostService.java | 动态与图片专属助手、级联删除 |
| 新增 | community/service/ArticleService.java | 文章专属逻辑及级联删除 |
| 新增 | community/service/CommentService.java | 评论及目标验证逻辑 |
| 新增 | community/service/ContentAuthorResolver.java | 唯一作者加载实现 |
| 修改 | community/service/AdminContentService.java | 三个级联调用及作者统一查询 |
| 修改 | community/controller/CommunityController.java | 三个服务注入/转发 |
| 修改 | interaction/service/MeService.java | 本人动态/文章列表转发 |
| 修改 | media/mapper/MediaFileMapper.java | selectActive 唯一 SQL 行补 id DESC |

测试及文档完整路径：

- 新增 `app/backend/src/test/java/com/jiyu/community/ContentAuthorResolverTest.java`：一次去重查询、已知/未知作者响应、空集合不查询。
- 修改 `app/backend/src/test/java/com/jiyu/media/MediaIntegrationTest.java`：仅新增 `activeMediaWithSameCreatedAtSortsByIdDescending`，使用测试库中相同 created_at 的两行验证 id 倒序；原断言保留。
- 新增 `docs/plan/MVC重构二期阶段B2执行记录-v1.md`：本记录。

既有 A/B1 文件、评审记录、docs 入口的并存更新、http-client.env.json、tmp、设计资料和其他未跟踪资产保持原样；不是本轮修改清单。未修改 DTO、Redis、权限、库存、AI、数据库结构或前端。

## 3. 媒体排序与测试来源

`MediaFileMapper.selectActive()` 由 `ORDER BY created_at DESC` 改为 `ORDER BY created_at DESC, id DESC`，仅这一行 SQL 调整。它消除同一时刻插入行的顺序不确定性，针对 B1 审核记录中的媒体测试偶发失败；未改变过滤、分页、引用保护、GC 或其他媒体逻辑。

原 124 项测试及断言均保留，不另造重复 CRUD 用例：

- CommunityIntegrationTest：7 项，包含动态创建/读取/编辑/删除与评论级联、文章分类和评论校验、求助状态与所有者隔离、计数保持。
- AdminContentIntegrationTest：2 项，包含隐藏/恢复、隐藏父评论与回复隔离、评论和文章级联删除幂等、互动关系清理。
- InteractionIntegrationTest：8 项，包含本人动态/文章列表、权限、计数与并发转换。
- MediaIntegrationTest：由 15 增至 16 项，保留原媒体上传/Range/引用/GC/路径保护断言，新增相同时间排序断言。
- ContentAuthorResolverTest：新增 1 项，不依赖数据库，Mockito 验证去重集合只查询一次及空集合零调用，并检查未知用户回退。

## 4. 静态比对与命令结果

执行目录均为仓库根 `E:/projectfamily/web-project/robotdemo1`。

1. `mvn -q -f app/backend/pom.xml -DskipTests test-compile`：exit 0。
2. `mvn -q -f app/backend/pom.xml -Dtest=CommunityIntegrationTest,AdminContentIntegrationTest,InteractionIntegrationTest,MediaIntegrationTest,ContentAuthorResolverTest test`：exit 0；34 tests、0 failures、0 errors、0 skipped。分布见上节，来自本次 Surefire XML。
3. `mvn -q -f app/backend/pom.xml clean verify`：结果见本记录末尾最终验证小节。
4. `git diff --check`：exit 0，仅既有 LF/CRLF 提示。
5. 原 CommunityService 与新三个服务按方法比对，去除作者调用的 receiver 差异后，原业务方法体、public 签名和事务注解匹配；Controller/MeService 方法体仅服务接收者变化。媒体 Mapper 与本轮开始快照相比只变化预定排序行。

原始运行日志只存本机临时目录 `jiyu-b2-targeted.log`、`jiyu-b2-clean-verify.log`，不入仓库；运行结果以 XML 报告为准，不以日志里的预期异常堆栈判断用例失败。

## 5. 推荐阅读顺序、风险和未验证项

1. 本记录职责映射及完整文件清单：先区分 B2 增量和 A/B1 既有改动。
2. ContentAuthorResolver/ContentAuthorResolverTest：看空集合、去重和 unknown 回退。
3. PostService、ArticleService、CommentService：对照方法签名、事务注解、可见性和级联顺序。
4. AdminContentService、CommunityController、MeService：看调用方接线及无循环依赖。
5. MediaFileMapper 与媒体排序测试：看同时间 tie-break，其他 SQL 保持。
6. 现有社区、后台内容、互动、媒体测试和最终 Surefire 报告：核对实际覆盖。

未做浏览器、真实 Redis、真实模型、性能规模或生产文件环境验证；本轮作者测试验证查询次数和去重集合，不宣称完成规模性能评测。没有改事务传播、SQL 过滤、计数或错误码，也没有新增评论更新接口。完成后停止，交 Claude 审核。

## 6. 最终验证结果

`mvn -q -f app/backend/pom.xml clean verify` 本次 exit 0；24 份 Surefire XML 合计 **126 tests、0 failures、0 errors、0 skipped**。本轮环境没有复现此前 Surefire 权限阻塞，未改 ACL、Maven settings、依赖或服务环境。

| 测试类 | 用例数 |
| --- | ---: |
| AccountIntegrationTest | 5 |
| AdminUserIntegrationTest | 3 |
| AiConfigurationGuardTest | 1 |
| AiIntegrationTest | 22 |
| MvcArchitectureTest | 5 |
| AdminAccountInitializerTest | 1 |
| AuthIntegrationTest | 9 |
| AuthRedisKeysTest | 1 |
| InMemoryAuthStoreConcurrencyTest | 2 |
| CartConcurrencyIntegrationTest | 1 |
| CartIntegrationTest | 3 |
| JwtTokenProviderTest | 6 |
| GlobalExceptionHandlerTest | 6 |
| AdminContentIntegrationTest | 2 |
| CommunityIntegrationTest | 7 |
| ContentAuthorResolverTest | 1 |
| PurchaseIntentIntegrationTest | 4 |
| InteractionIntegrationTest | 8 |
| MediaIntegrationTest | 16 |
| AdminOrderIntegrationTest | 3 |
| OrderIntegrationTest | 11 |
| AdminProductIntegrationTest | 4 |
| ProductIntegrationTest | 3 |
| UserMapperIntegrationTest | 2 |

原 124 项保留，本轮仅新增 2 个测试方法。未 stage/commit/push，最终审核结论待 Claude。
