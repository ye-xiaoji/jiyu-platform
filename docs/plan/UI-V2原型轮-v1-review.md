# UI V2 原型轮 v1 复核记录（评审方，分步复核）

- 轮次：第二阶段 2-2
- 本轮交付方式：**分三步**（1 归档 → 2 方向样张 → 3 全量页面），本文件覆盖**第 1、2 步复核**；第 3 步完成后追加总结论。
- 复核环境：Windows PowerShell 5.1、Node 24、无头 Chrome + CDP、v2 dev server 5177（用执行员已启动的实例）

## 一、第 1 步（归档 v1）—— 通过

| 检查项 | 结果 |
| --- | --- |
| 移动方式 | `git diff -M --stat HEAD` 显示 14 个条目均为 `{旧原型路径 => prototypes/v1}/… | 0` → **纯重命名、零内容改动** ✓ |
| 归档内容未改 | 同上（`| 0` 即无增删）；v1 内重复文件 `main.js`/`vite.config.js` 未被顺手清理 ✓ 符合"归档区只动路径" |
| 旧路径残留 | 全仓（排除 node_modules）检索旧原型路径 = **0 处** ✓ |
| 引用更新范围 | 53 个文件、**58 增 58 删**（逐行 1:1 路径替换）；含根 `README.md`、`app/frontend/README.md`、`docs/design/原型页面与跳转关系-v1.md`、`docs/archive/*`、`docs/rules/正式工程骨架-v1.md`、以及历轮 `*-review.md` |
| 归档区声明 | `prototypes/README.md` 明确"v1/ 只读、禁止在其上继续开发或顺手清理" ✓，并给出两版启动方式与 5177 端口约定 ✓ |

说明：历轮 `*-review.md` 内的路径字样被机械替换为归档路径。评审确认**只替换了路径 token、未改任何结论文字**（1:1 行替换 + 抽样核对），符合规则。

## 二、第 2 步（方向样张）—— 通过

**结构**：`prototypes/v2-1/src/` 下 pages（4 页，每页独立文件）、components（`MediaSlot`/`IconSlot`/`PageHeader`）、`styles/tokens.css`、`data/content.ts`、`assets/icons/*.svg`（6 个本地图标）、`assets/placeholders/manifest.json`；`App.vue` 仅 3.9KB（**未沿用 v1 的 72KB 单文件模式**）✓。

**占位资源体系**（本轮核心）：

| 检查项 | 结果 |
| --- | --- |
| `manifest.json` 合法性 | Node 解析通过，**9 个槽位**，6 个必需字段（slot/label/ratio/recommended/placeholder/replaceWith）**无缺失** ✓ |
| 槽位样例 | `home-hero`(16:9/1440×810)、`brand-hero`(1:1)、`home-product-1..3`(4:3)、`product-hero`(4:3)、`product-detail-1/2`(1:1)、`admin-product-thumb`(1:1)，`replaceWith` 均指向 `public/media/*.webp` ✓ |
| `MediaSlot` 实现 | CSS 几何占位 + 中文用途名 + `槽位名 · 比例`；传入 `src` 即显示真图；`?slots=1` 强制显示徽标 ✓ |
| `IconSlot` | 引用**本地 SVG**，无图标库依赖 ✓ |
| 外部请求 | 4 个页面共 32/27/29/30 次请求，**外部请求 0**（全部 `localhost:5177`）✓ 满足"离线可看" |
| 渲染实测 | `/` 4 槽位（首页主视觉、机械臂、视觉、控制）、`/home-brand` 1 槽位、`/products/1` 3 槽位、`/admin/products` 3 槽位 ✓ |
| `?slots=1` | `/` 徽标数 = 4 ✓ |
| 构建 | `pnpm build`（`vue-tsc -b && vite build`）**exit 0** ✓ |
| 文档 | v2 README 含启动命令、代表页表（**每页标注"v2 相对现状的方向变化"与使用槽位**）、占位说明、**替换真实照片三步** ✓；并诚实声明"全量页面清单将在后续轮铺开" ✓ |
| 依赖 | 未引入新第三方库（vue/vue-router/vite/ts/vue-tsc 均为仓库既有生态）✓ |

**方向样张截图**（评审留存于仓库外，供所有者对照）：

```
E:\projectfamily\web-project\_jiyu-review-tmp\tmp29\shots\home.png
E:\projectfamily\web-project\_jiyu-review-tmp\tmp29\shots\home-brand.png
E:\projectfamily\web-project\_jiyu-review-tmp\tmp29\shots\product-detail.png
E:\projectfamily\web-project\_jiyu-review-tmp\tmp29\shots\admin-product-list.png
```

## 三、发现（3 条，均不阻断第 3 步）

1. **P3：页面传入的 `label` 与 manifest 的 `label` 不一致**——首页三张商品卡页面显示"机械臂/视觉/控制"，而 manifest 写"首页商品卡 1/2/3"；管理端缩略图页面显示"商品"，manifest 写"后台商品缩略图"。
   影响：清单本是"替换真实照片"的唯一依据，两处文字不一致会让人对照时犯疑。
   要求：**让 `MediaSlot` 按 `slot` 从 manifest 取 label**（单一事实源），或把页面 label 与清单对齐；二者取一并在 README 说明。
2. **P2：执行员遗留 dev server**——复核开始时 5177 仍被其 vite 进程占用（任务书要求"结束后确认进程已退出、无监听残留"）。评审已代为关闭；**请在第 3 步结束时自查并报告**。
3. **P3：`package.json` 依赖全部写 `latest`**——虽有 `pnpm-lock.yaml` 锁定，但声明层面不可复现（v1 亦如此，属继承问题）。建议 pin 到与正式前端一致的版本或至少固定大版本。

## 四、评审方自身缺陷披露

1. 首版"归档内容是否一致"的校验用 `git show | Out-String` 与 `Get-Content -Raw` 比对哈希，**行尾/末尾换行差异导致全部误判为"不一致"**；改用 git 自身的重命名判定（`--stat` 里 `| 0`）才是权威口径，也避免了假 finding。
2. 我按路径过滤 `git diff -- prototypes/v1`，导致看不到重命名配对（显示为全部新增），一度以为归档不是纯重命名。
3. 用 PowerShell 5.1 直接 `ConvertFrom-Json` 读 UTF-8 的 `manifest.json` 失败并报解析错误——是编码问题而非文件问题（Node 解析正常）；已改用 Node 校验。

## 五、下一步（2026-09-16 更新：第 3 步暂缓）

1. **第 3 步（铺满全量页面）暂缓**：所有者在看过方向样张后提出先做**风格对照**——保留现有 v2 为 `v2-1`，另出一版 `v2-2`（白/银/黑科技风）对比后再定。避免按未定风格铺 20+ 页造成返工。评审已下发 [UI-V2风格对照轮-v1](UI-V2风格对照轮-v1.md)（轮次 2-2a）。
2. **风格对照轮的硬约束**：两版**只差视觉层**——页面结构、文案、路由、槽位名必须一致；评审会用 CDP 取逐页 `document.body.innerText` 做文本一致性比对，作为对照有效性的门槛。
3. 所有者对比后选定方向 → 再执行原型轮第 3 步（按选定风格铺全量页面），并由评审下发 **2-3 骨架轮**（沿用 [UI-V2骨架轮-v1](UI-V2骨架轮-v1.md) 的放行条件：admin HTML 骨架、首屏资产审计、规范 v2 增量、布局骨架、a11y 基线）。
4. 第三节的 3 条发现（label 与 manifest 不一致、遗留 dev server、依赖写 `latest`）**仍待处理**，请随风格对照轮一并修掉。
