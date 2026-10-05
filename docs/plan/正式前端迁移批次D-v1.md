# 正式前端迁移批次 D v1

## 范围与结论边界

本轮迁移正式用户端购物车、结算、订单列表与订单详情的视觉和状态层级，保留正式 API、服务端金额/库存校验、订单状态机、模拟支付和权限边界。

本轮未修改：

- `app/frontend/packages/api-client/src/index.ts`
- `app/frontend/packages/shared/src/index.ts`
- `auth`、`cart`、`ai` store 业务语义
- router guard
- `app/backend`
- 管理端订单页面
- 依赖和锁文件

浏览器中带真实值的订单页检查使用了 CDP 隔离读响应；这用于界面与状态分支验证，不视为真实业务落库或支付成功。真实 Cart/Order API 成功路径由后端集成测试覆盖。

## 完整文件清单

| 文件 | 变更 |
|---|---|
| `app/frontend/apps/web/src/views/cart/CartView.vue` | 迁移购物车商品行、选择、数量、服务端小计和结算预览 |
| `app/frontend/apps/web/src/views/checkout/CheckoutView.vue` | 迁移三段式配送/快照/支付提交布局，保留正式创建订单流程 |
| `app/frontend/apps/web/src/views/order/OrderListView.vue` | 迁移状态筛选、订单摘要、详情快照、支付/再次购买和分页视觉 |
| `app/frontend/apps/web/src/views/order/OrderDetailView.vue` | 迁移状态时间线、快照、履约、金额和沙箱支付/取消操作 |
| `docs/plan/正式前端迁移批次D-v1.md` | 本批次交付文档 |
| `docs/README.md` | plan 分区入口 |

## 推荐阅读顺序

1. `app/frontend/apps/web/src/views/cart/CartView.vue`：核对服务端购物车数据、选择预览、数量/删除和结算条件。
2. `app/frontend/apps/web/src/views/checkout/CheckoutView.vue`：核对三段式布局、表单校验、幂等提交和错误反馈。
3. `app/frontend/apps/web/src/views/order/OrderListView.vue`：核对订单状态筛选、详情快照补取、分页和动作显示。
4. `app/frontend/apps/web/src/views/order/OrderDetailView.vue`：核对时间线、商品快照、履约信息、金额和沙箱支付条件。
5. `docs/plan/正式前端迁移批次D-v1.md`：核对边界、证据和未执行项。

## API 与交互映射

### 购物车

| 项目 | 正式来源/行为 | 边界 |
|---|---|---|
| 购物车读取 | `getCart()` | 条目状态、库存上限、单价、服务端小计和总价来自后端 |
| 数量修改 | `updateCartItem(id, quantity)` | 300ms 防抖，失败后重新读取服务端购物车 |
| 删除 | `removeCartItem(id)` | 二次确认后调用正式 API |
| 购物车角标 | `cart.setCount()` | 使用服务端条目数量汇总 |
| 选择 | 当前用户页面本地 `selectedIds` | API 没有 selection 字段，因此选择仅用于页面预览 |
| 已选小计 | 汇总服务端 `subtotalCents` | 不重新计算单价，不伪造服务端选中态 |
| 结算 | `/checkout` | 仅在所有条目可购买且全选时开放；真实结算仍读取完整购物车 |
| 空/错误/失效 | 空态、错误重试、不可购买状态 | 不从原型复制本地金额或库存 |

### 结算

| 项目 | 正式来源/行为 | 边界 |
|---|---|---|
| 购物车结算 | `getCart()` | 只把 `AVAILABLE` 条目纳入页面快照 |
| 直接购买 | `getProductDetail(productId)` + URL `skuId`、`qty` | 保留 `/checkout?productId=&skuId=&qty=` 流程 |
| 联系人 | `contactName`、`contactEmail` | Element Plus 表单校验；后端仍会重新校验 |
| 备注 | `remark` | 最多 255 字符，可选 |
| 合计预览 | `formatPriceCents` + 服务端单价/数量 | 页面仅展示，`createOrder` 返回服务端金额 |
| 创建订单 | `createOrder(payload)` | `source`、SKU、quantity、幂等键和联系人信息按正式契约提交 |
| 防重复 | `submitting` + 稳定 `idempotencyKey` | 加载期间按钮禁用，重复点击不会发出第二个请求 |
| 成功跳转 | `cart.refreshCount()` + `/orders/:id` | 仅使用服务端返回订单 ID |
| 模拟支付说明 | 页面只说明后续沙箱支付 | 不显示真实扣款或支付成功 |
| 错误 | `submitError` + Element Plus message | 服务端失败不跳转、不伪造成功 |

### 订单列表

| 项目 | 正式来源/行为 | 边界 |
|---|---|---|
| 订单读取 | `getOrderList(page, 12)` | 服务端分页和状态字段 |
| 商品快照 | 对当前页订单调用 `getOrderDetail` 取首个 SKU | 详情调用失败时使用 CSS fallback，不伪造商品图 |
| 状态筛选 | 当前页 `OrderStatus` 本地筛选 | API client 当前不提供列表状态查询参数，不修改签名 |
| 分页 | `el-pagination` + `getOrderList(page)` | 当前页切换后重新读取服务端订单 |
| 查看详情 | `/orders/:id` | 保持正式详情入口 |
| 去支付 | 仅 `PENDING_PAYMENT` 显示 | 跳转订单详情，不在列表直接伪造支付 |
| 再次购买 | 仅 `COMPLETED` 显示 | 跳转首个快照商品详情；无快照时回商城 |

### 订单详情

| 项目 | 正式来源/行为 | 边界 |
|---|---|---|
| 详情 | `getOrderDetail(id)` | 只显示当前用户订单 |
| 状态时间线 | `createdAt`、`paidAt`、服务端 status | 没有时间戳的中间状态不伪造时间 |
| 商品快照 | `items[]` | 名称、规格、价格和数量均来自订单快照 |
| 金额 | `subtotalCents`、`totalPriceCents` | 服务端分为单位金额 |
| 履约信息 | 联系人、邮箱、备注、支付时间 | 不额外生成物流单号 |
| 模拟支付 | `payOrder(id, "SUCCESS" | "FAILURE")` | 仅 `PENDING_PAYMENT` 可操作，明确不真实扣款 |
| 取消 | `cancelOrder(id)` | 仅后端允许的待支付状态可取消；服务端回补库存 |
| 不存在/无权限 | 403/404 或 `ORDER_NOT_FOUND` | 显示“订单不存在或无权查看” |
| 其他错误 | ApiError | 可重试，不本地改变订单状态 |

## 金额、库存与订单状态边界

- 所有金额展示统一调用 `formatPriceCents`，页面不重新实现元/分换算。
- 购物车商品单价、服务端小计、总价和库存均来自 `getCart`。
- 结算页合计是提交前预览；订单创建后的金额以 `createOrder` 返回为准。
- 订单列表和详情金额均来自 `OrderSummary` / `OrderDetailView`。
- 购物车没有服务端 selection 字段，因此页面选择是显示层状态，不能作为服务端业务事实。
- 购物车结算要求所有条目可购买并全选；部分选择只用于预览，避免前端暗示不存在的部分结算能力。
- 支付成功、支付失败、已发货、已完成和已取消均以服务端状态响应为准；页面没有本地状态成功写法。
- 商品图片使用 `utils/media.ts` 白名单，外部图片不直接请求，显示 CSS fallback。

## 行为差异与兼容影响

- 四页从原先的紧凑列表升级为与 v2-3 一致的标题、面板、状态卡和响应式布局。
- 保留原有 API 调用、URL 直购参数、幂等键、错误提示、分页和路由跳转。
- 订单列表新增当前页状态筛选和服务端详情补图；没有修改 API client 契约。
- 订单详情新增真实字段驱动的时间线和履约信息；未增加虚假的发货/完成操作。
- 未登录访问仍由现有 router guard 保护。当前 guard 原样返回 `/login`，没有追加 redirect 参数；按要求未修改 guard。
- 未新增依赖、图标库、字体或 CDN。

## 自动化验证

在 `app/frontend` 执行：

| 命令 | 结果 |
|---|---|
| `pnpm --filter @jiyu/web typecheck` | 通过 |
| `pnpm --filter @jiyu/web build` | 通过 |
| `pnpm --filter @jiyu/admin typecheck` | 通过 |
| `pnpm --filter @jiyu/admin build` | 通过 |

在 `app/backend` 执行：

```text
mvn -q "-Dtest=CartIntegrationTest,OrderIntegrationTest" test
```

结果：通过，退出码 0。测试覆盖购物车接口和订单创建、状态机、模拟支付/取消等后端能力；日志中的 PostgreSQL 版本提示和 Mockito agent 提示不影响退出结果。

## 浏览器验证结果

- Chrome Headless：`154.0.8037.97`
- Vite：`5173`
- 证据：`.tmp/batch-d-validation/validation.json`、`.tmp/batch-d-validation/guard-recheck.json`
- 受保护页面的数据使用 CDP 隔离响应验证，不视为真实业务落库
- 购物车/订单真实 API 成功路径以后端集成测试为准

### 未登录

| 路由 | 实际结果 |
|---|---|
| `/cart` | 跳转 `/login` |
| `/checkout` | 跳转 `/login` |
| `/orders` | 跳转 `/login` |
| `/orders/1` | 跳转 `/login` |
| `/orders/999` | 跳转 `/login` |

当前 router guard 不追加 redirect query；因任务边界禁止修改 router guard，行为保持现状并单独记录，不声称已实现 redirect。

### 三档视口

| 页面 | 1440 | 1024 | 390 | 破图 | 外部请求 | 横向溢出 |
|---|---:|---:|---:|---:|---:|---:|
| `/cart` | 正常 | 正常 | 单栏 | 0 | 0 | 0 |
| `/checkout` | 三段式 | 三段式 | 单栏 | 0 | 0 | 0 |
| `/orders` | 正常 | 正常 | 单栏 | 0 | 0 | 0 |
| `/orders/1` | 正常 | 正常 | 单栏 | 0 | 0 | 0 |

### 关键交互（CDP 隔离 UI）

| 流程 | 操作 | 实测 |
|---|---|---|
| 购物车状态 | 两条数据中一条无货 | 显示服务端状态，结算按钮禁用 |
| 全选/单品 | 取消唯一可选条目 | “已选 0 / 1 件”，结算继续禁用 |
| 数量 | 增加数量 | UI 和服务端响应链更新为 2 |
| 删除 | 确认删除 | 条目移除并重新读取购物车 |
| 去结算 | 恢复全部可购买并点击 | 进入 `/checkout` |
| 结算三段 | 购物车入口 | 识别配送与联系人、商品快照、支付与提交三段 |
| 表单校验 | 清空联系人/邮箱提交 | 显示两条字段错误 |
| 提交防重复 | 挂起 POST 并连续点击 | 按钮 loading/disabled，POST 请求数仍为 1 |
| 提交失败 | 隔离返回库存不足 | 页面保留，显示错误，不伪造成功 |
| 直接购买 | `/checkout?productId=2&skuId=3&qty=2` | 1 个 SKU，合计 `¥1,798.00` |
| 订单筛选 | 点击“已完成”“待支付” | 行数和动作随状态变化 |
| 订单分页 | 点击第 2 页 | 显示第 2 页和对应订单 |
| 订单详情 | `/orders/1` | 待支付时间线、快照、金额和支付/取消按钮 |
| 模拟支付失败 | 点击“模拟支付失败” | 服务端错误反馈，状态仍为待支付 |
| 已完成订单 | 隔离详情状态 | 不显示支付操作，不伪造发货/完成按钮 |
| 订单不存在 | `/orders/999` | 显示订单不存在或无权查看 |

## 未执行项与限制

- 未使用真实 USER 浏览器会话完成加购、创建订单、支付成功、取消成功；未创建临时账号或伪造真实登录成功。
- 购物车空态、订单空态和 loading 分支已在页面实现，但本轮隔离浏览器脚本未稳定保留对应截图证据；不将未保留的证据写成通过。
- 订单列表状态筛选是当前页本地筛选，因为 API client 当前不提供状态查询参数；未修改函数签名。
- 订单列表缩略图需要逐订单补充详情调用，真实大数据量下的性能尚未做压力测试。
- 未执行移动真机、Safari、Firefox、触控和辅助技术测试。
- 未执行真实支付渠道；页面仅展示并调用正式沙箱支付状态机。

## 未修改 API/store/后端确认

- `app/frontend/packages/api-client/src/index.ts` 未修改。
- `app/frontend/packages/shared/src/index.ts` 未修改。
- `app/frontend/apps/web/src/stores/auth.ts`、`cart.ts` 未修改。
- router guard 未修改。
- `app/backend` 业务代码未修改。
- 未新增依赖或锁文件。

## 返修记录

### 订单状态筛选说明

`OrderListView.vue` 的状态筛选区域新增用户可见说明：

> 当前筛选仅作用于本页已加载订单。

说明使用轻量 `.filter-note` 类，颜色和间距使用现有 `--jiyu-*` token。当前页筛选行为、分页和订单详情入口保持不变；API client 和后端未修改，未把本页筛选描述成跨页全局筛选。

### CheckoutView 死 CSS 清理

删除 `CheckoutView.vue` 中模板无引用的：

```css
.action-panel h2
```

保留三段式结算布局、表单、商品快照、支付说明、提交按钮和响应式样式。复搜 `action-panel` 后，CheckoutView 已无该选择器。

### 复验命令与结果

在 `app/frontend` 执行：

| 命令 | 结果 |
|---|---|
| `pnpm --filter @jiyu/web typecheck` | 通过 |
| `pnpm --filter @jiyu/web build` | 通过 |
| `pnpm --filter @jiyu/admin typecheck` | 通过（可选复跑） |
| `pnpm --filter @jiyu/admin build` | 通过（可选复跑） |

浏览器复验：

- `/orders`：筛选说明可见，状态筛选、分页和详情入口不回归。
- `/checkout?productId=2&skuId=3&qty=2`：三段式布局、表单和支付说明不回归。
- `1400`、`1024`、`390px`：无横向滚动。
