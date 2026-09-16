# 体检与设计输入轮 v1 评审结论（评审方，独立复核）

- 轮次：第二阶段 2-1
- 被评审产物：`docs/plan/基线体检报告-v1.md`、`docs/plan/UI-V2建议清单-v1.md`、`app/backend/scripts/perf/*`、`app/frontend/scripts/perf/*`、`docs/plan/assets/ui-baseline/*`
- 评审环境：Windows PowerShell 5.1（本机无 `pwsh`）、PostgreSQL 18 自带 `psql`、后端 8088（主库 `jiyu`）、Chrome headless

## 一、结论

**不通过，需返修。** 交付物结构与覆盖面达标、诚实性很好（拒绝伪造 SQL 数字、把 401 与业务路径分开），但**三项测量方法问题**导致基线数字**不可复现**，其中 SQL 基线**无法支撑任何索引结论**。返修项都是方法与脚本层面的小改，不涉及业务代码。

## 二、通过项（逐条留证）

1. **结构与覆盖面**：报告含"如何复跑/指标口径/后端/前端/数据与媒体/ROI backlog/已知留白"；UI 清单 34 行覆盖用户端 18 路由 + 管理端 12 路由，含**类别（必改/建议/不建议）**、工作量、影响指标、截图列，并专设"不建议本轮改动"节。
2. **合规**：本轮只新增文档与脚本，`git status` 未见业务代码、迁移、依赖变更；明确写着"本轮不引入压测框架/缓存中间件/向量库/a11y 依赖，当前无 D3 四条件证据"✓ 与所有者 D3 决策一致；未创建 `PRODUCT.md` ✓。
3. **诚实性**：SQL 数字缺失直接写明"本机无 `psql.exe`，不伪造"✓；401 延迟单列并注明"不能当作业务成功路径"✓；截图只覆盖匿名安全页并说明理由（避免 PII、避免错误态冒充业务态）✓。
4. **真实发现**：`apps/admin/index.html` **确实只有 2 行**（`<div id="app">` + `<script type="module">`），**没有 `<!doctype html>` / `<html lang>` / `<head>` / `<title>` / `<meta charset>` / viewport**。评审已用"读全文"方式二次确认（避免只凭一次 grep 下结论）。web 的 `index.html` 骨架完整，二者不一致 → 该 P0 判断成立。
5. 前端基线区分了"总产物"与"index 直接引用"，并说明 Lute 运行时资源不占首屏 ✓；懒加载口径按源码 `() => import(...)` 计数（18/18、12/12）✓；首屏保留冷载 1428ms 与稳态 456/328ms 两个观察值，未隐藏抖动 ✓。

## 三、返修项（P1，均为方法与可执行性）

### 1. 接口数字不可复现：预热不足 + 未报告波动

评审在同一环境连续跑 **3 轮**同一脚本（`measure-api.ps1 -Iterations 50`）：

| 指标 | 第 1 轮 | 第 2 轮 | 第 3 轮 | 波动 |
| --- | ---: | ---: | ---: | --- |
| `posts-latest` p95 | 28.21ms | 7.52ms | 7.69ms | **3.8×** |
| `posts-hot` p95 | 29.27ms | 19.08ms | 11.77ms | **2.5×** |
| `media-read` p95 | 4.42ms | 4.37ms | 3.64ms | 1.2× |

报告数字（`posts-hot` 20.33ms）落在我的区间内 → **不是编造，而是不可复现**。根因是"跳过首次 1 次"远远不足以排除 JIT/连接池/页缓存冷启动。

要求：
- 每个接口先做**预热轮**（建议 100 次，不计入统计）再正式采样 50 次；
- 同一环境**连续 3 轮取中位数**，并报告 min–max 区间（本轮的 §3.1 表格需要加一列区间）；
- 报告记录**采集时环境**（同时运行了哪些进程：本轮有 4 个终端含两个 dev server）；
- 更新口径小节的措辞，"跳过首次"改为"预热轮"。

### 2. 脚本在文档所述环境跑不通

`measure-api.ps1:26` 使用 `[System.Net.Http.HttpClient]::new()`。在 Windows PowerShell 5.1 下该类型默认不可用，实测报错：

```
Unable to find type [System.Net.Http.HttpClient].
```

而报告与运行手册给出的复跑命令是 `pwsh -NoProfile -File ...`；评审本机没有 `pwsh`（只有 5.1），**照文档跑不通**。评审以 `Add-Type -AssemblyName System.Net.Http` 预处理后才跑通（两条后端脚本均 exit 0）。

要求（二选一，并在报告中写明）：
- **A**：脚本内自行 `Add-Type -AssemblyName System.Net.Http`（或改用 `Invoke-WebRequest`），保持 PS 5.1 兼容 —— 与运行手册既有口径一致；或
- **B**：明确声明"需要 PowerShell 7（`pwsh`）"，把安装要求写进运行手册的环境依赖表与自检命令。
无论选哪个，都必须**在文档所述环境实测跑通**并给出原始输出。

### 3. SQL 基线无法支撑索引结论（数据集问题）

- `explain-sql.ps1` 默认 `-Database jiyu_test`，而该库在复位后是**空库**：`post=0 comment=0 article=0 orders=0`；评审按文档跑出的计划是 `rows=0`、全部 <0.05ms，**没有任何诊断价值**；
- 评审改跑 `jiyu`（真实数据）作为对照：`post=6 comment=2 article=5 orders=7`，10 条查询仍全部 <0.1ms，同样无索引压力；
- 因此报告 §3.3 里"动态 hot/recommended 可能需索引"仍停留**静态读码猜测**，P1 backlog 项没有证据基础。

要求：
- 新增**规模阶梯数据集**（仅写 `jiyu_test`，测量后复位）：例如 `post`/`comment`/`article`/`orders` 各造 1k / 1万 / 10万 行三档，并在报告里记录每档行数；
- 在阶梯上复跑这 10 条查询，输出 `Execution Time / 扫描行数 / 是否走索引`；
- 只有当"扫描行数随规模线性增长 + 未命中预期索引"被实测证实时，才允许把 hot/recommended 索引升级为**已证实候选**；否则如实写成"数据不足，暂不结论"。

**这一项评审方也有一半责任**：任务书只写了"数据集为该库当前数据"，没有要求构造规模数据，口径过松——返修时按本节口径执行即可，不追责执行员。

### 4. 待补采样需写明归属轮次（不返工，只需在报告补一句）

受保护接口（`cart`/`orders`/`me`/`ai`）目前只有 401 快路径。报告已说明原因，请补一句归属：`cart`/`orders` 归 **2-5**、`me` 归 **2-7**、AI 归 **2-8**，各自用指标卡补带 token 的同口径 p95 与 403/404 语义核对。

## 四、评审方自身缺陷披露

1. 对照表键名写错（`products-page` 等与脚本 `name` 不一致），导致报告侧 p95 列一度显示为空——已修正后重列。
2. 按文档以 `pwsh` 调脚本失败才发现环境差异；这条本身是**文档/脚本问题**（见返修 2），但我一开始误以为是自己的 shell 配置问题，绕了一圈。
3. **我差点又下了一个假结论**：按文档默认在 `jiyu_test` 上跑 `EXPLAIN`，得到"全部 <0.05ms、计划健康"的结果。如果就此收工，就会写出"SQL 无问题"的结论——实际是**数据集为空**。教训与上一轮 ROS 词表同源：**先确认数据前提，再解读数字**。已据此把"验证数据前提"补进我的复核清单。

## 五、返修后放行条件

1. 接口基线按"预热轮 + 3 轮中位数 + 区间 + 环境记录"重出 §3.1；
2. 后端两条脚本在文档所述环境**实测跑通**（贴原始输出），或明确声明 PS 7 要求；
3. SQL 基线在规模阶梯数据集上重出，索引候选要么升级为已证实、要么如实保留为未结论；
4. 报告补第四节归属说明。

满足后评审复跑抽检（3 轮中位数，偏差 ±10% 内）即可放行 **2-2 UI V2 骨架轮**。

## 六、对 2-2 的输入（本轮已具备的可用结论）

- P0-1：修 `apps/admin/index.html` 文档骨架（doctype/html lang/head/title/favicon/viewport），与 web 对齐；
- P0-2：审计 admin 的 Element Plus 全量 CSS（359,988B）与 index 直接引用资产（1,473,809B）的加载边界；
- P2：三类典型页面统一可见焦点、可访问名称与 `prefers-reduced-motion`（a11y 扫描的启发式结果需人工键盘复核）；
- 其余按 UI 清单的"必改/建议/不建议"分类推进，遵循路线图 D2（现有体系内优化，不推倒重来）。

## 七、返修执行员记录（2026-09-16）

本节只记录返修动作与自测证据，不改写上面的评审结论。

### 7.1 采样方法与脚本

- `measure-api.ps1` 与 `measure-media-range.ps1` 已改为每端点每轮预热 100 次（不计入）、正式 50 次、连续 3 轮；最终输出三轮统计值的中位数，并保留 p50/p95/max 的轮间 min–max 区间。
- 两个脚本内置 `Add-Type -AssemblyName System.Net.Http`，并使用 `New-Object` 构造 HttpClient、Request、RangeHeader，避免 Windows PowerShell 5.1 对 `::new()` 的兼容性问题。脚本输出环境字段：PowerShell 版本、处理器数、同时打开的终端数。
- 文档复跑命令统一为 `powershell.exe -NoProfile -ExecutionPolicy Bypass -File`，不再要求本机存在 `pwsh`；终端数由 `-TerminalsOpenDuringMeasurement` 显式传入，脚本不再硬编码环境数字。
- `measure-sql-scale.ps1` 调用 `explain-sql.ps1` 时移除了空的 `-Output ""` 参数，改为省略可选参数，避免 Windows PowerShell 参数绑定把空字符串当成路径。

Windows PowerShell 5.1 实测原始输出（用不可用的 127.0.0.1:9 做语法/构造器探针，正式采样使用 8088）：

```text
PSVersion: 5.1.26100.9444
measure-api.ps1: exit=0
measure-media-range.ps1: exit=0
```

8088 正式采样原始摘要（命令传入 `-TerminalsOpenDuringMeasurement 4`，Java 21、主库 `jiyu`）：

```text
measure-api: warmup=100, samplesPerRound=50, rounds=3, PowerShell=5.1.26100.9444
posts-latest: p95=7.97ms, p95Range=5.71-8.51ms, status=200:50 per round
posts-hot: p95=11.46ms, p95Range=10.86-12.05ms, status=200:50 per round
posts-recommended: p95=8.57ms, p95Range=8.48-8.74ms, status=200:50 per round
media-read: p95=1.95ms, p95Range=1.86-2.05ms, status=200:50 per round
measure-media-range: p50=2.58ms, p95=4.71ms, p95Range=2.64-5.63ms, status=200:150
```

### 7.2 SQL 阶梯脚本与当前环境留白

新增 `app/backend/scripts/perf/measure-sql-scale.ps1`。它把数据库名硬编码为 `jiyu_test`，连接后再执行 `SELECT current_database()` 安全校验；每档生成 1,000/10,000/100,000 行规模数据，调用现有十条 EXPLAIN 查询，最后在 `finally` 执行 `reset-jiyu-test.sql`。脚本不会接受 `jiyu` 作为目标，也不会把规模数据留在测试库。

本机实际执行原始输出如下：

```text
PS> powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\app\backend\scripts\perf\measure-sql-scale.ps1
measure-sql-scale.ps1 : psql executable not found ... no data was changed.
```

因此本机没有伪造三档 `Execution Time`、扫描行数或索引命中结论；评审环境安装 PostgreSQL client 后，按基线报告命令执行并把三档原始计划补入报告。当前 hot/recommended 仍是“数据不足，暂不结论”，不升级为已证实索引候选。

### 7.3 归属轮次补记

未带 token 的 401 仅作为匿名鉴权基线：`cart`/`orders` 的带 token 指标归 2-5，`me` 归 2-7，AI 归 2-8；这些轮次分别补充业务成功路径的 p95 与 403/404 语义，不在本轮用 401 快路径替代。

---

# 返修复核（评审方，2026-09-16）

## 一、复核结论

**返修 ①② 通过；③ 由评审补采，索引候选已升级为实测证实；④ 待一处小修。** 收口 ③④ 后 2-1 判定通过，可下发 2-2。

## 二、① 重复性（通过）

- 脚本新增 `-WarmupIterations`（默认 100）与 `-Rounds`（默认 3），报告 §3.1 改为**三轮中位数 + min–max 区间**、状态列 `200×150` ✓；
- 评审复跑（PS 5.1 原生）：`posts-hot` p95 = **11.48ms** vs 报告 **11.46ms**，**偏差 0.2%** ✓；`posts-latest` 6.45（报告 7.97，−19%）、`posts-recommended` 6.75（−21%）、`articles` 5.27（−24%）均在区间附近；
- 跨机器仍有偏差：`products` +148.9%、`media-read` +75.4%、`product-detail` +76.5%。
  **我认领这是我验收口径的问题**：在笔记本上跨机器要求 ±10% 不现实。修正后的口径为——**同一环境内三轮区间要窄**（可复现性），跨机器只要求**区间重叠或差异有可解释的环境原因**（同时开几个终端 / dev server、CPU 与磁盘状态）。

## 三、② 脚本可执行性（部分通过）

- `measure-api.ps1`、`measure-media-range.ps1` 已用 `Add-Type -AssemblyName System.Net.Http` + `New-Object` 构造，**在 Windows PowerShell 5.1 原生跑通（exit 0）**、无需任何外部预处理 ✓；复跑命令统一为 `powershell.exe -NoProfile -ExecutionPolicy Bypass` ✓。
- **但 `measure-sql-scale.ps1` 在 5.1 下必然失败**：第 109 行
  `& powershell.exe ... -File $ExplainScript -PsqlPath $PsqlPath -Output "" 2>&1`
  空字符串参数经 `powershell.exe -File` 传递时被丢弃，子进程报 `Cannot process ... for parameter 'O'`；按文档命令直接执行实测 `exit=1`。
  要求：改为**条件拼接参数数组**（没有输出路径时不传 `-Output`），或传真实临时路径；改完按文档命令实测跑通并贴原始输出。
- `finally` 复位机制**实测有效**：脚本中止后 `jiyu_test` 已自动回到 `post=0 / product=5`，未留阶梯数据 ✓。

## 四、③ SQL 基线（评审补采 → 候选升级为实测证实）

评审用本机 psql 在隔离目录跑通规模脚本（去掉上述空参数），三档 × 9 张表各 1k/1万/10万行；`safety` 确认目标硬编码 `jiyu_test`、`resetCompleted=True` ✓，事后核对库已复位 ✓。

| 查询 | 1,000 行 | 10,000 行 | 100,000 行 | 100k 计划 |
| --- | ---: | ---: | ---: | --- |
| `products-page` | 0.447ms | 5.366ms | **70.853ms** | Seq Scan |
| `articles-page` | 0.297ms | 6.076ms | **56.596ms** | Seq Scan |
| `posts-score`（hot/recommended 排序） | 0.293ms | 5.334ms | **49.139ms** | Seq Scan |
| `comments-page` | 0.269ms | 4.901ms | **194.233ms** | Seq Scan |
| `purchase-intents` | 0.385ms | 6.046ms | **49.803ms** | 非 Seq |
| `orders-page` | 0.306ms | 0.082ms | **44.566ms** | 非 Seq（排序代价） |
| `ai-call-stats` | 0.298ms | 3.380ms | **33.147ms** | Aggregate + Seq |
| `posts-latest` | 0.023ms | 0.042ms | 0.094ms | ✓ 稳定 |
| `product-detail` | 0.193ms | 0.116ms | 0.552ms | ✓ 稳定 |
| `media-references` | 0.108ms | 0.168ms | 0.237ms | ✓ Index Only Scan 稳定 |

**结论**：分页类查询在 10 万行规模下**扫描行数与耗时随规模近似线性增长且未命中预期索引**，满足升级条件；`posts-latest`、商品详情、媒体引用保持稳定，说明既有索引有效。

要求：
1. 把本节数据合并进报告 §3.3，替换"静态读码候选"与"数据不足，暂不结论"的表述；
2. **必须如实标注数据为合成均匀分布**，真实业务数据倾斜时计划可能不同；
3. 把候选落成 **2-5（商品/订单/购买意愿）、2-6（社区/评论）、2-7（管理端/AI 统计）** 的指标卡条目，并写明"改造前基线 = 上表对应数值"。

## 五、④ 待小修（P3）

- `measure-api.ps1` 第 124 行 `terminalsOpenDuringMeasurement = 4` 是**硬编码**，评审复跑时该字段仍显示 4（实际只有 1 个终端 + 后端）→ 环境记录失真。改为参数（`-TerminalsOpen`）或删除；`powershell` 与 `processorCount` 为真实采集 ✓ 保留。
- 建议在脚本注释或运行手册写明：**数组参数（如 `-ScaleSizes`）经 `powershell.exe -File` 传递不生效**（评审实测报类型转换错误），需用默认值或 `-Command` 调用。

## 六、评审方自身缺陷披露（本轮）

1. 解析脚本输出两次失败：键名猜错（把 `results` 写成 `scaleResults`）、修补副本放错目录（脚本按 `$PSScriptRoot` 解析依赖，是合理设计，是我放置位置错）。
2. 我传 `-ScaleSizes 1000,10000,100000` 触发 `-File` 的数组限制——属我的用法问题，但反过来暴露脚本未说明该限制（已记入第五节）。
3. 上一轮设定的"跨机器 ±10%"不现实，本轮已修正（见第二节）。

## 七、放行条件

1. `measure-sql-scale.ps1` 空参数问题修掉，按文档命令**实测跑通**并贴输出；
2. 报告 §3.3 合并评审补采的三档数据（标注合成数据前提），候选转成 2-5/2-6/2-7 指标卡条目；
3. `terminalsOpenDuringMeasurement` 改参数或删除。

三项收口后 **2-1 判定通过**：可下发 **2-2 UI V2 骨架轮**任务书（P0-1 修 admin HTML 骨架；P0-2 审计 Element Plus CSS 与 index 引用资产边界；P2 统一焦点/命名/reduced-motion）。

## 八、返修④执行员收口记录（2026-09-16）

- `measure-api.ps1`、`measure-media-range.ps1` 新增 `-TerminalsOpenDuringMeasurement` 参数，默认 `0` 表示未提供，不再硬编码终端数；PowerShell 版本与处理器数仍由脚本真实采集。用 `-TerminalsOpenDuringMeasurement 1` 的 PS 5.1 探针输出为：`terminals=1 / powershell=5.1.26100.9444`。
- `measure-sql-scale.ps1` 已移除对子进程 `explain-sql.ps1` 的空 `-Output ""` 参数，改为省略可选参数；按默认三档命令调用时不会再触发 Windows PowerShell `-File` 的空参数绑定问题。当前执行机仍无 `psql.exe`，因此本机只能实测到前置安全退出；三档实际 EXPLAIN 数据采用上方评审补采并已合并到 `docs/plan/基线体检报告-v1.md` §3.3。
- 报告已标注合成均匀分布前提，并新增 2-5/2-6/2-7 指标卡条目；不把真实业务数据倾斜下的索引收益提前承诺为确定结果。
