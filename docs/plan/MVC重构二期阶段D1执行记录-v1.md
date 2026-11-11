# MVC 重构二期阶段 D1 执行记录 v1

> 日期：2026-11-11。范围：V26 数据库约束和索引硬化。C1 审核记录中的 133/0/0/0 为上一阶段基线；本轮结论交 Claude 审核。

## 变更范围

- `app/backend/src/main/resources/db/migration/V26__harden_constraints_and_indexes.sql`：新增 7 条 CHECK、4 个索引，建完新索引后删除 3 个旧索引。
- `app/backend/src/test/java/com/jiyu/database/SchemaHardeningIntegrationTest.java`：新增 6 个 PostgreSQL 集成测试，复用现有测试基类和依赖。
- `docs/plan/MVC重构二期阶段D1执行记录-v1.md`：本记录。

V1–V25、业务 Java、HTTP/DTO、既有测试断言和先前阶段的工作区改动均保留。未加外键，未改列、默认值或历史数据，未进入媒体引用表。

## CHECK 与 NOT VALID 取舍

| 约束 | 规则 |
| --- | --- |
| `ck_product_status` | `ON_SALE`、`OFF_SHELF` |
| `ck_product_sku_status` | `ENABLED`、`DISABLED` |
| `ck_product_category_status` | `ENABLED`、`DISABLED` |
| `ck_orders_status` | `PENDING_PAYMENT`、`PAID`、`CANCELLED`、`SHIPPED`、`COMPLETED` |
| `ck_cart_item_quantity` | `quantity > 0` |
| `ck_content_like_target_type` | `POST`、`ARTICLE` |
| `ck_favorite_target_type` | `POST`、`ARTICLE`、`PRODUCT` |

`NOT VALID` 跳过对历史行的扫描，历史违规数据不会阻塞迁移；数据库仍会拒绝新增或更新后违反规则的行。因此，原有违规行可能在后续更新时失败。V26 不证明历史数据合规；如需验证，应另行盘点并修正历史数据，再执行 `VALIDATE CONSTRAINT`。

## 索引前后对比

| 表 | V25 相关索引 | V26 结果 |
| --- | --- | --- |
| `orders` | `idx_orders_created (created_at DESC)` | 保留以支持无状态筛选；新增 `idx_orders_status_created_id (status, created_at DESC, id DESC)` |
| `order_item` | `idx_order_item_order (order_id)` | 保留，不重复创建 |
| `favorite` | `idx_favorite_user (user_id)` | 保留；新增 `idx_favorite_user_created_id (user_id, created_at DESC, id DESC)` |
| `post` | `idx_post_created_at (created_at DESC)` | 先建 `idx_post_created_id (created_at DESC, id DESC)`，再删旧索引 |
| `media_file` | `idx_media_file_created_at (created_at)` | 先建 `idx_media_file_created_id (created_at DESC, id DESC)`，再删旧索引 |
| `ai_call_log` | V17 `idx_ai_call_log_created (created_at DESC)`；V25 `idx_ai_call_log_created_status_v25 (created_at) INCLUDE (status)` | 删除 V17 索引，保留可双向扫描的 V25 索引 |

## 验证

- 3 个写入测试分别验证非法商品状态、非法订单状态和购物车数量为零被拒绝，核对 SQLSTATE `23514` 与命中的约束名；每项另测合法插入。失败和成功样本分别在 `REQUIRES_NEW` 事务内执行并回滚。
- 另外 3 个测试查询 `pg_constraint`、`pg_indexes`、`flyway_schema_history`：确认 7 个 CHECK 都挂在预期表且尚未验证，4 个新索引列序和排序方向正确，3 个旧索引消失、关键保留索引仍在，以及最新成功版本为 26。
- `mvn -q -f app/backend/pom.xml clean verify`：exit 0，Surefire 未遇到权限阻塞。汇总 `app/backend/target/surefire-reports/TEST-*.xml` 共 26 份报告，**139 tests / 0 failures / 0 errors / 0 skipped**（原 133 个用例 + D1 新增 6 个；D1 报告为 `TEST-com.jiyu.database.SchemaHardeningIntegrationTest.xml`）。
- Flyway 在现有 `test` profile 的本地 `jiyu_test`（PostgreSQL 18.6）验证了 26 份迁移，并把 `public` 从 V25 升至 V26。日志提示该 Flyway 版本的已测试 PostgreSQL 上限为 17；本次迁移与回归仍成功。未对主库执行迁移，未提交或推送。

## 回滚与风险

- 如果 V26 在 PostgreSQL 的 Flyway 事务内失败，DDL 随事务回滚。成功应用后若需撤销，使用经审核的后续补偿迁移：先按旧定义重建 `idx_post_created_at`、`idx_media_file_created_at`、`idx_ai_call_log_created`，再删除 V26 新增的 4 个索引和 7 个 CHECK；保留其他索引。补偿迁移会增加 Flyway 版本，不会把版本号改回 25。若必须回到 V25 快照，应走协调后的数据库备份恢复和对应应用版本回退，不修改历史迁移或手工改写 `flyway_schema_history`。
- 常规 `CREATE INDEX`／`DROP INDEX` 和添加 CHECK 会获取锁，可能等待现有事务或阻塞读写；建议在低流量窗口部署并观察锁等待。新索引覆盖旧索引的查询前缀，但 `DROP INDEX` 后规划器可能选择不同执行计划；较宽的替代索引也可能改变读写成本。本轮只验证测试库结构与行为，未验证生产规模的耗时、锁等待或执行计划。
