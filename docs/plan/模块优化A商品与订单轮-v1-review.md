# 模块优化 A：商品与订单轮 v1 Review

> 交付：`V23__add_product_order_intent_page_indexes.sql`（3 条索引）+ `ProductPageQuery.xml`（推荐分页 LATERAL 改写）+ `ProductIntegrationTest`（+62 行回归）+ `measure-order-concurrency.mjs`（新测量脚本）+ 执行记录（含 12 张指标卡）。
> 评审基点：`8277360`；本轮含一次中途停止（0.1 复测触发漂移停止条件）与一次审批者裁决后继续（见执行记录 §八）。
> 本轮涉及数据库迁移 V23，两库 schema 口径见第四节 5。

## 一、结论

**通过。**

本轮按"无基线不优化 → 实测 → 优化 → 同口径复测 → 达标或如实放弃"的路线图门槛完成，核心成果：

1. **推荐分页查询从约 288ms 降到约 0.27ms（约 1000 倍）**：100k 合成数据下，`GET /api/products?sort=recommended` 的真实 SQL 由"双 10 万行 Seq Scan + 全量聚合"变为"索引扫 12 行 + 逐商品 LATERAL SKU 汇总"。这是本轮唯一的 SQL 改写，经 **7/7 全行序列 + 分页总数等价对照**证明语义不变。
2. **订单与购买意愿管理端时间倒序分页达标**：100k 下 `orders-admin` 约 128ms→0.07ms、`orders-admin-status` 约 130ms→0.07ms、`intents-admin` 约 153ms→0.15ms、`intents-admin-pending` 约 259ms→0.16ms（全部从 10 万行 Seq Scan 变为 10–20 行 Index Scan）。
3. **并发/幂等实测达标、未改业务代码**：七类场景（同键重复创建、不同键创建、低库存抢购、同单并发取消/支付、支付/取消交叉、不同订单并发取消）在 32 并发 × 3×3 组下，重复订单/超卖/少卖/库存差额**全部为 0**；既有 `ON CONFLICT` 幂等、版本条件扣库存、条件状态迁移、事务内回补经实测有效，按任务书"实测达标不改动"处理。
4. **两处如实放弃**：旧简化排序（recommended DESC, created_at DESC）不为它堆索引（真实接口排序是 `recommended DESC, id DESC`）；销量/价格排序与聚合筛选维持全表扫描，明确记录"本轮不实施额外排序/汇总设计"。
5. **迁移 V23**：3 条索引（部分覆盖索引 `idx_product_on_sale_recommended_id`、`idx_orders_created`、`idx_purchase_intent_created_id`），均有中文注释说明服务的查询与预期计划；两库 schema **23/23、checksum 一致**；未改写 V1–V22。

过程纪律值得记录：0.1 复测触发"漂移超 2 倍停止"后，执行者**停在基线阶段零越界**并披露测量与构建重叠的负载差异；经审批者裁决（100k 为权威对照档、purchase-intents 10k 旧值一次性高估、1k 单轮离群为负载伪差）后继续。后续执行还主动做了"同事务撤索引重放 HEAD SQL"的严格 before 对照、保留了被负载污染的废弃样本，测量纪律高于任务书要求。

## 二、完整文件清单与推荐阅读顺序

| 文件 | 类型 | 说明 |
| --- | --- | --- |
| `app/backend/src/main/resources/db/migration/V23__add_product_order_intent_page_indexes.sql` | 新增 | 3 条索引，逐条中文注释 |
| `app/backend/src/main/resources/mapper/product/ProductPageQuery.xml` | 修改 | 仅 `sort=recommended` 且无价格/库存筛选时走 LATERAL 逐商品 SKU 汇总；分类/品牌/关键字过滤、HAVING 分支、销量/价格/默认排序与管理端查询原样保留 |
| `app/backend/src/test/java/com/jiyu/product/ProductIntegrationTest.java` | 修改 | 推荐分页总数/顺序、多 SKU 聚合、disabled SKU 忽略、无 SKU 与仅禁用 SKU 的 null 价格契约、价格/库存筛选回退分支 |
| `app/backend/scripts/perf/measure-order-concurrency.mjs` | 新增 | 普通用户 API 三轮延迟 + 七类并发/幂等测量；硬编码 `jiyu_test`、结束自动复位、无密钥输出 |
| `docs/plan/模块优化A商品与订单轮-v1.md` | 新增 | 停止报告（§1–7）+ 裁决与续作记录（§8，含 12 张指标卡） |

推荐阅读顺序：

1. 执行记录 §八 8.1（裁决口径）→ 8.4/8.5（三档实测、受控对照与等价证明）→ 8.6（12 张指标卡，重点看两张"如实放弃"卡的放弃理由）。
2. `V23__*.sql`：三条索引与注释，对照 8.5 的"先试建验证、后落迁移"记录。
3. `ProductPageQuery.xml` diff：`lookupSku` bind 条件与 `<choose>` 分支——确认非推荐路径零变化。
4. `ProductIntegrationTest` 新增用例：`recommendedPaginationShouldKeepTotalsSkuAggregationAndUnavailableRowsExcluded`。
5. `measure-order-concurrency.mjs`：复位安全（`reset-jiyu-test.sql` + `current_database()` 检查）与七场景断言。

## 三、行为差异与兼容影响

- **API 契约**：零变化。LATERAL 改写只发生在 `sort=recommended` 且价格/库存筛选为空的分支；无 enabled SKU 的商品价格仍为 `null`、库存仍为 0（有集成测试锁定该契约）。
- **查询语义**：7 组对照（web-default / web-recommended / web-sales / web-price / web-price-filter / admin-products / admin-products-filter）**完整行 JSON 序列逐行相同、分页总数相同**（100000/100000/100000/100000/30100/100000/10000）。改写数学上等价：原 GROUP BY 全局聚合与逐商品 LATERAL 聚合对同一 enabled-SKU 集合计算相同的 MIN/MAX/SUM。
- **写路径**：零变化。订单创建/支付/取消/库存回补代码未动；并发实测证明既有正确性（零超卖零重复）。
- **已知未优化项（如实放弃，非回归）**：销量/价格排序在 100k 下仍约 160–210ms（双 10 万行 Seq Scan）；旧简化排序查询仍 Seq Scan（约 150ms，但该查询形态并非真实接口）；legacy-products-page 计划不变。这些是既有行为，本轮未使其变差。
- **计划选择风险（低）**：`idx_orders_created` 上线后，用户订单查询在"该用户订单恰为最新"的夹具下选择了新索引（10 行）；对历史订单占比高的用户，优化器仍可回到既有 `idx_orders_user_created`——两者并存，无删除、无强制 hint，风险由优化器自然规避。
- **中间件**：零新增（D3 四条件未被触发；未引入缓存）。

## 四、独立验证

1. **范围**：`git status` 恰为上述 5 个路径，无清单外文件；前端、prototypes、既有迁移、锁文件零改动；未提交未推送。
2. **门禁（评审实跑，串行、无并行构建）**：`mvn -q verify` 退出码 0；`mvn -q "-Dtest=AdminProductIntegrationTest,AdminOrderIntegrationTest" test` 退出码 0。
3. **两库 schema（评审 psql 实查）**：`jiyu` 与 `jiyu_test` 均为 **V23、checksum `-1102591540`、success=true**；三条索引在两库 `pg_indexes` 中均存在；V1–V22 未改写（git diff 无迁移改动）。
4. **受控 SQL 实验整体重跑（评审独立执行 `TEMP/jiyu26/sql-controlled-final.mjs`）**：该脚本从 `measure-sql-scale.ps1` 提取同源 100k 种子、用内嵌 MyBatis 解释器从当前与 HEAD 快照 XML 生成真实 SQL、同一事务内 `DROP INDEX` 测 before 后 ROLLBACK、最后做全行序列等价断言并在 finally 复位。评审重跑结果与执行记录 8.4/8.5 逐项吻合：
   - `web-recommended` before 222–264ms（Seq Scan product 100k + product_sku 100k）→ after 0.225–0.338ms（`idx_product_on_sale_recommended_id` 12 行 + `idx_product_sku_product_status` 12 行）；
   - `orders-admin`/`orders-admin-status` before 约 75–187ms Seq Scan → after 0.06–0.11ms（`idx_orders_created` 10 行）；`intents-admin` 系 before 约 96–127ms → after 0.17–0.34ms（`idx_purchase_intent_created_id` 20 行）；
   - **等价断言 7/7 通过**（rowsEqual=true、总数一致）；
   - `web-sales`/`web-price`/`legacy-products-page` after 仍 Seq Scan——与"如实放弃"卡一致，未被粉饰；
   - `resetCompleted=true`。
5. **简化三档 scale 复测（评审独立执行 `measure-sql-scale.ps1`，V23 已应用）**：100k 档 `orders-page` **44.566→0.163ms**（`idx_orders_created` 10 行）、`purchase-intents` **49.803→0.075ms**（20 行）、`products-page` 51.778ms 仍 Seq Scan——与执行记录 8.4 的 after 表一致；脚本自动复位成功。
6. **并发脚本审查**：`node --check` 通过；数据库目标硬编码并运行时校验 `current_database()`；结束 `finally` 调用 `reset-jiyu-test.sql`；输出不含令牌/密码。七类场景的计数语义（首次失败率与最终计数分列、重试样本保留、逻辑延迟含退避）在指标卡中有明确口径，未发现把重试成功冒充首次成功的表述。
7. **浏览器复核（评审自建隔离实例：后端 18091 → jiyu_test，管理端 5174，真实 UI 登录）**：`/products` 渲染 5 条真实种子商品（默认 ID 倒序、首行正确）、`/orders` 空态正常（复位后无订单）；1440/390 两档均零横向溢出、单一 `.admin-shell`、控制台/异常零错误。执行者自己的 12 组三档冒烟 additionally 覆盖了 `/products/1`、`/orders/4` 与 1024 档（含真实数据排序校验）。
8. **文档完整性**：执行记录前 7 节（停止报告）SHA-256 前缀自校验一致，第八节纯追加；12 张指标卡全部有"问题现象/基线/目标/手段/实测/副作用/结论/复现命令"八要素；两张放弃卡结论为"如实放弃"并附同脚本 after 证据。

## 五、偏差与留白

- **中途停止与裁决**：0.1 触发停止条件后由审批者裁决继续（裁决内容见执行记录 8.1，评审复测证据：空闲机两轮 scale 复现 purchase-intents 10k 变快 2.1 倍、1k 档 0.28–0.62ms 抖动、100k 三项 0.88–1.02 倍吻合）。该裁决已写入执行记录并作为 before/after 对照口径（purchase-intents 10k 用 2.860ms 新中位，禁用旧 6.046ms）。
- **未优化项（明确留白，已在指标卡记录）**：销量/价格排序（约 160–210ms@100k）、旧简化排序形态、精确 count 与深 offset 复杂度、稀疏筛选分布——后续轮次如需处理应另立指标卡，不得默认随本批关闭。
- **并发延迟未设 SLA**：七类场景只验收正确性（零超卖/零重复/库存守恒）；`ORDER_STOCK_CONFLICT` 首次失败率约 85–88%（有界重试后全部成功）是既有库存版本条件下的契约行为，指标卡明确"不能宣称写入延迟或首次成功率 SLA 达标"。
- **API 延迟观测的规模局限**：0.2 的四个 GET 延迟采自小夹具（2 订单 + 演示商品），与 100k 合成 SQL 测量是两种口径，执行记录已声明不可互相证明。
- **Flyway 对 PostgreSQL 18 的版本提示**：Flyway 报最高测试支持 17，validate/migrate 实际均成功，未升级依赖；已记录，属工具链已知提示。
- **评审对测试库做过一处临时改动**：浏览器复核前将 `review_admin` 的 `must_change_password` 置 false 以便登录（该账号本已被脚本复位清空，属评审自建夹具）；`jiyu_test` 业务数据终态为复位后状态（商品 5/订单 0/用户 0/V23）。
- **主库迁移执行方式**：V23 在主库 `jiyu` 由一次性 Flyway migrate（TEMP Java 辅助源码）执行，非 dev 启动执行；结果与口径已记录（22→23、migrationsExecuted=1），两库终态一致由评审 psql 复核确认。
- **未执行**：移动真机/Safari/Firefox 测试；支付/取消之外的写路径长稳压测；`format:check` 之外的前端门禁（本轮前端零改动）。
- 本记录结论段由评审维护；执行者停止报告与 §八均未自评验收结论。
