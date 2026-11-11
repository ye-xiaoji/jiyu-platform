# MVC 重构二期阶段 C1 审核记录 v1（媒体分页）

> 日期：2026-11-10。基线 HEAD `331f24d`；阶段 A/B1/B2/B3 已通过。
> 说明：本批在方案中对应“阶段 C3 的媒体分页部分”，执行时使用了批次标签 C1；执行记录文件名为 `MVC重构二期阶段C1执行记录-v1.md`，以本文审核结论为准。

## 1. 独立验证

- 审核方执行 `mvn -q -f app/backend/pom.xml clean verify`：**exit 0，25 份报告，133 tests、0 failures、0 errors、0 skipped**（23:08:33–23:09:16）；`git diff --check` 通过。
- 原 129 条断言保留，新增 4 条媒体分页/过滤/排序用例。

## 2. 核验项

| 项 | 结果 | 证据 |
| --- | --- | --- |
| 分页下推 | 通过 | `listAdmin` 先 `countAdmin` 再 `selectAdminPage(offset, limit)`；仅对本页做引用与作者批量查询 |
| orphan 过滤 | 通过 | SQL 用 `EXISTS`/`NOT EXISTS` 三类引用谓词；数字边界正则与 `countReferences`、`softDeleteIfOrphan` 保持一致 |
| 排序 | 通过 | 默认 `created_at DESC, id DESC`；`created_asc` 为升序；未知 sort 走默认 |
| 计数一致 | 通过 | 列表 `total` 与 `orphanCount` 均使用同一 `countAdmin` 谓词 |
| GC 候选 | 通过 | `selectOrphansBefore(cutoff)` 只返回宽限期前孤儿；`cleanupOrphans` 仍逐条 `softDeleteIfOrphan` + 独立事务 + 文件删除 |
| 测试 | 通过 | 覆盖 type/orphan/sort/page/size 矩阵、空页、`/api/media/8006` 与 `/api/media/80060` 边界 |

## 3. 行为变化（已记录，需知晓）

`orphanCount()` 原先复用 `orphanMedia()`，只统计**超过宽限期**的孤儿；现在统计**全部活跃孤儿**，与列表 `orphan=true` 的 total 一致。GC 仍只清理超过宽限期的孤儿。因此管理端“孤儿数量”与“本次可清理数量”可能不同。

这是为消除“列表已分页、计数却来自另一套逻辑”而做的一致性取舍；若产品语义要求计数必须等于本次可清理数，应改回按 cutoff 计数，需要另行确认。

## 4. 风险与观察

- 引用判定仍是 `images::text ~ regex` 与 `content ~ regex`，无法走索引；分页已下推，但引用谓词本身仍有扫描成本。彻底解决需要 `media_reference` 关系表（方案 C3 的剩余部分），本轮未做。
- `selectActive()` 现在只被测试使用；保留为测试辅助，后续可移除或改为测试私有查询。
- 未运行浏览器、真实 Redis 或生产规模性能验证；未提交或推送。

## 5. 结论

**C1（媒体分页）通过。** HTTP/DTO、数据库结构、GC 事务与文件删除顺序未改变。
