# 账号凭据存储与前端凭据表单修缮轮 v1 Review 记录

> 本记录只陈述本轮实现、验证和留白，不写“评审通过/返修”结论；结论由评审给出。

## 一、完整文件清单

以下按迁移 → domain → application → infrastructure → web → 测试 → shared/api-client → 页面组件分组，列出本轮凭据存储与表单修缮涉及的变更文件。本轮以前的账号闭环文件仍由《账号与个人中心闭环轮-v1-review》记录，本轮未改写其业务行为。

### 1. 迁移（Flyway）

- 无文件变更：不新增迁移，不修改 V1–V15；Redis 键切换不使用数据库或 Redis 迁移脚本。

### 2. domain

- `app/backend/src/main/java/com/jiyu/auth/domain/CodePurpose.java`：为四种验证码用途增加稳定的小写蛇形 Redis 键片段；用途枚举本身及业务调用语义不变。

### 3. application

- 无文件变更：验证码 TTL、冷却、失败次数、刷新令牌 TTL 和会话吊销编排保持上一轮实现。

### 4. infrastructure

- `app/backend/src/main/java/com/jiyu/auth/infrastructure/storage/AuthRedisKeys.java`：新增认证域 Redis 键名门面；统一 `jiyu:auth:*` 前缀、用途键片段、邮箱/令牌 SHA-256 定长化。
- `app/backend/src/main/java/com/jiyu/auth/infrastructure/storage/RedisStringStore.java`：新增 Redis 字符串/集合操作门面；写入操作均要求显式正 TTL，不向业务存储暴露 `opsForXxx()`。
- `app/backend/src/main/java/com/jiyu/auth/infrastructure/storage/RedisVerificationCodeStore.java`：改为依赖 `RedisStringStore` 与 `AuthRedisKeys`，保持验证码、失败次数和冷却的 TTL/删除行为。
- `app/backend/src/main/java/com/jiyu/auth/infrastructure/storage/RedisRefreshTokenStore.java`：改为依赖门面与集中键名，保持 token 单删、用户索引、按用户全删和索引 TTL 行为。

### 5. web

- 无文件变更：本轮不增接口、不改错误码、不改权限和响应契约。

### 6. 测试

- `app/backend/src/test/java/com/jiyu/interaction/InteractionIntegrationTest.java`：改密用例增加用例级正向对照——改密前真实 refresh 成功并轮换，改密后轮换出的旧 token 必须返回 `REFRESH_TOKEN_INVALID`。
- `app/backend/src/test/java/com/jiyu/auth/infrastructure/storage/AuthRedisKeysTest.java`：校验应用前缀、全小写用途片段、SHA-256 64 位 hex、邮箱/令牌不入键。

### 7. 前端 shared / api-client

- 无文件变更：本轮不改共享类型和 API client。

### 8. 页面/组件

- `app/frontend/apps/web/src/views/me/MeView.vue`：修改邮箱/修改密码弹窗的表单关闭时清空敏感字段；确认身份密码和新邮箱改为 `autocomplete="off"`，新邮箱使用 `type="text"` + `inputmode="email"`；新密码继续使用既有 `new-password`。
- `app/frontend/apps/web/package.json`：将 `element-plus` 从 `latest` 固定为 `^2.14.5`，不升级解析版本；lockfile 保持不变。

### 9. 交付文档与规则（仅文档）

- `docs/rules/代码质量规范-v1.md`：新增 4.6 缓存与 Redis 约定、Review 清单和默认约束块 Redis 条款，纯文档改动。
- `docs/README.md`：登记本轮 Review 文档，纯索引改动。
- `docs/modules/account/账号凭据存储与前端凭据表单修缮轮-v1.md`：本轮任务书，纯文档文件。
- `docs/modules/account/账号凭据存储与前端凭据表单修缮轮-v1-review.md`：本文件，纯文档文件。

本轮没有删除文件，没有修改 `prototypes/v1/`，没有新增依赖，没有改动 `AuthView.vue` 或 `PasswordResetView.vue` 的正确 autocomplete 语义。

## 二、推荐阅读顺序

1. 无迁移文件 + 任务书：先确认 V1–V15、接口、TTL 数值和业务语义均不变，Redis 旧键失配是已确认接受的切换代价。
2. `CodePurpose.java`：核对四个用途到 `register`、`verify_email`、`change_email`、`reset_password` 的稳定映射，禁止在调用处直接拼枚举名。
3. `AuthRedisKeys.java`：核对所有认证键的 `jiyu:auth:` 前缀、全小写、邮箱/令牌只出现 64 位 SHA-256；风险点是键名属于接口，改名会影响线上存量数据。
4. `RedisStringStore.java`：核对 `set`、`incrementAndExpire`、`addToSet` 都在写入前校验正 TTL，且门面没有 `opsForXxx()`；风险点是不能从业务层绕过 TTL 或默认序列化器。
5. `RedisVerificationCodeStore.java`：核对 code/attempts/cooldown 三类键分别使用同一用途和哈希邮箱，验证码 10 分钟、冷却 60 秒和失败次数语义未变。
6. `RedisRefreshTokenStore.java`：核对 token 键哈希化、per-user 索引的增删、索引与 token 数据键 TTL 一致，以及按用户吊销仍清理全部 token。
7. `InteractionIntegrationTest.java`、`AuthRedisKeysTest.java`：先看改密前刷新成功并轮换、改密后旧 token 失效，再看键名契约回归；风险点是不能只有“改密成功”而没有会话吊销保护。
8. `MeView.vue`：核对两个安全弹窗的 autocomplete、关闭清空和成功后既有跳转；确认登录页/注册页/重置页语义没有被顺手改变。
9. `package.json` 与 lockfile：核对 Element Plus 仅固定声明范围、未发生版本升级；依赖安装时需关注 lockfile 与声明范围的包管理器一致性。
10. 规则与本 Review：最后核对 Redis 键名/TTL/门面三条可打回项，以及浏览器和 Redis 实测留白是否如实记录。

## 三、与任务书/上一轮的行为差异与兼容影响

- Redis 生产键由旧的 `auth:*` 切换为 `jiyu:auth:*`；验证码用途改为小写蛇形，邮箱和 refresh token 改为 SHA-256 64 位 hex。值结构、TTL 数值和存取流程不变。
- 本轮不做旧键双读或迁移。切换后旧验证码和现有 refresh token 会失配并自然过期；任务书已确认开发数据可接受该代价。
- `RedisStringStore` 是唯一 Redis 操作入口，业务存储不再注入 `StringRedisTemplate`，没有改变 Spring 默认序列化器。
- 代码键名中不出现邮箱、令牌、姓名等 PII；`refresh:user:{userId}` 中仅使用内部数字 ID。当前删除用户全部 token 的操作仍沿用既有集合读取后批量删除语义，没有新增跨键事务承诺。
- 改密测试新增的是用例级正向对照：先验证改密前旧 refresh token 可刷新且已轮换，再验证改密成功后轮换 token 失效；原有错误密码、弱密码、成功改密和旧密码失效断言保留。
- 修改邮箱和修改密码弹窗关闭时清空敏感输入，确认身份字段不再给浏览器密码管理器提供登录凭据信号；真正登录、注册和重置密码表单语义不变。
- `element-plus` 仅从 `latest` 改为 `^2.14.5` 声明，lockfile 未改，已安装解析版本仍为 2.14.5；本轮不执行依赖升级。
- 明确不做：数据库迁移、Redis 旧键兼容、接口/错误码改动、Redis 黑名单、真实邮件发送、AuthView/PasswordResetView 语义改造。

## 四、自动化验证

### 命令与结果

- `mvn -q spotless:apply`：通过。
- `mvn -q clean verify`：通过；15 个测试类、47 项测试，`Failures=0`、`Errors=0`、`Skipped=0`。分布为：`AccountIntegrationTest` 5、`AdminUserIntegrationTest` 3、`AuthIntegrationTest` 5、`AuthRedisKeysTest` 1、`CartIntegrationTest` 2、`GlobalExceptionHandlerTest` 5、`AdminContentIntegrationTest` 2、`CommunityIntegrationTest` 4、`PurchaseIntentIntegrationTest` 4、`InteractionIntegrationTest` 3、`AdminOrderIntegrationTest` 3、`OrderIntegrationTest` 5、`AdminProductIntegrationTest` 2、`ProductIntegrationTest` 1、`UserMapperIntegrationTest` 2。
- `mvn -q spotless:check`：通过。
- `pnpm --filter @jiyu/web typecheck`：通过。
- `pnpm --filter @jiyu/web build`：通过；Element Plus 实际构建解析版本为 2.14.5，仅保留仓库既有大 chunk warning。
- `git diff --check`：通过。

### 手动验证步骤与结果

以下步骤本轮未由执行环境完成，待所有者/评审在可观察浏览器和 Redis 的环境中执行并回填：

1. 隔离 Redis 实例执行注册发码和登录，使用 `redis-cli --scan --pattern 'jiyu:auth:*'`；逐键用 `TTL` 检查验证码、attempts、cooldown、refresh token 数据键和用户索引均有正 TTL，输出不得含明文邮箱/令牌。
2. 修改邮箱弹窗填入当前密码后，分别点击取消、右上角 ×、Esc；确认浏览器没有保存密码提示，发送验证码后也不出现。
3. 修改密码弹窗重复上述三种关闭方式；确认旧密码字段、新密码字段和确认字段在关闭后清空，浏览器提示不出现。
4. 登录页、注册页、忘记密码页回归：登录仍为 `current-password`，注册/重置仍为 `new-password`，不因本轮改造失去原有密码管理器能力。
5. 手测我的评论、修改邮箱、忘记密码；改密成功后用另一设备/旧 refresh token 刷新，确认被拒绝；此项接口行为已有自动化覆盖。

## 五、偏差与已知留白

- 浏览器“保存密码”提示取决于浏览器版本和密码管理器策略，本轮未取得真实浏览器版本证据；最终是否完全消除必须由评审手测记录，若仍出现需保留组合与版本信息，不得静默宣称解决。
- 自动化测试使用 `test` profile 的内存存储，不会产生生产 Redis 键；`AuthRedisKeysTest` 覆盖键名规则，但没有替代 Redis 服务中的真实 TTL/集合行为验证。
- `RedisStringStore` 保留了现有 `increment` 后 `expire`、集合 `add` 后 `expire` 的操作顺序，未引入 Lua 或多命令原子性升级；本轮目标是行为等价封装，不扩展并发语义。
- Redis 键切换没有旧键双读，部署后现有开发会话和验证码需重新建立；这是任务书明确接受的兼容影响。
- `element-plus` 的 package.json 声明已固定，但按任务书保持 pnpm lockfile 不变；若后续 CI 强制 frozen lockfile 校验，应由评审单独决定是否仅同步 importer specifier，不在本轮越界修改。

本记录完成后停下等待评审，不自行提交或推送。

---

# 评审结论（评审方，独立复核）

## 一、结论

**有条件通过**：代码侧三项改造全部达标并通过独立复核；**唯一未闭环项是浏览器"保存密码"提示是否真的消失——它只能由所有者在自己浏览器上确认**（headless 看不到浏览器 UI）。该项不阻塞代码合入判断，但在所有者确认前不得宣称"已解决"。

## 二、Redis 键名与 TTL 证据（评审方自建环境实测，即 codex 留白中无法自证的那项）

方法：评审方隔离实例（本轮代码，`dev` profile 走 **Redis 真实现**，`jiyu_test` + **Redis DB 5**）。因本机无 `redis-cli`，评审用 RESP 协议直连 6379 执行 `KEYS` 与 `TTL`。数据由真实接口流程产生：注册 → 故意用错验证码 → 邮箱验证 → 忘记密码发码 → 登录。

实测结果（10 个键）：

| 检查项 | 结果 |
| --- | --- |
| 前缀 | 10/10 全部 `jiyu:auth:` ✓ |
| 用途片段 | 小写蛇形（`verify_email`、`reset_password`），无大写枚举名 ✓ |
| 邮箱/令牌 | 均 64 位小写 hex；**输出中不含明文邮箱** ✓ |
| 键种类齐全 | `code` / `attempts` / `cooldown` / `refresh:token` / `refresh:user` 五类全部出现 ✓ |
| 每个键的 TTL | 全部为正 ✓ |
| 行为等价 | 验证码 TTL 599s（≈10 分钟）、冷却 59s（≈60 秒）、刷新令牌 604799s（≈7 天），与改造前数值一致 ✓ |
| 索引与数据键 TTL 一致 | `refresh:user:434` 与 `refresh:token:1671c8…` 均为 604799 ✓（落实规范 4.6 第 4 条） |
| 旧命名空间 | 应用已不再写入 `auth:*`；DB 5 中残留的两条旧键经核对是评审方上轮探测留下的，已由评审清理 ✓ |
| 新键名下行为 | 改密成功后旧 refresh token → `REFRESH_TOKEN_INVALID` ✓ |

## 三、其余复核证据

1. **门禁**：原地 `mvn -q clean verify` 退出码 0——**15 个测试类 / 47 用例，Failures=0、Errors=0、Skipped=0**（较上轮 46 例 +`AuthRedisKeysTest`）；跑完 `jiyu_test` 回到基线（业务表 0 行，种子 4/5/8）✓。前端 `typecheck`、`build` 均退出码 0。
2. **代码复核**：
   - `AuthRedisKeys` 的邮箱归一化（trim + `Locale.ROOT` 小写）与 `UserAccountService.normalizeEmail` 一致，不会出现"存的键与查的键不一致"；
   - `RedisStringStore` 只暴露 9 个操作，`set`/`incrementAndExpire`/`addToSet` 均先校验正 TTL（拒绝 null/0/负数），**没有任何 `opsForXxx()` 出口**；
   - 两个 Redis store 的语义逐条比对与改造前一致，包括 `membersOfSet` 可能返回 null 的兜底（`deleteAllForUser`）与"索引键与 token 键同 TTL"。
3. **前端语义边界**：`AuthView` 登录 `current-password`、注册 `new-password` 未被动；`PasswordResetView` 仍 `new-password`；只把两个安全弹窗的"确认身份"字段改 `off`，新邮箱降级为 `type="text" + inputmode="email"`，并加 `@closed` 清空。`element-plus` 固定为 `^2.14.5`，lockfile 未改、未升级。
4. **测试质量**：改密用例的正向对照**顺序自洽**——先 `POST /api/auth/refresh` 断言 `OK` 并轮换出新 token，再改密，最后断言轮换出的 token 失效。这正好排除了"refresh 通路整体坏掉也会让断言通过"的假阳性，是本轮最值得肯定的一处。

## 四、原先的唯一未闭环项：浏览器"保存密码"提示（所有者已手测，仍未消除 → 已下发修订 1）

**所有者手测结果（已回填）**：

| 弹窗 | 情形 | 结果 |
| --- | --- | --- |
| 修改邮箱 | 打开即取消（密码框为空） | 不弹 |
| 修改邮箱 | 填当前密码 → 点「发送验证码」→ 取消 | **仍弹** |
| 修改密码 | 打开即取消（全空） | 不弹 |
| 修改密码 | 填入新密码 → 取消 | **仍弹** |

**判定**：触发条件是"**关闭那一刻字段里有值**"，即浏览器"已填写的密码表单消失/隐藏 = 提交成功"的启发式；与 `autocomplete` 信号无关（上一版拆信号的改动方向正确，需保留）。

**评审方口径更正（这是评审的问题）**：任务书原文写的"关闭时清空敏感输入（`@closed`）"**时序错误**——`closed` 在关闭动画结束后才触发，浏览器在隐藏那一刻已经看到带值的密码框。已核对 Element Plus 2.14.5 源码：`beforeClose(done)` 在开始关闭前调用、`close` 在关闭开始时 emit、`closed` 在动画结束后 emit；且 `v-model = false` 直连**会绕过** `before-close`。

**处置**：已在任务书中追加「修订 1：弹窗关闭时序」，要求收敛为"**先清空 → `await nextTick()` → 再关闭**"，并让「取消 / 右上角 × / Esc / 遮罩」四条路径全部走同一收口函数，`@closed` 仅作兜底；同时给出兜底阶梯（密码框 type 切换 / 去掉真 `<form>` 语义 / 隐藏前置 readonly 并清空）与 8 项实测验收入口。

**状态更新（修订 1 实现后，评审复核）**：

- 提交 `cd0ef94 fix: 完善账号凭据存储与表单安全`（41 文件 / +1979 行）已包含修订 1 的实现。
- **修改邮箱弹窗：已按修订 1 收口 ✓**——`:before-close="closeEmailDialog"`，「取消」按钮改调 `closeEmailDialog()`，函数内为"清空 password/code → `await nextTick()` → 关闭"，`@closed="clearEmailForm"` 保留作兜底。
- **修改密码弹窗：未收口 ✗（评审发现）**——仍只有 `@closed="clearPasswordForm"`（动画结束后才清空），且「取消」按钮直接 `passwordDialog = false`，绕过任何关闭前清空。按修订 1 的"四条路径都要走收口函数"与验收表第 4–6 项（填入新密码后取消/×/Esc），**该弹窗与修订前的行为一致，仍可能弹保存提示**。所有者报告"测试通过"时若只覆盖了修改邮箱场景，此项尚需确认；未确认前不得视为通过。
- 门禁复核（提交后原地执行）：`mvn -q clean verify` 退出码 0；`pnpm --filter @jiyu/web typecheck`、`build` 退出码 0；工作区干净。

## 五、提示项（非阻塞）

1. `RedisStringStore` 是无条件 `@Component`，测试 profile 也会创建它（含一个用不到的 `StringRedisTemplate`）。不影响功能，若想更干净可加 `@Profile("!test")`。
2. 键名切换无兼容层，旧键仅自然过期；本轮已确认接受。**规范已写明"键名一旦上线即视为接口"**，后续再改键名须按数据迁移处理。
3. 评审方过程记录（如实留痕）：本轮评审脚本两次自伤——中文脚本被 PowerShell 5.1 按 ANSI 解析导致语法错误；清理函数命名为 `R` 撞上内置别名 `r`（`Invoke-History`）导致首次清理未真正执行。两处均已修正并重跑，最终结论基于修正后的实测。

## 六、状态与下一步

- 全部改动仍未提交：HEAD 停在 `48dee7a`。
- 下一步：codex 按任务书「修订 1」实现关闭时序修正 → 所有者按 8 项验收表在真实浏览器复测并记录版本 → 消除后连同账号闭环轮一起提交。若走完兜底阶梯仍会弹提示，则不要提交为"已修复"，改为记录为已知留白并另开小修。
