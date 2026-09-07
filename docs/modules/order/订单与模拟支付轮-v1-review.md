# 订单与模拟支付轮 v1 Review

## 评审范围

- 后端 `com.jiyu.order`：V8 订单表与订单明细、快照、订单号唯一、幂等下单、CART/BUY_NOW 双入口、乐观锁扣减与取消回补、沙箱支付、本人隔离。
- 前端：结算页、订单列表、订单详情，以及购物车结算和商品详情立即购买入口。
- 本轮专项修正：支付与取消改为带用户归属和 `PENDING_PAYMENT` 条件的原子状态迁移。

## 关键实现核对

### 条件状态迁移

`OrderMapper` 提供两条原子更新：

```sql
UPDATE orders
SET status = 'PAID', paid_at = ?, version = version + 1
WHERE id = ? AND user_id = ? AND status = 'PENDING_PAYMENT'
```

```sql
UPDATE orders
SET status = 'CANCELLED', version = version + 1
WHERE id = ? AND user_id = ? AND status = 'PENDING_PAYMENT'
```

- `affected == 1` 才继续支付完成或回补库存。
- `affected == 0` 时重读本人订单：订单不存在/不属于本人返回 `ORDER_NOT_FOUND`，已处于其他状态返回 `ORDER_STATE_INVALID`。
- 取消先完成状态迁移，再读取订单明细回补库存；事务失败会整体回滚。
- 连续取消不会重复回补；支付与取消并发时只有一个条件更新能够成功。

### 业务边界

- `/api/orders/**` 全部保持登录保护，未加入放行清单。
- 订单详情只返回下单时快照，不返回原始库存数字。
- 仅新增 Flyway V8，不修改 V1–V7；未新增依赖，未修改 `ui-prototype` 或管理端。

## 自动化验证

- `mvn -q verify`：通过。
- 后端现有测试与订单测试合计 18 项全部通过。
- 订单测试覆盖：CART/BUY_NOW、购物车消费、幂等只扣一次、库存不足、乐观锁冲突、支付成功/失败、取消回库存、PAID/CANCELLED 状态限制、快照独立、本人隔离、未登录保护。
- 连续取消专项：第一次取消成功并回补库存；第二次返回 `ORDER_STATE_INVALID`，库存值保持第一次回补后的结果。
- 前端 `pnpm typecheck`、`pnpm build`：通过。
- `git diff --check`：通过。

## 评审手动流程

1. 登录后从购物车进入结算，创建订单，核对订单号、快照和总价；执行沙箱支付成功，确认状态为“已支付”。
2. 再用立即购买创建订单，执行模拟支付失败，确认仍为“待支付”；再次支付成功或取消，确认状态与库存变化正确。
3. 使用同一 `idempotencyKey` 重复创建订单，确认返回同一订单且库存只扣减一次。
4. 对已取消订单再次取消，确认返回 `ORDER_STATE_INVALID` 且库存不重复回补。
5. 使用另一用户访问订单详情、支付或取消接口，确认返回 `ORDER_NOT_FOUND`。

## 待评审确认

- 浏览器登录态下的两单手动流程尚未由执行员完成，需要所有者/评审按上面流程确认 UI 展示与实际库存结果。
- Vite 仍有 chunk size 提示，但不影响构建通过。

## 提交信息

- 本文档与订单轮实现一并提交。
- 提交后以实际 commit id 为准；不执行推送。
