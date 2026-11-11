# MVC 重构二期阶段 B5 审核记录 v1（跨模块边界）

> 日期：2026-11-11。基线 HEAD `8cd410a`；本批最终提交 `c4d821c`。覆盖 B5a（order/cart/intent 商品边界）、B5b（interaction 计数边界）与计数空值保护修正。

## 1. 独立验证

- B5a 后：审核方 `clean verify` **156 tests、0 failures/errors/skipped**。
- B5b 后：审核方 `clean verify` **157 tests、0/0/0**。
- 空值保护修正后：审核方 `clean verify` **160 tests、0/0/0**；报告时间 2026-11-11 12:40:16–12:41:24。
- `git diff --check` 通过；代码提交 `c4d821c`，未推送。

## 2. 核验项

| 项 | 结果 |
| --- | --- |
| 商品边界 | 新增 `ProductAvailabilityService`，暴露 SKU/商品快照、扣减/回补库存、销量与收藏计数；order/cart/intent 不再 import 外部模块 Mapper |
| 购物车边界 | 新增 `CartCheckoutService`，保留 `SELECT ... FOR UPDATE`、排序与逐行按用户+SKU 删除；未另开事务或提前释放锁 |
| 订单事务 | `OrderService.create/pay/cancel` 的事务注解、锁顺序、幂等键、订单号重试、快照字段与错误码未变 |
| 作者查询 | `ContentAuthorResolver` 改经 `UserAccountService.findById/findByIds`；去重、空集合免查询、未知用户回退保持 |
| 互动边界 | 新增 `PostCounterService`/`ArticleCounterService`；`InteractionService` 不再 import community/product Mapper；advisory lock 位置、关系写入条件、计数只在状态变化时更新均保持 |
| 空值保护 | 目标不存在时 like/favorite 计数返回 0，避免并发删除导致 NPE；新增 `MissingTargetCounterTest` |
| 架构约束 | `MvcArchitectureTest` 新增边界断言：order/cart/intent 不得引用商品/购物车 Mapper，community/interaction 不得引用 user/community/product Mapper，并含正反例 |

## 3. 结论

**B5 通过。** 订单、购物车、购买意向与互动不再直接跨模块注入 Mapper；事务、锁顺序和既有计数语义经集成与并发测试验证。

## 4. 刻意保留的耦合（后续可选）

- `MeService` 仍是个人中心聚合读模型，直接读取动态/文章/评论/商品/用户表。
- `AuthService`、`AdminUserService` 仍直接使用 `UserMapper`（涉及登录与后台分页）。
- `ProductQueryService` 仍依赖 `InteractionService` 获取当前用户收藏态；Bean 层无循环。
- `UserMapper` 仍返回 admin 分页投影并引用 community 枚举。

这些属于读模型聚合或高风险区域，当前不继续拆分；如后续要做，应单独评估事务与登录链路。
