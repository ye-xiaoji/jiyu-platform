# 测试自洁与管理端概览修复 v1 Review 记录

> 本记录按《开发协作规则-v1》第五部分五段式记录事实、验证和留白，不写评审结论。

## 一、完整文件清单

### 迁移（Flyway）

- 本组无新增、修改或删除；V1–V15 原样保留，未执行 `flyway clean`。

### domain

- 本组无新增、修改或删除。

### application

- 本组无新增、修改或删除。

### infrastructure

- 本组无新增、修改或删除。

### web

- 本组无新增、修改或删除；管理端权限、导航路径和接口契约不变。

### 测试

- `app/backend/src/test/java/com/jiyu/AbstractIntegrationTest.java`：增加类级 `@Transactional`，统一集成测试回滚边界。
- `app/backend/src/test/java/com/jiyu/order/OrderIntegrationTest.java`：在库存冲突异常测试中显式结束已标记回滚的测试事务，保留事务外订单数为 0 的原断言。

### shared / api-client

- 本组无新增、修改或删除。

### 页面与组件

- `app/frontend/apps/admin/src/views/home/AdminHomeView.vue`：仅修改概览过期文案；继续使用 `AdminShell`，保留“概览指标未接入”占位标注，并把未交付项改为用户管理与 AI 助手。

### 脚本、任务书、Review 与索引

- `app/backend/scripts/reset-jiyu-test.sql`：新增仅针对 `jiyu_test` 的可重复重置脚本，含数据库名安全拦截和 V4 演示种子恢复。
- `docs/modules/admin/测试自洁与管理端概览修复-v1.md`：新增本轮任务书，纯文档改动。
- `docs/modules/admin/测试自洁与管理端概览修复-v1-review.md`：新增本 Review 记录，纯文档改动。
- `docs/README.md`：增加 admin 模块入口、最新指针和文件清单，纯文档改动。

## 二、推荐阅读顺序

1. `app/backend/src/test/java/com/jiyu/AbstractIntegrationTest.java`：先核对事务回滚覆盖的基类范围，以及 MockMvc/JdbcTemplate 同线程约束。
2. `app/backend/src/test/java/com/jiyu/order/OrderIntegrationTest.java`：核对库存冲突异常后 `TestTransaction.end()` 的边界处理；重点确认原有“订单数为 0”断言未被删除或放宽。
3. `app/backend/src/test/java/com/jiyu/order/AdminOrderIntegrationTest.java`：确认超时取消测试是直接同线程调用扫描方法，不属于需要 `@Rollback(false)` 的跨线程用例；本文件本轮未修改。
4. `app/backend/scripts/reset-jiyu-test.sql`：核对数据库名硬拦截、业务表清空顺序、`RESTART IDENTITY CASCADE`、V4 三类演示种子和未触碰 Flyway 历史表。
5. `app/frontend/apps/admin/src/components/AdminShell.vue` 与 `app/frontend/apps/admin/src/views/home/AdminHomeView.vue`：核对概览页仍由共享壳层提供侧栏，四项已接入模块不再显示为未来项，用户管理仍禁用；`AdminShell.vue` 本轮未修改。
6. `docs/modules/admin/测试自洁与管理端概览修复-v1.md`：对照任务范围、方案 A、`@Rollback(false)` 清单、重置命令和验收口径。
7. 本 Review 的第三、四、五部分：核对实际行数、两次 `verify` 分布、双库版本证据、未执行的浏览器手测和剩余留白。

## 三、与任务书/上一轮的行为差异与兼容影响

- 测试数据治理从“测试结束后保留创建行”变为基类事务回滚；不改业务代码、接口响应或生产事务边界。
- 选择方案 A 而非逐测试 teardown：12 个集成测试类统一继承基类，同线程事务能够覆盖 MockMvc、服务和测试查询，维护成本和误删风险更低。
- 没有 `@Rollback(false)` 用例。超时取消测试直接调用 `OrderService.cancelExpiredOrders()`，不是启动真实 `@Scheduled` 线程；没有并发执行器、异步线程或跨事务可见性测试。
- `OrderIntegrationTest.staleSkuVersionShouldReturnStockConflict` 仅新增测试事务生命周期控制；业务错误码、HTTP 断言和数据库清理断言均保持原意。
- 重置脚本只清理 `jiyu_test` 的业务表并恢复 V4 种子；不重写 V1–V15、不修改 `jiyu`、不改变测试数量，也不将测试垃圾复制到主库。脚本会一并清空 `sys_user`，所以重置后没有管理员账号；管理端手测前需另行准备测试账号，测试套件中的账号由测试自行创建。
- 管理端概览从“商品、订单与内容管理将在后续迭代接入”改为“商品、订单、内容和购买意愿已接入”；“概览指标未接入”仍是明确占位，未新增假实时指标。用户管理与 AI 助手被明确写为未交付。
- 未改 `AdminShell` 导航；侧栏的用户管理继续禁用，管理端业务页共享壳层约束继续由既有规则覆盖。

## 四、自动化验证

### 命令与结果

- `mvn -q -Dtest=OrderIntegrationTest test`：通过；定向订单集成测试 5 项均为 `Failures=0 Errors=0 Skipped=0`。
- `mvn -q verify` 第 1 次：退出码 0；当前 12 个测试类共 38 项，分布为 Auth 5、Cart 2、GlobalExceptionHandler 5、AdminContent 2、Community 4、PurchaseIntent 4、Interaction 3、AdminOrder 3、Order 5、AdminProduct 2、Product 1、UserMapper 2，均为 `Failures=0 Errors=0 Skipped=0`。
- `mvn -q verify` 第 2 次：退出码 0；同样为 12 个测试类 38 项，`Failures=0 Errors=0 Skipped=0`，测试类数与用例数未减少。
- 两次 `verify` 的 Flyway 日志均显示 `jiyu_test` 当前 schema version 为 15，校验 15 个迁移且无待执行迁移。

### 重置脚本和行数实测

脚本命令已文档化为：

```powershell
psql -X --dbname=jiyu_test --set=ON_ERROR_STOP=1 --file=app/backend/scripts/reset-jiyu-test.sql
```

当前机器未安装 `psql`，所以实际执行使用临时 Spring/JDBC 测量程序读取并执行同一脚本；程序先断言当前库名为 `jiyu_test`，完成后已删除，不是交付测试类。脚本本身包含数据库名安全拦截。

首次重置前的历史垃圾行数为：`sys_user=1789, post=92, article=72, comment=42, purchase_intent=25, cart_item=130, orders=319, order_item=319, favorite=150, content_like=38, product_category=653, product=1015, product_sku=1280`。

首次重置后：`sys_user=0, post=0, article=0, comment=0, purchase_intent=0, cart_item=0, orders=0, order_item=0, favorite=0, content_like=0, product_category=4, product=5, product_sku=8`。

随后再次执行同一脚本验证可重复性：

| 数据库 | 重置前 | 重置后 |
| --- | --- | --- |
| `jiyu_test` | `sys_user=0, post=0, article=0, comment=0, purchase_intent=0, cart_item=0, orders=0, order_item=0, favorite=0, content_like=0, product_category=4, product=5, product_sku=8` | 完全相同 |
| `jiyu` | `sys_user=7, post=2, article=4, comment=1, purchase_intent=4, cart_item=2, orders=6, order_item=6, favorite=1, content_like=1, product_category=4, product=5, product_sku=8` | 完全相同 |

两次全量 `verify` 后的 `jiyu_test` 行数均为：`sys_user=0, post=0, article=0, comment=0, purchase_intent=0, cart_item=0, orders=0, order_item=0, favorite=0, content_like=0, product_category=4, product=5, product_sku=8`。

两库 schema 版本记录为 V15；本轮没有新增或修改迁移文件。

### 手动步骤

- 管理端概览浏览器视觉复核：待评审执行；本轮已检查模板继续使用 `AdminShell`，未自建侧栏/顶栏。
- 侧栏逐项点击与用户管理禁用态：待评审执行；本轮未改 `AdminShell` 导航。
- 若评审要在重置后的 `jiyu_test` 手动登录管理端：需先准备管理员测试账号；重置脚本不会保留 `sys_user` 中的管理员账号。
- `psql` 方式的脚本命令：待在具备 `psql` 的环境执行；本机已用同一 SQL 完成 JDBC 实测，并记录上方行数。

## 五、偏差与已知留白

- 本轮没有适合 `@Rollback(false)` 的测试，因此不存在“自行清理”的跨线程用例清单；如果未来加入真实定时线程、异步或并发测试，必须单独标注 `@Rollback(false)`、原因和清理动作。
- `target/surefire-reports` 中可能保留历史一次性测量类的旧报告文件；源代码和工作区交付清单中已删除这些临时测试类，不影响当前 12 类 38 项的实际执行分布。
- 当前只验证了文案和壳层源码结构，尚未做浏览器截图级的概览页手测；不据此写“评审通过”。
- PostgreSQL 18.6 下 Flyway 会给出“当前版本尚未测试该 PostgreSQL 版本”的既有环境提示；15 个迁移校验和 schema 版本均正常。
- 本记录只陈述实现、实测和留白；完成后停下等评审，不自行提交或推送。
