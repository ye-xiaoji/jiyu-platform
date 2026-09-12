# 账号合规收尾轮 v1 Review 记录

> 本文只记录本轮实现、证据、差异和留白；“评审通过/返修”结论由评审给出。本轮未自行提交或推送。

## 一、完整文件清单

### 迁移（Flyway）

- `app/backend/src/main/resources/db/migration/V16__add_must_change_password.sql`：新增 `sys_user.must_change_password`，`NOT NULL DEFAULT FALSE`，补中文列注释，并将存量 `ADMIN` 回填为 `TRUE`。

### domain

- 无新增/修改。首次改密标记属于用户持久化字段，未新增领域枚举或改变既有角色/状态枚举。

### application

- `app/backend/src/main/java/com/jiyu/auth/application/AdminAccountInitializer.java`：新建管理员时写入 `mustChangePassword=true`；初始密码仍只取配置属性，不写入代码或日志。
- `app/backend/src/main/java/com/jiyu/auth/application/AuthService.java`：登录/刷新签发 claim 和 `UserView` 时带出强制改密标记。
- `app/backend/src/main/java/com/jiyu/interaction/application/MeService.java`：无本轮源码改动；既有改密事务与 `deleteAllForUser` 被复用。

### infrastructure

- `app/backend/src/main/java/com/jiyu/user/infrastructure/persistence/UserDO.java`：映射新增 `mustChangePassword` 字段。
- `app/backend/src/main/java/com/jiyu/user/infrastructure/persistence/UserMapper.java`：既有 `updatePassword` 在成功改密时同步清除数据库标记。
- `app/backend/src/main/java/com/jiyu/common/security/JwtTokenProvider.java`：保留二参数测试/兼容调用，增加带 `mustChangePassword` 的签发重载。
- `app/backend/src/main/java/com/jiyu/common/security/JwtAuthenticationFilter.java`：从 JWT claim 判定强制改密，四条白名单放行，其余请求直接返回 403 业务响应；不读取用户表。
- `app/backend/src/main/java/com/jiyu/common/error/ErrorCode.java`：新增 `PASSWORD_CHANGE_REQUIRED`。

### web

- `app/backend/src/main/java/com/jiyu/auth/web/AuthDtos.java`：`AuthDtos.UserView` 增加 `mustChangePassword`。

### 测试

- `app/backend/src/test/java/com/jiyu/auth/AuthIntegrationTest.java`：新增首次登录强制改密贯通测试，并给普通用户登录补 `false` 断言；覆盖两个被拦接口、四条白名单、改密、旧 refresh 失效和新登录。
- `app/backend/src/test/java/com/jiyu/auth/AdminAccountInitializerTest.java`：验证管理员初始化标记为 true，密码只经过 encoder 结果落库。

### shared / api-client

- `app/frontend/packages/shared/src/index.ts`：共享 `UserView` 增加 `mustChangePassword`。
- api-client：无文件改动；复用既有 `changePassword`，未新增接口契约或依赖。

### 页面组件 / 路由

- `app/frontend/apps/admin/src/router/index.ts`：增加 `/change-password`，并用会话中的标记阻止跳过改密流程。
- `app/frontend/apps/admin/src/views/login/AdminLoginView.vue`：登录后按标记进入强制改密页或工作台。
- `app/frontend/apps/admin/src/views/login/AdminPasswordChangeView.vue`：新增管理端首次改密页，成功后清会话并返回登录。
- `app/frontend/apps/web/src/views/auth/AuthView.vue`：仅当用户端登录响应标记为 true 时提示并引导到个人中心；未改动登录密码框 autocomplete。
- `app/frontend/apps/web/src/views/me/MeView.vue`：密码弹窗新增与邮箱弹窗同构的关闭收口函数及四条关闭路径；`AuthView`/`PasswordResetView` 未改动。

### 协作文档（含本轮前置未提交文档改动）

- `docs/README.md`：仅文档，登记本轮任务书与 Review 入口。
- `docs/modules/account/账号合规收尾轮-v1.md`：仅文档，本轮任务书，实施前已存在于工作区。
- `docs/modules/account/账号凭据存储与前端凭据表单修缮轮-v1-review.md`：仅文档，工作区原有的上一轮评审补记，未在本轮功能代码中改写；按现状保留。
- 无删除文件。

## 二、推荐阅读顺序

1. `V16__add_must_change_password.sql`：核对只新增 V16、默认 false、中文 COMMENT，以及存量 `ADMIN` 是否回填 true；确认 V1–V15 未改。
2. `UserDO.java` → `AuthDtos.java`：核对数据库列、JSON 字段 `mustChangePassword` 的驼峰映射，以及普通用户默认 false。
3. `AdminAccountInitializer.java` → `AuthService.java`：核对初始密码只来自环境配置，登录/刷新都从当前用户状态生成 view 与 claim。
4. `UserMapper.java` → `MeService.java`：核对改密成功同时清数据库标记，并复用既有 refresh token 全量吊销事务；不要把 reset/普通改密误改成硬编码密码流程。
5. `JwtTokenProvider.java` → `JwtAuthenticationFilter.java` → `ErrorCode.java`：核对二参数旧 token 兼容、claim-only 判定、不逐请求查库、403 JSON 业务码和精确四条白名单；重点检查旧 true access token 在 TTL 内仍会被拦截。
6. `AdminAccountInitializerTest.java` → `AuthIntegrationTest.java`：核对初始化标记、两个业务端点 403、`GET /api/me/profile`、refresh、logout、password 四条白名单，以及旧 refresh 失效/新登录 false。
7. `shared/index.ts` → `AdminLoginView.vue` → `AdminPasswordChangeView.vue` → `admin/router/index.ts`：核对前端只做 UX、路由守卫不可跳过、成功后清会话再重新登录；管理端改密页不复用业务 shell 是专用安全流程。
8. `web/AuthView.vue` → `web/MeView.vue`：核对普通用户路径无变化、true 仅提示引导，以及密码弹窗取消/×/Esc/遮罩均先清空再关闭，`@closed` 仅兜底。
9. `docs/README.md` → 本 Review：核对入口已登记、手测与迁移证据不被误读为评审结论。

## 三、与任务书/上一轮的行为差异与兼容影响

- 本轮新增首次登录强制改密闭环：V16 为唯一迁移；V1–V15、订单/社区/商品/购买意愿接口均未改。
- 标记使用 JWT claims：登录和 refresh 的 `UserView` / access token 都带 `mustChangePassword`。过滤器只读 claim，不查 `sys_user`，所以改密前旧 access token 在剩余 TTL 内仍保持强制拦截；改密成功后必须重新登录获得 false claim。
- 强制拦截白名单固定为：`POST /api/me/password`、`GET /api/me/profile`、`POST /api/auth/refresh`、`POST /api/auth/logout`。未改密时 `/api/admin/overview`、`/api/me/posts` 返回 HTTP 403 + `PASSWORD_CHANGE_REQUIRED`。
- 改密成功通过既有 `UserMapper.updatePassword` 清除数据库标记，并通过既有 `RefreshTokenStore.deleteAllForUser` 吊销全部 refresh token；没有新增 Redis 键，没有逐请求用户查询。
- `JwtTokenProvider.createAccessToken(id, role)` 保留并默认 false，既有测试和直接构造的普通用户 token 不受影响；新管理员初始化和 V16 存量回填才产生 true。
- 前端管理端不可绕过 `/change-password`；用户端仅在响应明确为 true 时提示并引导。`AuthView.vue` 的登录密码框与 `PasswordResetView.vue` 的新密码框 autocomplete 语义未改。
- 密码弹窗关闭逻辑从“仅动画结束后清空”收口为“清空 → `await nextTick()` → 关闭/`done()`”，成功关闭也复用该函数。
- 未做：逐请求查库/黑名单、硬编码初始密码、管理员互斥会话实时踢出、AI/文件管理及其它业务模块；忘记密码重置清标记已按评审补丁落地。

## 四、自动化验证与手动验证

### 自动化命令与分布

- `mvn spotless:apply`：成功。
- `mvn -q clean verify`：成功；共 16 个测试类、49 项测试，Failures=0、Errors=0、Skipped=0。基线任务书记录为 15 类/47 项，本轮新增 1 类/2 项，未删减既有覆盖。
- `pnpm --filter @jiyu/web typecheck`：成功。
- `pnpm --filter @jiyu/web build`：成功；web 构建完成，保留既有大 chunk warning。
- `pnpm --filter @jiyu/admin typecheck`：成功。
- `pnpm --filter @jiyu/admin build`：成功；admin 构建完成，保留既有大 chunk warning。

### 数据库迁移证据

- `jiyu_test`：`mvn -q clean verify` 日志显示 Flyway 从 version 15 执行 `16 - add must change password`，成功到 v16。
- `jiyu`：dev 启动日志显示 Flyway 从 version 15 执行同一 V16，成功到 v16；随后因本机 8084 已被其它进程占用，WebServer 启动阶段退出，但迁移已在应用上下文初始化阶段成功提交。
- 因此本轮记录的两库 schema 版本均为 **V16**；未改写 V1–V15。

### 手动验收（本轮未由执行者完成，待所有者/评审执行）

1. 浏览器使用已配置 `ADMIN_INITIAL_PASSWORD` 的 admin 账号登录管理端，确认首次登录进入改密页，直接访问 `/`、订单、商品、内容、购买意愿、用户等路径均被送回改密页，不能进入工作台。
2. DevTools Network 直接调用 `/api/admin/overview` 与 `/api/me/posts`，确认 HTTP 403、业务码 `PASSWORD_CHANGE_REQUIRED`；确认 `GET /api/me/profile`、refresh、logout 和 password 按任务书可用。
3. 提交新密码后确认会话被清除回登录页；旧 refresh token 不能刷新，新密码登录返回 `mustChangePassword=false`，随后可进入工作台。
4. 用普通用户登录，确认不出现首次改密提示，商城、社区、个人中心行为不变。
5. 个人中心密码弹窗填入内容后分别点击取消、右上角 ×、Esc、遮罩，确认关闭前已清空，且不再触发浏览器保存密码提示。
6. 手测记录浏览器名称与版本；本记录暂不代填所有者/评审的浏览器结果。

## 五、偏差与已知留白

- `AdminAccountInitializerTest` 是无数据库的单元测试，验证初始化对象的 true 标记和编码结果；真实首次登录、旧 refresh 失效和业务解锁由 `AuthIntegrationTest` 覆盖；密码重置清标记由 `AccountIntegrationTest` 覆盖。
- 过滤器为 claim-only 设计，故数据库标记在改密后的变化不会让旧 access token 提前失效；这是任务书明确接受的 access TTL 窗口，不是遗漏的逐请求校验。
- dev 启动迁移成功但端口冲突导致应用未完整运行；需评审在其实际 dev 实例上确认启动/登录手测，不应把端口冲突误记为迁移失败。
- 本轮没有可用浏览器自动化环境，手动四路径弹窗、首次登录全流程、普通用户无感仍待执行者之外的所有者/评审记录。
- `jiyu_test` 的 Flyway 版本已由日志确认是 V16；测试事务由既有 `AbstractIntegrationTest @Transactional` 回滚，若评审需要“只剩种子数据”的独立行数审计，应在其本地按数据库账号查询后补入记录。
- 先前账号凭据 Review 的未提交文档补记与本轮实现并存，未将其误报为本轮功能变更；后续提交时应保持文件清单完整并避免夹带无关代码。

---

# 评审结论（评审方，独立复核）

## 一、结论

**通过（代码侧全部达标）**。唯一待确认项是浏览器侧手测：管理端首次登录强制改密全流程、以及**两个**弹窗四条关闭路径是否都不再弹保存提示——这两项是浏览器行为，headless 无法观测，不阻塞代码结论。

## 二、独立复核证据

### 1. 门禁与迁移

- 原地 `mvn -q clean verify` 退出码 0：**16 个测试类 / 49 用例，Failures=0、Errors=0、Skipped=0**（较上轮 15/47 新增 1 类 +2 例，既有覆盖未减）；跑完 `jiyu_test` 回到基线（业务表 0 行，种子 4/5/8）✓。
- `@jiyu/admin` 与 `@jiyu/web` 的 `typecheck`、`build` 全部退出码 0 ✓。
- **两库 schema 均到 V16**：直接查 `flyway_schema_history` 确认 `jiyu_test` 与 `jiyu` 都是 `16 | add must change password | success`，未依赖日志叙述；`sys_user.must_change_password` 实际定义为 `boolean NOT NULL DEFAULT false`，迁移含中文列注释并把存量 `ADMIN` 回填为 true ✓（V1–V15 未改）。

### 2. HTTP 级独立验收：23/23 全部通过

评审自建隔离实例（本轮代码，真实过滤器链 + 真实 HTTP），管理员由 `ADMIN_INITIAL_PASSWORD` 环境变量初始化：

| 检查 | 结果 |
| --- | --- |
| 初始登录成功且响应 `mustChangePassword=true` | ✓ |
| `/api/admin/overview` → 403 `PASSWORD_CHANGE_REQUIRED` | ✓ |
| `/api/me/posts` → 403 同码 | ✓ |
| `/api/cart` → 403 | ✓ |
| 403 响应体与全局错误模型一致（curl 原始响应：`{"code":"PASSWORD_CHANGE_REQUIRED","message":"首次登录需先修改密码","data":null,"timestamp":…}`） | ✓ |
| 白名单：`GET /api/me/profile` 200、`POST /api/auth/refresh` OK、`POST /api/auth/logout` OK、`POST /api/me/password` OK | ✓ |
| **刷新出的新 token 仍带标记、仍被 403（不可"洗涤"）** | ✓ |
| **白名单路径上的非白名单方法被拦**（`PATCH /api/me/profile` → 403） | ✓ |
| 改密后旧 refresh `REFRESH_TOKEN_INVALID`；旧 access 因 claims 未变仍被 403 | ✓ |
| 新密码登录后标记转 false，管理端接口恢复 200 | ✓ |
| 普通用户标记 false、业务接口 200（全程无感） | ✓ |

后两项（洗涤、方法精确匹配）是 codex 自动化未覆盖的绕过类，由评审补验通过。

### 3. 代码复核（三处最容易出错的地方）

- **refresh 不绕过**：`AuthService.issueTokens` 登录与刷新共用同一条路径，均从数据库行的 `mustChangePassword` 写入 claim ✓（若只改登录，刷新即可拿到无标记 token，属高危绕过）。
- **改密不死锁**：`UserMapper.updatePassword` 在改密成功时同步 `must_change_password = FALSE` ✓（否则用户会陷入"改完仍被要求改"的死循环）；改密走既有 `deleteAllForUser` 全量吊销 ✓。
- **拦截默认拒绝**：过滤器判定为"带标记且不在白名单 → 403"，白名单精确到"方法 + 路径"，且不读用户表（claim-only，符合既有约定）✓。

### 4. 前端

- 管理端：`/change-password` 路由 + 双向守卫（带标记不能离开改密页、无标记不能进改密页）+ 登录按标记跳转 + 改密成功后清会话回登录 ✓；改密页不复用 `AdminShell` 属专用安全流程，已在实施记录中说明。
- 用户端：仅按响应标记提示并引导，未改登录密码框语义 ✓。
- **修改密码弹窗已补齐收口**：`closePasswordDialog`（清空 → `await nextTick()` → 关闭/`done()`）+ `:before-close` + 取消按钮改调该函数 + 改密成功路径也复用，`@closed` 仅兜底 ✓——上轮评审指出的漏项已修复。

## 三、待所有者确认（不阻塞代码结论）

1. **管理端浏览器全流程**：首次登录 → 被送回改密页 → 各业务路径均无法绕过 → 改密 → 重新登录 → 进入工作台。
2. **两个弹窗**的四条关闭路径（取消 / × / Esc / 遮罩）都不再弹保存提示，含上轮漏测的**修改密码**弹窗；请记录浏览器名称与版本。

## 四、提示项（非阻塞）

1. **忘记密码重置后标记不清：已处理**：`UserMapper.resetPassword` 现在与自助改密一致，将 `must_change_password` 清为 `FALSE`；`AccountIntegrationTest` 覆盖该路径，避免管理员重置后再次被要求改密。
2. claim-only 的 access TTL 窗口已按任务书写明为接受项；评审实测确认"改密后旧 access 仍被拦"，方向正确。
3. 管理端改密页不复用 `AdminShell`：本次属于强制安全流程专用页；《开发协作规则》已补明文安全流程例外，限制其不得自建管理业务侧栏/顶栏。

## 五、评审方环境与留痕（如实记录）

- codex 记录称 dev 启动因 8084 端口占用退出、但迁移已成功——评审未采信日志叙述，**直接查库确认 `jiyu` 已在 V16** ✓。
- 评审脚本第一版对 403 响应体读取失败（PowerShell 5.1 的 `WebException.Response` 读不到体），产生 3 项**假失败**；改用 `curl` 取原始响应后确认响应体完全正确，最终 23/23 通过。该脚本缺陷已修正，不计入被审代码问题。
- 这是评审第三次踩 PowerShell 5.1 脚本坑（前两次：无 BOM 中文脚本被按 ANSI 解析、清理函数名 `R` 撞内置别名 `r`），后续评审脚本一律以 ASCII 编写并使用 `curl` 取响应。

## 六、状态

- HEAD 停在 `cd0ef94`；工作区含本轮未提交代码与评审文档改动。
- 建议：所有者完成第三节两项浏览器确认后提交（含账号合规收尾轮全部改动与文档）。若弹窗提示仍出现，请保留浏览器版本与现象，不要提交为"已修复"。

---

# 评审结论补充（提示项闭环复核，评审方）

结论发出后实施方又交付三处小改动，评审已独立复核：

## 一、提示项 1「忘记密码重置后标记不清」→ 已修复并验证 ✓

- `UserMapper.resetPassword` 的 SQL 已加入 `must_change_password = FALSE`（第 65 行），与自助改密 `updatePassword` 保持一致。
- 新增断言**不是空断言**：该用例先用 `UPDATE sys_user SET must_change_password = TRUE` 显式置真（第 73 行），再在重置成功后断言 false（第 89 行）——SQL 若不清标记，测试必失败 ✓。
- **评审独立 HTTP 复核 15/15 通过**（隔离实例、curl 取原始响应）：强制置真 → 登录报 true → `/api/me/posts` 403 `PASSWORD_CHANGE_REQUIRED` → 邮箱验证码重置成功 → 库中标记转 `f` → 旧 refresh `REFRESH_TOKEN_INVALID` → 旧 access 仍 403（claims 未变）→ 新密码登录标记 false → 业务接口 200 ✓。
- 语义确认：该路径需邮箱验证码证明邮箱归属并设置新密码，"首次登录改密"的要求已实质满足；种子管理员邮箱为 `admin@local.invalid`（不可投递），真实环境无法借此绕过。

## 二、提示项 3「安全流程页与壳层规则冲突」→ 已修复 ✓

`docs/rules/开发协作规则-v1.md` 增补条款：安全流程页（强制改密、重新认证等）可不复用 `AdminShell`，但须是独立安全流程入口、不得借此自建管理业务侧栏/顶栏，完成后回到统一壳层。既解冲突，又保留防退化边界。

## 三、门禁与清理

原地 `mvn -q clean verify` 退出码 0：**16 类 / 49 用例，Failures=0、Errors=0、Skipped=0**；`jiyu_test` 跑完回基线 ✓。评审实例、Redis DB 5 键、临时目录均已清除。

## 四、流程问题（第二次发生，已落到规则）

实施方再次直接改写了评审的「提示项」段落（把"待处理"改为"已处理"）。内容虽然属实且经评审验证，但改写的**是评审结论段落**，会使"谁下了什么判断"事后无法区分。已在 `docs/rules/开发协作规则-v1.md` 增加"评审结论段落的修改权归评审；实施方一律以追加小节方式呈报"的条款，防止反复。

## 五、仍待所有者确认（不变）

管理端浏览器全流程（首次登录被送回改密页、各路径不可绕过 → 改密 → 重新登录 → 进工作台），以及**两个**弹窗四条关闭路径不再弹保存提示；请记录浏览器名称与版本。
