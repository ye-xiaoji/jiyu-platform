# MVC 重构二期方案 v1

> 日期：2026-11-10。
> 背景：R0–R6 完成的是“DDD 目录 → MVC 目录”。第二轮处理早期为凑 DDD 分层而引入、并在运行语义上留下问题的设计。
> 参考：`E:/projectfamily/web-project/zhiguangall/zhiguang_be` 的工程写法（薄 Controller、SQL 归属条件下沉、批量查询、事务内不做远程调用）；不照搬其重中间件、空 catch、明文密钥。
> 约束：HTTP 契约与前端字段保持；已执行 Flyway 迁移不改写，结构变更走新迁移；不删除用户数据；每批独立验收。

## 1. 判定标准

只做满足以下至少一条的改动：修正错误语义、消除并发误伤、减少 N+1/全表扫描、删除确实无用的样板、把测试专用代码移出生产源集、让模块边界可被测试约束。纯命名偏好与“看起来更 MVC”的改动不做。

## 2. 阶段 A：正确性与性能（无迁移、无 API 变化）

| 编号 | 问题 | 处理 |
| --- | --- | --- |
| A1 | 收藏/点赞计数更新 `version = version + 1`，导致管理员用旧 version 保存时误报冲突 | 计数 SQL 不再修改 `version`/`updated_at`（计数不属于内容编辑）；销量同理不参与版本 |
| A2 | `deductStock` 要求 SKU `version` 匹配，管理员改价即导致下单失败 | 扣减改为 `stock >= quantity AND status='ENABLED'` 条件更新，仍递增 version；回补用 `LEAST(stock+qty, MAX_STOCK)` |
| A3 | 订单列表每行调用 `itemCount`，1+N 查询 | `order_item` 按订单 ID 批量 `GROUP BY` 求和回填 |
| A4 | 社区/后台内容列表每行查 `sys_user` 与逐行解析 JSON | 批量 `selectBatchIds` 回填作者（JSON 在阶段 B 处理） |
| A5 | 超时取消在单事务处理 100 单，失败全批回滚；多实例扫描无 SKIP LOCKED | 扫描使用 `FOR UPDATE SKIP LOCKED`，每单独立事务取消与回补 |
| A6 | 未使用接口成员、硬编码 99 与常量重复 | 删除无调用方法；统一 `ProductConstants.MAX_BUY_QTY` |

验收：现有 118 条测试全部保留并通过；新增覆盖“收藏后管理员仍可保存”“改价后下单成功”“超时取消逐单提交”的集成断言；`clean verify` 全绿。

## 3. 阶段 B：持久化与结构收敛（无迁移、无 API 变化）

| 编号 | 问题 | 处理 |
| --- | --- | --- |
| B1 | JSONB 在 DO 中是 `String`，5 处重复解析；写入靠 `CAST` | 统一 `JsonNode` + MyBatis-Plus `JacksonTypeHandler`（项目已有先例），删除重复解析 |
| B2 | `InMemory*Store` 仅为 test profile 使用却放在 `src/main` | 移入 `src/test`，由测试配置装配 |
| B3 | `AiService` 683 行、`CommunityService` 426 行混合多个业务概念 | 按实际概念拆分（会话/对话/检索；动态/文章/评论），不改接口 |
| B4 | 8 个 Controller 重复解析当前用户；18 处手工分页转换 | 统一 `CurrentUser` 参数解析与分页转换工具 |

## 4. 阶段 C：跨模块与数据（需新迁移，逐项评审）

| 编号 | 问题 | 处理 |
| --- | --- | --- |
| C1 | 订单/购物车/意向/互动直接注入他模块 Mapper，事务与锁耦合 | 各模块暴露最小写服务（库存扣减/回补、购物车消费、内容计数），架构测试禁止跨模块 Mapper |
| C2 | AI 模型调用在数据库事务内，连接被长时间占用 | 用户消息提交 → 事务外调模型 → 新事务落助手消息与日志 |
| C3 | 媒体引用靠正则扫 `images::text`，管理端列表全量加载后内存分页 | 建 `media_reference` 关系表；管理端分页下推 SQL |
| C4 | 计数列无对账；部分枚举列缺 CHECK；索引前缀重复 | 新迁移补约束与索引；提供管理员重算计数的任务 |

C 阶段每项单独评估，不做“推翻重来式”重写；数据库只做可回退的增量迁移。

## 5. 分批与审核

- 每批由 Codex 实现并自测，Claude 独立执行 `clean verify`、核对行为等价与契约，再放行下一批。
- 任一批出现接口变化、数据迁移或锁语义调整，先停下说明，不夹带完成。
- 不自动提交/推送；提交需所有者另行授权。
