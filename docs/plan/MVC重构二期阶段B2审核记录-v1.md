# MVC 重构二期阶段 B2 审核记录 v1

> 日期：2026-11-10。基线 HEAD `331f24d`；阶段 A/B1 已通过。仅审 B2。

## 1. 独立验证

- 审核方执行 `mvn -q -f app/backend/pom.xml clean verify`：**exit 0，24 份报告，126 tests、0 failures、0 errors、0 skipped**（22:42:53–22:43:34）；`git diff --check` 通过。
- 原 124 条断言保留，新增 2 条（媒体同时间戳排序、既有用例扩展）。

## 2. 核验项

| 项 | 结果 | 证据 |
| --- | --- | --- |
| CommunityService 拆分 | 通过 | 拆为 `PostService`、`ArticleService`、`CommentService`，原类删除；方法名、参数、返回类型保持一致 |
| 事务语义 | 通过 | 列表/详情保留 `@Transactional(readOnly = true)`；创建/更新/删除/级联保持 `@Transactional`；未发现把写方法降级为只读或合并事务 |
| 调用方 | 通过 | `CommunityController` 注入三个服务；`AdminContentService` 调用对应级联方法；`MeService` 改用 `PostService`/`ArticleService`；无跨服务循环依赖 |
| 作者批量查询去重 | 通过 | 新增 `ContentAuthorResolver`，统一去重、空集合不发 SQL、未知用户回退；原两处重复 `authors()` 删除 |
| 媒体排序稳定性 | 通过 | `selectActive()` 改为 `ORDER BY created_at DESC, id DESC`；新增同 `created_at` 的两行断言倒序稳定 |

## 3. 结论

**B2 通过。** 拆分是职责归类，不是行为改变；事务注解与调用链经核对保持不变，126 条测试全绿。

## 4. 边界与观察

- 未运行浏览器、真实 Redis 或真实模型；AI 事务边界仍待下一批处理。
- `PostService`/`ArticleService` 各自保留少量同形私有方法（`count`、`isOwner`、`blankToNull`），属于拆分边界内的局部重复；可接受，后续按需提取，不为消除重复再拆一次。
- 未提交或推送。
