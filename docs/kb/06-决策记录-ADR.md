# 决策记录与ADR

> 汇总自 `E:/projectfamily/web-project/robotdemo1/docs/plan/阶段二路线图-v2.md`；`E:/projectfamily/web-project/robotdemo1/docs/plan/阶段二路线图状态刷新轮-v1.md`；`E:/projectfamily/web-project/robotdemo1/docs/plan/模块优化B社区与互动轮-v1.md`；`E:/projectfamily/web-project/robotdemo1/docs/plan/模块优化B社区与互动轮-v1-review.md`；`E:/projectfamily/web-project/robotdemo1/docs/plan/模块优化C账号权限管理端与媒体轮-v1.md`；`E:/projectfamily/web-project/robotdemo1/docs/plan/模块优化C账号权限管理端与媒体轮-v1-review.md`；以仓库原文为准，本文为发布面摘要。

仓库素材使用绝对路径说明（飞书中不可点）；知识库相对链接只导航本册子页面。

以下D1–D5行引用路线图第一节原文，含历史措辞；不新增所有者决策。飞书边界在路线图编号为D4（本任务书称D1边界），两者不能替换编号。路线图原文另有D6原型阶段约束，本页不删源文，解释范围见该节。

| # | 决策原文 | 含义原文 |
| --- | --- | --- |
| D1 | "上线版"指 **UI 最终呈现形态**；云服务器部署是**后续独立阶段** | 本阶段不追求生产级运维，但 UI 要按"最终版"标准收口；部署单列一轮，需另立规划（服务器/域名/HTTPS/备份/监控/日志/密钥/安全加固） |
| D2 | UI 在**现有体系下尽可能优化**（增量升级，不推倒重来） | 保留既有 token 与组件体系；规范升 v2 + 关键路径重做 + 其余收口对齐 |
| D3 | 中间件**以业务需要为准**；"用了反倒徒增麻烦"就不引入 | 采用"准入四条件"（见第四节），一切优化必须有指标 |
| D4 | 知识库：**评审产出结构与文档，所有者手工导入飞书** | 仓库 Markdown 是单一事实源；飞书是发布面；不做 API 同步（不引新依赖/新密钥） |
| D5 | **UI 风格采用 v2-1**（现有克制风格：白底 + 品牌青蓝强调 + 信息层级优先） | `prototypes/v2-1/` 为视觉基准；`prototypes/v2-2/`（白/银/黑科技风）**未采用**、停止维护（保留或删除待所有者定）；选定 tokens 是规范 v2 与正式前端的唯一依据 |

D5的prototypes/v2-1路径是历史决策用名，当前采用原型路径prototypes/v2-3；重命名与v2-2未采用证据见状态刷新记录及提交b26fee2。不是把旧路径称为当前仍存在。D6仅原型阶段不接真模型，不能用于否认正式AI专项真实调用。

## 中间件准入四条件（路线图§四）

必须同时具备：实测瓶颈数值与阈值；已穷尽无依赖手段并记录；可量化改善与回退；明确部署/监控/备份/排障成本及新增故障面。任一缺失即不引入；本页不是中间件引入授权。

## 已评估未采纳（已有轮次记录，非新增ADR决策）

| 项 | 既有证据与取舍 | 原文 |
| --- | --- | --- |
| 业务Redis缓存 | 2-7有SQL收益但小夹具API未提速，未穷尽无依赖手段、未做缓存前后/运维成本；D3不满足，不引入 | `E:/projectfamily/web-project/robotdemo1/docs/plan/模块优化B社区与互动轮-v1.md` 缓存-评估结论卡 |
| pg_trgm | 保留用户ILIKE任意子串语义，Btree下188.648→193.771ms仍Seq；未获扩展准入，不安装 | `E:/projectfamily/web-project/robotdemo1/docs/plan/模块优化C账号权限管理端与媒体轮-v1.md` §9.5用户任意子串搜索/缓存扩展卡 |
| 概览合并FILTER | 33值逐项相等，但325.255→676.667ms退化2.080倍；放弃候选、原SQL保持 | `E:/projectfamily/web-project/robotdemo1/docs/plan/模块优化C账号权限管理端与媒体轮-v1.md` §9.4–9.5概览卡 |

这些是“评估未采纳”的索引式ADR台账；不伪造已有独立ADR文件，不声称全部无依赖方案已穷尽。任何新增能力/依赖另交所有者裁决。

[00-项目主页](00-项目主页.md) · [07-指标卡](07-指标卡.md)
