# DDD 转 MVC R3 执行记录

## 1. 执行范围与基线

- 执行依据：`docs/plan/DDD转MVC重构行动指南-v1.md` 的 R3，以及 `docs/plan/DDD转MVC-R2执行记录-v1-review.md` §7。
- 基线：分支 `refactor/ddd-to-mvc`，HEAD `a641be60347a9a236e26d4e944576318da0d47a7`。
- 本轮只迁移 `cart`、`order`、`intent` 的职责包；不进入 R4。
- 保留 R1/R2 未提交改动、执行记录、审核文档及其他工作区资产；本轮未 reset/clean 用户文件，不自动提交或推送。

## 2. 完整 Java 文件移动清单

### cart（7 个）

| 原路径 | 新路径 |
| --- | --- |
| `app/backend/src/main/java/com/jiyu/cart/web/CartController.java` | `app/backend/src/main/java/com/jiyu/cart/controller/CartController.java` |
| `app/backend/src/main/java/com/jiyu/cart/web/CartDtos.java` | `app/backend/src/main/java/com/jiyu/cart/dto/CartDtos.java` |
| `app/backend/src/main/java/com/jiyu/cart/application/CartService.java` | `app/backend/src/main/java/com/jiyu/cart/service/CartService.java` |
| `app/backend/src/main/java/com/jiyu/cart/domain/CartItemState.java` | `app/backend/src/main/java/com/jiyu/cart/enums/CartItemState.java` |
| `app/backend/src/main/java/com/jiyu/cart/infrastructure/persistence/CartItemDO.java` | `app/backend/src/main/java/com/jiyu/cart/entity/CartItemDO.java` |
| `app/backend/src/main/java/com/jiyu/cart/infrastructure/persistence/CartItemMapper.java` | `app/backend/src/main/java/com/jiyu/cart/mapper/CartItemMapper.java` |
| `app/backend/src/main/java/com/jiyu/cart/infrastructure/persistence/CartItemRow.java` | `app/backend/src/main/java/com/jiyu/cart/projection/CartItemRow.java` |

### order（12 个）

| 原路径 | 新路径 |
| --- | --- |
| `app/backend/src/main/java/com/jiyu/order/web/AdminOrderController.java` | `app/backend/src/main/java/com/jiyu/order/controller/AdminOrderController.java` |
| `app/backend/src/main/java/com/jiyu/order/web/OrderController.java` | `app/backend/src/main/java/com/jiyu/order/controller/OrderController.java` |
| `app/backend/src/main/java/com/jiyu/order/web/OrderDtos.java` | `app/backend/src/main/java/com/jiyu/order/dto/OrderDtos.java` |
| `app/backend/src/main/java/com/jiyu/order/application/OrderNoGenerator.java` | `app/backend/src/main/java/com/jiyu/order/service/OrderNoGenerator.java` |
| `app/backend/src/main/java/com/jiyu/order/application/OrderService.java` | `app/backend/src/main/java/com/jiyu/order/service/OrderService.java` |
| `app/backend/src/main/java/com/jiyu/order/domain/MockPaymentResult.java` | `app/backend/src/main/java/com/jiyu/order/enums/MockPaymentResult.java` |
| `app/backend/src/main/java/com/jiyu/order/domain/OrderSource.java` | `app/backend/src/main/java/com/jiyu/order/enums/OrderSource.java` |
| `app/backend/src/main/java/com/jiyu/order/domain/OrderStatus.java` | `app/backend/src/main/java/com/jiyu/order/enums/OrderStatus.java` |
| `app/backend/src/main/java/com/jiyu/order/infrastructure/persistence/OrderDO.java` | `app/backend/src/main/java/com/jiyu/order/entity/OrderDO.java` |
| `app/backend/src/main/java/com/jiyu/order/infrastructure/persistence/OrderItemDO.java` | `app/backend/src/main/java/com/jiyu/order/entity/OrderItemDO.java` |
| `app/backend/src/main/java/com/jiyu/order/infrastructure/persistence/OrderItemMapper.java` | `app/backend/src/main/java/com/jiyu/order/mapper/OrderItemMapper.java` |
| `app/backend/src/main/java/com/jiyu/order/infrastructure/persistence/OrderMapper.java` | `app/backend/src/main/java/com/jiyu/order/mapper/OrderMapper.java` |

### intent（9 个）

| 原路径 | 新路径 |
| --- | --- |
| `app/backend/src/main/java/com/jiyu/intent/web/AdminPurchaseIntentController.java` | `app/backend/src/main/java/com/jiyu/intent/controller/AdminPurchaseIntentController.java` |
| `app/backend/src/main/java/com/jiyu/intent/web/PurchaseIntentController.java` | `app/backend/src/main/java/com/jiyu/intent/controller/PurchaseIntentController.java` |
| `app/backend/src/main/java/com/jiyu/intent/web/PurchaseIntentDtos.java` | `app/backend/src/main/java/com/jiyu/intent/dto/PurchaseIntentDtos.java` |
| `app/backend/src/main/java/com/jiyu/intent/application/PurchaseIntentService.java` | `app/backend/src/main/java/com/jiyu/intent/service/PurchaseIntentService.java` |
| `app/backend/src/main/java/com/jiyu/intent/domain/PurchaseIntentStatus.java` | `app/backend/src/main/java/com/jiyu/intent/enums/PurchaseIntentStatus.java` |
| `app/backend/src/main/java/com/jiyu/intent/domain/PurchaseIntentType.java` | `app/backend/src/main/java/com/jiyu/intent/enums/PurchaseIntentType.java` |
| `app/backend/src/main/java/com/jiyu/intent/infrastructure/persistence/PurchaseIntentDO.java` | `app/backend/src/main/java/com/jiyu/intent/entity/PurchaseIntentDO.java` |
| `app/backend/src/main/java/com/jiyu/intent/infrastructure/persistence/PurchaseIntentMapper.java` | `app/backend/src/main/java/com/jiyu/intent/mapper/PurchaseIntentMapper.java` |
| `app/backend/src/main/java/com/jiyu/intent/infrastructure/persistence/PurchaseIntentPageRow.java` | `app/backend/src/main/java/com/jiyu/intent/projection/PurchaseIntentPageRow.java` |

共移动 28 个 Java 文件。文件内容按旧路径基线逐文件比对，除 package/import 和必要的完整类名外未改业务主体。

## 3. 调用方、测试与 XML 引用

本轮更新了以下 R3 相关调用方和测试中的完整类名：

- `app/backend/src/main/java/com/jiyu/order/service/OrderService.java`：保留对商品、购物车 Mapper 的直接访问，更新实体/枚举/Mapper 类型导入。
- `app/backend/src/main/java/com/jiyu/interaction/web/MeController.java`：更新购买意向 Service/DTO 类型。
- `app/backend/src/main/java/com/jiyu/admin/application/AdminOverviewService.java`、`app/backend/src/main/java/com/jiyu/admin/web/AdminOverviewDtos.java`：更新 `OrderStatus` 类型。
- `app/backend/src/test/java/com/jiyu/cart/CartConcurrencyIntegrationTest.java`、`app/backend/src/test/java/com/jiyu/order/AdminOrderIntegrationTest.java`、`app/backend/src/test/java/com/jiyu/order/OrderIntegrationTest.java`：更新迁移后的 Service/Mapper/实体类型。

XML 仅更新完整类名，SQL、列、条件、结果映射和构造器参数顺序保持：

- `app/backend/src/main/resources/mapper/cart/CartItemMapper.xml`
- `app/backend/src/main/resources/mapper/intent/PurchaseIntentMapper.xml`

`order` 没有 Mapper XML。全局扫描 `app/backend/src/main`、`app/backend/src/test`、`app/backend/scripts` 未发现旧的 `com.jiyu.(cart|order|intent).(web|application|domain|infrastructure.persistence)` 引用。

## 4. 行为不变项与证据

- HTTP 路由、方法、DTO 字段、校验和 JSON 形状未改；Controller 仍通过 Service 进入业务。
- 未改 SQL、表结构、Flyway、数据库字段或权限策略；XML 仅完成 FQCN 归位。
- `CartService`、`OrderService`、`PurchaseIntentService` 的事务入口和边界保持；未拆订单事务，未引入同类自调用；定时超时取消仍由原入口和事务路径执行。
- 订单号生成、状态机、幂等键与重复请求处理保持；Mapper 的 `ON CONFLICT`、条件 UPDATE、受影响行数判断保持。
- 购物车/订单行锁及锁顺序、条件扣库存、失败回滚、支付与取消竞争、库存恰好恢复一次保持；金额计算继续使用 `Math.multiplyExact`/`Math.addExact` 溢出保护。
- 未强制把订单访问商品/购物车 Mapper 改为跨 Service 调用。
- 迁移前后 Java 文件主体比对（去除 package/import）无差异；Cart 与 PurchaseIntent XML 经过旧 FQCN 归一化比对，内容一致。

## 5. 执行命令与结果

环境：Windows 工作区；后端 Maven 测试使用 `jiyu_test` PostgreSQL（日志显示 PostgreSQL 18.6、Flyway 25；Flyway 的 PostgreSQL 17 支持提示为既有环境提示）。本轮未创建账号、改密码、启动容器或写共享服务。

1. 编译：`mvn -q -DskipTests compile` —— 通过。
2. R3 定向回归：

   ```text
   mvn -q -Dtest=CartIntegrationTest,CartConcurrencyIntegrationTest,OrderIntegrationTest,AdminOrderIntegrationTest,PurchaseIntentIntegrationTest test
   ```

   5 个测试类共 18 个用例，Failures=0、Errors=0、Skipped=0。

3. 最终验收：`mvn clean verify` —— BUILD SUCCESS；全量 113 个用例，Failures=0、Errors=0、Skipped=0。
4. 工作区检查：`git diff --check` 无空白错误（保留既有换行格式提示）；旧包引用扫描无结果；完成后已用 `git reset --mixed HEAD` 解除本轮及既有改动的暂存状态，未做硬重置或清理。

## 6. 推荐阅读顺序与未验证项

建议先读：行动指南 R3 → R2 审核记录 §7 → 本记录第 4 节行为不变项 → `enums/constants` → `entity/projection/dto` → `mapper` 与 XML → `service` → `controller` → 调用方与测试 → 本记录第 2、3、5 节文件和证据清单。这样可先确认契约和不变量，再按 MVC 依赖方向阅读实现。

本轮未进行额外浏览器/真实外部支付或真实 Redis 冒烟；R3 要求的后端定向回归与全量 `clean verify` 已完成。上述运行时外部依赖验证留作后续审核边界，不据此扩写为已验证结果。

R3 到此停止，等待 Claude 审核；不进入 R4，不自动提交或推送。
