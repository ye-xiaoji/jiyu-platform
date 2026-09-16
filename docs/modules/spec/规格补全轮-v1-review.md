# 规格补全轮 v1 Review 自述

## 一、依据与交付范围

本轮依据以下已读文档执行：

- [`产品需求说明书-v1`](../../design/产品需求说明书-v1.md)：§4.4 动态、§5.6 个人资料、§7 暂不开发范围。
- [`UI设计规范-v1`](../../design/UI设计规范-v1.md)：token、第 25 行风格定位、第 59 行对比度、§9 动效原则。
- [`原型页面与跳转关系-v1`](../../design/原型页面与跳转关系-v1.md)：动态广场、个人中心的页面结构与跳转关系。
- [`代码质量规范-v1`](../../rules/代码质量规范-v1.md)：§4.4 前端样式约定、Review 清单及默认约束块。
- [`规格补全轮-v1`](规格补全轮-v1.md)：本轮唯一任务书及修订 1 的产品上下文、无障碍边界。

本轮交付三项缺口：动态 `latest/hot/recommended` 排序、HELP 动态 `OPEN/RESOLVED` 状态及作者幂等切换、个人资料技术方向词表复用与持久化。未创建 `PRODUCT.md`，未改 `prototypes/v1`，未新增依赖；数据库只新增 V22，V1–V21 未改写。

## 二、完整变更文件清单

### 迁移

- `app/backend/src/main/resources/db/migration/V22__add_post_help_status_and_user_tech_direction.sql`：新增 `post.help_status`、`sys_user.tech_direction`，含中文列注释及 HELP 状态值 CHECK；本轮唯一迁移。

### domain

- `app/backend/src/main/java/com/jiyu/community/domain/HelpStatus.java`：新增 `OPEN/RESOLVED` 枚举。

### application

- `app/backend/src/main/java/com/jiyu/community/application/CommunityService.java`：排序分页、HELP 默认/状态切换、作者校验、响应映射。
- `app/backend/src/main/java/com/jiyu/interaction/application/MeService.java`：技术方向解析、词表校验、清空与资料响应。

### infrastructure

- `app/backend/src/main/java/com/jiyu/community/infrastructure/persistence/PostDO.java`：增加 `helpStatus` 持久化字段。
- `app/backend/src/main/java/com/jiyu/community/infrastructure/persistence/PostMapper.java`：增加排序查询、HELP 状态插入/条件更新及幂等状态更新。
- `app/backend/src/main/resources/mapper/community/PostMapper.xml`：实现可见动态的三种排序 SQL 与统一互动分。
- `app/backend/src/main/java/com/jiyu/user/infrastructure/persistence/UserDO.java`：增加 `techDirection` 持久化字段。
- `app/backend/src/main/java/com/jiyu/user/infrastructure/persistence/UserMapper.java`：增加资料更新参数与 `tech_direction` 更新。

### web

- `app/backend/src/main/java/com/jiyu/community/web/CommunityController.java`：`sort` 白名单校验及 HELP 状态 PATCH 接口。
- `app/backend/src/main/java/com/jiyu/community/web/CommunityDtos.java`：HELP 状态请求、列表/详情字段。
- `app/backend/src/main/java/com/jiyu/interaction/web/MeDtos.java`：资料读写 DTO 增加技术方向。

### 测试

- `app/backend/src/test/java/com/jiyu/community/CommunityIntegrationTest.java`：三视图排序、互动分/7 天窗口/total 一致、非法 sort、HELP 默认/幂等/归属/非 HELP 拒绝与展示回归。
- `app/backend/src/test/java/com/jiyu/interaction/InteractionIntegrationTest.java`：技术方向合法回读、非法值 400、清空回归。

### shared/api-client

- `app/frontend/packages/shared/src/index.ts`：`HelpStatus`、`PostSort`、状态文案及 Post/Profile 类型字段。
- `app/frontend/packages/api-client/src/index.ts`：排序参数与 `updatePostHelpStatus` API client。

### 页面组件

- `app/frontend/apps/web/src/views/community/CommunityHomeView.vue`：排序三选一、分页、HELP 徽标与作者状态动作、焦点样式。
- `app/frontend/apps/web/src/views/community/PostDetailView.vue`：HELP 状态徽标与作者状态动作。
- `app/frontend/apps/web/src/views/me/MeView.vue`：技术方向展示、编辑选择器与清除。

### 文档

- `docs/modules/spec/规格补全轮-v1.md`：本轮任务书及评审方修订 1（用户提供，本轮按其执行）。
- `docs/modules/spec/规格补全轮-v1-review.md`：本 Review 自述。
- `docs/README.md`：登记 `modules/spec` 分区及任务书/Review 成对入口（本轮补齐 Review 条目）。

没有新增或删除其它文件；没有修改规则、设计文档、后端 V1–V21、AI/媒体接口或 `prototypes/v1`。

## 三、推荐阅读顺序

1. `app/backend/src/main/resources/db/migration/V22__add_post_help_status_and_user_tech_direction.sql`：先核对只有 V22、两列可空/长度/中文 COMMENT，以及 `help_status` 的枚举 CHECK。
2. `app/backend/src/main/java/com/jiyu/community/domain/HelpStatus.java`、`PostDO.java`、`UserDO.java`：核对枚举名与数据库值一致，非 HELP 状态由服务端保持 NULL，技术方向使用既有 `ArticleCategory`。
3. `CommunityService.java`、`MeService.java`：核对排序入口、HELP 默认 OPEN、作者归属/幂等、非法技术方向与清空语义；注意资料更新的 null=保持、空白=清空约定。
4. `PostMapper.java`、`PostMapper.xml`、`UserMapper.java`：核对可见过滤、score=`like + favorite×2 + visible comment×3`、hot 的 7 天窗口、同分时间排序，以及状态更新重复调用不改脏数据。
5. `CommunityDtos.java`、`CommunityController.java`、`MeDtos.java`：核对 `sort` 非法值 400、状态变更业务约束、列表/详情字段和资料 DTO 的兼容性。
6. `CommunityIntegrationTest.java`、`InteractionIntegrationTest.java`：先看三视图 A/B 顺序与 total 断言，再看 HELP 状态和技术方向正/负例，确认没有依赖真实用户数据。
7. `app/frontend/packages/shared/src/index.ts`、`app/frontend/packages/api-client/src/index.ts`：核对前后端枚举/字段同名、排序默认 latest、状态 PATCH 路径与请求体。
8. `CommunityHomeView.vue`、`PostDetailView.vue`、`MeView.vue`：核对筛选重置第一页、状态文字不只靠颜色、真实 button/label/aria、可见 focus、未设置技术方向不渲染占位，以及 reduced-motion 规则。

## 四、验证与验收记录

### 自动化验证

- `mvn -q clean verify`：退出码 `0`；Surefire 原始汇总为 `19` 个测试类、`89` 项，`Failures=0`、`Errors=0`、`Skipped=0`。其中 `CommunityIntegrationTest=6`、`InteractionIntegrationTest=4`。
- `mvn -q -Dtest=CommunityIntegrationTest,InteractionIntegrationTest test`：退出码 `0`；目标类分布为 `6 + 4`，失败与错误均为 `0`。
- `pnpm --filter @jiyu/web typecheck`：退出码 `0`。
- `pnpm --filter @jiyu/web build`：退出码 `0`。
- `pnpm --filter @jiyu/admin typecheck`：退出码 `0`。
- `pnpm --filter @jiyu/admin build`：退出码 `0`。
- 未新增前端或后端依赖；全量验证期间 Flyway 对 `jiyu_test` 校验并运行到 V22。

### 两库迁移

- `jiyu_test`：`mvn -q clean verify` 的 Flyway 日志显示已校验并应用 V22，当前版本为 V22。
- `jiyu`：从 `app/backend` 以 `server.port=8088` 启动一次，日志显示从 V21 执行 `22 - add post help status and user tech direction`，成功启动后当前版本为 V22；随后已停止，8088 无残留监听进程。
- 当前环境未提供 `psql` 命令，因此版本证据采用两次应用启动/测试上下文的 Flyway 日志；两库目标版本均为 V22，评审可再用 `flyway_schema_history` 采样。

### 手动验收

本轮未代替评审执行真实浏览器验收，以下项目保持待评审状态，未将接口自动化结果冒充页面证据：

1. 动态广场依次点击「推荐 / 最新 / 热门」，观察首条标题确实随构造数据顺序变化，且切换后分页回到第 1 页。
2. 发布 HELP 动态，确认列表和详情显示「待解决」；作者点击「标记已解决」，确认文字徽标变为「已解决」，刷新后仍保持；非作者不能操作。
3. 个人中心设置一个文章分类领域技术方向，保存后刷新页面，确认资料区仍显示；清除后确认该行消失。
4. 键盘 Tab/Enter/Space 操作排序与状态按钮，确认焦点可见、筛选切换后焦点不跳失；系统开启 `prefers-reduced-motion` 时不产生本轮新增的非必要动效。

## 五、差异、偏差与已知留白

- 与任务书相比，本轮未实现可选的 AI 技术方向弱上下文注入；这是可选项，AI 现有检索/引用口径未改。
- `hot` 的实现保留全部当前可见动态以保证三个视图 `total` 一致：有最近 7 天数据时将窗口内数据优先按统一 score 排序，窗口外数据排后；若窗口内无数据则按全期 score 兜底。这样不会把旧动态从分页总量中静默删掉。
- HELP 与 `type` 的一致性由服务层保证，数据库只对 `help_status` 自身枚举值做 CHECK；没有新增跨列 CHECK，避免用迁移约束覆盖既有数据路径。
- 技术方向 API 字段按现有 DTO 的 nullable 兼容口径返回 `null`，但个人中心未设置时不渲染空占位；词值只接受 `ArticleCategory` 既有领域词表。
- 本轮未做全站无障碍回溯，只覆盖新增/修改的排序、求助状态、技术方向控件，并未改变存量页面交互。
- 浏览器截图、真实数据库 `psql` 采样尚未取得，留给评审独立复核；其余自动化构建与迁移日志证据如上。

本自述到此停下，评审结论及结论段落由评审方维护。

---

# 评审结论（评审方，独立复核 commit f9c59bf）

## 一、结论

**通过。** 三处 PRD 缺口均已实现，并做了**接口层 + 浏览器层**双重验证；另建议补 1 项 P2（词表缺 ROS/ROS2）与 2 项 P3。合规项：**未创建 PRODUCT.md**（遵守《代码质量规范》第 136/148 行）。

## 二、复核环境

评审实例 8086 / `jiyu_test` / Redis DB 5；两个自建 USER（作者 + 非作者）；前端 5180（Vite 代理经去 `Origin` 转发层）；无头 Chrome + CDP。

## 三、动态排序（通过）

**接口层实测**（数据：A=旧帖高互动〔赞1/藏1/评1 → score=6，回退 8 天〕、B=新帖零互动、C=HELP 新帖）：

| 请求 | 结果 | 判定 |
| --- | --- | --- |
| 不传 `sort` | `first3=[3,2,1] total=3` | 与改动前一致（时间倒序）✓ **向后兼容** |
| `sort=latest` | `first3=[3,2,1] total=3` | ✓ |
| `sort=recommended` | **`first3=[1,3,2]`** | 高分旧帖置顶，score 公式生效 ✓ |
| `sort=hot` | `first3=[3,2,1]` | 8 天前的 A 被降权，7 天窗口生效 ✓ |
| 三者 `total` | 均为 3 | 口径一致 ✓ |
| `sort=zzz` | **HTTP 400** | 不静默回退 ✓（Spring 6.1+ 内置控制器方法校验生效，无需类级 `@Validated`） |

**浏览器实测**（严格选择器读首张卡片）：`latest` → `help status probe`；`recommended` → `A old popular`；`hot` → `help status probe`；切回 `latest` 恢复首条一致 ✓；三视图**可区分** ✓。

**无障碍基线实测**：`.sort-options` 为 `role="group"` + `aria-labelledby="动态排序"`，三个选项均为真实 `<button type="button">` 且带 `aria-pressed`（实测 `推荐:false | 最新:true | 热门:false`）✓；聚焦后 `outline-width: 3px`（焦点可见）✓。

## 四、技术求助状态（通过）

| 验证点 | 结果 |
| --- | --- |
| 发布 HELP 动态 | `helpStatus=OPEN` ✓ |
| 作者标记已解决 / 重复标记 | `RESOLVED` / 仍 `RESOLVED`（幂等）✓ |
| 非作者标记他人求助 | 被拒（HTTP 200 + 业务码 `CONTENT_NOT_FOUND`，符合项目约定）✓ |
| 给非 HELP 动态设状态 | **HTTP 400** + `只有技术求助动态可以设置求助状态` ✓ |
| **伪状态检查（DB 实测）** | `1 DEVLOG NULL / 2 DEVLOG NULL / 3 HELP RESOLVED` ✓ 非 HELP 严格 NULL |
| 浏览器：徽标 | `.help-chip` 显示**文字**"已解决"（非仅颜色）✓ |
| 浏览器：作者切换 + 持久化 | 点 `.help-action` → `已解决 → 待解决`，刷新后仍为"待解决" ✓ |

## 五、个人资料技术方向（通过）

| 验证点 | 结果 |
| --- | --- |
| 复用文章分类词表 | `ArticleCategory` 枚举，**未引入第二套领域体系** ✓ |
| 合法值写入 | `HARDWARE` → 200 且回读一致 ✓ |
| 非法值 | `NOT_A_DOMAIN` → **HTTP 400** `技术方向不在可选领域内` ✓ |
| 清空 | `""` → DB 回读 `NULL` ✓ |
| 浏览器：可访问名 | `input[aria-label="技术方向"]` ✓ |
| 浏览器：保存 + 持久化 | 选"计算机视觉" → toast「资料已更新」→ **刷新后显示 `技术方向：计算机视觉`** ✓ |

## 六、迁移与门禁（通过）

- V22：`post.help_status` + `sys_user.tech_direction`，`help_status` 带 `CHECK IN ('OPEN','RESOLVED')`，两列均有中文 `COMMENT` ✓；未改 V1–V21 ✓；
- **双库迁移版本（评审 `psql` 采样）**：`jiyu` 与 `jiyu_test` 均 **V22** ✓（执行员本机无 `psql.exe`，已如实声明留待评审）；
- `mvn -q clean verify` **exit 0**；`@jiyu/web`、`@jiyu/admin` 的 typecheck 与 build 均 **exit 0**，构建无 `chunks larger than 500 kB` 警告 ✓。

## 七、建议（不阻断）

1. ~~**P2 词表缺「ROS / ROS2」**~~ **【评审已撤回，此条为评审误报】** 经执行员指正与评审复核：`ArticleCategory` **自最初的社区轮 `c875ee9` 起就包含 `ROS_ROS2("ROS / ROS2")`**，共 9 个枚举值；`git show` 三处提交（`b19028e`/`f9c59bf`/`HEAD`）实测均为 `enumValues=9 hasROS=1`。shared 层 `ARTICLE_CATEGORY_TEXT` 同步包含该值，文章发布页自动渲染，**不存在缺口，无需改动**。执行员为此补了回归测试 `InteractionIntegrationTest.techDirectionSupportsRosRos2Vocabulary`（写入 `ROS_ROS2` 后回读断言 200 + 原值）——这是比"按评审要求加一个已存在的枚举值"更正确的处置。
2. **P3 命名耦合**：`tech_direction` 的 Java 类型直接用 `ArticleCategory`，语义上把"文章分类"当"用户技术方向"；DB 注释已说明复用意图（部分缓解），后续可考虑独立枚举或别名，避免两处语义漂移。
3. **P3 排序性能**：`hot` / `recommended` 的排序表达式含逐行相关子查询（可见评论计数）与 `EXISTS` 子查询；当前数据量无问题，量级上去后建议加索引（如 `comment(target_type, target_id, visibility_status)`）或改冗余计数。

## 八、评审方自身缺陷披露（本轮）

1. 首版探针用 `curl.exe` 解析状态码与 JSON，得到"GET 全空 + `sort=invalid` → 404"的假象；改用原始 `curl -i` 与 `Invoke-RestMethod` 后确认实际为 **200 / 400**（**产品无问题**）。
2. 探针中 `psql` 未先设 `PGPASSWORD`，进程等待密码输入导致整条命令超时。
3. 用 toast 文案（"标记为已解决"）去查找按钮，真实按钮文本是"标记已解决 / 恢复待解决" → 误判 `not-found`。
4. 等待条件写成"值非空"而非"值发生变化"，读到切换前的旧值，误判"最新未恢复"。
5. dialog 查询未判空，页面未就绪时整个脚本抛错中断。
6. 列表首条选择器过松（`.post-list > *` 会命中占位节点），一次断言失败；换严格选择器后复核通过。

以上 6 处均为评审工具链问题。按"任何 finding 必须二次独立复现"的口径，有两处我一度怀疑的产品行为（`sort` 是否静默回退、非作者是否"未报错"）经复测**均被推翻**，未写入缺陷清单。

7. **第二条假 finding（P2「词表缺 ROS/ROS2」）**：我只依据一次 grep 输出（只显示 8 行）就断定词表少一项，没有做任何交叉验证。事实上 `ArticleCategory` 自 `c875ee9` 起就是 9 个值（含 `ROS_ROS2`），`git show` 三个提交均可证。代价是执行员花时间复核、写回填并补回归测试。**这类"缺失/异常"型结论最危险**：少读一行就等于凭空造出一个缺口。已把口径收紧为：**凡是"缺少/异常/未实现"类 finding，必须用第二种方式复核（读文件全文或查 `git log`/`git show`），再落笔**。这也说明本轮真正的缺陷来源始终是端到端实测，而不是读代码/看 grep 的推断。

---

## 修订 2：ROS / ROS2 领域词表复核

本次反馈指出的缺口在当前 `HEAD=f9c59bf` 中已不存在：`ArticleCategory` 已包含 `ROS_ROS2("ROS / ROS2")`，shared 的 `ArticleCategory` 与 `ARTICLE_CATEGORY_TEXT` 同步包含 `ROS_ROS2`，文章发布页通过 `ARTICLE_CATEGORY_TEXT` 自动渲染该选项；因此无需新增迁移或修改页面逻辑。

为防止词表后续回退，补充 `InteractionIntegrationTest.techDirectionSupportsRosRos2Vocabulary`：PATCH 写入 `ROS_ROS2` 后立即回读，均断言 `200` 与 `ROS_ROS2`。本修订只新增回归测试，保留上方评审结论原文不动。
