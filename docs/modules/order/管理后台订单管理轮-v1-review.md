# 管理后台订单管理轮 v1 Review 记录

> 本文档按 `docs/rules/开发协作规则-v1.md` 第五部分记录事实、契约、验证和留白，不给出“评审通过/返修”结论。本轮未提交、未推送。

## 一、完整文件清单

状态说明：`新增`、`修改`、`删除`；纯格式或纯文档改动已明确标注。本轮没有删除文件，也没有修改 V1–V9、用户端订单页面或 `prototypes/v1`。

### 1. 迁移（Flyway）

- `app/backend/src/main/resources/db/migration/V10__comment_order_status_values.sql` — 新增：只更新 `orders.status` 列的中文 `COMMENT`，补充 `PENDING_PAYMENT`、`PAID`、`SHIPPED`、`COMPLETED`、`CANCELLED` 语义；不改字段、约束、索引或数据。

### 2. domain

- `app/backend/src/main/java/com/jiyu/order/domain/OrderStatus.java` — 修改：追加 `SHIPPED`、`COMPLETED`，保留用户侧已有三种状态和数据库枚举名存取方式。

### 3. application

- `app/backend/src/main/java/com/jiyu/JiyuApplication.java` — 修改：增加 `@EnableScheduling`，使超时取消定时任务生效。
- `app/backend/src/main/java/com/jiyu/order/application/OrderService.java` — 修改：增加管理员全量列表/详情、发货/完成条件状态迁移、过期未支付扫描和可复用 `cancelAndRestore`；用户侧创建、支付、取消和查询入口保持原路径与归属限制。

### 4. infrastructure

- `app/backend/src/main/java/com/jiyu/order/infrastructure/persistence/OrderMapper.java` — 修改：增加 `markShipped(id)`（仅 `PAID`）和 `markCompleted(id)`（仅 `SHIPPED`）两条条件更新。

### 5. web

- `app/backend/src/main/java/com/jiyu/order/web/OrderDtos.java` — 修改：增加管理员订单列表和详情响应类型，详情补充 `userId`。
- `app/backend/src/main/java/com/jiyu/order/web/AdminOrderController.java` — 新增：管理员订单列表、详情、发货、完成四个接口；每个方法均使用 `@PreAuthorize("hasRole('ADMIN')")`。

### 6. 测试

- `app/backend/src/test/java/com/jiyu/order/AdminOrderIntegrationTest.java` — 新增：覆盖 ADMIN 全量订单和状态筛选、任意用户订单详情、`PAID→SHIPPED→COMPLETED`、非法迁移/不存在、USER→403、未登录→401、过期扫描、近期待支付/PAID/SHIPPED 排除及重复扫描不重复回补。

### 7. 前端 shared / api-client

- `app/frontend/packages/shared/src/index.ts` — 修改：`OrderStatus` 增加 `SHIPPED` / `COMPLETED`，补状态文案，增加管理员订单摘要/详情类型。
- `app/frontend/packages/api-client/src/index.ts` — 修改：增加 `adminListOrders`、`getAdminOrderDetail`、`shipOrder`、`completeOrder` 及状态筛选参数。

### 8. 页面与组件

- `app/frontend/apps/admin/src/components/AdminShell.vue` — 新增：复用管理端侧栏、顶栏、管理员信息和退出入口；订单导航使用真实路由，其余未实现模块保持禁用状态。
- `app/frontend/apps/admin/src/router/index.ts` — 修改：增加登录保护的 `/orders`、`/orders/:id` 路由。
- `app/frontend/apps/admin/src/views/home/AdminHomeView.vue` — 修改（仅入口/链接样式）：将侧栏“订单管理”接到 `/orders`，不改变概览数据行为。
- `app/frontend/apps/admin/src/views/orders/AdminOrderListView.vue` — 新增：全量订单列表、状态筛选、分页、金额分转元展示、加载/空态/错误态及详情入口。
- `app/frontend/apps/admin/src/views/orders/AdminOrderDetailView.vue` — 新增：订单快照、用户/联系人信息、状态展示及按状态显示发货/完成动作；动作成功后刷新状态，错误展示后端消息。

### 9. 任务书、索引与 Review 文档

- `docs/modules/order/管理后台订单管理轮-v1.md` — 修改（仅文档）：补填迁移、后端、测试、前端、手动验收和偏差记录。
- `docs/README.md` — 修改（仅文档）：增加 `modules/order` 分区、任务书与 Review 文档入口及最新指针。
- `docs/modules/order/管理后台订单管理轮-v1-review.md` — 新增（仅文档）：本五段式 Review 记录。

### 10. 范围外文件

- `docs/design/SpringSecurity认知参考-v1.md` — 本轮未修改、未纳入；为工作区已有范围外未跟踪文档。

## 二、推荐阅读顺序

### 1. 迁移

1. `app/backend/src/main/resources/db/migration/V10__comment_order_status_values.sql`：核对 V10 只更新状态列注释并补全五个状态取值；风险是已执行的 V1–V9 不得改写，含迁移轮次还要确认测试库和主库版本一致。

### 2. domain

2. `app/backend/src/main/java/com/jiyu/order/domain/OrderStatus.java`：核对 `PENDING_PAYMENT→PAID→SHIPPED→COMPLETED` 与待支付→取消的状态图；风险是用户侧不可获得发货/完成动作，管理端也不能跳跃或回退状态。

### 3. application

3. `app/backend/src/main/java/com/jiyu/JiyuApplication.java`：核对调度能力启用位置和不新增依赖的约束；风险是关闭 scheduling 会使超时取消只剩手工调用。
4. `app/backend/src/main/java/com/jiyu/order/application/OrderService.java`：顺读管理员列表/详情、发货/完成、`cancelExpiredOrders` 和 `cancelAndRestore`；核对状态更新均先条件迁移，只有 `affected == 1` 才继续，超时扫描只取 `PENDING_PAYMENT` 且早于 30 分钟的订单，库存回补可重复扫描但不可重复执行。

### 4. infrastructure

5. `app/backend/src/main/java/com/jiyu/order/infrastructure/persistence/OrderMapper.java`：核对 `markShipped` 的 `id + status='PAID'`、`markCompleted` 的 `id + status='SHIPPED'` 和版本递增；风险是管理员操作不能绕过状态机，也不能因重复点击产生二次副作用。

### 5. web

6. `app/backend/src/main/java/com/jiyu/order/web/OrderDtos.java`：核对管理员列表的 `userId/orderNo/status/totalPriceCents/itemCount/createdAt`、详情快照和金额单位：分；风险是管理端读取任意用户订单，但不能泄漏原始库存数字。
7. `app/backend/src/main/java/com/jiyu/order/web/AdminOrderController.java`：核对四个 HTTP 方法/路径、方法级 `@PreAuthorize("hasRole('ADMIN')")` 和业务错误响应；风险是权限必须以后端为准，`/api/admin/**` 不加入放行清单。

### 6. 测试

8. `app/backend/src/test/java/com/jiyu/order/AdminOrderIntegrationTest.java`：先看 USER/匿名权限矩阵，再看 ADMIN 列表/详情和履约迁移，最后看旧订单超时、近期待支付、PAID、SHIPPED 排除以及第二次扫描库存不变；风险是测试不能只证明页面能访问，必须证明生产方法级权限和条件迁移。

### 7. 前端 shared / api-client

9. `app/frontend/packages/shared/src/index.ts`：核对后端五状态与前端联合类型、状态文案、管理员 `userId` 类型和金额单位；风险是类型扩展不能改变用户端既有三状态行为。
10. `app/frontend/packages/api-client/src/index.ts`：核对 `/admin/orders` 列表筛选参数、详情、发货和完成路径；风险是错误状态码和 `FORBIDDEN` 消息需要透传给页面，不能在 client 侧伪造授权。

### 8. 页面与组件

11. `app/frontend/apps/admin/src/components/AdminShell.vue`：核对侧栏订单入口、当前路由高亮、退出登录和禁用占位模块；风险是管理端页面要共享已有主题 token，不复制一套视觉变量。
12. `app/frontend/apps/admin/src/router/index.ts`：核对 `/orders` 与 `/orders/:id` 的登录保护和动态参数；风险是登录保护只负责会话入口，ADMIN 权限仍由后端裁决。
13. `app/frontend/apps/admin/src/views/home/AdminHomeView.vue`：核对概览侧栏到订单列表的真实跳转，确认只有导航接通，没有改动概览业务。
14. `app/frontend/apps/admin/src/views/orders/AdminOrderListView.vue`：核对状态筛选、倒序分页、订单用户 ID、金额分转元、空态/错误态和行级详情入口；风险是 403 必须按后端返回展示，不能隐藏成“无数据”。
15. `app/frontend/apps/admin/src/views/orders/AdminOrderDetailView.vue`：核对快照详情、联系人、支付时间和 `PAID`/`SHIPPED` 动作条件；风险是动作按钮只提供 UX 入口，最终状态必须以接口响应为准。

## 三、与任务书/上一轮的行为差异与兼容影响

### 1. 相对任务书新增的行为

- 订单状态从上一轮的 `PENDING_PAYMENT`、`PAID`、`CANCELLED` 扩展为五状态；新增 V10 只补 `orders.status` 中文注释，未改写 V1–V9。
- 新增 `/api/admin/orders`、`/api/admin/orders/{id}`、`/api/admin/orders/{id}/ship`、`/api/admin/orders/{id}/complete`；管理员可查看全量订单，按状态筛选，并按条件状态机推进发货和完成。
- 新增 `@Scheduled(fixedDelay = 60_000)` 超时扫描，默认 30 分钟；扫描复用条件取消和库存回补，测试可直接调用扫描方法。
- 管理端新增订单列表、详情和履约动作；用户端订单页面未改，用户侧原有本人隔离、支付和取消路径保留。

### 2. 权限与兼容影响

- 四个管理员接口都使用生产代码方法级 `@PreAuthorize("hasRole('ADMIN')")`；`SecurityConfig` 未增加放行规则，因此未登录仍走 401，USER 走 403 + `FORBIDDEN`，ADMIN 才进入业务层。
- 管理员发货不按 `user_id` 限定，但只接受 `PAID`；完成只接受 `SHIPPED`。不存在订单返回 `ORDER_NOT_FOUND`，状态不符返回 `ORDER_STATE_INVALID`。
- 超时扫描与用户取消/支付共享条件迁移；并发扫描时只有一个条件更新成功，只有成功者回补库存。扫描是单实例定时任务语义，不引入分布式锁或多实例协调。
- `shared` 类型和状态文案扩展是编译契约更新，不改变用户端现有页面和 API 路径；未新增依赖，未修改 `prototypes/v1`。

### 3. 明确不做项

- 不做退款/售后、物流跟踪、订单明细级发货、后台商品/用户/内容管理、自动取消时间配置 UI、库存预占或多实例定时器协调。
- 不改 V1–V9，不把 `/api/admin/**` 加入 SecurityConfig 放行，不以前端状态替代后端权限，不展示原始库存数字。

## 四、自动化验证与手动步骤

### 1. 已执行命令与结果

| 命令 | 执行目录 | 结果/分布 |
| --- | --- | --- |
| `mvn -q spotless:apply` | `app/backend` | 执行完成；Java 格式由 Spotless 统一处理。 |
| `mvn -q verify` | `app/backend` | 退出码 0；测试库 `jiyu_test` 从 V9 执行 V10，21 项全部无失败：Auth 5、Cart 2、Handler 3、AdminOrder 3、Order 5、Product 1、User 2。 |
| `pnpm typecheck` | `app/frontend` | 退出码 0；admin 与 web 类型检查均完成。 |
| `pnpm build` | `app/frontend` | 退出码 0；admin 与 web 生产构建均完成；保留既有 Vite chunk size 提示。 |
| `$env:DB_PASSWORD='postgres'; $env:JWT_SECRET='...'; $env:SERVER_PORT='0'; mvn -q -DskipTests spring-boot:run` | `app/backend` | dev 启动成功后停止；连接主库 `jiyu`，Flyway 当前 schema version 为 V10。此前默认 8084 启动受已有进程占用，未触碰该进程，随机端口启动完成同一 Flyway 复核。 |
| `git diff --check` | 仓库根目录 | 本轮文档/代码改动无空白错误。 |

### 2. 测试分布与专项覆盖

- `AdminOrderIntegrationTest` 3 项：ADMIN 全量列表/状态筛选/任意用户详情、`PAID→SHIPPED→COMPLETED` 及非法/不存在、USER→403/匿名→401、超时取消和重复扫描回补保护。
- `OrderIntegrationTest` 原有 5 项继续通过：用户侧下单、幂等、支付、取消、快照和本人隔离回归。
- 超时用例直改订单创建时间到 31 分钟前，扫描后过期待支付订单为 `CANCELLED` 且库存回补一次；近期待支付、`PAID`、`SHIPPED` 不被扫描；再次扫描库存不变。
- 测试库 `jiyu_test` 已在 `mvn -q verify` 中执行至 V10；主库 `jiyu` 已在 dev 随机端口启动中确认 V10；两库 schema 版本均为 V10。

### 3. 浏览器手动步骤与结果

执行员本轮未进行浏览器手测，以下结果全部如实标记为“待执行”，不以自动化测试替代：

1. **ADMIN 履约流程（待执行）**：使用 ADMIN 账号登录管理端 → 订单管理 → 找到测试用户订单 → 查看详情 → 对 `PAID` 订单点击“发货” → 对 `SHIPPED` 订单点击“完成”，核对状态和列表筛选。
2. **USER 权限流程（待执行）**：使用 USER 账号调用或进入管理端订单入口，确认后端返回 HTTP 403、`code=FORBIDDEN`，页面展示后端权限消息；退出登录访问确认 401。
3. **超时取消流程（待执行）**：准备待支付订单并将创建时间置为 30 分钟前，启动 dev 等待扫描或直接观察任务执行，确认订单取消、库存恢复一次，再次扫描不重复恢复。
4. **状态边界（待执行）**：确认 `PENDING_PAYMENT` 不显示发货/完成，`PAID` 只显示发货，`SHIPPED` 只显示完成，`COMPLETED` 和 `CANCELLED` 不显示履约动作。

## 五、偏差与已知留白

- 浏览器登录态的 ADMIN 列表/详情/发货/完成、USER→403 页面提示和真实定时等待尚未执行，待所有者/评审按第四节记录实际结果。
- 自动化测试直接调用 `OrderService.cancelExpiredOrders()` 验证扫描逻辑，未等待真实 60 秒调度窗口；`@EnableScheduling` 和 dev 启动路径已验证加载成功。
- 定时任务按单实例语义实现，批量上限 100；未做多实例压力测试、分布式锁或任务持久化，这是任务书明确留白。
- 当前主库 dev 默认端口 8084 已有进程占用，本轮使用随机端口复核 Flyway；未停止或修改占用进程。
- 前端 admin/web 构建仍提示 Vite chunk size，未在本轮做拆包性能优化。
- 后续建表迁移默认必须同迁移提供表级/列级中文 `COMMENT`；含迁移轮次必须记录 `jiyu_test` 与 `jiyu` schema 版本一致。本轮未提交、未推送，结论留给评审。
