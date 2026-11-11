# MVC 重构二期阶段 A 执行记录 v1

> 日期：2026-11-10。基线 HEAD：`331f24dd2c67972d05df9cdb41d83b9b839cc287`，分支 `refactor/ddd-to-mvc`。只实施 A1–A6，未进入 B/C，未 commit/push。本文记录执行事实，结论由 Claude 审核。

## 1. 范围和依据

依据 `MVC重构二期方案-v1.md` 及本轮用户明确指令。A5 以本轮指令为准：不加 `SKIP LOCKED`，保留现有状态、时间条件、排序及 LIMIT 100，改为扫描无批量事务、逐单 TransactionTemplate 执行。未改方案原文或任何历史审核结论。

只读参考了 `E:/projectfamily/web-project/zhiguangall/zhiguang_be` 的 UserServiceImpl 等工程结构，沿用当前 Mapper/Service 职责，不复制依赖或配置。HTTP/DTO、权限、可见性、数据结构、Flyway、应用配置、POM、前端均未改动。既有未跟踪用户资产和 http-client.env.json 保留。

## 2. 每项修改及原因

| 项 | 原因与实现 |
| --- | --- |
| A1 | Product 收藏/销量、Post/Article 点赞/收藏原子 SQL 不再推进内容 version。销量仍保留 updated_at，其余计数不新增更新时间，减计数保留 GREATEST 下限；SQL 上方补中文说明。 |
| A2 | ProductSkuMapper.deductStock 删除 version 参数/条件，只按 id、库存下限和 ENABLED 条件原子扣减，仍递增 version/updated_at。回补用 LEAST 并传 MAX_STOCK。OrderService 0 行回读仍区分不足/禁用/缺行与库存充足却未更新的冲突。 |
| A3 | 新增 OrderItemQuantityRow 和 sumQuantities，按本页订单 IN 集合 GROUP BY SUM(quantity)；用户/管理列表各一次回填，空页直接返回空 Map，详情不变。 |
| A4 | CommunityService 和 AdminContentService 各三种列表 selectBatchIds 批量构造作者 Map，去重用户 ID、空页跳过查询，未知用户仍为 unknown/未知用户。详情仍走原单用户读取，不改 JSON 解析。 |
| A5 | cancelExpiredOrders 去掉 @Transactional，注入 TransactionTemplate 逐单取消和回补；取消条件 UPDATE 继续保证多实例最多一次成功回补，不增加扫描行锁或跨单长事务。 |
| A6 | 删除 VerificationCodeStore 及内存/Redis 实现的五个无生产调用方法、MediaStorage.read 及本地实现、FavoriteMapper/ContentLikeMapper 枚举 deleteByTarget 重载。保留 Raw 调用和原子校验 attempts 键。OrderService 99 统一 MAX_BUY_QTY；cart 已用常量，intent 无该硬编码。DTO @Max(99) 按不改 DTO 约束保持。 |

A6 调用扫描发现 find 有测试调用（无生产调用），因此将测试观察能力放入 `VerificationCodeTestAccess`，仅在测试源集反射读取内存验证码及有效期，原账号/认证断言保留。未扩大到阶段 B 的 Store 源集迁移。

## 3. 完整文件清单与阅读顺序

以下均相对仓库根，除两项新增源码及本执行记录外为修改。未删除整个文件，无 Flyway/XML/HTTP DTO 变动。

1. 先读 SQL 与汇总形状（A1/A2/A3）：
   - `app/backend/src/main/java/com/jiyu/product/mapper/ProductMapper.java`
   - `app/backend/src/main/java/com/jiyu/product/mapper/ProductSkuMapper.java`
   - `app/backend/src/main/java/com/jiyu/community/mapper/PostMapper.java`
   - `app/backend/src/main/java/com/jiyu/community/mapper/ArticleMapper.java`
   - `app/backend/src/main/java/com/jiyu/order/projection/OrderItemQuantityRow.java`（新增）
   - `app/backend/src/main/java/com/jiyu/order/mapper/OrderItemMapper.java`
2. 再读业务编排（A2–A5）：
   - `app/backend/src/main/java/com/jiyu/order/service/OrderService.java`
   - `app/backend/src/main/java/com/jiyu/community/service/CommunityService.java`
   - `app/backend/src/main/java/com/jiyu/community/service/AdminContentService.java`
3. 清理接口与实现（A6，核对原子校验和实际读取接口仍保留）：
   - `app/backend/src/main/java/com/jiyu/auth/store/VerificationCodeStore.java`
   - `app/backend/src/main/java/com/jiyu/auth/store/InMemoryVerificationCodeStore.java`
   - `app/backend/src/main/java/com/jiyu/auth/store/RedisVerificationCodeStore.java`
   - `app/backend/src/main/java/com/jiyu/media/storage/MediaStorage.java`
   - `app/backend/src/main/java/com/jiyu/media/storage/LocalMediaStorage.java`
   - `app/backend/src/main/java/com/jiyu/interaction/mapper/FavoriteMapper.java`
   - `app/backend/src/main/java/com/jiyu/interaction/mapper/ContentLikeMapper.java`
4. 回归测试（原断言不删减）：
   - `app/backend/src/test/java/com/jiyu/order/OrderIntegrationTest.java`：签名同步、充足库存但 0 行冲突原断言保留；新增改价穿插扣减成功、两单取消提交隔离/故障回滚/重试恰好回补、列表 SUM 回填及空页不发查询、库存上限共四项。
   - `app/backend/src/test/java/com/jiyu/product/AdminProductIntegrationTest.java`：新增收藏后 version 不变且管理员旧 version 推荐更新成功。
   - `app/backend/src/test/java/com/jiyu/interaction/InteractionIntegrationTest.java`：新增 POST/ARTICLE 点赞与收藏后 version 不变，旧 version 编辑对象仍可保存。
   - `app/backend/src/test/java/com/jiyu/auth/VerificationCodeTestAccess.java`（新增）：测试专用取码辅助。
   - `app/backend/src/test/java/com/jiyu/auth/AuthIntegrationTest.java`：取码调用同步，断言保留。
   - `app/backend/src/test/java/com/jiyu/account/AccountIntegrationTest.java`：取码调用同步，断言保留。
5. `docs/plan/MVC重构二期阶段A执行记录-v1.md`（本文件，新增）。

## 4. 命令、测试来源与结果

工作目录为仓库根；Maven 使用 `-f app/backend/pom.xml`。环境为 Java 21，Spring Boot 3.4.5，现有测试 profile 与本机 jiyu_test PostgreSQL 18.6，Flyway 校验 25 个迁移并确认无需迁移。未启动服务/容器、未改 ACL/settings/仓库、未提权或安装依赖，AI 使用原测试替身。

- `mvn -q -f app/backend/pom.xml -DskipTests compile`：exit 0。
- `mvn -q -f app/backend/pom.xml -DskipTests test-compile`：exit 0。
- 定向命令：`mvn -q -f app/backend/pom.xml '-Dtest=OrderIntegrationTest,AdminOrderIntegrationTest,AdminProductIntegrationTest,InteractionIntegrationTest,CommunityIntegrationTest,AdminContentIntegrationTest,AuthIntegrationTest,AccountIntegrationTest,InMemoryAuthStoreConcurrencyTest,MediaIntegrationTest' test`。初次 exit 1：新测试中 Mapper 抽象方法 callRealMethod 和完整实体 JSONB 测试写回导致 2 failure/1 error，非环境阻塞；改为 SqlSessionTemplate 调用实际 statement、只写待编辑字段，保留全部预期断言。
- 复跑失败类：`mvn -q -f app/backend/pom.xml '-Dtest=OrderIntegrationTest,InteractionIntegrationTest' test`：exit 0，17 tests/0 failures/0 errors/0 skipped。该次还不包含之后新增的列表汇总/库存上限两项。
- 最终：`mvn -q -f app/backend/pom.xml clean verify`：exit 0，23 份报告，124 tests / 0 failures / 0 errors / 0 skipped。原 118 条保留，加六项回归。
- `git diff --check`：exit 0；仅既有 LF/CRLF 提示。
- 调用扫描：删除的五个 Store 方法、媒体 read、枚举 deleteByTarget 重载无残留调用；Redis Lua 的 attempts 计数与 save 清零仍保留。DTO/Controller/POM/resources/前端 diff 为空。原 118 项测试保留，新增六项。

日志只留在排除的 `tmp/stage-a-targeted-retry.log` 与 `tmp/stage-a-clean-verify.log`，不纳入交付源码/文档；不复制含测试凭据、验证码或请求正文的原始日志。

## 5. 风险和待审核

- A5 单笔失败仍抛出异常并中断本次循环，先前已提交订单不回滚，其余待下一次调度重试；不宣称本轮加入了失败吞并或多实例实测。条件 UPDATE 仍为重复回补保护。
- A2 库存扣减不再因管理员改价导致版本冲突；订单仍使用读取时快照价格，本轮不增加锁价机制。回补达到上限按授权截断。
- A3/A4 是固定批量查询改写，不宣称真实规模性能数字或执行计划收益；作者未知回退静态核对，缺少专门查询计数基准。
- 超时取消测试在 jiyu_test 提交本测试两单以验证隔离，在 finally 清理对应订单/明细/商品/用户；不操作主库业务数据。
- 未跑浏览器、真实 Redis 或真实模型；HTTP/DTO 不变由差异核对和原集成用例支撑，不等于全站生产环境验收。
- 交付后停止，等待 Claude 审核，不进入 B/C，不提交/推送。
## 6. 最终验证汇总

最终 Surefire XML 为本轮 clean 后生成，共 23 个测试类：账号5、后台用户3、AI配置1、AI22、架构5、管理员初始化1、认证9、Redis键1、内存并发2、购物车并发1、购物车3、JWT6、异常处理6、后台内容2、社区7、购买意向4、互动8、媒体15、后台订单3、订单11、后台商品4、商品3、UserMapper2；合计124/0/0/0。

新增六项来源：OrderIntegrationTest 四项（改价穿插、逐单事务/回补、批量数量/空页、回补上限），AdminProductIntegrationTest 一项（收藏后旧版本管理操作），InteractionIntegrationTest 一项（内容互动后旧版本编辑）。初次新增测试失败和修正过程按 §4 原样保留，不冒称首次全绿。

工作区：本轮20个既有文件修改、2个新增Java源码、1个新增执行记录；原方案和用户资产保持。暂存区为空，HEAD仍为基线331f24d；未commit/push。等待Claude独立审核。
## 7. A5 / R-A1 定点返修（2026-11-10）

依据阶段 A 审核 §3 和本轮用户要求，仅修改以下两个源码文件并追加本节，其他阶段 A 改动与审核结论均保留，不进入 B/C。

- `app/backend/src/main/java/com/jiyu/order/service/OrderService.java`：新增 `@Slf4j`；每单 `executeWithoutResult` 独立用 `try/catch RuntimeException` 包围。单笔事务失败后记录 WARN 并继续后续订单，逐单事务和条件取消/库存回补逻辑不变。告警仅包含 orderId 与异常类简单名，不输出可能含邮箱/联系方式的原始异常消息、cause 或堆栈；不静默吞掉故障。
- `app/backend/src/test/java/com/jiyu/order/OrderIntegrationTest.java`：在原 `expiredOrdersShouldCommitIndividuallyAndRestoreEachStockOnce` 内扩为三笔订单、三个独立 SKU，并按创建时间排序。第二单回补抛异常时，显式断言调度调用不抛异常，第一/三单均 CANCELLED 且库存为 10，第二单 PENDING_PAYMENT 且库存仍为 7。reset spy 后连续再执行两次，三单均 CANCELLED、库存各为 10；额外验证第二 SKU 只回补一次，第一/三 SKU 不再调用回补。finally 清理覆盖第三单明细、订单和该商品下第三 SKU。

验证命令（仓库根执行，使用既有依赖及测试数据库，未变更环境）：

- `mvn -q -f app/backend/pom.xml '-Dtest=OrderIntegrationTest,AdminOrderIntegrationTest' test`：exit 0；OrderIntegrationTest 11/0/0/0、AdminOrderIntegrationTest 3/0/0/0，合计 14/0/0/0。
- `mvn -q -f app/backend/pom.xml clean verify`：exit 0；23 份新 Surefire XML，124 tests / 0 failures / 0 errors / 0 skipped；报告时间 2026-11-10 22:11:59–22:12:44。测试分布与 §6 相同，第三单扩展原测试方法而未新增测试方法；其余测试断言保持，原整批抛异常的预期按返修要求改为不抛异常，并增强逐单提交/失败回滚/重试恰好回补断言。
- `git diff --check`：exit 0，仅既有 LF/CRLF 提示。暂存区为空；未 commit/push。

原始日志仅保留在排除目录 `tmp/stage-a-a5-targeted.log`、`tmp/stage-a-a5-clean-verify.log`，不复制或提交日志正文。日志中已观察到故障订单的 WARN 与异常类型摘要，未输出其原始异常消息。

剩余风险：持续失败的订单仍保持待支付并在后续扫描中重试，本次隔离的是同一已扫描批次内的单笔异常；扫描批量上限与重试/告警策略未扩大调整。未新增生产多实例、浏览器、真实 Redis 或真实模型实测。§5 中“单笔失败中断循环”和“两单测试”的描述为返修前历史快照，以本节记录本次行为；不改写历史审核结论。完成后停止，交 Claude 复审，不进入 B/C。