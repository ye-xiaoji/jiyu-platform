# MVC 重构二期阶段 A 审核记录 v1

> 日期：2026-11-10。基线 HEAD `331f24d`；仅审 A1–A6，不重开 R0–R6。执行记录见 `MVC重构二期阶段A执行记录-v1.md`。

## 1. 独立验证结果

- 改动范围：20 个既有文件修改、2 个新增主代码/测试类型、1 份执行记录；未改 HTTP/DTO、POM、Flyway、应用配置、前端。
- 审核方独立执行 `mvn -q -f app/backend/pom.xml clean verify`：**exit 0，23 份报告，124 tests、0 failures、0 errors、0 skipped**；报告时间 2026-11-10 22:06:47–22:07:33。
- 原 118 条断言保留，新增 6 条（订单 4、商品 1、互动 1）。

## 2. 逐项核验

| 项 | 结果 | 证据 |
| --- | --- | --- |
| A1 计数不污染乐观锁 | 通过 | Product/Post/Article 的点赞、收藏计数 SQL 已去掉 `version` 递增；销量保留 `updated_at`、不再递增 version |
| A2 扣库存不依赖 SKU 版本 | 通过 | `deductStock` 改为 `stock >= ? AND status='ENABLED'`，仍递增 version；回补 `LEAST(stock+qty, MAX_STOCK)`；0 行回读区分不足与可重试冲突 |
| A3 订单列表 N+1 | 通过 | 新增 `OrderItemQuantityRow` 与按订单集合 `GROUP BY` 汇总；用户/管理列表各一次查询，空页不发 SQL，详情不变 |
| A4 作者 N+1 | 通过 | 社区与后台三类列表批量 `selectBatchIds`；未知用户回退保持；详情仍单查 |
| A5 超时取消逐单事务 | 部分通过 | 已移除批量 `@Transactional`，逐单 `TransactionTemplate`；但单笔异常会中断整批，见 §3 |
| A6 无调用成员与常量 | 通过 | 五个无生产调用的验证码 Store 方法、`MediaStorage.read`、两个枚举重载已删除；`99` 改为 `MAX_BUY_QTY`；Lua 原子校验所需的 attempts 键保留 |

测试质量抽查：新增用例使用真实 HTTP/DB 断言，不是对 Mapper 的纯 mock 断言；`priceEditBetweenReadAndDeductionShouldStillAllowOrder` 在扣减前模拟管理员改价，验证下单仍成功；库存回补上限、收藏后旧 version 可保存均有直接断言。

## 3. 待返修项

### R-A1：超时取消单笔失败会中断整批（P2）

定位：`OrderService.cancelExpiredOrders`。

逐单事务已实现，但循环内未隔离异常：任一笔抛 `RuntimeException` 即终止本轮，其余过期订单等下一轮；若该单持续失败，后面订单长期得不到处理。新测试 `expiredOrdersShouldCommitIndividuallyAndRestoreEachStockOnce` 当前将“整批抛异常”固化为预期。

**要求：** 单笔 `executeWithoutResult` 外包 try/catch，`log.warn` 记录 `orderId` 与异常摘要后继续；不得记录邮箱/联系方式等 PII；更新测试为三单场景（第二单失败），断言第一、三单提交、第二单保持待支付，重试后全部取消且库存只回补一次。

已交 Codex 定点返修，未改其他内容。

## 4. 非阻塞观察

- `CommunityService` 与 `AdminContentService` 各写了一份 `authors()` 批量助手，属可后续合并的重复；本轮不为此返修。
- `VerificationCodeTestAccess` 用反射读取内存 Store 私有状态；仅测试源集使用，可接受，但属实现耦合，后续迁移 Store 到 test 源集时一并收敛。
- 新增代码存在长行与 import 排序不一致；当前项目未启用 Spotless，不作为本轮验收项。

## 5. 验证边界

- 未运行浏览器、真实 Redis、真实模型；A1–A4 的行为等价由集成测试与 SQL 语义核对支撑，不代表生产规模性能数据。
- 未提交或推送；用户资产与既有未跟踪配置保持原状。

## 6. R-A1 返修复核（2026-11-10）

- `OrderService.cancelExpiredOrders` 已对单笔 `executeWithoutResult` 做 try/catch，`log.warn` 仅记录 `orderId` 与异常类型摘要后继续，不记录原始消息/堆栈（避免联系方式入日志）。
- 测试改为三单场景：第二单回补失败时，第一、三单独立提交并回补；第二单保持 `PENDING_PAYMENT` 且库存未变；重试后三单全部取消，失败单恰好回补一次。断言未削弱，清理覆盖第三单。
- 审核方独立执行 `mvn -q -f app/backend/pom.xml clean verify`：**exit 0，124 tests、0 failures、0 errors、0 skipped**（报告时间 22:15:24–22:16:08）；`git diff --check` 通过。

## 7. 结论

**阶段 A 通过，允许进入阶段 B。** 六项改动均达到目标；真实 Redis、浏览器与规模性能仍不在本轮验证范围。阶段 B 第一项为 JSONB 字段类型收敛，需同时验证读取与写入 SQL。
