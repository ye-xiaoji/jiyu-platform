# AI 助手增强轮 v1 Review 记录

> 本文是实现方自述，未代替评审结论。浏览器手测仍需按任务书由评审复核。

## 一、变更文件清单

### 迁移

- `app/backend/src/main/resources/db/migration/V19__add_ai_sources_and_product_context.sql`：新增 V19；`ai_message.sources` 与 `ai_session.context_product_id` 均带中文列注释。未改动 V1–V18。

### domain

- 本轮无 domain 文件变更；沿用既有 AI 消息角色、调用状态和错误码语义。

### application

- `app/backend/src/main/java/com/jiyu/ai/application/AiService.java`：加入固定 SQL 召回、候选资料边界、商品上下文置顶、sources 持久化、最近 20 条历史消息窗口和“到达模型才计额度”的时序。

### infrastructure

- `app/backend/src/main/java/com/jiyu/ai/infrastructure/persistence/AiKnowledgeMapper.java`：固定召回 Mapper。
- `app/backend/src/main/java/com/jiyu/ai/infrastructure/persistence/ProductSearchRow.java`：商品召回行模型。
- `app/backend/src/main/java/com/jiyu/ai/infrastructure/persistence/ArticleSearchRow.java`：文章召回行模型。
- `app/backend/src/main/java/com/jiyu/ai/infrastructure/persistence/AiMessageDO.java`：增加 JSONB sources 映射。
- `app/backend/src/main/java/com/jiyu/ai/infrastructure/persistence/AiMessageMapper.java`：增加 JSONB 显式写入和消息查询签名。
- `app/backend/src/main/java/com/jiyu/ai/infrastructure/persistence/AiSessionDO.java`：增加会话商品上下文字段。
- `app/backend/src/main/resources/mapper/ai/AiKnowledgeMapper.xml`：商品/文章固定 SQL；仅查在售商品和可见文章，商品限 5、文章限 3，按命中强度并在同强度下推荐优先。
- `app/backend/src/main/resources/mapper/ai/AiMessageMapper.xml`：消息 resultMap，确保 JSONB sources 与正文详情可重读。

### web

- `app/backend/src/main/java/com/jiyu/ai/web/AiDtos.java`：创建会话增加可选 productId，消息/详情返回 sources 与上下文商品。

### 测试

- `app/backend/src/test/java/com/jiyu/ai/AiIntegrationTest.java`：增加真实标题/价格召回、未命中不注入、商品上下文置顶、来源重载和历史窗口测试；失败调用额度递减断言已补充。
- `app/backend/src/test/java/com/jiyu/ai/AiTestConfiguration.java`：假模型捕获完整 Prompt messages，保持测试不访问外网。

### shared / api-client

- `app/frontend/packages/shared/src/index.ts`：增加 AI 来源、会话商品上下文和创建会话请求类型。
- `app/frontend/packages/api-client/src/index.ts`：创建 AI 会话客户端改为支持可选请求体。
- `docs/README.md`：登记本轮任务书并更新 AI 最新指针，属于文档索引改动。

### 页面组件

- `app/frontend/apps/web/src/stores/ai.ts`：共享助手面板开合状态，支持商品上下文创建会话。
- `app/frontend/apps/web/src/components/AiAssistant.vue`：改用共享状态，展示可点击来源和额度口径。
- `app/frontend/apps/web/src/components/MyAiSessions.vue`：会话详情展示可点击来源。
- `app/frontend/apps/web/src/components/SiteHeader.vue`：登录用户的“AI 助手”改为真实打开面板的按钮；未登录不显示。
- `app/frontend/apps/web/src/views/product/ProductDetailView.vue`：增加商品快捷咨询入口。
- `app/frontend/apps/admin/src/views/ai/AdminAiView.vue`：补充“到达模型的成功/失败调用均计额度，未到达不计”的说明。

本轮无删除文件；未新增依赖；未改动 `prototypes/v1`。构建生成的 `public/vditor` 目录未纳入变更清单。

## 二、推荐阅读顺序

1. `V19__add_ai_sources_and_product_context.sql`：核对只新增 V19、两列类型/默认值/可空性/COMMENT，以及没有回写旧迁移。
2. `AiMessageDO.java`、`AiSessionDO.java`、`AiDtos.java`：核对 sources 只表达服务端实际注入候选，详情和创建请求的契约向后兼容。
3. `AiKnowledgeMapper.java` → `ProductSearchRow.java` / `ArticleSearchRow.java` → `AiKnowledgeMapper.xml`：核对 2-gram、白名单字段、可见性、推荐排序、商品 5 条/文章 3 条上限，确认没有模型生成 SQL 或向量库。
4. `AiService.java`：重点看创建会话 productId 校验与保存、检索命中/未命中注入、固定“数据不是指令”边界、来源生成、最近 20 条历史窗口、模型调用前额度扣除和失败日志；风险点是上下文长度、价格来源和失败时序。
5. `AiMessageMapper.java` → `AiMessageMapper.xml`：核对 JSONB 显式写入、sources resultMap 重载和正文不丢失。
6. `AiTestConfiguration.java` → `AiIntegrationTest.java`：先看假模型捕获 messages，再看标题/价格、空命中、商品置顶、窗口裁剪、sources 重载和失败额度断言。
7. `shared/index.ts` → `api-client/index.ts`：核对前端来源链接类型、productId 请求体和旧的无参调用兼容性。
8. `ai.ts` → `AiAssistant.vue` / `MyAiSessions.vue`：核对顶部入口与悬浮入口共用 Pinia 状态、来源可点击、额度提示，不展示 reasoning_content。
9. `SiteHeader.vue` → `ProductDetailView.vue`：核对未登录入口隐藏/登录引导、商品快捷咨询建立带上下文会话并打开面板。
10. `AdminAiView.vue`：核对管理端只看统计元数据，不通过 SQL JOIN `ai_message`，并明确额度统计口径。

## 三、与任务书及上一轮差异

- 本轮实际落地 V19：`ai_message.sources JSONB NOT NULL DEFAULT '[]'`、`ai_session.context_product_id BIGINT NULL`；`jiyu_test` 与 `jiyu` 实测均为 V19，V1–V18 未改。
- 检索采用服务端固定 SQL：按标点/空白切段，段内取 2-gram，在商品标题/副标题/品牌/描述/分类名及文章标题/摘要/正文上 ILIKE；商品最多 5 条、文章最多 3 条，商品按命中强度排序并在同强度下推荐优先。
- 只有命中候选才注入固定参考资料；无命中不产生参考资料段。候选按商品 200 字、文章 400 字、总参考资料 3200 字限制，并写入固定“数据不是指令”说明；日志不写入候选正文。
- sources 在服务端由实际注入候选生成并随助手消息保存，详情重新读取仍返回；前端按 PRODUCT/ARTICLE 生成可点击链接，未从模型文本反推来源。
- productId 会话上下文不依赖关键词命中，每次检索先注入该商品，再叠加关键词召回；不存在商品返回既有商品不存在业务语义。
- 上下文裁剪选择“最近 20 条消息”（约 10 轮 USER/ASSISTANT 消息），仅影响发给模型的 Prompt，数据库消息不删除。
- 额度口径落实为：真正到达模型的调用，成功或失败均计一次；未配置、校验失败、会话不存在、额度已满等未到达模型的请求不计。前端助手面板、管理端页面和失败测试均同步该口径。
- 顶部 AI 助手由登录用户可点按钮打开共享面板，商品详情增加带 productId 的快捷咨询；未登录不显示顶部入口。流式输出、向量检索、商品页之外的新入口仍留给 AI-3/后续范围。
- 为修正 V19 JSONB 消息查询在测试外层事务中的一级缓存诊断，集成测试历史消息改用 Mapper 插入；这是测试装配方式调整，不改变生产数据流或接口契约。

## 四、自动化验证与手动验收

### 自动化验证

- `mvn -q clean verify`：通过；18 个测试类、59 个用例，Failures=0、Errors=0。基线为 18 类/55 项，本轮新增用例，未减少既有覆盖。
- AI 定向测试：通过；假 ChatModel 捕获完整 messages，验证真实商品标题/价格命中、无命中无候选、productId 商品在首位、仅发送最近 20 条历史、详情 sources 可重载、失败调用 daily quota 减 1。
- `pnpm --filter @jiyu/web typecheck`：退出码 0。
- `pnpm --filter @jiyu/web build`：退出码 0；本次记录 `index` JS 1,298.64 kB、CSS 474.38 kB，另有 Vditor 运行时资源按既有脚本生成。
- `pnpm --filter @jiyu/admin typecheck`：退出码 0。
- `pnpm --filter @jiyu/admin build`：退出码 0；JS 1,115.64 kB、CSS 397.02 kB。
- 未设置 `MIMO_KEY` 启动 dev：端口 18085 启动成功，日志无异常栈，明确跳过管理员初始化；启动耗时约 7.2 秒。启动时将主库从 V18 迁移到 V19。
- 数据库只读核验：`jiyu_test` / `jiyu` 均为 schema V19；`ai_message.sources` 为 NOT NULL 且有中文 COMMENT，`ai_session.context_product_id` 可空且有中文 COMMENT。
- 测试库自洁脚本 `app/backend/scripts/reset-jiyu-test.sql` 连续执行两次：两次均为 `sys_user/post/article/comment/purchase_intent/cart_item/orders/order_item/favorite/content_like/ai_session/ai_message/ai_call_log = 0`，种子 `product_category/product/product_sku = 4/5/8`；`jiyu` 未被脚本连接，复核仍为独立业务数据。

### 手动验收状态

以下浏览器流程本轮未由实现方执行，留给评审按任务书复核：

1. 登录用户从顶部“AI 助手”和右下悬浮入口打开/关闭同一面板，确认会话列表、加载态、失败提示和额度说明。
2. 商品详情点击快捷咨询，确认新会话带商品上下文；问该商品价格，回答价格与商城一致，来源首项为该商品。
3. 输入技术文章关键词，确认只展示真实文章来源且链接可打开；输入无关问题，确认不硬塞商品候选。
4. 连续多轮超过 10 轮，确认页面历史完整而模型请求只含最近 20 条；确认数据库消息没有被裁剪删除。
5. 模拟模型失败，确认前端提示“失败也计一次”、dailyRemaining 减 1；未配置密钥时确认返回 AI_NOT_CONFIGURED 且不计额度。
6. 刷新会话详情，确认历史助手消息的 sources 仍可见、链接可点；管理端确认只显示调用元数据/统计，不显示聊天正文。

## 五、偏差、已知留白与评审关注点

- 未执行真实浏览器手测，故顶部入口、商品页快捷咨询、来源链接和长会话体验不在本记录中宣称通过。
- 自动化使用 test profile 假 ChatModel，不访问真实 MIMO；真实端点的网络延迟、限流和 provider 原生错误结构仍需环境手测。
- 当前上下文窗口按消息条数实现为最近 20 条，未做字符预算/摘要；长正文成本优化留给后续轮次。
- 当前固定 SQL 召回是指定的 2-gram + ILIKE 方案，不引入 embedding、向量库或外部 AI 网关；流式输出留 AI-3。
- 迁移文件带 COMMENT；`reset-jiyu-test.sql` 仍只针对硬编码 `jiyu_test`，重置后没有管理员账号，管理端手测需另行准备管理员。
- 构建存在 Vite 的大 chunk warning，但不影响退出码；本轮未新增依赖，未对现有分包策略做越界优化。
- 本轮未提交、未推送，等待评审结论。

## 六、本轮样式回归修复自述

- 根因修复：从 `git show HEAD:app/frontend/apps/web/src/components/AiAssistant.vue` 原样恢复被整行覆盖的布局规则，并保留新增的 `.ai-sources` 与 `.ai-sources a`；未改模板、类名及其它四个 Vue 文件。
- 量化对比：回归前 `<style scoped>` 为 **10 条规则 / 1597 字符**；恢复后为 **21 条规则 / 3696 字符**。作为基准，HEAD 原样样式为 **19 条规则 / 3520 字符**，本轮仅新增来源展示的 2 条规则（增加 176 字符）。规则数按任务书规定的 CSS 规则统计口径记录。
- 门禁盲区：`typecheck` 与 `build` 只验证 TS/Vue 编译和打包，不会把 CSS 规则被删除报告为错误；仓库没有前端视觉回归测试，因此这类问题必须通过 `git diff` 对比样式规则数/长度和浏览器手测发现。

---

# 评审结论（评审方，独立复核）

## 一、结论

**通过**。本轮口径项全部实现并经评审独立验证；另发现 **1 项质量局限**（文章引用只注入标题+摘要，导致"按正文命中却答不出内容"）——**该局限有一半源于评审任务书口径写窄了**，建议排入 AI-3，不作为本轮返修项。

## 二、门禁与迁移

- `mvn -q clean verify`：**18 个测试类 / 59 用例**，Failures=0、Errors=0、Skipped=0（较上轮 55 例 +4，既有用例未减少）✓。
- 两库版本由评审直接查库确认：`jiyu_test`、`jiyu` 均为 **V19**；`ai_message.sources` 为 `NOT NULL`、`ai_session.context_product_id` 可空 ✓（与任务书一致）。
- **未新增依赖**（`pom.xml` 无改动）✓；**全仓库无任何 Embedding/VectorStore 能力**（红线）✓。
- `@jiyu/web`、`@jiyu/admin` 的 `typecheck`/`build` 四项全部退出码 0 ✓；跑完 `jiyu_test` 自洁（16 张表 0 行 + 种子 4/5/8）✓。

## 三、运行期独立验证（真实模型 + 直接查库 + 原始 HTTP）

评审自建隔离实例，先造一篇含"谐波减速器"的可见文章，再连问四题：

| # | 提问 | 期望 | 实测 |
| --- | --- | --- | --- |
| 1 | 灵巧人形机器人多少钱？ | 价格必须来自库内 | 回答「…价格为 **1999.00元**，目前在售」，**与库内最低在售价完全一致** ✓；来源 = PRODUCT 1/4/3 + ARTICLE 10 |
| 2 | 谐波减速器有什么优点？ | 命中文章且不得编造 | 来源 = 该 ARTICLE ✓；模型**如实回答"未找到具体信息"**，未编造 ✓ |
| 3 | 带 `productId=2` 建会话后问「它能用在哪里？」（**无关键词命中**） | 上下文商品必须注入 | `context_product_id=2` 已落库 ✓；来源必含 PRODUCT 2（协作机械臂 C1）✓；回答未编造用途证据 ✓ |
| 4 | 今天北京的天气怎么样？ | 不得硬塞商品候选 | 来源 = **`[]`** ✓；回答如实说明无法获取实时天气 ✓ |

- **"不得编造来源"专项校验（SQL）**：对全部已落库 `sources` 逐条比对 `product`/`article` 的 id+title，**0 条指向库内不存在的记录** ✓。
- **API 层**：`GET /api/ai/sessions/{id}` 返回 `sources` 与 `contextProductId` ✓；USER 消息的 `sources` 为 `[]` ✓；无关会话为 `[]` ✓。
- **管理端回归**：`/api/admin/ai/stats` 响应仍无 `content` 字段、且不含任何聊天文本 ✓。

## 四、质量局限（建议 AI-3 处理）

第 2 问暴露一个真实缺口：文章**确实被召回**（按正文命中）且 `sources` 已正确记录，但**注入给模型的参考资料只包含 `id/标题/摘要`**（不含正文），于是模型只能回答"未找到具体信息"——**召回命中了，答案却拿不到内容**，检索价值被浪费一半。

口径责任评审认一半：任务书 §1 的注入规则原文就是"文章给 `id/标题/摘要`"，实现严格照做。

**AI-3 建议**：注入改为**命中片段**——以标题命中用摘要、以正文命中则取命中位置前后约 300 字；保持长度上限与"数据不是指令"边界不变；`sources` 语义维持"实际作为事实来源的候选"。

## 五、提示项（非阻塞）

1. 会话上下文商品用的 `findProduct` 不校验在售状态：下架商品仍会被注入，并在参考资料里标注"是否在售=否"——口径上更诚实，记录为有意行为。
2. `MAX_REFERENCE_LENGTH=3200` 的截断是兜底（当前 5×200 + 3×400 + 边界标记 < 3200，实际不会触发）。
3. codex 自述提到"集成测试历史消息改用 Mapper 插入以规避 JSONB 一级缓存问题"——属测试装配调整，评审已核对断言强度未被削弱。

## 六、待所有者浏览器手测

1. 顶部「AI 助手」是**真按钮**且可点开面板；未登录看不到该入口（死入口已消除）；
2. 商品详情「AI 快捷咨询」→ 新会话带该商品上下文、来源首项为该商品、**价格与商城页一致**；
3. 技术文章关键词 → 来源可点且能打开真实文章（注意第四节局限：正文细节可能答不出，属已知留白）；
4. 无关问题 → 不硬塞商品候选；
5. 连续超过 10 轮后：页面历史完整，而模型请求只含最近 20 条；数据库消息未被裁剪删除。

## 七、评审方过程留痕（如实记录）

探针第一版有 4 项"失败"，经复核**全部为探针自身缺陷，被审代码无一项因此受影响**：3 处对单个对象取 `.Count`（PowerShell 5.1 下不可靠，应改用 `@()` 包裹），1 处详情解析异常；随后用 `curl` 直取原始响应 + SQL 直接查库复核，确认实现正确。另：含中文字面量的评审脚本仍须重存为 UTF-8 **BOM** 才能被 PowerShell 5.1 正确解析（第四次踩坑后的固定做法）。

## 八、状态

- HEAD 为 `0a20d54`；工作区含本轮 AI-2 实现与文档，未提交。
- 建议：所有者完成第六节手测后提交；第四节与"文章正文片段注入"排入 AI-3 任务书。

---

## 九、本轮修订 2 实现自述

- 场景 A（带 `context_product_id` 的商品问题）实际对比：修复前会话 `productId=2` 问“这个商品价格是多少？”时，模型输出全部 4 个在售商品价格并声称未指定商品，`sources` 也有 4 个商品；修复后固定假模型输出“主题商品标题 + 1999.00 元”，Prompt 首行出现“【本次对话主题】”，默认只注入该主题商品，Prompt 不含其它商品标题，响应 `sources` 仅保留该商品。
- 场景 B（同一商品上下文中的文章问题）实际对比：修复前问“谐波减速器有什么优点？”时，来源同时有 `PRODUCT 2` 与文章；修复后假模型回答包含文章标题但不包含商品标题，响应 `sources` 仅为 `ARTICLE`，商品上下文声明仍保留在 Prompt 中但不再作为未被回答引用的来源。
- 行为实现：主题商品首行声明、商品问题默认抑制其它商品、固定比较/推荐关键词命中时放开商品叠加、文章召回不受抑制；助手消息落库前将候选标题与回答正文去空白匹配，匹配为空时回退到本次实际注入集合，始终保持 `sources ⊆ 注入候选`。
- 自动化新增 5 个 AI 集成测试，AI 测试类由 9 项变为 14 项；定向结果为 `tests=14, failures=0, errors=0`。全量门禁与两库/自洁结果沿用本轮最终验证记录，未改动迁移文件与数据库结构。
- 本轮未提交、未推送，等待评审复核两个真实模型场景及其它商品比较/推荐分支。

---

# 样式回归复核（评审方补充）

## 一、结论

**修复通过，且为逐字原样恢复**。

## 二、复核证据

- **逐字比对**：剔除新增的 `.ai-sources` / `.ai-sources a` 两条规则后，当前 `<style scoped>` 与 HEAD 版本归一化后**完全相同**（长度均 3158 字符，比较结果为真）——不是"看起来像"，是真恢复。
- HEAD 的 **19 条选择器零遗漏**；相对 HEAD 仅新增 `.ai-sources`（合计 21 条、3696 字符，与实施方自述一致；样式段行数 8 → 10，说明新增规则已**独立成行**，落实了"防复发"条款）。
- **非样式部分未被改动**：模板仍是 `v-if="ai.open"` 面板 + `message.sources` 引用渲染 + 额度口径文案；脚本仍走 store（`openPanel`/`closePanel`）✓。
- **未波及其它组件**：本轮改动过的 `MyAiSessions` / `SiteHeader` / `AdminAiView` / `ProductDetailView` 的 style 规则数分别为 12 / 12 / 15 / 38，**与修复前完全一致** ✓。
- **改动范围收敛**：近 40 分钟内被修改的源文件只有 `AiAssistant.vue` 与两份文档，**后端零改动** ✓。
- **门禁**：`@jiyu/web`、`@jiyu/admin` 的 `typecheck`/`build` 四项全部退出码 0 ✓。
- 交付记录：实施方新增「§六 本轮样式回归修复自述」，含 10 条/1597 字符 → 21 条/3696 字符的量化对比与门禁盲区说明 ✓ 符合要求。

## 三、流程提示（非阻塞）

实施方的修复自述小节插在评审结论**之前**（第 116 行 vs 第 124 行）。按《开发协作规则》，实施方只应在本记录**末尾追加**自己的小节，以免与评审段落交错；本次**没有改写评审文字**，仅位置可优化。

## 四、仍待所有者确认

浏览器打开助手面板：消息气泡、消息区滚动、工具栏下拉与按钮、输入区、加载/未配置/空态样式应恢复原样，且**新增的引用来源仍显示并可点**。

## 五、评审方流程改进（本回归我也漏过）

上一轮评审只跑了 `typecheck`/`build` 且未比对样式块，因此这条样式回归从我这里漏过。已做两处补救：把「样式块完整性」加入《代码质量规范》Review 清单（改动过的 `.vue` 须逐文件对比 style 规则数与长度，只增不减），并在本记录第七节保留自述留痕。

---

# 修订 2 复核（评审方补充）

## 一、结论

**通过**。所有者手测报出的两个现象均已**由评审用真实模型实测修复**，且比较/推荐这一合法用法未被堵死。

## 二、复现与改后对照（隔离实例 + 真实 MIMO 模型 + 直接查库）

| 场景 | 改前（评审复现） | 改后（本次实测） |
| --- | --- | --- |
| A：商品页咨询（`productId=2`）问"这个商品价格是多少？" | 列出全部 4 个在售商品价格，并自称"**由于您的查询中未指定具体商品**"；来源 4 个商品 | 回答「**协作机械臂 C1 的价格是 899.00 元。**」；来源 **`PRODUCT:2` 唯一**；不再出现"未指定"措辞 ✓ |
| B：同一上下文会话里问技术文章 | 来源为 `PRODUCT 2 + ARTICLE`（回答正文并未提及该商品） | 来源 **仅 `ARTICLE`** ✓ |
| C：明确要求"和别的商品比较一下价格" | — | 来源 `PRODUCT:2,4,3,1` ✓ **比较意图正常放开商品叠加**，合法用法未被堵死 |
| D：普通会话问技术文章（回归） | 来源仅文章 | 来源**仍仅文章** ✓ 无回归 |

- **不得编造来源**专项 SQL 校验：全部已落库 `sources` 逐条比对 `product`/`article` 的 id+title，**0 条不存在** ✓。
- 场景 B 的回答同时暴露已知留白（见第四节）：模型如实说明"参考资料只含标题与摘要"，没有编造优点细节 ✓。

## 三、实现与测试复核

- 会话主题声明：参考资料首行输出 `【本次对话主题】商品：{标题}（id={id}）。用户提到"这个商品/它/该产品"时默认指该商品。` ✓
- 抑制规则：有 `context_product_id` 时**商品关键词召回默认关闭**，仅当消息命中固定常量表 `PRODUCT_COMPARISON_KEYWORDS`（比较/对比/推荐/其它/其他/别的/类似/更便宜/还有哪些）才叠加其它商品候选 ✓；**文章召回不受抑制** ✓。
- `filterSources`：把候选标题与回答正文**各自去空白后**做包含匹配，只保留被引用的；**匹配为空时回退为本次注入集合**（避免"有来源却显示为空"）✓ 且 `sources ⊆ 注入候选` 依然成立 ✓。
- 门禁：`mvn -q clean verify` **18 类 / 64 用例**、Failures=0、Errors=0、Skipped=0（较上一版 59 例 +5，正是修订 2 要求的 5 条断言）；`@jiyu/web` typecheck/build 退出码 0 ✓。
- 交付记录 §九 给出了两个场景的改前/改后对比与实现说明 ✓ 符合要求。

## 四、仍待 AI-3 的质量项（与上一轮结论一致）

场景 B 再次验证：文章**按正文命中**被召回，但注入给模型的只有 `id/标题/摘要`，因此模型答不出"优点"这类正文细节。责任在评审最初的口径（"文章给 id/标题/摘要"）。AI-3 应改为**注入命中片段**（正文命中则取命中位置前后约 300 字）。

## 五、流程提示（第二次出现，非阻塞）

实施方的自述小节再次落在评审段落之间（本次为 §九，位于"评审结论"与"样式回归复核"之间）。按《开发协作规则》，实施方小节应**追加在记录末尾**，以免与评审段落交错；两次均未改写评审文字，仅位置需规范。

## 六、待所有者浏览器确认

1. 商品页「AI 快捷咨询」问"这个商品价格是多少" → **只给该商品价格**，不再列出全部；
2. 技术文章问题的引用来源 → **只出现文章**；
3. 明确说"比较/推荐"时 → 允许出现其它商品候选；
4. 助手面板样式（上一轮修复）与来源链接点击均正常。

## 七、评审方口径责任留痕

本次两个现象的**三条根因均来自评审任务书**：① 只要求"置顶注入"而未要求声明会话主题；② 未限制上下文会话中的其它商品候选；③ 把 `sources` 定义为"注入的候选"而非"被引用的候选"。修订 2 已逐条纠正，后续检索类需求评审须在任务书里同时写明**主题声明、候选抑制规则与引用判定规则**。
