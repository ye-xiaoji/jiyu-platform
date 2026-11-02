# DDD 转 MVC R2 执行记录 v1

## 执行范围

- 基线 HEAD：`a641be60347a9a236e26d4e944576318da0d47a7`。
- 分支：`refactor/ddd-to-mvc`。
- 本次仅执行行动指南 R2 商品模块试点；R1 既有未提交改动、R0/R1 审核文档及其审核结论均保留。
- 未执行 R3；未自动提交、未推送，也未清理 `http-client.env.json`、`tmp/` 或其他无关设计资产。

## 商品模块迁移映射

商品模块的职责归位保持类内容不变，仅调整包路径、包声明和必要导入：

| 原路径 | R2 路径 |
| --- | --- |
| `product/web/AdminProductController.java` | `product/controller/AdminProductController.java` |
| `product/web/CategoryController.java` | `product/controller/CategoryController.java` |
| `product/web/ProductController.java` | `product/controller/ProductController.java` |
| `product/web/AdminProductDtos.java` | `product/dto/AdminProductDtos.java` |
| `product/web/ProductDtos.java` | `product/dto/ProductDtos.java` |
| `product/web/ProductQuery.java` | `product/dto/ProductQuery.java` |
| `product/application/AdminProductService.java` | `product/service/AdminProductService.java` |
| `product/application/CategoryService.java` | `product/service/CategoryService.java` |
| `product/application/ProductQueryService.java` | `product/service/ProductQueryService.java` |
| `product/infrastructure/persistence/CategoryDO.java` | `product/entity/CategoryDO.java` |
| `product/infrastructure/persistence/ProductDO.java` | `product/entity/ProductDO.java` |
| `product/infrastructure/persistence/ProductSkuDO.java` | `product/entity/ProductSkuDO.java` |
| `product/infrastructure/persistence/CategoryMapper.java` | `product/mapper/CategoryMapper.java` |
| `product/infrastructure/persistence/ProductMapper.java` | `product/mapper/ProductMapper.java` |
| `product/infrastructure/persistence/ProductSkuMapper.java` | `product/mapper/ProductSkuMapper.java` |
| `product/infrastructure/persistence/ProductPageRow.java` | `product/projection/ProductPageRow.java` |
| `product/infrastructure/persistence/ProductAdminPageRow.java` | `product/projection/ProductAdminPageRow.java` |
| `product/domain/ProductConstants.java` | `product/constants/ProductConstants.java` |
| `product/domain/ProductStatus.java` | `product/enums/ProductStatus.java` |
| `product/domain/SkuStatus.java` | `product/enums/SkuStatus.java` |
| `product/domain/StockLevel.java` | `product/enums/StockLevel.java` |

调用方同步更新了 `CartService`、`PurchaseIntentService`、`InteractionService`、`MeService`、`OrderService` 的商品类型和 Mapper 导入；`OrderIntegrationTest` 的 `ProductSkuMapper` 导入同步更新。`ProductIntegrationTest` 与 `AdminProductIntegrationTest` 无旧商品 FQCN 导入，但已纳入回归执行。

## XML 与行为契约

`app/backend/src/main/resources/mapper/product/ProductPageQuery.xml` 仅更新 Mapper、分页投影和管理分页投影的完整类名。经基线文本归一化比对，文件共 131 行，SQL、列顺序、参数、`resultMap` 构造器顺序均未改变。

本次未修改：

- DTO record 字段、字段顺序、校验注解和 JSON 形状；
- Controller 路径、HTTP 方法、`@PreAuthorize("hasRole('ADMIN')")` 权限约束；
- `StockLevel` 三档库存口径、库存隐藏规则、最大购买数量和库存扣减/回补语义；
- Service 的 `@Transactional`/`readOnly` 声明及事务边界；
- Mapper 注解 SQL、数据库字段、Flyway 迁移和数据库结构。

扫描 `app/backend/src` 未发现 `com.jiyu.product.web`、`com.jiyu.product.application`、`com.jiyu.product.infrastructure.persistence` 或 `com.jiyu.product.domain` 的旧完整类名引用。

## 验证证据

1. 聚焦回归（商品及依赖调用方）：

   ```text
   mvn -q -Dtest=ProductIntegrationTest,AdminProductIntegrationTest,CartIntegrationTest,CartConcurrencyIntegrationTest,OrderIntegrationTest,InteractionIntegrationTest test
   ```

   结果：通过；相关报告无失败、错误或跳过。

2. 最终完整验证：

   ```text
   mvn clean verify
   ```

   结果：`BUILD SUCCESS`；Surefire 汇总 `Tests run: 113, Failures: 0, Errors: 0, Skipped: 0`。

3. `git diff --check`：通过。仅输出 Git 的换行符提示，无空白错误。

测试使用 `jiyu_test` 数据库，Flyway 成功校验 25 个迁移并确认 schema 已是 25；日志中的 PostgreSQL 18.6 高于当前 Flyway 支持上限 17 的提示为既有环境告警，不是本次代码错误。

## 停止点

R2 商品模块试点、调用方/测试导入同步及 XML 完整类名更新已完成。当前工作区继续保留 R1、R0/R1 审核文档和其他既有未提交改动；本记录是独立新增文档。现停在 R2，等待 Claude 审核，不进入 R3。

## 当前前后端读取复核

### 环境

- Windows 11；Java 21；Maven 3.9.11；Node.js v24.15.0；pnpm 11.22.0。
- 后端由当前工作区 `app/backend` 以默认 `dev` profile 启动：`http://127.0.0.1:8084`，连接本机 PostgreSQL 18.6 的 `jiyu`，Flyway schema 25 已是最新。
- 前端使用当前正式 workspace：`apps/web` 在 `http://127.0.0.1:5173`，`apps/admin` 在 `http://127.0.0.1:5174`；两侧 `/api` Vite 代理均指向 `http://localhost:8084`。
- 本机原先没有 Redis 监听；为完成当前进程的认证链读取，临时启动了可删除的 Docker 容器 `codex-r2-redis`（`redis:7-alpine`，映射 `localhost:6379`），未写入仓库或业务数据。
- 正式前端 `@jiyu/web`、`@jiyu/admin` 的 `typecheck` 和 `build` 均通过。
- 本机未提供 Playwright 或 Chrome CDP 可调用入口，因此本次前端验证是正式 Vite 路由 HTML 加载和同源 `/api` 代理的 HTTP smoke；未冒称已完成浏览器 DOM、截图或视觉断言。

### 路由、步骤和结果

| 场景 | 正式前端路由 | 实际读取/边界请求 | 结果 |
| --- | --- | --- | --- |
| 商品列表分页 | `/mall` | `GET /api/products?page=1&size=12` | HTTP 200 / `OK`；返回 4 条，`page=1`、`size=12`、`total=4` |
| 商品筛选与排序 | `/mall` | `GET /api/products?page=1&size=12&categoryId=1&stockLevel=SUFFICIENT&sort=price_asc` | HTTP 200 / `OK`；返回 2 条（商品 ID 4、1），筛选和价格升序生效 |
| 商品详情与 SKU | `/products/1` | `GET /api/products/1` | HTTP 200 / `OK`；商品“灵巧人形机器人”，返回 2 个 SKU，包含 `specLabel`、`priceCents`、三档 `stockLevel` 和 `maxBuyQty` |
| 分类筛选候选 | `/mall` | `GET /api/categories` | HTTP 200 / `OK`；返回 3 个分类，供正式前端筛选控件使用 |
| 管理端商品列表未登录边界 | `/products` | `GET /api/admin/products?page=1&size=12`（经 5174 代理） | HTTP 401 / `AUTH_REQUIRED`；前端管理路由也标记 `requiresAuth` |
| 管理端商品详情未登录边界 | `/products/1` | 通过管理端页面入口可返回 Vite HTML；实际授权 API 读取受同一认证门禁保护 | 未登录不进入授权读取 |

执行步骤是：启动当前后端 → 启动正式 web/admin Vite → 访问 `/mall`、`/products/1`、`/products`、`/products/1`（管理端）确认均返回 HTTP 200 的 Vite HTML → 通过同一前端 `/api` 代理执行只读 GET → 对照 HTTP 状态、业务码、分页字段、筛选结果和 SKU 字段。

管理端授权读取未完成：当前 `jiyu` 库存在 `ADMIN` 账号，但本次环境没有提供该账号口令，且未设置 `ADMIN_INITIAL_PASSWORD`；未创建临时账号、未修改管理员口令、未写入或重置业务数据。因而未冒充管理员，也未把未登录 401 误记为授权读取通过。普通 USER → 管理端 403 的真实浏览器会话同样因没有可用登录凭据而未执行；后端已有集成测试覆盖该权限链。

### R2 完整文件清单

迁移源文件与目标文件的 21 组对应关系见本记录“商品模块迁移映射”表。为便于复核，R2 相关文件全集补列如下：

- 商品目标源码：`app/backend/src/main/java/com/jiyu/product/{controller/{AdminProductController,CategoryController,ProductController}.java,dto/{AdminProductDtos,ProductDtos,ProductQuery}.java,service/{AdminProductService,CategoryService,ProductQueryService}.java,entity/{CategoryDO,ProductDO,ProductSkuDO}.java,mapper/{CategoryMapper,ProductMapper,ProductSkuMapper}.java,projection/{ProductPageRow,ProductAdminPageRow}.java,enums/{ProductStatus,SkuStatus,StockLevel}.java,constants/ProductConstants.java}`。
- 商品调用方：`app/backend/src/main/java/com/jiyu/cart/application/CartService.java`、`app/backend/src/main/java/com/jiyu/intent/application/PurchaseIntentService.java`、`app/backend/src/main/java/com/jiyu/interaction/application/{InteractionService,MeService}.java`、`app/backend/src/main/java/com/jiyu/order/application/OrderService.java`。
- 测试与 XML：`app/backend/src/test/java/com/jiyu/order/OrderIntegrationTest.java`、`app/backend/src/test/java/com/jiyu/product/{ProductIntegrationTest,AdminProductIntegrationTest}.java`、`app/backend/src/main/resources/mapper/product/ProductPageQuery.xml`。
- 正式前端读取面：`app/frontend/apps/web/src/router/index.ts`、`app/frontend/apps/web/src/views/mall/MallListView.vue`、`app/frontend/apps/web/src/views/product/ProductDetailView.vue`、`app/frontend/apps/admin/src/router/index.ts`、`app/frontend/apps/admin/src/views/products/{AdminProductListView,AdminProductEditView}.vue`、`app/frontend/packages/api-client/src/{index,http}.ts`、`app/frontend/apps/{web,admin}/vite.config.ts`。
- 记录与审核入口：`docs/plan/DDD转MVC-R2执行记录-v1.md`、`docs/plan/DDD转MVC-R2执行记录-v1-review.md`；既有 R0/R1 执行记录和审核文档保持原样保留。

### 推荐阅读顺序

1. `docs/plan/DDD转MVC重构行动指南-v1.md`：先看 R0–R3 的边界和 R2 验收要求。
2. `docs/plan/DDD转MVC-R0基线与迁移映射-v1.md` 及其 review：确认基线、归属、契约和审核结论。
3. `docs/plan/DDD转MVC-R1执行记录-v1.md` 及 `docs/plan/DDD转MVC-R1执行记录-v1-review.md`：确认 R1 公共 Redis 门面和配置类型已通过且未被覆盖。
4. 本记录的“商品模块迁移映射”与“XML 与行为契约”：先看完整归位和不变项，再看验证证据。
5. 后端按调用链阅读：`ProductController`/`AdminProductController` → `ProductQueryService`/`AdminProductService` → `ProductMapper`/`ProductSkuMapper` → Entity/Projection/DTO → `ProductPageQuery.xml`。
6. 再看调用方和测试：购物车、购买意向、互动、我的、订单，以及 `ProductIntegrationTest`、`AdminProductIntegrationTest`、`OrderIntegrationTest`。
7. 最后看正式前端：`app/frontend/README.md` → 两侧 router → `packages/api-client` → web 商品列表/详情 → admin 商品列表/详情；本记录“当前前后端读取复核”对应实际路由、请求和阻塞结果。
