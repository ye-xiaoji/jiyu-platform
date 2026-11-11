# MVC 重构二期阶段 E1 执行记录 v1

> 2026-11-11。基线 `06f7d58`，仅实施 C3 剩余的媒体引用关系表。未进入跨模块边界治理，未 commit/push。本文是执行事实，等待 Claude 审核。

## 1. 完整文件清单与阅读顺序

按依赖顺序阅读，以下为本轮全部变更（路径基于仓库根）：

| 文件 | 变更与阅读要点 |
| --- | --- |
| `app/backend/src/main/resources/db/migration/V27__create_media_reference.sql` | 新增关系表、中文注释、两索引、唯一键/check 和历史回填 |
| `app/backend/src/main/java/com/jiyu/media/projection/MediaReferenceCountRow.java` | 新增当前页关系计数投影；与展示目标是否存在分离 |
| `app/backend/src/main/java/com/jiyu/media/mapper/MediaReferenceMapper.java` | 新增 delete/insertIgnore/计数/存在/批量详情/批量计数 |
| `app/backend/src/main/java/com/jiyu/media/mapper/MediaFileMapper.java` | 分页/count/orphan/条件软删统一使用关系表；删除原跨目标正则扫描 |
| `app/backend/src/main/java/com/jiyu/media/service/MediaReferenceService.java` | 同事务先删再去重写入；数字边界与精确 URL |
| `app/backend/src/main/java/com/jiyu/community/service/PostService.java` | 创建/编辑同步，级联删除清理 |
| `app/backend/src/main/java/com/jiyu/community/service/ArticleService.java` | 创建/编辑同步，级联删除清理 |
| `app/backend/src/main/java/com/jiyu/interaction/service/MeService.java` | 头像更新同步；null 保留旧头像，空串清空 |
| `app/backend/src/main/java/com/jiyu/media/service/MediaService.java` | 删除保护/详情走新 Mapper；当前页批量计数，GC 顺序不改 |
| `app/backend/src/test/java/com/jiyu/media/MediaAdminPaginationTest.java` | 同步新增 Mapper 注入和查询次数/顺序断言 |
| `app/backend/src/test/java/com/jiyu/media/MediaIntegrationTest.java` | JDBC 夹具同步引用；API、回填、头像、悬挂引用新增回归 |
| `app/backend/src/test/java/com/jiyu/media/MediaReferenceServiceTest.java` | 新增两项提取/去重/精确 URL 单元测试 |
| `app/backend/src/test/java/com/jiyu/database/SchemaHardeningIntegrationTest.java` | 保留版本断言，期望及方法名从 V26 更新到 V27 |
| `docs/plan/MVC重构二期阶段E1执行记录-v1.md` | 本执行记录 |

未修改 HTTP/DTO、权限、Redis、库存、AI、POM、前端或历史迁移。既有未跟踪资产（环境文件、设计文档、walkthrough、前端计划、tmp 等）保留。日志仅在未跟踪 tmp 中，不纳入成果提交。

## 2. 关系表与回填

`media_reference`：identity BIGINT 主键 id；media_id BIGINT、target_type VARCHAR(16)、target_id BIGINT 均非空；created_at TIMESTAMPTZ 非空默认当前时间。唯一键 `(media_id,target_type,target_id)`；check 限制 POST/ARTICLE/USER；索引分别为 media_id 和 `(target_type,target_id)`。表及全部六列有中文 COMMENT，无外键。

V27 使用下列原谓词回填，未加媒体软删或目标可见性过滤：

```sql
INSERT INTO media_reference (media_id, target_type, target_id)
SELECT m.id, 'POST', p.id FROM media_file m CROSS JOIN post p
WHERE p.images::text ~ ('/api/media/' || m.id || '([^0-9]|$)')
   OR p.video_url = CONCAT('/api/media/', m.id)
UNION ALL
SELECT m.id, 'ARTICLE', a.id FROM media_file m CROSS JOIN article a
WHERE a.cover_url = CONCAT('/api/media/', m.id)
   OR a.content ~ ('/api/media/' || m.id || '([^0-9]|$)')
UNION ALL
SELECT m.id, 'USER', u.id FROM media_file m CROSS JOIN sys_user u
WHERE u.avatar_url = CONCAT('/api/media/', m.id)
ON CONFLICT DO NOTHING;
```

测试库 Flyway 从 26 成功迁到 27；新增回归重放此 INSERT，验证隐藏动态/已软删媒体仍回填、重复引用仅一行、8001 类前缀不会误匹配更长编号及幂等重放。主库本轮未启动或迁移，两库版本一致性仍待部署前核对，不宣称已同步。

## 3. 写入路径覆盖证明

| 写入路径 | 维护位置/证据 |
| --- | --- |
| PostService.createPost | insertCommunityPost 取得 id 后 syncPost，同一 @Transactional |
| PostService.updatePost | 条件更新成功后 syncPost，同一 @Transactional；图片与视频互斥校验保持 |
| PostService.deletePost | 本人/可见性校验后复用 deletePostCascade |
| PostService.deletePostCascade | 评论/互动清理后 clear POST，再 deleteById，同一事务 |
| ArticleService.createArticle | insert 取得 id 后 syncArticle，采用实际保存的 cover/content |
| ArticleService.updateArticle | 条件更新成功后 syncArticle，blankToNull 规则不改 |
| ArticleService.deleteArticle / deleteArticleCascade | 复用级联方法，clear ARTICLE 后删除；同一事务 |
| AdminContentService.deletePost/deleteArticle | 既有实现分别委托上述级联方法，无绕开清理的独立删除 SQL，故无需改文件 |
| MeService.updateProfile | 唯一更新 avatar_url 的 userMapper.updateProfile 后同步实际头像；null 保留旧值、空串清空 |
| 隐藏/恢复与求助状态修改 | 不同步、不删除关系，隐藏仍算引用 |

源码检索 post/article 的实体 deleteById、用户头像 updateProfile/avatar_url 未见其他生产写入旁路；不扩大为未来所有直连 SQL 写入都受自动维护保证。

sync 方法为 @Transactional（默认 REQUIRED），加入调用侧事务；先 deleteByTarget，再对 Set 去重后的编号逐项 insertIgnore ON CONFLICT，不拆事务。图片/正文提取 `/api/media/([0-9]+)(?![0-9])`；视频/封面/头像仍只接受完整 `/api/media/id`，保持旧等号语义。前导零、超 BIGINT 数字不映射成其他编号；不新增媒体合法性/权限校验。

## 4. 读取与 GC 切换

- MediaFileMapper 的 REFERENCED 为 `EXISTS (SELECT 1 FROM media_reference r WHERE r.media_id=m.id)`；分页与 count 使用同一个 WHERE，类型过滤、排序和 limit/offset 不变。
- selectOrphansBefore 保持严格 `created_at < cutoff`，软删过滤、排序和宽限期配置不变。
- softDeleteIfOrphan 在条件 UPDATE 中重查关系表；cleanupOrphans 保持候选→独立事务条件软删提交→物理删除顺序，失败磁盘残留记录不变。
- 媒体主动删除的 countReferences 改走关系表；批量 references 通过 INNER JOIN post/article/sys_user 返回原 type/targetId/title/url。动态标题压缩、文章标题、/posts/id、/articles/id、/me 和绝对 URL 规则保持。
- 为避免悬挂引用造成分页筛选与行内 orphan 不一致，额外按当前页批量查询关系计数；referenceCount/orphan 按表判定，详情不下发不存在目标。无逐媒体 N+1 计数，空页不查详情/计数/作者。
- 静态扫描 `images::text.*~|content(::text)? ~`：生产 Java 无匹配，仅 V27 历史回填保留原正则。

## 5. 测试证据（执行环境与覆盖）

环境：Windows PowerShell、Java 21、现有 Maven/依赖、PostgreSQL 18.6 localhost 的 jiyu_test、test profile；MockMvc/JUnit 临时媒体目录。未安装依赖/浏览器，未启容器，不修改 ACL/settings/仓库配置；本轮没有 Surefire 权限阻塞。

命令：

```text
mvn -q -f app/backend/pom.xml -DskipTests test-compile
mvn -q -f app/backend/pom.xml -Dtest=MediaIntegrationTest,MediaAdminPaginationTest,MediaReferenceServiceTest,CommunityIntegrationTest,AdminContentIntegrationTest,InteractionIntegrationTest,AccountIntegrationTest test
mvn -q -f app/backend/pom.xml clean verify
```

- 编译 exit 0。
- 更新后的定向回归 exit 0：47 tests，媒体集成 21、媒体分页 2、引用服务 2、社区 7、管理员内容 2、互动 8、账号 5；此时尚未加入后续头像 API 测试。
- 首次最终 clean verify：145/1/0/0，唯一失败为已有 schema 测试固定期待 V26。保留该断言并更新到 V27，未删断言或 skip。
- 修正版本断言后的最终 clean verify 结果见末尾补充。
- 原 139 项保留，新增 6 项：API 动态/文章引用创建替换删除、V27 回填幂等/隐藏软删、悬挂目标保护、头像 API 的保留与清空、提取去重/数字边界、精确 URL/内容差异。旧媒体 JDBC 插入 post/article helper 在插入后同步；直接更新图片、视频、封面、头像后也同步。
- 既有媒体回归继续覆盖隐藏引用、过期孤儿 GC/宽限期/幂等、快照后新增引用保护、8006/80060 边界、分页 orphan/references/total、文件 Range 和权限；未将 MockMvc 宣称为浏览器实测。
- `git diff --check` exit 0。测试报告在 target/surefire-reports；完整本地日志 tmp/E1-targeted.log、tmp/E1-clean-verify.log、tmp/E1-clean-verify-final.log 不作为交付文件，不复制日志中的临时认证材料。

## 6. 风险、补偿与待验

1. 漏维护：直连 SQL/未来新路径绕过 sync 会使引用表漏记录。补偿应先暂停 GC，在维护窗口核对原谓词与关系表差集，按目标重建关系；新增写入路径必须同事务调用 sync。不能仅继续 GC 等待自然修复。
2. 悬挂引用：无外键，手工删目标/媒体可能留下关系。INNER JOIN 不展示不存在目标，但关系计数仍保守保护；经核对目标确实不存在后按 target 清理，禁止以隐藏状态判定悬挂。
3. 回填成本/失败：V27 的一次性 cross join 扫描可能在大库耗时，应在部署前备份并预估锁和扫描时间，停止旧版本写入及 GC 后执行。Flyway 默认 PostgreSQL 事务迁移，失败应回滚新增表/回填；本轮没有故意注入 DDL 失败，实际失败回滚待演练，不改历史迁移或盲目 repair。
4. 运行补偿：回填 INSERT 可幂等补漏，但不能清掉过时关系；完整修复需在隔离写入条件下按目标 clear+sync 并核对差集。不要在仍有写入时无锁全表重建。
5. 并发：写入随目标实体更新行锁串行并加入内容事务；GC 保留原条件 UPDATE 的语句快照语义，已提交引用可保护。不宣称实现了“引用在 GC 条件 UPDATE 快照之后才提交”的新跨事务串行化协议；真实高并发交错与生产量回填仍待独立验证。
6. 主库尚未执行 V27，生产数据回填时长/数量、两库版本同步、真实部署媒体与浏览器尚待验。本轮不启动共享服务或处理未跟踪资产。

执行结束后停止，交 Claude 审核；不自评审核通过，不进入后续边界治理，不 commit/push。

## 7. 最终验证补充

修正 Flyway 版本断言后再次执行 `mvn -q -f app/backend/pom.xml clean verify`：**exit 0，27 份报告，145 tests / 0 failures / 0 errors / 0 skipped**。

| 测试类 | 数量 |
| --- | --- |
| `com.jiyu.account.AccountIntegrationTest` | 5 |
| `com.jiyu.admin.AdminUserIntegrationTest` | 3 |
| `com.jiyu.ai.AiConfigurationGuardTest` | 1 |
| `com.jiyu.ai.AiIntegrationTest` | 25 |
| `com.jiyu.architecture.MvcArchitectureTest` | 5 |
| `com.jiyu.auth.AdminAccountInitializerTest` | 1 |
| `com.jiyu.auth.AuthIntegrationTest` | 9 |
| `com.jiyu.auth.store.AuthRedisKeysTest` | 1 |
| `com.jiyu.auth.store.InMemoryAuthStoreConcurrencyTest` | 2 |
| `com.jiyu.cart.CartConcurrencyIntegrationTest` | 1 |
| `com.jiyu.cart.CartIntegrationTest` | 3 |
| `com.jiyu.common.security.JwtTokenProviderTest` | 6 |
| `com.jiyu.common.web.GlobalExceptionHandlerTest` | 6 |
| `com.jiyu.community.AdminContentIntegrationTest` | 2 |
| `com.jiyu.community.CommunityIntegrationTest` | 7 |
| `com.jiyu.community.ContentAuthorResolverTest` | 1 |
| `com.jiyu.database.SchemaHardeningIntegrationTest` | 6 |
| `com.jiyu.intent.PurchaseIntentIntegrationTest` | 4 |
| `com.jiyu.interaction.InteractionIntegrationTest` | 8 |
| `com.jiyu.media.MediaAdminPaginationTest` | 2 |
| `com.jiyu.media.MediaIntegrationTest` | 22 |
| `com.jiyu.media.MediaReferenceServiceTest` | 2 |
| `com.jiyu.order.AdminOrderIntegrationTest` | 3 |
| `com.jiyu.order.OrderIntegrationTest` | 11 |
| `com.jiyu.product.AdminProductIntegrationTest` | 4 |
| `com.jiyu.product.ProductIntegrationTest` | 3 |
| `com.jiyu.user.mapper.UserMapperIntegrationTest` | 2 |

本轮全量结果含原 139 项及新增 6 项，全部零失败/错误/跳过。`git diff --check` exit 0；HEAD 保持 `06f7d58`，暂存区为空。仅测试库迁移至 V27，主库未迁移；无需或未执行项沿用 §6，不以自动化通过替代 Claude 审核。
