# 知识库汇总与飞书导入轮 v1 Review

> 交付：`docs/kb/`（42 文件：00–09 结构 + 10 张模块卡 + ai/ 评测集资产 + 飞书导入包 20 份副本与 2 份 README）+ `docs/README.md`（kb 分区与索引）+ 执行记录。
> 评审基点：`622f469`；零代码/迁移/依赖改动，不启动前后端、不连库、不发模型调用。
> 本轮完成后，第二阶段路线图（2-1 至 2-10）全部轮次闭环。

## 一、结论

**通过。**

1. **结构严格对齐既定决策**：`docs/kb/` 顶层恰为路线图 §六 定义的 00–09 十单元 + 两个获授权新增（`ai/` 评测集资产、`飞书导入包/`），无白名单外文件（`git status` 恰 1 修改 + 43 新增）。
2. **四项文档门禁全部通过（评审独立复跑）**：
   - 脱敏扫描 43 文件（含执行记录本体）：MIMO_KEY 精确匹配、DB_PASSWORD、JWT 形态、密码字面量、邮箱、手机号——**全部 0 命中**；
   - 断链检查 **268 内链 / 0 断链**（含包内链接与执行记录）；
   - 导入包一致性 **20/20 份副本与源页逐字节一致**（`ai/评测集-v1.json` 按任务书口径不进包、包内 ai/README 承接说明，包根 README 为唯一新增说明页）；
   - 结构检查：顶层单元、42 文件清单、10 模块卡八要素、41 页页首来源口径逐项核对一致。
3. **评测集资产归档正确**：`docs/kb/ai/评测集-v1.json` SHA-256 复算 == `5354B34D…C8432`（与 2-9 入库记录一致），原样字节复制、无重序列化——2-9 的可复测资产从此长期保存在仓库。
4. **事实溯源抽查通过**：`07-指标卡` 的数字与源轮文档逐字一致且每条挂源路径+原文行号；`04-数据字典` V23/V24/V25 描述与真实迁移文件对应、并做了 V1–V25 与 17 个 `@TableName` 实体的静态双向核对（184 列、迁移/实体独有列均为 0）；`06-ADR` 的三条"已评估未采纳"均挂证据（缓存 D3 未满足、pg_trgm 未安装、概览合并候选实测退化 2.080 倍）；`08-踩坑` 连评审自身的截图非确定性假差异都如实收录并挂 Review 路径。
5. **诚实性亮点**：保留 2-9 检索卡"如实放弃"不因流程通过而称质量达标；对骨架早期"不建外键"与现行迁移的实际差异、V11 注释与后来事实的差异做"以迁移/当前实现为准 + 标注历史差异"处理，不改写任何规范或 Review。

## 二、完整文件清单与推荐阅读顺序

44 项改动（1 修改 + 43 新增）逐文件清单见执行记录 §一（逐文件列出，无目录名代指）。推荐阅读顺序见执行记录 §二（00 → 01 → 02 → 十模块卡 → 04 数据字典 → 07 指标卡 → 06 ADR → 08 踩坑 → 05/09 → ai/README 与冻结 JSON → 飞书导入包 README）。

`docs/README.md` 变更：四类分区表新增 `kb/` 行（状态"2-10交付待评审；仓库原文为准"）、plan 分区新增本轮执行记录索引、新增"kb：知识库发布面与手工导入"小节（首页/AI 资产/导入说明三条指针）——原有内容零删除。

## 三、行为差异与兼容影响

- 纯文档轮，零代码/接口/路由/视觉影响；无迁移（两库保持 V25，本轮未连库，如实声明未做运行时核对）。
- **"仓库=事实源，飞书=发布面"边界得到执行**：所有 kb 页页首声明"发布面摘要，以仓库原文为准"；导入包内仓库素材用绝对路径文字说明并注明飞书不可点；未做任何 API 同步（D 系列决策边界）。
- **导入包是逐字节副本**：修改必须发生在 `docs/kb/` 源页并重新复制，包内直改会被下次一致性检查发现——这是有意的治理设计。

## 四、独立验证

1. **范围与结构**：`git status` 恰为白名单路径；顶层 12 单元逐名与路线图 §六 + 两个授权新增一致；模块卡 10 张 × 八要素齐全。
2. **脱敏（评审独立扫描，含执行记录本体 43 文件）**：MIMO_KEY/DB_PASSWORD 精确匹配、JWT 形态、邮箱/手机号正则、密码字面量——全部 0 命中（与执行者 42 文件口径一致，评审多扫了执行记录亦 0）。
3. **断链（评审独立扫描）**：268 内链 0 断链、0 外链违规（外链仅允许 http(s)）。
4. **一致性（评审独立比对）**：20/20 副本逐字节一致；`评测集-v1.json` 归档哈希与 2-9 记录一致；包根 README 为唯一预期差异。
5. **事实溯源（评审抽查）**：07-指标卡抽样 7 行数字/结论与源文档逐字一致（hot 601.514→240.471、8/15、38/80、误删 1→0 等）；04 数据字典 V23–V25 与真实迁移文件对应；06/08 的证据路径全部真实存在。
6. **文档门禁方法复核**：执行者的脱敏正则设计（手机号加字母数字边界避免把 SHA-256 片段当号码）、断链"忽略锚点只查文件"、绝对源路径"文字说明不计入链接总数"三项口径均合理且与评审复跑结果一致。

## 五、偏差与留白

- **评审勘误（本评审认领）**：评审在 2-6/2-8 两份 Review 概述中写的指标卡数量（"12 张""11 张"）与执行记录按标题逐项盘点的实际数量（2-6=14、2-8=14，全阶段合计 39 张）不一致——概述计数不准，**以 KB `07-指标卡.md` 的标题级盘点为准**；该差异只涉及评审概述的计数口径，不影响各轮"实测达标/如实放弃"结论。执行者按协作规则未改写评审原文、仅在 KB 摘要中标注存疑，处理正确。
- **KB 摘要的性质**：各页是"发布面摘要"，不是新的事实源；页内与原文冲突时以原文为准（页首已声明）。后续模块演进时 KB 需随轮更新，否则会滞后——路线图 §七"知识库最后补写成回忆录"的提醒在此轮之后依然成立。
- **未执行/待所有者**：未登录飞书、未验证导入后渲染与相对链接保留（手工导入后由所有者复核）；静态列名核对不替代运行时 DDL 检测；六类脱敏检测不宣称覆盖任意自由文本 PII。
- **仍挂账的待所有者裁决（沿袭前几轮，非本轮范围）**：AI 检索能力变更（MIN 价格标注/stock/spec/POST 召回契约，2-9）；发布侧媒体校验（2-8）；TEMP 大文件（答案原文/台账）未归档，复测回源执行记录。
- 本记录结论段由评审维护；执行者未自评验收结论、未改写任何 Review。

## 六、飞书导入记录（审批者执行，2026-10-06）

**所有者决策变更**：原"飞书由所有者手工导入、不做 API 同步"边界由所有者确认解除（聊天确认，选择"路线 A：审批者经 Lark CLI 导入"）。本节记录实际导入；仓库原文仍为唯一事实源，飞书为发布面。

- **方式**：本机安装 Lark CLI（@larksuite/cli 1.0.97），所有者完成应用配置与 docs/drive/wiki 范围的用户 OAuth 授权；文档以 `wiki +node-create`（建节点）+ `docs +update overwrite`（写入 Markdown）创建，内容与 `docs/kb/飞书导入包/` 逐字一致（仅当文件首行 H1 与导入标题重复时去掉该行，标题由飞书文档承载）。
- **目标**：飞书知识库空间 `robot`（space_id `7693513715244600251`，租户"用户664614的组织"）。
- **结果**：20/20 成功——"00-项目主页"为知识库首页，其余 19 篇（协作机制、架构与领域模型、10 张模块卡、数据字典、测试与验收、决策记录与 ADR、指标卡索引、踩坑与红线、演示动线、AI 冻结评测集资产）挂为其子节点；结构核对 19 子节点齐全，内容抽查（指标卡索引）表格/引言块渲染正常。
- **说明**：① 各篇最终标题取自各 md 的 H1（如"协作机制""模块卡：auth（含admin认证）"），未保留"01-"文件序号前缀，树内顺序即导入顺序（同 README 顺序），所有者可在飞书内手动调整排序；② 评测集 JSON 按既定口径不入飞书，仅归档仓库 `docs/kb/ai/评测集-v1.json`；③ 空间内既有的"未命名文档"为所有者自建，未触碰；④ 相对链接在飞书中为不可点的文字说明，仓库绝对路径注明"飞书中不可点"，回仓库读源文。
- **首页链接**：https://zcnd91mm0dfw.feishu.cn/wiki/Bn2hwV2SPiBQs5kjPsIcjCegnyc
- **逐篇链接**：01-协作机制 https://zcnd91mm0dfw.feishu.cn/wiki/FY2Qw2BKIiDe9Mk9ygtcxoxuntG ；02-架构与领域模型 https://zcnd91mm0dfw.feishu.cn/wiki/Cqo4w9YTQia3FzkSPHvcptejnYf ；auth https://zcnd91mm0dfw.feishu.cn/wiki/EefdwMXe6iFULXkEc9IcwS38nQh ；product https://zcnd91mm0dfw.feishu.cn/wiki/R3Wiwy2lmi0eiWktReCcdyvYnze ；cart https://zcnd91mm0dfw.feishu.cn/wiki/V7YNwV5cAij2o1k8yZdc6XLQnbd ；order https://zcnd91mm0dfw.feishu.cn/wiki/If7Nw9HiMizXfzkDFlcc9X0cnlc ；community https://zcnd91mm0dfw.feishu.cn/wiki/YCSGw0WdAiF1sckXSFFcn8npn2c ；interaction https://zcnd91mm0dfw.feishu.cn/wiki/GmhHw7FloiImyrk0gH0chlqbnYg ；purchase-intent https://zcnd91mm0dfw.feishu.cn/wiki/BV8awSpsJilvT0kjkvqc3htznkd ；ai https://zcnd91mm0dfw.feishu.cn/wiki/PeOSw1xZLiXD6vk09eBcVce2nhe ；media https://zcnd91mm0dfw.feishu.cn/wiki/QNVSwj0TtiHpSAkr1JzczDrfnNd ；user/admin https://zcnd91mm0dfw.feishu.cn/wiki/U57MwMzPxibTsSks0iLc5DvBnng ；04-数据字典 https://zcnd91mm0dfw.feishu.cn/wiki/Ixhlwfoqyi11j4kz72gc47sbneb ；05-测试与验收 https://zcnd91mm0dfw.feishu.cn/wiki/WSFKwDyBfiGio3kcGsvcGGnenJg ；06-决策记录与ADR https://zcnd91mm0dfw.feishu.cn/wiki/ASdzwqWGgiyWUukj5kJckVkdnYf ；07-指标卡 https://zcnd91mm0dfw.feishu.cn/wiki/Eot4w1MKwiVt91kf0nWc3yhHnZf ；08-踩坑与红线 https://zcnd91mm0dfw.feishu.cn/wiki/RnLQwiWRSiwCyxkzLHucL3bln3c ；09-演示动线 https://zcnd91mm0dfw.feishu.cn/wiki/MLZjwbJ23i8ParkShaIchB0wnhf ；AI 冻结评测集资产 https://zcnd91mm0dfw.feishu.cn/wiki/Nt9FwIBYliTZtOkcsSicnBE0nNb 。
- **凭据安全**：CLI 凭据与 OAuth token 仅存本机 CLI 配置；未写入仓库、日志或本文档。

## 七、知识库改版（求职/学习导向，2026-10-06）

**所有者要求**：整册按参考范本（外部「项目创研录」知识库）改造为求职/学习导向——简历/API 文档/开发路线/亮点难点/面试题/配置，尽量详细，含文档间关联。仓库 side 不做改动（本册内容为发布面讲解，数字与结论均源自已入库 Review 与指标卡）。

**改版后结构**（根层 9 项；原 19 页全部保留并下移至「工程档案」）：

- 机域 · 项目知识库（根页改版：项目是什么/技术栈/学习方法/子页导航）
- 项目简历示例（粗略版 + 精修版；每条亮点链接到对应深入页）
- API 文档（86 个前端调用/11 模块 端点表，含鉴权与信封约定）
- 项目开发路线图（技术栈/目录/依赖方向/真实开发顺序）
- 项目开发路线（从0开发）——13 个子页，逐模块：相关文件/从0做了什么/关键决策与坑/实测证据
- 项目亮点与难点——7 篇深入页：背景问题→方案→为什么→实测证据→面试怎么讲
- 面试问题汇总（真实场景）——50 题，按 7 个模块分章
- 项目配置（环境依赖/环境变量/yml 关键项/启动步骤/门禁命令/测量脚本）
- 其他资料与延伸阅读（仓库文档地图/方法论/学习路线/FAQ）
- 工程档案（原 19 页：模块卡×10、数据字典、指标卡索引、ADR、测试与验收、协作机制、架构与领域模型、踩坑与红线、演示动线、AI 冻结评测集资产）

**链接**：根页 https://zcnd91mm0dfw.feishu.cn/wiki/Bn2hwV2SPiBQs5kjPsIcjCegnyc ；从0路线容器 https://zcnd91mm0dfw.feishu.cn/wiki/KMu6w3QKwirjFckjWyQceUCZn8c ；亮点与难点容器 https://zcnd91mm0dfw.feishu.cn/wiki/GBopwXcaginGqSkQXgscVokOnNg ；工程档案容器 https://zcnd91mm0dfw.feishu.cn/wiki/SCIuwWqDHitvpLkacJbcvoo0nwh 。逐篇链接（新增 28 篇）见下表。

| 页面 | 类型 | 飞书链接 |
| --- | --- | --- |
| 项目简历示例 | 顶层 | https://zcnd91mm0dfw.feishu.cn/wiki/QQHmwmAnciBGbvkv8CJc70kondd |
| API 文档 | 顶层 | https://zcnd91mm0dfw.feishu.cn/wiki/IU3cwxzuNiEpHVkfUoncJ2hfnPs |
| 项目开发路线图 | 顶层 | https://zcnd91mm0dfw.feishu.cn/wiki/JBPfwAYt9ioqSbky56ec3GOqnee |
| 从0开发 · 工程骨架与规范 | 从0路线子页 | https://zcnd91mm0dfw.feishu.cn/wiki/HiPqwy8auiZnI9koifacDCsvnqh |
| 从0开发 · 用户与认证 | 从0路线子页 | https://zcnd91mm0dfw.feishu.cn/wiki/I2oaw06fJiECfgkgqjbc7jmvnuf |
| 从0开发 · 商品与库存 | 从0路线子页 | https://zcnd91mm0dfw.feishu.cn/wiki/Ki8Mw4Qa7i0BrGkmjzccr6dvn7e |
| 从0开发 · 购物车 | 从0路线子页 | https://zcnd91mm0dfw.feishu.cn/wiki/JfIXwFSdTim8rHktNafcgAmunTc |
| 从0开发 · 订单与沙箱支付 | 从0路线子页 | https://zcnd91mm0dfw.feishu.cn/wiki/XfwwwLS1SiiwswkxQUvcc8DVnhc |
| 从0开发 · 社区内容 | 从0路线子页 | https://zcnd91mm0dfw.feishu.cn/wiki/Uk54wKDQEiUGC0kI0m1cxeeonNh |
| 从0开发 · 互动与个人中心 | 从0路线子页 | https://zcnd91mm0dfw.feishu.cn/wiki/OsaMwPwPuihMmkkTFnVclflSnUd |
| 从0开发 · 购买意向 | 从0路线子页 | https://zcnd91mm0dfw.feishu.cn/wiki/TKAvw7A2NiMQymkxrzUcNCnZnkb |
| 从0开发 · AI 助手 | 从0路线子页 | https://zcnd91mm0dfw.feishu.cn/wiki/Rk2bwTHOGi4TXFkmWJ4cvIDRned |
| 从0开发 · 媒体与存储 | 从0路线子页 | https://zcnd91mm0dfw.feishu.cn/wiki/ZREcwpB8iiCnOdkCTDdc9MAPnAc |
| 从0开发 · 管理端 | 从0路线子页 | https://zcnd91mm0dfw.feishu.cn/wiki/WkXAwDVeOigcNLkuiAzc1rxxnLb |
| 从0开发 · 前端视觉统一迁移 | 从0路线子页 | https://zcnd91mm0dfw.feishu.cn/wiki/Qk59wrkLjiy7k8krE39cwfb5nZd |
| 从0开发 · 性能与质量专项 | 从0路线子页 | https://zcnd91mm0dfw.feishu.cn/wiki/EyepwMeKgiVP5pkDrPKcCAU1n17 |
| 亮点 · 会话安全与令牌治理 | 亮点子页 | https://zcnd91mm0dfw.feishu.cn/wiki/ULDPwVfmXikAJtked3GcOqlcnng |
| 亮点 · 订单幂等与库存一致性 | 亮点子页 | https://zcnd91mm0dfw.feishu.cn/wiki/OcSswr4m9iaCpik1nfEcUUtGncb |
| 亮点 · 媒体孤立清理的 TOCTOU 修复 | 亮点子页 | https://zcnd91mm0dfw.feishu.cn/wiki/LRndwEWAGiDaHWkneGOcTbOrnDg |
| 亮点 · 互动计数一致性与 advisory lock | 亮点子页 | https://zcnd91mm0dfw.feishu.cn/wiki/V7ztwO3C2iel9IkXmkDcFq0Hndg |
| 亮点 · 列表查询性能优化 | 亮点子页 | https://zcnd91mm0dfw.feishu.cn/wiki/KnnlwRjdDiELhGkkVAyc9Id1nFh |
| 亮点 · AI 质量评测方法论 | 亮点子页 | https://zcnd91mm0dfw.feishu.cn/wiki/JAPQwxjH2iFH7YkXzsEcIaTunBf |
| 亮点 · 前端视觉回归方法论 | 亮点子页 | https://zcnd91mm0dfw.feishu.cn/wiki/TmGkwPxeXiVdTUkEw5VcEq6OnHf |
| 面试问题汇总（真实场景） | 顶层 | https://zcnd91mm0dfw.feishu.cn/wiki/T2a4wp8dLi7QM1kPQsvcmEGpnyf |
| 项目配置 | 顶层 | https://zcnd91mm0dfw.feishu.cn/wiki/FnHTwWN8CiK36YkNwnQcMZJZnId |
| 其他资料与延伸阅读 | 顶层 | https://zcnd91mm0dfw.feishu.cn/wiki/WfSPwBbRcidcUzkRpArcwpBbnFd |

**说明**：① 新增 28 篇（含 2 个容器页）全部内容逐篇写入并抽查；② 原 19 页未改内容、仅改挂载位置（工程档案下）；③ 根页改版后标题为「机域 · 项目知识库」；④ 内容依据全部来自仓库已入库文档（Review/指标卡/迁移/源码），未引入未经验证的结论；⑤ 改版草稿与导入脚本在 TEMP，未新增仓库文件。

## 八、知识库美化与内容修正（2026-10-06，审批者执行）

**所有者要求**：参考外部范本（「项目创研录」知识库）**美化**，吸收其中有用的格式、样式与**文档间关联**。

**做成的效果**（11 个页面升级为富文本 XML）：

| 手段 | 用在哪 | 效果 |
| --- | --- | --- |
| 高亮块 callout（emoji + 配色） | 首页、简历、路线图、3 个容器、面试、配置、其他资料、订单亮点 | 关键提示、用法说明、安全约定一眼可见 |
| **文档引用 cite（可点击）** | 全册共 **90 处**跨页引用 | 点一下直接跳到目标文档，不再依赖纯文字文件名 |
| 表格（浅灰表头 + 列宽） | 首页速览、路线图技术栈、API 端点表、配置项、面试索引 | 信息密度与扫读性提升 |
| 画板（mermaid） | 路线图「整体架构图」、订单亮点「状态机图」 | 架构分层与订单流转可视化 |
| 自动编号标题（seq auto） | 全部 11 页 | 章节目录层次统一 |
| 有序/无序列表、行内代码 | 全部 11 页 | 步骤与要点更清楚 |

**内容修正在美化过程中产生（重要）**：为画订单状态机图而逐条核对代码，发现并修正了两处事实问题——① 草稿曾写「任意非终态可取消」，实际**只有待支付订单可取消**（条件 UPDATE 带状态与归属双条件）；② 补充了此前未记录的事实：**待支付超时 30 分钟自动取消定时任务**（每分钟扫描，条件迁移保证多实例只有一个实例回补库存）。修正落在「亮点·订单幂等与库存一致性」与「从0开发·订单与沙箱支付」两页，并新增真实状态机表（迁移/触发方/原子条件）。

**校验**：11 页逐个 `docs +fetch` 复核——跨页引用全部解析为带标题的可点击引用（未解析 0），两处画板已生成真实画板对象（带 token），callout 与表格渲染正常。原 19 页工程档案内容未改。

**说明**：本次美化只改飞书侧呈现，草稿（XML）与导入脚本留在 TEMP，未新增仓库文件；事实与数字仍以仓库 Review 与指标卡为准。

## 九、「项目配置相关文件」页（2026-10-06，审批者执行）

**所有者要求**：参考范本知识库的同名页（其格式为：callout 说明"解释都在注释里" → 按"一、二、三"分节 → 每文件一节并贴**完整源码**），在 robot 知识库补齐同名页。

- **页面**：https://zcnd91mm0dfw.feishu.cn/wiki/U5jQwRbPTiuVyFkHHxRcx60KnGd （所有者创建的空页，内容由审批者填充）
- **收录文件（17 个，均为仓库真实文件全文，约 1030 行）**：
  - 一、项目初始化与配置：`app/backend/pom.xml`、`JiyuApplication.java`、`application.yml`、`application-dev.yml`、`.env.example`
  - 二、安全与令牌：`SecurityConfig.java`、`JwtAuthenticationFilter.java`、`JwtTokenProvider.java`、`AdminAccountInitializer.java`
  - 三、公共底座（common）：`ApiResponse.java`、`ErrorCode.java`、`GlobalExceptionHandler.java`、`MybatisPlusConfig.java`、`AuditMetaObjectHandler.java`、`BaseDO.java`、`RedisStringStore.java`
  - 四、前端配置：`apps/web/vite.config.ts`（admin 同构，注明）
- **挂载位置**：移入「项目开发路线（从0开发）」之下作为第 14 个子页——与范本把该页挂在开发路线下的做法一致。
- **脱敏预检**：收录前核对了 `application-dev.yml` 与 `.env.example`——全部为 `${DB_PASSWORD}` 类占位符与 `replace-with-*` 样例值，无真实密钥。
- **校验**：渲染后 4 大节 / 17 个文件节 / 17 个代码块 / 3 个跨页引用（从0开发、亮点与难点、项目配置口径页），XML 转义无遗漏。

## 十、配置页源码注释补齐（2026-10-07，审批者执行）

**所有者要求**：参考范本做法，给「项目配置相关文件」页展示的源码**补齐注释**（范本的做法是"代码注释即文档"）。

- **提交**：`0b5baa9 refactor(backend): 补充配置与公共底座代码注释`（17 文件，+145/-19，**仅注释与说明性文字，无任何逻辑变更**）。
- **注释口径**（遵守代码质量规范 §2"写为什么"）：类级 Javadoc 补职责边界与关键取舍（如 SecurityConfig 的双两层授权、JwtAuthenticationFilter 零查库的代价、RedisStringStore 门面的 TTL 纪律、GlobalExceptionHandler 的双轨约定）；pom.xml 按依赖组补注释（JWT impl 设 runtime 防绕过、Spring AI BOM 锁定等）；application.yml 补配额/超时/上限的缘由；vite.config.ts 补分包与代理设计动机。
- **门禁**：`mvn -q spotless:apply`（修正 7 处格式）→ `mvn -q verify` 全绿 → 前端 `format:check` 与 `typecheck` 通过。
- **飞书同步**：「项目配置相关文件」页已用注释后的新代码重新生成（17 个代码块，页面长度 42852 → 49125）。
- **所有者注意**：后续再修改这 17 个文件的注释/实现，记得同步更新飞书页（或叫我重新生成）。

## 十一、「项目配置相关文件」补数据库表结构节（2026-10-07，审批者执行）

**所有者要求**：范本同名页含「数据库表 schema.sql」一节，机域对应补齐数据库部分。

- **做法**：机域无单一 schema.sql，表结构由 V1–V25 迁移演进而成——故从隔离测试库 `jiyu_test` 用 `pg_dump --schema-only` 导出**当前完整 DDL**（17 张表 / 184 条中文列注释 / 全部约束与索引；184 列与数据字典双向核对一致），按表拆成 17 个小节（建表语句 + 该表列注释 + 约束与索引归组），追加为「项目配置相关文件」页的「五、数据库表结构（Flyway V25 当前快照）」节。
- **callout 说明**：以 `db/migration` 为唯一事实源；附只读复现命令 `pg_dump --no-owner --no-privileges --schema-only -U postgres -d jiyu_test -T flyway_schema_history`。
- **页面规模**：追加速度后页面总长 85825（5 个 h1 / 35 个 h2 / 35 个代码块）。
- **导出注意**：pg_dump.exe 输出 CRLF 且每条语句前置 "-- Name: …" 注释块，解析脚本先归一化换行、剥离前置注释块再按表归组（含 `\restrict` psql 元命令过滤）。

## 十二、数据库节位置调整（2026-10-07）

按所有者要求，把「数据库表结构（Flyway V25 当前快照）」从页尾独立节移入「一、项目初始化与配置」之下（1.5 环境变量样例之后，即 1.6），17 张表降为三级标题；安全/公共底座/前端配置三节顺延。整页 4 个 h1 / 18 个 h2 / 18 个 h3 / 35 个代码块，结构核对无误。

## 十三、数据库节改为单一 schema.sql（2026-10-07）

按所有者要求，把「数据库表结构」从 17 个逐表小节改为**一个完整 schema.sql 代码块**（与范本同款）：内容为 pg_dump 从隔离测试库导出的 V25 全量 DDL（已剥离 `\restrict` 元命令），含 17 张表、184 条中文列注释、全部约束与索引；callout 说明"没有手写 schema.sql、以 db/migration 为唯一事实源"并附只读复现命令。页面 18 个代码块 / 18 个 h2，逐表小节已全部移除（渲染核对无残留）。

## 十四、数据库节改为手写整理版 schema.sql（2026-10-07，审批者执行）

**所有者要求**：pg_dump 版太冗长，允许手写 schema.sql，只要最终表一致。

- **产出**：`docs/kb/schema-v25.sql`（手写整理版，入库归档）——按业务域分组（用户/商品/购物车/订单/社区/互动/购买意向/AI/媒体），约束内联进表定义，identity 内联，保留全部 184 条中文列注释与全部索引；去掉 pg_dump 的 SET 样板与 `\restrict` 元命令。
- **一致性验证（严格）**：创建临时库 `jiyu_schema_check` 执行手写 schema，与 `jiyu_test` 做语义比对——表清单 / 逐列（类型、可空、默认值、identity）/ 全部约束（pg_get_constraintdef）/ 全部索引（indexdef）/ 序列，**五类逐项完全一致**。
- **过程中发现并修正**：CHECK 约束的存储文本与写法相关（迁移用 `IN ('A','B')` 形式，deparse 与显式数组转换形式不同但语义等价）——手写版已按迁移的 IN 原文书写，比对通过。
- **飞书同步**：「项目配置相关文件」页数据库节替换为手写版（rev 30），callout 注明验证方法与"以 db/migration 为唯一事实源"；schema 快照归档于 `docs/kb/schema-v25.sql`（后续迁移演进后需重新生成校验）。

## 十五、数据库节补 ER 图与逐表详细解读（2026-10-07，审批者执行）

**所有者要求**：参考范本（ER 关系图 + 「详细字段与表详情解读」），补到「项目配置相关文件」页。

- **ER 表关系图**：mermaid erDiagram 画板，17 个实体（各列 PK/FK/唯一与关键业务列）+ 20 条关系线；**明确区分两类关联**——数据库强制外键仅 AI 会话域（4 条）与媒体归属（1 条），其余 15 条为应用层关联（内容引用是 URL 匹配、互动是关系表），并在 callout 说明这层取舍与媒体引用保护的关联。
- **详细字段与表详情解读**：17 个表小节，每节 = 字段明细表（字段/类型/可空/默认/**库内中文注释**——直接取自真实库 information_schema 与 pg_description，与 schema.sql 同源）+ 解读段（职责、设计要点、索引原因、关联页指引）。17 张表标题已用表级注释修正（初版误用第一列注释，重发修正）。
- **校验**：整页 rev 39——画板 1、表格 17（17 张字段表 + 结构性表格）、代码块 18（含 schema.sql 全量）、跨页引用正常。

## 十六、配置页样式美化与内容修正（2026-10-07，审批者执行）

**所有者要求**：「样式调好看一点」。

**先纠正两个此前的错误结论（此前记录有误，以本节为准）**：

- **「飞书丢弃单元格 background-color」不成立**。此前用 `docs +fetch --detail simple` 回读发现颜色属性为 0 就此判定无效，实为**回读级别造成的假象**：`--detail simple` 会丢掉全部颜色属性（连确实写进去的 callout `background-color` 也读不到），而 `--detail full` 会返回解析后的实测色值。用 `--detail full` 复核，rev 50 页面上 179 个单元格的底色一直是在的（主键行 `rgb(240,244,255)`、唯一列行 `rgb(240,251,239)`、表头 `rgba(245,246,247,0.9)`）。**此后判定颜色一律以 `--detail full` 为准**。
- **`<th>/<td>` 的 `background-color` 是官方支持属性**（`lark-cli skills read lark-doc/references/lark-doc-xml.md` 明列，取值 `基础色相 / light-{色相} / medium-gray`）；同一份语法参考还要求「表头优先 `light-gray`／彩色单元格只表达状态或分类，避免整表铺色」。

**本轮样式改动**：

- **着色方案收敛**：由「主键行/唯一列行整行铺色」改为**只给字段名单元格着色**（蓝=主键、绿=唯一约束参与列），主键行尾保留 🔑 + 粗体 `PK` 标记；避免整表铺色，同时让键一眼可辨。
- **列内容按飞书列宽规则收短**：实测**飞书按内容自适应列宽、并覆盖 `<col width>` 提示**（写入提示为 170/140/70/130/auto 时，回读实际列宽为 203/133/80/223/165，「默认」列因含 `CURRENT_TIMESTAMP` 被显著加宽）。因此折行只能从内容侧解决：`NOT NULL`→**`非空`**（原写法在每行都折成两行）、去掉会在长字段名后折行且各表不一致的粗体 `UQ` 文字（绿色底 + 图例已表达该语义）、表头 `说明（库内注释）`→**`说明`**（原写法在窄表里断在括号中间）。
- **结构性美化（第一批，rev 50 起沿用）**：7 个分节导读 callout（按域主题色）、schema 节前 17/184/194/62 统计卡片栅格、8 条 `<hr/>` 分节线、逐表「设计解读」由长段落改为 `<b>小标题</b>：正文` 项目符号列表。
- **去掉无效标记**：统计卡片里的 `<b style="font-size:16px">`——`style` 不在 DocxXML 支持属性内，`--detail full` 回读 font-size 为 0，已移除（`align="center"` 有效，保留）。

**顺带修正的两处内容错误**：

- **Markdown 残留**：`ai_message` 解读里 `**敏感隔离是结构约束**` 会以字面量星号渲染，已改为 `<b>`。
- **`media_file` 漏标主键**：生成器里一条 `t !== 'media_file'` 的排除条件（源于该表主键用普通序列而非 identity）导致其 `id` 未标 PK。核对 `schema-v25.sql` 确认 **17 张表主键全部为 `id`**（仅 `media_file` 用普通序列），已改为全部标注，`media_file` 的序列差异仍由该表解读项说明。

**验证（两路，独立）**：

- **服务端（权威）**：`docs +fetch --detail full` 回读 rev 66——结构与块计数（表 17、`th` 85、hr 8、grid 1、callout 7、pre 18、whiteboard 1）与写入一致；单元格底色 20 处 `rgb(240,244,255)`（17 主键 + 3 个 callout）与 20 处 `rgb(240,251,239)`（19 唯一列 + 1 个 callout）；`🔑 PK` 17 处、`说明` 表头 17 处、`非空` 158 + `可空` 26 = 184（与 `cols.txt` 一致）；`**` 残留 0、`<b>UQ</b>` 0、`style=` 0。
- **视觉（渲染实测）**：`drive +export` 导出 PDF（走飞书自己的渲染管线）再用 `pdftoppm` 转 PNG 逐页看——确认底色/🔑/灰表头**真实渲染**，折行两处缺陷已消除。附注：会话内的 `pdf:visual-judge` 子代理因 provider 未配置不可用，App 内浏览器亦无飞书登录态，故按规则改由审批者本人看图判定；导出物为临时验证件，已清理（`.tmp/` 已被 gitignore）。

## 十七、数据库节改为参照稿的「嵌入电子表格」形态（2026-10-07，审批者执行）

**所有者要求**：参照参考稿 `Fw82wXbzhidwLKkpvdicbzArnHh`（其页面标题同为《项目配置相关文件》）的样式再美化一次。

**先摸清参照稿的真实形态，再动手**：该页数据库节用的不是普通表格——`h2 2.` 之后是 SQL 代码块 + `<readonly-block type="isv">`（关系图），然后 `h3` 与四个 `h4`，每个 `h4` 下挂一个 `<sheet>` 块，**六个 sheet 块共用同一个工作簿 token、各指向一个页签**。用 `drive +export` 把该工作簿导成 xlsx 读出它的体例：三列「字段/索引 | 类型/定义 | 含义解释」、**表头填充 `FFFED4A4`**、`字段` 与 `索引` 两个分节行、类型列携带 `PK`、索引行写 `KEY (...)` / `UNIQUE (...)` / `FOREIGN KEY`、**无合并单元格**。据此把我这页的 17 张表整体换成同一形态。

**做法（本地造好再导入，绕开权限阻塞）**：本地用 openpyxl 生成 17 页签工作簿（每表一页签 = 字段行 + `字段`/`索引` 分节行 + 索引行，共 293 行），用 `sheets +workbook-import` 导入——**导入这一步不需要任何新增权限**，因此大部分工作可以在等授权期间完成。随后申请 `sheets:spreadsheet:read / write_only / create` 三个 scope（所有者扫码授权），用于读取页签 sheet-id 与后续调整。

**保真与一致性验证（两道，均逐格比对）**：

- **导入保真**：导入后回导 xlsx 与本地文件比对，**293 行的内容、表头填色、自动换行 0 差异**；列宽被飞书等比放大 ×1.1833。
- **嵌入保真**：写入文档后飞书把工作簿复制为文档自有一份（新 token），以「A 列取值串联」为内容指纹逐一配对——**17/17 唯一配对**，逐格内容与填色 **0 差异**，且文档中 sheet-id 的出现顺序与表顺序严格一一对应。

**本轮自查出并修掉的两个问题**：

- **列宽不足**：首版 A 列 175px 装不下长索引名，渲染出 `uk_sys_user_username_l` / `ower` 这类从词中间断开的效果。已加宽为 A 279 / B 230 / C 322 px（总宽与原先相当，约贴合文档栏宽）。
- **统计卡口径不可复现**：原卡写「194 约束」「含 2 个部分索引」，**两个数我都无法复现**（PG 18 的 `pg_constraint` 统计口径与当时假设不一致）。按产生「62 索引」的同一口径（`pg_indexes` 对象数）核算，正确值是 **39 项约束**（17 主键 · 10 唯一 · 5 外键 · 7 CHECK）与 **5 个部分索引**（另有 3 个带 `INCLUDE`）。卡片已改为 39 / 62（含 5 个部分索引）。

**归档（仓库原文为准）**：新增 [`docs/kb/schema-v25-字段与索引说明.md`](../kb/schema-v25-字段与索引说明.md)，把**只存在于飞书表格里的 57 条索引/约束含义解释**（38 索引 + 7 唯一约束 + 5 外键 + 7 CHECK）连同逐字段说明写回仓库；`docs/README.md` 同时补上它的索引行，以及上一轮遗漏的 `schema-v25.sql` 索引行。

**已知取舍与留白（不粉饰）**：

- **嵌入表格的预览是「块创建时的快照」**：改动表格里的单元格值或列宽**不会**反映到已存在的嵌入块渲染上——我用对照实验确认过（写入标记值 `ZZMARKER` → 导出整页 PDF → 渲染里仍是原值 `id`）。因此列宽修正必须走「改源文件 → 重新导入 → 重新嵌入」的完整路径。
- **重复嵌入会在文档自有工作簿里累积页签**：现共 52 个页签，其中 35 个是历次嵌入的遗留。**我选择不删除**——它们被文档历史版本（rev 73 那次嵌入）引用，删掉会让历史版本里的表格变成失效引用；而该工作簿对读者不可见，清理收益近乎为零。当前渲染只引用其中 17 个，不受影响。
- **视觉确认的边界**：会话内 `pdf:visual-judge` 子代理不可用、App 内浏览器无飞书登录态，视觉判定仍由审批者用「飞书自身渲染管线导出的 PDF」逐页看图完成；列宽修正后复核了 `sys_user` 页，确认长索引名已单行显示。
- **`media_file` 的主键标记**：上一轮修正过它的 PK 漏标；本轮表格里它显示为 `bigint PK 序列自增`（该表主键用普通序列而非 identity），差异由该表解读项说明。

### 十七之二、空行问题（所有者指出后修正，rev 102）

**现象与成因**：每张表后面跟着约 176 行空白。成因是两点叠加——① `sheets +workbook-import` 给每个页签建的是 **200 行网格**（导入默认行数），而我的内容只到 11~24 行；② 文档里的 `<sheet>` 块渲染的是**整张网格**，不是「有内容的部分」。参照稿的工作簿同样是 200 行网格，所以这不是照抄照错，而是该机制的固有行为。

**修法（试错两次才对）**：

- **第一次尝试无效**：裁掉源工作簿的网格行数再重新导入 → 文档侧的副本**不继承**源网格，仍是 200 行（实测新副本 `row_count=200`）。
- **正解**：裁**文档内那份副本**的网格，再以它为引用源重新嵌入。把 17 个被引用页签的尾随空行删掉（`+dim-delete (N+1):200`；删前逐个读 `A1:A200` 核对内容与空白边界，17/17 通过），然后用这批已裁剪的页签重新写入 `<sheet>` → 新副本**继承了裁剪后的网格**（23/11/24/15/12/20/17/19/18/18/13/13/20/11/15/22/22 行）。
- **净效果**：整页导出 PDF 从 148 页降到 **64 页**（与换用嵌入表格之前的版本页数一致）；每张表从占 6 页压到 1~2 页，尾随空白消失；逐页渲染复核确认表格紧贴内容、其后直接接「设计解读」。

**由此确定的两条机制（后续再动这页必须知道）**：

- **嵌入块的预览冻结在创建时刻**：改单元格值、改列宽、裁网格都不会反映到已有块上——唯一办法是换引用源重新嵌入（会新建副本页签）。这正是「裁源文件无效」的根因。
- **副本的网格尺寸继承自引用源被复制时的状态**：源是导入生成的 200 行 → 副本 200 行；源是裁好的 23 行 → 副本 23 行。
- 重复嵌入使文档自有工作簿累积到 **86 个页签**（当前渲染只引用其中 17 个）。仍**选择不清理**：历史版本（rev 73/83/97）的嵌入引用它们，删掉会让历史版本里的表格变成失效引用。
- 源数据尾部带回车符（`\r`）：导出时归一为 `\n`，渲染中**未**产生可见的多余空行（逐行核对过），保留现状不改（改它需要再走一遍完整重嵌入）。


## 十八、ER 关系图改为设计版 SVG 画板（2026-10-07，审批者执行）

**所有者要求**：ER 图样式也美化。

**原图的问题（先看清楚再动手）**：`<whiteboard type="mermaid">` 的 erDiagram 由 mermaid 自动布局——**全篇单色、没有分组**，17 个实体摊成一整片，关系线又长又交叉，且缩放后列名字号小到几乎不可读（导出 PDF 放大到 200dpi 才勉强看清）。

**做法**：参照稿那一处用的是 `<readonly-block type="isv">`（第三方块，我无法构造），但飞书画板支持**直接导入 SVG**（`<whiteboard type="svg" path="@文件">`），且规范明确鼓励用 `<path>` 做图标、用正交折线做连线。于是改为**脚本生成一张设计版 SVG**：

- **四个业务域分区面板**（① 账号与目录 / ② AI 与媒体 / ③ 购物与交易 / ④ 社区与互动），每块面板带底色、彩色标题胶囊与一枚矢量图标（人像 / 星芒 / 硬币 / 对话气泡，全部用 `<path>`/`<circle>`/`<polygon>` 画，不用弧线指令以避开解析降级）。
- **卡片式表结构**：表名 + 中文名，只列关键列；`PK` 实心徽章、`UQ` 描边徽章、`FK → 目标表` 紫色胶囊；应用层引用以灰色 `→ 目标表` 标注在列内（**不画线**，避免线团）。
- **实线只画 5 条数据库强制外键**，卡到卡正交路由、分道进入（三条汇入 sys_user 时错开 5px 形成线束），并在源端标注外键列名（`user_id` / `session_id` / `owner_id`）。
- **图例**统一解释四类标记与两类引用语义；底部一行给出统计口径。
- **兼容性规避**：不使用 8 位十六进制（RGBA）色值，改 `fill-opacity`/`stroke-opacity`；不使用 `<clipPath>`/`<mask>`/`<pattern>`；阴影只用 `<feDropShadow>`；连线只用 `<polyline>` + `<polygon>` 箭头。
- **归档**：图形源文件入库为 [`docs/kb/schema-er-v25.svg`](../kb/schema-er-v25.svg)（自包含、带 viewBox，可直接用浏览器打开），文档以 `path=@` 引用它，符合「仓库原文为准」。

**验证**：① `whiteboard +export --output-type preview` 取**飞书自己渲染的画板图**逐处核对（图标、徽章、连线标签、图例全部正常渲染，中文正常）；② 整页 `drive +export` PDF 复核——页数 64 → **65**（新图比原 mermaid 图高一页），各表间隔仍为 1 页，说明空行修正没有被破坏；③ 复核当前引用的 17 个页签网格仍为裁剪后的行数（23/11/24/…）。

**两点必须知道的约束**：

- `whiteboard +update` **只接受 mermaid / plantuml / DSL，不接受 SVG**；因此改这张图必须重写文档（`overwrite`），而每次 overwrite 都会让飞书重新复制 17 个 sheet 页签——文档自有工作簿已累积到 **120 个页签**（当前只引用 17 个）。仍不清理（历史版本文档的嵌入引用它们）。
- 图形是**脚本生成**的（数据取自 `schema-v25.sql` 与库内注释）：schema 演进后这张图需要重新生成，不是手工维护的产物。
