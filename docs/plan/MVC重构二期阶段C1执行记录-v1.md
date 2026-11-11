# MVC 重构二期阶段 C1 执行记录 v1

> 日期：2026-11-10。基线 HEAD `331f24d`。阶段 A/B1/B2/B3 已审核，既有 129 条测试及其工作区改动继续保留。本轮仅处理媒体管理端 SQL 分页与孤儿判定下推，不进入其他 C 项，不提交或推送；本记录不自评审核通过。

## 1. 完整文件清单与阅读顺序

1. `app/backend/src/main/java/com/jiyu/media/mapper/MediaFileMapper.java`：新增 selectAdminPage、countAdmin、selectOrphansBefore 及共享引用/筛选 SQL 片段；先核对引用谓词、删除过滤、时间边界、排序和绑定参数。此文件已有前轮未提交修改，原 selectActive 排序和其他方法保留。
2. `app/backend/src/main/java/com/jiyu/media/service/MediaService.java`：先 count 再分页，仅装配当页引用和作者；孤儿计数和 GC 候选下推。检查 cleanupOrphans 的独立事务与文件删除顺序没有变化。
3. `app/backend/src/test/java/com/jiyu/media/MediaIntegrationTest.java`：保留前轮测试，新增分页组合和 GC cutoff 两个测试；按新 orphanCount 口径补充断言。
4. `app/backend/src/test/java/com/jiyu/media/MediaAdminPaginationTest.java`：新增两个 Mockito 测试，验证只查询当前页 ID/作者及空页零附加查询，无 selectActive 全量装配。
5. 本文：范围、前后行为、证据与风险。

无新增 XML、POM 依赖、HTTP/DTO 字段、数据库结构、应用配置或前端修改；其他既有未提交文件、用户资产、评审结论均不覆盖，暂存区保持为空。

## 2. 分页前后对比

| 范围 | 原实现 | C1 实现 |
| --- | --- | --- |
| 管理列表 | selectActive 全量加载，引用/作者全量批查，内存 filter/sort/subList | countAdmin 相同条件取 total，再 selectAdminPage LIMIT/OFFSET，引用/作者仅查本页 |
| 空页 | 仍装配全量引用与作者 | 保留 count/page 两次 SQL，无引用和作者 SQL |
| 孤儿计数 | 全量活跃媒体与引用集合，统计宽限期前孤儿 | countAdmin(null,true)，统计全部活跃孤儿，与 orphan=true 列表 total 一致 |
| GC 候选 | 全量活跃媒体与引用集合，内存筛选 | selectOrphansBefore(cutoff)，SQL 严格 created_at < cutoff 且无引用 |

读取源码确认原 listAdmin 的 orphan filter 实际在 subList 之前；本次保持“筛选后分页与 total”语义，只将筛选下推 SQL，没有声称修复了不存在的先分页后过滤路径。

默认/其他 sort：created_at DESC,id DESC；created_asc：created_at ASC,id ASC（本轮明确指定的同时间 ID 顺序；旧内存 createdAt 稳定排序会继承原列表同时间 ID DESC，本轮按要求统一为 ASC）。offset 使用 long 乘法，避免分页整型乘积溢出。SQL 排序采用 choose 固定分支，无动态 SQL 字符串插值。

orphanCount 按任务改为全部孤儿，预览数可能大于实际可清理数；GC 宽限期不变。原 GC 测试的 orphanCount=1 断言保留到清理后，新增清理前为 2（fresh+old）的断言；原有测试方法和其余断言均保留，未以 skip 或删除业务测试绕过变化。

## 3. SQL 引用谓词一致性

共享 REFERENCED 是三个 EXISTS 的 OR；orphan=true 使用 NOT(三个 EXISTS 的 OR)，等价于 softDeleteIfOrphan 的三个 NOT EXISTS 的 AND；orphan=false 使用任一 EXISTS。countAdmin 和 selectAdminPage 复用 ADMIN_WHERE，保证相同过滤。

| 引用表 | 精确谓词 |
| --- | --- |
| post | `p.images::text ~ ('/api/media/' || m.id || '([^0-9]|$)') OR p.video_url = CONCAT('/api/media/', m.id)` |
| article | `a.cover_url = CONCAT('/api/media/', m.id) OR a.content::text ~ ('/api/media/' || m.id || '([^0-9]|$)')` |
| sys_user | `u.avatar_url = CONCAT('/api/media/', m.id)` |

与现有 countReferences/softDeleteIfOrphan 的字段、OR 关系及数字尾边界一致，article.content 是文本字段，显式 ::text 不改变现有正则语义。未新增可见性/状态过滤，隐藏内容仍参与引用保护；80060 不是 8006 的引用。所有查询排除 deleted_at 非空媒体；GC 另要求严格早于 cutoff，等于或晚于 cutoff 均排除。

cleanupOrphans 逐条 softDeleteIfOrphan、REQUIRES_NEW 独立提交后再文件删除的循环保持原样，避免快照后新增引用误删；物理删除失败的残留日志保持。selectActive 保留原返回语义及排序。权限、上传、Range、引用保护和软删入口均未变。

## 4. 测试来源与覆盖

- `adminPaginationFiltersBeforeLimitAndCountsAllMatchingRows`：8 条活跃媒体，类型混合，五种引用字段覆盖（post 图片/视频、article 封面/正文、用户头像），含隐藏内容、数字边界和软删行。type 三档 × orphan 三档 × sort 三档 × size(2/3) × page(1/2/9)，共 162 次管理端 MockMvc 请求，逐项核对 total、items 数量与 ID 顺序、orphan、作者名。全部 orphan total 与 orphanCount 均为 3。
- `gcCandidatesUseStrictCutoffAndSameReferencePredicates`：仅宽限期前无引用行入选，恰好 cutoff、cutoff 后及已引用行均不返回。
- `onlyPageRowsAreEnrichedWithoutLoadingAllActiveMedia`：计数 101，只返回当前页行，验证 count→page→本页引用→本页作者顺序及 verifyNoMoreInteractions，禁止全量加载。
- `emptyPageDoesNotQueryReferencesOrOwners`：越界空页保留 total，没有额外作者/引用查询。
- 原媒体集成覆盖继续执行：上传、格式/大小、认证、Range、路径穿越、引用数字边界、GC 宽限期/幂等、快照后引用保护及物理删除失败残留。原测试范围加本轮 4 个测试，不把迭代请求数当作独立 JUnit 测试数。

## 5. 命令与真实结果

环境：Windows/PowerShell、Java 21、现有 Maven 与依赖；test profile 使用本机 PostgreSQL 18.6 的 jiyu_test，Flyway 校验 25 份迁移且无需迁移。测试文件使用 JUnit 临时媒体目录；未启动容器、未改 ACL/settings/依赖。

- `mvn -q -f app/backend/pom.xml -Dtest=MediaIntegrationTest,MediaAdminPaginationTest test`：exit 0；20 tests/0 failures/0 errors/0 skipped（MediaIntegrationTest 18，MediaAdminPaginationTest 2）。本轮未出现 Surefire 权限阻塞。
- 最终 `mvn -q -f app/backend/pom.xml clean verify`：exit 0；25 份 Surefire 报告，133 tests/0 failures/0 errors/0 skipped（原 129 个测试方法 + 本轮 4 个）。日志仅置于系统临时目录，不纳入文档或提交。
- `git diff --check`：exit 0，仅既有 LF/CRLF 提示。

## 6. 风险与未验证项

- 引用正则 `images::text` / `content::text` 无法利用普通 B-tree 索引；EXISTS 下推减少应用层内存与全量返回，但 count 与页面仍可能扫描大量内容。本轮不增索引、不改结构，不宣称生产性能已量化达标。
- count 与 select 在独立语句快照下，并发写入可能造成短暂 total/items 或引用状态差异；沿用现有读取隔离，未新增锁或改变事务。删除仍由原条件软删重新判断保护。
- GC 候选仍一次返回所有符合宽限期的孤儿，未做其他 C 项的流式或分块清理。
- 未运行生产媒体/真实浏览器或负载基准，本轮证据为集成 SQL/MockMvc 与现有依赖 Mockito 调用验证。完成后停止，交 Claude 审核。

## 7. 最终 clean verify 测试分布

来源：本轮 clean 后生成的 app/backend/target/surefire-reports/TEST-*.xml（target 不入库）。

| 测试类 | tests | failures | errors | skipped |
| --- | ---: | ---: | ---: | ---: |
| com.jiyu.account.AccountIntegrationTest | 5 | 0 | 0 | 0 |
| com.jiyu.admin.AdminUserIntegrationTest | 3 | 0 | 0 | 0 |
| com.jiyu.ai.AiConfigurationGuardTest | 1 | 0 | 0 | 0 |
| com.jiyu.ai.AiIntegrationTest | 25 | 0 | 0 | 0 |
| com.jiyu.architecture.MvcArchitectureTest | 5 | 0 | 0 | 0 |
| com.jiyu.auth.AdminAccountInitializerTest | 1 | 0 | 0 | 0 |
| com.jiyu.auth.AuthIntegrationTest | 9 | 0 | 0 | 0 |
| com.jiyu.auth.store.AuthRedisKeysTest | 1 | 0 | 0 | 0 |
| com.jiyu.auth.store.InMemoryAuthStoreConcurrencyTest | 2 | 0 | 0 | 0 |
| com.jiyu.cart.CartConcurrencyIntegrationTest | 1 | 0 | 0 | 0 |
| com.jiyu.cart.CartIntegrationTest | 3 | 0 | 0 | 0 |
| com.jiyu.common.security.JwtTokenProviderTest | 6 | 0 | 0 | 0 |
| com.jiyu.common.web.GlobalExceptionHandlerTest | 6 | 0 | 0 | 0 |
| com.jiyu.community.AdminContentIntegrationTest | 2 | 0 | 0 | 0 |
| com.jiyu.community.CommunityIntegrationTest | 7 | 0 | 0 | 0 |
| com.jiyu.community.ContentAuthorResolverTest | 1 | 0 | 0 | 0 |
| com.jiyu.intent.PurchaseIntentIntegrationTest | 4 | 0 | 0 | 0 |
| com.jiyu.interaction.InteractionIntegrationTest | 8 | 0 | 0 | 0 |
| com.jiyu.media.MediaAdminPaginationTest | 2 | 0 | 0 | 0 |
| com.jiyu.media.MediaIntegrationTest | 18 | 0 | 0 | 0 |
| com.jiyu.order.AdminOrderIntegrationTest | 3 | 0 | 0 | 0 |
| com.jiyu.order.OrderIntegrationTest | 11 | 0 | 0 | 0 |
| com.jiyu.product.AdminProductIntegrationTest | 4 | 0 | 0 | 0 |
| com.jiyu.product.ProductIntegrationTest | 3 | 0 | 0 | 0 |
| com.jiyu.user.mapper.UserMapperIntegrationTest | 2 | 0 | 0 | 0 |

合计：133/0/0/0。既有 GC 物理删除失败用例的 DirectoryNotEmptyException 为预期残留日志；该用例通过。
