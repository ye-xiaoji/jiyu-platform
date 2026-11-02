# DDD 转 MVC R6 最终审核记录 v1

> 日期：2026-11-02。仅审 R6 AI迁移、架构门禁和当前文档收口；R0–R5已通过部分不重开。
> 最新状态：见 §6，F1/F2 已关闭；代码迁移与自动化终审通过（118/0/0/0，前端类型/构建通过）。全站浏览器及真实基础设施等运行验收仍待补，不宣布全站/生产验收完成。此前失败记录保留为历史。

## 1. 本次结论

**R6 暂不通过，直接交 Codex 定点返修新增 MvcArchitectureTest。** AI迁移与SQL等价核验通过；现有113条业务测试通过；新增架构门禁存在1项实际导致构建失败和1项解析准确性缺陷。不能把最终交付宣布为全绿。

## 2. 独立证据

- 24个AI迁移类，应用全批FQCN映射并去除package/import后，主体与基线一致。
- 全部10份Mapper XML应用FQCN映射后与基线全文一致，不仅AI三份；SQL/参数/列序/结果映射未改。
- POM、Flyway、前端源码无本轮差异；没有引新框架、模型或数据库变化。
- `mvn -q -f app/backend/pom.xml clean verify` **exit 1**；23份报告，**116 tests、1 failure、0 errors、0 skipped**，报告时间00:14:04–00:15:00。
- 失败仅在 MvcArchitectureTest.controllersServicesAndPersistenceHaveOneWayDependencies:78；该测试三个方法中另外两个通过。原有113业务测试通过，不将其说成全116测试通过。
- `pnpm -C app/frontend typecheck` **exit 0**；`pnpm -C app/frontend build` **exit 0**。使用当前现有依赖，没有安装包或改依赖配置。Codex自身EPERM结果保持原事实，不将两者混为一个执行环境。
- `git diff --check` exit 0。
- 本地日志 `/tmp/jiyu-r6-review-clean-verify-20261102.log`、`/tmp/jiyu-r6-review-typecheck-20261102.log`、`/tmp/jiyu-r6-review-build-20261102.log`；不要原样提交或外发。

## 3. 必须返修的两项

### F1：common.web 被错误禁止，导致完整构建失败（P1）

定位：`app/backend/src/test/java/com/jiyu/architecture/MvcArchitectureTest.java:70`。

Service检查用任意模块匹配 .web，误把公共PageQuery/PageResult等视为旧业务web，实际误报11个合法Service。指南明确允许common.web，不能为了测试绿灯把公共类型迁走或改业务代码。

**修复：** 旧web仅针对BUSINESS_MODULES，业务controller依赖继续禁止；同类的entity/projection规则也审视同一允许边界。增加最小正反例验证：common.web允许、业务web/controller禁止、Controller→Mapper禁止，并保留完整FQCN和静态import检测。不删断言、不skip、不放空正则。

### F2：XML完整类型并未真正解析（P2）

定位：同文件107–121行，尤其117行。

当前解析不断截断类型名，只要外层.java存在便返回true。`com.jiyu.ai.dto.AiDtos.DoesNotExist` 会被错误放行，合法二进制嵌套名 `com.jiyu.ai.dto.AiDtos$StatusView` 又可能被错误拒绝。无法兑现“完整类型可解析”。

**修复：** 精确解析完整类/嵌套类型，可采用不执行静态初始化的类加载，并对当前XML中使用的源式嵌套名称作明确转换；不引新依赖。加入真实存在的顶层/嵌套类型、伪造不存在的嵌套类型、合法 `$` 嵌套名以及框架别名的正反例。不能用“外层源文件存在”代替完整类型验证。

## 4. 窄范围返修任务

- 仅修改上述架构门禁和必要自测，执行记录末尾追加返修事实；最终总结同步实际结果来源。业务实现/SQL/DTO均无需修改。
- 本轮未发现需扩大修复的AI语义缺陷，不借返修优化流式链路或补真实模型能力。
- Codex若仍不能执行Surefire，诚实记录，由Claude正常环境复跑；不改ACL、仓库settings、全仓格式、不commit/push、不reset/clean用户资产。
- 完成后停止，同一会话交Claude复审；不自称评审通过、不自建R7。

## 5. 最终运行待验边界

全站最终浏览器、真实Redis、真实连接取消持久化及生产媒体环境仍待验证。R2只有当时商品手动通过；现有集成测试与静态等价不扩写为全站浏览器或生产行为实证。

## 6. F1/F2 复审与自动化终审（2026-11-02）

### 6.1 返修实际完成及复审结论

上次后台任务被会话结束标记为 stopped，但本地最后消息与已落盘代码显示返修已完成；审核先检查结果，再复验，没有重复启动实现。

- **F1 关闭：** common.web 不再被误拦截，业务 web/controller 和 Controller→Mapper 等依赖禁止保留；增加允许与拒绝的正反例，没有跳过原架构断言。
- **F2 关闭：** 使用 `Class.forName(candidate, false, loader)` 完整解析顶层和嵌套类型，不触发静态初始化；点式和 `$` 嵌套名支持，伪造不存在嵌套类型被拒绝；相应正反例通过。
- 新增架构测试现为5个测试方法，全部通过。源文本检测的能力边界仍按其Javadoc说明，不声称等价于完整字节码架构分析。
- 没有通过迁走公共HTTP类型、修改业务代码、删断言或skip来换绿灯。

### 6.2 全量基线等价核验

以 a641be6 为业务基线，通过文件名唯一映射与当前package建立完整旧→新FQCN表，排除package/import并归一化完整类名：

- **175个原主代码类型全部找到且主体一致**，无缺失/重复。这里不计 package-info；当前新增/更新的12个模块package-info属于架构说明，不作为业务主体变化。
- **26个原测试Java源文件全部找到且主体/断言一致**。这包括测试辅助类，不能将26误称为26个测试套件。
- **10份Mapper XML全文一致**（仅FQCN替换），SQL、参数、映射、排序没有语义改写。
- POM、Flyway、application.yml/application-dev.yml、前端相对基线无差异。
- 旧业务层包引用检查无残留；common.web明确保留。

这证明本轮包迁移的源码/SQL/既有测试等价，不冒充所有外部系统行为均已实测。

### 6.3 返修后审核方独立最终验证

| 命令 | 结果 |
| --- | --- |
| `mvn -q -f app/backend/pom.xml clean verify` | exit 0；23份报告，118 tests，0 failures、0 errors、0 skipped |
| `pnpm -C app/frontend typecheck` | exit 0 |
| `pnpm -C app/frontend build` | exit 0 |
| `git diff --check` | exit 0 |

后端最终报告时间：2026-11-02 08:29:53–08:30:34。118 = 原113条业务测试 + 5条架构测试，没有削弱原断言。

最终日志：`/tmp/jiyu-r6-final-clean-verify-20261102.log`、`/tmp/jiyu-r6-final-typecheck-20261102.log`、`/tmp/jiyu-r6-final-build-20261102.log`。没有安装依赖、改ACL、提权或修改Maven仓库。Codex自身权限阻塞记录仍是其环境事实，不回写为其执行成功。

### 6.4 最终交付结论与未完成事项

**R0–R6 的 MVC 代码迁移与自动化终审通过；不再安排额外重构轮次。** Codex停止实现，由用户决定后续提交/运行验收安排。

以下保留运行验收，不能用本次通过自动关闭：

1. 最终全站浏览器关键链路（登录、购物车下单、后台、社区/媒体、AI测试替身界面）；R2手动结果只适用当时商品冒烟。
2. 隔离真实Redis下的装配、键名/TTL/Lua、吊销与配额行为。
3. 真实连接断开触发上游取消、partial/incomplete/日志持久化的端到端实证。
4. 生产式媒体存储/GC和并发引用竞态的环境级验证；现有15个媒体集成用例通过，但不等于生产压力验证。

上述需环境或用户协助，尚未授权安装浏览器/容器、创建账号、改密码、写共享服务或付费模型调用。最终全站/生产验收保持未完成，不宣称无风险上线。

### 6.5 Git 与后续操作

- 分支仍为 refactor/ddd-to-mvc，HEAD a641be6；后续所有迁移/测试/当前文档改动仍在工作区，暂存区为空。
- 本次未commit/push，未合并main，未修改基线历史；未跟踪配置、tmp及无关资产保留，不纳入成果提交。
- 本审核记录与总结/索引的最终状态同步是文档工作，不重新触发实现轮次或构建循环。
- 如需提交成果，应先由用户明确授权范围与提交方式，再选择性加入全部移动后的新文件和旧路径删除，不使用git add .混入资产。基线归档的先前授权不扩展为最终成果提交授权。
