# 订单与模拟支付轮 v1 Review 记录

> 本文档按 `docs/rules/开发协作规则-v1.md` 第五部分编排，只记录变更、契约、验证事实和留白，不给出“评审通过/返修”结论。当前工作区的订单实现提交为 `ab2cc8e`；本文档本次重写尚未提交。

## 一、完整文件清单

状态含义：`新增`、`修改`、`删除`；纯文档改动标注“仅文档”，纯格式改动标注“仅格式”。本轮没有删除文件。

### 1. 迁移（Flyway）

- `app/backend/src/main/resources/db/migration/V8__create_order_tables.sql` — 新增：创建 `orders`、`order_item`，包含订单号唯一约束、用户与幂等键唯一约束、订单明细索引、快照字段和订单版本字段。
- `app/backend/src/main/resources/db/migration/V9__comment_order_cart_tables.sql` — 新增（仅迁移注释）：为 V7 的 `cart_item`、V8 的 `orders`/`order_item` 补充表级和全部列级中文 `COMMENT`，不改变表结构和业务数据。

### 2. domain

- `app/backend/src/main/java/com/jiyu/order/domain/MockPaymentResult.java` — 新增：沙箱支付结果 `SUCCESS` / `FAILURE`。
- `app/backend/src/main/java/com/jiyu/order/domain/OrderSource.java` — 新增：下单来源 `CART` / `BUY_NOW`。
- `app/backend/src/main/java/com/jiyu/order/domain/OrderStatus.java` — 新增：`PENDING_PAYMENT`、`PAID`、`CANCELLED` 状态枚举。

### 3. application

- `app/backend/src/main/java/com/jiyu/order/application/OrderNoGenerator.java` — 新增：生成 `yyyyMMddHHmmss` 加 8 位随机字符的订单号候选值。
- `app/backend/src/main/java/com/jiyu/order/application/OrderService.java` — 新增：订单创建、CART/BUY_NOW 校验、幂等、快照、支付、取消、库存扣减/回补和本人隔离编排；支付/取消使用条件状态迁移。

### 4. infrastructure

- `app/backend/src/main/java/com/jiyu/order/infrastructure/persistence/OrderDO.java` — 新增：订单持久化对象。
- `app/backend/src/main/java/com/jiyu/order/infrastructure/persistence/OrderItemDO.java` — 新增：订单明细持久化对象及商品信息快照字段。
- `app/backend/src/main/java/com/jiyu/order/infrastructure/persistence/OrderItemMapper.java` — 新增：订单明细持久化访问。
- `app/backend/src/main/java/com/jiyu/order/infrastructure/persistence/OrderMapper.java` — 新增：订单增删查及 `markPaid` / `markCancelled` 条件更新。
- `app/backend/src/main/java/com/jiyu/cart/infrastructure/persistence/CartItemMapper.java` — 修改：增加结算时锁定当前用户可用购物车条目的查询，支持事务内消费。
- `app/backend/src/main/resources/mapper/cart/CartItemMapper.xml` — 修改：补充上述购物车条目查询映射。
- `app/backend/src/main/java/com/jiyu/product/infrastructure/persistence/ProductSkuMapper.java` — 修改：增加按 SKU 版本和数量的原子扣减，以及取消时库存回补。
- `app/backend/src/main/java/com/jiyu/common/error/ErrorCode.java` — 修改：新增订单不存在、状态非法、库存冲突、模拟支付失败、空购物车等错误码。

### 5. web

- `app/backend/src/main/java/com/jiyu/order/web/OrderController.java` — 新增：创建订单、订单列表、订单详情、支付、取消接口；从登录上下文取得用户身份。
- `app/backend/src/main/java/com/jiyu/order/web/OrderDtos.java` — 新增：订单创建请求、支付请求、列表摘要、详情及明细响应结构。

### 6. 测试

- `app/backend/src/test/java/com/jiyu/order/OrderIntegrationTest.java` — 新增：订单接口集成测试，覆盖 CART/BUY_NOW、幂等、库存冲突、支付、取消、快照、本人隔离和未登录场景；包含连续两次取消时第二次非法且库存只回补一次的断言。

### 7. 前端 shared / api-client

- `app/frontend/packages/shared/src/index.ts` — 修改：增加订单状态、订单摘要、订单详情、订单明细、创建请求类型和状态文案。
- `app/frontend/packages/api-client/src/index.ts` — 修改：增加创建订单、订单列表、订单详情、支付和取消请求封装。

### 8. 页面与组件

- `app/frontend/apps/web/src/router/index.ts` — 修改：增加 `/checkout`、`/orders`、`/orders/:id` 路由。
- `app/frontend/apps/web/src/components/SiteHeader.vue` — 修改：增加订单入口。
- `app/frontend/apps/web/src/views/cart/CartView.vue` — 修改：接通可用购物车商品去结算，并刷新购物车数据/角标。
- `app/frontend/apps/web/src/views/product/ProductDetailView.vue` — 修改：接通立即购买，未登录时按既有登录跳转流程处理。
- `app/frontend/apps/web/src/views/checkout/CheckoutView.vue` — 新增：购物车全量可用项及单 SKU 立即购买两种结算入口、联系人表单、提交防连点和金额展示。
- `app/frontend/apps/web/src/views/order/OrderListView.vue` — 新增：本人订单列表及状态、金额、时间、详情入口。
- `app/frontend/apps/web/src/views/order/OrderDetailView.vue` — 新增：订单快照详情、联系人、状态动作、模拟支付成功/失败和取消。

### 9. 任务书与 Review 文档

- `docs/modules/order/订单与模拟支付轮-v1.md` — 新增（仅文档）：订单与模拟支付轮任务书、接口契约、范围红线和第八节验收记录。
- `docs/modules/order/订单与模拟支付轮-v1-review.md` — 修改（仅文档）：按协作规范重写本 Review 记录；本次修改待评审，未提交。

### 10. 范围外工作区文件

- `docs/rules/开发协作规则-v1.md` — 当前工作区修改（仅文档）：新增“模块交付文档与 Review 记录规范”；该规范是本文档的编排依据，不属于 `ab2cc8e` 的订单实现提交。
- `docs/design/SpringSecurity认知参考-v1.md` — 当前工作区未跟踪文件：所有者已有的范围外文档，本轮未修改、未纳入订单提交。

## 二、推荐阅读顺序

以下顺序按迁移、领域、应用编排、持久化、接口、测试、前端契约到页面的依赖关系排列。每行同时列出阅读重点和需要核对的契约/风险点。

### 1. 迁移

1. `app/backend/src/main/resources/db/migration/V8__create_order_tables.sql`：先核对表名、字段类型、订单号唯一、`(user_id, client_request_id)` 幂等唯一约束、JSONB 快照、版本字段和索引；风险是只能新增 V8，不能改 V1–V7。
2. `app/backend/src/main/resources/db/migration/V9__comment_order_cart_tables.sql`：核对 `cart_item`、`orders`、`order_item` 的表级/列级中文注释，尤其是状态取值、幂等键、快照、金额单位和可空时间字段；风险是注释迁移不能改写已执行的 V7/V8，且两库都必须执行到 V9。

### 2. domain

2. `app/backend/src/main/java/com/jiyu/order/domain/OrderStatus.java`：核对状态机只有待支付、已支付、已取消，支付/取消只允许从 `PENDING_PAYMENT` 出发；风险是不能把已支付或已取消重新转移。
3. `app/backend/src/main/java/com/jiyu/order/domain/OrderSource.java`：核对 CART 与 BUY_NOW 的入口分支和购物车副作用边界；风险是 BUY_NOW 不应消费购物车。
4. `app/backend/src/main/java/com/jiyu/order/domain/MockPaymentResult.java`：核对 SUCCESS/FAILURE 的请求枚举契约；风险是 FAILURE 只能返回业务错误，不能改变订单状态。

### 3. application

5. `app/backend/src/main/java/com/jiyu/order/application/OrderNoGenerator.java`：核对订单号格式和唯一冲突重试边界；风险是唯一性最终仍由数据库约束兜底。
6. `app/backend/src/main/java/com/jiyu/order/application/OrderService.java`：重点顺读创建订单、CART 锁定并消费、BUY_NOW 校验、幂等返回、快照写入、支付和取消；核对库存扣减在订单事务内、失败不留订单、金额使用分、本人隔离，以及 `markPaid/markCancelled` 只有 `affected == 1` 才能继续写 `paid_at` 或回补库存。

### 4. infrastructure

7. `app/backend/src/main/java/com/jiyu/order/infrastructure/persistence/OrderDO.java`：核对订单状态、总价、用户归属、幂等键、版本和时间字段与 V8 一致；风险是金额和用户字段不能错映射。
8. `app/backend/src/main/java/com/jiyu/order/infrastructure/persistence/OrderItemDO.java`：核对标题、封面、规格、JSONB 规格、价格和数量均为下单快照；风险是详情不能回读商品当前值替代快照。
9. `app/backend/src/main/java/com/jiyu/order/infrastructure/persistence/OrderMapper.java`：核对列表/详情查询都带 `user_id`，以及两条更新确实带 `id + user_id + status='PENDING_PAYMENT'` 条件并递增版本；风险是并发支付↔取消或双重取消产生错误副作用。
10. `app/backend/src/main/java/com/jiyu/order/infrastructure/persistence/OrderItemMapper.java`：核对按订单读取明细及 JSONB 参数映射；风险是 PostgreSQL JSONB 不能直接接收普通 varchar，需要显式转换。
11. `app/backend/src/main/java/com/jiyu/cart/infrastructure/persistence/CartItemMapper.java`：核对 CART 创建时锁定当前用户可用条目，避免读取后被并发修改；风险是不能读到他人购物车或把失效项静默排除。
12. `app/backend/src/main/resources/mapper/cart/CartItemMapper.xml`：核对锁定查询的用户条件、可用条件和字段映射与 Mapper 方法一致；风险是事务内消费范围不一致。
13. `app/backend/src/main/java/com/jiyu/product/infrastructure/persistence/ProductSkuMapper.java`：核对 `version` 条件扣减、库存不足/版本冲突区分和回补只做加法；风险是不能把原始库存数字返回前端，也不能在未成功取消时回补。
14. `app/backend/src/main/java/com/jiyu/common/error/ErrorCode.java`：核对任务书错误码与接口业务错误响应一致，包括 `ORDER_NOT_FOUND`、`ORDER_STATE_INVALID`、`ORDER_STOCK_CONFLICT`、`MOCK_PAYMENT_FAILED`、`EMPTY_CART`；风险是不要用通用错误码掩盖状态或归属问题。

### 5. web

15. `app/backend/src/main/java/com/jiyu/order/web/OrderDtos.java`：核对请求字段校验、金额单位为分、分页参数、响应快照字段和支付枚举；风险是不要把库存字段或实体内部字段泄露到接口。
16. `app/backend/src/main/java/com/jiyu/order/web/OrderController.java`：核对五类接口的 HTTP 方法/路径、登录用户注入和业务错误返回；风险是 `/api/orders/**` 不得加入 SecurityConfig 放行清单，且所有查询/动作必须使用当前用户。

### 6. 测试

17. `app/backend/src/test/java/com/jiyu/order/OrderIntegrationTest.java`：按测试方法顺序核对两种下单入口、幂等只扣一次、购物车消费、库存不足和版本冲突、支付成功/失败、取消回库存、连续取消、快照独立、本人隔离及未登录；重点确认第二次取消为 `ORDER_STATE_INVALID` 且库存没有第二次增加。

### 7. 前端 shared / api-client

18. `app/frontend/packages/shared/src/index.ts`：核对前后端状态/字段命名、金额分单位、订单明细快照类型和状态文案；风险是前端不得把原始库存作为展示数据。
19. `app/frontend/packages/api-client/src/index.ts`：核对请求路径、请求体 `source/idempotencyKey/mockResult`、分页参数和错误响应透传；风险是支付/取消只能由详情页在待支付状态触发。

### 8. 页面与组件

20. `app/frontend/apps/web/src/router/index.ts`：核对三个订单路由的登录保护、参数传递和立即购买 `skuId/qty` 入口；风险是未登录跳转不能丢失目标页面。
21. `app/frontend/apps/web/src/components/SiteHeader.vue`：核对订单列表入口与既有站点导航、登录态显示兼容。
22. `app/frontend/apps/web/src/views/cart/CartView.vue`：核对只有可用项可结算、创建订单后后端消费购物车、角标和列表刷新；风险是不能在前端自行扣库存或伪造消费结果。
23. `app/frontend/apps/web/src/views/product/ProductDetailView.vue`：核对立即购买数量、登录跳转和 SKU 参数；风险是立即购买不应引发购物车副作用。
24. `app/frontend/apps/web/src/views/checkout/CheckoutView.vue`：核对 CART/BUY_NOW 两种清单、联系人校验、提交防连点、金额格式化、错误码展示和成功跳详情；风险是清单价格/数量必须以订单响应和快照为准。
25. `app/frontend/apps/web/src/views/order/OrderListView.vue`：核对本人订单摘要、倒序列表、状态文案、金额分转展示和详情跳转；风险是列表不能出现他人订单。
26. `app/frontend/apps/web/src/views/order/OrderDetailView.vue`：核对快照明细和总价、仅 `PENDING_PAYMENT` 显示支付/取消动作、支付失败后保持待支付、取消后回列表；风险是不能展示原始库存或为非待支付订单提供动作。

## 三、与任务书/上一轮的行为差异与兼容影响

### 1. 本轮相对任务书的实现范围

- 任务书要求的 V8 `orders/order_item`、订单号唯一、幂等键、订单明细快照、CART/BUY_NOW、乐观锁扣减/回补、沙箱 SUCCESS/FAILURE、取消回库存、本人隔离和用户端三类页面均已落到上述文件；V9 只补迁移注释，不改变 V8 表结构或接口行为。
- `/api/orders/**` 保持登录保护，没有加入放行清单；订单响应只返回快照与订单金额，不返回原始库存数字。
- 建表功能迁移仍只有 V8；本次新增 V9 作为漏注释补丁，未修改已执行的 V7/V8；未修改 `prototypes/v1`、管理端，未新增依赖。

### 2. 相对上一轮实现的专项差异

- `OrderService.pay` 不再依赖先读状态再直接写状态，而是调用 `OrderMapper.markPaid(id, userId, paidAt)`；只有受影响行数为 1 才返回已支付订单。
- `OrderService.cancel` 调用 `OrderMapper.markCancelled(id, userId)`；只有条件更新成功后才读取明细并回补库存。
- 条件更新失败后重新读取本人订单：不存在或不属于本人映射为 `ORDER_NOT_FOUND`，已不是待支付映射为 `ORDER_STATE_INVALID`。
- 订单集成测试增加连续取消断言：第一次取消回补一次，第二次取消返回 `ORDER_STATE_INVALID`，库存保持第一次回补后的值。该条件更新也约束支付与取消的并发交叉路径。
- 针对规范 §4.5 的迁移补丁新增 V9：只为 `cart_item`、`orders`、`order_item` 增加表级和列级中文注释；V7/V8 文件内容未改写。
- 两库迁移范围已同步：`jiyu_test` 由测试上下文执行 V9，`jiyu` 由 dev 启动执行 V9；两库 schema 版本均为 V9。

### 3. 兼容影响与明确不做项

- 新增订单接口和前端订单路由不改变既有商品详情、购物车既有数据结构；购物车只增加结算相关查询和入口接通。
- `ProductSkuMapper` 新增库存扣减/回补 SQL，仍以商品域持有库存资源；没有引入 Redis、队列或跨服务依赖。
- 不做真实支付、退款、支付回调、超时自动取消、后台发货/完成、库存预占或管理端订单页面。

## 四、自动化验证与手动步骤

### 1. 已执行的自动化命令

| 命令 | 执行目录 | 结果/分布 |
| --- | --- | --- |
| `mvn -q verify` | `app/backend` | 通过；测试上下文连接 `jiyu_test`，Flyway 从 V8 执行 V9 并记录当前版本 v9；共 18 项测试：Auth 5、Cart 2、Handler 3、Order 5、Product 1、User 2，全部通过；同时通过 Spotless 校验。 |
| `$env:DB_PASSWORD='postgres'; $env:JWT_SECRET='...'; mvn -q -DskipTests spring-boot:run` | `app/backend`，dev 配置 | 已执行后停止；连接主库 `jiyu`，Flyway 从 V8 执行 V9 并记录当前版本 v9；两库 schema 版本一致为 V9。 |
| `pnpm typecheck` | `app/frontend` | 通过；共享类型、API 客户端和 Web 页面类型检查通过。 |
| `pnpm build` | `app/frontend` | 通过；前端生产构建完成，只有 Vite chunk size 提示。 |
| `git diff --check` | 仓库根目录 | 通过；无空白错误。 |

### 2. 订单专项自动化覆盖

`OrderIntegrationTest` 的 5 项测试合计覆盖以下事实：

- CART 创建成功、事务内消费可用购物车项、总价和明细快照正确。
- BUY_NOW 创建不消费购物车；数量、库存和商品状态边界有校验。
- 相同用户与 `idempotencyKey` 重试返回同一订单，库存只扣减一次。
- 空购物车、库存不足和 SKU 版本冲突返回对应错误且不产生半成品订单。
- 沙箱支付 SUCCESS 转为已支付并记录 `paid_at`；FAILURE 保持待支付并可重试。
- 取消回补库存；已支付/已取消订单不能再次支付或取消；连续两次取消第二次为 `ORDER_STATE_INVALID` 且不重复回补。
- 下单后的商品信息快照独立于商品后续标题、价格和上下架变化。
- 他人访问/操作按本人隔离返回 `ORDER_NOT_FOUND`，未登录返回 401。

### 3. 浏览器手动步骤与结果

以下步骤由所有者/评审在登录态浏览器执行；执行员本轮未运行浏览器手测，结果均为“待执行”，不将自动化测试代替手动结果。

1. **购物车两单流程（待执行）**：登录 → 准备一个可用购物车项 → 购物车“去结算” → 提交订单；核对订单快照、总价、购物车清除和订单号；在详情页执行“模拟支付成功”，确认状态为“已支付”。
2. **立即购买失败重试（待执行）**：商品详情选择 SKU 和数量 → “立即购买” → 创建订单；执行“模拟支付失败”，确认订单仍为“待支付”；再次支付成功或取消，确认动作和库存结果。
3. **幂等重试（待执行）**：对同一用户重复发送完全相同的 `idempotencyKey` 创建请求，确认订单号/订单 id 不变、库存只扣减一次。
4. **双重取消（待执行）**：对待支付订单取消一次，再次取消；确认第二次显示 `ORDER_STATE_INVALID`，库存没有第二次回补。
5. **本人隔离（待执行）**：使用另一用户访问订单列表、详情、支付和取消接口，确认不能读取或操作该订单并返回 `ORDER_NOT_FOUND`；退出登录后访问确认 401。

## 五、偏差与已知留白

- 浏览器登录态下的两单流程、立即购买、幂等重试和本人隔离尚未由执行员手动执行，待评审按第四节步骤记录实际响应和 UI 结果。
- 已验证条件更新代码路径和连续取消集成断言，但没有新增多线程压力测试来量化支付↔取消竞态；后续如需更强并发证据，可补充并发集成测试或数据库锁等待场景。
- 首次验证发现 PostgreSQL JSONB 不能直接接收 Jackson varchar 参数，订单明细 mapper 已改为显式 `CAST(... AS jsonb)`；这是当前实现中的兼容处理点。
- 前端构建存在 Vite chunk size 提示，不阻断构建；后续可在前端性能轮处理拆包。
- 本轮明确不覆盖真实支付/回调、退款、超时任务、后台订单管理、发货完成状态和库存预占。
- V9 是注释补丁，不改变 `cart_item`、`orders`、`order_item` 的字段、约束、索引或数据；后续所有建表迁移必须在同一迁移中提供表级和列级中文 `COMMENT`，含迁移轮次的验收记录继续注明 `jiyu_test` 与 `jiyu` 版本一致。
- 当前 HEAD 为 `ab2cc8e`；本 Review 文档本次按规范重写后处于未提交状态，等待评审，不自行提交或推送。
