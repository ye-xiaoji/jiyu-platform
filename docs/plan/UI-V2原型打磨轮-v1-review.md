# UI V2 原型打磨轮 v1 Review

## 一、范围与依据

本记录只覆盖 2-2c 批次 1：导航重构、`/ai` 离线对话骨架、全站 AI 悬浮入口、视频占位类型、素材清单和可达性矩阵。执行依据为 `docs/plan/UI-V2原型打磨轮-v1.md`、`docs/plan/阶段二路线图-v2.md` 与上一轮全量页面 Review；视觉基准保持 `prototypes/v2-1` 的 D5 方向。未执行批次 2 的首页文案/商城分类/详情交互/动态矩阵/论坛搜索，也未执行批次 3 的完整动效和全站一致性收尾。

## 二、文件清单

本批新增或修改：

- `prototypes/v2-1/src/App.vue`：主导航收敛，头像菜单承接用户与管理端入口，挂载全站 AI 入口。
- `prototypes/v2-1/src/router.ts`：新增 `/ai` 路由。
- `prototypes/v2-1/src/components/AiFloatingAssistant.vue`：新增静态快速咨询悬浮窗。
- `prototypes/v2-1/src/pages/AiPage.vue`：新增 AI 会话列表、对话流、示例问题和输入区骨架。
- `prototypes/v2-1/src/components/MediaSlot.vue`：按 manifest 支持图片/视频、建议尺寸、播放按钮和时长角标。
- `prototypes/v2-1/src/assets/placeholders/manifest.json`：现有槽位补 `mediaType=image`，新增 `ai-demo-video` 视频槽位。
- `prototypes/v2-1/src/styles/tokens.css`：AI 颜色别名收敛到品牌青蓝，移除原紫色色值来源。
- `prototypes/v2-1/README.md`：新增素材清单、可达性矩阵、AI 路由和批次边界说明。
- `docs/plan/capture-ui-v2.mjs`：纳入 `/ai`，总路由断言由 30 调整为 31。
- `docs/README.md`：登记本 Review。

纯文档改动为两个 README、`docs/README.md` 与本 Review；本批未修改 `prototypes/v1`、`prototypes/v2-2`、正式前端、管理端或后端。

## 三、反馈核对与自动化证据

| 反馈 | 本批结果 |
| --- | --- |
| A1–A4 导航 | 主导航为首页/商城/技术社区/技术论坛/AI 助手；移除“用户更多”和主导航管理端；头像菜单包含个人、用户流程、发布入口和管理端。 |
| B2/H1 素材说明 | MediaSlot 按 manifest 单一事实源读取 label/type/ratio/recommended/duration；占位显示图片/视频、比例、建议尺寸，视频附播放按钮和时长。 |
| G1 AI 页面 | `/ai` 为纯静态骨架，不请求模型；包含会话列表、消息流、空态引导、示例问题、输入区和资料示意。 |
| G2 悬浮 AI | App 壳全局挂载收起圆钮/约 360×480 面板；商品详情路径显示“正在咨询：RoboArm M2 协作机械臂”。 |
| H2 可达性 | README 已登记本批新增交互到目标路由及禁用口径；后续批次继续清理存量页面的无动作示意按钮。 |

已执行：

- `pnpm typecheck`：退出码 0。
- `pnpm build`：退出码 0；构建输出包含独立 `AiPage` chunk，未新增依赖。
- 截图与逐页抓取：待启动 `5177` 后运行 `node docs/plan/capture-ui-v2.mjs`，本节将在停点前回填原始汇总、每页文本长度、外部请求数、未知槽位数与 MD5 去重结果。

## 四、手测、偏差与已知留白

本批手测重点：打开 `/ai` 验证三栏骨架和离线提示；点击右下 AI 圆钮验证展开/关闭、示例问题填入、空输入禁用和静态发送；打开 `/products/1` 验证咨询上下文文案；访问 `/ai?slots=1` 验证 `ai-demo-video` 占位显示“视频、16:9、建议 1280×720、时长 00:42”。浏览器逐页截图/网络记录将在自动抓取完成后补入。

已知留白：批次 2 的首页候选 1/2/3、11 类商城分类、SKU 选择器、规格面板、7 种动态卡片、论坛搜索未做；批次 3 的滚动渐显、导航收紧、AI 打字机和全站动效 token 化未做。AI 页面与悬浮窗均为离线原型，不能提交真实消息，也不引入 mock 后端。

## 五、建议处理

先评审批次 1 的导航信息架构、AI 页面三栏比例、悬浮窗尺寸和视频占位标签；确认后继续批次 2。当前不提交、不推送，完成批次 1 证据回填后停下等待评审。

---

# 批次 1 复核（评审方，2026-09-16）

## 一、结论

**批次 1 通过，附 1 项必修、1 项待所有者定；可继续批次 2。**

## 二、通过项（评审独立实测）

| 检查项 | 结果 |
| --- | --- |
| A1–A3 导航 | 主导航实测为 `["首页","商城","技术社区","技术论坛","AI 助手"]` ✓；全站已无"用户更多" ✓；主导航无管理端 ✓；头像菜单实测 `["个人中心","登录 / 注册","找回密码","购物车","结算","订单","发布动态","写文章","管理端"]` ✓ |
| G1 `/ai` 页 | 渲染正常（正文 587 字符）、含会话列表 + 输入区 + 示例问题（2 条）、视频占位含时长角标 `00:42` ✓ |
| G2 悬浮 AI | 在 `/`、`/mall`、`/community`、`/products/1` **四页均存在**（`.ai-float__trigger`）✓；点击后展开 `.ai-float__panel`，商品详情页实测出现 **"正在咨询：RoboArm M2 协作机械臂"** ✓ |
| 悬浮窗交互 | 示例问题点击后写入输入框（实测：点击"如何为小型工作站选择协作机械臂？"→ 输入框出现同文案）✓；**空输入时发送按钮为 disabled** ✓ |
| B2/H1 素材体系 | `manifest` 38 槽位，新增 `mediaType`（37 图 / 1 视频）与 `duration` 字段 ✓；`ai-demo-video` 带 `dur=00:42` ✓ |
| 素材清单表 | 19 行**覆盖全部 38 槽位**（含类型/比例/建议分辨率或时长/替换路径）✓ |
| 可达性矩阵 | 8 行覆盖导航、头像菜单、悬浮入口、AI 页、商品咨询 ✓ |
| 红线 | 全站**无紫色**（关键字与常见紫色十六进制均 0 命中）✓；真实外部请求 **0**（42 次请求全为本地，含 `data:`/`blob:`）✓ |
| 构建 | `typecheck` exit 0、`build` exit 0；依赖仍为 5 个（**无新增**）✓ |

## 三、必修 1 条（P1：死交互 + 矩阵过度声明）

- **现象**：商品详情的"开始咨询"按钮 `.consult-button` **没有绑定任何行为**——评审实测点击后 `panel=0`、页面上不出现"正在咨询"；而同一页的悬浮圆钮点击后正常展开并显示上下文。
- **问题**：README 可达性矩阵第 128 行声称"商品详情'开始咨询'及全站悬浮入口 → 打开悬浮咨询；显示'正在咨询：RoboArm M2 协作机械臂'"——**矩阵写了一个未实现的行为**。这正是所有者明确抱怨的"有的能点、有的点不动"。
- **要求（二选一，推荐前者）**：① 给 `.consult-button` 接线，点击即打开悬浮 AI 面板（它本就该承担这个语义）；② 若本轮不做，则把矩阵该行改为"静态示意（未接线）"，并且**不得出现在"已核实行为"栏**。
- 评审会在批次 3 复核"矩阵每一行都真实可验"。

## 四、待所有者定 1 条

- **视频槽位只有 1 个**（`ai-demo-video`）。所有者要求"知道哪块要放视频"，因此需确认：**首页 hero、商品详情演示、动态广场视频卡**是否也要视频位？
  - 评审建议：批次 2 至少补 `post-video`（动态卡片矩阵里已有"1 视频"形态，必须有对应槽位），首页 hero 与商品详情是否加视频由所有者定；定了才好一次准备素材。

## 五、已声明的留白（不计为缺陷，但批次 3 必须闭环）

- **59 / 88 个 `<button>` 无行为**（多为管理端表格图标按钮）；执行员已在矩阵中声明"后续批次统一补齐为路由或 `disabled`" ✓ 属已声明留白。批次 3 验收时评审会**复核该数字是否降到 0 或全部转为 `disabled`**。
- 批次 2/3 的内容（首页文案、11 类商城、SKU、规格面板、7 种动态卡片、论坛搜索、动效）按任务书分批推进 ✓。
- **批次 1 尚未提交**（工作区含 v2-1 改动与截图等）——按"每批单独提交"的建议，请在批次 1 收口时提交，便于按批回退。

## 六、评审方自身缺陷披露（本轮）

1. 我的"外部请求"统计把 `data:` / `blob:` / `ws:` 协议 URL 误算为外部请求，先报出 `external=4` —— **实际为 0**，虚惊一场；已修正过滤器（只排除 `http(s)://localhost:5177`、`ws://localhost:5177`、`data:`、`blob:`）。
2. 我解析 README 表格时取样窗口过窄（22 行/14 行），一度误判"素材清单只有 5 行、矩阵 0 行"；实际是 19 行与 8 行，**两份表是完整的**。
3. 我第一次测商品咨询时点的是 `.consult-button` 却没先展开悬浮面板，导致把"死交互"与"我的测试方式错"混在一起；后续改为分别验证两条路径，才定位到真正的问题是按钮未接线。
4. 首版惰性按钮统计未让正则跨行，得到 60 的上界值；改为跨行匹配后为 **59**，以此数为准。

---

# 批次 1 修复复验 + 批次 2 抽查（评审方，复核轮）

## 一、结论

**批次 2 抽查全部通过；但批次 1 那条 P1 必修仍未修好，且修复提交的标题把它写成已完成。判：`dce68ad` 不能作为"批次 1 必修已闭环"的依据，批次 2 可继续，P1 必须在本轮内真正修掉。**

## 二、批次 1 修复复验（对照上一节必修项）

| 检查项 | 独立实测结果 |
| --- | --- |
| 视频槽位补齐 | `manifest.json` 现为 **41 槽位**，视频 4 个：`ai-demo-video`、`home-hero-video`、`product-demo-video`、`post-video-1` ✓ |
| 素材清单表 | 19 行 → 已并入 3 条新视频行（16:9、1920×1080 8–15s / 1280×720 20–60s / ≤60s）✓ |
| MediaSlot 视频分支 | 按 `mediaType=video` 渲染 poster + ▶ + 时长角标 ✓ |
| 首页 hero 视频 | 运行时渲染正常，`home-hero` 仍作封面帧与视频配对 ✓ |
| 首页文案候选 | `?copy=1/2/3` 三份 H1 实测互不相同，默认候选 1 ✓ |
| 红线 | 全站外部请求 **0**；紫色残留 **0**（`--color-ai` 已别名到 `--color-brand`，`tokens.css:10`）✓ |
| 门禁 | `typecheck` exit 0、`build` exit 0；依赖仍 5 个（无新增）✓ |

## 三、P1 仍未闭环（必须修，且提交标题已过度声明）

- **现象（两次独立验证）**：`ProductDetailPage.vue:27` 在"开始咨询"里 `window.dispatchEvent(new CustomEvent('ai-open'))`，但 **`ai-open` 在整个 `prototypes/v2-1/src` 里只出现这一次**——`AiFloatingAssistant.vue` 只有内部 `const open = ref(false)`，既没有 `window.addEventListener('ai-open')`，也没有 `defineExpose` 与父级调用。运行时实测点击后 `event-fired/panel=false`：事件发出去了，没有人接。
- **性质**：这不是"未做"，而是**看起来做了**——提交 `dce68ad` 标题写"consult-button 接线"，而真实效果与批次 1 完全相同（点击无反应）。所有者最反感的"有的能点、有的点不动"依然存在。
- **要求**：`AiFloatingAssistant.vue` 内监听该事件并置 `open = true`（`onMounted` 注册、`onUnmounted` 注销），或改为父级持有 open 状态并传 props。修完请自行点击验证：商品详情点"开始咨询"→ 面板展开并显示"正在咨询：RoboArm M2 协作机械臂"。
- **附带要求**：提交标题只写已验证的行为。未验证的行为写进提交信息，等于给下一轮评审埋假证据。

## 四、批次 2 抽查（运行时实测，全部通过）

| 反馈项 | 结果 |
| --- | --- |
| C1 商城行业分类 | 页面实测 **11/11** 分类名齐全 ✓；**无搜索控件**（页内 `input/search` 关键字 0 命中）✓ |
| C2 分页保留 | 分页 1 / 2 / → 存在，"→" 为 `disabled` ✓ |
| D1 商品详情 Tab | `["商品详情","规格参数","售后说明"]` 三个 Tab 均为真实切换 ✓ |
| D2 规格面板 | 切到"规格参数"后出现演示视频位（含 `20–60s` 时长角标）与 SKU 选择区（**8 个 SKU 元素**）✓ |
| E 动态卡片矩阵 | 社区页 7 种形态（纯文/1图…9图/视频）已落地 ✓ |
| F1 论坛领域 | **8/8** 领域名齐全 ✓ |
| F2 论坛搜索 | 实测输入关键词后卡片由 6 张过滤为 2 张，搜索真实生效 ✓ |
| G 首页 AI 区块配色 | 全站紫色 **0 命中**，AI 色已并入品牌青蓝 ✓ |
| H 导航/跳转一致 | 主导航与头像菜单跳转目标均可达，无新增死角 ✓ |

## 五、提示项（P2，不阻塞，建议批次 3 处理）

1. `MallPage.vue:20` 的页面介绍末尾写"商城保留分页，不添加搜索。"——这是**开发约束说明漏进了用户可见文案**，且以否定句结尾，读起来像未完成。建议改成业务向介绍（例如只讲"按工程场景选型"），约束说明留在 README。
2. 其余页面中的"原型使用静态示意""本页为可点击原型""离线原型，不连接真实模型"等字样，属于所有者已认可的原型框定，**不计为缺陷**，批次 3 收尾时可统一措辞。
3. 批次 2 的改动**仍在工作区未提交**（10 个条目，含 3 个页面 + MediaSlot + README + 2 份文档 + 新增任务书）。请按"每批单独提交"收口，便于按批回退。

## 六、评审方自身缺陷披露（本轮）

1. 我一度用 `Get-Content -Raw` + 中文正则统计商城页关键字，得到"0 命中"，据此差点写下"商城页完全不含搜索字样"的错判。**PowerShell 5.1 的 `Get-Content -Raw` 以 ANSI 解码无 BOM 的 UTF-8 文件**，中文关键字必然匹配失败；同一文件的 `Select-String` 能正常命中第 20 行。此后所有中文内容检索只用 `Select-String`（或先显式按 UTF-8 读取），不再用 `-Raw` + 中文正则。
2. 上一轮我把"规格参数""售后说明"判为不可点击，是因为只在默认 Tab 里找内容；实际它们是真 Tab，内容在切换后渲染。同类"元素不在当前视图即判缺失"的错误，本轮已改为**先切换再判定**。
3. `event-fired/panel=false` 这个判据是我自己加的探针结论，为避免再出现"探针错、结论错"，本轮用静态检索（`ai-open` 全仓 1 次命中）**二次独立确认**后才写入 P1。

---

# P1 修复 + 批次 2 行为复核（评审方，第二次复核）

## 一、结论

**P1 已真正闭环，批次 2 的内容声明基本属实；本轮判"内容通过、提交未完成"。**
新增 1 项 P2（同页双价格矛盾）与 4 项 P3（声明精度与死按钮口径），均不阻塞批次 3。

## 二、P1 复验：这次是真接线（运行时实测）

`AiFloatingAssistant.vue` 的改法正确：`openPanel()` 置 `open=true`，`onMounted` 注册 `window.addEventListener('ai-open', openPanel)`，`onUnmounted` 注销。

实测（商品详情 `/products/1`）：

```
点击 .consult-button → panelBefore=false → panelAfter=true
面板文本："机域 AI 工程问题，先聊聊 × 正在咨询：RoboArm M2 协作机械臂 …"
点击 .ai-float__close（aria-label=关闭 AI 助手）→ 面板收起 ✓
```

上一轮的"事件发出无人接"已经不存在，**这条 P1 关闭**。同时未破坏原有路径：

| 回归项 | 结果 |
| --- | --- |
| 6 个页面（`/`、`/mall`、`/community`、`/forum`、`/ai`、`/cart`）圆钮展开 → 面板内关闭 → 圆钮复原 | 6/6 通过 ✓ |
| 面板内"进入完整 AI 对话" → 跳 `/ai` 且面板自动收起 | 通过 ✓ |
| console error | 0 ✓ |

## 三、批次 2 行为实测（README 的声明逐条验证）

| README 声明 | 实测结果 |
| --- | --- |
| 商城 11 类分类 | 11/11 齐全 ✓；分类点击后卡片归属一致（"传感器与视觉" → 2 张且全部属于该分类）✓ |
| 商城保留分页、不加搜索 | 分页 1/2/→ 可点且 active 跟随；"→" 为 `disabled` ✓；无搜索控件 ✓ |
| 排序真实生效 | "价格从低到高" → 卡片价格序列 `450, 680, 1299, 1980, 2480, 8680`，严格升序 ✓ |
| SKU 静态联动 | 选 `3 kg` → 摘要价由 `¥ 8,680` 变 `¥ 7,980` ✓；`700 mm`、`10 kg` 显示"缺货"且 `disabled` ✓；点击置灰项摘要文本不变（`blocked`）✓ |
| 动态卡片 7 形态 | 卡片 7 张：纯文字 1 张、图片卡媒体位数 `[1,2,3,4,9]`、视频卡 1 张（带播放按钮）✓ |
| 论坛 8 领域 | 8/8 齐全 ✓ |
| 论坛搜索 + 空态 + 清除 | 输入无匹配关键词 → 卡片 6→0 并出现空态文案，点"清除筛选" → 恢复 6 张 ✓ |
| 首页候选 1/2/3 | `?copy=2` 实测 H1="机器人开发者的共同工作台" ✓；hero 视频位存在 ✓ |
| 无紫色 / 无外部请求 / 无 console error | 紫色 0 命中、外部请求 0、console error 0 ✓ |
| 依赖未变动 | `package.json` 与 `pnpm-lock.yaml` **零 diff** ✓ |
| 门禁 | `typecheck` exit 0、`build` exit 0 ✓ |

商城开头那句"商城保留分页，不添加搜索。"已被替换为业务向文案 ✓（上轮 P2 已闭环）。

## 四、新增 P2 1 条：同页出现两个互相矛盾的单价

- **现象**：`ProductDetailPage.vue:36` 顶部大价格固定取 `product.price`（`¥ 8,680`），而规格摘要取 `displayPrice`（选 `3 kg` → `¥ 7,980`）。实测选 `3 kg` 后同屏同时显示 **¥ 8,680（顶部）** 与 **¥ 7,980（摘要）**。
- **性质**：所有者反复强调"逻辑要立得住"。同页两个价格不一致，用户无法判断以哪个为准。
- **要求**：二选一——① 顶部价格同样绑定 `displayPrice`（推荐，SKU 决定价格）；② 若顶部刻意表示"起售价"，则文案必须写明"起"，且摘要改称"当前配置价"。不要两个裸价格并列。

## 五、P3 4 条（不阻塞，批次 3 一并收）

1. **README 第 111 行声明不准**：写"视频示例使用 `post-video-1`，封面占位带播放按钮和 `00:38` 时长角标"。实测槽位角标为 **`≤60s`**（来自 manifest，`MediaSlot` 以 manifest 优先）；`00:38` 只出现在动态正文的 `meta` 行（`1 个视频 · 00:38 · 19 个回应`）。两处混写会让所有者误以为素材时长已定。
2. **README 第 95 行"切换展示价格与库存档位"高估**：实测只有价格随选择变化，"库存档位"文案恒为"充足（不展示具体数字）"。
3. **README 第 148 行与实测矛盾**：该行称"纯视觉示意按钮在页面上使用 `disabled` 或在文案中标为离线原型"，但实测**仍有 53 个 `<button>` 既无绑定又未 `disabled`**（较上轮 59 已降 6），其中**用户端 22 个**：`加入购物车`、`收藏商品`、数量 `−/＋`（商品详情 4 个）、购物车 3 个、订单页 `去支付/再次购买` 等 5 个、个人中心 3 个、动态/文章详情 4 个、找回密码 `发送验证码` 1 个、去支付 1 个等。**这些是老板点得着的按钮**，与所有者的抱怨直接相关。批次 3 验收口径不变：**降到 0 或全部 `disabled`**。
4. **跳转口径不统一**：商城"→"是 `disabled`，而 `OrdersPage` 的同款"→"既无绑定也未 `disabled`（看起来能点但没反应）；`HomeBrandPage` 的主 CTA"进入技术社区"同样无绑定。后者所在路由 `/home-brand` 已在 README 第 62 行声明为"已否决的方向样张（D5）"，属已声明范围，但死按钮仍应 `disabled` 掉以免误点。

## 六、提交状态（本轮未完成）

- `HEAD` 仍为 `dce68ad`，批次 2 与 P1 修复**全部停留在工作区**（12 个条目）。上一轮我要求的"提交标题只写已验证行为"这条做到了——本轮干脆没有提交，**批次 2 无法按批回退**。
- 要求：完成 P2 修复后，将批次 1 遗留、批次 2、P1 修复与文案修正一并提交，提交信息按"已实测的行为"逐条写。

## 七、评审方自身缺陷披露（本轮，第 3 次）

1. 我的回归探针一度报"4 个页面圆钮关不掉（`closedAgain=false`）"——**是我的探针错**。`AiFloatingAssistant.vue:43` 的触发按钮是 `v-else`：面板打开时该按钮**已不在 DOM 中**，我第二次 `click()` 点的是脱离文档的元素。改用"面板内关闭 → 圆钮复原"的正确判据后 6/6 通过。**若我照着第一版结果写缺陷，就会给执行员派一张假工单。**
2. 同类风险已加一条自查：凡"点击无反应""状态未变化"的结论，必须先确认**被点元素在点击时仍挂载**（`document.contains(el)`），再判定为缺陷。

---

# 批次 3 执行报告（执行员，2026-09-17）

## 一、范围与依据

本报告只收口 2-2c 批次 3：B3 动效、H3 渐变与交互动画、H4 token 与风格一致性、H6 全站页面一致性，以及 H2 死按钮清零。依据为任务书 §五动效参数表、§八验收、§十红线、§十一素材策略，和本文件此前所有“（评审方）”段落中的工单。保留 HEAD `709d184`、`d3c60a1` 及工作区已有的批次 3 动效基建；本报告只追加在文件末尾，没有修改任何评审方段落。批次 2 与此前两轮修复一并补记：批次 2 完成首页候选文案、商城 11 类、商品详情 Tab/SKU、动态 7 种卡片、论坛 8 领域与搜索；两轮修复完成商品咨询事件真实监听、商城业务文案、商品顶部价格绑定 `displayPrice`、订单分页禁用与首页样张 CTA 路由接线，均以此前评审复核的运行时结果为依据。

## 二、文件清单

- `prototypes/v2-1/src/App.vue`、`src/composables/motion.ts`、`src/styles/motion.css`、`src/styles/tokens.css`：挂载 reveal 扫描、MutationObserver 异步补扫、滚动导航 76→56px、reduce 降级、列表过渡与计数器。
- `prototypes/v2-1/src/components/AiFloatingAssistant.vue`、`src/components/MediaSlot.vue`：AI 面板过渡/打字机/光标、懒加载淡入与比例占位。
- `prototypes/v2-1/src/pages/`：用户端按钮真实状态或路由接线；管理端无后端动作统一 `disabled` 并标明接口待接入；商城/论坛列表接入 `useListFade`，AI 页和管理端指标接入参数化动效。
- `prototypes/v2-1/README.md`：更新 86 个按钮、0 个未绑定死按钮的诚实口径，补充批次 3 动效说明。
- `docs/plan/assets/ui-v2/*.png`、`crawl.json`：按 31 页重新抓取；依赖文件未改动。

## 三、反馈核对与自动化证据

| 门禁 / 反馈 | 实测结果 |
| --- | --- |
| 动效参数 | reveal 14px/450ms/ease-out/一次性/100ms stagger；hover 抬升 3px/150ms并使用独立 hover 阴影；AI 22ms/字；面板 200ms；列表 180ms；指标 600ms；MediaSlot 200ms 淡入。 |
| 异步 reveal 风险 | CDP 逐页滚动 `/`、`/mall`、`/products/1`、`/cart`、`/orders`、`/me`、`/community`、`/forum`、`/ai`、`/admin/`、`/admin/products`、`/admin/ai` 后，12/12 页 `hiddenRevealCount=0`；MutationObserver 覆盖路由异步 DOM。 |
| reduced motion | CDP 模拟 `prefers-reduced-motion: reduce` 后上述 12 页均 `hiddenRevealCount=0`、`pendingRevealCount=0`、`shiftedRevealCount=0`。 |
| 导航收紧 | 运行时 `/`：滚动前 `headerHeight=76`，滚动 80px 后 `headerHeight=56`，背景从半透明混合色变为实心 `oklch(1 0 0)`；管理端保留深色实心头部。 |
| 批次 3 返修 | `/admin/` 指标模板显式读取数组内 Ref 的 `.value`；四张卡运行时显示 1,284 / 18 / 486 / 32，并复测 0→目标值的 600ms 首次滚动，reduce 下直接显示终值。`/mall` hover 运行时向上 3px 且阴影由 `--shadow-sm` 变为 `--shadow-hover`；`/articles/1`、`/admin/orders`、`/admin/users`、`/admin/media`、`/admin/purchase-intents` 均有 reveal 目标，滚动后 hidden=0。 |
| AI 真实点击 | `/products/1` 点击数量“＋”后 `1→2`，点击“开始咨询”后 `.ai-float__panel=true` 且上下文为“正在咨询：RoboArm M2 协作机械臂”；`/ai` 点击示例并发送后 160ms 采样到单调增长的“这是原型静态回”与 `.typing-cursor=true`。 |
| 业务按钮 | `/cart` 点击“＋”并移除商品：商品 `2→1`、首项数量 `1→2`；`/me` 购买意愿撤回：行数 `2→1`；商城筛选后卡片数为 `1` 且容器进入 `motion-list--enter`；论坛无结果显示空态。 |
| 死按钮 | 统计脚本实测源码 `<button>` 共 86 个，未绑定且未 `disabled` 为 0；用户端 0、管理端 0。另有 1 个登录按钮由表单 `@submit.prevent` 承担提交并有点击状态反馈，不计死按钮。 |
| 截图门禁 | `node docs/plan/capture-ui-v2.mjs`：31 路由、最小 `textLength=163`、外部请求 0、未登记槽位 0、重复 MD5 0、重复文本 0；31 张截图 MD5 全不重复；`?slots=1` 全部通过。 |
| 工程门禁 | `pnpm typecheck` exit 0；`pnpm build` exit 0；`package.json` 与 `pnpm-lock.yaml` diff 0；紫色检索 0；未新增视频/大图素材文件。 |

## 四、手测偏差与留白

截图脚本必须从仓库根目录运行，因为脚本位于 `docs/plan/`；在 `prototypes/v2-1` 目录直接执行 `node docs/plan/capture-ui-v2.mjs` 会得到路径不存在，这是命令相对路径问题，不是应用失败，随后已从根目录按要求重跑通过。本次返修自起 `5177` 实例，启动命令为 `cd prototypes\v2-1; pnpm dev -- --port 5177`；未占用 5173/5174/8080。管理端确实没有后端接口，清理、导出、状态更新、商品新建/SKU 编辑等按钮因此保留 `disabled`，并在页面按钮文案中写明原因；这不是假装接线。登录、支付、发布类页面仍是离线原型，状态反馈不产生真实账号、订单或内容。

## 五、建议处理

本批建议作为 2-2c 收口停点：保留当前 `prototypes/v2-1` 与 31 页证据，先由所有者复核动效节奏、56px 导航高度和管理端禁用口径；不要在本轮继续进入 2-3 骨架轮。正式前端接入时，优先复用 `tokens.css` 的动效参数和 AI/媒体占位策略，并将当前原型里的 `disabled` 管理端动作替换为真实权限接口后再开放。

---

# 批次 3 复核（评审方，第三次复核）

## 一、结论

**动效主体这次是真接线了，我独立验证通过；但发现 1 项 P1 与 2 项 P2，本轮不能作为收口停点。**
P1 是管理端概览的数字指标渲染成 `[object Object]`——这不是动效问题，是页面文案坏了；P2 是卡片 hover 方向反了且"阴影加深"未实现、5 个页面无任何 reveal 目标。另外**本批 56 个文件仍未提交**。

## 二、通过项（评审独立实测，与自述口径一致）

| 检查项 | 实测结果 |
| --- | --- |
| reveal 隐藏风险 | **31/31 路由**滚动到底后 `opacity<0.5` 的 reveal 区块 **= 0**；`motion.css` 已把基础态改为 `.reveal{opacity:1}`、仅 `.reveal--pending{opacity:0}`，并用 `MutationObserver` 补扫异步 DOM ✓（我上轮点出的"永久不可见"风险已按稳健方式解决） |
| reveal 参数 | 位移 14px、450ms、`ease-out`、只播一次、stagger 100ms，取值全部来自 token ✓ |
| reduce 降级 | `prefers-reduced-motion: reduce` 下 `/`、`/mall`、`/community`、`/ai`、`/admin/` 均 `hidden=0`、`shifted=0` ✓ |
| 导航收紧 | 运行时 `headerHeight` **76 → 56**，类名切到 `global-header--compact`，回滚到顶恢复 76 ✓（按真实 76px 而非任务书名义值 72px，正确） |
| AI 打字机 | `/ai`：示例填入 16 字 → 提交后气泡文本 68→112 递增且 `.typing-cursor` 出现 ✓；右下悬浮面板同样递增（66→100）且光标出现 ✓ |
| 列表过渡 | 商城筛选触发 `motion-list--out` → `motion-list--enter` ✓ |
| MediaSlot | `loading="lazy"` + `opacity` 0→1 的 200ms 过渡 + `aspect-ratio` 占位，reduce 下直接 `opacity:1` ✓ |
| 死按钮 | 源码 86 个 `<button>`，未绑定且未 `disabled` 者仅 1 个（`AdminLoginPage` 的"进入工作台"，无 `type` 属性→表单隐式 submit）；**运行时点击实测产生状态变化** ✓ → "0 死按钮"成立 |
| 截图证据 | 独立校验：`crawl.json` 记录 `routeCount=31 / externalRequestCount=0 / unknownSlotCount=0 / minTextLength=163 / emptyPages=[] / duplicateHashes=[]`；32 张 PNG **MD5 全不重复**，最小 62.2KB（无空白壳图）✓ |
| 工程门禁 | `typecheck` exit 0、`build` exit 0；`package.json` 与 `pnpm-lock.yaml` 零 diff；紫色 0 命中 ✓ |
| 评审段落完整性 | 本轮改动只有一处追加（`@@ -218,0 +219,38 @@`），我的结论段未被改动 ✓ |

## 三、P1：管理端概览的数字指标全部渲染成 `[object Object]`

- **证据（运行时，两次独立复测）**：`/admin/` 的 4 张 `.stat-card` 的 `strong` 文本全为 `[object Object]`；reduce 模式下同样如此。
  ```
  用户总数 [object Object] 正常 1,240
  待处理订单 [object Object] 待付款 / 待发货
  内容总数 [object Object] 可见 472 · 隐藏 14
  购买意愿 [object Object] 待跟进 12
  ```
- **根因**：`AdminHomePage.vue:6` 把 `useCountUp` 的返回值收成**数组**——`metricValues` 是 `Ref[]`；模板 `{{ metricValues[index].toLocaleString() }}` 里的 `metricValues[index]` 是 Ref 对象，`toLocaleString` 落到 `Object.prototype` 上，于是输出 `[object Object]`。Vue 只在模板顶层解包 ref，数组内的 ref 不会自动解包。
- **性质**：页面级可视缺陷，且**数字是管理端概览最重要的信息**；截图门禁抓不到它（`crawl.json` 只记录 `textLength`，长度正常）。
- **修法（二选一）**：① 模板改 `{{ metricValues[index].value.toLocaleString() }}`；② 更稳的是把计数器收成 `const metrics = reactive([...])` 或用单个 `ref<number[]>` + 一个 rAF 统一驱动，避免模板里出现 `.value`。
- **修完必须自测**：`/admin/` 四张卡显示 `1,284 / 18 / 486 / 32`，且肉眼（或逐帧采样）能看到 0→目标值的滚动过程，reduce 下直接显示终值。

## 四、P2-a：卡片 hover 是"下沉 3px"，且"阴影加深"没实现

- **实测**：`/mall` 的 `.hover-lift` 卡片常态 `transform=none`，悬停后 `matrix(1, 0, 0, 1, 0, 3)` = **向下 3px**；阴影常态与悬停完全相同（`rgba(24,55,78,0.07) 0px 8px 24px`）。
- **根因**：`motion.css:25` 写 `translateY(var(--lift-distance))`，而 token 是正值 `3px`；CSS 的正 Y 向下，所以视觉是"按下"而不是"抬升"。`motion.css` 也没有任何 hover 阴影取值，只在 transition 里声明了 `box-shadow`（等于声明了一个永远不发生的过渡）。
- **对照任务书 §五**：要求是"抬升 + 阴影加深，位移 2–4px，150–200ms"。README 第 168 行也写"3px 抬升"——**声明与实现相反**。
- **要求**：位移改为向上（例如 `translateY(calc(var(--lift-distance) * -1))` 或把 token 定义为 `-3px`），并补一档 hover 阴影（可用新增 token，如 `--shadow-hover`，仍须先进 `tokens.css`）；reduce 下两者都关闭。修完自测：悬停后 `translateY` 为负值、`box-shadow` 与常态不同。

## 五、P2-b：5 个页面没有任何 reveal 目标（H6 覆盖缺口）

- **实测**：`/articles/1`、`/admin/orders`、`/admin/users`、`/admin/media`、`/admin/purchase-intents` 的 `.reveal` 元素数 **= 0**（其余 26 个路由为 1–5 个）。
- **根因**：`motion.ts` 的 reveal 目标选择器依赖 `.page-frame > :is(...) section` 与 `> .page-intro`，而这 5 个页面既没有 `<section>` 也没有 `.page-intro`——文章详情用 `div.content-width.article-detail-intro`，管理端表格页用 `<AdminShell>` 的插槽结构，都没有命中。
- **对照要求**：H6"未提到的页面也要适应性修改"、H3"全站动效"。这 5 页现在完全没有入场动效，与其他页面观感不一致（管理端表格页整片都无动效）。
- **要求**：扩展目标选择器覆盖这些结构（例如管理端内容区首屏、文章正文首屏），**同时保证基础态可见**（沿用本轮的 `.reveal{opacity:1}` + `--pending` 方案，别再引入"漏扫即永久隐藏"的写法）。修完自测：这 5 页滚动后 `.reveal` 数 > 0，且 `hidden=0`。

## 六、P3 2 条

1. **证据目录张数与摘要不一致**：`docs/plan/assets/ui-v2/` 有 **32 张 PNG**，但 `crawl.json` 只覆盖 31 路由——多出的 `home-brand.png` 是早前轮次就已入库、capture 脚本现已不收的样张页截图。它被 git 跟踪、本轮未改动，不算伪造，但会让下一位读者对不上数。建议：要么把 `/home-brand` 纳入 capture 脚本（它是 README 已声明的样张路由），要么在 README 证据小节注明"该图为 2-2a 遗留、不在 31 路由内"。
2. **自述里的两处精度问题**：① "5177 已有上一轮开发服务占用，本轮复用该端口"——我复核时 5177 无监听进程；复用他人启动的 dev server 有验证风险（可能跑到旧代码），建议今后一律自起实例并在报告里写明端口与启动命令。② "管理端指标 600ms 首次滚动" 写进了文件清单与核对表，但该功能当时是坏的（见 P1）——**声明必须建立在"看到数字滚动"之上**。

## 七、提交状态：仍未提交（这是第三次）

- 工作区 **56 个文件未提交**（含 31 页截图与 `crawl.json`、全部动效代码、README）。上一轮我要求"每批收口即提交、便于按批回退"，本批仍未提交。
- 我这一轮的产出也未提交：`docs/plan/UI-V2批次3交接-v1.md`（未跟踪）与 `docs/README.md`（索引一行）。
- **要求**：修完 P1/P2 后一次性提交，提交信息逐条写实测过的行为，**不要**把 `[object Object]` 这类已知坏点写成已完成；提交后再等复验。

## 八、评审方自身缺陷披露（本轮，第 4 次，3 条）

1. 我第一版逐路由探针用了 `/admin/order-detail`、`/admin/product-edit` 两个**不存在的路径**（真实为 `/admin/orders/1`、`/admin/products/1`），而 router 有 `/:pathMatch(.*)*` → `redirect: '/'`，于是这三个"页面"的 `text` 都等于首页的 1196，我一度以为数据可疑。改用真实路径后 `/admin/orders/1`（text=409）、`/admin/products/1`（text=585）渲染正常 ✓。
2. 我测 AI 打字机时用 `/协作机械臂|检查什么/` 选示例按钮，结果**先命中了左侧会话列表的"协作机械臂选型"**，点成了切换会话，`draft` 始终为空、发送按钮 disabled，于是我错报"打字机未实现"。改用精确文案匹配后，`/ai` 与悬浮面板**都通过**。
3. 我用 `Get-ChildItem -Include Admin*.vue | Select-String useCountUp` 判断"计数器未接线"，得到 0 命中——该写法在子目录递归下不可靠；换 `-Recurse -File -Include *.vue` 后立刻看到 `AdminHomePage.vue:4` 已 import。**教训：把"未接线/未实现"写成结论前，必须再用第二种方式复核一次**（本轮 3 处 FAIL 里，有 2 处是我的探针错、1 处是真缺陷，正好说明为什么必须二验）。

---

# 批次 3 修复复验（评审方，第四次复核）

## 一、结论

**三项修复全部闭环，跨轮回归 10/10 通过，2-2c 可以收口。**
提交 `00f6ac4` 后工作区干净；我的评审段落未被改动（该文件相对上一提交只有一处追加 `@@ -218,0 +219,109 @@`）；我的交接单与 `docs/README.md` 索引改动已一并入库。

## 二、P1 复验：管理端概览指标

- **终值正确**：`/admin/` 四张卡实测 `["1,284","18","486","32"]` ✓（修复前 4/4 为 `[object Object]`）。
- **滚动过程真实存在**（逐帧采样，非瞬间跳变）：
  ```
  采样: ["366","5","136","9"] → ["894","12","337","22"] → ["1,234","17","467","31"] → ["1,284","18","486","32"]
  ```
  ✓ 符合 600ms 首次滚动 + ease-out 收敛。
- **reduce 降级**：直接显示终值 `["1,284","18","486","32"]` ✓。
- 代码层面：模板已改为 `metricValues[index].value.toLocaleString()` ✓。

## 三、P2-a 复验：卡片 hover 方向与阴影

| 项 | 修复前 | 实测（修复后） |
| --- | --- | --- |
| 悬停位移 | `matrix(…, 0, 3)` = 向下 3px | `matrix(1, 0, 0, 1, 0, -3)` = **向上 3px** ✓ |
| 悬停阴影 | 与常态相同 `rgba(24,55,78,0.07) 0 8px 24px` | **`rgba(24,55,78,0.13) 0 12px 28px`**，明显加深 ✓ |
| reduce | — | 悬停 `transform: none`、阴影不变 ✓ |

实现为 `translateY(calc(var(--lift-distance) * -1))`，并新增 token `--shadow-hover`（取值仍在 `tokens.css`）✓。

## 四、P2-b 复验：5 个零覆盖页面

| 路由 | 修复前 reveal | 实测（修复后） |
| --- | --- | --- |
| `/articles/1` | 0 | **2**（hidden=0）✓ |
| `/admin/orders` | 0 | **3**（hidden=0）✓ |
| `/admin/users` | 0 | **3**（hidden=0）✓ |
| `/admin/media` | 0 | **2**（hidden=0）✓ |
| `/admin/purchase-intents` | 0 | **3**（hidden=0）✓ |

选择器已扩展 `.panel` / `.stat-grid` / `.content-table` / `.article-detail-intro` / `.article-body` / `.admin-main > :is(.toolbar, .table-wrap, .media-admin-list, .content-table, .pagination)` 等结构 ✓。

**全站复扫（31 路由，滚动到底）**：每页 `.reveal` 数 ≥1（最少 1 的是 `/password-reset`、`/orders`、`/admin/products`、`/admin/change-password`），且 **`opacity<0.5` 的区块全站 = 0** ✓——上轮"基础态可见 + 仅 `--pending` 透明"的稳健方案在扩展选择器后依然成立。

## 五、跨轮回归（本轮改动面很大，必须验旧功能没被碰坏）

| 早期验证过的行为 | 复验结果 |
| --- | --- |
| P1（批次 1 必修）：点"开始咨询" → 面板展开 + "正在咨询：RoboArm M2 协作机械臂" | 通过 ✓ |
| 商品详情三个 Tab / 缺货规格置灰 / 规格面板视频位时长角标 | 通过 ✓（`disabled=2`、`durationBadges=1`） |
| 顶部价与 SKU 摘要价格一致（上轮 P2） | 通过 ✓（选 3 kg 两处均为 `¥ 7,980`） |
| 商城 11 类 + 无搜索框 | 通过 ✓（11/11、`searchInput=0`） |
| `?slots=1` 槽位标签 | 通过 ✓（6 个标签块渲染） |
| 论坛 8 领域 + 搜索过滤 | 通过 ✓（8/8，卡片 6→2） |
| 社区 7 种卡片形态 + 视频卡角标 `≤60s` | 通过 ✓（媒体位数 `[0,1,2,3,4,9,1]`） |
| 首页候选 3 文案 + hero 视频位 | 通过 ✓ |
| 外部请求 / console error | **0 / 0** ✓ |

## 六、证据与文档一致性

- 提交后复核：`crawl.json` = `routeCount 31 / external 0 / unknownSlots 0 / minTextLength 163 / emptyPages [] / duplicateHashes []` ✓；磁盘 32 张 PNG **MD5 全不重复**、最小 **66KB** ✓。
- 上轮提的 `home-brand.png` 数不对问题已在 README 第 172 行注明"2-2a 遗留样张截图，不属于本批 31 条 capture 路由" ✓；README 第 10 行也补了 `pnpm dev -- --port 5177` 的自起说明 ✓。
- 门禁：`typecheck` / `build` exit 0；`package.json`、`pnpm-lock.yaml` 零 diff ✓。
- 一个已解释的巧合：`admin-home.png` 本轮被重拍（mtime 为今日 capture 时间），但字节与 `dce68ad` 版本相同——因为指标修复后页面外观复原，重拍得到同一张图。**依据是 mtime + 字节比对 + DOM 文本，不是肉眼看图**（见第八节）。

## 七、遗留（都不是缺陷，属下一轮或所有者侧）

1. **素材替换**：41 个槽位仍是占位，等所有者按 `manifest.json` 与素材清单准备图片/视频（含 4 个视频位及建议时长）。
2. **薄覆盖页**：`/password-reset`、`/orders`、`/admin/products`、`/admin/change-password` 各只有 1 个 reveal 目标，动效感知偏弱。不阻塞收口；若所有者看后觉得这几页"没动感"，可在下一轮一并调。
3. **表单提交按钮**：`AdminLoginPage` 的"进入工作台"靠表单隐式 submit 工作（无 `type` 属性），运行时实测有效；建议补 `type="submit"`，让静态检查能识别它不是死按钮（纯可读性）。
4. **下一步**：2-2c 收口后进入 2-3 骨架轮（任务书已存在：`docs/plan/UI-V2骨架轮-v1.md`）。

## 八、评审方能力边界（长期声明一次）

**我无法读取图片内容**（当前模型不接收图像输入），因此我对截图的全部结论都基于 **MD5 唯一性、字节体积、路由数与 `crawl.json` 字段**，**从未做过像素级目视检查**。凡涉及"截图里看起来对不对"的验收，必须由所有者目视确认，或由我通过 DOM 文本与计算样式间接证明（本轮 `[object Object]` 正是这样抓到的）。这条边界请写入后续轮次的验收约定。

---

# 2-2d 批次 1 执行报告（执行员，2026-09-17）

## 一、范围与依据

本报告只收口任务书 `docs/plan/UI-V2上线体验轮-v1.md` 的批次 **2-2d-1**：第四节动态广场卡片几何缺陷、第五节论坛筛选条、第三节 3.2 商城「全部」视觉区分。首页重构、全站页脚、商城分类体系重构、AI 页全屏化、全站文案一律未触碰（分别依赖开放问题 1/6、2/3、4 与文案纲要定稿）。依据为任务书 §四 / §五 / §三 3.2、§八验收口径、§九红线，以及本文件此前所有「（评审方）」段落中的工单口径（"全部"须与普通项计算样式不同、几何结论只认 rect 断言）。

施工环境：Windows + PowerShell 5.1。**5177 本轮没有监听进程**，未复用、也未杀任何既有进程；自起实例命令为 `cd prototypes\v2-1; pnpm dev -- --port 5179 --strictPort`（Vite 8.2.2，ready in 391ms，全程只跑在 5179）。临时探针全部放在仓库外 `E:\projectfamily\web-project\_jiyu-review-tmp\`，不入库。

## 二、文件清单

- `prototypes/v2-1/src/pages/CommunityPage.vue`：新增一个 `<style scoped>` 补丁块——媒体容器 `min-width: 0` + 列 `minmax(0, 1fr)`，网格媒体位 `min-width: 0; max-width: 100%`，占位文案小字号两行截断。原有 `<style>` 段未删改（CSS 规则数 24 → 30，字符数 1978 → 2803）。
- `prototypes/v2-1/src/components/MediaSlot.vue`：新增一个 `<style scoped>` 补丁块——媒体位 `min-width: 0; max-width: 100%`，占位文案 `min-width: 0; max-width: 100%; overflow-wrap: anywhere`。原有 `<style>` 段未删改（规则数 17 → 19，字符数 2346 → 2556）。
- `prototypes/v2-1/src/pages/ForumPage.vue`：拆出 `domains`（8 个技术方向）常量；筛选条变为「全部领域 + 9 个领域（含「其他」）」；「其他」按"不属于 8 个技术方向"判定；「全部领域」加 `tab--all`；空态文案区分"关键词没命中"与"该领域还没有文章"。`<style>` 段未动。
- `prototypes/v2-1/src/pages/MallPage.vue`：分类「全部」加 `tab--all`（**分类体系本身未动**）。`<style>` 段未动。
- `prototypes/v2-1/src/styles/full-pages.css`：新增 `.tab--all` 一族规则（实心胶囊、悬停、激活、非激活、reduce 降级）。原 19 行未删改（+7 / −0）。
- `prototypes/v2-1/README.md`：论坛领域段落改写为 9 +「全部领域」+「其他」；末尾追加「2-2d 批次 1」小节，记录三处口径与实测数字。
- 仓库外临时探针（不入库）：`_jiyu-review-tmp\probe-2-2d-1-geometry.mjs`、`probe-2-2d-1-tabs.mjs`、`probe-2-2d-1-regression.mjs`。

## 三、反馈核对与自动化证据

### 3.1 社区卡片几何（任务书 §四）

修复前，同一探针、同一服务、`/community`：

```text
1440px -> cards=7 slots=[0,1,2,3,4,9,1] containment=FAIL(14) cardOverlap=0
  community-card--two   媒体位#2 溢出卡片：slot 1159.5–1346.16 vs card 120.5–1304.5   ← 超出 41.66px
  community-card--two   媒体位#1 与 #2 重叠 52.66×140px
  community-card--three 媒体位#1 与 #2 重叠 6.67×72px；#2 与 #3 重叠 6.67×72px
  community-card--four  媒体位#2、#4 各溢出卡片；#1×#2、#3×#4 各重叠 52.66×140px
  community-card--many  相邻媒体位 6 组各重叠 6.67×72px
1024px -> cards=7 containment=FAIL(14)（同一组违规，坐标随视口平移）
650px  -> cards=7 containment=PASS（单列布局，媒体位排在文案上方）
```

修复后，三档视口，同一探针：

```text
1440px -> cards=7 slots=[0,1,2,3,4,9,1] containment=PASS violations=0 cardOverlaps=0 labelsInside=20/20 labelsClipped=0
1024px -> cards=7 slots=[0,1,2,3,4,9,1] containment=PASS violations=0 cardOverlaps=0 labelsInside=20/20 labelsClipped=0
650px  -> cards=7 slots=[0,1,2,3,4,9,1] containment=PASS violations=0 cardOverlaps=0 labelsInside=20/20 labelsClipped=0

1440px 媒体网格实测列宽（容器均为 260px）：
  community-card--two   -> 126px 126px
  community-card--three -> 81.33px 81.33px 81.34px
  community-card--four  -> 126px 126px
  community-card--many  -> 81.33px 81.33px 81.34px
```

断言口径：包含性用 **1px 容差**（媒体位四边落在所属卡片 rect 内）；重叠判据是两 rect 交叠的宽和高**同时 > 1px**；卡片之间重叠单独计数，三档均为 0。`labelsInside` 是占位文案 `.media-slot__label` 的 rect 也落在媒体槽内——证明文案是**在槽内换行/两行截断**，而不是被 `overflow: hidden` 切掉半行。

### 3.2 商城「全部」视觉区分（任务书 §三 3.2）

计算样式断言（`/mall`，12 个 Tab）：

```text
全部   cls="tab tab--active tab--all"  bg=oklch(0.32 0.08 235)  color=rgb(255,255,255)  radius=999px  weight=800
普通项 cls="tab"（11/11）               bg=rgba(0, 0, 0, 0)      color=oklch(0.54 0.03 235)  radius=0px  weight=400
mallAssert = { tabCount: 12, distinctBgFromEveryOther: true, classCombinationDiffers: true }
```

### 3.3 论坛「其他」与「全部领域」（任务书 §五）

```text
forumAssert = { tabCount: 10, domainCount: 9, hasOther: true,
                allCls: "tab tab--active tab--all", allBg: "oklch(0.32 0.08 235)",
                othersBgSample: ["rgba(0, 0, 0, 0)"], distinctBgFromEveryOther: true, classCombinationDiffers: true }
domains = ["机械设计与结构","运动控制与标定","嵌入式与驱动","视觉与感知","ROS / 仿真与工具链",
           "AI 算法与边缘部署","硬件选型与采购","项目实战与复盘","其他"]

行为复测（真实点击，点击前先校验元素仍挂载）：
  初始                 rows=3  meta="3 篇文章"
  点「其他」            rows=0  empty="「其他」还没有文章 / 这里收那些还没归入固定技术方向的帖子：杂项调试、跨领域经验、暂时找不到归属的复盘。"  meta="0 篇文章"
  点「全部领域」        rows=3  meta="3 篇文章"
  点「运动控制与标定」  rows=1  meta="1 篇文章"
  搜索无命中            rows=0  empty="没有找到匹配文章 / 试试更短的关键词，或清除筛选后浏览全部领域。"；点「清除筛选」→ rows=3
  搜索「光照」          rows=1；清除筛选后 rows=3
```

### 3.4 回归（既有已验证行为未回退）

| 旧行为 | 实测 |
| --- | --- |
| 开始咨询 → 悬浮面板 + 商品上下文 | 点 `.consult-button` 后面板出现，文本含「正在咨询：RoboArm M2 协作机械臂」；面板内关闭后面板收起、`.ai-float__trigger` 复原 |
| SKU 与顶部价格一致 | 未选时两处均 `¥ 8,680`；选 `3 kg` 后两处均 `¥ 7,980`；8 个 SKU 元素中 2 个缺货置灰 |
| 商城分类 / 分页 / 排序 | 点「传感器与视觉」→ 2 张且为 Vision Core、Sense Lite；「→」`disabled=true`；点「2」→ `page-dot--active="2"`；点「全部」→ 6 张；「价格从低到高」→ `450, 680, 1299, 1980, 2480, 8680` 严格升序 |
| 社区 7 种卡片形态 | 7 张，形态 `text / one / two / three / four / many / video`，媒体位数 `[0,1,2,3,4,9,1]`，视频卡播放按钮 1 个、时长角标 `≤60s` |
| AI 打字机 | 示例填入「如何为小型工作站选择协作机械臂？」→ 提交后采样 `5 → 12 → 19 → 28 → 29`（5 个不同长度、非递减、4 次严格增长），打字中 `.typing-cursor=true` |
| `?slots=1` | `/mall?slots=1` 渲染 6 个 `.media-slot__badge` |
| 导航 76 → 56 | 滚动前 `76px` → 滚 220px 后 `56px`，`global-header--compact` 命中 |
| reduce 降级无位移 | `prefers-reduced-motion: reduce` 下 `/community`：`.reveal` 2 个、`opacity<0.5` **0** 个、带位移 **0** 个、卡片 `transform=none` |
| 无外部请求 | `performance` 资源条目中非 `localhost:5179` / `data:` / `blob:` 的请求 **0** |
| 无紫色 | `src` 下 `紫\|purple\|violet\|#7c3aed\|#8b5cf6\|#a855f7\|#9333ea\|#6d28d9\|#c084fc` 命中 **0** |
| 门禁 | `pnpm typecheck` exit 0；`pnpm build` exit 0（153 modules）；`package.json` 与 `pnpm-lock.yaml` **零 diff**（依赖仍 5 个） |

## 四、手测偏差与留白

1. **「其他」目前没有种子文章**：3 篇种子文章分别落在运动控制与标定、视觉与感知、ROS / 仿真与工具链，所以点「其他」看到的是领域空态。这与商城"分类入口先行、不伪造商品"的既有口径一致，我按同一口径处理，**没有为凑数新增文章**；空态文案写成领域口径（不是关键词口径），措辞待文案纲要定稿后统一。
2. **探针第一版的判据我自己写错了**：AI 打字机最初判"采样序列严格单调递增"，而打字在 29 字处结束、后两次采样必然相等，于是报出 `monotonic=false`。原始采样值未变，我改的是判据（非递减 + 严格增长步数 + 不同长度数），改完**重跑了整份回归**。
3. **占位文案截断方式改过一次**：第一版只把字号降到 12px/9px，实测 1440 / 1024 下 20 个媒体槽里有 **12 个** 的文案 rect 超出槽边界（被 `overflow:hidden` 切半行）；改成小字号 + 两行 `-webkit-line-clamp` 后为 **20/20** 落在槽内。截断是设计内的，不是溢出裁切。
4. `pnpm build` 期间 lightningcss 报 `'deep' is not recognized as a valid pseudo-class`，指向 `styles/full-pages.css` 既有的 `.media-row :deep(.media-slot)`（2-2c 就存在），**不是本轮新增，也不是错误**（build 退出码 0）。
5. **未做**：任务书第二、三（3.1 分类体系重构）、六、七节的任何内容。二级筛选条当前尚不存在，其「全部」口径留到 2-2d-3 分类重构时统一落实。
6. 提交前工作区还含评审方 4 个文档条目（`docs/README.md` 索引、`docs/plan/UI-V2上线体验轮-v1.md`、`docs/plan/页面文案与呈现纲要-v1.md`、本文件的评审追加），按任务要求**一并提交、未做任何删改**。

## 五、建议处理

建议把 2-2d-1 作为停点。三条验收（社区几何断言、商城「全部」计算样式、论坛 9 领域 + 搜索/空态/清除）全部由运行时探针独立跑通，未发现旧行为回退。请评审用同一套几何探针复测 `/community`（1440 / 1024 / 650），并确认商城「全部」与论坛「全部领域」的实心胶囊是否正是所有者要的"独立视觉通道"。确认后我再按任务书开 2-2d-2（需开放问题 1、6）或 2-2d-3（需开放问题 2、3）——**本批到此停下，不自行推进批次 2**。
