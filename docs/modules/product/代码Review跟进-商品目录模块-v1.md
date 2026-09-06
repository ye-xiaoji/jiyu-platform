# 商品目录模块 v1：代码 Review 跟进指南

> 目的：帮助评审者按固定顺序检查本轮商品目录只读域、数据库迁移、查询安全边界和测试证据。

## 一、提交信息

- Commit：`e370499 feat: 新增商品目录域与公开查询接口`
- 本轮后续复审修复已包含在该提交前的工作区并完成验证：详情 JSONB 字段解析为 `JsonNode`，非法枚举参数统一返回 400/`VALIDATION_ERROR`。
- 本轮未修改 V1/V2；未提交口令、JWT secret 或访问 token。
- 后续增量：`V5__comment_product_tables.sql` 仅补充 PostgreSQL 表/字段注释，不改变数据结构或接口行为；第 5 个演示商品顺延至 V6。
- 微调轮增量：因 V5 已占用，金额升级使用 `V6__alter_product_sku_price_bigint.sql`；新增公共 `PageQuery`/`PageResult`，金额链路统一 `Long`，详情分类名改为直查，auth/product 成功路径直接返回 `ApiResponse<T>`。本轮仅行为不变的结构与类型打磨。

## 二、推荐阅读顺序

### 1. 先看任务书，锁定范围

文件：`docs/modules/product/后端商品目录模块-v1.md`

重点确认：只读三接口、V3/V4 数据模型、库存脱敏规则、排序白名单、测试不得依赖种子，以及 V4 第 5 个上架商品留待 V5 的偏差。

### 2. 看迁移和配置

文件：

- `app/backend/src/main/resources/db/migration/V3__create_product_tables.sql`
- `app/backend/src/main/resources/db/migration/V4__sample_products.sql`
- `app/backend/src/main/resources/db/migration/V5__comment_product_tables.sql`
- `app/backend/src/main/resources/application.yml`

核对 V3 仅新增分类/SPU/SKU 表和索引，V4 文件头标注开发演示数据；MyBatis XML mapper 路径已配置；V1/V2 不在本次提交中。注意 V4 已执行，不应直接改写，缺少的第 5 个演示商品走下轮 V5。

### 3. 看安全和公共错误边界

文件：

- `app/backend/src/main/java/com/jiyu/common/security/SecurityConfig.java`
- `app/backend/src/main/java/com/jiyu/common/error/ErrorCode.java`
- `app/backend/src/main/java/com/jiyu/common/web/GlobalExceptionHandler.java`

确认只新增商品 GET 路径 `permitAll`，没有放宽其它路径；详情不存在/下架统一为 HTTP 200 + `PRODUCT_NOT_FOUND`；参数校验、类型转换失败均为 HTTP 400 + `VALIDATION_ERROR`。

### 4. 看领域模型和持久化映射

文件：

- `app/backend/src/main/java/com/jiyu/product/domain/ProductConstants.java`
- `app/backend/src/main/java/com/jiyu/product/domain/ProductStatus.java`
- `app/backend/src/main/java/com/jiyu/product/domain/SkuStatus.java`
- `app/backend/src/main/java/com/jiyu/product/domain/StockLevel.java`
- `app/backend/src/main/java/com/jiyu/product/infrastructure/persistence/CategoryDO.java`
- `app/backend/src/main/java/com/jiyu/product/infrastructure/persistence/CategoryMapper.java`
- `app/backend/src/main/java/com/jiyu/product/infrastructure/persistence/ProductDO.java`
- `app/backend/src/main/java/com/jiyu/product/infrastructure/persistence/ProductMapper.java`
- `app/backend/src/main/java/com/jiyu/product/infrastructure/persistence/ProductPageRow.java`
- `app/backend/src/main/java/com/jiyu/product/infrastructure/persistence/ProductSkuDO.java`
- `app/backend/src/main/java/com/jiyu/product/infrastructure/persistence/ProductSkuMapper.java`
- `app/backend/src/main/resources/mapper/product/ProductPageQuery.xml`

重点核对：XML 使用 `ENABLED` SKU 聚合；排序只由 `<choose>` 白名单决定；`totalStock` 只存在内部投影；库存 0、1–10、≥11 映射为三种级别；金额字段单位为分。

### 5. 看应用服务和 Web 契约

文件：

- `app/backend/src/main/java/com/jiyu/product/application/CategoryService.java`
- `app/backend/src/main/java/com/jiyu/product/application/ProductQueryService.java`
- `app/backend/src/main/java/com/jiyu/product/web/CategoryController.java`
- `app/backend/src/main/java/com/jiyu/product/web/ProductController.java`
- `app/backend/src/main/java/com/jiyu/product/web/ProductDtos.java`
- `app/backend/src/main/java/com/jiyu/product/web/ProductQuery.java`

阅读要点：Controller 只有 GET；列表只查上架商品；详情只返回启用 SKU；`images`、`params`、`spec` 使用 `ObjectMapper.readTree` 转为 `JsonNode`，失败返回空对象；SKU 响应没有原始 `stock`，`maxBuyQty` 封顶 99。

### 6. 最后看测试证据

文件：`app/backend/src/test/java/com/jiyu/product/ProductIntegrationTest.java`

确认测试自行插入唯一数据，不依赖 V4 行数；覆盖分类启用与排序、上架过滤、分类/品牌/关键词/价格/库存筛选、销量排序、非法 sort、分页边界、详情 SKU 过滤、下架错误码、JSON 字段、不泄露库存、`maxBuyQty` 封顶和非法 `stockLevel` 类型转换。

## 三、测试与验收结果

执行命令：

```powershell
Set-Location E:\projectfamily\web-project\robotdemo1\app\backend
mvn -q verify
```

结果：全绿，共 11 条：Auth 5、GlobalExceptionHandler 3、Product 1、UserMapper 2；失败 0、错误 0、跳过 0。数据库为本机 PostgreSQL `jiyu_test`，Flyway 已验证至 V4。

手动摘要：

- `GET /api/categories`：HTTP 200，返回 3 个启用分类。
- `GET /api/products?keyword=&sort=price_asc`：HTTP 200，返回上架商品。
- `GET /api/products/{上架 id}`：HTTP 200、`code=OK`。
- `GET /api/products/{下架 id}`：HTTP 200、`code=PRODUCT_NOT_FOUND`。
- `/v3/api-docs`：包含分类、列表、详情 3 个商品路径。
- 列表与详情 JSON：未发现原始 `stock` 字段。

## 四、Review 注意事项

- 不要把 V4 已执行后的脚本直接改写；第 5 个演示商品在下一轮以 V5 补齐。
- `stock` 可以在 DO、SQL 聚合和内部投影中存在，但不得进入任何外部响应 DTO。
- `?stockLevel=FULL` 依赖 `MethodArgumentTypeMismatchException` 进入统一 400 分支，不能退化为 500。
- `price_cents`、`sales` 与 `maxBuyQty` 都是业务数值，但只有价格需要明确按“分”理解；库存原值始终不对外暴露。

## 五、Review 结论模板

```text
阻塞问题：无 / <问题及文件、行号>
非阻塞问题：V4 第 5 个演示商品留待 V5
测试结果：11/11 通过
迁移检查：V1/V2 未修改，V4 未改写
结论：通过 / 返修后复审
```
