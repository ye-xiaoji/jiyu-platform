# 前端格式与文档收口轮 v1 Review

> 提交：`3c40af8 style(frontend): 统一前端 Prettier 格式基线`（29 文件）+ `2c30c9e docs: 校正原型与迁移版本口径并补收口轮记录`（4 文件）
> `HEAD` == `origin/dev` == `2c30c9e`；工作区干净。
> 评审基线：`b260812`（正式前端迁移最终清理批次 Review）。
> 本批次无数据库迁移、无后端改动，不涉及两库 schema 口径。

## 一、结论

**通过。**

本轮的账面问题全部收口，且两项验收均由评审独立复现：

1. **格式基线**：`pnpm format:check` 由红转绿（原始 30 个告警文件，与交付文档所列一一对应），并已具备作为门禁的条件。格式改动经机械证明**不含任何人工改动、不改变语义**。
2. **文档事实**：根 `README.md` 三处过期事实校正（参考原型 `v1 → v2-3`、`prototypes/` 不被正式前端直接修改、Flyway `V21 → 最新版本（当前 V22）`）；`docs/plan/正式前端迁移差距审计-v1.md` 仅标题下追加一行带日期状态指针、正文时点陈述未改；`docs/README.md` 补索引。

**幂等偏差裁决：接受，不计为缺陷。** 交付文档主动记录"第二次 `pnpm format` 对 `AiAssistant.vue` 仍有变动"，评审独立复现并确认根因为 **Prettier 3.9.6 在 Vue 空白敏感文本节点上的非幂等**：`prettier(HEAD) ≠ 当前`，但 `prettier(prettier(HEAD)) == 当前`，且 `prettier(当前) == 当前`。即最终状态是 Prettier 的不动点（`format:check` 绿），全部输出均由 Prettier 确定产生，**无手工整形**，语义未变。执行者如实记录而非掩盖，处理正确。

未改动业务逻辑、接口/导出签名、路由、可见文案、类名、选择器、token 名与值；未改 `prototypes/**`、`.prettierignore`、`app/backend/**`；未引入依赖、未改锁文件。

## 二、完整文件清单与推荐阅读顺序

### 提交 `3c40af8`（仅格式，29 个有文本差异的文件）

`app/frontend` 下 30 个文件被 Prettier 告警；其中 `packages/theme/tokens.css` 的告警来自工作树 CRLF 行尾（Prettier 改写为 LF 后与 HEAD blob 一致），**不产生 Git 文本差异、未进入提交**，故提交为 29 个文件：

- **app/frontend（根）**：`README.md`（Markdown 表格分隔行补齐短横线）
- **apps/admin**：`index.html`；`src/components/AdminShell.vue`；`src/components/admin/AdminAuthShell.vue`；`src/views/ai/AdminAiView.vue`、`content/AdminContentView.vue`、`home/AdminHomeView.vue`、`intents/AdminPurchaseIntentView.vue`、`login/AdminLoginView.vue`、`login/AdminPasswordChangeView.vue`、`media/AdminMediaView.vue`、`products/AdminProductEditView.vue`、`users/AdminUserListView.vue`
- **apps/web**：`src/components/AiAssistant.vue`、`MyAiSessions.vue`、`SiteFooter.vue`、`auth/AuthShell.vue`、`home/HomeArticleCard.vue`、`home/HomePostCard.vue`、`home/HomeProductCard.vue`；`src/views/auth/AuthView.vue`、`auth/PasswordResetView.vue`、`home/HomeView.vue`
- **packages**：`api-client/src/index.ts`、`shared/src/media.ts`
- **scripts/perf**：`browser-baseline.mjs`、`bundle-baseline.mjs`、`capture-baseline-screens.mjs`、`cdp.mjs`

### 提交 `2c30c9e`（文档与索引，4 个文件）

| 文件 | 变更 |
| --- | --- |
| `README.md` | 仅三处事实：参考原型与开发边界（两处）、Flyway 版本（一处） |
| `docs/plan/正式前端迁移差距审计-v1.md` | 仅标题下 +2 行（带日期状态指针 + 空行），历史正文不改 |
| `docs/README.md` | `plan/` 分区新增本执行记录索引一条 |
| `docs/plan/前端格式与文档收口轮-v1.md` | 本轮执行记录（新增） |

### 推荐阅读顺序

1. `docs/plan/前端格式与文档收口轮-v1.md`：先看第 2 节"格式基线/幂等性/diff 分类"与第 3 节"语义不变证据"——重点是 `tokens.css` 键值、21 个 Vue 的样式规则/声明集合、`.mjs` 语法与导出、TS 标识符契约四类证据。
2. `docs/plan/前端格式与文档收口轮-v1.md` 第 4 节：三处文档事实的核实方法与写入内容（含 Flyway 最大版本 V22 的取证方式）。
3. `README.md`：核对三处事实的新口径与仓库现状是否一致。
4. `docs/plan/正式前端迁移差距审计-v1.md`：确认只多了一行指针、正文时点陈述保留。
5. `app/frontend/.prettierrc.json` + `package.json` 的 `format` / `format:check`：确认门禁脚本与配置口径（本轮未改，作为背景）。
6. 任一改动 `.vue`（如 `apps/web/src/components/AuthShell.vue`）：核对差异只是排版与 CSS 前导零。

## 三、行为差异与兼容影响

- **运行时行为、接口契约、路由、可见文案**：零变化。唯一可讨论的类别是模板排版对**文本节点空白**的影响（见第四节 10 的实测）。
- **格式差异的全部类别**（评审按去空白比对穷举，仅四类，无第五类）：
  1. 补尾逗号（`.ts` / `.mjs` / `.vue` 的 script：`})` → `,})`、`],password:[` → `,],password:[`、`},null,2))` → `,},null,2,),)`）；
  2. 引号规范化 `'` → `"`，且**只发生在文本节点的 mustache 内**（`{{ showNewPassword ? "隐藏" : "显示" }}`），而 `:aria-label="... ? '隐藏新密码' : '显示新密码'"` 这类**属性内正确保留单引号**，不会破坏 HTML 属性引用；
  3. CSS 等价数值的前导零（`.5` → `0.5`、`.8fr`/`.92fr`/`.06em`/`.55` 同理）；
  4. Markdown 表格分隔行补齐短横线。
- **CSS 规则与声明集合不变**：21 个改动 Vue 的 `<style>` 规则集合比对，**规则数零变化**；仅 5 个文件存在文本差异，全部为上述前导零，以及 `HomeView.vue` 中一段被折行的 `linear-gradient(` 产生的一个括号内空格（CSS 语义等价）。
- **`tokens.css`**：**95 条 `--jiyu-*` 声明（`:root` 内 89 条 + `.el-button--primary` 内 6 条）键名与值 before/after 完全一致**；该文件在 Git 层无文本差异。
- **模板排版与渲染外观**：Prettier 默认 `htmlWhitespaceSensitivity: "css"` 会保留内联级元素的渲染外观（diff 中可见 `></select\n><button` 这类"闭合括号下移"构造，正是为避免插入空白）；评审对折行文本节点做了渲染级实测（第四节 10），未发现多余空格。
- **文档口径**：审计文档保持时点快照性质（正文 18 条路由 / `/ai` 无独立路由的陈述保留），仅以指针指向冻结版对照；根 `README.md` 的 Flyway 表述改为"最新版本（当前 V22）"以降低再次漂移的概率。

## 四、独立验证

1. **提交一致性**：`git rev-parse HEAD` == `git rev-parse origin/dev` == `2c30c9e`；工作区干净；`3c40af8` 恰 29 个文件、`2c30c9e` 恰 4 个文件；未跟踪文件仅 1 个（本轮交付文档），仓库内无任务书外新增文件。
2. **门禁（评审实跑，工作目录 `app/frontend`）**：`pnpm format:check` ✅（`All matched files use Prettier code style!`）、`pnpm --filter @jiyu/admin typecheck` ✅、`pnpm --filter @jiyu/admin build` ✅、`pnpm --filter @jiyu/web typecheck` ✅、`pnpm --filter @jiyu/web build` ✅。
3. **决定性判据（评审自建）**：对每个改动文件计算 `prettier(HEAD 内容)` 并与当前内容逐字比对——**29 个文件中 28 个逐字等于 Prettier 单次输出**，证明其改动恰为 Prettier 产物、无人工夹带。
4. **唯一例外被复现并定性**：`apps/web/src/components/AiAssistant.vue` 处 `prettier(HEAD) ≠ 当前`，但 `prettier(prettier(HEAD)) == 当前`；另单独验证 `prettier(当前) == 当前`（stdin 模式与同目录真实文件 `--write` 两种方式均得同一结论）。即该文件是**两轮 Prettier 收敛的不动点**，与执行者记录的 `pass1==pass2: false; pass2==pass3: true` 一致——非手工改动。
5. **去空白逐字比对（评审自建，与 Prettier 无关）**：29 个文件中 13 个去空白后完全一致；其余 16 个的全部差异逐条归入第三节列出的四类，未发现第五类。
6. **`tokens.css` 键值**：95/95 条声明键名与值零差异（评审正则口径，含 `.el-button--primary` 的 6 条）。
7. **`.vue` 样式集合**：21 个改动 Vue，`<style>` 规则数 before/after **0 个文件变化**；规则文本差异 5 处，全部为 CSS 前导零与一处折行空格。
8. **已提交状态复验（消除"审核后又被改动"的盲区）**：在 `b260812 → 2c30c9e` 已提交内容上重跑第 3、5、6、7 项判据，结论与工作区审核时**完全一致**（29 文件、16 个四类规范化、tokens 95/95 零差异、`.vue` 规则数零变化），并在该状态实跑 `format:check` 通过。
9. **文档事实核验**：`app/backend/src/main/resources/db/migration/` 共 22 个迁移、最大版本 V22（`V22__add_post_help_status_and_user_tech_direction.sql`）→ 根 README 修正正确；`prototypes/` 下实有 `v1`/`v2-1`/`v2-2`/`v2-3` → 参考原型指向 v2-3 正确；审计文档 diff 为纯 +2 行、正文未动。
10. **浏览器冒烟（评审自建隔离实例：后端 `18087` → `jiyu_test`，用户端 `5173`、管理端 `5174`，真实 UI 登录 `review_admin` 成功落在 `/`）**：21 组「页面 × 1440/1024/390」——用户端 `/`、`/mall`、`/community` 与管理端 `/`、`/products`、`/content`、`/media`：**横向溢出 0、损坏图片 0、标题均为真实业务标题、已登录管理页均为单一 `.admin-shell`、控制台/异常/日志错误 0**。针对模板折行的专门校验：`/content` 与 `/media` 的 `.filter-note` 在三档下渲染文本与 HEAD 单行原文**逐字一致**（`筛选和分页均由正式接口处理；隐藏不等于物理删除。` / `仅保留类型、关联状态和排序筛选；文件名搜索不在正式接口范围内。`）；用户端首页「AI 助手」浮层未渲染，经核对 `App.vue` 为 `v-if="auth.isAuthenticated && !isAiPage"` 的既有行为，非本轮改动所致。
11. **环境**：评审全程未使用 `8084`（IDE 后端）与 `18084`（此前遗留的隔离后端）；自建的 `18087`/`5173`/`5174` 已在冒烟后停止。

## 五、偏差与留白

- **格式幂等偏差**：接受（理由见第一节）。若后续升级 Prettier 或改动该文件，`AiAssistant.vue` 可能再次出现"重复格式化仍有变动"，属工具已知行为而非仓库缺陷；不建议为此改配置或加工作区。
- **token 计数口径差异**：评审正则口径 95 条，执行者 PostCSS 口径 70 条（两者对"键名与值零变化"的结论一致）。差异来自统计范围（是否计入 `.el-button--primary` 内的元素主题变量、是否去重），不影响结论；如需口径统一可由执行者在记录中补一句说明。
- **未做前后像素 A/B**：执行者与评审均未做（生成前态构建需另起 worktree 并重装依赖），双方都只做"格式来源/语义机械比对 + 改后冒烟"，并已各自如实标注。**本轮的零视觉变化结论强度为"语义等价机械证明 + 渲染文本抽查"，不等价于逐像素一致**；真正需要像素级背书时，应按第四节 10 的实例做法另行构造前态构建。
- **数据覆盖**：`jiyu_test` 的管理内容/媒体/社区列表为空，本轮未写入业务样本，故这些页面的非空卡片、缩略图与关联行排版未覆盖；执行者已如实记录。
- **未执行**：`mvn verify`（本轮无后端改动）；全量路由回归；管理端写操作与清理、支付、上传、AI 模型调用（`MIMO_KEY=not-configured`）。
- **未核实的既有表述**：根 `README.md` 中「PostgreSQL 18」「JDK 21」等环境版本、以及 `docs/plan/阶段二路线图-v2.md` 的轮次状态（仍标"2-2b 为当前轮"）均不属本轮范围，未核实、未改动；若与部署实际不符，建议后续单独收口。
- **本记录只写事实与留白**：通过/返修结论已在第一节给出，结论段落由评审维护。
