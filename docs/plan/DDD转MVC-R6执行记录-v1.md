# DDD 转 MVC R6 执行记录 v1

> 日期：2026-11-02。执行范围：行动指南 R6 最终收口，仅处理 AI 剩余包、架构约束测试、当前文档同步和验证盘点。Git HEAD 仍为 `a641be6`；R0–R5 未提交改动、历史审核结论、用户资产均保留。本记录是执行事实，不是评审结论；R6 完成后停止，不进入 R7。

## 1. 依据、边界与不做项

- 依据：[`DDD转MVC重构行动指南-v1.md`](DDD转MVC重构行动指南-v1.md) R6，以及 [`DDD转MVC-R5执行记录-v1-review.md`](DDD转MVC-R5执行记录-v1-review.md) §5。
- AI 只做职责目录归位和引用同步。流式事件/响应协议、上游取消、取消配额、日志正文隔离、SQL、DTO 字段、模型能力和配置行为保持不变；未调用真实模型。
- `config` 保留；不改 JWT/claims、权限、安全、数据库、Redis 键、前端业务、事务或 HTTP 规则；不把跨模块 Mapper 强制改成 Service。
- 未执行账号创建、改密码、容器/共享服务启动、浏览器安装、新依赖、ACL/提权、Maven 仓库或 settings 改动；未提交、未推送、未 reset/clean 整仓。
- `http-client.env.json`、`tmp/`、现有设计资产和历史/飞书导入资料没有纳入 R6 修改清单，继续保留其原工作区状态。

## 2. AI 迁移完整映射（旧路径 → 当前路径）

以下 24 个主类按职责移动，类体做等价检查；仅包声明、import 和必要的当前目录 import 调整。旧文件在工作区表现为删除、新文件为未跟踪，是未写 Git index 的本地迁移状态。

| 旧 DDD 路径 | 当前 MVC 路径 |
| --- | --- |
| `ai/application/AdminAiService.java` | `ai/service/AdminAiService.java` |
| `ai/application/AiService.java` | `ai/service/AiService.java` |
| `ai/domain/AiCallStatus.java` | `ai/enums/AiCallStatus.java` |
| `ai/domain/AiMessageRole.java` | `ai/enums/AiMessageRole.java` |
| `ai/infrastructure/persistence/AiCallLogDO.java` | `ai/entity/AiCallLogDO.java` |
| `ai/infrastructure/persistence/AiCallLogMapper.java` | `ai/mapper/AiCallLogMapper.java` |
| `ai/infrastructure/persistence/AiErrorCountRow.java` | `ai/projection/AiErrorCountRow.java` |
| `ai/infrastructure/persistence/AiKnowledgeMapper.java` | `ai/mapper/AiKnowledgeMapper.java` |
| `ai/infrastructure/persistence/AiMessageDO.java` | `ai/entity/AiMessageDO.java` |
| `ai/infrastructure/persistence/AiMessageMapper.java` | `ai/mapper/AiMessageMapper.java` |
| `ai/infrastructure/persistence/AiSessionDO.java` | `ai/entity/AiSessionDO.java` |
| `ai/infrastructure/persistence/AiSessionMapper.java` | `ai/mapper/AiSessionMapper.java` |
| `ai/infrastructure/persistence/AiStatsRow.java` | `ai/projection/AiStatsRow.java` |
| `ai/infrastructure/persistence/AiTrendRow.java` | `ai/projection/AiTrendRow.java` |
| `ai/infrastructure/persistence/ArticleSearchRow.java` | `ai/projection/ArticleSearchRow.java` |
| `ai/infrastructure/persistence/ProductSearchRow.java` | `ai/projection/ProductSearchRow.java` |
| `ai/infrastructure/redis/AiQuotaStore.java` | `ai/store/AiQuotaStore.java` |
| `ai/infrastructure/redis/AiRedisKeys.java` | `ai/store/AiRedisKeys.java` |
| `ai/infrastructure/redis/InMemoryAiQuotaStore.java` | `ai/store/InMemoryAiQuotaStore.java` |
| `ai/infrastructure/redis/RedisAiQuotaStore.java` | `ai/store/RedisAiQuotaStore.java` |
| `ai/web/AdminAiController.java` | `ai/controller/AdminAiController.java` |
| `ai/web/AdminAiDtos.java` | `ai/dto/AdminAiDtos.java` |
| `ai/web/AiController.java` | `ai/controller/AiController.java` |
| `ai/web/AiDtos.java` | `ai/dto/AiDtos.java` |

R1 已迁入的 `ai/config/AiConfiguration.java`、`ai/config/AiProperties.java` 本轮保持不动，仅列入当前架构阅读范围。

## 3. 引用、XML、测试与 package-info 清单

### 3.1 本轮同步的引用/契约相关文件

- XML：`app/backend/src/main/resources/mapper/ai/AiCallLogMapper.xml`、`AiKnowledgeMapper.xml`、`AiMessageMapper.xml`：namespace、project resultType 和关联引用改为当前 FQCN；SQL 文本未改。
- AI 测试引用：`app/backend/src/test/java/com/jiyu/ai/AiConfigurationGuardTest.java`、`AiIntegrationTest.java`：仅同步当前包名/FQCN。
- 架构测试：`app/backend/src/test/java/com/jiyu/architecture/MvcArchitectureTest.java`。

### 3.2 全模块 package-info

`app/backend/src/main/java/com/jiyu/{admin,ai,auth,cart,common,community,intent,interaction,media,order,product,user}/package-info.java`，共 12 个。每个说明当前模块职责和 MVC 目录边界；`interaction`、`media` 的 package-info 为本轮前已缺失目录补齐，其他为当前说明更新。

### 3.3 当前文档和架构图源

- 根入口：`README.md`（当前 MVC 指针、Flyway V25）。
- 文档入口：`docs/README.md`（R6 执行记录和最终总结入口，R0–R5 审核指针保留）。
- 当前工程骨架：`docs/rules/正式工程骨架-v1.md`。
- 当前代码规范：`docs/rules/代码质量规范-v1.md` 的 MVC §4.1 已作为现行约束，本轮未改历史评审段落。
- 当前知识库架构页：`docs/kb/02-架构与领域模型.md`。
- 当前架构图源：`docs/kb/roadmap-architecture.mmd`。
- 本记录和 [`DDD转MVC最终迁移总结-v1.md`](DDD转MVC最终迁移总结-v1.md) 为 R6 新增记录；不替代历史评审、不写入飞书导入包、不对外发布。

## 4. 架构约束测试

`MvcArchitectureTest` 仅使用现有 JUnit 5/JDK，不引入依赖，覆盖指南 §6.1 的实质约束：

1. 遍历 `src/main/java`，检查 package 与相对目录一致，并拒绝业务模块的 `application/domain/infrastructure/web` 旧层包；`common.web` 作为公共能力允许保留。
2. 对完整 Java 源文本检查 Controller→Mapper、Service→Controller/web、entity/projection→Service/Controller 的 FQCN 引用，包含普通 import、静态 import 和内联全限定名。
3. 遍历 XML 的 `namespace/type/resultType/javaType` 及文本中的 project FQCN；解析当前 `src/main/java` 文件，放行 Java 基础类型和 MyBatis 等非项目别名。
4. 类级 Javadoc 明确检测边界：这是完整源文本检测，不是字节码/反射/生成代码或外部二进制依赖分析。

源码检查结果：架构测试文件已通过 `mvn -q -DskipTests test-compile`（exit 0）编译；测试执行被同一 Surefire 权限阻塞，未把源码编译等同于测试通过。

## 5. 命令与结果

### 5.1 静态/等价证据

- AI 24 对旧/新文件在去除 package/import 和迁移 FQCN 后做类体等价比较：`AI_BODY_EQUIVALENCE=PASS mismatches=0`。
- 旧业务 FQCN 扫描：`rg -n "com\\.jiyu\\.(admin|ai|auth|cart|community|intent|interaction|media|order|product|user)\\.(application|domain|infrastructure|web)\\b" app/backend/src/main app/backend/src/test app/backend/scripts` 无匹配（exit 1，按 rg 语义表示零结果）。旧目录中仅 `com/jiyu/common/web` 有 6 个公共文件，属于明确允许的 `common.web`。
- 当前 package 声明旧层扫描：无匹配（exit 1，零结果）。
- AI 合同面静态盘点：用户 Controller 仍为 `/api/ai`，管理 Controller 仍为 `/api/admin/ai`；会话、消息、stream、删除和 stats 映射及 DTO record 名称保持；3 个 AI XML namespace/resultType 改为当前 FQCN。
- `git diff --check`：exit 0；仅有 Git 的 LF→CRLF 工作区提示，无空白错误；不以其代替行为测试。

### 5.2 编译与定向测试

- `mvn -q -DskipTests compile`：exit 0（AI 迁移及 import 修正后）。
- `mvn -q -DskipTests test-compile`：exit 0；包含 `MvcArchitectureTest`。
- `mvn -q -Dtest=AiIntegrationTest,AiConfigurationGuardTest,MvcArchitectureTest test`：未执行测试，exit 1。Surefire 报错为：`FileNotFoundException: E:\apache-maven-3.9.11\mvn_repo\org\apache\maven\surefire\surefire-junit-platform\3.5.3\surefire-junit-platform-3.5.3.pom.lastUpdated (Access denied)`。
- `mvn -q clean verify`：未完成，exit 1；同一 Surefire tracking file 权限错误。未改 ACL、提权、Maven settings 或仓库。
- R5 审核方正常环境的 `clean verify 113/0/0/0` 是既有 R5 证据，不计为 R6 本地测试结果；R0–R5 的历史断言仍保留，未删除测试。

### 5.3 正式前端

- 环境：Node `v24.15.0`；`app/frontend/node_modules` 不存在；PowerShell 的 `pnpm.ps1` 受执行策略阻止。
- 使用现有 `pnpm.cmd`（未安装依赖）执行：`pnpm.cmd typecheck`、`pnpm.cmd build` 均 exit 1，报 `EPERM` 无法打开工作区 `_tmp_*.…` 文件。
- 未执行 `pnpm install`，未改变依赖或环境；前端 typecheck/build 留待具备正常依赖和文件权限的审核环境。


## 6. 推荐阅读顺序

1. 行动指南 R6 与 R5 审核 §5：范围、红线和验收口径。
2. 本记录 §2–§5：AI 映射、架构测试、文件清单和证据边界。
3. `app/backend/src/main/java/com/jiyu/ai/enums`、`entity`、`projection`：状态、持久化对象、查询返回形状。
4. `ai/mapper` 与 `src/main/resources/mapper/ai/*.xml`：SQL、namespace、resultMap/resultType。
5. `ai/store`、`ai/config`：配额键、内存/Redis 实现和配置装配。
6. `ai/service`、`ai/dto`、`ai/controller`：事务/取消/配额编排、DTO 和 HTTP/SSE 契约。
7. `MvcArchitectureTest` 与 12 个 `package-info.java`：静态架构门禁和模块边界。
8. 根 README、docs README、正式工程骨架、知识库架构页和 `roadmap-architecture.mmd`：当前入口和图源。
9. `DDD转MVC最终迁移总结-v1.md`：R0–R6 汇总与待验清单。

## 7. 已知留白与交付状态

- 本轮本地 Surefire 权限阻塞使 AI 定向测试和 clean verify 未完成；应由 Claude 在正常环境独立复跑，不能由本记录自评通过。
- 全站浏览器关键业务、真实 Redis、真实模型、连接取消 E2E 和生产文件存储/GC 等环境证据仍待验；R2 商品手动通过不扩写为全站验收。
- 代码迁移和静态盘点已形成；自动化通过状态、真实环境覆盖和最终评审结论均留给 Claude。
- 本轮结束后停止，等待 Claude 终审，不进入 R7。

## 8. F1/F2 定点返修事实（2026-11-02）

依据 `DDD转MVC-R6执行记录-v1-review.md` §3–§4，仅修改 `app/backend/src/test/java/com/jiyu/architecture/MvcArchitectureTest.java`：

- F1：依赖方向正则现在只匹配业务模块集合 `admin|ai|auth|cart|community|intent|interaction|media|order|product|user`；`common.web` 可被 Service、entity、projection 和 Controller 引用，业务 `web/controller` 及 Controller→Mapper 仍会被拦截。新增最小正反例测试，覆盖合法 common.web、非法业务 web/controller/Mapper 及 entity→Service。
- F2：XML project type 改用 `Class.forName(candidate, false, loader)` 精确加载完整类名；支持 `$` 二进制嵌套名和将 source-style dotted nested name 转为候选 `$` 名，不再以外层 `.java` 存在放行。新增真实顶层、真实 dotted nested、真实 `$` nested、不存在 nested 和别名自测。
- 保留完整源码文本、FQCN、静态 import 扫描，不删除原有断言，不使用 skip，不新增依赖；注释沿用中文规范。

返修验证：`mvn -q -DskipTests test-compile` exit 0；`mvn -q -Dtest=MvcArchitectureTest test` 仍因本地 Surefire tracking file `E:\apache-maven-3.9.11\mvn_repo\org\apache\maven\surefire\surefire-junit-platform\3.5.3\surefire-junit-platform-3.5.3.pom.lastUpdated` `Access denied` 未执行。`git diff --check` exit 0。Claude 正常环境复跑仍为必要证据，本记录不自评通过。

返修未修改业务实现、SQL、DTO、HTTP/SSE、权限、数据库、Redis、前端或原 113 条业务断言；未改 ACL/settings/仓库权限，未 commit/push/reset/clean，完成后等待 Claude 复审，不进入 R7。