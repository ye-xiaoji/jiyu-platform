# MVC 重构二期阶段 B4 审核记录 v1

> 日期：2026-11-11。基线 HEAD `06f7d58`；阶段 E1 尚未提交。仅审 B4。

## 1. 独立验证

- 审核方执行 `mvn -q -f app/backend/pom.xml clean verify`：**exit 0，29 份报告，149 tests、0 failures、0 errors、0 skipped**（10:02:40–10:03:14）。
- 原 145 条断言保留，新增 4 条单测（`CurrentUserTest`、`PageResultsTest`）。
- 生产源集 `auth/store`、`ai/store` 已不含 `InMemory*` 文件；测试源集同名包下存在四个实现，由 `TestStoreConfiguration` 显式提供 Bean，`AbstractIntegrationTest` 导入。

## 2. 核验项

| 项 | 结果 |
| --- | --- |
| 测试专用 Store | 仅测试源集存在；无 `@Component`/`@Profile`，生产 JAR 不包含；Redis 实现条件装配未变 |
| 当前用户解析 | `CurrentUser.optionalId` 处理 null/未认证/匿名；`requireId` 沿用 `AUTH_REQUIRED`；8 个控制器替换，端点鉴权注解未变 |
| 分页转换 | `PageResults.of` 只映射当前页并保留 current/size/total；13 处替换，未改过滤后重建 total 的场景 |
| 行为差异 | 原 `userId(authentication)` 在 null 时抛 NPE，新实现抛业务异常；受保护端点不会走到该分支，实际行为不变 |

## 3. 审核方修正

`TestStoreConfiguration` 注释因编码问题变成一连串问号，已由审核方修正为中文说明；仅注释变更，不影响编译与测试。

## 4. 结论

**B4 通过。** 生产源集不再打包测试替身，控制器与分页样板收敛；无接口或业务行为变化。

## 5. 风险与边界

- 未运行浏览器、真实 Redis 或生产打包产物检查；“生产 JAR 不含 InMemory”由源集位置与编译产物推断。
- `tmp/b4-before/` 是执行者留下的迁移前备份，仍被 `tmp/` 排除规则忽略，不纳入提交。
- E1 与 B4 已一并提交为 `8cd410a`（仅代码；文档后补）。二期最终验证为 160 条，见 `MVC重构二期最终总结-v1.md`。
