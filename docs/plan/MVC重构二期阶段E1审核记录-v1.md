# MVC 重构二期阶段 E1 审核记录 v1（媒体引用关系表）

> 日期：2026-11-11。基线 HEAD `06f7d58`；阶段 A/B1/B2/B3/C1/D1 已通过并提交。仅审 E1。

## 1. 独立验证

- 审核方执行 `mvn -q -f app/backend/pom.xml clean verify`：**exit 0，27 份报告，145 tests、0 failures、0 errors、0 skipped**（09:43:18–09:43:53）。
- Flyway 在 `jiyu_test` 应用 V27，schema version 为 **27**；未改历史迁移。
- `git diff --check` 通过；未提交或推送。

## 2. 迁移与语义核验

| 项 | 结果 |
| --- | --- |
| 表结构 | `media_reference(media_id,target_type,target_id)`，唯一键防重，类型 CHECK；媒体与目标索引各一条 |
| 历史回填 | 与旧正则谓词一致：post images/video、article cover/content、user avatar；含软删媒体与隐藏内容 |
| 数字边界 | 回填使用 `([^0-9]|$)`；Java 提取使用 `(?![0-9])` 并拒绝前导零/超长数字，`8006` 不会误匹配 `80060` |
| 写入维护 | 动态创建/修改 sync POST、删除 clear；文章创建/修改 sync ARTICLE、删除 clear；头像修改 sync USER；事务内替换 |
| 读取/GC | 管理端 references、referenceCount、orphan 过滤、`softDeleteIfOrphan`、GC 候选全部改走关系表；宽限期与逐条删除顺序不变 |
| 一致性 | 管理端 `orphan` 由 `referenceCount == 0` 得出，与 SQL 过滤同源 |

测试覆盖：API 创建/编辑后引用替换、隐藏内容仍算引用、删除后清引用、GC 不删被引用媒体、数字边界、引用提取去重与精确 URL 语义；原 139 条断言保留。

## 3. 结论

**E1 通过。** 引用保护从“全表正则扫描”变为可索引的关系表查询，写入侧与删除侧均已覆盖。

## 4. 风险与边界

- 直接通过 SQL 修改 `post/article/sys_user`（绕过 Service）不会维护关系表；当前应用内写路径均已覆盖，外部脚本需遵守同一约定。
- 关系表无外键；若未来出现绕过 `clear` 的物理删除，可能留下悬挂引用（管理端会显示引用数但列表无对应行，且阻止 GC）。当前删除路径均调用 `clear`。
- V27 回填为一次性 `CROSS JOIN` 扫描，生产数据量大时需评估迁移耗时与锁影响；未在 `jiyu` 主库执行。
- 未运行浏览器、真实 Redis 或生产规模性能验证。
- 后端启动时 Flyway 将把 V27 应用到 `jiyu` 主库；`docs/kb/schema-v25-字段与索引说明.md` 仍为历史快照。
- 本批与 B4 一并提交为 `8cd410a`（仅代码，文档后补）；二期最终验证为 160 条，见 `MVC重构二期最终总结-v1.md`。
