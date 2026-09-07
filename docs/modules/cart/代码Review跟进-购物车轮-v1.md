# 购物车轮 v1：代码 Review 跟进指南

> 本文配合 `docs/modules/cart/购物车轮-v1.md` 使用，记录本轮代码变更的阅读顺序、验收证据与已知边界。

## 一、推荐阅读顺序

### 1. 先看任务书，确认范围

文件：`docs/modules/cart/购物车轮-v1.md`

先确认本轮只做购物车条目、实时商品/SKU 状态与价格、用户端购物车页面和角标；不做结算、下单、库存扣减/锁定、管理端功能，也不修改 V1-V6。

### 2. 看迁移与持久化模型

文件：

- `app/backend/src/main/resources/db/migration/V7__create_cart_item_table.sql`
- `app/backend/src/main/java/com/jiyu/cart/infrastructure/persistence/CartItemDO.java`
- `app/backend/src/main/java/com/jiyu/cart/infrastructure/persistence/CartItemMapper.java`
- `app/backend/src/main/resources/mapper/cart/CartItemMapper.xml`

重点核对表只保存 `user_id/sku_id/quantity`，唯一约束为同用户同 SKU，未新增外键；查询通过商品与 SKU 实时投影读取标题、价格、状态和规格。SQL 返回给服务层的库存只用于计算，不进入 API 响应。

### 3. 看领域状态与应用服务

文件：

- `app/backend/src/main/java/com/jiyu/cart/domain/CartItemState.java`
- `app/backend/src/main/java/com/jiyu/cart/application/CartService.java`
- `app/backend/src/main/java/com/jiyu/cart/web/CartDtos.java`

检查状态优先级为商品下架、规格禁用、无货；可购买数量上限为 `min(stock, 99)`；金额字段使用 Long 分；加购同 SKU 累加，改量为直接设定；所有读写都按认证 userId 过滤，越权统一返回 `CART_ITEM_NOT_FOUND`。

### 4. 看控制器与公共错误语义

文件：

- `app/backend/src/main/java/com/jiyu/cart/web/CartController.java`
- `app/backend/src/main/java/com/jiyu/common/error/ErrorCode.java`

逐个核对五个接口：列表、加购、改量、删除、清空。确认 `/api/cart/**` 未加入安全放行清单；业务失败仍为 HTTP 200 + 业务码，未登录为 401，参数校验为 400。

### 5. 看后端测试

目录：`app/backend/src/test/java/com/jiyu/cart/`

重点检查测试不依赖 V4 演示种子，使用测试库和测试用户覆盖：重复加购与上限、下架/禁用/无货、实时价格与合计、改量/删除/清空、越权、401 与 400。

### 6. 看前端契约、请求和状态同步

文件：

- `app/frontend/packages/shared/src/index.ts`
- `app/frontend/packages/api-client/src/index.ts`
- `app/frontend/apps/web/src/stores/cart.ts`
- `app/frontend/apps/web/src/components/SiteHeader.vue`

确认前端类型与后端字段 1:1 对齐；金额只在展示层由分转元；角标通过购物车 GET 校准，登录态才显示；api-client 复用既有 token 注入，不手写请求头。

### 7. 最后看用户端页面与路由

文件：

- `app/frontend/apps/web/src/views/product/ProductDetailView.vue`
- `app/frontend/apps/web/src/views/cart/CartView.vue`
- `app/frontend/apps/web/src/router/index.ts`

检查详情页加购、未登录引导、重复加购和不可购买提示；购物车页数量调整、删除、失效项置灰、仅可用项合计、刷新持久化与 `/cart` 登录守卫。确认原始库存数字不出现在页面。

## 二、Review 要点清单

- 数据边界：只存 SKU，不存 SPU 快照；商品和 SKU 状态、价格每次列表查询实时读取。
- 权限边界：userId 来自 Bearer 的 `Authentication`，不能从请求体或路径取得；所有条目操作必须带 owner 条件。
- 状态边界：失效条目保留并可移除，不自动清理；失效项数量不可修改。
- 金额边界：后端与共享类型使用 Long 分，页面统一格式化为元，JSON 金额为 number。
- 库存边界：只返回状态和 `maxBuyQty`，不得返回原始 stock；购物车轮不锁库存、不扣库存。
- 请求边界：详情加购、角标和购物车页使用 api-client；管理端、登录逻辑和原型不在本轮范围。

## 三、验收结果

- Flyway：确认已有最大版本为 V6；V7 在 `jiyu_test` 成功执行，V1-V6 未修改。
- 后端：`mvn -q verify` 通过，共 13 条测试，Auth 5、Cart 2、GlobalExceptionHandler 3、Product 1、UserMapper 2；失败 0、错误 0、跳过 0。
- 前端：用户端 `vue-tsc --noEmit` 与 `vite build` 通过；构建仅有既有 chunk size 提示。
- 代码范围：新增 cart 后端分层、V7、测试、用户端购物车页/store、详情加购、header 角标及 shared/api-client 增量；未新增依赖，未改管理端、后端既有迁移和原型。
- 手动测试准备：为验证失效 SKU，曾将本地开发库商品 `product_id=1` 临时改为 `OFF_SHELF`，验证后已恢复为 `ON_SALE`；数据库回读确认正常。
- 浏览器手测：完整登录态加购、重复加购、超限、购物车改量/删除/刷新持久化、失效项移除和未登录引导，待评审环境复核；当前已由 MockMvc、类型检查和构建验证接口与前端契约。

## 四、已知边界

- 本轮不提供结算按钮的实际动作，按钮保持禁用并提示订单模块下一轮接入。
- 后端清空接口已实现，前端不额外提供清空按钮。
- 不实现库存扣减、锁定、失效项自动清理、收藏和管理端购物车。

## 五、Review 结论模板

```text
阻塞问题：无 / <文件与问题>
非阻塞问题：<可选>
数据与权限边界：通过 / 不通过
后端验证：通过 / 不通过
前端验证：通过 / 不通过
结论：通过 / 返修后复审
```
