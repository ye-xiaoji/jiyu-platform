# MVC 重构二期最终总结 v1

> 日期：2026-11-11。范围：目录重构（R0–R6）之后的**语义优化**，不是再次搬目录。
> 当前分支 `refactor/ddd-to-mvc`，HEAD `c4d821c`；工作区仅剩未提交文档，代码已提交、未推送。

## 1. 已完成批次与提交

| 提交 | 批次 | 核心内容 |
| --- | --- | --- |
| `06f7d58` | A / B1 / B2 / B3 / C1 / D1 | 计数与乐观锁解耦、库存扣减、批量查询、JSONB、社区拆分、AI 事务、媒体分页、V26 |
| `8cd410a` | E1 / B4 | media_reference 关系表、测试 Store 归位、样板收敛 |
| `c4d821c` | B5a / B5b | 商品/购物车/互动跨模块 Mapper 收敛、计数空值保护、架构边界测试 |
| `b1f272e` | B6 | 认证与后台用户回归模块服务，后台分页独立 Mapper |

各批审核记录：`MVC重构二期阶段{A,B1,B2,B3,B4,B5,B6,C1,D1,E1}审核记录-v1.md`；执行记录由 Codex 产出，历史结论保留。

## 2. 关键改动

1. **并发正确性**：点赞/收藏/销量不再推进内容 `version`；SKU 扣库存只依赖库存与状态条件，回补按上限截断。
2. **查询效率**：订单列表批量汇总明细数量；社区/后台列表批量加载作者；媒体管理分页与孤儿判定下推 SQL。
3. **持久化类型**：JSONB 字段统一 `JsonNode + JacksonTypeHandler`，删除多处手工解析。
4. **事务边界**：AI 同步模型调用移出数据库事务；超时取消逐单事务并隔离单笔失败；AI 失败会话保留可重试。
5. **结构**：社区服务按动态/文章/评论拆分；order/cart/intent/interaction 通过模块服务访问商品、购物车与计数；auth/admin 通过用户服务与后台专属查询 Mapper 访问用户数据，不再跨模块注入 Mapper。
6. **数据完整性**：V26 补枚举/数量 CHECK（`NOT VALID`）与索引整理；V27 新增 `media_reference` 并回填，引用保护从正则全表扫描改为可索引查询。
7. **测试/架构约束**：内存 Store 移入测试源集；新增媒体引用、分页、约束、边界服务与架构规则测试。

## 3. 验证状态

- 审核方独立执行 `mvn -q -f app/backend/pom.xml clean verify`：**162 tests、0 failures、0 errors、0 skipped**。
- Flyway 在 `jiyu_test` 应用至 **V27**；`git diff --check` 通过。
- 前端本轮无业务改动；此前 R6 的 `typecheck`/`build` 通过，未在二期后重跑。

## 4. 未验证与运行注意事项

- 真实 Redis、浏览器全站验收、真实模型/连接取消、生产规模性能与 V27 回填耗时均未验证。
- 启动 dev 后端时 Flyway 会把 V26/V27 应用到 `jiyu` 主库；`NOT VALID` 约束不校验历史行。
- `docs/kb/schema-v25-字段与索引说明.md` 仍为 V25 快照，尚未纳入 V26/V27。
- 刻意保留的耦合见 B6 审核记录第 4 节：`MeService` 聚合读、商品收藏态读取、用户枚举反向引用。

## 5. 后续可选项

1. 媒体引用表的悬挂引用巡检与清理任务（当前由写入侧维护，无外键兜底）。
2. `MeService` 聚合读模型拆分。
3. 商品列表/详情收藏态改为单次查询，消除 `ProductQueryService → InteractionService` 依赖。
4. `UserDO` 的技术方向字段与 community 枚举解耦。
5. `schema` 知识库从 V25 更新到 V27。
