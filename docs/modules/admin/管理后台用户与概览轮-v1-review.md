# 管理后台用户与概览轮 v1 Review 记录

> 按《开发协作规则-v1》第五部分记录文件清单、阅读入口、验证事实与留白；本记录不写“评审通过”结论。

## 一、完整文件清单

### 迁移

- 本组无新增、修改或删除；V1–V15 原样保留，本轮不需要迁移，`jiyu`/`jiyu_test` 沿用 V15。

### domain

- 本组无新增、修改或删除；复用既有 `UserRole`、`UserStatus`、`OrderStatus` 及商品/意向/内容状态枚举。

### application

- `app/backend/src/main/java/com/jiyu/admin/application/AdminUserService.java`：用户分页查询、排序白名单、NORMAL/DISABLED 条件变更、自身与 ADMIN 账号保护、冲突重读和幂等。
- `app/backend/src/main/java/com/jiyu/admin/application/AdminOverviewService.java`：把单行概览查询映射成用户、商品、订单、购买意愿、内容五组响应，并固定待处理状态清单。

### infrastructure

- `app/backend/src/main/java/com/jiyu/user/infrastructure/persistence/UserMapper.java`：增加后台用户分页查询和条件状态更新。
- `app/backend/src/main/resources/mapper/user/UserMapper.xml`：用户列表字段、关键词/status 条件和排序白名单 SQL；显式不选 `password_hash`。
- `app/backend/src/main/java/com/jiyu/admin/infrastructure/persistence/AdminUserPageRow.java`：后台用户列表投影，不含密码字段。
- `app/backend/src/main/java/com/jiyu/admin/infrastructure/persistence/AdminOverviewMapper.java`：单接口概览查询 Mapper。
- `app/backend/src/main/java/com/jiyu/admin/infrastructure/persistence/AdminOverviewRow.java`：概览聚合行的 JavaBean 投影。
- `app/backend/src/main/resources/mapper/admin/AdminOverviewMapper.xml`：一次 SQL 返回用户、商品/SKU、订单、购买意愿及动态/文章/评论 visible/hidden 统计；订单待处理取 `PENDING_PAYMENT/PAID/SHIPPED`。

### web

- `app/backend/src/main/java/com/jiyu/admin/web/AdminUserDtos.java`：后台用户视图与状态请求 DTO。
- `app/backend/src/main/java/com/jiyu/admin/web/AdminUserController.java`：`/api/admin/users` GET/PATCH，方法级 ADMIN 权限和参数校验。
- `app/backend/src/main/java/com/jiyu/admin/web/AdminOverviewDtos.java`：概览分组响应 DTO，包含 `pendingStatuses`。
- `app/backend/src/main/java/com/jiyu/admin/web/AdminOverviewController.java`：`/api/admin/overview`，方法级 ADMIN 权限。
- `app/backend/src/main/java/com/jiyu/common/error/ErrorCode.java`：新增用户不存在、非法状态、自身变更和 ADMIN 账号变更错误码。

### 测试

- `app/backend/src/test/java/com/jiyu/admin/AdminUserIntegrationTest.java`：3 项集成测试，覆盖列表权限/筛选排序、状态迁移保护与业务数据不变、概览权限和完整分组口径。

### shared / api-client

- `app/frontend/packages/shared/src/index.ts`：新增 `AdminUserView`、`AdminOverviewView` 类型。
- `app/frontend/packages/api-client/src/index.ts`：新增 `adminListUsers`、`adminUpdateUserStatus`、`adminGetOverview` 及查询类型。

### 页面组件

- `app/frontend/apps/admin/src/components/AdminShell.vue`：启用“用户管理” `/users`；新增保持禁用的 AI 助手、文件管理入口；继续统一侧栏。
- `app/frontend/apps/admin/src/router/index.ts`：注册受保护的 `/users` 路由。
- `app/frontend/apps/admin/src/views/users/AdminUserListView.vue`：用户列表筛选、分页、状态操作、二次确认和 JWT 窗口提示。
- `app/frontend/apps/admin/src/views/home/AdminHomeView.vue`：单请求加载真实概览数字，更新未交付文案，移除过期占位。

### 任务书、Review 与索引

- `docs/modules/admin/管理后台用户与概览轮-v1.md`：本轮任务书，纯文档改动。
- `docs/modules/admin/管理后台用户与概览轮-v1-review.md`：本记录，纯文档改动。
- `docs/README.md`：补充本轮 admin 模块入口和最新指针，纯文档改动。

## 二、推荐阅读顺序

1. `app/backend/src/main/java/com/jiyu/common/error/ErrorCode.java`：先核对自锁、ADMIN 账号、用户不存在和非法状态的错误契约。
2. `app/backend/src/main/java/com/jiyu/admin/infrastructure/persistence/AdminOverviewRow.java`、`AdminOverviewMapper.xml`：核对单次聚合查询、visible/hidden 拆分，以及订单待处理三状态口径；重点防止前端再拼多个接口或把隐藏内容算入可见。
3. `UserMapper.java`、`UserMapper.xml`、`AdminUserPageRow.java`：核对分页投影、关键词/status 条件、排序白名单和 `password_hash` 排除。
4. `AdminUserService.java`：核对 NORMAL/DISABLED 状态机、同状态幂等、条件更新冲突重读、自身/ADMIN 保护，以及禁用不触碰业务数据。
5. `AdminOverviewService.java`、`AdminOverviewDtos.java`：核对数据库列到响应分组的映射，以及 `pendingStatuses` 与数字保持同源。
6. `AdminUserController.java`、`AdminOverviewController.java`：核对三个新端点都在方法上声明 `@PreAuthorize("hasRole('ADMIN')")`，并确认不存在用户删除端点。
7. `AdminUserIntegrationTest.java`：核对 USER→403、列表过滤、禁用/解禁、幂等、自锁/ADMIN 保护、数据行数不变和概览全组断言。
8. `app/frontend/packages/shared/src/index.ts`、`packages/api-client/src/index.ts`：核对前端类型与接口路径/参数和后端一一对应。
9. `AdminShell.vue`、`router/index.ts`、`AdminUserListView.vue`：核对用户管理入口、受保护路由、分页筛选和二次确认；特别查看禁用提示没有声称 JWT 立即失效。
10. `AdminHomeView.vue`：核对概览只调用一个接口、三张卡使用真实数字、AI 助手/文件管理仍禁用。

## 三、与任务书/上一轮差异

- 本轮新增后台用户分页与状态管理、单接口概览聚合和管理端用户列表；未新增用户删除接口。
- `AdminShell` 的用户管理由禁用入口变为 `/users`，AI 助手与文件管理仍保持禁用；概览未再使用“概览指标未接入”占位，也不再把用户管理列为未交付。
- 禁用语义沿用无状态 JWT 口径：登录和刷新会检查用户行，`/api/me/**` 等读用户行接口立即返回 `ACCOUNT_DISABLED`；仅依赖 JWT claims 的接口在 access TTL（30 分钟）窗口内可能继续可访问。未引入逐请求用户查库或黑名单。
- 本轮未修改 V1–V15、未改变订单/内容/收藏/购买意愿数据；集成测试对关键业务表做状态前后计数断言。
- “待处理订单”明确为 `PENDING_PAYMENT`、`PAID`、`SHIPPED`，响应带出状态清单，避免“待处理”成为无定义数字。

## 四、自动化验证

### 命令与结果

- `mvn -q -Dtest=AdminUserIntegrationTest test`：通过，3 项 `Failures=0 Errors=0 Skipped=0`。
- `mvn -q clean verify`：通过，当前源代码 13 个测试类、41 项，`Failures=0 Errors=0 Skipped=0`；清理了旧的 Surefire 测量类报告后统计，未减少既有测试。
- `pnpm --filter @jiyu/admin typecheck`：通过。
- `pnpm --filter @jiyu/admin build`：通过；Vite 构建完成，仅保留既有 chunk 体积 warning。
- `mvn` 测试日志显示 `jiyu_test` Flyway 成功校验 15 个迁移，schema version 为 15、无待执行迁移；本轮无迁移文件变更，`jiyu` 不被本轮测试或代码修改触碰，双库继续保持 V15。

### 测试分布

当前 13 个测试类共 41 项：Auth 5、Cart 2、GlobalExceptionHandler 5、AdminContent 2、Community 4、PurchaseIntent 4、Interaction 3、AdminOrder 3、Order 5、AdminProduct 2、Product 1、UserMapper 2、AdminUser 3；全部通过。

### 手动步骤

1. 以 ADMIN 登录管理端，打开概览页，确认用户、待处理订单、内容卡片来自一次 `/api/admin/overview` 请求，并检查待处理状态口径。
2. 打开用户管理，验证关键词、status、排序、分页，以及 NORMAL→DISABLED→NORMAL；重复同状态操作应保持成功且无额外副作用。
3. 对自身和 ADMIN 账号尝试操作，确认后端返回明确错误；用 USER token 访问三个端点确认 403。
4. 禁用普通用户后，验证登录/刷新和 `/api/me/**` 的 `ACCOUNT_DISABLED`，并阅读确认弹窗中的 30 分钟 JWT 窗口说明；仅 claims 接口的窗口行为交评审实测。
5. 手动浏览侧栏，确认用户管理已启用，AI 助手/文件管理和其它未交付项仍禁用，页面没有自建侧栏。

上述浏览器手测本轮未执行，留给评审；自动化已覆盖接口权限、状态保护、数据不变和概览分组。

## 五、偏差与已知留白

- 本轮没有迁移需求，未新增或改写 V1–V15；没有独立 schema SQL 验收动作。
- JWT 是无状态令牌，禁用账号存在最多 access TTL（30 分钟）的 claims-only 访问窗口；这是明确接受的契约，不通过逐请求查库或黑名单缩短窗口。
- 前端未伪造权限；按钮只做 UX，后端方法级 `@PreAuthorize` 和业务保护是最终约束。
- 管理端概览当前为单接口聚合；本轮未增加统计缓存、实时推送或用户删除能力。
- 浏览器手测、双库现场查询与真实 access TTL 窗口观察待评审执行；本记录不据此写评审结论。
