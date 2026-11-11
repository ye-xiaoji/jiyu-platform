# DDD 转 MVC 最终迁移总结与待验清单 v1

> 这是 R0–R6 的事实汇总和后续待验清单。R0–R6 之后的语义优化见 [`MVC重构二期最终总结-v1.md`](MVC重构二期最终总结-v1.md)（当前 160 条测试、V26/V27）。
> 最新结论见 §7 及 R6 审核记录 §6：MVC代码迁移与自动化终审通过，全站/真实环境运行验收仍待补。此前失败与权限阻塞保留为历史执行事实；历史评审、飞书导入包和用户资产不在本文覆盖范围内。

## 1. 迁移范围汇总

| 轮次 | 已实施范围 | 既有审核证据 |
| --- | --- | --- |
| R0 | 基线归属、迁移映射、测试盘点和契约样本修订 | `DDD转MVC-R0基线与迁移映射-v1-review.md` |
| R1 | 公共 Redis 门面目录与配置类型归位 | R1 审核：审核方 clean verify 113/0/0/0 |
| R2 | product 商品模块试点，调用方、测试、XML FQCN 同步 | R2 审核：审核方 clean verify 113/0/0/0；商品手动通过仅限 R2 |
| R3 | cart、order、intent | R3 审核：审核方 clean verify 113/0/0/0 |
| R4 | community、interaction、media | R4 审核：审核方 clean verify 113/0/0/0 |
| R5 | auth、user、admin | R5 审核：审核方 clean verify 113/0/0/0 |
| R6 | AI 剩余包、全模块 package-info、架构约束测试、当前文档和架构图源 | 见 R6 执行记录；本地测试受 Surefire 权限阻塞，待 Claude 终审复跑 |

所有轮次均以“包路径/引用/XML 更新，行为与 SQL/DTO/数据库/Redis/权限规则保持”为红线。R6 特别保留 AI 流式协议、上游取消、配额、正文隔离、模型能力和配置行为。

## 2. 当前代码与文档入口

- 后端模块：`app/backend/src/main/java/com/jiyu/<module>`，模块根均有 `package-info.java`。
- 架构门禁：`app/backend/src/test/java/com/jiyu/architecture/MvcArchitectureTest.java`。
- 当前规范：`docs/rules/正式工程骨架-v1.md`、`docs/rules/代码质量规范-v1.md`。
- 当前知识库与图源：`docs/kb/02-架构与领域模型.md`、`docs/kb/roadmap-architecture.mmd`。
- 执行记录：R0、R1、R2、R3、R4、R5、R6 各自 `docs/plan/DDD转MVC-*执行记录-v1.md`；审核记录保持原文件。

## 3. 证据分层

### 已完成的代码/静态工作

- R6 24 个 AI 主类完成当前 MVC 目录映射；旧/新类体等价检查 `PASS mismatches=0`。
- 当前 AI XML namespace/resultType 与测试引用已同步；旧业务层 FQCN/目录扫描无匹配，`common.web` 作为允许项保留。
- 12 个模块级 package-info 已存在；架构测试源码覆盖 package/目录、旧层、依赖方向、XML project type、FQCN/静态 import 和源文本边界。
- 当前入口 README、工程骨架、架构知识库和架构图源已同步；未改历史评审/导入包/外部资料。

### 已执行但受环境影响的自动化

- 编译：`mvn -q -DskipTests compile`、`mvn -q -DskipTests test-compile` 均 exit 0。
- AI 定向 + 架构测试：因本机 Surefire tracking file `Access denied` 未执行。
- `mvn -q clean verify`：因同一权限错误未完成。
- 前端 `pnpm.cmd typecheck`、`pnpm.cmd build`：因没有 `node_modules` 且 pnpm 工作区临时文件遇到 `EPERM`，均 exit 1；未安装依赖。
- R0–R5 审核方正常环境的 113 tests / 0 failures / 0 errors / 0 skipped 作为历史轮次证据保留，不冒称为 R6 新测试结果。

## 4. Claude 复审待验清单

1. 在正常仓库权限环境复跑 `mvn -q -Dtest=AiIntegrationTest,AiConfigurationGuardTest,MvcArchitectureTest test`，确认 AI 断言、流式/取消/配额/正文隔离和架构门禁。
2. 复跑 `mvn -q clean verify`，核对原 113 条测试断言仍在且无回归；结果由审核方记录。
3. 在已有依赖环境执行 `pnpm typecheck`、`pnpm build`，不安装新依赖。
4. 按 R5 §5 和行动指南做 HTTP/JSON/SSE/权限/错误码/DTO/SQL/XML 契约比对；本记录静态 AI 契约盘点不替代请求实测。
5. 如环境可用，再分别验证全站浏览器关键链路、真实 Redis、AI 流式连接取消/配额竞争、媒体文件 Range/引用保护/GC；缺环境逐项保留“待验”，不自行创建账号、改密码、启容器、装浏览器或调用真实模型。
6. 复核工作区中用户资产、`http-client.env.json`、`tmp/` 和无关设计资产仍未被本轮纳入，且无 commit/push。

## 5. 交付边界

当前交付包含 R6 代码迁移、静态约束和记录文件；不包含 R6 评审结论，不宣布全站验收，不进入 R7。后续是否收口由 Claude 独立审核决定。

## 6. R6 终审返修来源更新

依据 `docs/plan/DDD转MVC-R6执行记录-v1-review.md`：AI 24 类和全部 10 份 Mapper XML 等价核验通过；Claude 正常环境 `pnpm -C app/frontend typecheck` 与 `pnpm -C app/frontend build` 均 exit 0。Claude 正常环境 `mvn -q -f app/backend/pom.xml clean verify` 实际为 116 tests、1 failure、0 errors、0 skipped，唯一失败是原架构测试对 `common.web` 的误拦截；原 113 条业务用例通过。该结果不是全绿，也不是 R6 通过结论。

本次 F1/F2 返修仅改 `MvcArchitectureTest`：允许 `common.web`，继续禁止业务 web/controller 与 Controller→Mapper；XML 类型以不初始化的完整类加载解析，支持顶层、source-style dotted nested、`$` nested，拒绝不存在 nested，并加入最小正反例。Codex 环境 `test-compile` exit 0；定向测试仍受 Surefire tracking file `Access denied` 阻塞，保留真实记录，待 Claude 复跑。

当时返修交付后等待 Claude 复核；当前结论见 §7。全站浏览器、真实 Redis、连接取消持久化和生产媒体环境继续按审核记录逐项待验。不修改历史评审、不进入 R7。

## 7. 2026-11-02 最终审核结果

审核方已复核 F1/F2 修复并独立执行最终验证，详见 `DDD转MVC-R6执行记录-v1-review.md` §6：

- 后端 `clean verify`：**118 tests，0 failures、0 errors、0 skipped**（原113业务用例 + 5条架构测试），23份报告。
- 前端 `typecheck`、`build`：均 exit 0；未安装依赖或改前端业务。
- 全量源码核对：175个原主代码类型、26个原测试Java文件的主体/断言保持等价；10份XML只做FQCN替换，SQL与映射不变。
- 架构门禁修复后实际执行通过，`common.web`允许项与嵌套类型解析的正反例均通过。
- **代码迁移与自动化终审通过，停止新增实现轮次。** 这不是全站浏览器或生产环境验收完成。

真实Redis、真实连接取消持久化、最终全站浏览器与生产式媒体环境验证仍按待验清单保留。Git HEAD仍为a641be6，迁移成果与审核文档尚未提交；未推送、未合并。下一步由用户决定运行验收协助和选择性提交授权，不自动操作共享服务或创建账号。