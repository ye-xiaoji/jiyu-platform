# 模块优化 A：商品与订单轮 v1

- 路线图编号：2-6（旧编号 2-5）。
- 日期：2026-10-06。
- 执行基点：`dev`，`HEAD == origin/dev == 82773607a415f992ea763f704fe02c2328a3dc61`；开始时工作区干净。
- **本次状态：未完成；0.1 复测出现超过两倍漂移，按任务书停止并报告。尚未进入优化实现，不形成验收通过结论。**
- 本记录由执行者编写，待审批者处理；未提交、未推送，未新建 Review。

## 一、范围与完整文件清单

本轮授权范围是商品、订单与购买意愿查询索引验证，订单库存、取消/支付并发及幂等测量。本次仅完成 SQL 三档复测、相关实现只读核对、测量脚本草案与停止报告。没有新增迁移、改写 Mapper/Service 或业务行为；没有前端、原型、社区、账号/媒体优化及新依赖。

| 改动/新增路径 | 类型 | 本次内容与验证程度 |
| --- | --- | --- |
| `app/backend/scripts/perf/measure-order-concurrency.mjs` | 新增 | API 延迟与七类订单并发测量脚本草案；仅通过 `node --check`，**未运行 API/并发测量，未证明运行时正确**。 |
| `docs/plan/模块优化A商品与订单轮-v1.md` | 新增 | 全部 SQL 样本、计划与扫描行数、漂移触发依据、复现命令、待执行项及本次自查。 |

除此之外无已跟踪改动或新增仓库文件。构建产物在既有忽略目录 `app/backend/target/`；原始测量 JSON 与日志在系统 TEMP，未入库。

推荐阅读顺序：

1. 本记录§二/三：先看停止条件、三档全部样本及计划。
2. `docs/plan/基线体检报告-v1.md`§3.3/3.4：对照旧 SQL 基线与订单并发留白。
3. `app/backend/scripts/perf/measure-sql-scale.ps1`、`app/backend/scripts/perf/explain-sql.ps1`：核对合成数据与简化 EXPLAIN 查询口径。
4. `app/backend/src/main/resources/mapper/product/ProductPageQuery.xml`、`app/backend/src/main/java/com/jiyu/order/application/OrderService.java`及新测量脚本：区分业务 SQL、代码不变量与尚未实测的假设。

## 二、第 0 阶段执行与停止条件

### 2.1 实际执行

使用原有 `measure-sql-scale.ps1`，明确传入 `E:\PostgreSQL\18\bin\psql.exe`，**没有修改原脚本及数据库目标**。数据仍为 `jiyu_test` 的合成均匀数据；每次完整测量 1k/10k/100k 三档，均退出码 0，均返回 `resetCompleted=true`。

共保留三次完整调用的全部样本，没有删除异常值或选择最好的一次。三轮中位数用于与旧基线对照；本表数值是 PostgreSQL `Execution Time`，不是 API p95。

执行环境说明：本次工具命令由 PowerShell 承载，测量脚本均以任务指定的 `powershell.exe -NoProfile -ExecutionPolicy Bypass -File`启动。密码只继承已注入的 `DB_PASSWORD`，未输出或写入仓库。第一轮完成后，为准备隔离后端执行了 `mvn -q -DskipTests package`；该构建与第 2/3 次 SQL 测量进程存在时间重叠，构成需要披露的负载差异。**不能把某次波动确定归因于它，也不能据此排除该样本。**

### 2.2 停止依据

任务书要求：**“漂移超过 2 倍必须停下报告，不得带漂移继续。”**

发现两个需要报告的事实：

- **purchase-intents，10k**：旧基线 6.046ms，三轮 2.376 / 3.002 / 2.860ms，中位数 2.860ms；新/旧 = 0.473，旧/新 = **2.114**。方向是变快，但耗时变化幅度超过两倍。任务书没有明确将“漂移”仅限变慢，本次按双向倍数 `max(新/旧, 旧/新)`执行停止条件。
- **orders-page，1k，第 2 轮**：1.703ms，相对旧 0.306ms 为 **5.565 倍**；另两轮为 0.259/0.301ms，中位数 0.301ms。该异常没有被移除，也没有把三轮中位数未漂移当作所有样本稳定。

100k 三项中位数均未超过两倍，但不能据此替代三档完整核对。此前进度说明只比较 100k，补齐三档后已更正。

**处理：停在基线阶段，不创建候选索引、不验证或落地 V23、不实施 SQL/并发修复。** 没有自行重定历史基线、放宽停止门槛或判定环境漂移原因。待审批者决定如何处理双向漂移、瞬时负载与基线适用性后，再继续本轮。

## 三、三档 SQL 复测：全部 before 样本

旧值来自基线报告§3.3。单位均为 ms；末列是中位数新/旧比例。这里只是优化前复测，不是 after 数据。

| 查询 | 规模 | 旧基线 | 第 1 轮 | 第 2 轮 | 第 3 轮 | 本轮中位数 | 新/旧 |
| --- | --- | ---: | ---: | ---: | ---: | ---: | ---: |
| products-page | 1k | 0.447 | 0.378 | 0.442 | 0.606 | 0.442 | 0.989 |
| products-page | 10k | 5.366 | 3.308 | 4.914 | 5.842 | 4.914 | 0.916 |
| products-page | 100k | 70.853 | 78.642 | 61.140 | 66.970 | 66.970 | 0.945 |
| orders-page | 1k | 0.306 | 0.259 | 1.703 | 0.301 | 0.301 | 0.984 |
| orders-page | 10k | 0.082 | 0.159 | 0.072 | 0.083 | 0.083 | 1.012 |
| orders-page | 100k | 44.566 | 44.085 | 52.786 | 44.597 | 44.597 | 1.001 |
| purchase-intents | 1k | 0.385 | 0.336 | 0.279 | 0.346 | 0.336 | 0.873 |
| purchase-intents | 10k | 6.046 | 2.376 | 3.002 | 2.860 | 2.860 | 0.473 |
| purchase-intents | 100k | 49.803 | 61.106 | 56.928 | 46.923 | 56.928 | 1.143 |

### 3.1 计划节点与实际扫描行数

以下三轮节点、索引与扫描行数一致。扫描行数列为扫描节点 `Actual Rows × Actual Loops`；各节点 `Rows Removed by Filter=0`。排序查询会读取下列全部行后再限量，不能把 Limit 输出行数当成扫描行数。

| 查询 | 规模 | 计划链路 | 三轮实际扫描行数 | 索引 |
| --- | --- | --- | ---: | --- |
| products-page | 1k | Limit → Sort → Seq Scan | 1,000 | 无 |
| products-page | 10k | Limit → Sort → Seq Scan | 10,000 | 无 |
| products-page | 100k | Limit → Sort → Seq Scan | 100,000 | 无 |
| orders-page | 1k | Limit → Sort → Index Scan | 1,000 | uk_orders_user_request |
| orders-page | 10k | Limit → Index Scan | 10 | idx_orders_user_created |
| orders-page | 100k | Limit → Sort → Index Scan | 100,000 | uk_orders_user_request |
| purchase-intents | 1k | Limit → Sort → Index Scan | 1,000 | uk_purchase_intent_pending |
| purchase-intents | 10k | Limit → Sort → Index Scan | 10,000 | uk_purchase_intent_pending |
| purchase-intents | 100k | Limit → Sort → Index Scan | 100,000 | uk_purchase_intent_pending |

100k 商品仍是 Seq Scan；订单与购买意愿虽是 Index Scan，仍扫描 100k 再排序。**这是候选问题证据，不是已经验证某新索引有效。** 现有订单 `idx_orders_user_created`在 10k 命中、100k 未被选用；原因没有在本次停下后继续调查。

### 3.2 复现命令与原始产物

以下命令在 PowerShell 内执行（Git Bash 用户可先进入 `powershell.exe`子 shell），工作目录为 `app/backend`：

```powershell
$sqlRounds = @(1, 2, 3)
foreach ($sqlRound in $sqlRounds) {
  $sqlName = if ($sqlRound -eq 1) {
    'jiyu-sql-scale-26-before.json'
  } else {
    "jiyu-sql-scale-26-before-$sqlRound.json"
  }
  $sqlOutput = Join-Path $env:TEMP $sqlName
  powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\scripts\perf\measure-sql-scale.ps1 -PsqlPath 'E:\PostgreSQL\18\bin\psql.exe' -Output $sqlOutput
  if ($LASTEXITCODE -ne 0) { throw "SQL baseline round $sqlRound failed" }
}
```

每个 JSON 含三档真实计数、全部原始 `EXPLAIN (ANALYZE, BUFFERS, FORMAT JSON)`计划与复位结果。读取路径：

- `C:\Users\a123\AppData\Local\Temp\jiyu-sql-scale-26-before.json`
- `C:\Users\a123\AppData\Local\Temp\jiyu-sql-scale-26-before-2.json`
- `C:\Users\a123\AppData\Local\Temp\jiyu-sql-scale-26-before-3.json`
- 派生汇总：`C:\Users\a123\AppData\Local\Temp\jiyu-sql-scale-26-summary.json`（不替代原始计划）。
- 第 2/3 次标准输出日志：同 TEMP 下 `jiyu-sql-scale-26-before-2.stdout.log`、`jiyu-sql-scale-26-before-3.stdout.log`。

原始 JSON 的 SHA-256：

| 文件 | SHA-256 |
| --- | --- |
| jiyu-sql-scale-26-before.json | 0E370AC3CCC9024C7B43BFCED22649484AB8898CCAF64D834E023602A6BFEDFA |
| jiyu-sql-scale-26-before-2.json | 3C475CF15DEC79443D3373F1A2DC571E658CE9E8C69542BE3C9D1A37189D7118 |
| jiyu-sql-scale-26-before-3.json | 5FC5443D7C56CE6BE50E0B0D0B28416163CFA61672CD71F559F1113A28FF5F0A |

环境停止条件未解除前，这些命令是复现说明，不是本次继续实施优化的授权。

## 四、代码只读核对与测量设计

### 4.1 查询形态差异

`explain-sql.ps1` 的商品基线是简单 `WHERE status='ON_SALE' ORDER BY recommended DESC, created_at DESC LIMIT 12`。实际 `ProductPageQuery.xml`用户列表会关联启用分类、聚合启用 SKU，带可选价格/库存 HAVING；推荐排序为 `recommended DESC, id DESC`，另有销量、价格及默认 ID 排序。管理端也有 SKU 聚合与自己的状态筛选。

因此后续必须同时验证原简化基线与真实 Mapper SQL，不得用简化 SQL 的索引命中直接宣称真实 API 收益。当前**未提出已验证索引清单**。

`OrderService.list`按 user_id 过滤、created_at 倒序；管理端按可选 status 过滤并按 created_at 倒序。`PurchaseIntentMapper.xml`管理端有可选 status/type/productId，排序为 created_at、id 倒序。不同查询的排序及分页总数必须保持业务语义。

### 4.2 并发/幂等实现现状（非实测结论）

只读核对 `OrderService`、`OrderMapper`、`ProductSkuMapper`与 V8 原迁移：

- 同用户幂等键有数据库唯一约束，订单插入使用 `ON CONFLICT DO NOTHING`并重查已存在订单。
- SKU 扣库存使用版本条件与 `stock >= quantity`，失败可能返回既有 `ORDER_STOCK_CONFLICT`；不能把可重试冲突直接当成超卖，也不能只重试而隐藏首次失败。
- 支付/取消都限定旧状态 `PENDING_PAYMENT`；取消仅条件迁移成功者回补库存，订单更新与回补在事务内。
- 回补为 `stock = stock + quantity`，原实现逐明细更新。

上述代码可支持测量设计，**不能证明并发下已经达标**。本次没有改动这些生产代码。

### 4.3 新脚本设计及当前限制

`measure-order-concurrency.mjs`默认参数为 32 并发 × 3 轮 × 每轮 3 批次，设计覆盖：

| 场景 | 设计核对项 | 本次状态 |
| --- | --- | --- |
| 同键重复创建 | 32 请求返回同一订单；只扣一次库存；重复订单数 | 待执行 |
| 不同键创建 | 首次成功/冲突计数及全部请求延迟；有界冲突重试后的成功计数、库存守恒 | 待执行 |
| 低库存抢购 | 8 库存/32 请求；重试后恰好成交 8；无负库存、无少卖 | 待执行 |
| 同单并发取消 | 仅一次取消成功与一次库存回补 | 待执行 |
| 同单并发支付 | 仅一次支付状态迁移，库存不重复扣减 | 待执行 |
| 支付/取消交叉 | 两类操作竞争只有一个终态成功，库存符合最终状态 | 待执行 |
| 不同订单并发取消 | 32 个订单回补同 SKU，不丢失增量 | 待执行 |

脚本还设计了四个指定 GET 接口的真实普通用户采样（每轮预热 100、正式 50、三轮，记录 p50/p95/max 与 HTTP/业务码），注册/登录走 API，测试用户激活走明确限定 `jiyu_test`的 SQL。输入令牌和密码不写输出。库存冲突有界重试的首次请求、所有尝试与逻辑操作延迟分开记录，原始样本不剔除。

**脚本只是已通过语法检查的草案**：实际注册、登录、业务请求、并发、断言与清理链路均未运行；不得将上述设计计数写为实际结果。脚本退出时使用原重置 SQL，会清空测试账号（含测试管理员），后续浏览器测量前需要重启自建隔离实例以按任务参数准备管理员；不会把它当成保留账号的脚本。

供后续获准继续时使用的命令，须先按任务要求启动连接 `jiyu_test`的隔离后端并确认端口未用：

```powershell
node .\scripts\perf\measure-order-concurrency.mjs --base-url=http://127.0.0.1:18090 --concurrency=32 --rounds=3 --batches=3 --output="$env:TEMP\jiyu-order-concurrency-26-before.json"
```

本次**没有启动该实例或执行该命令**。

## 五、指标卡与迁移状态

由于 0.1 停止门槛已触发，尚无优化实现，也没有同口径 after 样本。本次未出具“实测达标”或“如实放弃”指标卡，不能将门槛暂停写成索引已被永久放弃，更不能将 before 原样复制成 after。

| 待交付指标卡 | 当前已有 | 当前缺失 |
| --- | --- | --- |
| 商品-分页/排序查询 | 三档简化 SQL before 与实际查询形态只读核对 | 真实查询 before、候选索引计划验证、三轮 after、采纳/放弃证据 |
| 订单-分页/排序查询 | 三档 before、既有索引与 100k 扫描证据 | 新索引或其他处理验证、三轮 after 与结论 |
| 商品-购买意愿筛选/排序 | 三档 before 与漂移事实 | 基线漂移处理、新索引验证、三轮 after 与结论 |
| 订单-并发取消/库存回补 | 代码核对、测量脚本草案 | 并发数/成功失败/超卖少卖/延迟的运行数据、如需修复时的集成测试 |
| 订单-幂等与支付状态迁移 | 唯一约束/条件 UPDATE 只读核对、脚本草案 | 并发重放与状态迁移实测、三轮数字和结论 |

迁移：**未新增 V23；索引清单为空，未创建候选临时索引，既有迁移均未修改。** 测量与复位没有改变 Flyway 版本。`jiyu_test`查询确认版本 **22**；本次未连接主库 `jiyu`、未启动主库 dev、未执行主库 Flyway，因此主库当前版本**未核实**，不得写“两库版本已确认一致”。本次无迁移，含迁移的两库同步门禁尚未进入执行阶段。

## 六、自测、复位与门禁记录

| 检查 | 命令/证据 | 实际结果 |
| --- | --- | --- |
| 环境前置 | `git branch --show-current`、`git rev-parse HEAD`、`git rev-parse origin/dev`、开始时 `git status --short` | dev；两引用同为本记录基点；开始时干净 |
| SQL 三档三轮 | 原 `measure-sql-scale.ps1`，复现命令见§3.2 | 三次 exit 0；三次自动复位；漂移触发停止条件 |
| 测量脚本语法 | `node --check app/backend/scripts/perf/measure-order-concurrency.mjs` | exit 0；仅语法，不是运行时验收 |
| 后端准备构建 | `cd app/backend; mvn -q -DskipTests package` | exit 0；**跳过测试，不等于 verify 全绿** |
| 指定全量门禁 | `mvn -q verify` | **待执行** |
| 指定商品/订单集成测试 | `mvn -q "-Dtest=AdminProductIntegrationTest,AdminOrderIntegrationTest" test` | **待执行** |
| 管理端浏览器冒烟 | 隔离后端 + 管理端 5174；四路径三档 | **待执行**；没有真实登录、视口/控制台/排序实测结论 |
| 文档与范围 | `git diff --check`、新文件尾随空白扫描、状态清单 | 无空白错误；仅§一两项新增，暂存区为空；未改前端、原型、锁文件、依赖或既有迁移 |

SQL 复位后，明确限定 `jiyu_test`进行只读查询确认：

```text
database=jiyu_test
schemaVersion=22
products=5
skus=8
orders=0
orderItems=0
users=0
intents=0
```

本次未启动隔离后端/Vite/浏览器，也未停止用户原有进程。数据库服务仅使用现有服务；测量产生的合成数据已复位，原始输出仍在 TEMP。

## 七、未执行项与待审批者处理

1. **基线漂移处理**：尚未定位漂移原因；未确定旧值与当前环境是否可作 before/after 对照。请审批者明确双向超过两倍与单轮异常的处理口径，或下令在固定负载条件下重新复测；不自动放宽原停止条件。
2. 0.2 普通用户四个 GET 的三轮业务延迟：待执行；没有 p50/p95/max 数据。
3. 0.3 并发/幂等：待执行；脚本只有设计与语法检查，没有成功/失败、重复/超卖/少卖或延迟的实际数字。
4. 1.1～1.4 优化、索引验证、SQL 改写、必要时的并发修复/集成测试：均未执行；尚不能作达标或放弃结论。
5. 全部完整指标卡及同口径三轮 after：待执行。
6. V23 与两库迁移：未实施；主库 schema 未核实。
7. `mvn verify`、指定两类集成测试、管理端浏览器三档冒烟：待执行；不能用 package 成功代替。
8. 本轮未修改原基线报告、路线图、状态刷新记录或已有 Review；未提交、未推送。

**本记录是停止条件下的事实回报，不是本轮优化已完成或验收已通过。**



## 八、审批者裁决与继续执行记录

### 8.1 审批者裁决（2026-10-06）

依据：本轮所有者转达的审批者裁决与继续执行协议。下列评审复测数字是对该裁决的如实转述，非执行者本次另行实测；消息未提供审批记录的仓库路径/提交哈希，本记录不虚构链接。前文停止报告保留，继续状态以本节后续实测记录为准。

1. 权威对照档为 **100k**，对应“100k 下分页与筛选不随全表线性扫描”的优化目标；双向超过两倍的停止条件此后仅作用于 **100k 三轮中位数**。
2. 1k/10k 为亚毫秒/计划交叉敏感档，记录三轮中位数、计划节点与离群样本，不剔除样本，不作为停止依据。
3. purchase-intents 10k 旧值被裁决为一次性高估。评审空闲复测 **2.251/2.856ms** 与本轮一致；before/after 统一使用本轮三轮中位数 **2.860ms**，不再用旧 6.046ms 作收益对照。
4. orders-page 1k 第 2 轮 **1.703ms** 被裁决为负载伪差；依据包括此前披露的构建重叠，以及评审空闲下 1k 档 **0.28–0.62ms** 抖动。before 取本轮三轮中位数 **0.301ms**，异常样本仍保留。
5. 评审复测的 100k 三项中位数/旧基线比例为 **1.017/0.950/0.878**（商品/订单/购买意愿），计划与扫描行数与本记录§3.1 一致；决策档基线有效，停止条件解除，继续执行。
6. 此后测量与任何构建（mvn package/verify、pnpm build）**不得并行**；测量前检查其他进程 CPU 活动及监听端口，确认没有正在执行的重负载构建/测试。仅停止本轮自建进程，不处理用户原有进程。

继续执行范围仍为原任务书 0.2/0.3、两套 SQL 索引验证、必要时语义不变的 SQL 改写、指标卡、两库迁移及指定门禁；不引入中间件/依赖，不改 API 契约、前端或原型，不进入 2-7/2-8。后续结果仅追加本文件，不提交或推送。


### 8.2 本次完成范围、文件清单与阅读顺序

基线分支 dev，HEAD / origin/dev 均为 `82773607a415f992ea763f704fe02c2328a3dc61`。延续前文停止记录，本次只追加本节，不改前文或已有评审结论。未提交、未推送。仓库完整改动/新增清单恰为以下五项：

| 文件 | 类型 | 本轮用途 |
| --- | --- | --- |
| app/backend/scripts/perf/measure-order-concurrency.mjs | 新增（此前已交付） | 普通用户 API 三轮延迟与七类并发/幂等测量、库存核对、测试库复位 |
| app/backend/src/main/resources/db/migration/V23__add_product_order_intent_page_indexes.sql | 新增 | 三条经真实查询验证的索引 |
| app/backend/src/main/resources/mapper/product/ProductPageQuery.xml | 修改 | 仅推荐排序且无价格/库存聚合筛选时使用 LATERAL SKU 汇总 |
| app/backend/src/test/java/com/jiyu/product/ProductIntegrationTest.java | 修改 | 推荐分页、总数、SKU 汇总及无可售 SKU 边界回归 |
| docs/plan/模块优化A商品与订单轮-v1.md | 新增文档继续追加 | 裁决、事实数据、指标卡、门禁与限制 |

推荐阅读顺序：本节口径与指标卡 → V23 → ProductPageQuery.xml → ProductIntegrationTest.java → measure-order-concurrency.mjs 与原始数据。前端、prototypes、其他模块代码、既有迁移、所有 package/pom/锁文件均未改动；没有新增 Review 文档或依赖。

### 8.3 测量口径、负载纪律与原始证据

所有 SQL 合成写入、并发/API/浏览器夹具都限定 `jiyu_test`，并检查 current_database。主库 `jiyu` 只执行一次 Flyway migrate 与只读 schema 核对，未写入合成业务数据或执行 reset。隔离后端使用端口 18090、DB_URL 指向 jiyu_test、环境注入随机 ≥32 字节 JWT_SECRET、MIMO_KEY=not-configured，管理员按任务书配置；令牌、DB_PASSWORD 不写入测量输出。

测量与 Maven package/verify/test、Vite 首次依赖优化均串行。后续发现 msedge、视频应用等 CPU 活动时暂停新测量，使用者回复“好”；最终三轮 scale、受控 SQL 对照、API/并发采样前均通过两秒 CPU 增量检查（非测量工具进程单进程 CPU 增量超过 0.5 秒时暂缓）。这是采样前检查，不能保证运行期间操作系统没有瞬时背景活动。

首次 after 数据未删除：观察到后台负载的 SQL 数据保存在 `load-observed-sql-after-real.json` 与 `load-observed-sql-scale-after-{1,2,3}.json`，其三档数字见下表；不作为最终指标卡 after。第一次通过空闲检查的真实 SQL 数据也保存在 `first-quiet-sql-after-real.json`。最终对照增加了同事务撤索引/回滚恢复的严格 before，采用 `sql-after-real.json`；这两次完整实验均保留，不按样本好坏挑选。候选原始输出为 `sql-validation.json`，其中包含临时索引创建、索引单独作用与 LATERAL 方案，不将其诊断口径冒充旧三档基线。

所有上述路径的公共目录为 `C:/Users/a123/AppData/Local/Temp/jiyu26/`，为 TEMP 原始证据，不是新增仓库文件。三档正式 before 仍使用前文 TEMP 的 `jiyu-sql-scale-26-before.json`、`jiyu-sql-scale-26-before-2.json`、`jiyu-sql-scale-26-before-3.json`。SQL Execution Time 取 EXPLAIN (ANALYZE, BUFFERS, FORMAT JSON) 的服务端时间；扫描行数按节点 (Actual Rows + Rows Removed by Filter + Rows Removed by Index Recheck) × Actual Loops 统计，属于计划节点访问量，不是去重行数；下方计划列展示第 2 轮，全部三轮完整节点、BUFFERS 均在原始 JSON。未剔除任何单轮离群。

| 后台负载已披露的首套 after | 1k 三轮 ms | 10k 三轮 ms | 100k 三轮 ms |
| --- | --- | --- | --- |
| products-page | 0.532 / 0.481 / 0.442 | 4.026 / 6.252 / 3.214 | 64.985 / 62.222 / 59.244 |
| orders-page | 0.079 / 0.070 / 0.124 | 0.068 / 0.058 / 0.057 | 0.135 / 0.089 / 0.178 |
| purchase-intents | 0.075 / 0.124 / 0.076 | 0.094 / 0.105 / 0.069 | 0.188 / 0.086 / 0.156 |

### 8.4 三档基线与真实 SQL 三轮实测

100k before 三轮中位数为商品 66.970ms、订单 44.597ms、购买意愿 56.928ms，对旧报告 70.853/44.566/49.803ms 的比例分别为 0.945/1.001/1.143，均未超双向两倍；按§8.1 裁决，决策档基线有效。1k 订单 1.703ms 保留披露，before 取 0.301ms；10k 购买意愿 before 取裁决后的 2.860ms，旧 6.046ms 不参与收益计算。优化后时间下降是索引/查询实验 after，不拿其变化重新解释为环境漂移。

| 简化查询 | 档 | approved before 中位 ms | 最终 after 三轮 ms | after 中位 ms | after 第 2 轮扫描节点 |
| --- | --- | ---: | --- | ---: | --- |
| products-page | 1000 | 0.442 | 0.408 / 0.389 / 0.443 | 0.408 | Seq Scan(product; product 扫描 1000 行) |
| products-page | 10000 | 4.914 | 6.308 / 4.010 / 2.684 | 4.010 | Seq Scan(product; product 扫描 10000 行) |
| products-page | 100000 | 66.970 | 45.236 / 49.985 / 66.661 | 49.985 | Seq Scan(product; product 扫描 100000 行) |
| orders-page | 1000 | 0.301 | 0.058 / 0.047 / 0.057 | 0.057 | Index Scan(idx_orders_created; orders 扫描 10 行) |
| orders-page | 10000 | 0.083 | 0.064 / 0.067 / 0.057 | 0.064 | Index Scan(idx_orders_created; orders 扫描 10 行) |
| orders-page | 100000 | 44.597 | 0.088 / 0.103 / 0.110 | 0.103 | Index Scan(idx_orders_created; orders 扫描 10 行) |
| purchase-intents | 1000 | 0.336 | 0.068 / 0.047 / 0.052 | 0.052 | Index Scan(idx_purchase_intent_created_id; purchase_intent 扫描 20 行) |
| purchase-intents | 10000 | 2.860 | 0.111 / 0.056 / 0.069 | 0.069 | Index Scan(idx_purchase_intent_created_id; purchase_intent 扫描 20 行) |
| purchase-intents | 100000 | 56.928 | 0.078 / 0.113 / 0.108 | 0.108 | Index Scan(idx_purchase_intent_created_id; purchase_intent 扫描 20 行) |

真实 SQL 对照使用同一 100k 合成数据、同一 ANALYZE 口径、每条三轮。before 在同一 psql 会话 BEGIN 中暂时 DROP 三条 V23 索引并重放 HEAD 原 SQL，随后 ROLLBACK 恢复 V23，再以当前真实 SQL 测 after；连接退出也会回滚未提交 DDL。该 before 对照用于真实查询，不能替换审批者认可的简化三档 before。订单条件、排序与分页来自 OrderService 的 MyBatis-Plus wrapper（OrderMapper 继承 BaseMapper，SELECT * 覆盖其订单头列，无额外连接）；商品/购买意愿 SQL 从实际 Mapper XML 条件展开，查询全文随每轮计划保留。

| 真实/诊断查询 | before 三轮 ms（中位） | after 三轮 ms（中位） | before 第 2 轮节点与扫描行数 | after 第 2 轮节点与扫描行数 |
| --- | --- | --- | --- | --- |
| legacy-products-page | 178.330 / 138.200 / 129.746（138.200） | 184.798 / 148.524 / 149.001（149.001） | Seq Scan(product; product 扫描 100000 行) | Seq Scan(product; product 扫描 100000 行) |
| legacy-orders-page | 0.217 / 0.043 / 0.046（0.046） | 0.204 / 0.124 / 0.124（0.124） | Index Scan(idx_orders_user_created; orders 扫描 10 行) | Index Scan(idx_orders_created; orders 扫描 10 行) |
| legacy-purchase-intents | 148.715 / 153.824 / 186.948（153.824） | 0.105 / 0.079 / 0.067（0.079） | Seq Scan(purchase_intent; purchase_intent 扫描 100000 行) | Index Scan(idx_purchase_intent_created_id; purchase_intent 扫描 20 行) |
| web-default | 0.544 / 0.311 / 0.295（0.311） | 0.316 / 0.331 / 0.290（0.316） | Index Scan(product_pkey; product 扫描 33 行)；Seq Scan(product_category; product_category 扫描 1 行)；Index Scan(idx_product_sku_product_status; product_sku 扫描 33 行) | Index Scan(product_pkey; product 扫描 33 行)；Seq Scan(product_category; product_category 扫描 1 行)；Index Scan(idx_product_sku_product_status; product_sku 扫描 33 行) |
| web-recommended | 301.075 / 287.567 / 223.254（287.567） | 0.404 / 0.247 / 0.266（0.266） | Seq Scan(product_category; product_category 扫描 1 行)；Seq Scan(product; product 扫描 100000 行)；Seq Scan(product_sku; product_sku 扫描 100000 行) | Index Scan(idx_product_on_sale_recommended_id; product 扫描 12 行)；Seq Scan(product_category; product_category 扫描 1 行)；Index Scan(idx_product_sku_product_status; product_sku 扫描 12 行) |
| web-sales | 177.215 / 173.699 / 173.880（173.880） | 176.180 / 167.551 / 163.085（167.551） | Seq Scan(product_category; product_category 扫描 1 行)；Seq Scan(product; product 扫描 100000 行)；Seq Scan(product_sku; product_sku 扫描 100000 行) | Seq Scan(product_category; product_category 扫描 1 行)；Seq Scan(product; product 扫描 100000 行)；Seq Scan(product_sku; product_sku 扫描 100000 行) |
| web-price | 190.383 / 210.412 / 269.535（210.412） | 167.118 / 168.645 / 158.876（167.118） | Seq Scan(product_category; product_category 扫描 1 行)；Seq Scan(product; product 扫描 100000 行)；Seq Scan(product_sku; product_sku 扫描 100000 行) | Seq Scan(product_category; product_category 扫描 1 行)；Seq Scan(product; product 扫描 100000 行)；Seq Scan(product_sku; product_sku 扫描 100000 行) |
| web-price-filter | 3.282 / 1.419 / 2.261（2.261） | 1.236 / 1.306 / 1.143（1.236） | Index Scan(product_pkey; product 扫描 545 行)；Seq Scan(product_category; product_category 扫描 1 行)；Index Scan(idx_product_sku_product_status; product_sku 扫描 545 行) | Index Scan(product_pkey; product 扫描 545 行)；Seq Scan(product_category; product_category 扫描 1 行)；Index Scan(idx_product_sku_product_status; product_sku 扫描 545 行) |
| admin-products | 0.142 / 0.120 / 0.242（0.142） | 0.289 / 0.264 / 0.225（0.264） | Index Scan(product_pkey; product 扫描 33 行)；Seq Scan(product_category; product_category 扫描 1 行)；Index Scan(idx_product_sku_product_status; product_sku 扫描 33 行) | Index Scan(product_pkey; product 扫描 33 行)；Seq Scan(product_category; product_category 扫描 1 行)；Index Scan(idx_product_sku_product_status; product_sku 扫描 33 行) |
| admin-products-filter | 0.178 / 0.171 / 0.173（0.173） | 0.328 / 0.739 / 0.399（0.399） | Index Scan(product_pkey; product 扫描 321 行)；Seq Scan(product_category; product_category 扫描 1 行)；Index Scan(idx_product_sku_product_status; product_sku 扫描 33 行) | Index Scan(product_pkey; product 扫描 321 行)；Seq Scan(product_category; product_category 扫描 1 行)；Index Scan(idx_product_sku_product_status; product_sku 扫描 33 行) |
| orders-user | 0.024 / 0.028 / 0.024（0.024） | 0.057 / 0.060 / 0.064（0.060） | Index Scan(idx_orders_user_created; orders 扫描 10 行) | Index Scan(idx_orders_created; orders 扫描 10 行) |
| orders-admin | 127.914 / 132.953 / 121.138（127.914） | 0.066 / 0.068 / 0.065（0.066） | Seq Scan(orders; orders 扫描 100000 行) | Index Scan(idx_orders_created; orders 扫描 10 行) |
| orders-admin-status | 125.283 / 129.705 / 141.368（129.705） | 0.071 / 0.070 / 0.063（0.070） | Seq Scan(orders; orders 扫描 100000 行) | Index Scan(idx_orders_created; orders 扫描 10 行) |
| intents-admin | 240.330 / 151.836 / 153.294（153.294） | 0.142 / 0.145 / 0.160（0.145） | Seq Scan(purchase_intent; purchase_intent 扫描 100000 行)；Seq Scan(sys_user; sys_user 扫描 2 行)；Seq Scan(product; product 扫描 100000 行) | Index Scan(idx_purchase_intent_created_id; purchase_intent 扫描 20 行)；Seq Scan(sys_user; sys_user 扫描 1 行)；Index Scan(product_pkey; product 扫描 20 行) |
| intents-admin-pending | 259.412 / 146.904 / 270.636（259.412） | 0.161 / 0.173 / 0.156（0.161） | Seq Scan(purchase_intent; purchase_intent 扫描 100000 行)；Seq Scan(sys_user; sys_user 扫描 2 行)；Seq Scan(product; product 扫描 100000 行) | Index Scan(idx_purchase_intent_created_id; purchase_intent 扫描 20 行)；Seq Scan(sys_user; sys_user 扫描 1 行)；Index Scan(product_pkey; product 扫描 20 行) |
| intents-admin-type | 151.212 / 138.157 / 129.124（138.157） | 0.146 / 0.158 / 0.178（0.158） | Seq Scan(purchase_intent; purchase_intent 扫描 100000 行)；Seq Scan(sys_user; sys_user 扫描 1 行)；Seq Scan(product; product 扫描 100000 行) | Index Scan(idx_purchase_intent_created_id; purchase_intent 扫描 39 行)；Seq Scan(sys_user; sys_user 扫描 1 行)；Index Scan(product_pkey; product 扫描 20 行) |
| intents-admin-product | 0.174 / 0.069 / 0.062（0.069） | 0.273 / 0.394 / 0.525（0.394） | Index Scan(idx_purchase_intent_admin_filter; purchase_intent 扫描 1 行)；Seq Scan(sys_user; sys_user 扫描 1 行)；Index Scan(product_pkey; product 扫描 1 行) | Index Scan(idx_purchase_intent_admin_filter; purchase_intent 扫描 1 行)；Seq Scan(sys_user; sys_user 扫描 1 行)；Index Scan(product_pkey; product 扫描 1 行) |
| intents-user | 0.109 / 0.080 / 0.076（0.080） | 0.295 / 0.337 / 0.329（0.329） | Index Scan(idx_purchase_intent_user_created; purchase_intent 扫描 21 行)；Seq Scan(sys_user; sys_user 扫描 1 行)；Index Scan(product_pkey; product 扫描 21 行) | Index Scan(idx_purchase_intent_created_id; purchase_intent 扫描 20 行)；Seq Scan(sys_user; sys_user 扫描 1 行)；Index Scan(product_pkey; product 扫描 20 行) |

### 8.5 索引候选、SQL 改写与结果集对照

三条候选索引均先在 100k 上试建并验证，再落 V23。临时候选的旧简化商品查询曾命中 idx_product_on_sale_recommended_id 的 Index Only Scan + Incremental Sort（扫描 10001 行）；但正式复测的该旧查询仍由优化器选择 Seq Scan。真实推荐分页稳定命中该索引，保留它的依据是实际推荐查询，不能声称旧推荐+created_at 排序已关闭线性扫描。订单、购买意愿的简化与真实全局时间倒序均命中新索引；精确 product_id 购买意愿筛选保留使用既有 idx_purchase_intent_admin_filter。

候选诊断阶段真实推荐页：仅索引 259.005ms，仍全量商品/SKU 聚合；因此按任务书 1.2 改写 SKU 汇总。只在 sort=recommended 且 minPriceCents/maxPriceCents/stockLevel 均为空时用 LATERAL。分类、品牌、关键字过滤原样保留；价格/库存 HAVING、销量/价格/默认排序和管理员商品查询原样保留。无 enabled SKU 的最低/最高价依旧 null，库存总和为 0；没有改变 API 契约。

以下对照比较完整 JSON 行序列（含价格/库存与顺序）及分页总数，不只比 ID：

| 对照 | 完整行序列相同 | before / after 总数 |
| --- | --- | --- |
| web-default | true | 100000 / 100000 |
| web-recommended | true | 100000 / 100000 |
| web-sales | true | 100000 / 100000 |
| web-price | true | 100000 / 100000 |
| web-price-filter | true | 30100 / 30100 |
| admin-products | true | 100000 / 100000 |
| admin-products-filter | true | 10000 / 10000 |

新增集成测试进一步覆盖多 enabled SKU 聚合、disabled SKU 忽略、无 SKU/仅 disabled SKU、下架商品/禁用分类排除、推荐分页顺序与总数、价格/库存筛选回退分支。全量门禁已通过。订单并发/幂等 before 已符合零重复/零超卖/库存守恒，未修改创建、支付、取消或库存回补业务逻辑，因此未新增业务修复测试。

### 8.6 全部指标卡

## 指标卡：商品-推荐分页

- 问题现象：见本卡实测查询与节点，避免把 LIMIT 返回行数误当成全量扫描消失。
- 基线（改造前）：
  - web-recommended：Execution Time 三轮 301.075 / 287.567 / 223.254ms，中位 287.567ms；Seq Scan(product_category; product_category 扫描 1 行)；Seq Scan(product; product 扫描 100000 行)；Seq Scan(product_sku; product_sku 扫描 100000 行)。
- 目标：100k 无聚合筛选推荐首页读取的商品 ≤12 行、无全商品/SKU 聚合，且结果和总数不变。
- 改造手段：部分覆盖索引 + 按商品 LATERAL 汇总 enabled SKU；仅加索引不足的证据见§8.5。
- 实测（改造后）：
  - web-recommended：同数据同脚本三轮 0.404 / 0.247 / 0.266ms，中位 0.266ms；Index Scan(idx_product_on_sale_recommended_id; product 扫描 12 行)；Seq Scan(product_category; product_category 扫描 1 行)；Index Scan(idx_product_sku_product_status; product_sku 扫描 12 行)。
- 副作用/回归：七组商品行序列/总数对照、91 项全量测试与指定 5 项管理端测试通过；管理端 12 组浏览器检查通过。相同计划的亚毫秒波动不归因于优化。这是无聚合筛选首页的目标，精确 count、稀疏筛选或深 offset 的复杂度未被声称为常数。
- 结论：实测达标
- 复现命令（仓库根目录，无并行构建）：`node "$env:TEMP/jiyu26/sql-controlled-final.mjs"`。该 TEMP 辅助脚本与 XML 原文、完整 SQL、BUFFERS 和三轮计划保留在证据目录，源码见后面的复现附件。

## 指标卡：商品-旧简化排序的额外索引

- 问题现象：见本卡实测查询与节点，避免把 LIMIT 返回行数误当成全量扫描消失。
- 基线（改造前）：
  - legacy-products-page：Execution Time 三轮 178.330 / 138.200 / 129.746ms，中位 138.200ms；Seq Scan(product; product 扫描 100000 行)。
- 目标：旧简化 recommended DESC、created_at DESC 查询在 100k 消除全表扫描。
- 改造手段：正式推荐接口实际为 recommended DESC、id DESC；保留服务真实查询的索引，放弃只为旧简化排序再建一条额外索引。
- 实测（改造后）：
  - legacy-products-page：同数据同脚本三轮 184.798 / 148.524 / 149.001ms，中位 149.001ms；Seq Scan(product; product 扫描 100000 行)。
- 副作用/回归：七组商品行序列/总数对照、91 项全量测试与指定 5 项管理端测试通过；管理端 12 组浏览器检查通过。相同计划的亚毫秒波动不归因于优化。同原 measure-sql-scale.ps1 的 approved before 66.970ms → 最终 after 49.985ms，时间下降也不等于达成计划目标。受控 ANALYZE 实验与原 scale 计划/缓存口径不同，不能混用时间。
- 结论：如实放弃（最终仍 Seq Scan；额外索引不服务当前真实排序，不能为基线专门堆索引）
- 复现命令（仓库根目录，无并行构建）：`node "$env:TEMP/jiyu26/sql-controlled-final.mjs"`。该 TEMP 辅助脚本与 XML 原文、完整 SQL、BUFFERS 和三轮计划保留在证据目录，源码见后面的复现附件。

## 指标卡：商品-其他排序与聚合筛选

- 问题现象：见本卡实测查询与节点，避免把 LIMIT 返回行数误当成全量扫描消失。
- 基线（改造前）：
  - web-sales：Execution Time 三轮 177.215 / 173.699 / 173.880ms，中位 173.880ms；Seq Scan(product_category; product_category 扫描 1 行)；Seq Scan(product; product 扫描 100000 行)；Seq Scan(product_sku; product_sku 扫描 100000 行)。
  - web-price：Execution Time 三轮 190.383 / 210.412 / 269.535ms，中位 210.412ms；Seq Scan(product_category; product_category 扫描 1 行)；Seq Scan(product; product 扫描 100000 行)；Seq Scan(product_sku; product_sku 扫描 100000 行)。
  - web-price-filter：Execution Time 三轮 3.282 / 1.419 / 2.261ms，中位 2.261ms；Index Scan(product_pkey; product 扫描 545 行)；Seq Scan(product_category; product_category 扫描 1 行)；Index Scan(idx_product_sku_product_status; product_sku 扫描 545 行)。
  - web-default：Execution Time 三轮 0.544 / 0.311 / 0.295ms，中位 0.311ms；Index Scan(product_pkey; product 扫描 33 行)；Seq Scan(product_category; product_category 扫描 1 行)；Index Scan(idx_product_sku_product_status; product_sku 扫描 33 行)。
  - admin-products：Execution Time 三轮 0.142 / 0.120 / 0.242ms，中位 0.142ms；Index Scan(product_pkey; product 扫描 33 行)；Seq Scan(product_category; product_category 扫描 1 行)；Index Scan(idx_product_sku_product_status; product_sku 扫描 33 行)。
  - admin-products-filter：Execution Time 三轮 0.178 / 0.171 / 0.173ms，中位 0.173ms；Index Scan(product_pkey; product 扫描 321 行)；Seq Scan(product_category; product_category 扫描 1 行)；Index Scan(idx_product_sku_product_status; product_sku 扫描 33 行)。
- 目标：核对其他查询计划/语义；不把仍有全聚合的排序认定为已消除线性复杂度。
- 改造手段：保持原 SQL。额外的销量/聚合价格排序索引与反范式 SKU 汇总未实施；已无需改写的默认/管理员分页不扩写。
- 实测（改造后）：
  - web-sales：同数据同脚本三轮 176.180 / 167.551 / 163.085ms，中位 167.551ms；Seq Scan(product_category; product_category 扫描 1 行)；Seq Scan(product; product 扫描 100000 行)；Seq Scan(product_sku; product_sku 扫描 100000 行)。
  - web-price：同数据同脚本三轮 167.118 / 168.645 / 158.876ms，中位 167.118ms；Seq Scan(product_category; product_category 扫描 1 行)；Seq Scan(product; product 扫描 100000 行)；Seq Scan(product_sku; product_sku 扫描 100000 行)。
  - web-price-filter：同数据同脚本三轮 1.236 / 1.306 / 1.143ms，中位 1.236ms；Index Scan(product_pkey; product 扫描 545 行)；Seq Scan(product_category; product_category 扫描 1 行)；Index Scan(idx_product_sku_product_status; product_sku 扫描 545 行)。
  - web-default：同数据同脚本三轮 0.316 / 0.331 / 0.290ms，中位 0.316ms；Index Scan(product_pkey; product 扫描 33 行)；Seq Scan(product_category; product_category 扫描 1 行)；Index Scan(idx_product_sku_product_status; product_sku 扫描 33 行)。
  - admin-products：同数据同脚本三轮 0.289 / 0.264 / 0.225ms，中位 0.264ms；Index Scan(product_pkey; product 扫描 33 行)；Seq Scan(product_category; product_category 扫描 1 行)；Index Scan(idx_product_sku_product_status; product_sku 扫描 33 行)。
  - admin-products-filter：同数据同脚本三轮 0.328 / 0.739 / 0.399ms，中位 0.399ms；Index Scan(product_pkey; product 扫描 321 行)；Seq Scan(product_category; product_category 扫描 1 行)；Index Scan(idx_product_sku_product_status; product_sku 扫描 33 行)。
- 副作用/回归：七组商品行序列/总数对照、91 项全量测试与指定 5 项管理端测试通过；管理端 12 组浏览器检查通过。相同计划的亚毫秒波动不归因于优化。默认/管理员分页继续使用既有主键与 SKU 索引，各读商品 33 行；min/max/stock 筛选样例读 545 商品，不能据此推出所有稀疏筛选达标。
- 结论：如实放弃（销量/价格仍扫商品与 SKU 各 100k；本轮不实施额外排序/汇总设计）
- 复现命令（仓库根目录，无并行构建）：`node "$env:TEMP/jiyu26/sql-controlled-final.mjs"`。该 TEMP 辅助脚本与 XML 原文、完整 SQL、BUFFERS 和三轮计划保留在证据目录，源码见后面的复现附件。

## 指标卡：订单-时间倒序分页

- 问题现象：见本卡实测查询与节点，避免把 LIMIT 返回行数误当成全量扫描消失。
- 基线（改造前）：
  - orders-user：Execution Time 三轮 0.024 / 0.028 / 0.024ms，中位 0.024ms；Index Scan(idx_orders_user_created; orders 扫描 10 行)。
  - orders-admin：Execution Time 三轮 127.914 / 132.953 / 121.138ms，中位 127.914ms；Seq Scan(orders; orders 扫描 100000 行)。
  - orders-admin-status：Execution Time 三轮 125.283 / 129.705 / 141.368ms，中位 129.705ms；Seq Scan(orders; orders 扫描 100000 行)。
- 目标：100k 代表数据下用户/管理员时间倒序首屏输入订单 ≤10 行，避免全表排序。
- 改造手段：idx_orders_created；保留既有用户范围索引，不改 SQL 或 API。
- 实测（改造后）：
  - orders-user：同数据同脚本三轮 0.057 / 0.060 / 0.064ms，中位 0.060ms；Index Scan(idx_orders_created; orders 扫描 10 行)。
  - orders-admin：同数据同脚本三轮 0.066 / 0.068 / 0.065ms，中位 0.066ms；Index Scan(idx_orders_created; orders 扫描 10 行)。
  - orders-admin-status：同数据同脚本三轮 0.071 / 0.070 / 0.063ms，中位 0.070ms；Index Scan(idx_orders_created; orders 扫描 10 行)。
- 副作用/回归：七组商品行序列/总数对照、91 项全量测试与指定 5 项管理端测试通过；管理端 12 组浏览器检查通过。相同计划的亚毫秒波动不归因于优化。原简化 approved before 44.597ms → 最终 scale after 0.103ms；ANALYZE 后用户查询原本就可选既有索引，不能把全部收益归给新增 DDL。稀疏用户/状态、深 offset 与精确 count 未证明常数复杂度。
- 结论：实测达标
- 复现命令（仓库根目录，无并行构建）：`node "$env:TEMP/jiyu26/sql-controlled-final.mjs"`。该 TEMP 辅助脚本与 XML 原文、完整 SQL、BUFFERS 和三轮计划保留在证据目录，源码见后面的复现附件。

## 指标卡：订单-购买意愿时间倒序分页

- 问题现象：见本卡实测查询与节点，避免把 LIMIT 返回行数误当成全量扫描消失。
- 基线（改造前）：
  - intents-admin：Execution Time 三轮 240.330 / 151.836 / 153.294ms，中位 153.294ms；Seq Scan(purchase_intent; purchase_intent 扫描 100000 行)；Seq Scan(sys_user; sys_user 扫描 2 行)；Seq Scan(product; product 扫描 100000 行)。
  - intents-admin-pending：Execution Time 三轮 259.412 / 146.904 / 270.636ms，中位 259.412ms；Seq Scan(purchase_intent; purchase_intent 扫描 100000 行)；Seq Scan(sys_user; sys_user 扫描 2 行)；Seq Scan(product; product 扫描 100000 行)。
  - intents-admin-type：Execution Time 三轮 151.212 / 138.157 / 129.124ms，中位 138.157ms；Seq Scan(purchase_intent; purchase_intent 扫描 100000 行)；Seq Scan(sys_user; sys_user 扫描 1 行)；Seq Scan(product; product 扫描 100000 行)。
  - intents-admin-product：Execution Time 三轮 0.174 / 0.069 / 0.062ms，中位 0.069ms；Index Scan(idx_purchase_intent_admin_filter; purchase_intent 扫描 1 行)；Seq Scan(sys_user; sys_user 扫描 1 行)；Index Scan(product_pkey; product 扫描 1 行)。
  - intents-user：Execution Time 三轮 0.109 / 0.080 / 0.076ms，中位 0.080ms；Index Scan(idx_purchase_intent_user_created; purchase_intent 扫描 21 行)；Seq Scan(sys_user; sys_user 扫描 1 行)；Index Scan(product_pkey; product 扫描 21 行)。
- 目标：100k 管理端无筛选/待处理首屏输入意愿 ≤20 行，CONSULT 样例 ≤40 行；保留精确商品过滤索引。
- 改造手段：idx_purchase_intent_created_id；原 SELECT/LEFT JOIN/过滤和排序不变。
- 实测（改造后）：
  - intents-admin：同数据同脚本三轮 0.142 / 0.145 / 0.160ms，中位 0.145ms；Index Scan(idx_purchase_intent_created_id; purchase_intent 扫描 20 行)；Seq Scan(sys_user; sys_user 扫描 1 行)；Index Scan(product_pkey; product 扫描 20 行)。
  - intents-admin-pending：同数据同脚本三轮 0.161 / 0.173 / 0.156ms，中位 0.161ms；Index Scan(idx_purchase_intent_created_id; purchase_intent 扫描 20 行)；Seq Scan(sys_user; sys_user 扫描 1 行)；Index Scan(product_pkey; product 扫描 20 行)。
  - intents-admin-type：同数据同脚本三轮 0.146 / 0.158 / 0.178ms，中位 0.158ms；Index Scan(idx_purchase_intent_created_id; purchase_intent 扫描 39 行)；Seq Scan(sys_user; sys_user 扫描 1 行)；Index Scan(product_pkey; product 扫描 20 行)。
  - intents-admin-product：同数据同脚本三轮 0.273 / 0.394 / 0.525ms，中位 0.394ms；Index Scan(idx_purchase_intent_admin_filter; purchase_intent 扫描 1 行)；Seq Scan(sys_user; sys_user 扫描 1 行)；Index Scan(product_pkey; product 扫描 1 行)。
  - intents-user：同数据同脚本三轮 0.295 / 0.337 / 0.329ms，中位 0.329ms；Index Scan(idx_purchase_intent_created_id; purchase_intent 扫描 20 行)；Seq Scan(sys_user; sys_user 扫描 1 行)；Index Scan(product_pkey; product 扫描 20 行)。
- 副作用/回归：七组商品行序列/总数对照、91 项全量测试与指定 5 项管理端测试通过；管理端 12 组浏览器检查通过。相同计划的亚毫秒波动不归因于优化。原简化 approved 1k/10k/100k before 为 0.336/2.860/56.928ms；10k 使用§8.1 裁决，禁止用旧 6.046ms。最终 after 见§8.4。用户/商品筛选的亚毫秒升降全部披露，不宣称所有选择率下该全局索引最优。
- 结论：实测达标
- 复现命令（仓库根目录，无并行构建）：`node "$env:TEMP/jiyu26/sql-controlled-final.mjs"`。该 TEMP 辅助脚本与 XML 原文、完整 SQL、BUFFERS 和三轮计划保留在证据目录，源码见后面的复现附件。

### 8.7 普通用户业务 API 三轮延迟

前后均 API 注册普通用户、用 SQL 在测试库激活后 API 登录；夹具为恢复演示商品/8 SKU、同一用户 2 订单、非空购物车，SKU1 初始库存 96。每个 GET 每轮预热 100、正式 50，三轮；客户端包含读取和解析完整响应，最近秩 p50/p95；共每端点每阶段 150 正式样本。每一正式/预热响应都检查 HTTP 200 且 code=OK，前后均无失败。API 样本与 100k SQL 合成测量是两种数据规模，不能以小夹具 API 时间证明 100k 完整 HTTP 延迟。

| GET | 阶段 | 轮 | p50 ms | p95 ms | max ms |
| --- | --- | ---: | ---: | ---: | ---: |
| /api/products?page=1&size=12 | before | 1 | 17.754 | 31.551 | 43.413 |
| /api/products?page=1&size=12 | before | 2 | 14.235 | 17.352 | 25.940 |
| /api/products?page=1&size=12 | before | 3 | 10.892 | 17.752 | 21.103 |
| /api/products/1 | before | 1 | 7.607 | 17.363 | 24.125 |
| /api/products/1 | before | 2 | 7.611 | 13.509 | 15.804 |
| /api/products/1 | before | 3 | 7.656 | 10.017 | 11.702 |
| /api/orders?page=1&size=10 | before | 1 | 9.863 | 16.618 | 51.098 |
| /api/orders?page=1&size=10 | before | 2 | 7.814 | 11.817 | 15.655 |
| /api/orders?page=1&size=10 | before | 3 | 8.870 | 10.515 | 14.327 |
| /api/cart | before | 1 | 5.310 | 6.190 | 11.854 |
| /api/cart | before | 2 | 4.640 | 5.264 | 9.308 |
| /api/cart | before | 3 | 4.904 | 5.822 | 8.856 |
| /api/products?page=1&size=12 | after | 1 | 12.652 | 15.866 | 25.309 |
| /api/products?page=1&size=12 | after | 2 | 12.752 | 17.556 | 25.125 |
| /api/products?page=1&size=12 | after | 3 | 11.819 | 15.231 | 21.444 |
| /api/products/1 | after | 1 | 7.953 | 15.902 | 21.208 |
| /api/products/1 | after | 2 | 8.670 | 10.974 | 20.006 |
| /api/products/1 | after | 3 | 8.662 | 13.800 | 53.446 |
| /api/orders?page=1&size=10 | after | 1 | 10.028 | 12.958 | 13.536 |
| /api/orders?page=1&size=10 | after | 2 | 8.996 | 10.088 | 10.535 |
| /api/orders?page=1&size=10 | after | 3 | 7.919 | 10.234 | 10.752 |
| /api/cart | after | 1 | 3.782 | 5.000 | 8.587 |
| /api/cart | after | 2 | 3.323 | 4.178 | 4.458 |
| /api/cart | after | 3 | 3.457 | 5.445 | 8.081 |

## 指标卡：商品-业务 API 延迟观测

- 问题现象：原报告§3.1 缺业务路径 API 延迟，此次补测。
- 基线/实测：每轮完整 p50/p95/max 见上表；三轮中位如下（ms）：
  - /api/products?page=1&size=12：before 14.235 / 17.752 / 25.940 → after 12.652 / 15.866 / 25.125（p50 / p95 / max 各自三轮中位）。
  - /api/products/1：before 7.611 / 13.509 / 15.804 → after 8.662 / 13.800 / 21.208（p50 / p95 / max 各自三轮中位）。
- 目标：补齐可复现三轮观测、全部响应正常，不虚构未拍板的 HTTP 延迟 SLA。
- 改造手段：仅记录上述 SQL/索引改动后的同口径结果，未做额外 API 优化或购物车代码改动。
- 副作用/回归：600 个正式 GET / 阶段均 HTTP 200 / OK；详情延迟的升高如实保留，未挑选样本。
- 结论：如实放弃（独立 API 延迟优化；小夹具及未定义数值 SLA 无法证明正式容量目标，交付观测数据）
- 复现命令：隔离后端启动并确认 18090 后，仓库根目录执行 `node app/backend/scripts/perf/measure-order-concurrency.mjs --base-url=http://127.0.0.1:18090 --mode=api --rounds=3 --output="$env:TEMP/jiyu26/api-repeat.json"`；结束自动复位并清空测试账号。

## 指标卡：订单-业务 API 与购物车参照

- 问题现象：原报告§3.1 缺业务路径 API 延迟，此次补测。
- 基线/实测：每轮完整 p50/p95/max 见上表；三轮中位如下（ms）：
  - /api/orders?page=1&size=10：before 8.870 / 11.817 / 15.655 → after 8.996 / 10.234 / 10.752（p50 / p95 / max 各自三轮中位）。
  - /api/cart：before 4.904 / 5.822 / 9.308 → after 3.457 / 5.000 / 8.081（p50 / p95 / max 各自三轮中位）。
- 目标：补齐可复现三轮观测、全部响应正常，不虚构未拍板的 HTTP 延迟 SLA。
- 改造手段：仅记录上述 SQL/索引改动后的同口径结果，未做额外 API 优化或购物车代码改动。
- 副作用/回归：600 个正式 GET / 阶段均 HTTP 200 / OK；详情延迟的升高如实保留，未挑选样本。
- 结论：如实放弃（独立 API 延迟优化；小夹具及未定义数值 SLA 无法证明正式容量目标，交付观测数据）
- 复现命令：隔离后端启动并确认 18090 后，仓库根目录执行 `node app/backend/scripts/perf/measure-order-concurrency.mjs --base-url=http://127.0.0.1:18090 --mode=api --rounds=3 --output="$env:TEMP/jiyu26/api-repeat.json"`；结束自动复位并清空测试账号。

### 8.8 七类并发/幂等 before / after

每阶段为 32 并发 × 3 批次 × 3 轮；每个场景 9 组 / 288 个逻辑请求，七类共 63 组。成功=HTTP200且OK，失败包含预期业务拒绝，不等于服务器错误。不同 key 创建只对已有 ORDER_STOCK_CONFLICT 有界重试（最多 64 次，退避 5×尝试数+i%7 ms），所有冲突样本均保留；低库存最终拒绝是 INSUFFICIENT_STOCK；状态竞争拒绝是 ORDER_STATE_INVALID。未出现重试耗尽、超时或意外 500。

“首次失败率”以未重试的首批请求计算；最终计数与首次计数分列，不能把重试成功冒充首次全部成功。逻辑延迟包含有界退避；每批 p50/p95/max 是 32 个操作的最近秩统计，表中“三轮中位”是先取同轮三批分位值中位、再取三轮中位，不是把九批分位数伪装成池化总体分位数。逐请求尝试数据及每批逻辑统计都在 JSON。

| 场景 | before 最终成功/失败 | after 最终成功/失败 | before → after 首次失败率 | before → after 尝试次数（含重试） | before → after 逻辑 p50/p95 ms 三轮中位 | 重复/超卖/少卖/库存差额 |
| --- | --- | --- | --- | --- | --- | --- |
| 同键重复创建 | 288/0 | 288/0 | 0.000% → 0.000% | 288 → 288 | 26.426/30.960 → 27.679/30.889 | 全部 0 |
| 不同键创建 | 288/0 | 288/0 | 87.847% → 85.417% | 1242 → 1215 | 109.142/445.056 → 114.769/372.873 | 全部 0 |
| 低库存抢购 | 72/216 | 72/216 | 86.111% → 86.458% | 643 → 667 | 78.150/88.287 → 70.438/85.682 | 全部 0 |
| 同单并发取消 | 9/279 | 9/279 | 96.875% → 96.875% | 288 → 288 | 24.724/28.180 → 32.983/35.167 | 全部 0 |
| 同单并发支付 | 9/279 | 9/279 | 96.875% → 96.875% | 288 → 288 | 22.116/26.408 → 19.033/22.352 | 全部 0 |
| 支付/取消交叉 | 9/279 | 9/279 | 96.875% → 96.875% | 288 → 288 | 24.274/27.404 → 21.872/23.848 | 全部 0 |
| 不同订单并发取消 | 288/0 | 288/0 | 0.000% → 0.000% | 288 → 288 | 57.438/98.969 → 57.468/100.841 | 全部 0 |

## 指标卡：订单-同键重复创建

- 问题现象：按 OrderService 的 INSERT ON CONFLICT 幂等键、库存版本条件扣减、支付/取消条件 UPDATE 与原子回补，核验竞争下的实际行为。
- 基线（改造前）：32 并发、3×3 组；成功/失败 288/0，首次代码 {"200:OK":288}，首次失败率 0.000%，总尝试 288；重复订单/超卖/库存差额均0。
- 目标：重复订单、超卖、少卖与库存守恒差额均为0；每组只生成 1 单且 32 次返回同一 ID；初始96、扣2、余94。
- 改造手段：未修改订单业务逻辑；基线实测已满足上述正确性目标，不引入缓存、中间件或新依赖。
- 实测（改造后）：相同脚本、数据与并发口径，成功/失败 288/0，首次代码 {"200:OK":288}，最终代码 {"200:OK":288}，首次失败率 0.000%，总尝试 288；重复订单/超卖/少卖/库存差额均0。
- 延迟（ms，单轮三批统计的中位，逻辑 p50 / p95 / max；首轮请求 p50 / p95 另列）：

| 阶段 | 轮 | 逻辑 p50 | 逻辑 p95 | 逻辑 max | 首次 p50 | 首次 p95 |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| before | 1 | 43.855 | 46.310 | 46.463 | 43.855 | 46.310 |
| before | 2 | 26.426 | 30.960 | 32.096 | 26.426 | 30.960 |
| before | 3 | 24.015 | 26.344 | 26.465 | 24.015 | 26.344 |
| after | 1 | 29.261 | 30.889 | 30.993 | 29.261 | 30.889 |
| after | 2 | 27.679 | 31.819 | 32.031 | 27.679 | 31.819 |
| after | 3 | 20.661 | 23.716 | 23.811 | 20.661 | 23.716 |

- 库存/终态：每组只生成 1 单且 32 次返回同一 ID；初始96、扣2、余94。 
- 副作用/回归：前后各9组所有断言通过。创建冲突率未优化；状态竞争的279次拒绝是已有契约，只能以库存/幂等正确性达标，不能宣称写入延迟或首次成功率 SLA 达标。
- 结论：实测达标
- 复现命令：隔离实例准备好后执行 `node app/backend/scripts/perf/measure-order-concurrency.mjs --base-url=http://127.0.0.1:18090 --mode=concurrency --concurrency=32 --rounds=3 --batches=3 --output="$env:TEMP/jiyu26/concurrency-repeat.json"`，七类按固定顺序全部运行；不清除失败样本。结束自动 reset，随后如需管理员手测应重启隔离实例准备账号。

## 指标卡：订单-不同键创建

- 问题现象：按 OrderService 的 INSERT ON CONFLICT 幂等键、库存版本条件扣减、支付/取消条件 UPDATE 与原子回补，核验竞争下的实际行为。
- 基线（改造前）：32 并发、3×3 组；成功/失败 288/0，首次代码 {"200:OK":35,"200:ORDER_STOCK_CONFLICT":253}，首次失败率 87.847%，总尝试 1242；重复订单/超卖/库存差额均0。
- 目标：重复订单、超卖、少卖与库存守恒差额均为0；每组 32 不同单，初始96、扣32、余64；全部完成。
- 改造手段：未修改订单业务逻辑；基线实测已满足上述正确性目标，不引入缓存、中间件或新依赖。
- 实测（改造后）：相同脚本、数据与并发口径，成功/失败 288/0，首次代码 {"200:OK":42,"200:ORDER_STOCK_CONFLICT":246}，最终代码 {"200:OK":288}，首次失败率 85.417%，总尝试 1215；重复订单/超卖/少卖/库存差额均0。
- 延迟（ms，单轮三批统计的中位，逻辑 p50 / p95 / max；首轮请求 p50 / p95 另列）：

| 阶段 | 轮 | 逻辑 p50 | 逻辑 p95 | 逻辑 max | 首次 p50 | 首次 p95 |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| before | 1 | 197.514 | 445.056 | 494.521 | 89.026 | 98.804 |
| before | 2 | 108.385 | 398.447 | 462.672 | 32.469 | 39.741 |
| before | 3 | 109.142 | 477.760 | 546.565 | 21.561 | 38.674 |
| after | 1 | 207.799 | 370.292 | 428.718 | 42.038 | 53.764 |
| after | 2 | 114.769 | 372.873 | 435.266 | 30.583 | 42.649 |
| after | 3 | 111.803 | 491.217 | 569.003 | 26.104 | 42.786 |

- 库存/终态：每组 32 不同单，初始96、扣32、余64；全部完成。 
- 副作用/回归：前后各9组所有断言通过。创建冲突率未优化；状态竞争的279次拒绝是已有契约，只能以库存/幂等正确性达标，不能宣称写入延迟或首次成功率 SLA 达标。
- 结论：实测达标
- 复现命令：隔离实例准备好后执行 `node app/backend/scripts/perf/measure-order-concurrency.mjs --base-url=http://127.0.0.1:18090 --mode=concurrency --concurrency=32 --rounds=3 --batches=3 --output="$env:TEMP/jiyu26/concurrency-repeat.json"`，七类按固定顺序全部运行；不清除失败样本。结束自动 reset，随后如需管理员手测应重启隔离实例准备账号。

## 指标卡：订单-低库存抢购

- 问题现象：按 OrderService 的 INSERT ON CONFLICT 幂等键、库存版本条件扣减、支付/取消条件 UPDATE 与原子回补，核验竞争下的实际行为。
- 基线（改造前）：32 并发、3×3 组；成功/失败 72/216，首次代码 {"200:OK":40,"200:ORDER_STOCK_CONFLICT":248}，首次失败率 86.111%，总尝试 643；重复订单/超卖/库存差额均0。
- 目标：重复订单、超卖、少卖与库存守恒差额均为0；每组初始8、生成8单扣8、余0；8成功/24库存不足，无少卖。
- 改造手段：未修改订单业务逻辑；基线实测已满足上述正确性目标，不引入缓存、中间件或新依赖。
- 实测（改造后）：相同脚本、数据与并发口径，成功/失败 72/216，首次代码 {"200:OK":39,"200:ORDER_STOCK_CONFLICT":249}，最终代码 {"200:OK":72,"200:INSUFFICIENT_STOCK":216}，首次失败率 86.458%，总尝试 667；重复订单/超卖/少卖/库存差额均0。
- 延迟（ms，单轮三批统计的中位，逻辑 p50 / p95 / max；首轮请求 p50 / p95 另列）：

| 阶段 | 轮 | 逻辑 p50 | 逻辑 p95 | 逻辑 max | 首次 p50 | 首次 p95 |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| before | 1 | 127.079 | 153.061 | 154.304 | 46.348 | 82.500 |
| before | 2 | 78.150 | 88.287 | 88.589 | 30.319 | 40.333 |
| before | 3 | 67.222 | 84.984 | 87.005 | 23.058 | 36.540 |
| after | 1 | 82.492 | 102.627 | 102.661 | 38.346 | 47.764 |
| after | 2 | 70.438 | 85.682 | 85.904 | 44.245 | 47.769 |
| after | 3 | 66.567 | 77.119 | 78.806 | 23.959 | 35.151 |

- 库存/终态：每组初始8、生成8单扣8、余0；8成功/24库存不足，无少卖。 
- 副作用/回归：前后各9组所有断言通过。创建冲突率未优化；状态竞争的279次拒绝是已有契约，只能以库存/幂等正确性达标，不能宣称写入延迟或首次成功率 SLA 达标。
- 结论：实测达标
- 复现命令：隔离实例准备好后执行 `node app/backend/scripts/perf/measure-order-concurrency.mjs --base-url=http://127.0.0.1:18090 --mode=concurrency --concurrency=32 --rounds=3 --batches=3 --output="$env:TEMP/jiyu26/concurrency-repeat.json"`，七类按固定顺序全部运行；不清除失败样本。结束自动 reset，随后如需管理员手测应重启隔离实例准备账号。

## 指标卡：订单-同单并发取消

- 问题现象：按 OrderService 的 INSERT ON CONFLICT 幂等键、库存版本条件扣减、支付/取消条件 UPDATE 与原子回补，核验竞争下的实际行为。
- 基线（改造前）：32 并发、3×3 组；成功/失败 9/279，首次代码 {"200:ORDER_STATE_INVALID":279,"200:OK":9}，首次失败率 96.875%，总尝试 288；重复订单/超卖/库存差额均0。
- 目标：重复订单、超卖、少卖与库存守恒差额均为0；每组仅1次取消迁移，初始96先扣2，再只回补2至96。
- 改造手段：未修改订单业务逻辑；基线实测已满足上述正确性目标，不引入缓存、中间件或新依赖。
- 实测（改造后）：相同脚本、数据与并发口径，成功/失败 9/279，首次代码 {"200:ORDER_STATE_INVALID":279,"200:OK":9}，最终代码 {"200:ORDER_STATE_INVALID":279,"200:OK":9}，首次失败率 96.875%，总尝试 288；重复订单/超卖/少卖/库存差额均0。
- 延迟（ms，单轮三批统计的中位，逻辑 p50 / p95 / max；首轮请求 p50 / p95 另列）：

| 阶段 | 轮 | 逻辑 p50 | 逻辑 p95 | 逻辑 max | 首次 p50 | 首次 p95 |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| before | 1 | 30.431 | 34.213 | 34.544 | 30.431 | 34.213 |
| before | 2 | 24.363 | 27.089 | 27.163 | 24.363 | 27.089 |
| before | 3 | 24.724 | 28.180 | 29.577 | 24.724 | 28.180 |
| after | 1 | 32.983 | 35.167 | 35.584 | 32.983 | 35.167 |
| after | 2 | 33.464 | 35.926 | 36.681 | 33.464 | 35.926 |
| after | 3 | 20.910 | 26.027 | 26.158 | 20.910 | 26.027 |

- 库存/终态：每组仅1次取消迁移，初始96先扣2，再只回补2至96。 
- 副作用/回归：前后各9组所有断言通过。创建冲突率未优化；状态竞争的279次拒绝是已有契约，只能以库存/幂等正确性达标，不能宣称写入延迟或首次成功率 SLA 达标。
- 结论：实测达标
- 复现命令：隔离实例准备好后执行 `node app/backend/scripts/perf/measure-order-concurrency.mjs --base-url=http://127.0.0.1:18090 --mode=concurrency --concurrency=32 --rounds=3 --batches=3 --output="$env:TEMP/jiyu26/concurrency-repeat.json"`，七类按固定顺序全部运行；不清除失败样本。结束自动 reset，随后如需管理员手测应重启隔离实例准备账号。

## 指标卡：订单-同单并发支付

- 问题现象：按 OrderService 的 INSERT ON CONFLICT 幂等键、库存版本条件扣减、支付/取消条件 UPDATE 与原子回补，核验竞争下的实际行为。
- 基线（改造前）：32 并发、3×3 组；成功/失败 9/279，首次代码 {"200:ORDER_STATE_INVALID":279,"200:OK":9}，首次失败率 96.875%，总尝试 288；重复订单/超卖/库存差额均0。
- 目标：重复订单、超卖、少卖与库存守恒差额均为0；每组仅1次支付迁移，初始96扣2、已支付余94。
- 改造手段：未修改订单业务逻辑；基线实测已满足上述正确性目标，不引入缓存、中间件或新依赖。
- 实测（改造后）：相同脚本、数据与并发口径，成功/失败 9/279，首次代码 {"200:ORDER_STATE_INVALID":279,"200:OK":9}，最终代码 {"200:ORDER_STATE_INVALID":279,"200:OK":9}，首次失败率 96.875%，总尝试 288；重复订单/超卖/少卖/库存差额均0。
- 延迟（ms，单轮三批统计的中位，逻辑 p50 / p95 / max；首轮请求 p50 / p95 另列）：

| 阶段 | 轮 | 逻辑 p50 | 逻辑 p95 | 逻辑 max | 首次 p50 | 首次 p95 |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| before | 1 | 28.209 | 30.728 | 32.414 | 28.209 | 30.728 |
| before | 2 | 22.116 | 26.408 | 27.562 | 22.116 | 26.408 |
| before | 3 | 20.656 | 23.517 | 23.769 | 20.656 | 23.517 |
| after | 1 | 23.836 | 27.400 | 28.223 | 23.836 | 27.400 |
| after | 2 | 19.033 | 22.352 | 22.560 | 19.033 | 22.352 |
| after | 3 | 18.805 | 21.181 | 22.058 | 18.805 | 21.181 |

- 库存/终态：每组仅1次支付迁移，初始96扣2、已支付余94。 
- 副作用/回归：前后各9组所有断言通过。创建冲突率未优化；状态竞争的279次拒绝是已有契约，只能以库存/幂等正确性达标，不能宣称写入延迟或首次成功率 SLA 达标。
- 结论：实测达标
- 复现命令：隔离实例准备好后执行 `node app/backend/scripts/perf/measure-order-concurrency.mjs --base-url=http://127.0.0.1:18090 --mode=concurrency --concurrency=32 --rounds=3 --batches=3 --output="$env:TEMP/jiyu26/concurrency-repeat.json"`，七类按固定顺序全部运行；不清除失败样本。结束自动 reset，随后如需管理员手测应重启隔离实例准备账号。

## 指标卡：订单-支付/取消交叉

- 问题现象：按 OrderService 的 INSERT ON CONFLICT 幂等键、库存版本条件扣减、支付/取消条件 UPDATE 与原子回补，核验竞争下的实际行为。
- 基线（改造前）：32 并发、3×3 组；成功/失败 9/279，首次代码 {"200:OK":9,"200:ORDER_STATE_INVALID":279}，首次失败率 96.875%，总尝试 288；重复订单/超卖/库存差额均0。
- 目标：重复订单、超卖、少卖与库存守恒差额均为0；每组仅1个终态；支付余94、取消余96，无pending残留或重复回补。
- 改造手段：未修改订单业务逻辑；基线实测已满足上述正确性目标，不引入缓存、中间件或新依赖。
- 实测（改造后）：相同脚本、数据与并发口径，成功/失败 9/279，首次代码 {"200:ORDER_STATE_INVALID":279,"200:OK":9}，最终代码 {"200:ORDER_STATE_INVALID":279,"200:OK":9}，首次失败率 96.875%，总尝试 288；重复订单/超卖/少卖/库存差额均0。
- 延迟（ms，单轮三批统计的中位，逻辑 p50 / p95 / max；首轮请求 p50 / p95 另列）：

| 阶段 | 轮 | 逻辑 p50 | 逻辑 p95 | 逻辑 max | 首次 p50 | 首次 p95 |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| before | 1 | 44.789 | 47.403 | 47.537 | 44.789 | 47.403 |
| before | 2 | 24.274 | 27.404 | 28.556 | 24.274 | 27.404 |
| before | 3 | 19.331 | 22.260 | 22.440 | 19.331 | 22.260 |
| after | 1 | 27.948 | 32.743 | 32.983 | 27.948 | 32.743 |
| after | 2 | 18.004 | 20.290 | 20.560 | 18.004 | 20.290 |
| after | 3 | 21.872 | 23.848 | 24.379 | 21.872 | 23.848 |

- 库存/终态：每组仅1个终态；支付余94、取消余96，无pending残留或重复回补。 9组 before 已支付/取消=9/0，after=9/0，竞争胜者不预设。
- 副作用/回归：前后各9组所有断言通过。创建冲突率未优化；状态竞争的279次拒绝是已有契约，只能以库存/幂等正确性达标，不能宣称写入延迟或首次成功率 SLA 达标。
- 结论：实测达标
- 复现命令：隔离实例准备好后执行 `node app/backend/scripts/perf/measure-order-concurrency.mjs --base-url=http://127.0.0.1:18090 --mode=concurrency --concurrency=32 --rounds=3 --batches=3 --output="$env:TEMP/jiyu26/concurrency-repeat.json"`，七类按固定顺序全部运行；不清除失败样本。结束自动 reset，随后如需管理员手测应重启隔离实例准备账号。

## 指标卡：订单-不同订单并发取消

- 问题现象：按 OrderService 的 INSERT ON CONFLICT 幂等键、库存版本条件扣减、支付/取消条件 UPDATE 与原子回补，核验竞争下的实际行为。
- 基线（改造前）：32 并发、3×3 组；成功/失败 288/0，首次代码 {"200:OK":288}，首次失败率 0.000%，总尝试 288；重复订单/超卖/库存差额均0。
- 目标：重复订单、超卖、少卖与库存守恒差额均为0；每组32不同订单取消全部成功，初始96扣32后回补32至96。
- 改造手段：未修改订单业务逻辑；基线实测已满足上述正确性目标，不引入缓存、中间件或新依赖。
- 实测（改造后）：相同脚本、数据与并发口径，成功/失败 288/0，首次代码 {"200:OK":288}，最终代码 {"200:OK":288}，首次失败率 0.000%，总尝试 288；重复订单/超卖/少卖/库存差额均0。
- 延迟（ms，单轮三批统计的中位，逻辑 p50 / p95 / max；首轮请求 p50 / p95 另列）：

| 阶段 | 轮 | 逻辑 p50 | 逻辑 p95 | 逻辑 max | 首次 p50 | 首次 p95 |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| before | 1 | 57.438 | 104.722 | 107.571 | 57.438 | 104.722 |
| before | 2 | 58.206 | 98.969 | 101.626 | 58.206 | 98.969 |
| before | 3 | 52.994 | 92.863 | 95.916 | 52.994 | 92.863 |
| after | 1 | 57.468 | 109.998 | 112.639 | 57.468 | 109.998 |
| after | 2 | 64.686 | 100.841 | 103.576 | 64.686 | 100.841 |
| after | 3 | 50.087 | 81.860 | 84.564 | 50.087 | 81.860 |

- 库存/终态：每组32不同订单取消全部成功，初始96扣32后回补32至96。 
- 副作用/回归：前后各9组所有断言通过。创建冲突率未优化；状态竞争的279次拒绝是已有契约，只能以库存/幂等正确性达标，不能宣称写入延迟或首次成功率 SLA 达标。
- 结论：实测达标
- 复现命令：隔离实例准备好后执行 `node app/backend/scripts/perf/measure-order-concurrency.mjs --base-url=http://127.0.0.1:18090 --mode=concurrency --concurrency=32 --rounds=3 --batches=3 --output="$env:TEMP/jiyu26/concurrency-repeat.json"`，七类按固定顺序全部运行；不清除失败样本。结束自动 reset，随后如需管理员手测应重启隔离实例准备账号。

### 8.9 V23 与两库 schema

V23 完整内容如下（三条索引均服务已验证真实查询；未保留仅为旧简化排序构造的死迁移）：

```sql
-- 服务商品推荐分页：recommended DESC、id DESC；配合逐商品 SKU 汇总，使首页只读取所需商品。
-- title/created_at 覆盖旧简化基线查询，计划从 Seq Scan 转为 Index Only Scan + Incremental Sort。
CREATE INDEX idx_product_on_sale_recommended_id
    ON product (recommended DESC, id DESC)
    INCLUDE (title, created_at)
    WHERE status = 'ON_SALE';

-- 服务管理端订单时间倒序与状态筛选分页；避免读取全部订单后排序，预期 Index Scan + Limit。
-- 用户列表仍可选择既有 user_id/created_at 索引，不替换其用户范围检索能力。
CREATE INDEX idx_orders_created ON orders (created_at DESC);

-- 服务购买意愿管理端 created_at DESC、id DESC 分页及旧 status=PENDING 简化基线。
-- 可选筛选在有序读取时应用，精确 product_id 等条件仍可选择既有过滤索引。
CREATE INDEX idx_purchase_intent_created_id ON purchase_intent (created_at DESC, id DESC);

```

测试库由 mvn verify 应用 V23；主库使用当前后端已有 Flyway/PostgreSQL 依赖运行一次 Flyway migrate（TEMP Java 源码，不引入依赖、不启动业务调度），结果 migrationsExecuted=1、22 → 23。现有 Flyway 对 PostgreSQL18.6 发出最高测试支持17的提示；实际 validate/migrate 均成功，未升级依赖。最终只读核对：

```text
jiyu|23|-1102591540|true
jiyu_test|23|-1102591540|true
```

两库 schema **23 / 23**，最新迁移 checksum **-1102591540** 相同，三个索引均存在。既有 V1–V22 未改写。只读核对命令（密码由环境注入，不放在命令参数）：

```powershell
$env:PGPASSWORD = $env:DB_PASSWORD
foreach ($databaseName in @('jiyu', 'jiyu_test')) {
  & 'E:/PostgreSQL/18/bin/psql.exe' -X --no-password -U postgres -d $databaseName -At -c "SELECT current_database(),version,checksum,success FROM flyway_schema_history ORDER BY installed_rank DESC LIMIT 1;"
}
```

### 8.10 门禁、浏览器结果与清理

在 app/backend 串行执行：

```powershell
mvn -q verify
mvn -q "-Dtest=AdminProductIntegrationTest,AdminOrderIntegrationTest" test
```

最终退出码均0；verify **91 tests / 19 suites，0 failures / errors / skipped**，指定测试 **5 tests（商品2、订单3），0 failures / errors / skipped**。全量 Surefire XML 在指定测试覆盖前复制到 TEMP 保存。新增测试最初将无可售 SKU 的空价格误断言为0，失败后按既有 null 契约修正；另一次因 Java 混合行尾失败，经 Spotless 修复。两次失败日志保留为 mvn-verify.log / mvn-verify-final.log，最终完整通过日志为 mvn-verify-success.log，不能以失败后仅跑局部测试代替全量通过。

浏览器：隔离新后端 18090 + Vite 管理端5174/--strictPort，VITE_API_PROXY_TARGET=http://127.0.0.1:18090。Vite 此机绑定 ::1，实际访问 http://localhost:5174；首次使用127.0.0.1前端地址因监听地址不匹配超时，失败输出保留，修正访问地址后完整通过。先预热并等待 Vite 首次 re-optimize/页面重载，再在 Chrome 真实表单输入 review_admin 登录；未注入 localStorage 令牌。测试库中管理员免首次改密标志、演示商品空封面/空 images、三笔 API 创建订单（1笔已支付）是测试夹具，不是产品修改。测试包含真实页面内容、API200/OK、商品ID倒序和订单created_at倒序；控制台、运行异常及HTTP错误由CDP事件捕获。

| 路由 | 配置视口 | document client / scroll 宽 | 横向溢出 | 数据/排序 | 控制台/网络错误 |
| --- | --- | --- | --- | --- | ---: |
| /products | 1440×900 | 1440 / 1440 | 无 | 通过 | 0 |
| /products/1 | 1440×900 | 1425 / 1425 | 无 | 通过 | 0 |
| /orders | 1440×900 | 1440 / 1440 | 无 | 通过 | 0 |
| /orders/4 | 1440×900 | 1440 / 1440 | 无 | 通过 | 0 |
| /products | 1024×768 | 1009 / 1009 | 无 | 通过 | 0 |
| /products/1 | 1024×768 | 1009 / 1009 | 无 | 通过 | 0 |
| /orders | 1024×768 | 1024 / 1024 | 无 | 通过 | 0 |
| /orders/4 | 1024×768 | 1009 / 1009 | 无 | 通过 | 0 |
| /products | 390×844 | 375 / 375 | 无 | 通过 | 0 |
| /products/1 | 390×844 | 375 / 375 | 无 | 通过 | 0 |
| /orders | 390×844 | 375 / 375 | 无 | 通过 | 0 |
| /orders/4 | 390×844 | 375 / 375 | 无 | 通过 | 0 |

12组均通过，预热/登录错误0。390px商品表格使用既有容器内横向滚动，文档无横向溢出；不是声明所有表格列同时可见。截图 smoke-{width}-{route}.png 保留 TEMP，执行者另人工查看了390商品页和1440订单详情。浏览器未实施创建/编辑/发货操作，所需数据夹具经 API/测试SQL准备。

最后一次 API/并发脚本 resetCompleted=true：jiyu_test 商品5、SKU8、用户0、订单0、购买意愿0；数据复位不动 schema_history。自建后端/Vite/Chrome均停止，未停止用户原有进程。由于最终复位清空测试管理员，后续手测应重新启动隔离实例准备管理员。

### 8.11 复现命令、证据附件与最终限制

现有 measure-sql-scale.ps1 完全未改：在 app/backend 执行以下循环，无并行构建，原脚本每次自动检查并复位 jiyu_test：

```powershell
foreach ($round in 1..3) {
  powershell.exe -NoProfile -ExecutionPolicy Bypass -File ./scripts/perf/measure-sql-scale.ps1 -PsqlPath "E:/PostgreSQL/18/bin/psql.exe" -Output "$env:TEMP/jiyu26/sql-scale-repeat-$round.json"
}
```

真实 SQL 与事务对照 TEMP 脚本的完整源码附后，运行前需当前 V23 和原 XML 快照。快照可从本轮 HEAD 导出为 UTF-8，不能从已改写的 XML 假造 before；仓库根目录执行：

```powershell
$beforeXml = git show HEAD:app/backend/src/main/resources/mapper/product/ProductPageQuery.xml
[System.IO.File]::WriteAllText((Join-Path $env:TEMP "jiyu26/ProductPageQuery-before.xml"), ($beforeXml -join "`n"), [System.Text.UTF8Encoding]::new($false))
node "$env:TEMP/jiyu26/sql-controlled-final.mjs"
```

该脚本只连接 jiyu_test、合成100k、ANALYZE、事务内撤索引/重放旧SQL/ROLLBACK、三轮真实after、完整行序列和count对照、finally复位。不要在已应用V23的库直接重跑早期试建/删除索引的 sql-validation.mjs；使用受控事务版本。启动隔离后端、普通用户 API/并发与浏览器 TEMP 辅助代码也作为复现附件保留。主库 migrate 复现使用现有 jar 的 BOOT-INF/lib，源码 MigrateJiyu26.java 仅 Flyway configure/dataSource/location/migrate；无需安装任何新依赖。

本次实际 before/after 都执行 all 模式，完整复现命令如下；脚本重置会清空管理员，之后做浏览器时须重启隔离后端：

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "$env:TEMP/jiyu26/start-backend.ps1" -Phase repeat
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "$env:TEMP/jiyu26/check-load.ps1"
node app/backend/scripts/perf/measure-order-concurrency.mjs --base-url=http://127.0.0.1:18090 --mode=all --rounds=3 --batches=3 --concurrency=32 --output="$env:TEMP/jiyu26/api-concurrency-repeat.json"
# 重启隔离后端后再执行管理端预热/登录/四路由三视口（前端5174必须空闲）
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "$env:TEMP/jiyu26/start-admin.ps1"
node "$env:TEMP/jiyu26/browser-smoke.mjs"
```

上述后端启动/浏览器辅助脚本、负载检查脚本均已保存 TEMP；重启前只停止自己启动且已核对 PID 的进程。before 服务源码为本轮 HEAD，after 为本轮五文件工作区；真实SQL before 快照对应同一 HEAD。主库迁移实际命令为 `java --class-path "$env:TEMP/jiyu26/flyway-libs/*" "$env:TEMP/jiyu26/MigrateJiyu26.java"`（依赖仅取已构建jar现有BOOT-INF/lib）。计划中的并行节点 Actual Rows 是各循环平均值，乘 loops 时可能出现EXPLAIN四舍五入的1行误差，完整BUFFERS/节点以原始JSON为准。

证据摘要（SHA-256，全部原始轮次/计划保留，不只保留中位）：

| 证据文件（TEMP/jiyu26） | SHA-256 |
| --- | --- |
| api-concurrency-before.json | b5e3edf0962d31493e98420b9b88705fa55a0a6cbd7282edb135463efdd14eff |
| api-concurrency-after.json | 79783781bef0ed133c51d8f88562a9c1f9dc7f080fecfec4e09a1c236d2cacee |
| sql-validation.json | 86f04949d8516a60063786a3f2cc95dd08d13709d28f9d6fb5d3e7ac2805e2e1 |
| sql-after-real.json | 0a0f3b861fdec62cee775d9ea25736a6d6cccc1926247ab29657f79dcc3d3fc1 |
| sql-scale-after-1.json | aa60f1592fe502b8e9ac2e49d40ce9ec0265776d5a9021a30e9ee0e980f89d6c |
| sql-scale-after-2.json | c1e75f5ad9ad1fb8a7b83476878cf7d59eee171776e8da1a4bd5dea1951afba3 |
| sql-scale-after-3.json | 3dbb2e49dbf78eb8bf45dd843f3b5a1b772cf2dcd0c992d54ebdac4340c3b380 |
| browser-smoke.json | 28c0639670d4359e3b99bda4fd72bd97fdb23bf0ffb76c7f2b00d2837c2054f8 |
| verify-summary.json | 55e3b276071c4152e27bb2be4c7cffb8682ad1d6d495d1a1c51f0525b85bc2ec |
| schema-jiyu.txt | 9ea2bb25b7a535d3537e57847b8e88dfe702f63796829fb781f2a69e15c0e231 |
| schema-jiyu_test.txt | cdf055622e8ef528016133734f439ad84f505e871831058300fb20858fef3da9 |
| sql-controlled-final.mjs | f389741565d5f5e86ec164e0d02ce2382533f4e947686be808c27f2653e8cd6c |
| browser-smoke.mjs | eb0c70ed3f8bbd61b4fd223a6f2ee8ae18dd8b7cffa63ee492025752395ed106 |
| start-backend.ps1 | fba6797e42f9e2b3327fe4c994dd65006acd69a8490ababaf788b25a5c2b17d1 |
| start-admin.ps1 | 14ab64b10fbf6310d276419b93f9acee3dbf3eb15ff73b7f059c28f4fa1d87ee |
| check-load.ps1 | fbbcf2f11191462bc629fc1082c1acf1cc4ac3097809d0e74799837294f1bfd3 |
| MigrateJiyu26.java | 407aebd761197de3b6d33ea8c2b48e03d6aa20b1264749bf9f3b6348566285a1 |

未执行/限制：

1. 旧简化商品排序仍 Seq Scan、销量/价格排序仍全量聚合，按指标卡如实放弃进一步优化；不以时间下降冒充复杂度目标关闭。
2. 稀疏分类/用户/状态筛选、深 offset、真实倾斜数据、百万档与端到端100k HTTP容量未测；精确count、订单明细逐条计数与真实流量延迟未优化。均不写“通过”。
3. 不同 key 创建首次冲突率仍高；正确性经有界重试达标，未承诺一次请求成功率/延迟SLA。此次9组/场景是有限并发证据，不能推出所有隔离级别/故障条件下都正确。网络中断、DB故障与持续压测未做。
4. 原任务书所有必做SQL复测、普通用户API、七类并发、索引/语义验证、两库schema、两条Maven门禁与浏览器四路由三视口已执行；上述性能覆盖限制是实测边界。未跑前端build（本轮无前端改动），未引入任何缓存/中间件/新依赖，未改API响应结构；未执行2-7/2-8、未提交、未推送。
5. 以上为执行者实测记录，不是新增正式Review或替审批者写通过结论；等待审批者另发提交指令。

<details>
<summary>真实SQL受控三轮复现脚本完整源码（保存到 TEMP/jiyu26/sql-controlled-final.mjs）</summary>

```javascript
import fs from 'node:fs';
import path from 'node:path';
import {execFileSync} from 'node:child_process';
const root=process.cwd(),art=path.join(process.env.TEMP,'jiyu26');
const env={...process.env,PGUSER:process.env.DB_USERNAME||'postgres',PGPASSWORD:process.env.DB_PASSWORD,PGCLIENTENCODING:'UTF8'};
const psql='E:/PostgreSQL/18/bin/psql.exe';
const sql=s=>execFileSync(psql,['-X','--no-password','-v','ON_ERROR_STOP=1','-A','-t','-d','jiyu_test','-f','-'],{env,input:s,encoding:'utf8',maxBuffer:32*1024*1024}).trim();
if(sql('SELECT current_database()')!=='jiyu_test')throw Error('Wrong database');
const scale=fs.readFileSync('app/backend/scripts/perf/measure-sql-scale.ps1','utf8').match(/\$seedSql = @"\r?\n([\s\S]*?)\r?\n"@/)[1].replaceAll('$ScaleSize','100000');
const decode=s=>s.replaceAll('&gt;','>').replaceAll('&lt;','<').replaceAll('&amp;','&');
function parse(text){const root={tag:'root',children:[]},stack=[root];for(const t of text.match(/<\/?[^>]+>|[^<]+/g)||[]){if(t.startsWith('</'))stack.pop();else if(t.startsWith('<')){const tag=t.match(/^<(\w+)/)?.[1];if(!tag)continue;const attrs={};for(const m of t.matchAll(/(\w+)="([^"]*)"/g))attrs[m[1]]=m[2];const n={tag,attrs,children:[]};stack.at(-1).children.push(n);if(!t.endsWith('/>'))stack.push(n);}else stack.at(-1).children.push(t);}return root;}
const literal=x=>x===null?'NULL':typeof x==='number'?String(x):"'"+String(x).replaceAll("'","''")+"'";
function mapperSql(file,id,params){const content=fs.readFileSync(file,'utf8');const fragments=Object.fromEntries([...content.matchAll(/<sql id="([^"]+)">([\s\S]*?)<\/sql>/g)].map(m=>[m[1],m[2]]));const body=content.match(new RegExp('<select id="'+id+'"[^>]*>([\\s\\S]*?)<\\/select>'))[1];const condition=t=>Function(...Object.keys(params),'return '+decode(t).replace(/\band\b/g,'&&').replace(/\bor\b/g,'||'))(...Object.values(params));const emit=n=>{if(typeof n==='string')return n;if(n.tag==='bind'){params[n.attrs.name]=condition(n.attrs.value);return '';}if(n.tag==='if'||n.tag==='when')return condition(n.attrs.test)?n.children.map(emit).join(''):'';if(n.tag==='choose'){const c=n.children.find(c=>typeof c!=='string'&&c.tag==='when'&&condition(c.attrs.test))||n.children.find(c=>typeof c!=='string'&&c.tag==='otherwise');return c?c.children.map(emit).join(''):'';}if(n.tag==='include')return fragments[n.attrs.refid];return n.children.map(emit).join('');};return decode(emit(parse(body))).replace(/#\{([^}]+)\}/g,(_,key)=>literal(key.split('.').reduce((a,k)=>a[k],params))).replace(/\s+/g,' ').trim();}
const productFile='app/backend/src/main/resources/mapper/product/ProductPageQuery.xml';
const intentFile='app/backend/src/main/resources/mapper/intent/PurchaseIntentMapper.xml';
const product=opts=>mapperSql(productFile,'selectPageQuery',{query:{categoryId:null,brand:null,keyword:null,minPriceCents:null,maxPriceCents:null,stockLevel:null,sort:'default',...opts}});
const adminProduct=opts=>mapperSql(productFile,'selectAdminPageQuery',{categoryId:null,status:null,recommended:null,...opts});
const intent=opts=>mapperSql(intentFile,'selectAdminPage',{status:null,type:null,productId:null,...opts});
const baseline=Object.fromEntries([...fs.readFileSync('app/backend/scripts/perf/explain-sql.ps1','utf8').matchAll(/name = "([^"]+)"; sql = "([^"]+)"/g)].filter(m=>['products-page','orders-page','purchase-intents'].includes(m[1])).map(m=>['legacy-'+m[1],m[2]]));
const business={
 'web-default':product({})+' LIMIT 12 OFFSET 0',
 'web-recommended':product({sort:'recommended'})+' LIMIT 12 OFFSET 0',
 'web-sales':product({sort:'sales'})+' LIMIT 12 OFFSET 0',
 'web-price':product({sort:'price_asc'})+' LIMIT 12 OFFSET 0',
 'web-price-filter':product({minPriceCents:1200,maxPriceCents:1500,stockLevel:{name:()=> 'LOW'}})+' LIMIT 12 OFFSET 0',
 'admin-products':adminProduct({})+' LIMIT 10 OFFSET 0',
 'admin-products-filter':adminProduct({status:'ON_SALE',recommended:true})+' LIMIT 10 OFFSET 0',
 'orders-user':'SELECT * FROM orders WHERE user_id=1 ORDER BY created_at DESC LIMIT 10',
 'orders-admin':'SELECT * FROM orders ORDER BY created_at DESC LIMIT 10',
 'orders-admin-status':"SELECT * FROM orders WHERE status='PENDING_PAYMENT' ORDER BY created_at DESC LIMIT 10",
 'intents-admin':intent({})+' LIMIT 20 OFFSET 0',
 'intents-admin-pending':intent({status:'PENDING'})+' LIMIT 20 OFFSET 0',
 'intents-admin-type':intent({status:'PENDING',type:'CONSULT'})+' LIMIT 20 OFFSET 0',
 'intents-admin-product':intent({productId:50000})+' LIMIT 20 OFFSET 0',
 'intents-user':mapperSql(intentFile,'selectUserPage',{userId:1})+' LIMIT 20 OFFSET 0'
};
const indexes={
 idx_product_on_sale_recommended_id:"CREATE INDEX idx_product_on_sale_recommended_id ON product (recommended DESC,id DESC) INCLUDE (title,created_at) WHERE status='ON_SALE'",
 idx_orders_created:"CREATE INDEX idx_orders_created ON orders (created_at DESC)",
 idx_purchase_intent_created_id:"CREATE INDEX idx_purchase_intent_created_id ON purchase_intent (created_at DESC,id DESC)"
};
const plans={};function planRows(queries){const rows={};for(const [name,query]of Object.entries(queries)){rows[name]=[];for(let round=1;round<=3;round++){const plan=JSON.parse(sql('EXPLAIN (ANALYZE,BUFFERS,FORMAT JSON) '+query))[0];rows[name].push({round,query,plan});}}return rows;}
function lateral(query){if(/HAVING|ORDER BY MIN\(|ORDER BY p\.sales/.test(query))return query;const admin=!query.includes("AND s.status = 'ENABLED'");return query.replace(/MIN\(s\.price_cents\)/g,'s.price_min_cents').replace(/MAX\(s\.price_cents\)/g,'s.price_max_cents').replace(/SUM\(s\.stock\)/g,'s.total_stock').replace(/COUNT\(s\.id\)/g,'s.sku_count').replace(/LEFT JOIN product_sku s ON s\.product_id = p\.id(?: AND s\.status = 'ENABLED')?/,'LEFT JOIN LATERAL (SELECT MIN(sku.price_cents) AS price_min_cents, MAX(sku.price_cents) AS price_max_cents, SUM(sku.stock) AS total_stock, COUNT(sku.id) AS sku_count FROM product_sku sku WHERE sku.product_id=p.id'+(admin?'':" AND sku.status='ENABLED'")+') s ON true').replace(/GROUP BY p\.id, c\.name/,'').replace('HAVING 1 = 1','AND 1 = 1');}
try{
 if(sql("SELECT version FROM flyway_schema_history WHERE success ORDER BY installed_rank DESC LIMIT 1")!=='23')throw Error('V23 required');
 sql(scale);
 sql('ANALYZE product; ANALYZE product_sku; ANALYZE product_category; ANALYZE orders; ANALYZE purchase_intent; ANALYZE sys_user;');
 const businessBefore={...business};
 const oldProduct=opts=>mapperSql(path.join(art,'ProductPageQuery-before.xml'),'selectPageQuery',{query:{categoryId:null,brand:null,keyword:null,minPriceCents:null,maxPriceCents:null,stockLevel:null,sort:'default',...opts}})+' LIMIT 12 OFFSET 0';
 businessBefore['web-default']=oldProduct({});businessBefore['web-recommended']=oldProduct({sort:'recommended'});businessBefore['web-sales']=oldProduct({sort:'sales'});businessBefore['web-price']=oldProduct({sort:'price_asc'});businessBefore['web-price-filter']=oldProduct({minPriceCents:1200,maxPriceCents:1500,stockLevel:{name:()=> 'LOW'}});
 // 同一会话事务中撤掉候选索引，重放 HEAD 的真实 SQL；ROLLBACK 恢复 V23，主库不参与。
 let experiment='BEGIN;'+Object.keys(indexes).map(n=>'DROP INDEX '+n+';').join('');
 for(const [name,q]of Object.entries({...baseline,...businessBefore}))for(let round=1;round<=3;round++)experiment+='SELECT '+literal('__START_'+name+'_'+round+'__')+';EXPLAIN (ANALYZE,BUFFERS,FORMAT JSON) '+q+';SELECT '+literal('__END_'+name+'_'+round+'__')+';';
 experiment+='ROLLBACK;';const output=sql(experiment);plans.controlledBefore={};
 for(const [name,q]of Object.entries({...baseline,...businessBefore})){plans.controlledBefore[name]=[];for(let round=1;round<=3;round++){const body=output.split('__START_'+name+'_'+round+'__')[1].split('__END_'+name+'_'+round+'__')[0].trim();plans.controlledBefore[name].push({round,query:q,plan:JSON.parse(body)[0]});}}
 plans.actualAfter=planRows({...baseline,...business});
 plans.equivalence=[];
 for(const [name,q]of Object.entries(business).filter(([n])=>n.startsWith('web-')||n.startsWith('admin-products'))){
  const opts=name==='web-recommended'?{sort:'recommended'}:name==='web-sales'?{sort:'sales'}:name==='web-price'?{sort:'price_asc'}:name==='web-price-filter'?{minPriceCents:1200,maxPriceCents:1500,stockLevel:{name:()=> 'LOW'}}:{};
  const old=name.startsWith('web-')?mapperSql(path.join(art,'ProductPageQuery-before.xml'),'selectPageQuery',{query:{categoryId:null,brand:null,keyword:null,minPriceCents:null,maxPriceCents:null,stockLevel:null,sort:'default',...opts}})+' LIMIT 12 OFFSET 0':mapperSql(path.join(art,'ProductPageQuery-before.xml'),'selectAdminPageQuery',{categoryId:null,status:name.endsWith('filter')?'ON_SALE':null,recommended:name.endsWith('filter')?true:null})+' LIMIT 10 OFFSET 0';
  const rows=x=>sql("SELECT COALESCE(json_agg(t),'[]'::json)::text FROM ("+x+") t");
  const count=x=>sql('SELECT count(*) FROM ('+x.replace(/ LIMIT \d+ OFFSET \d+$/,'')+') t');
  const before=rows(old),after=rows(q),bCount=count(old),aCount=count(q);
  plans.equivalence.push({name,rowsEqual:before===after,beforeCount:bCount,afterCount:aCount});
  if(before!==after||bCount!==aCount)throw Error('Result changed: '+name);
 }
}catch(e){plans.error=e.message;process.exitCode=1;}
finally{try{execFileSync(psql,['-X','--no-password','-v','ON_ERROR_STOP=1','-d','jiyu_test','-f','app/backend/scripts/reset-jiyu-test.sql'],{env,stdio:['ignore','pipe','pipe']});plans.resetCompleted=true;}catch(e){plans.resetCompleted=false;process.exitCode=1;}fs.writeFileSync(path.join(art,'sql-after-real.json'),JSON.stringify({indexes,...plans},null,2));}
for(const [phase,queries]of Object.entries(plans)){if(!queries||Array.isArray(queries)||typeof queries!=='object')continue;console.log(phase);for(const [name,rounds]of Object.entries(queries)){const ms=rounds.map(x=>x.plan['Execution Time']);const nodes=[];function walk(n){if(/Scan/.test(n['Node Type']))nodes.push(n['Node Type']+':'+(n['Index Name']||n['Relation Name'])+':'+n['Actual Rows']+'x'+n['Actual Loops']);for(const c of n.Plans||[])walk(c);}walk(rounds[1].plan.Plan);console.log(JSON.stringify({name,ms,scans:nodes}));}}console.log(JSON.stringify({equivalence:plans.equivalence,error:plans.error,resetCompleted:plans.resetCompleted}));

```

</details>

### 8.12 文档与范围自查

- `git status --porcelain -z -uall`：恰为§8.2的五个路径，无清单外文件；前端/prototypes/其他模块/其他文档/既有迁移/package/pom/锁文件不在状态列表。
- 原停止记录保存的16551字节前缀 SHA-256 为 `65e55f5c553c9cf41ce6e6e52956c3203f7047b70dc0a8df51d0341b4c925be0`；当前文件同长前缀逐字节比对完全一致。第八节及其后续均为追加。
- `git diff --check` 无空白错误；`node --check app/backend/scripts/perf/measure-order-concurrency.mjs` 语法通过。
- 分支dev、HEAD==origin/dev==`82773607a415f992ea763f704fe02c2328a3dc61`；没有执行git add/commit/push。各新增/修改路径存在，范围核对 JSON 保存在 TEMP/jiyu26/scope-selfcheck.json。

目标适用条件补充：推荐卡“读取商品≤12行”仅对应本次100k均匀夹具、第一页size=12、未传分类/品牌/关键字/价格/库存筛选且分类均启用的实测查询。代码也允许分类/品牌/关键字过滤，稀疏过滤或禁用分类可能需要扫描更多商品；本次未把这些分布的复杂度记为达标。上述放弃项与API延迟观测是本轮明确限制，不表示所有商品排序与筛选已经完成优化。
