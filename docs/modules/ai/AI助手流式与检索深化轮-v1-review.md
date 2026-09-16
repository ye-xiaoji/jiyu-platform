# AI 助手流式与检索深化轮 v1 Review 记录

> 本文为实现方自述，不替代评审结论；浏览器手测与真实客户端断开场景仍待评审复核。本轮未提交、未推送。

## 一、变更文件清单

### 迁移

- `app/backend/src/main/resources/db/migration/V20__add_ai_message_incomplete.sql`：新增 V20；为 `ai_message.incomplete` 增加 `BOOLEAN NOT NULL DEFAULT FALSE` 与中文列注释。未改动 V1–V19；任务书建议的 `first_token_ms` 未新增，理由见第五节。

### domain

- 本轮无 domain 文件变更；沿用既有 `AiMessageRole`、`AiCallStatus` 与错误码语义。

### application

- `app/backend/src/main/java/com/jiyu/ai/application/AiService.java`：同步/流式共用消息校验、归属校验、会话上限、检索、模型调用前额度扣减和日志口径；新增 `SseEmitter` 流式生命周期、delta/done/error 事件、上游订阅取消、部分回答 `incomplete=true` 落库、usage 缺失按 0 记录；文章正文命中改为归一化后首个命中点前后约 150 字、总长不超过 300 字的节选。

### infrastructure

- `app/backend/src/main/java/com/jiyu/ai/infrastructure/persistence/AiMessageDO.java`：增加 `incomplete` 映射。
- `app/backend/src/main/java/com/jiyu/ai/infrastructure/persistence/AiMessageMapper.java`：消息插入显式写入 `incomplete`，默认按 FALSE 落库。
- `app/backend/src/main/java/com/jiyu/ai/infrastructure/persistence/ArticleSearchRow.java`：增加正文投影字段，供正文命中节选使用。
- `app/backend/src/main/resources/mapper/ai/AiMessageMapper.xml`：resultMap 与详情查询返回 `incomplete`。
- `app/backend/src/main/resources/mapper/ai/AiKnowledgeMapper.xml`：文章固定 SQL 召回增加 `content` 投影；商品/文章召回 SQL 其余契约不变。

### web

- `app/backend/src/main/java/com/jiyu/ai/web/AiController.java`：新增 `POST /api/ai/sessions/{id}/messages/stream`，Servlet MVC `SseEmitter`，未引入 WebFlux 控制器。
- `app/backend/src/main/java/com/jiyu/ai/web/AiDtos.java`：消息视图增加 `incomplete`；新增 `StreamDelta`、`StreamDone`、`StreamError` 载荷。

### 测试

- `app/backend/src/test/java/com/jiyu/ai/AiTestConfiguration.java`：假 `ChatModel` 支持多 chunk、延迟、usage 缺失、中途失败与取消探针，继续捕获完整 Prompt，不访问外网。
- `app/backend/src/test/java/com/jiyu/ai/AiIntegrationTest.java`：新增流式事件序列、未配置/额度耗尽、部分失败落库、取消信号、usage=0、正文节选测试；保留同步、来源、上下文商品、历史窗口、归属、物理删除和管理端无正文回归。

### shared / api-client

- `app/frontend/packages/shared/src/index.ts`：`AiMessageView` 增加 `incomplete`。
- `app/frontend/packages/api-client/src/http.ts`：导出 API 基址与 access token 读取能力，供 fetch 流式请求复用既有认证上下文。
- `app/frontend/packages/api-client/src/index.ts`：新增 `streamAiMessage`，用 fetch 发 POST、携带 Authorization，保留同步 `sendAiMessage`。
- `docs/README.md`：登记本轮任务书，属于文档索引改动。

### 页面组件

- `app/frontend/apps/web/src/stores/ai.ts`：用 `ReadableStream` 解码 SSE；处理 delta/done/error，使用 `AbortController` 停止，完成或失败后重载会话/额度状态。
- `app/frontend/apps/web/src/components/AiAssistant.vue`：助手面板改用流式发送与“停止”按钮，部分回答显示“未完成”；保留原有来源链接与样式规则。
- `app/frontend/apps/web/src/components/MyAiSessions.vue`：会话详情显示 `incomplete` 标记。

本轮无删除文件、无新增依赖、未改 `prototypes/v1`。`reset-jiyu-test.sql` 无新表需要加入，脚本本轮未改；V20 只是既有表新增列。

## 二、推荐阅读顺序

1. `V20__add_ai_message_incomplete.sql`：核对只新增 V20、列类型/默认值/中文 COMMENT，确认 V1–V19 未改。
2. `AiMessageDO.java` → `AiMessageMapper.java` → `AiMessageMapper.xml` → `AiDtos.java`：核对 `incomplete` 从数据库、JSONB sources 到会话详情的完整契约，确认 reasoning_content 没有字段。
3. `ArticleSearchRow.java` → `AiKnowledgeMapper.xml`：核对文章正文只作为服务端固定 SQL 投影，正文命中取归一化节选，标题/摘要命中仍只取摘要；风险点是节选边界与总长度。
4. `AiService.java` 的 `prepareCall` → `sendMessage` → `streamMessage`：核对同步/流式共用校验、归属、额度、检索、提示词和日志；重点看额度在模型调用前扣减、流式只下发正文 delta、done 的 sources 复用过滤、失败/超时/断开取消订阅和部分回答事务落库。
5. `AiTestConfiguration.java` → `AiIntegrationTest.java`：先看假模型 chunk/失败/取消能力，再看事件顺序、业务错误、incomplete、usage=0、文章正文片段与同步回归断言。
6. `http.ts` → `api-client/index.ts` → `shared/index.ts`：核对 fetch 认证、401 刷新、AbortSignal、消息类型向后兼容；风险点是 SSE 不使用 EventSource。
7. `stores/ai.ts` → `AiAssistant.vue` → `MyAiSessions.vue`：核对 SSE 帧解析、停止动作、加载/错误提示、未完成标记和旧会话详情来源展示。
8. `docs/README.md` 与本 Review：核对任务书索引、V20 双库证据、自洁结果、自动化门禁和手测留白。

## 三、与任务书及上一轮差异

- 新增 `POST /api/ai/sessions/{id}/messages/stream`，协议固定为：多个 `delta {text}`，成功一个 `done {messageId,sources,promptTokens,completionTokens}`，失败一个 `error {code,message}`；`reasoning_content` 未读取、未发送、未入库、未写日志。
- 流式和同步均经过同一个 `prepareCall`：校验内容长度/会话上限/本人归属，查询同一套固定 SQL 候选，先保存用户消息，再在真正调用模型前扣额度；未配置、额度耗尽等未到达模型的请求不扣额度，到达模型后失败/中断也计一次。
- 流式完成时只保存正文回答；中途异常、超时或连接完成回调触发时，已收正文保存为 `incomplete=true`，并记 FAILED 调用日志；`usage` 缺失统一转为 0，未做估算。
- 前端保留同步端点兼容，助手面板改用 `fetch` + `ReadableStream`，通过 `AbortController` 停止；会话详情与两个用户端 AI 视图都显示未完成标记。
- 文章标题/摘要命中仍注入摘要；仅正文命中时注入空白归一化的正文节选，首个命中点前后约 150 字、片段总长不超过 300 字，参考资料仍明确标注“数据不是指令”。sources 仍只从本次实际注入候选生成并按回答标题过滤，空匹配沿用既有候选回退。
- `first_token_ms` 是任务书“建议”项，本轮未加：当前 Spring AI 1.0.x `ChatResponse`/usage 契约未提供稳定的首 token 时间字段；为避免伪造耗时或扩大 V20 迁移面，继续只记录既有总耗时 `latency_ms`，留后续轮补充。

## 四、自动化验证与手动验收

### 自动化验证

- `mvn -q clean verify`：通过；18 个测试类、70 项测试，Failures=0、Errors=0、Skipped=0。基线 18 类/64 项未减少，本轮新增 6 项流式/正文片段覆盖。
- `AiIntegrationTest` 定向测试：通过；覆盖多 chunk 顺序、未配置/额度耗尽不落助手消息、中途失败的 `incomplete=true` 与 FAILED 日志、取消探针、usage=0、正文命中节选、同步路径与来源过滤回归。
- `pnpm --filter @jiyu/web typecheck`、`build`：均退出码 0；本次构建 JS `index-B7ikTa6y.js` 约 1300.58 kB，CSS 约 476.62 kB。
- `pnpm --filter @jiyu/admin typecheck`、`build`：均退出码 0；本轮管理端无业务改动，仅作门禁回归，构建 JS 约 1115.64 kB，CSS 约 397.02 kB。
- 未设置 `MIMO_KEY` 执行 `mvn -q spring-boot:run --server.port=18085`：启动成功，无异常栈；启动日志显示主库执行 V20，应用启动耗时约 8.97 秒，并按既有配置跳过管理员初始化。
- Flyway 只读核验：`jiyu_test` schema=20，`jiyu` schema=20；两库均为 V20。
- 按硬编码数据库安全脚本执行 `app/backend/scripts/reset-jiyu-test.sql`：脚本安全检查通过且只连接 `jiyu_test`。重置后 `sys_user/post/article/comment/purchase_intent/cart_item/orders/order_item/favorite/content_like/ai_session/ai_message/ai_call_log` 均为 0，种子 `product_category/product/product_sku=4/5/8`；`jiyu` 未执行该脚本，复核 `sys_user=8`，未被自洁动作触碰。脚本会清空测试库管理员账号，管理端手测前需另行准备账号。

### 手动验收状态

以下浏览器/真实网络流程本轮未由实现方执行，留给评审按任务书复核：

1. 登录后打开助手，提问时确认文字逐 chunk 出现；点“停止”后气泡标记“未完成”，刷新会话仍保留该标记。
2. 断开浏览器请求或制造超时，确认上游停止、错误提示明确、输入内容不丢失且可重试。
3. 询问文章正文细节，确认回答含正文事实且来源只显示该文章；标题/摘要命中与未命中场景分别复核。
4. 商品上下文、比较关键词、来源链接、同步端点和管理端元数据展示复核；管理端不得出现聊天正文。
5. 使用 Chrome/Edge 记录版本，复核 SSE 响应 UTF-8、事件边界、停止后页面状态和额度提示。

## 五、偏差、已知留白与评审关注

- 本轮没有引入 WebFlux、向量库、embedding 或新依赖；同步接口保持不变。
- 取消自动化用例在测试替身上显式取消最新上游订阅，覆盖取消信号；由于 MockMvc 不能真实模拟浏览器 TCP 断开，SseEmitter 的真实连接断开/容器 onCompletion 路径仍需评审手测。生产代码已在 `onCompletion`、`onTimeout` 与发送异常路径统一 dispose 上游订阅。
- 当前历史窗口仍按上一轮约定发送最近 20 条消息（约 10 轮），数据库消息不删除；本轮未改变该回归契约。
- `first_token_ms` 未落库，原因已在第三节说明；若后续需要首 token 体验指标，应先确认 Spring AI 上游 usage/事件 API 后再新增迁移。
- 测试库自洁脚本会删除 `sys_user`，因此 `jiyu_test` 自洁后没有管理员账号；这不影响事务回滚测试，但管理端手测前要准备临时管理员。

实现方已完成自动化与数据库门禁，当前停下等待评审；不在本轮自行提交或推送。

---

# 评审结论（评审方，独立复核）

## 一、结论

**有条件通过**：流式、取消、`incomplete` 落库、正文节选机制、既有回归**全部实测达标**；但**发现 1 项可用性缺陷**（正文节选只在"标题/摘要都不命中"时才注入），**根因在评审口径**，已下发「修订 1」，**要求提交前修掉**。

## 二、门禁与迁移

- `mvn -q clean verify`：**18 个测试类 / 70 用例**，Failures=0、Errors=0、Skipped=0（较上轮 64 例 +6）✓。
- 两库版本由评审直接查库：`jiyu_test`、`jiyu` 均为 **V20**；`ai_message.incomplete` 为 `NOT NULL`、默认 `false` ✓。
- 未新增依赖（`pom.xml` 无改动）；未引入 WebFlux 控制器（Servlet `SseEmitter`）✓。
- `@jiyu/web` typecheck/build 退出码 0 ✓；跑完 `jiyu_test` 自洁（16 张表 0 行 + 种子 4/5/8）✓。
- `first_token_ms` 未落库：实施方给出的理由（Spring AI 1.0.x 无稳定首 token 字段，宁愿不记也不伪造指标）**评审接受**，属任务书"建议"项的有理由省略。

## 三、流式与取消（评审用真实 SSE + 真实模型复核）

| 检查 | 实测 |
| --- | --- |
| SSE 基本协议 | `POST .../messages/stream` → HTTP 200，**28 个 `delta` + 恰好 1 个 `done`，无 `error`** ✓ |
| `done` 载荷 | 含 `sources` 字段（来源过滤与同步路径同源）✓ |
| **`reasoning_content`** | 整条流**未出现任何 reasoning 痕迹** ✓（红线） |
| **中途断开（3 秒强断）** | 部分回答落库且 `incomplete = TRUE` ✓；调用日志 `FAILED/CANCELLED` ✓；**额度 18 → 17**（到达模型即计一次）✓；**断开 5 秒后该行不再增长**（上游确实被取消）✓ |
| 正常结束对照 | 8 秒断开时回答已流完（19 delta + done）→ 记 `SUCCESS`、不产生 `incomplete` 行 ✓ 语义正确 |

这四项正是评审承诺要亲验的：**断开能取消上游、中断消息带 `incomplete`、额度口径、日志原因**。

## 四、正文节选（实测两例）

- **仅正文命中**：问"柔轮的疲劳寿命是多少小时？" → 模型答「**柔轮的疲劳寿命约为 20,000 小时**」，来源 `ARTICLE` ✓ **节选机制生效**。
- **标题+正文同时命中**：问"谐波减速器选型时回差要注意什么？" → 回答「未找到关于…回差…的具体信息」，**而正文原文明写"选型时还需关注回差与扭矩"** ✗ —— 见「修订 1」，提交前必须修。

## 五、回归复核

- 上下文商品会话问"这个商品价格是多少？" → 回答「这个商品的价格是 899.00 元。」、来源 **`PRODUCT:2` 唯一** ✓（上一轮修复未回退）。
- 同步端点行为不变、`incomplete=false` ✓；管理端仍不得见正文（上轮已验，本轮无相关代码改动）。

## 六、评审方过程留痕（如实记录）

1. 我的探针有三处自身缺陷，**均已在结论中剔除**：① 又对单个对象取 `.Count`（PS 5.1 下不可靠，该用 `@()`）；② 断言写 `20000` 而模型输出带千分位「20,000」；③ 第一版用"谐波减速器有什么优点"去验正文节选，**该问题命中标题**，按口径本就不会注入节选——是我的用例设计错误。
2. **我的调度失误**：把验收实例起在 `mvn clean` 运行期间，`clean` 删除 `target/` 导致实例退出；等门禁跑完重新起实例后才取得有效证据。
3. 结论基于修好探针之后的实测，被审代码未因上述问题受到任何误判。

## 七、待所有者浏览器确认

1. 提问时**文字逐字出现**（不是一次性整段）；"停止"可用，停止后气泡显示"未完成"，刷新后仍在；
2. 断网/超时 → 明确提示、输入不丢、可重试；
3. 文章正文细节问答能答出内容（注意修订 1 修完后再验"标题词+正文细节"这类提问）；
4. 商品页咨询仍只给该商品价格。

## 八、修订 1：标题/摘要与正文联合命中

- 修复前，`articleReference` 在标题或摘要命中时提前返回 `id/标题/摘要`，因此“标题 + 正文”同时命中仍缺少正文节选；仅正文命中路径已有节选。
- 本轮改为始终注入文章摘要，仅当正文命中任一检索关键词时追加原有空白归一化、命中点前后约 150 字、总长不超过 300 字的正文节选；正文未命中时不追加。数据库参考资料的数据边界、来源过滤和 sources 语义未改。
- 新增自动化覆盖三种组合：标题+正文命中同时断言摘要与节选、仅标题命中断言不含节选、仅正文命中断言节选仍存在。该补丁不新增迁移、不改两库版本。
- 本轮复跑结果：`mvn -q verify` 退出码 0，18 个测试类 / 71 个用例，Failures=0、Errors=0、Skipped=0；自洁后 `jiyu_test` 的业务表为 0 行、商品种子仍为 `4/5/8`，两库 schema 仍为 V20。

---

# 修订 1 复核（评审方补充）

## 一、结论

**修复通过**：目标缺陷已消除，回归无问题，测试覆盖到位。AI-3 两项交付（流式 + 正文节选）至此全部闭环。

## 二、实测对照（真实模型 + 真实提问）

| 案例 | 修复前（评审实测） | 修复后（本次实测） |
| --- | --- | --- |
| "谐波减速器选型时回差要注意什么？"（**标题+正文同时命中**） | 「**未找到**关于…回差…的具体信息」 | 「根据参考资料中的文章《谐波减速器选型指南》，选型时**确实需要关注回差这一参数**，但该资料并未提供回差的具体选型要点」✓ 正文事实已可见，且未过度声称 |
| "柔轮的疲劳寿命是多少小时？"（**仅正文命中**，回归） | 答出「柔轮疲劳寿命约为 20,000 小时」 | **仍答出 20000 小时** ✓ 未回退 |
| "今天北京的天气怎么样？"（无关问题，回归） | 来源为空 | 来源为空 ✓ |

## 三、实现与测试复核

- `AiService.articleReference`：`bodyHit` 与标题/摘要判定**解耦**——始终注入摘要，**只要正文命中关键词就追加节选**，正文未命中则不追加 ✓ 与修订 1 逐条一致；节选算法（空白归一化、命中点前后约 150 字、总长 ≤300）与来源过滤语义均未改动 ✓。
- 自动化覆盖三种组合（`articleReferenceCombinesSummaryAndExcerptOnlyWhenBodyHits`：标题+正文命中同时断言摘要与节选、仅标题命中断言**不含** `正文节选=`、仅正文命中断言含节选），另有节选长度 ≤300 与内容断言 ✓。
- 门禁：`mvn -q clean verify` **18 类 / 71 用例**、Failures=0、Errors=0、Skipped=0（较修复前 +1）；`@jiyu/web` typecheck/build 退出码 0 ✓；两库仍为 V20；`jiyu_test` 自洁 ✓。
- 未新增迁移，未改 `sources` 语义与同步/流式路径 ✓。

## 四、状态与待确认

- AI-3 可提交：HEAD 仍为 `304e519`，本轮改动（含修订 1）在工作区未提交。
- 待所有者浏览器手测（沿用第七节清单），建议补一条：用**"标题里的词 + 只在正文出现的细节"**提问（如"〈标题词〉的〈正文细节〉是什么"），确认能答出内容——这正是本次修复的目标场景。

---

# 修订 2（评审方提出）：流式回答在界面上不逐字显示

## 一、现象（所有者手测）

提问后先出现一个**空对话气泡**，等待一段时间后**整段文字一次性出现**，看不到逐字增长。

## 二、根因定位（评审方实测，非推测）

**后端流式正常，问题在前端渲染。**

### 1. 排除服务端

对 `POST /api/ai/sessions/{id}/messages/stream` 用 `curl -N` + 停表逐行打时间戳（评审环境 8086 / `jiyu_test`），首帧 `event: delta` 在 **5020ms** 到达，随后 5039 / 5113 / 5129 / 5213 / 5237 / 5312 / 5413 / 5433 / 5513 / 5532 / 5613 / 5712 / 5812ms…… 以约 **80–100ms** 间隔小批量持续到达。→ SseEmitter 逐帧 flush，服务端与事务边界都不攒包。

### 2. 真因：前端把 delta 写进了**裸对象**，Vue 不会重渲染

`stores/ai.ts` 第 126–136 行把**普通对象** `assistantMessage` 直接 `push` 进 `current.value.messages`，第 162 行又直接改写这个**原始对象**：

```ts
current.value.messages.push(userMessage, assistantMessage);
...
if (event === "delta" && payload.text) assistantMessage.content += payload.text;
```

Vue 3 中把普通对象放进 reactive 容器后，**读回来的是另一个代理对象**；直接写原始对象不经过 Proxy 的 `set` 陷阱，**不会触发依赖该属性的渲染副作用**。用工程内实际安装的 **Vue 3.5.42** 做独立探针复现（`.review-tmp14/reactivity-probe.mjs`）：

```text
vue version = 3.5.42
push 后读回来的对象是否 reactive = true
裸对象 === 读回对象 ? false
初始 renders = 1
裸对象写入第 1 次后：renders=1 模板可见内容=""
裸对象写入第 2 次后：renders=1 模板可见内容=""
裸对象写入第 3 次后：renders=1 模板可见内容=""
经代理写入后：renders=2 模板可见内容="chunk1chunk2chunk3proxy"
整体替换后：renders=3 模板可见内容="FULL"
```

→ 流式期间渲染函数**一次都没重跑**，气泡始终是空串；直到第 186 行 `current.value = fresh`（done 后回读会话整体替换）与 `finally` 中 `sending.value = false` 才触发重渲染，把**已累积的整段**一次显示出来——与手测现象完全吻合。

### 3. 排除 api-client

`streamAiMessage` 直接返回 `fetch` 的 `Response`，未 `text()`、未二次包裹，headers / body / `signal` 正确，也没有降级到 `sendAiMessage` 的分支。

## 三、修复要求（最小改动，全仓仅此一处）

流式期间的所有写入都必须落到**读回来的代理对象**上：

```ts
current.value.messages.push(userMessage, assistantMessage);
// push 之后取回的是响应式代理；裸对象写入不会触发重渲染
const streamed = current.value.messages[current.value.messages.length - 1];
...
if (event === "delta" && payload.text) streamed.content += payload.text;
if (event === "done") { /* id / sources / tokens 同样写 streamed */ }
```

- 读回对象必须在 `push` **之后**取（`current.value.messages` 的元素即代理）。
- `done` 分支的 `id / sources / promptTokens / completionTokens` 一并改为写代理（现状靠随后的 `current.value = fresh` 兜住，属侥幸）。
- 若担心流式期间 `current.value` 被替换（切换会话），沿用现有 `current.value?.id === sessionId` 判定后再写，或写前重新取一次；**不得**用 `triggerRef(current)` 之类整树强制刷新糊过去。
- 不改后端、不加迁移、不动 `sources` 语义与请求协议，不新增依赖。

## 四、验收门槛（必须客观可复核，不接受"看起来在流式"）

1. **浏览器内逐字可见**：面板内发起一次提问，在**同一页面**每 300ms 采样回答气泡文本，必须出现 **≥3 个不同的中间长度**且长度**单调增长**，且首个非空采样**明显早于** `done`。
2. 完成后气泡最终文本与刷新后一致（含来源引用）。
3. 停止 / 失败 / 超时路径不回退。
4. 门禁照旧：`mvn -q clean verify`、`@jiyu/web` 与 `@jiyu/admin` 的 typecheck + build、两库 V20、`jiyu_test` 自洁。

## 五、评审方自查（本次漏检披露）

上一轮评审对 AI-3 的验收只覆盖了**后端**（SSE 事件序列、首帧时间、停止/失败落库、sources 过滤），前端只跑了 typecheck / build，**没有在浏览器里确认"文字是否逐字出现"**。这是验收口径的漏洞：**"流式"的验收点必须落在用户可见的渲染结果上**，而不是"后端确实发出了 delta"。本轮已把该口径写进第四节的硬门槛。

## 六、规范补充（随本修订一并落地）

在《代码质量规范》Review 清单中增加一条：*涉及响应式状态更新的改动，须确认写入发生在 reactive 代理上（不得长期持有并改写裸对象）；涉及流式/异步增量界面的改动，须在浏览器内复核增量可见性。*

## 七、另记（本轮不修，待所有者定）

评审环境日志中，AI 调用结束后 `DispatcherServlet` 在 `io-8086-exec-10` 上连续打印 3 次 `AuthorizationDeniedException: Access Denied`（`14:38:00.108/.115/.121`），随后两次升级为 `Unable to handle the Spring Security Exception because the response is already committed`，且错误页派发（`StandardHostValve.throwable → doInclude`）同样被拒。客户端仍正常收到 `done`。

栈特征明确指向**异步派发重入鉴权**：`CoyoteAdapter.asyncDispatch → AsyncContextImpl.doInternalDispatch → ApplicationDispatcher.dispatch → AuthorizationFilter.doFilter`。即 SSE 完成后 Tomcat 对同一请求做 ASYNC 派发，而 Spring Security 6 的 `AuthorizationFilter` **默认对所有 dispatcher type 生效**，此时 `SecurityContextHolderFilter` 不会为 ASYNC 派发重建上下文 → 判为匿名 → 拒绝。属日志噪声 + 一次多余的错误页派发，**未见数据写入异常**（配额、落库、`incomplete` 均符合预期）。

候选修法（留给后续一轮评估，二选一）：`authorizeHttpRequests` 上加 `dispatcherTypeMatchers(DispatcherType.ASYNC, DispatcherType.ERROR).permitAll()`，或 `shouldFilterAllDispatcherTypes(false)` 恢复 6.0 之前只过滤 REQUEST/ERROR 的行为；无论选哪种，都要有不引入越权放行的说明与回归（未认证请求仍必须 401/403）。

---

# 修订 2 复核（评审方独立复核）

## 一、结论

**修复通过。** 浏览器内实测到逐字增长；反向对照能复现原症状，证明这不是"探针恒过"。AI-3 轮在补齐第六节的索引缺口后即可提交。

## 二、真机验证证据

- 环境：评审后端（8086 / `jiyu_test` / Redis DB 5）+ 评审 dev server（5180，代理后端）+ 无头 Chrome（CDP 驱动，**未引入任何新依赖**）+ 真实模型调用。
- 方法：走真实用户路径（打开助手 → 新建会话 → 输入 → 点发送），每 200ms 采样最后一个 AI 气泡的文本长度。
- **修复版**：77 个非空采样、**77 个不同长度**、长度单调不减，最终 912 字；全程无界面报错、无 4xx/5xx 响应。
- **反向对照**（把写入临时改回原裸对象写法、其余不动）：非空采样仅 **1** 个，文本在 **26119ms** 时一次性以 1133 字出现——**与所有者手测的"先空气泡、之后整段蹦出"完全一致**。对照后已按备份还原并校验 SHA256 一致（`280F4792…A8C9AE`）。
- 结论：根因判定（Vue 反应性丢失）在浏览器层面被**双向**证实，同时验证了第四节第 1 条门槛确实具备区分力。

## 三、实现复核

- `stores/ai.ts`：push 之后读回 `current.value.messages[last]`，`delta` 与 `done` 分支全部写该代理 ✓；改动最小（+1 行与变量改名），未改后端、未改协议、未动 `sources` 语义 ✓。
- 前端门禁：`@jiyu/web` typecheck 0 / build 0；`@jiyu/admin` typecheck 0 / build 0 ✓（build 输出的 chunk >500kB 为既有待办，不计为缺陷）。
- 后端门禁：见第五节，首次跑红系评审方跑法缺陷，已复跑。

## 四、环境发现（非产品缺陷，供所有者知悉）

后端 CORS 白名单在 `SecurityConfig` 中**硬编码** `http://localhost:5173|5174` 与 `127.0.0.1:5173|5174`。评审 dev server 跑在 5180 时，浏览器带 `Origin` 的 POST 会被 `CorsFilter` 直接 **403**（同源 GET 不带 `Origin`，所以只有写操作受影响，表现为"能读会话列表、一建会话/发消息就 403"）。实测：`Origin: http://localhost:5180` → 403；`Origin: http://localhost:5173`（白名单内）→ 通过 CORS。评审侧另加一层去 `Origin` 的本地转发代理完成验证，**未改仓库代码**。建议后续把允许来源改为配置项（换端口/部署都需要），但不作为本轮阻塞项。

## 五、评审方自身缺陷披露（本轮）

1. 首次门禁命令**未注入 `DB_PASSWORD`**（`application-test.yml` 中该变量无默认值）→ 71 个用例里 69 个在加载 `ApplicationContext` 阶段报错（`PSQLException: 用户 "postgres" 密码验证失败`）。更严重的是：我把后台作业的**退出码**当成了 mvn 的退出码（脚本末条语句是输出字符串，作业状态恒为 0），差点把红读成绿。已改为显式 `exit $LASTEXITCODE` 并注入环境变量复跑。
2. 浏览器探针三处缺陷：`auth.json` 带 UTF-8 BOM 导致 `JSON.parse` 失败；用 `document.readyState === "complete"` 判断就绪时 `about:blank` 同样满足（必须同时校验 `location.origin`）；误用 `127.0.0.1:5180` 而 Vite 只绑了 IPv6 `::1`（应用 `localhost`）。
3. 修订 2 第六节的规范条目 codex 未落地，**由评审直接补入**《代码质量规范》Review 清单（新增「响应式写入」一行，含"流式界面必须在浏览器内采样确认中间态可见"的要求）。

## 六、落地缺口（提交前必须补）

- `docs/README.md` 的 modules/ai 文件清单**缺** `AI助手流式与检索深化轮-v1-review` 这一条（其他分区历来成对登记）。索引是唯一指针，缺一条等于本轮评审结论在文档地图上不存在 → 提交前必须补。
- **用例断言过脆（提交前一并修）**：`AiIntegrationTest.sessionsAreIsolatedAndDeletionIsPhysical` 的
  `assertThat(count(ai_call_log WHERE session_id IS NULL)).isEqualTo(logCountBefore)` 拿**全表计数**当基准，只有在"表里所有调用日志恰好都属于本次被删会话"时成立。本轮评审的端到端验证留下了 2 条 `session_id` 非空的日志（真实模型调用产生），该用例立刻变红（`expected: 3 but was: 1`），而代码本身无回归。修法：改为按**本次会话的日志集合**断言——删除前记下该会话的日志条数，删除后断言这些日志**仍然存在**、其 `session_id` 已变为 `NULL`，同时保留"全表总日志数不减少"的断言；不要用全表 `NULL` 计数做基准。
- 若 codex 认为新增的规范条目表述需要调整，改前先与评审确认。

## 七、承接

- 下一轮任务书已下发：`docs/modules/media/内容与媒体轮-v1.md`（媒体底座 + 管理端文件管理 + 动态/文章/头像三处接入）。
- 本轮第七节记录的 SSE 异步派发 403 日志噪声，经所有者决定**并入《内容与媒体轮》**作为附带修复（该任务书第一节第 5 项），修复要求含方案二选一、越权论证与修复前后日志证据，不再单独成轮。
