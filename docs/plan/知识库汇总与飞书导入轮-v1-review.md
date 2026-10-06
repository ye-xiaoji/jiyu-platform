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
