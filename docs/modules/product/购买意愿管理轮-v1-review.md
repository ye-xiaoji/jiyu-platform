# 购买意愿管理轮 v1 Review 记录

> 本记录只陈述实现、验证和留白事实，不写“评审通过”结论。

## 一、完整文件清单

### 迁移（Flyway）

- `app/backend/src/main/resources/db/migration/V15__create_purchase_intent.sql`：新增 V15 `purchase_intent` 表、待处理部分唯一索引、筛选索引及表/列中文 COMMENT；额外增加 nullable `contact` 列以承载任务书要求的可选联系方式，不扩展 `sys_user`。

### domain

- `app/backend/src/main/java/com/jiyu/intent/package-info.java`：已有包说明，本轮未修改。
- `app/backend/src/main/java/com/jiyu/intent/domain/PurchaseIntentType.java`：新增 CONSULT/PURCHASE 类型枚举。
- `app/backend/src/main/java/com/jiyu/intent/domain/PurchaseIntentStatus.java`：新增 PENDING/CONTACTED/CLOSED/CANCELED 状态枚举。

### application

- `app/backend/src/main/java/com/jiyu/intent/application/PurchaseIntentService.java`：新增创建/待处理幂等判定、重复内容业务码、本人列表与撤回、后台筛选和状态推进；提交 SKU 校验 `ENABLED`；不调用订单服务、不触碰库存和销量。

### infrastructure

- `app/backend/src/main/java/com/jiyu/intent/infrastructure/persistence/PurchaseIntentDO.java`：新增意向持久化对象，不含金额或库存快照。
- `app/backend/src/main/java/com/jiyu/intent/infrastructure/persistence/PurchaseIntentPageRow.java`：新增用户端/后台列表联表投影。
- `app/backend/src/main/java/com/jiyu/intent/infrastructure/persistence/PurchaseIntentMapper.java`：新增待处理冲突忽略插入、分页查询、单条隔离查询、用户撤回和后台状态更新。
- `app/backend/src/main/resources/mapper/intent/PurchaseIntentMapper.xml`：新增商品/用户 LEFT JOIN 查询；商品不按上架状态过滤，避免历史意向丢失。

### web

- `app/backend/src/main/java/com/jiyu/intent/web/PurchaseIntentDtos.java`：新增创建、状态更新、用户列表和后台列表 DTO；说明 ≤500，联系方式 ≤128。
- `app/backend/src/main/java/com/jiyu/intent/web/PurchaseIntentController.java`：新增用户提交与撤回接口。
- `app/backend/src/main/java/com/jiyu/intent/web/AdminPurchaseIntentController.java`：新增后台筛选/分页/状态接口；每个方法显式 ADMIN 权限。
- `app/backend/src/main/java/com/jiyu/interaction/web/MeController.java`：新增 `/api/me/purchase-intents` 个人中心读取接口。
- `app/backend/src/main/java/com/jiyu/common/error/ErrorCode.java`：新增 `NOT_FOUND`、`PURCHASE_INTENT_STATE_INVALID`、`PURCHASE_INTENT_DUPLICATED`；跨用户仍复用 `CONTENT_NOT_FOUND`。
- `app/backend/src/main/java/com/jiyu/common/web/GlobalExceptionHandler.java`：新增 `NoResourceFoundException` → HTTP 404 处理。

### 测试

- `app/backend/src/test/java/com/jiyu/intent/PurchaseIntentIntegrationTest.java`：覆盖内容相同复用、内容不同返回重复业务码且 `updated_at` 不变、联系方式/商品标题、跨用户反枚举、撤回幂等、下架商品拒绝新建、停用 SKU 拒绝与无 SKU 商品级提交、后台筛选/状态推进、USER→403，以及 stock/sales/order_item 不变。
- `app/backend/src/test/java/com/jiyu/common/web/GlobalExceptionHandlerTest.java`：新增不存在 API 返回 HTTP 404/`NOT_FOUND` 回归断言。

### shared / api-client

- `app/frontend/packages/shared/src/index.ts`：新增购买意愿类型、状态、中文文案、用户/后台响应类型。
- `app/frontend/packages/api-client/src/index.ts`：新增用户提交、个人中心列表、撤回、后台列表和状态更新函数。

### 页面/组件

- `app/frontend/apps/web/src/views/product/ProductDetailView.vue`：新增未登录回跳、咨询/采购意向表单、可选 SKU/联系方式和提交反馈；重复业务码保留输入弹窗并提供跳转“我的购买意愿”按钮。
- `app/frontend/apps/web/src/views/me/MeView.vue`：新增“我的购买意愿”分页分区与 PENDING 撤回动作，并读取白名单 `tab` 查询参数。
- `app/frontend/apps/admin/src/components/AdminShell.vue`：启用购买意愿侧栏入口；商品管理、订单、内容及其余禁用项不变。
- `app/frontend/apps/admin/src/router/index.ts`：新增 `/purchase-intents` 路由，沿用后台登录守卫。
- `app/frontend/apps/admin/src/views/intents/AdminPurchaseIntentView.vue`：新增状态/类型/商品筛选、分页、空/错/加载态和状态推进；无删除入口。

### 文档与索引

- `docs/modules/product/购买意愿管理轮-v1.md`：本轮任务书，仅文档改动。
- `docs/modules/product/购买意愿管理轮-v1-review.md`：本 Review 记录，仅文档改动。
- `docs/README.md`：增加购买意愿任务书/Review 索引，纯文档改动。

## 二、推荐阅读顺序

1. `V15__create_purchase_intent.sql`：核对 V1–V14 未改、表/列 COMMENT、`contact` 可空、状态约束和 PENDING 部分唯一索引。
2. `PurchaseIntentType`、`PurchaseIntentStatus`：核对类型和状态机；特别是 CANCELED 只由用户撤回产生。
3. `PurchaseIntentDO`、`PurchaseIntentPageRow`：核对意向没有金额/库存快照，列表投影同时满足用户和后台展示。
4. `PurchaseIntentMapper`、`PurchaseIntentMapper.xml`：核对并发幂等插入、本人条件查询、用户撤回条件、后台 LEFT JOIN 不过滤下架商品。
5. `PurchaseIntentService`：核对商品/SKU 目标校验、同用户商品类型 PENDING 复用、CONTENT_NOT_FOUND 反枚举、PENDING→CONTACTED→CLOSED 和不调用订单域。
6. `PurchaseIntentDtos`、`ErrorCode`、三个 Controller 与 `MeController`：核对请求约束、个人中心路径、ADMIN 方法级注解和错误契约。
7. `PurchaseIntentIntegrationTest`：先看重复提交和撤回，再看跨用户/USER→403、后台状态推进及 stock/sales/order_item 不变断言。
8. `shared/src/index.ts`、`api-client/src/index.ts`：核对类型文案、请求路径、筛选参数和响应结构。
9. `ProductDetailView.vue`：核对未登录 redirect、类型/说明必填、可选 SKU/联系方式和成功提示，不触碰购物车/订单流程。
10. `MeView.vue`：核对个人中心新分区、`tab=intents` 定位、状态文案、仅 PENDING 显示撤回、加载/刷新/错误态沿用既有模式。
11. `AdminShell.vue`、admin router、`AdminPurchaseIntentView.vue`：核对侧栏只启用购买意愿、后台筛选/分页/状态动作和无删除入口。

## 三、与任务书/上一轮的差异与兼容影响

- 相比 V14 商品管理轮，本轮只新增 V15 和购买意愿能力；V1–V14 未改，订单、购物车、商品库存和销量代码未被调用或写入。
- 任务书字段清单未列联系方式，但用户端明确要求可选联系方式且后台留痕；因此 V15 增加 nullable `contact VARCHAR(128)`，不新增用户资料列，属于满足同轮接口需求的必要字段补充。
- 重复提交只复用仍为 PENDING 的同用户/商品/类型记录；已 CANCELED 记录不会阻止新建后续意向，历史撤回记录继续保留。
- 用户撤回仅允许 PENDING；后台不提供删除，允许筛选 CANCELED；后台状态只正向推进 CONTACTED/CLOSED，重复设置同状态幂等。
- 商品 LEFT JOIN 不带 ON_SALE 条件，所以商品下架后后台仍能看到意向；商品标题缺失时使用“商品已不存在”兜底。
- 用户新建意向增加 `product.status = ON_SALE` 校验；下架商品新建返回 `PRODUCT_NOT_FOUND`，但不影响后台查看历史线索。
- PENDING 重复提交改为先查后插入：内容、联系方式、SKU 完全一致时复用；任一不同返回 `PURCHASE_INTENT_DUPLICATED`，既有记录和 `updated_at` 不变；并发冲突仍由 V15 部分唯一索引兜底。
- 非空 SKU 新建增加 `SkuStatus.ENABLED` 校验；商品级意向仍允许，历史停用 SKU 记录不回溯。
- 全局不存在路径由兜底 500 修正为 HTTP 404/`NOT_FOUND`，方法存在但不匹配仍保持 HTTP 405。
- 用户商品详情只新增意向入口和对话框，不改变购物车、立即购买、库存展示和订单请求。

## 四、自动化验证

### 命令与结果

- `mvn -q -Dtest=PurchaseIntentIntegrationTest test`：通过；V15 测试库迁移成功，专项 4 项测试通过。
- `mvn -q verify`：通过；全量后端测试通过，Flyway 校验 15 个迁移，测试库当前 V15。
- `mvn -q '-Dtest=GlobalExceptionHandlerTest,PurchaseIntentIntegrationTest' test`：通过；覆盖不存在路径 404 和下架商品拒绝新意向。
- `mvn -q '-Dtest=PurchaseIntentIntegrationTest' test`：通过；专项 4 项测试覆盖重复提交区分和 SKU 启停语义。
- `pnpm --filter @jiyu/web typecheck`：通过。
- `pnpm --filter @jiyu/web build`：通过，Vite 转换 1738 modules；CSS 466.75 kB（gzip 64.23 kB），编辑器独立 chunk 291.13 kB（gzip 70.74 kB），主 JS 1280.80 kB（gzip 423.81 kB）。
- `pnpm --filter @jiyu/admin typecheck`：通过。
- `pnpm --filter @jiyu/admin build`：通过，Vite 转换 1678 modules；CSS 391.76 kB（gzip 51.86 kB），JS 1104.09 kB（gzip 355.16 kB）。

### 两库迁移

- `jiyu_test`：`mvn verify` 日志确认 V14→V15 成功，当前 schema version 为 V15。
- `jiyu`：dev profile 临时启动 18084 端口，日志确认 V14→V15 成功，当前 schema version 为 V15；临时进程已停止。
- 两库 schema 版本均为 V15；未改写 V1–V14。

### 手动步骤（待评审执行）

1. 未登录打开商品详情，点击“咨询 / 采购意向”，确认跳转登录并带回详情路径。
2. 登录后分别提交 CONSULT/PURCHASE，检查说明必填、500 字限制、可选规格/联系方式和成功反馈；连续提交同商品同类型确认仍为同一条 PENDING 记录。
3. 个人中心打开“我的购买意愿”，确认商品标题、类型、说明、联系方式和状态；撤回后显示 CANCELED，重复撤回不报错。
4. 用另一用户尝试撤回第一用户意向，确认业务码 `CONTENT_NOT_FOUND`；普通用户访问后台列表确认 HTTP 403。
5. ADMIN 打开购买意愿，按状态/类型/商品 ID筛选，确认下架商品历史意向仍显示；推进 PENDING→CONTACTED→CLOSED，重复动作不产生副作用。
6. 对照提交前后 SKU stock、商品 sales、order/order_item 行数，确认完全不变。

## 五、偏差与已知留白

- 真实浏览器手测尚未执行，需重点确认登录回跳、对话框视觉、后台筛选、下架商品展示、重复业务码弹窗保留输入，以及跳转 `/me?tab=intents` 直接定位购买意愿分区。
- 联系方式仅作为意向记录字段保存，不同步到用户资料，不发送邮件/短信。
- 当前后台没有意向详情页；列表已展示说明、用户联系信息、商品和状态，详情/备注/指派属于未做项。
- 未做统计报表、批量操作和转订单；意向永远不会自动触碰订单域。

本记录完成后停下等待评审，不自行推送。
