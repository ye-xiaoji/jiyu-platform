# 收尾与演示轮 v1 Review 记录

## 一、完整文件清单

### 迁移（Flyway）

- 无迁移文件新增或修改；V1–V21 保持不动，两库目标版本仍为 V21。

### domain

- 无 domain 文件变更。

### application

- 无 application 文件变更。

### infrastructure

- `app/backend/src/main/java/com/jiyu/media/application/MediaService.java`：R3 嗅探改读文件头、引用/孤立扫描批量化、空文件错误码。
- `app/backend/src/main/java/com/jiyu/media/infrastructure/persistence/MediaFileMapper.java`：新增批量引用与上传者查询。
- `app/backend/src/main/java/com/jiyu/media/infrastructure/persistence/MediaReferenceRow.java`：增加批量结果的媒体 ID。
- `app/backend/src/main/java/com/jiyu/media/infrastructure/persistence/MediaOwnerRow.java`：新增批量上传者查询结果（非迁移）。

### web（后端）

- `app/backend/src/main/java/com/jiyu/common/error/ErrorCode.java`：新增 `MEDIA_EMPTY_FILE`。
- `app/backend/src/main/java/com/jiyu/common/web/GlobalExceptionHandler.java`：本轮无改动；既有 Multipart 超限映射保持 `MEDIA_TOO_LARGE`。
- `app/backend/src/main/resources/application.yml`：本轮无改动；Multipart 上限为 60MB，应用层按图片 5MB/视频 50MB 再校验。

### 测试

- `app/backend/src/test/java/com/jiyu/media/MediaIntegrationTest.java`：新增空文件业务码与零残留断言；既有 Range、引用边界、孤立清理和路径穿越回归保持。
- `app/backend/src/test/java/com/jiyu/common/web/GlobalExceptionHandlerTest.java`：本轮无改动；既有超限处理器断言保持。

### shared/api-client

- 无文件变更。

### 页面组件/构建配置

- `app/frontend/apps/web/src/router/index.ts`：路由组件改为路由级懒加载。
- `app/frontend/apps/admin/src/router/index.ts`：管理端路由组件改为路由级懒加载。
- `app/frontend/apps/web/vite.config.ts`：新增 Vue 全家桶、Element Plus、Vditor 手动分包。
- `app/frontend/apps/admin/vite.config.ts`：新增 Vue 全家桶、Element Plus 手动分包。
- `.env.example`：新增，仅占位配置。
- `.gitignore`：既有本地媒体与环境文件忽略规则保持；本轮未新增规则。
- `README.md`：新增快速开始（仅文档）。
- `docs/README.md`：登记运行手册、演示动线及本 Review（仅文档）。
- `docs/modules/ops/运行手册-v1.md`：新增运行手册（仅文档）。
- `docs/modules/ops/演示动线-v1.md`：新增演示剧本（仅文档）。

## 二、推荐阅读顺序

1. `docs/modules/ops/运行手册-v1.md`：先核对依赖、数据库 profile、环境变量和“后端必须从 `app/backend` 启动”的媒体路径契约。
2. `.env.example`、`app/backend/src/main/resources/application.yml`、`application-dev.yml`：核对占位值、默认端口、CORS/媒体绝对地址和未配置 AI 的启动语义。
3. `app/backend/src/main/java/com/jiyu/media/application/MediaService.java`：核对文件头读取、类型上限、失败清理、批量引用和 24 小时孤立宽限期。
4. `MediaFileMapper.java`、`MediaReferenceRow.java`、`MediaOwnerRow.java`：核对数字边界匹配、批量引用结果携带 `mediaId`、上传者查询不触碰 AI 正文表。
5. `ErrorCode.java`、`GlobalExceptionHandler.java`：核对空文件与超限是业务码 HTTP 200，不把 Multipart 限制落到 500。
6. `MediaIntegrationTest.java`、`GlobalExceptionHandlerTest.java`：核对 Range 畸形负例、前缀冲突、引用删除保护、孤立清理、路径穿越、空文件和残留文件断言。
7. `app/frontend/apps/web/src/router/index.ts`、`apps/admin/src/router/index.ts`：核对首屏/业务页路由懒加载与管理端安全路由。
8. 两个 `vite.config.ts`：核对 manual chunks 的分组以及构建警告是否来自真实超大业务/编辑器包。
9. `演示动线-v1.md`：最后按商城→动态→文章→AI→个人中心→管理端文件清理走浏览器验收，逐项查看失败证据位置。

## 三、与任务书/上一轮差异与兼容影响

- 运行交付新增运行手册、演示动线和占位 `.env.example`；根 README 只放短版快速开始，详细口径集中在运行手册。
- Media R3 已落地：`sniffMime` 只读最多 32 字节文件头；媒体管理列表从每行 `countReferences + selectReferences + selectOwnerUsername` 的 3N 查询，改为每页固定的活动媒体 + 批量引用 + 批量上传者查询（无引用/无上传者时跳过对应空批次）；孤立统计/清理也复用批量引用扫描。
- 空文件改用 `MEDIA_EMPTY_FILE`，正常上传、超限、伪装扩展名和失败零残留语义不变。
- Spring Multipart 的配置采用 `max-file-size: 60MB`、`max-request-size: 60MB`，应用层继续执行图片 5MB/视频 50MB。任务书文字同时写“max-file-size 5MB”和“给 50MB 视频留余量”，两者在 Spring 中冲突；若设为 5MB，合法 50MB 视频会在应用层之前被拒绝。本轮选择 60MB，确保框架只作为总保护，类型上限由 `jiyu.media.image-max-size/video-max-size` 执行。
- 前后端业务行为不变；前端仅增加路由懒加载和手动分包，媒体管理批量查询不改变 DTO 结构；V1–V21、共享类型和 API client 未改。
- 明确不做：标签、个人资料技术方向、AI 行为/权限模型、迁移新增、CDN 替代本地 Vditor、演示文档中硬编码真实账号口令。

## 四、自动化验证与手动验证

### 自动化命令与结果

以下为执行员本轮记录；完整 clean verify 与前端构建在本节保留原始命令/退出码，最终以评审独立复跑为准。

| 命令 | 结果/分布 |
| --- | --- |
| `mvn spotless:apply`（`app/backend`） | 退出码 0；格式化本轮 6 个 Java 文件。 |
| `mvn -q -Dtest=MediaIntegrationTest,GlobalExceptionHandlerTest test` | 首次因本机 Maven 仓库临时文件权限拒绝退出码 1；调整为可写权限后重跑退出码 0，媒体 13 项、异常处理 6 项均通过。 |
| `mvn -q clean verify` | 退出码 0；Surefire `classes=19 tests=87 failures=0 errors=0 skipped=0`。 |
| `pnpm --filter @jiyu/web typecheck` | 退出码 0。 |
| `pnpm --filter @jiyu/web build` | 退出码 0；1749 modules transformed，无 >500kB chunk 警告。 |
| `pnpm --filter @jiyu/admin typecheck` | 退出码 0。 |
| `pnpm --filter @jiyu/admin build` | 退出码 0；1691 modules transformed，无 >500kB chunk 警告。 |

### 手动验证

本轮尚未执行真实浏览器演示，状态均为“待评审手测”：

- 运行手册依赖、建库、V21 双库版本、`.env.example` 跟踪/`.env` 忽略：待执行。
- 商城下单、模拟支付：待执行。
- 动态 9 图、视频拖动进度、点赞评论：待执行。
- 文章封面、工具栏本地上传正文图片、详情 `naturalWidth > 0`：待执行。
- AI 流式逐字回答与引用：待执行；真实密钥不写入记录。
- 头像即时保存刷新、我的内容/收藏：待执行。
- 管理端内容/商品/订单/用户/购买意愿/文件管理及孤立清理预览：待执行。

## 五、偏差与已知留白

- 定向测试首次受到本机 Maven 临时文件权限阻断，随后在可写权限下重跑通过；全量门禁也已在同一环境通过。
- 任务书要求“补针对性用例（大文件嗅探只读文件头、批量查询和分页结果一致）”；本轮保留并扩展了媒体集成负例，但未加入内存/字节读取量的专门测试，也未加入 SQL 查询计数断言。代码核查与现有分页/引用结果回归覆盖了行为，查询次数需评审通过 SQL 日志或 datasource 统计独立确认。
- 构建体积对比表和首屏关键资源合计必须以实际 `dist` 构建产物补录；当前记录不以未生成的本地 dist 猜测数字。
- 浏览器演示尚未执行，尤其是文章正文图片上传、管理端关联链接新标签实际落点、视频拖动、AI SSE 日志五项，均待评审按演示动线独立核验。
- `sniffMime` 已只读文件头，但图片解码仍由 `ImageIO` 读取图片内容，不能把“嗅探只读 32 字节”误读成“所有图片处理都只读 32 字节”。
- `max-file-size` 采用 60MB 是为解决任务书内部冲突的明确实施取舍；若评审坚持字面 5MB，需要先重新确定 50MB 视频的上传契约再改配置。

## 六、执行员补充证据（2026-09-15）

### 环境文件忽略规则

在本轮文件入索引后执行：

```text
git check-ignore -q .env.example  -> exit 1（未被忽略，允许跟踪）
git check-ignore -q .env          -> exit 0（被忽略）
git ls-files .env.example         -> .env.example
```

`.env.example` 只有明显占位值，没有真实密钥；`.env` 继续由根 `.gitignore` 的 `.env*` 规则忽略。

### 构建体积与分包实测

| 应用 | 分包前基线（任务书记录） | 分包后 `dist` 实测 | 最大 JS chunk | 首屏关键资源合计 |
| --- | --- | --- | --- | --- |
| web | 5.9MB / 41 文件；JS 约 1.30MB + 291kB | 6,109,112B / 158 文件（5.83MiB，含 3,743,299B 的本地 `vditor/dist/js/lute/lute.min.js`） | `vendor-vditor` 291,133B；最大业务 chunk 127,535B | `index.html` 直接引用的 76 个 assets 合计 1,489,308B |
| admin | 1.5MB / 3 文件；JS 约 1.12MB | 1,577,806B / 104 文件（1.50MiB） | 最大 JS 99,113B（`element-plus-date-picker`） | `index.html` 直接引用的 76 个 assets 合计 1,473,809B |

分包后两个应用的 build 均未输出 “chunks larger than 500 kB” 警告。Vue/Vue Router/Pinia、Element Plus 组件和 Vditor 已分组；Vditor 的 `lute.min.js` 是 public 静态运行时，不计入 JS bundle，但计入完整 `dist` 总量。体积未通过调大阈值隐藏；Element Plus CSS 约 359,988B，仍作为全局主题资源加载，这是现有全量 Element Plus 样式导入的结果。

### 后端门禁与双库记录

```text
mvn -q clean verify
Process exited with code 0
```

Surefire 汇总：`classes=19 tests=87 failures=0 errors=0 skipped=0`。日志中 `jiyu_test` 为 PostgreSQL 18.6，Flyway `Successfully validated 21 migrations`，`Current version ...: 21`，未新增或改写迁移。本机 PATH 没有 `psql.exe`，因此本轮未能从命令行直接采集主库 `jiyu` 的版本和种子行数；主库版本与测试库版本的独立确认仍待评审环境补采样，不能将测试库日志冒充双库证据。

### R3 清账核对

- 嗅探路径由 `Files.readAllBytes(file)` 改为 `readHeader(file, 32)`，仅读取魔数所需文件头；WebP 尺寸兜底同样只读取头部。图片解码仍由 `ImageIO` 按格式读取，这是尺寸解析而非 MIME 嗅探。
- 管理端列表由原先每媒体 `countReferences + selectReferences + selectOwnerUsername` 的 3 次查询，改为活动媒体 1 次、所有引用 1 次、去重上传者 1 次，页面每页固定最多 3 次查询；孤立预览/清理复用活动媒体 + 批量引用两次查询，不再按行查询。分页行为测试仍返回正确 `PageResult`，但未引入 SQL 计数器，查询次数证据以 Mapper 调用结构和代码核查为准。
- 空文件现返回 `MEDIA_EMPTY_FILE`；新增集成断言确认失败前后媒体目录普通文件数不变。

### 前端手测状态

浏览器内六组动线尚未由执行员代替评审执行，均保持“待评审手测”，包括动态 9 图、视频拖动、文章封面与正文图片、头像刷新、AI 流式引用以及管理端文件管理的筛选/预览/清理。后端新增/既有媒体负例已由全量自动化覆盖：13 个媒体测试 0/0/0，包含空文件、超限、畸形 Range、数字前缀冲突、引用保护、24 小时宽限清理、路径穿越和失败无残留。

---

# 评审结论（评审方，独立复核）

## 一、结论

**通过。** 运行手册、演示动线、构建分包与 R3 清账均达标；另有 **4 条文档/配置一致性小问题**建议随手修（均不阻断）。

## 二、核对结果（逐项留证）

**构建与体积**（评审独立重跑）

- `@jiyu/web` build `exit 0`、typecheck `exit 0`；`@jiyu/admin` build `exit 0`、typecheck `exit 0`；
- 两个应用的 build 输出中**不再出现** `chunks larger than 500 kB` ✓；
- 实测 `dist` 与执行员表格**逐位一致**：web `6,109,112B / 158 文件`（= 5,966KB；含静态 `vditor/dist/js/lute/lute.min.js` 3,656KB）、admin `1,577,806B / 104 文件`（= 1,541KB）；最大 JS chunk web `vendor-vditor` 284KB、admin `element-plus-date-picker` 97KB，与报告一致 ✓；
- 「首屏关键资源合计 1.49MB / 1.47MB」这一行**评审未独立复核**（口径是 index.html 直接引用的 assets 合计），按执行员数据记账。

**双库版本（补上执行员缺的采样）**：`jiyu` 与 `jiyu_test` 均 **V21** ✓（执行员因本机 PATH 无 `psql.exe` 未能采样，已在报告里声明，未拿测试库冒充双库）。

**R3 清账**：`MediaService.readHeader(file, 32)` 取代 `Files.readAllBytes` ✓（WebP 尺寸兜底同样走头部）；`MediaFileMapper` 新增 `selectReferencesByMediaIds(List)` 与 `selectOwnerUsernames(List)` 批量查询 ✓（每页固定 ≤3 次，不再按行）；0 字节文件 → `MEDIA_EMPTY_FILE` ✓（两处调用）。

**索引**：`docs/README.md` 的 `modules/ops` 分区含任务书 + Review + 运行手册 + 演示动线四条，**无断链** ✓（含上轮我预留的任务书条目）。

**演示动线第 1 组（下单与模拟支付）——评审实测通过**（此前各轮从未验过这条链路）：

| 步骤 | 结果 |
| --- | --- |
| 商品列表 | `total=4`，取到在售商品 |
| 商品详情 | `recommended=False`；库存只暴露 **`stockLevel=SUFFICIENT`**，无精确数字 ✓ |
| SKU | `id=6`，`stockLevel=SUFFICIENT` ✓ |
| 加购 | `OK count=1`，购物车 `items=1` ✓ |
| 下单 | `OK id=1 status=PENDING_PAYMENT` ✓ |
| **幂等** | 同一 `idempotencyKey` 再次下单 → 返回**同一 id=1** ✓ |
| 模拟支付 | `OK status=PAID` + `paidAt` ✓ |
| 支付后不可重复支付/取消 | 再支付被拒、取消 → `ORDER_STATE_INVALID` ✓ |
| 订单详情 | `status=PAID`、`items=1` 且为**下单快照**标题 ✓ |

**其余五组**：本轮未重跑，依据前几轮已完成的**真实浏览器**证据（动态 9 图上限与第 10 张拦截、视频真实解码并拖动 + 浏览器 3 次 `206`、文章封面与正文插图、AI 流式逐字 + 引用、头像"上传→保存→刷新仍生效"、管理端六页与孤立清理先预览后确认）。这是跨轮证据复用，**不冒充本轮新证据**；如需一次性完整走查，可另发起一轮。

## 三、需要修的小问题（3 条，均不阻断；原第 4 条已撤回，见下）

1. **根 README 与运行手册口径冲突**：README「快速开始」第 3 步写"复制 `.env.example` 为本地环境配置，填入数据库、JWT、管理员"，会让人以为应用会读 `.env`；而运行手册 §3 已正确说明"Spring Boot 不会自动加载 `.env`"。评审核实：`pom.xml` 无 dotenv 依赖、`application-dev.yml` 也没有 `spring.config.import` → **手册对、README 需要改**（补一句"并把变量导入 shell/IDE 运行配置"）。
2. **`.env.example` 与手册的 `JIYU_MEDIA_ROOT=app/backend/var/media` 自相矛盾**：该值与"必须在 `app/backend` 目录下启动"冲突——相对路径按进程工作目录解析，照抄会生成 `app/backend/app/backend/var/media`。应改成 `var/media`（与启动目录一致）或绝对路径示例。
3. ~~**`ORDER_STATE_INVALID` 口径**：支付后重复支付返回 `VALIDATION_ERROR`，而取消返回 `ORDER_STATE_INVALID`；建议统一为后者。~~ **【评审已撤回，此条为评审误报】** 复测（同一次会话、同一订单）：
   - `Invoke-RestMethod` 正常 JSON → `ORDER_STATE_INVALID`
   - `curl -d "@file"` 正常 JSON → `ORDER_STATE_INVALID`
   - **`curl -d '{"mockResult":"SUCCESS"}'` 内联 JSON → `VALIDATION_ERROR`（评审上次用的写法）**
   - 取消（对照）→ `ORDER_STATE_INVALID`

   即：产品口径**本来就统一**，是评审用 PowerShell 5.1 调 `curl.exe` 传内联 JSON 时引号被吞、请求体未解析，才产生 `VALIDATION_ERROR`。执行员回填第 3 点的结论正确，本条撤回。
4. **运行手册 §5 一句不精确**：文中说复位后"没有管理员账号，须重新准备"，实际**重启后端**时 `AdminAccountInitializer` 会用 `ADMIN_INITIAL_PASSWORD` 重建 admin（本会话多次实测到该初始化日志）。建议补一句"重启后端即按初始化配置重建"，避免读者误以为要手工插库。

## 四、评审方自身缺陷披露（本轮）

- **误报了一条 finding（最严重的一处）**：第 3 条"重复支付返回 `VALIDATION_ERROR`"是**假结论**，根因是我用 `curl.exe -d '{"mockResult":"SUCCESS"}'` 在 Windows PowerShell 5.1 里传内联 JSON —— 引号被吞导致请求体非法，服务端在参数校验阶段就拒了，根本没走到状态机。改用 `-d "@file"` 与 `Invoke-RestMethod` 复测后，重复支付与取消**都是** `ORDER_STATE_INVALID`。代价是执行员为一条不存在的缺陷写了回填说明。教训有两条，已加入自查口径：① 在 PS 5.1 里**禁止**用内联 JSON 调 `curl.exe`，一律 `-d "@file"` 或 `Invoke-RestMethod`；② **任何要写进 Review 的 finding，必须用第二种独立方式复现一次**再落笔。
- 演示动线走查脚本首轮整跑失败，原因是**我自己的两处脚本 bug**：`$pid` 是 PowerShell 保留变量（我拿它当商品 id 用，赋值直接失败）、以及"复制密码哈希造账号"发生在改密**之前**导致密码不匹配。修正变量名与顺序后一次通过；未把脚本问题误报成产品缺陷。
- 控制台输出的中文是 PS 5.1 按 ANSI 读 UTF-8 响应所致，非产品问题（已在历轮披露同类坑）。

## 五、下一步建议

1. 上面 3 条小修可**随下一轮一起提交**（无需单独成轮）；评审已复核执行员的三处修改与我的建议逐字对应 ✓；第 4 条（`ORDER_STATE_INVALID`）由评审撤回，无需改动；
2. 下一轮候选：**个人资料「技术方向」**（PRD §5.6 明确要求、当前缺实现）——需新增 V22 迁移 + 个人中心编辑/展示（可选接入 AI 上下文）；若所有者更看重演示效果，也可改排「演示数据种子 + 录屏脚本」；
3. 本轮的 `docs/modules/ops/*` 与根 README 后续如再改动，记得同步索引（本轮已核对无断链）。

## 六、评审建议收口（执行员，2026-09-15）

1. 根 README 快速开始第 3 步已明确：`.env.example` 只是填写模板，变量必须导入 shell/IDE 运行配置，Spring Boot 不会自动读取 `.env`。
2. `.env.example` 与运行手册的 `JIYU_MEDIA_ROOT` 示例已统一为 `var/media`；该相对路径配合从 `app/backend` 启动时解析为 `app/backend/var/media`，也可改用绝对路径。
3. 支付状态码已核对为统一口径：`OrderService.pay` 的非 `PENDING_PAYMENT` 分支通过 `ensurePending` 返回 `ORDER_STATE_INVALID`，现有重复支付回归断言与取消断言均为该码；本次无需重复改业务代码。
4. 复位说明已补充：脚本清空 `sys_user` 后，配置了 `ADMIN_INITIAL_PASSWORD` 的后端重启会由 `AdminAccountInitializer` 按初始化配置重建管理员；未重启或未配置初始密码时仍不能登录。未记录任何实际密码。
