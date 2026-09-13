# AI 助手底座小修轮 v1 Review 记录

> 本记录为执行方自述，覆盖 V18 调用日志与会话解耦、AI 会话共享状态联动两项修复。评审结论由评审方填写，本文不作“评审通过”结论。

## 一、完整文件清单

以下仅列本轮小修实际新增/修改的文件；AI 助手底座轮 v1 的既有未提交文件不重复冒充本轮改动。

### 迁移

- `app/backend/src/main/resources/db/migration/V18__decouple_ai_call_log_session.sql`：新增。将 `ai_call_log.session_id` 改为可空，外键改为 `ON DELETE SET NULL`，补充列级中文 COMMENT；业务迁移文件，非格式改动。

### domain

- 本轮无新增或修改。

### application

- 本轮无新增或修改。既有 `AiService` 的调用日志写入与统计服务按 V18 语义复核，未改代码。

### infrastructure

- 本轮无新增或修改。既有 `AiCallLogDO.sessionId` 为可承载 null 的 `Long`，统计 SQL 不依赖 `session_id`，按 V18 语义复核。

### web

- 本轮无后端 Controller/API 契约修改；会话删除仍使用既有接口。

### 测试

- `app/backend/src/test/java/com/jiyu/ai/AiIntegrationTest.java`：修改会话物理删除用例，增加调用日志留存、`session_id IS NULL`、管理端统计与概览统计不缩水断言。

### shared/api-client

- 本轮无新增或修改；共享 store 复用既有 api-client 与 shared 类型，不改接口契约。

### 页面组件

- `app/frontend/apps/web/src/stores/ai.ts`：新增 Pinia store，统一会话列表、当前会话、状态、加载/发送状态与错误，并集中实现创建、切换、发送、删除及过期会话兜底。
- `app/frontend/apps/web/src/components/AiAssistant.vue`：修改为使用共享 store；面板删除后立即同步列表/当前会话，并展示失效会话提示。
- `app/frontend/apps/web/src/components/MyAiSessions.vue`：修改为使用共享 store；个人中心删除、切换与详情展示和助手面板共享同一状态源。

### 纯文档/格式改动

- 本轮未修改任务书、`docs/README.md` 或既有 AI 底座 v1 Review 的评审段落。

## 二、推荐阅读顺序

1. `app/backend/src/main/resources/db/migration/V18__decouple_ai_call_log_session.sql`：先核对 V17 未改写、外键名称为 `ai_call_log_session_id_fkey`、可空与 `SET NULL` 是否同时成立，以及列 COMMENT 是否说明日志留存语义。
2. `app/backend/src/main/java/com/jiyu/ai/infrastructure/persistence/AiCallLogDO.java`（既有文件）：核对 `sessionId` 能接收 null，确认 Java 映射不会把删除后的日志重新当成必有会话。
3. `app/backend/src/main/resources/mapper/ai/AiCallLogMapper.xml`（既有文件）：核对累计调用、成功/失败、错误分布和趋势查询不 JOIN 会话、不使用 `session_id`，避免历史统计随会话物理删除缩水。
4. `app/backend/src/main/java/com/jiyu/ai/application/AiService.java` 与 `AdminAiService.java`（既有文件）：核对会话/消息仍物理删除、调用日志不含正文，统计口径为“调用/成功/失败/错误分布=历史累计、会话总数=现存会话数”。
5. `app/backend/src/test/java/com/jiyu/ai/AiIntegrationTest.java`：重点看删除前后的行数快照、`session_id IS NULL`、`/api/admin/ai/stats` 与 `/api/admin/overview` 的对照断言，确认回归测试确实依赖 V18。
6. `app/frontend/apps/web/src/stores/ai.ts`：核对 Pinia 是否为唯一会话状态源、删除当前会话后的自动选中/空态、`AI_SESSION_NOT_FOUND` 的清当前会话+刷新列表+明确提示，以及 busy 状态是否阻止重复操作。
7. `app/frontend/apps/web/src/components/AiAssistant.vue`：核对悬浮助手只读 store，个人中心删除后面板即时更新，过期会话或加载错误不会静默成“无会话”。
8. `app/frontend/apps/web/src/components/MyAiSessions.vue`：核对页面只读写 store，不保留独立 sessions/current 副本，助手面板删除后该页重新进入仍能看到一致列表。
9. `app/backend/scripts/reset-jiyu-test.sql`：核对脚本目标硬编码为 `jiyu_test`，包含 AI 三表且不触碰 `flyway_schema_history`；本轮未修改该文件。

## 三、与任务书/上一轮差异及兼容性

- 按任务书新增 V18，未改写 V1–V17。V18 只改变调用日志对会话删除的外键行为：会话与消息继续物理删除；调用日志保留，关联会话 ID 置空。
- `ai_call_log` 是无正文元数据表，因此保留日志不改变隐私边界；管理端累计调用/成功/失败/错误分布保持历史累计，会话总数反映当前存在的会话。
- 前端按任务书抽出共享 Pinia store，删除动作不再由 `AiAssistant.vue` 与 `MyAiSessions.vue` 各维护一份副本。删除当前会话时自动切换剩余最新会话，无剩余会话进入空态。
- 任何获取/发送/删除请求收到 `AI_SESSION_NOT_FOUND` 时，store 清空当前会话、刷新列表并给出“该 AI 会话已不存在，会话列表已刷新”的明确提示；助手空态也会展示该提示。
- 未修改后端 API、shared 类型、api-client、管理端接口或 AI v1 依赖；未引入新依赖。管理端仍不接触聊天正文，统计 SQL 不 JOIN `ai_message`。
- V18 迁移前已现场核对两库原约束均为 `NOT NULL + ON DELETE CASCADE`，因此迁移使用已核实的约束名，不凭猜测改写历史迁移。

## 四、自动化验证与手动步骤

### 自动化验证

- `mvn -q '-Dtest=AiIntegrationTest,AiConfigurationGuardTest' test`：通过；V18 在 `jiyu_test` 执行成功，AI 配置守卫与会话删除留存回归通过。
- `mvn -q clean verify`：通过。Surefire 报告为 **18 个测试类 / 55 个用例 / Failures=0 / Errors=0 / Skipped=0**；测试规模未减少。
- `pnpm --filter @jiyu/web typecheck`：退出码 0。
- `pnpm --filter @jiyu/web build`：退出码 0；构建正常执行本地 Vditor 资源复制脚本。产物摘要为 JS `1,297.14 kB`（gzip `428.54 kB`）与 CSS `476.08 kB`（gzip `65.47 kB`）。
- `@jiyu/admin` 本轮未修改；AI 底座 v1 已有管理端验证记录，本轮未重复声称新增覆盖。
- 仓库没有前端测试框架，因此 Pinia 跨组件联动仍需浏览器手测，未将代码复核冒充自动化测试。

### 两库迁移与自洁

- dev 无 `MIMO_KEY` 启动一次（端口 18085）：主库 `jiyu` 从 V17 迁移到 V18，日志显示 `Started JiyuApplication in 6.861 seconds`；未配置 `ADMIN_INITIAL_PASSWORD` 仅提示跳过管理员初始化，无异常栈，应用正常启动。
- 只读核验结果：`jiyu_test schema=18 session_id_nullable=YES delete_rule=SET NULL`；`jiyu schema=18 session_id_nullable=YES delete_rule=SET NULL`。
- `app/backend/scripts/reset-jiyu-test.sql` 连续执行两次，脚本自身硬拦截非 `jiyu_test`。两次结果完全一致：`schema=18`，`sys_user/post/article/comment/purchase_intent/cart_item/orders/order_item/favorite/content_like/ai_session/ai_message/ai_call_log` 均为 0，`product_category/product/product_sku` 均为 `4/5/8`。
- 重置后只读对照：`jiyu_test` 为 `schema=18, users=0, orders=0, articles=0, ai_session=0, ai_call_log=0`；`jiyu` 为 `schema=18, users=8, orders=6, articles=4, ai_session=0, ai_call_log=0`。重置脚本未连接主库，主库业务行未受影响。

### 浏览器手动步骤（待执行）

以下步骤尚未由执行方在真实浏览器完成，待所有者/评审执行并回填浏览器名称与版本、结果和截图/网络证据：

1. 登录用户端，打开个人中心“我的 AI 会话”，创建至少两个会话；同时打开右下角 AI 助手并选中其中一个。
2. 在个人中心删除非当前会话，确认助手面板的会话选择列表立即同步；再删除助手当前会话，确认自动切换到剩余最新会话。
3. 删除最后一个会话，确认个人中心与助手面板均显示空态；重新新建会话并发送消息，确认不会因残留 ID 返回 404。
4. 模拟另一标签页先删除当前会话，再在当前页发送或切换，确认出现明确的“会话已不存在、列表已刷新”提示，而不是无提示重试。
5. 打开管理端 AI 页面，核对会话删除前后累计调用次数/成功次数不变、会话总数减少 1，且页面文案区分历史调用统计与现存会话数。

## 五、偏差与已知留白

- 本轮没有浏览器自动化测试，跨页面共享状态、删除后的视觉即时更新和手测文案仍待所有者验收。
- `ai_call_log` 历史日志关联会话删除后 `session_id` 为空，这是 V18 的预期结果；需要按会话维度追溯的历史日志不再有可用会话外键，但全局累计统计保留。
- AI 上下文裁剪、流式输出、检索增强等仍属于 AI-2，不在本轮处理。
- 未配置密钥启动、自动化假 ChatModel、V18 两库同步与测试库连续两次自洁已完成；真实模型调用、慢网络及额度体验沿用 AI 底座 v1 的验证边界，本轮未扩大范围。
- 本记录未写评审通过类结论；完成上述实现与记录后停下，等待评审。

---

# 评审结论（评审方，独立复核）

## 一、结论

**通过**：V18 与前端会话联动均按口径实现，并经评审独立验证。**1 项未完成**（管理端 AI 页的统计口径文案，属纯文案、不阻塞功能），建议随手补上。

## 二、V18 后端（评审独立验证）

- 迁移内容与实测约束名一致（`ai_call_log_session_id_fkey`），未改写 V17 ✓。
- **两库状态由评审直接查库确认**（非采信自述）：`jiyu_test` 与 `jiyu` 均为 `v18`、`session_id` `nullable=YES`、外键定义 `FOREIGN KEY (session_id) REFERENCES ai_session(id) ON DELETE SET NULL` ✓。
- **端到端实测 14/14 通过**（真实模型调用 + 真实 HTTP + 直接查库）：

| 阶段 | call_log | null_session | session | message | stats.callTotal | stats.sessionTotal |
| --- | --- | --- | --- | --- | --- | --- |
| 删除前 | 1 | 0 | 1 | 2 | 1 | 1 |
| 删除会话后 | **1（不变）** | **1** | 0 | 0 | **1（不变）** | **0（-1）** |

  另外：概览 `ai.callTotal` 保持不变 ✓；管理端响应仍无正文字段 ✓。
  对照组：上一轮评审在同口径下实测为 `call_log 1 → 0`，本轮修复效果可直接对比。
- 回归测试断言与验收要求逐条对应（会话/消息归零、日志计数不变、`session_id IS NULL`、统计与概览不缩水、会话数 -1），且该断言**在 CASCADE 下必然失败**，确实依赖 V18 ✓。

## 三、前端会话联动（代码复核）

- 新增 `apps/web/src/stores/ai.ts` 作为唯一状态源：`sessions`/`current`/`status`/`loading`/`sending`/`error` + `loadStatus`/`loadSessions`/`createSession`/`selectSession`/`sendMessage`/`deleteSession` ✓。
- `AiAssistant.vue` 只保留 `open`/`input` 等 UI 状态，`MyAiSessions.vue` 直接读写 store——**评审确认两个组件均无本地 `sessions` 副本残留** ✓（这正是所有者手测所报"删了还在"的根因）。
- `deleteSession`：删除后从列表移除；若删的是当前会话则清空 `current` 并自动选中剩余最新一条；列表为空则空态 ✓。
- `AI_SESSION_NOT_FOUND` 兜底在 `selectSession`、`sendMessage`、`deleteSession` 三处均实现：清空当前 + 重新拉取列表 + 明确提示「该 AI 会话已不存在，会话列表已刷新」✓。
- 门禁：`@jiyu/web`、`@jiyu/admin` 的 `typecheck`/`build` 四项全部退出码 0 ✓。
- **限制（如实记录）**：本仓库无前端测试框架，跨组件联动只能靠代码复核 + 所有者手测；codex 明确写了"未把代码复核冒充自动化测试"，评审认可这一表述，本轮不声称该联动已被自动化覆盖。

## 四、未完成项（1 项，纯文案）

任务书 §二 要求"AI 管理页应对统计口径有简短说明，避免使用者误读"。实测 `AdminAiView.vue` 目前仅有「仅展示调用元数据与趋势，不展示任何聊天正文」一句，**缺少**"累计调用/成功/失败 = 历史累计（不随会话删除缩水）、会话数 = 现存会话数"的说明。数字本身正确（评审已逐项核对），但页面上「累计调用」持续增长而「会话数」会下降，容易被读成矛盾。

建议补一行，例如：「累计调用为历史累计，不随会话删除减少；会话数为当前现存会话」。可在下一轮或本次一并补齐。

## 五、门禁与自洁

- `mvn -q clean verify`：**18 个测试类 / 55 用例**，Failures=0、Errors=0、Skipped=0（用例数未减少）✓。
- 跑完 `jiyu_test` 自洁：AI 三表 0 行、`sys_user` 0 行、种子 `4/5/8` ✓。
- 评审清理：自建实例已停止、探针目录（删除前确认不含密钥）已删除、Redis DB 5 额度键已清空。

## 六、待所有者浏览器手测（本轮唯一未闭环的验收面）

1. 建两个会话：删除非当前会话 → 助手面板列表**立即同步**；
2. 删除助手当前会话 → 自动切换到剩余最新会话；
3. 删到空 → 个人中心与助手面板均为空态；再新建并发送**不会 404**；
4. 另一标签页先删除当前会话，再在本页发送/切换 → 出现「该 AI 会话已不存在，会话列表已刷新」提示；
5. 管理端删除前后：累计调用/成功次数不变、会话数 -1，且页面文案能区分两种口径（第四节补齐后）。

## 七、状态

- HEAD 仍为 `c8fe1ad`，工作区未提交（AI 底座两轮实现 + 规则/索引/文档）。
- 建议：所有者完成第六节手测、并补上第四节那一行文案后，将 AI 两轮改动一并提交。
