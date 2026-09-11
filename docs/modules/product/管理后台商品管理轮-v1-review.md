# 管理后台商品管理轮 v1 Review 记录

> 本记录按《开发协作规则-v1》五段式记录事实、验证和留白，不写“评审通过”结论。

## 一、完整文件清单

### 迁移（Flyway）

- `app/backend/src/main/resources/db/migration/V14__add_product_recommended.sql`：新增 V14，仅给 `product` 增加 `recommended BOOLEAN NOT NULL DEFAULT FALSE`，并写中文列级 COMMENT。

### domain

- 本组无新增或修改；继续复用 `ProductStatus`、`SkuStatus` 与 `StockLevel`。

### application

- `app/backend/src/main/java/com/jiyu/product/application/AdminProductService.java`：新增管理端商品分页、详情、SPU 编辑、推荐标记和 SKU 编辑；版本条件失败返回 `VERSION_CONFLICT`，不提供删除。
- `app/backend/src/main/java/com/jiyu/product/application/ProductQueryService.java`：公开商品列表/详情补充推荐字段；SKU `maxBuyQty` 按三档库存返回 `0/10/99`，不再编码低库存原值。
- `app/backend/src/main/java/com/jiyu/cart/application/CartService.java`：购物车视图的 `maxBuyQty` 同步按三档库存返回，保留写入/校验时以后端真实库存为准。

### infrastructure

- `app/backend/src/main/java/com/jiyu/product/infrastructure/persistence/ProductDO.java`：增加 SPU `recommended` 持久化字段。
- `app/backend/src/main/java/com/jiyu/product/infrastructure/persistence/ProductAdminPageRow.java`：新增管理端商品分页投影，包含后台可见库存、SKU 数量、状态、推荐和版本。
- `app/backend/src/main/java/com/jiyu/product/infrastructure/persistence/ProductPageRow.java`：公开列表投影增加推荐字段。
- `app/backend/src/main/java/com/jiyu/product/infrastructure/persistence/ProductMapper.java`：增加管理端分页查询、SPU 版本更新和推荐版本更新；推荐更新不触碰销量/收藏数。
- `app/backend/src/main/java/com/jiyu/product/infrastructure/persistence/ProductSkuMapper.java`：增加 SKU 规格、价格、库存、状态的版本条件更新。
- `app/backend/src/main/resources/mapper/product/ProductPageQuery.xml`：补公开推荐字段与 `recommended` 排序；增加后台全状态/全分类商品聚合查询。

### web

- `app/backend/src/main/java/com/jiyu/product/web/AdminProductController.java`：新增六个管理端读写接口；每个方法均显式使用 `@PreAuthorize("hasRole('ADMIN')")`，没有删除映射。
- `app/backend/src/main/java/com/jiyu/product/web/AdminProductDtos.java`：新增管理端商品/SKU列表、详情、编辑和推荐请求 DTO；金额单位、URL、非负库存和版本约束在 DTO/服务两侧表达。
- `app/backend/src/main/java/com/jiyu/product/web/ProductDtos.java`：公开商品列表/详情 DTO 增加推荐字段，保持库存原值不出现在用户端。
- `app/backend/src/main/java/com/jiyu/product/web/ProductQuery.java`：排序白名单增加 `recommended`。

### 测试

- `app/backend/src/test/java/com/jiyu/product/AdminProductIntegrationTest.java`：新增管理端集成测试，覆盖 USER→403、分类/状态/推荐筛选、推荐幂等和计数不变、SPU/SKU 版本冲突、下架/停用不可下单及已有订单快照不变。
- `app/backend/src/test/java/com/jiyu/common/web/GlobalExceptionHandlerTest.java`：补未映射 HTTP 方法返回 405/`METHOD_NOT_ALLOWED` 的回归测试。
- `app/backend/src/test/java/com/jiyu/common/web/TestExceptionController.java`：为 405 回归测试提供仅支持 GET 的测试端点。
- `app/backend/src/test/java/com/jiyu/product/ProductIntegrationTest.java`：补 LOW 库存 SKU 的 `maxBuyQty=10` 档位断言，防止重新暴露精确库存。
- `app/backend/src/test/java/com/jiyu/cart/CartIntegrationTest.java`：更新低库存购物车视图断言为档位上限 `10`。

### shared / api-client

- `app/backend/src/main/java/com/jiyu/common/error/ErrorCode.java`：增加通用 `VERSION_CONFLICT` 与 `METHOD_NOT_ALLOWED` 错误码。
- `app/frontend/packages/shared/src/index.ts`：增加商品/SKU 状态、推荐排序和管理端商品/SKU 类型。
- `app/frontend/packages/api-client/src/index.ts`：增加管理端商品列表、详情、推荐切换、SKU列表和商品/SKU更新函数。

### 页面与组件

- `app/frontend/apps/admin/src/components/AdminShell.vue`：启用“商品管理”入口；其它购买意愿、用户管理等禁用项保持不变。
- `app/frontend/apps/admin/src/router/index.ts`：增加 `/products` 管理端路由，沿用登录守卫。
- `app/frontend/apps/admin/src/views/products/AdminProductListView.vue`：新增商品分页、分类/状态/推荐筛选、推荐切换和编辑入口，刷新保留列表并用遮罩表达重载。
- `app/frontend/apps/admin/src/views/products/AdminProductEditView.vue`：新增 SPU 文案/URL/JSON/场景/分类/状态编辑和 SKU 规格/价格/库存/启停编辑；未提供删除按钮。
- `app/frontend/apps/web/src/components/ProductCard.vue`：商品卡片显示推荐标签。
- `app/frontend/apps/web/src/views/mall/MallListView.vue`：增加“推荐优先”排序选项并同步 URL 白名单。
- `app/frontend/apps/web/src/views/product/ProductDetailView.vue`：商品详情显示推荐标签。

### 文档与索引

- `docs/modules/product/管理后台商品管理轮-v1.md`：本轮任务书，纯文档改动。
- `docs/modules/product/管理后台商品管理轮-v1-review.md`：本 Review 记录，纯文档改动。
- `docs/README.md`：增加商品模块任务书/Review 索引和最新指针，纯文档改动。

## 二、推荐阅读顺序

1. `V14__add_product_recommended.sql`：核对仅新增推荐布尔列、默认值、中文 COMMENT，以及没有改写 V1–V13。
2. `ProductStatus`、`SkuStatus`、`StockLevel`：确认商品/SKU 状态机和用户端库存三档契约未被扩展为库存原值；本组文件未改。
3. `ProductDO`、`ProductPageRow`、`ProductAdminPageRow`：核对 SPU 推荐字段、后台库存投影与公开投影隔离，避免把 `totalStock/stock` 带入用户响应。
4. `ProductMapper`、`ProductSkuMapper`、`ProductPageQuery.xml`：核对推荐排序 SQL、后台筛选、SPU/SKU `version` 条件更新、库存非负入口，以及推荐不更新 `sales/favorite_count`。
5. `AdminProductService`、`ProductQueryService`：核对管理员全状态编辑、分类存在性、版本冲突、订单快照不回写和公开商品仍只展示上架/启用数据。
6. `AdminProductDtos`、`ProductDtos`、`ProductQuery`、`ErrorCode`：核对金额单位：分、URL/JSON/非负库存校验、排序白名单、前后端错误码一致。
7. `AdminProductController`：逐个核对六个 `/api/admin/products/**` 方法均有 `@PreAuthorize("hasRole('ADMIN')")`，且不存在商品/SKU删除接口。
8. `AdminProductIntegrationTest`：先看 USER→403，再看推荐幂等/计数、版本冲突、下架/停用不可下单和旧订单快照金额/标题不变的断言。
9. `shared/src/index.ts`、`api-client/src/index.ts`：核对推荐字段与状态类型、管理端请求体和接口路径与后端一致。
10. `AdminShell.vue`、admin router、`AdminProductListView.vue`、`AdminProductEditView.vue`：核对入口、筛选/刷新/错误态、版本提交、无删除入口及其余禁用项。
11. `ProductCard.vue`、`MallListView.vue`、`ProductDetailView.vue`：核对用户端只增加推荐标签与推荐优先排序，不显示具体库存，旧商城路径和互动入口不变。

## 三、与任务书/上一轮的差异与兼容影响

- 相比上一轮 V13 管理后台内容管理，本轮只新增 V14 的 SPU 推荐状态和商品管理能力；V1–V13 未改，商品/SKU 没有删除接口。本轮补充通用未映射 HTTP 方法的 405 响应，并修复此前 `maxBuyQty=min(stock,99)` 在低库存时可能反推出精确库存的历史契约缺陷。
- 公开商品列表与详情是向后兼容的加字段变更：增加 `recommended`；用户端仍按 `ProductStatus.ON_SALE`、`SkuStatus.ENABLED` 查询，库存仍转换为“充足/紧张/无货”，SKU `maxBuyQty` 现在按库存档位返回 `0/10/99`。
- `ProductQuery.sort` 增加 `recommended`，SQL 使用 `p.recommended DESC, p.id DESC`；其它排序值行为保持不变。
- 管理端 SPU 编辑和推荐切换、SKU 价格/库存/状态编辑均携带版本；版本不匹配返回 `VERSION_CONFLICT`，不会静默覆盖。推荐重复提交在同版本下无第二次版本/计数副作用。
- 商品下架、SKU 停用复用订单域既有校验，不能新下单；已有订单读取 `order_item` 快照，不读取当前商品标题/价格，因此当前商品改价/改文案不改历史订单。
- 明确不做真实上传、分类/品牌 CRUD、批量、日志、版本历史、首页改版和商品/SKU物理删除；侧栏购买意愿、用户管理仍禁用。

## 四、自动化验证

### 命令与结果

- `mvn -q -Dtest=AdminProductIntegrationTest,ProductIntegrationTest test`：通过；专项管理端 2 项、公开商品回归 1 项。
- `mvn -q -Dtest=GlobalExceptionHandlerTest,ProductIntegrationTest test`：本轮补丁专项回归通过；覆盖未映射 HTTP 方法 405/`METHOD_NOT_ALLOWED` 与 LOW 库存 `maxBuyQty=10`。
- `pnpm --filter @jiyu/admin typecheck`：通过。
- `pnpm --filter @jiyu/web typecheck`：通过。
- `pnpm --filter @jiyu/admin build`：通过，Vite 转换 1675 modules；CSS 388.39 kB（gzip 51.64 kB），JS 1098.69 kB（gzip 354.11 kB）。
- `pnpm --filter @jiyu/web build`：通过，Vite 转换 1738 modules；CSS 466.56 kB（gzip 64.20 kB），编辑器独立 chunk 291.13 kB（gzip 70.74 kB），主 JS 1275.94 kB（gzip 422.39 kB）。
- `mvn -q verify`：通过；Spotless 与全部 33 个后端测试通过，分布为 auth 5、cart 2、异常处理 4、community admin 2、community 4、interaction 3、order admin 3、order 5、product admin 2、product 1、user mapper 2。

### 两库迁移

- `jiyu_test`：V14 专项测试日志确认 Flyway 校验 14 个迁移，V13→V14 成功，当前 schema version 为 V14。
- `jiyu`：dev profile 以随机端口启动，日志确认 Flyway 校验 14 个迁移，V13→V14 成功，当前 schema version 为 V14；随后已停止随机端口进程。
- 两库 schema 版本均为 V14；未改写 V1–V13。

### 手动步骤（用户已验部分与待评审项）

1. 用户已验：管理员商品列表/推荐切换/商品与 SKU 编辑流程；分类筛选、分页和异常态视觉可由评审继续复核。
2. 用户已验：USER 访问管理端接口得到 403，侧栏其它禁用项未被打开。
3. 用户已验：真实下单后修改商品/SKU 价格与文案，订单金额、明细标题及快照价格保持不变。
4. 用户已验：前台推荐标签、推荐优先和三档库存文案；本轮新增 LOW 档购买上限不暴露精确库存的自动化断言。
5. 待评审复核：未映射 `DELETE /api/admin/products/{id}`、`DELETE /api/admin/orders/{id}` 应返回 HTTP 405 + `METHOD_NOT_ALLOWED`，而非 500。

## 五、偏差与已知留白

- 评审手测范围仍可能补充管理员页面异常态、Network 观测和不同库存边界；用户已反馈的真实下单快照证据已纳入上方手测记录。
- 历史契约问题：旧实现 `maxBuyQty=min(stock,99)` 会在库存小于 99 时暴露精确库存，本轮已改为库存档位值 `0/10/99`；后端实际下单库存校验仍是最终约束。
- 历史 HTTP 契约问题：未映射 HTTP 方法此前会落入 500；本轮已补 `HttpRequestMethodNotSupportedException` → HTTP 405 + `METHOD_NOT_ALLOWED`，并增加回归测试。
- `mvn verify` 期间 PostgreSQL 18.6 会提示当前 Flyway 版本尚未测试该 PostgreSQL 版本；这是既有环境提示，不是本轮失败。
- 管理端目前编辑已有商品和已有 SKU，不提供新增商品、新增 SKU、删除商品或删除 SKU；这些属于本轮明确边界。
- dev 迁移使用随机端口是为了避开既有 8084 进程；迁移已在 WebServer 完整启动前成功执行，随机进程已停止，未停止既有开发服务。

本记录只陈述实现、验证和留白事实；完成后等待评审，不自行推送。
