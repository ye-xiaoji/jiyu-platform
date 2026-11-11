# MVC 重构二期阶段 D1 审核记录 v1（数据库约束与索引）

> 日期：2026-11-11。基线 HEAD `331f24d`；阶段 A/B1/B2/B3/C1 已通过。仅审 D1。

## 1. 独立验证

- 审核方执行 `mvn -q -f app/backend/pom.xml clean verify`：**exit 0，26 份报告，139 tests、0 failures、0 errors、0 skipped**（08:42:05–08:42:39）。
- Flyway 在 `jiyu_test` 上应用 V26，schema version 为 **26**；未改动 V1–V25。
- `git diff --check` 通过。

## 2. 迁移内容核验

| 项 | 结果 |
| --- | --- |
| CHECK 约束 | 7 个：product/sku/category 状态、orders 状态、cart 数量、like/favorite 目标类型；均 `NOT VALID`，历史行不阻塞、新写入受约束 |
| 新索引 | `orders(status, created_at DESC, id DESC)`、`favorite(user_id, created_at DESC, id DESC)`、`post(created_at DESC, id DESC)`、`media_file(created_at DESC, id DESC)` |
| 旧索引 | 先建后删 `idx_post_created_at`、`idx_media_file_created_at`、`idx_ai_call_log_created`；保留仍用于无状态筛选的 `idx_orders_created` 与 `idx_order_item_order` |
| 测试质量 | 新 `SchemaHardeningIntegrationTest` 用 `REQUIRES_NEW` 隔离失败事务，直接断言 SQLState `23514` 与约束名；合法写入成功；索引/约束/Flyway 版本均查系统表验证 |

## 3. 结论

**D1 通过。** 属增量硬化：约束对新增/更新生效，索引为已完成的批量查询与稳定排序服务；不改 Java 业务与 HTTP 契约。

## 4. 风险与边界

- `NOT VALID` 不校验历史行；若后续执行 `VALIDATE CONSTRAINT`，需先确认 `jiyu` 开发库无脏数据。本轮未对 dev 主库执行迁移，启动后端时 Flyway 会自动应用 V26。
- 删除索引前已核对其被新索引覆盖；生产规模下的查询计划与锁等待未实测。
- `docs/kb/schema-v25-字段与索引说明.md` 仍是 V25 快照，未同步 V26，属于文档待办。
- 未提交或推送。
