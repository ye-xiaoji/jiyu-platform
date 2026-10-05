# 正式前端迁移批次 D v1 Review

## 一、结论

**通过。** 用户端购物车、结算、订单列表与订单详情完成正式视觉迁移，服务端金额、库存、订单状态机、沙箱支付、取消和权限边界保持不回退。

## 二、完整文件清单与推荐阅读顺序

1. `app/frontend/apps/web/src/views/cart/CartView.vue`：检查服务端购物车、选择预览、数量、删除、结算条件和状态。
2. `app/frontend/apps/web/src/views/checkout/CheckoutView.vue`：检查购物车结算、直接购买、表单校验、幂等提交和沙箱支付说明。
3. `app/frontend/apps/web/src/views/order/OrderListView.vue`：检查当前页状态筛选说明、分页、详情快照和订单动作。
4. `app/frontend/apps/web/src/views/order/OrderDetailView.vue`：检查时间线、商品快照、履约、金额、支付与取消。
5. `docs/plan/正式前端迁移批次D-v1.md`：执行、返修、集成测试和浏览器证据。
6. `docs/README.md`：文档入口。

## 三、行为差异与兼容影响

- 四页视觉升级，但仍使用 `getCart`、`updateCartItem`、`removeCartItem`、`createOrder`、`getOrderList`、`getOrderDetail`、`payOrder`、`cancelOrder`。
- 服务端金额、库存、订单号、状态和支付结果仍是唯一事实源。
- 购物车未选择或不满足全量可购买条件时禁止结算。
- 直接购买保留 `productId`、`skuId`、`qty` query 和幂等键。
- 订单筛选已明确标注“当前筛选仅作用于本页已加载订单”。
- 结算页无引用 `.action-panel h2` 已删除。
- 未修改 API client、shared 类型、store、router guard、后端、依赖或其他业务页面。

## 四、独立验证

- 提交：`4423f3d feat(web): 迁移购物车结算与订单闭环视觉`
- `pnpm --filter @jiyu/web typecheck/build`：通过。
- `pnpm --filter @jiyu/admin typecheck/build`：通过。
- `CartIntegrationTest`、`OrderIntegrationTest`：通过。
- 购物车不可购买、全选/单品、数量、删除、结算入口均通过隔离 UI 验证。
- 结算三段式、字段校验、提交防重复、直接购买、提交失败均有验证证据。
- 订单筛选、分页、详情跳转、沙箱支付失败、已完成无操作和不存在状态均有验证证据。
- 四页在 1440、1024、390px 无横向溢出、破图或外部请求。
- 未登录由既有 router guard 跳转登录；当前 guard 未追加 redirect，已作为限制记录。

## 五、偏差与留白

- 未使用真实 USER 浏览器会话完成加购、创建订单、支付成功、取消成功；未创建临时账号或伪造 token。
- 购物车空态、订单空态和 loading 已实现，但部分隔离浏览器证据未稳定保留，不写成截图已验证。
- 订单列表状态筛选仅作用于当前页，UI 已明确说明；跨页服务端筛选需另立后端契约任务。
- 订单列表为补商品快照逐条调用详情接口，大数据量性能未压测。
- 未执行移动真机、Safari、Firefox、触控和辅助技术测试。
