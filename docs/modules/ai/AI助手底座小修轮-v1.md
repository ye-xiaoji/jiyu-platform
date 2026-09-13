# AI 助手底座小修轮 v1（任务书·评审方下发）

> 依据：① 所有者确认采用方案 1——**调用日志与会话解耦**（日志留存、正文仍物理删除）；② 所有者手测发现——**在个人中心删除 AI 会话后，右下角 AI 助手仍展示该会话**（未联动）。
> 本轮只做这两件事，不做 AI-2 内容。

## 一、本轮范围

### 1. V18 迁移：调用日志与会话解耦

- **新增 V18，不得改写 V17**（V17 已在 `jiyu_test` 与 `jiyu` 执行，改写会因 Flyway 校验和失配导致启动失败）。
- 迁移内容（**以下约束名与状态已由评审在两库实测确认，可直接使用**）：
  1. `ALTER TABLE ai_call_log ALTER COLUMN session_id DROP NOT NULL;`（实测当前 `is_nullable = NO`）
  2. `ALTER TABLE ai_call_log DROP CONSTRAINT ai_call_log_session_id_fkey;`（实测约束名为 `ai_call_log_session_id_fkey`，当前定义 `FOREIGN KEY (session_id) REFERENCES ai_session(id) ON DELETE CASCADE`）
  3. `ALTER TABLE ai_call_log ADD CONSTRAINT ai_call_log_session_id_fkey FOREIGN KEY (session_id) REFERENCES ai_session (id) ON DELETE SET NULL;`
  4. 更新 `ai_call_log.session_id` 的列 `COMMENT`，写明"会话删除后置空，日志留存用于统计"。
- 目标语义：用户删除会话 → `ai_session` 与 `ai_message` **物理删除**（隐私）；`ai_call_log` **留存**且 `session_id` 置空（统计不失真）。
- 代码侧核对（评审已初查，结论如下，实施时复核即可）：
  - `AiCallLogDO.sessionId` 为 `Long`，允许 null ✓；
  - `recordCall` 始终写入当前会话 id ✓；
  - `AiCallLogMapper.xml` 的三个统计查询（`selectStats` / `selectErrorCounts` / `selectTrend`）**不引用 `session_id`**，无隐含非空假设 ✓；
  - 既有 `AiIntegrationTest` 中 `WHERE session_id = ?` 的断言都发生在删除之前，不受 V18 影响 ✓（新增断言请改用"删除后计数不变 + `session_id IS NULL`"）。
- **禁止**把会话或消息改成软删。

### 2. 回归测试：删除会话不影响累计统计

在 `AiIntegrationTest` 扩展或用例内断言（假模型，不联网）：

- 建会话 → 发一条成功消息 → 记录 `callTotal` / `sessionTotal` / `successTotal`；
- 删除该会话后断言：
  - `ai_session`、`ai_message` 归零；
  - **`ai_call_log` 计数不变**，且该行 `session_id IS NULL`；
  - 管理端 `/api/admin/ai/stats`：`callTotal`、`successTotal` **不变**，`sessionTotal` 减 1；
  - 概览 `ai.callTotal` 同口径。
- 交付记录里说明该断言为何依赖 V18（若仍是 CASCADE，删除后 `callTotal` 会减少，断言即失败）。

### 3. 前端：删除会话的状态联动（所有者手测发现）

**根因（评审定位）**：`AiAssistant.vue` 与 `MyAiSessions.vue` 各自维护**独立的本地 `sessions` 状态**，删除只过滤自己那份副本，互不感知。

**指定修法：抽共享 Pinia store 作为唯一状态源**

- 新增 `apps/web/src/stores/ai.ts`，沿用 `stores/auth.ts`、`stores/cart.ts` 的既有约定；至少包含：
  - 状态：`sessions`、`current`（当前会话详情）、`status`（是否已配置 + 剩余额度）、`loading`、`sending`、`error`；
  - 动作：`loadSessions`、`createSession`、`selectSession`、`sendMessage`、`deleteSession`。
- `AiAssistant.vue` 与 `MyAiSessions.vue` **都改为读写该 store**，不得再各自持有独立副本。
- `deleteSession`（store 内统一实现）成功后：
  1. 从 `sessions` 移除该会话；
  2. **若删的是当前会话 → 清空 `current`**，并自动选中剩余列表的最新一条；列表为空则进入"新会话"空态；
  3. 助手面板若处于打开状态，界面**立即反映**，无需用户手动刷新。
- **过期会话兜底**：任何请求返回 `AI_SESSION_NOT_FOUND`（例如在另一标签页/设备已删除）时，清空 `current` + 重新拉取列表 + 明确提示，不得当成网络错误反复重试。
- 不改动后端接口契约；删除仍需二次确认；不得因共享状态产生重复请求或"点了没反应"。

## 二、业务与权限口径

- 会话与消息仍为**物理删除**；只有**不含正文的**调用日志留存，隐私边界不变。
- 管理端仍不得返回聊天正文、不得 JOIN `ai_message`（既有红线，本轮不得触碰）。
- **统计口径要写清并落到文案**：
  - "累计调用/成功/失败/错误分布" = **历史累计**，不随用户删会话缩水；
  - "会话总数" = **现存会话数**。
  - AI 管理页应对此有简短说明，避免使用者误读为矛盾数字。

## 三、数据与迁移约束

- 新增 **V18**；V1–V17 不改不增。
- 验收记录注明 **`jiyu_test` 与 `jiyu` 两库 schema 均为 V18**。
- `reset-jiyu-test.sql` 已含 AI 三表；若 V18 影响清空逻辑需说明，否则本轮无需改动。
- 不新增依赖（前端共享状态用项目已有的 Pinia）。

## 四、验收与测试

1. `mvn -q clean verify`：Failures=0、Errors=0、Skipped=0；测试类与用例数不得减少（当前 **18 类 / 55 用例**）。
2. 自洁：跑完 `jiyu_test` 回基线（脚本输出的 16 张业务表 0 行 + 种子 4/5/8）。
3. 前端 `pnpm --filter @jiyu/web typecheck|build` 退出码 0；`@jiyu/admin` 若未触碰需说明。
   - 说明：本仓库**没有前端测试框架**，因此前端联动只能靠代码复核 + 所有者手测；不得声称已自动化覆盖。
4. 所有者手测（记录浏览器名称与版本）：
   - 个人中心「我的 AI 会话」删除会话 → **右下角助手立即不再展示该会话**；
   - 若删除的正是助手当前打开的会话 → 助手不再显示其内容，应切到剩余最新会话或空态，且发送消息不会 404；
   - 在助手面板内删除 → 个人中心列表刷新后同样不见；
   - 管理端统计：删除前后**累计调用次数不变**、会话数 -1；
   - 未配置提示、额度耗尽提示、加载态等既有行为无回归。

## 五、红线与停点

- 禁止改写 V17；禁止软删会话/消息；禁止让调用日志包含正文；禁止管理端暴露正文。
- 禁止为共享状态引入新依赖（用 Pinia）。
- 禁止顺手做 AI-2 内容（流式、检索增强、顶部导航入口、商品页入口）。
- V18 的外键约束名必须现场查证，不得凭猜测写死。
- 自动化与文档回填后停下等评审，**不自行提交或推送**。
- 本文件即本轮任务书；评审另出 `AI助手底座小修轮-v1-review.md`。