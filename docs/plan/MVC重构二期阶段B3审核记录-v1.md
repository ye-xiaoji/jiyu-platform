# MVC 重构二期阶段 B3 审核记录 v1

> 日期：2026-11-10。基线 HEAD `331f24d`；阶段 A/B1/B2 已通过。仅审 B3（AI 同步调用事务边界）。

## 1. 独立验证

- 审核方执行 `mvn -q -f app/backend/pom.xml clean verify`：**exit 0，24 份报告，129 tests、0 failures、0 errors、0 skipped**（22:55:22–22:56:07）；`git diff --check` 通过。
- 原 126 条断言保留，新增 3 条（同步发送、首条消息、模型失败持久化）。

## 2. 核验项

| 项 | 结果 | 证据 |
| --- | --- | --- |
| 模型调用不在事务内 | 通过 | 测试替身记录 `TransactionSynchronizationManager.isActualTransactionActive()`，同步发送与 `createSession` 首条消息均断言为 `false` |
| 准备阶段提交 | 通过 | `prepareCall` 在独立 `TransactionTemplate` 中完成校验、用户消息、标题、检索与配额；校验/配额失败时不落用户消息（原语义） |
| 成功落库 | 通过 | 助手消息、会话 touch、SUCCESS 日志在第二个短事务提交；返回结构不变 |
| 失败语义 | 通过 | 模型失败：用户消息保留、助手消息不写、FAILED 日志落库、配额计一次；新增测试直接查库断言 |
| 会话保留 | 通过且有行为变化记录 | `createSession` 先提交会话再调用模型；模型失败时会话保留可重试（原实现仅在 `BizException` 时因 `noRollbackFor` 保留，未预期异常会回滚会话）。记录已注明 |
| 流式路径 | 未改 | 事件、取消、partial/incomplete、配额逻辑均未变动 |

## 3. 结论

**B3 通过。** 同步模型调用与数据库事务彻底分离，失败可追溯语义保留；行为变化是“模型失败时会话保留”，属可接受且更利于重试的改进，已记录。

## 4. 观察项

- `createSession` 末尾调用 `detail()` 仍是同类自调用，其 `@Transactional(readOnly = true)` 不会生效；功能无影响，后续若统一事务入口可一并处理。
- 真实模型调用、真实 Redis 配额与生产连接池压力未验证；本轮以测试替身和事务状态断言为准。
- 未提交或推送。
