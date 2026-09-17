# UI V2 批次 3 交接单 v1（评审方下发）

> **这是什么**：2-2c 批次 3（动效与一致性收尾）的开工交接单，给**新会话的执行员**用。
> 上一轮执行员（ZCode）做到一半额度耗尽中断，本文件把"已完成、半成品、不可重做、待办、验证口径、红线"一次性写清，避免新会话重复勘察或误删成果。
> **本文件由评审方维护，执行员只读，不要修改。** 你的执行报告写进 `docs/plan/UI-V2原型打磨轮-v1-review.md` 的**文件末尾**。

---

## 一、开工必读（按顺序）

1. 本文件 —— 状态快照与待办
2. `docs/plan/UI-V2原型打磨轮-v1.md` —— 2-2c 任务书；批次 3 看 §五 动效参数表、§八 验收、§十 红线、§十一 素材策略
3. `docs/plan/UI-V2原型打磨轮-v1-review.md` —— 所有标题带"（评审方…）"的段落是评审结论，就是工单；文件末尾追加你的执行报告
4. `prototypes/v2-1/README.md` —— 素材清单、可达性矩阵、批次说明
5. `docs/rules/开发协作规则-v1.md`、`docs/rules/代码质量规范-v1.md`

---

## 二、状态快照（评审方已实测核对，无需重新勘察）

### 2.1 版本状态

| 项 | 事实 |
| --- | --- |
| `HEAD` | `d3c60a1` |
| `709d184` | ZCode：批次 2 内容定稿 + P1 consult-button 真接线 + 评审文档入库 —— **已核实，属实** |
| `d3c60a1` | ZCode：商品详情双价格统一 + README 口径修正 + 订单分页与样张 CTA 接线 —— **已核实，属实**（顶部价格已绑 `displayPrice`；`OrdersPage` 分页"2/→"已 `disabled` 且带 `aria-label`；`HomeBrandPage` CTA 已改 `RouterLink → /community`；README 第 95/111/148 行口径已改对） |
| 工作区 | 4 个未提交条目（ZCode 起的批次 3 基建，见 2.2） |
| 门禁 | `pnpm typecheck` exit 0、`pnpm build` exit 0（在 `prototypes/v2-1` 下） |
| 依赖 | 未新增，`package.json` 与 `pnpm-lock.yaml` 零 diff |

### 2.2 批次 3 半成品：基建造好了，**效果为零**

已存在的基建（在其基础上继续，**不要推倒重建**）：

- `prototypes/v2-1/src/main.ts`：已 `import './styles/motion.css'`
- `prototypes/v2-1/src/styles/tokens.css`：末尾已加 `--motion-duration-*`、`--motion-ease-out`、`--reveal-distance`、`--reveal-stagger`、`--lift-distance`、`--typing-interval`、`--count-duration`、`--header-height`、`--header-height-compact`、`--header-scroll-threshold`、`--gradient-hero/cta/ai`
- `prototypes/v2-1/src/styles/motion.css`：`.reveal` / `.reveal--in` / `.motion-list--out` / `.motion-list--enter` / `.typing-cursor` / `.hover-lift`，含 `prefers-reduced-motion` 双分支
- `prototypes/v2-1/src/composables/motion.ts`：`useReveal(routeKey)`、`useListFade()`、`prefersReducedMotion()`

实测**接线量为零**：

| 检查 | 实测 |
| --- | --- |
| `useReveal` 被调用 | **0**（只在 `motion.ts` 定义，`App.vue` 未 import） |
| `.vue` 模板里使用 `.reveal` / `.hover-lift` | **0** |
| `--gradient-*` 使用处 | **0**（只有 token 定义） |
| `--header-height*` 使用处 | **0**（导航滚动收紧未实现） |
| `typing-cursor` / `motion-list--` 使用处 | **0** |
| 用户可见效果 | 与批次 2 相同 |

### 2.3 需要修正的实测数字（ZCode 写下的已过时）

- 死按钮：全站 **90 个 `<button>` 中 50 个**既无绑定也未 `disabled`（用户端 19、管理端 31）。README 第 148 行现写的"53（23/30）"是 ZCode 修订单分页之前的数——**以你自己实测为准并更新该行**。
- 导航高度：`App.vue` 实况 `.global-header { min-height: 76px }`；任务书 §五 写的"72→56px"中 72 是名义值，**按真实 76→56px 实现**，并在报告里写明实际数值。

---

## 三、不可重做清单（做了就是浪费额度、且可能破坏已验证成果）

1. `709d184`、`d3c60a1` 两个提交的成果：**不回退、不改写、不重做**。
2. P1（`.consult-button` → 悬浮 AI 面板）已真接线并通过运行时验证，**不要重新设计**。
3. 批次 2 的内容已全部实测通过（11 类商城分类、分页与排序、SKU 联动与置灰、动态 7 形态、论坛 8 领域与搜索空态、首页候选 1/2/3、去紫），**不要重做**。
4. ZCode 的动效基建（tokens / motion.css / composables）参数与任务书 §五 一致，**在其上接线即可**。

---

## 四、待办

### 任务 A：把动效真正接上（B3 / H3 / H4）

严格按任务书 §五 参数，不自创更花的效果：

| 场景 | 参数 |
| --- | --- |
| 区块进入视口 | 位移 12–16px、400–500ms、`ease-out`、只播一次、`IntersectionObserver`、同屏 stagger 80–120ms |
| 卡片 hover | 抬升 2–4px、150–200ms，缩放不超过 1.02 |
| 顶部导航滚动 | 76→56px + 背景实心化、200ms、滚动超 24px 触发 |
| 数字指标（管理端） | 滚动到目标值 600ms、只播一次 |
| AI 对话 | 打字机每 18–24ms 一字 + 光标闪烁；面板开合 200ms 淡入位移（`/ai` 页与右下悬浮面板都要） |
| 图片/视频占位 | 懒加载淡入 200ms，保留比例防 CLS |
| 筛选/分页切换 | 列表淡入淡出 180ms，不整页闪（接商城与论坛的筛选/分页） |
| 全部动效 | 必须响应 `prefers-reduced-motion: reduce`：关位移与缩放，只保留透明度 |

美化约束：渐变仅首屏 hero、主 CTA、AI 面板头部，用 `--gradient-*`；禁止大面积彩色渐变；页面内不许写死色值，新增取值一律先进 `tokens.css`。

**工程风险（必须处理，评审方已识别）**：`motion.css` 中 `.reveal` 基础态是 `opacity: 0`，而 `useReveal` 目前只在 `onMounted` 与路由变化后的 `nextTick` 扫一次。懒加载路由的 DOM 若晚于该次扫描出现，这些区块会**永久 `opacity: 0`，用户直接看不到内容**。请改为稳健做法（扫描时机覆盖异步组件挂载完成，或用 `MutationObserver` 补扫），并逐页运行时证明"没有区块停在 `opacity: 0`"。

### 任务 B：死按钮清零（H2 / H6）

现状 50 个（用户端 19 / 管理端 31）。用户端优先：

- `ProductDetailPage`：数量 `−/＋`、加入购物车、收藏商品
- `CartPage`：数量 `−/＋`、移除商品
- `MePage`：编辑资料、撤回 ×2
- `PostDetailPage`、`ArticleDetailPage`：各 2 个
- `OrderDetailPage`：立即支付
- `OrdersPage`：去支付、再次购买
- `PasswordResetPage`：发送验证码

优先接真实路由（`/cart`、`/checkout`、`/orders`、`/orders/1`、`/community` 等都已存在）；做不到的 `disabled`，并在可达性矩阵写明原因。管理端 31 个同理处理。完成后更新 README 第 148 行的数字。

H6：反馈未提到的页面（管理端 12 页与其余用户端页）统一套用新导航、新动效、新文案口径。

### 任务 C：证据与门禁

- `pnpm typecheck`、`pnpm build` 退出码均为 0。
- 依赖零新增（`package.json`、`pnpm-lock.yaml` 零 diff）。
- 证据重拍：起 5177 后运行 `node docs/plan/capture-ui-v2.mjs`，必须满足 31 张截图对应 31 个不同 MD5、每页 `textLength≥150`（脚本硬断言）、外部请求 0、未登记槽位 0；截图与 `crawl.json` 一并更新。
- 动效专项验证（新增）：① 逐页滚动后无任何 `.reveal` 元素停在 `opacity: 0`；② 用 CDP 模拟 `prefers-reduced-motion: reduce`，确认内容全部可见且无位移；③ 导航滚动后高度确实收紧到 56px。
- 全站紫色 0 命中；`?slots=1` 仍可用；视频与大图不提交进 git。
- 每个"修好了"的结论都要配一次真实点击或运行时结果，不接受只贴 diff。

---

## 五、红线

1. **严禁任何丢弃工作区改动的命令**：`git reset --hard`、`git checkout .`、`git restore .`、`git clean -fd`、`git stash drop` 一律不许用。工作区 4 个条目是待继续的成果。
2. 不 push 远程；不改写 `709d184`、`d3c60a1`。
3. 评审方文档只读：本文件、`docs/plan/UI-V2原型打磨轮-v1-review.md` 中所有"（评审方…）"标题段、`docs/plan/UI-V2原型全量页面轮-v1-review.md`、`docs/plan/阶段二路线图-v2.md`。
4. 不动 `prototypes/v1`、`prototypes/v2-2`、`app/frontend`、`app/admin`、`app/backend`、Flyway 迁移。
5. 不新建 `PRODUCT.md` 之类文档；文档只在 `docs/README.md` 索引登记。
6. 不许出现密钥或 PII（文档、日志、截图都不行）。
7. 不许在仓库内建临时文件（仓库没 gitignore 它们），临时文件放仓库外，例如 `E:\projectfamily\web-project\_jiyu-review-tmp\`。
8. 环境是 **Windows PowerShell 5.1**（不是 bash）：中文内容检索用 `Select-String`，不要用 `Get-Content -Raw` 配中文正则（会按 ANSI 误解码产生假阴性）；内联 JSON 用 `-d "@file"` 或 `Invoke-RestMethod`。
9. **提交信息只写真正实测过的行为**。`dce68ad` 的标题曾写"consult-button 接线"但当时事件发出无人监听，属过度声明；这类事不许再出现。
10. 批次 3 做完停下报告，不要自行进入 2-3 骨架轮。

---

## 六、交付格式

执行报告追加到 `docs/plan/UI-V2原型打磨轮-v1-review.md` 文件末尾，标题 `# 批次 3 执行报告（执行员，日期）`，沿用五段式：

1. 范围与依据
2. 文件清单
3. 反馈核对与自动化证据（逐条：工单 → 实测结果 → 复现命令）
4. 手测、偏差与已知留白
5. 建议处理

另需在报告开头补一段**批次 2 与两轮修复的简述**（这两批没有留下执行报告）：做了什么、依据哪条工单、实测证据是什么。

报告末尾给出：本批实测验证过的行为清单、仍存在的留白与原因、你自己发现但没修的问题。
