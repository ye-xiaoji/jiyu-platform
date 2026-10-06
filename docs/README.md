# 文档地图

本文档是仓库文档入口。正文仍以各文档自身内容为准；本页只负责分类、导航、状态和最新指针。

## 四类分区

| 分区 | 内容 | 当前状态 |
| --- | --- | --- |
| [`rules/`](rules/) | 治理、协作、编码、工程骨架与质量规范 | 当前必须遵守 |
| [`design/`](design/) | 产品需求、UI 设计、原型说明与阶段清单 | 产品与设计参考 |
| [`modules/auth/`](modules/auth/) | 登录鉴权域及其前后端、持久化、API client 与 Review 记录 | 当前开发模块 |
| [`modules/order/`](modules/order/) | 用户侧订单、模拟支付与管理后台订单履约 | 当前开发模块 |
| [`modules/personal/`](modules/personal/) | 点赞收藏与个人中心后端 | 当前开发模块 |
| [`modules/account/`](modules/account/) | 账号安全与个人中心补齐（我的评论、改邮箱、忘记密码） | 当前开发模块 |
| [`modules/ai/`](modules/ai/) | AI 助手底座（模型接入、会话持久化、限额与统计） | 已完成（含流式与检索深化） |
| [`modules/media/`](modules/media/) | 本地媒体存储、上传读取、Range、引用保护与文件管理 | 已完成（含修订 1–4） |
| [`modules/ops/`](modules/ops/) | 运行手册、演示动线与收尾（可复现启动、构建体积、技术债清账） | 已完成 |
| [`modules/spec/`](modules/spec/) | PRD 规格缺口补全（动态排序、求助状态、个人资料技术方向） | 已完成 |
| [`plan/`](plan/) | 第二阶段路线图与轮次任务书（UI V2、模块优化、知识库） | 第二阶段进行中 |
| [`archive/`](archive/) | 历史阶段记录、交接摘要与已过期背景 | 只读参考，不作为指令源 |

## rules：治理与规范

- [开发协作规则-v1](rules/开发协作规则-v1.md)
- [代码质量规范-v1](rules/代码质量规范-v1.md)
- [正式工程骨架-v1](rules/正式工程骨架-v1.md)

## plan：第二阶段规划与轮次任务书

- [阶段二路线图-v2](plan/阶段二路线图-v2.md)：所有者决策 D1–D4、轮次编排、中间件准入四条件、指标卡/ADR/模块卡模板、知识库结构
- [阶段二路线图状态刷新轮-v1](plan/阶段二路线图状态刷新轮-v1.md)：逐轮真实状态与证据、与原计划差异、剩余轮次待所有者确认事项
- [阶段二路线图状态刷新轮-v1-review](plan/阶段二路线图状态刷新轮-v1-review.md)：刷新轮 Review 记录（路线图正文两处最小改动的逐字证明、2-1 条件式放行与 v2-3 来源更正的原文复核、18 行状态统计自洽、待所有者拍板四事项确认）
- [体检与设计输入轮-v1](plan/体检与设计输入轮-v1.md)：第二阶段第 1 轮（基线体检 + UI V2 建议清单 + 指标口径定义）
- [体检与设计输入轮-v1-review](plan/体检与设计输入轮-v1-review.md)：评审结论（三项测量方法返修、评审补采的 SQL 对照、2-2 可用结论）
- [基线体检报告-v1](plan/基线体检报告-v1.md)：本轮实测基线、复跑命令、数据/运维留白与 ROI backlog
- [UI-V2建议清单-v1](plan/UI-V2建议清单-v1.md)：用户端与管理端逐页建议、不建议项及 2-2 切入顺序
- [UI-V2骨架轮-v1](plan/UI-V2骨架轮-v1.md)：2-3 任务书（admin HTML 骨架、首屏资产边界、规范 v2 增量、布局骨架、a11y 基线）
- [UI-V2原型轮-v1](plan/UI-V2原型轮-v1.md)：2-2 任务书（归档 v1 原型、新建 v2 原型、图片/图标占位体系与替换说明）
- [UI-V2原型轮-v1-review](plan/UI-V2原型轮-v1-review.md)：2-2 分步复核（归档与方向样张通过；第 3 步暂缓）
- [UI-V2风格对照轮-v1](plan/UI-V2风格对照轮-v1.md)：2-2a 任务书（v2-1 保留 vs v2-2 白银黑科技风，只差视觉层）
- [UI-V2风格对照轮-v1-review](plan/UI-V2风格对照轮-v1-review.md)：2-2a 自评与双版本逐页对照证据 + 评审复核与所有者决定（D5：采用 v2-1，v2-2 未采用）
- [UI-V2原型全量页面轮-v1](plan/UI-V2原型全量页面轮-v1.md)：2-2b 任务书（按 v2-1 风格铺满用户端 18 + 管理端 12 页，含槽位扩展与占位体系）
- [UI-V2原型全量页面轮-v1-review](plan/UI-V2原型全量页面轮-v1-review.md)：2-2b 自述（页面清单、槽位抽查、离线证据与截图）+ 评审复核（证据与提交返修通过）
- [UI-V2原型打磨轮-v1](plan/UI-V2原型打磨轮-v1.md)：2-2c 任务书（所有者逐页反馈：导航重构/AI 页与悬浮窗/首页文案与去紫/商城分类/详情 SKU 与规格/动态卡片矩阵/论坛搜索/动效与一致性）
- [UI-V2原型打磨轮-v1-review](plan/UI-V2原型打磨轮-v1-review.md)：2-2c 批次 1 自述 + 评审三段复核（批次 1 通过含 1 项必修、P1 未闭环、P1 修复与批次 2 行为复核通过并新增 P2/P3）
- [UI-V2批次3交接-v1](plan/UI-V2批次3交接-v1.md)：2-2c 批次 3 开工交接单（状态快照、半成品与不可重做清单、待办与验证口径、红线）
- [UI-V2上线体验轮-v1](plan/UI-V2上线体验轮-v1.md)：2-2d 任务书（首页满屏 hero 与全站页脚、商城四大类信息架构、"全部"视觉区分、动态广场卡片几何缺陷、论坛"其他"领域、AI 页全屏化、分批与验收口径）
- [页面文案与呈现纲要-v1](plan/页面文案与呈现纲要-v1.md)：逐页文案与呈现要求（评审起草，所有者逐页对齐后作为全站改文案依据）
- [品牌与文案总纲-v1](plan/品牌与文案总纲-v1.md)：全站品牌基调和文案唯一来源（核心主张、三板块定位句、「AI 通爱」落地方案、幽默尺度、词汇意象库、禁用词）
- [UI-V2品牌探索设计轮-v1](plan/UI-V2品牌探索设计轮-v1.md)：2-3 设计轮任务书（基于 v2-1 新建 `prototypes/v2-3`、逐页设计流程、每页交付格式、验收与红线；设计师 WorkBuddy，v2-1 只读）
- [首页素材与提示词交接-v1](plan/首页素材与提示词交接-v1.md)：交接单（v2-3 两份版本并存的**数据风险处置**、差异裁决、首页 11 个槽位的图片/视频提示词交付规格与风格约束）
- [首页素材与图片提示词-v1](plan/首页素材与图片提示词-v1.md)：首页 11 个槽位及 4 个视频槽位的生成提示词、规格、落地路径与文案留白
- [UI-V2全量功能验证轮-v1](plan/UI-V2全量功能验证轮-v1.md)：v2-3 全量路由、三档视口、关键交互与素材网络验证报告（32 路由、29 项交互、9 条缺陷记录；不含正式 API 与真实视频/模型调用）
- [UI-V2功能缺口修复轮-v1](plan/UI-V2功能缺口修复轮-v1.md)：修复全量验证中的 6 个 P2 与 3 个 P3，补齐登录校验/倒计时、结算支付方式、订单与管理列表过滤和本地 favicon；含 27 项定向交互与 32 路由复扫结果
- [正式前端迁移差距审计-v1](plan/正式前端迁移差距审计-v1.md)：对 v2-3、正式 web/admin、API client、后端 controller 与 theme token 做三方映射和迁移分批规划；含 32 条原型路由映射、91 个后端端点统计与正式门禁结果
- [正式前端迁移路由对照-v1](plan/正式前端迁移路由对照-v1.md)：冻结版路由对照（以迁移后正式代码为唯一事实源），更正审计快照的过期事实；含 v2-3 20 条用户端与 12 条管理端逐条映射、两侧守卫集合与计数自校验
- [正式前端迁移批次A-v1](plan/正式前端迁移批次A-v1.md)：迁移非 AI 设计 token 与用户端全局页脚/纵向壳层；含 token 对照、web/admin 门禁和 1400/1024/390 浏览器检查结果
- [正式前端迁移批次B-v1](plan/正式前端迁移批次B-v1.md)：迁移用户端认证与账号安全视觉，保留正式登录/注册/邮箱验证/重置密码 API、store 和路由契约；含正向后端集成测试与三档浏览器检查结果
- [正式前端迁移批次C1-v1](plan/正式前端迁移批次C1-v1.md)：迁移正式公开首页与 `/` 路由边界，接入正式商品/动态/文章 API、本地 Hero/世界素材和同源媒体 fallback；含 web/admin 门禁、三档视口、空/错态与路由边界验证
- [正式前端迁移批次C2-v1](plan/正式前端迁移批次C2-v1.md)：迁移正式商城列表与商品详情视觉，保留真实分类/商品 API、URL 筛选、分页、SKU、购物车、购买意向和 AI 咨询边界；含 web/admin 与商品集成测试结果
- [正式前端迁移批次D-v1](plan/正式前端迁移批次D-v1.md)：迁移正式购物车、结算、订单列表与订单详情视觉，保留服务端金额/库存、状态机、模拟支付、取消和权限边界；含 Cart/Order 集成测试与三档视口结果
- [正式前端迁移批次E-v1](plan/正式前端迁移批次E-v1.md)：迁移用户端社区、论坛、文章和媒体编辑流程视觉，保留 Markdown 安全、媒体上传、评论互动、求助状态与权限边界；含 Community/Interaction/Media 集成测试结果
- [正式前端迁移批次F-v1](plan/正式前端迁移批次F-v1.md)：迁移用户个人中心与互动数据视觉，保留资料、密码、邮箱、内容、收藏、评论、统计、购买意愿和强制改密边界；含 Account/Interaction/PurchaseIntent/Media 集成测试结果
- [正式前端迁移批次G-v1](plan/正式前端迁移批次G-v1.md)：新增正式 `/ai` 全屏页并复用 AI store/SSE、停止、引用、配额和会话 API，保留其他页面右下浮层；含 Ai 集成测试和三档视口结果
- [正式前端迁移批次H1-v1](plan/正式前端迁移批次H1-v1.md)：迁移管理端统一 Shell、认证/强制改密、概览、订单、商品与内容视觉，保留 ADMIN 权限、状态机、乐观锁和写操作边界
- [正式前端迁移批次H2-v1](plan/正式前端迁移批次H2-v1.md)：迁移管理端购买意愿、用户、AI 与媒体页面，收口筛选占位、状态呈现、真实写操作和唯一 Shell 约束
- [正式前端迁移最终清理批次-v1](plan/正式前端迁移最终清理批次-v1.md)：迁移收尾批次执行记录（冻结路由对照、管理端页级重复样式收敛为零视觉变化的共享表、媒体与内容两页补齐请求竞态保护、README 与索引同步）
- [前端格式与文档收口轮-v1](plan/前端格式与文档收口轮-v1.md)：前端 Prettier 格式基线与文档事实收口执行记录（含语义比对、格式幂等性、门禁和三档浏览器冒烟证据）
- [前端格式与文档收口轮-v1-review](plan/前端格式与文档收口轮-v1-review.md)：收口轮 Review 记录（29 文件中 28 个逐字等于 Prettier 输出、Prettier 非幂等偏差裁决为接受、95 条 token 零键值变化、文档三处事实核验、独立三档冒烟与折行文本渲染级校验）
- [模块优化A商品与订单轮-v1](plan/模块优化A商品与订单轮-v1.md)：2-6 执行记录（基线复测与漂移停止报告、审批者裁决与继续执行、三档 scale 与受控对照实测、12 张指标卡、V23 迁移与两库同步、门禁与浏览器结果）
- [模块优化A商品与订单轮-v1-review](plan/模块优化A商品与订单轮-v1-review.md)：2-6 Review 记录（推荐分页 288ms→0.27ms 与 7/7 结果集等价复现、订单/购买意愿管理端 100k 达标复测、并发七类零超卖零重复、V23 两库 23/23 同 checksum、两处如实放弃卡核验）
- [正式前端迁移最终清理批次-v1-review](plan/正式前端迁移最终清理批次-v1-review.md)：收尾批次 Review 记录（40 条样式规则逐字搬移证明、共享类零越界审计、三档视口逐像素 A/B 33/33 一致、CDP 拦裁判定竞态保护生效、路由对照与 README 同代码一致）
- [正式前端迁移批次H2-v1-review](plan/正式前端迁移批次H2-v1-review.md)：批次 H2 Review 记录（购买意愿/用户/AI 统计/媒体管理迁移、状态机与权限边界、isolated 实例真实登录、四页三档视口与中文占位复核）
- [正式前端迁移批次H1-v1-review](plan/正式前端迁移批次H1-v1-review.md)：批次 H1 Review 记录（管理端统一 Shell、认证/强制改密、概览/订单/商品/内容迁移、ADMIN 权限与乐观锁/状态机边界、Admin 集成测试 7/7、三档视口与筛选下拉英文 "Select" 返修复验）
- [正式前端迁移批次G-v1-review](plan/正式前端迁移批次G-v1-review.md)：批次 G Review 记录（`/ai` 全屏路由、AI store/SSE 复用、停止/引用/配额、浮层共存、AI 集成与三档视口复核）
- [正式前端迁移批次F-v1-review](plan/正式前端迁移批次F-v1-review.md)：批次 F Review 记录（资料/统计、六个 Tab、头像媒体白名单、账号安全、强制改密、Account/Interaction/PurchaseIntent/Media 集成与三档视口复核）
- [正式前端迁移批次E-v1-review](plan/正式前端迁移批次E-v1-review.md)：批次 E Review 记录（动态矩阵、评论分页/重试、Markdown 安全、媒体上传、Community/Interaction/Media 集成与三档视口复核）
- [正式前端迁移批次D-v1-review](plan/正式前端迁移批次D-v1-review.md)：批次 D Review 记录（购物车选择预览、结算幂等、订单筛选/分页、详细状态机、Cart/Order 集成测试与三档视口复核）
- [正式前端迁移批次C2-v1-review](plan/正式前端迁移批次C2-v1-review.md)：批次 C2 Review 记录（商城筛选/分页、商品详情/SKU、正式 API 契约、统一媒体 helper 与三档视口复核）
- [正式前端迁移批次C1-v1-review](plan/正式前端迁移批次C1-v1-review.md)：批次 C1 Review 记录（公开首页、正式列表 API、素材 fallback、路由边界、三档视口与状态复核）
- [正式前端迁移批次B-v1-review](plan/正式前端迁移批次B-v1-review.md)：批次 B Review 记录（认证视觉迁移、正式 API/store/路由契约不回退、构建、集成测试与三档浏览器复核）
- [正式前端迁移批次A-v1-review](plan/正式前端迁移批次A-v1-review.md)：批次 A Review 记录（token 增量迁移、全局页脚/壳层、web/admin 门禁与视口复核）
- [正式前端迁移差距审计-v1-review](plan/正式前端迁移差距审计-v1-review.md)：审计 Review 记录（路由/API/端点映射复核、正式工程门禁与迁移前所有者决策）
- [UI-V2功能缺口修复轮-v1-review](plan/UI-V2功能缺口修复轮-v1-review.md)：修复轮 Review 记录（9 项缺陷闭环、构建与浏览器交互复核、正式后端边界）

## design：产品与设计参考

- [竞品调研参考-v1](design/竞品调研参考-v1.md)
- [DDD认知参考-v1](design/DDD认知参考-v1.md)

- [产品需求说明书-v1](design/产品需求说明书-v1.md)
- [UI设计规范-v1](design/UI设计规范-v1.md)
- [低保真原型说明-v1](design/低保真原型说明-v1.md)
- [原型页面与跳转关系-v1](design/原型页面与跳转关系-v1.md)
- [UI原型阶段验收清单-v1](design/UI原型阶段验收清单-v1.md)
- [机域低保真原型图-v1.docx](机域低保真原型图-v1.docx)
- [机域低保真原型图-v1.pdf](机域低保真原型图-v1.pdf)

## modules/auth：登录鉴权域

### 文件清单

- [登录鉴权基础-v1](modules/auth/登录鉴权基础-v1.md)
- [前端登录鉴权基础-v1](modules/auth/前端登录鉴权基础-v1.md)
- [用户持久化基础-v1](modules/auth/用户持久化基础-v1.md)
- [前端基础设施-api-client-v1](modules/auth/前端基础设施-api-client-v1.md)
- [代码Review跟进-登录鉴权基础-v1](modules/auth/代码Review跟进-登录鉴权基础-v1.md)
- [代码Review跟进-前端登录鉴权基础-v1](modules/auth/代码Review跟进-前端登录鉴权基础-v1.md)
- [代码Review跟进-前端基础设施-api-client-v1](modules/auth/代码Review跟进-前端基础设施-api-client-v1.md)
- [openapi-login-auth-v1](modules/auth/openapi-login-auth-v1.yaml)

### 最新指针

每个主题只认一个当前指针；Review 文档用于跟进，不替代主题任务书。

| 主题 | 最新指针 | 说明 |
| --- | --- | --- |
| 后端登录鉴权 | [登录鉴权基础-v1](modules/auth/登录鉴权基础-v1.md) | 后端接口、权限与验收基线 |
| 前端登录鉴权 | [前端登录鉴权基础-v1](modules/auth/前端登录鉴权基础-v1.md) | 用户端/管理端认证页面与状态 |
| 用户持久化 | [用户持久化基础-v1](modules/auth/用户持久化基础-v1.md) | 用户表、状态与持久化边界 |
| 前端 API client | [前端基础设施-api-client-v1](modules/auth/前端基础设施-api-client-v1.md) | axios、token 注入、401 刷新与目录约定 |
| 设计/视觉 | [UI设计规范-v1](design/UI设计规范-v1.md) | 产品 UI 参考与设计 token |

## modules/order：订单域与管理后台订单

### 文件清单

- [订单与模拟支付轮-v1](modules/order/订单与模拟支付轮-v1.md)
- [订单与模拟支付轮-v1-review](modules/order/订单与模拟支付轮-v1-review.md)
- [管理后台订单管理轮-v1](modules/order/管理后台订单管理轮-v1.md)
- [管理后台订单管理轮-v1-review](modules/order/管理后台订单管理轮-v1-review.md)

### 最新指针

| 主题 | 最新指针 | 说明 |
| --- | --- | --- |
| 用户侧订单与模拟支付 | [订单与模拟支付轮-v1](modules/order/订单与模拟支付轮-v1.md) | V8 订单、快照、幂等、用户支付/取消 |
| 管理后台订单 | [管理后台订单管理轮-v1](modules/order/管理后台订单管理轮-v1.md) | V10 状态扩展、管理员履约和超时取消 |

## modules/community：技术社区

### 文件清单

- [技术社区基础轮-v1](modules/community/技术社区基础轮-v1.md)
- [技术社区基础轮-v1-review](modules/community/技术社区基础轮-v1-review.md)
- [内容编辑与富文本轮-v1](modules/community/内容编辑与富文本轮-v1.md)
- [内容编辑与富文本轮-v1-review](modules/community/内容编辑与富文本轮-v1-review.md)
- [编辑器体验升级-Vditor-v1](modules/community/编辑器体验升级-Vditor-v1.md)
- [编辑器体验升级-Vditor-v1-review](modules/community/编辑器体验升级-Vditor-v1-review.md)
- [管理后台内容管理轮-v1](modules/community/管理后台内容管理轮-v1.md)
- [管理后台内容管理轮-v1-review](modules/community/管理后台内容管理轮-v1-review.md)

### 最新指针

| 主题 | 最新指针 | 说明 |
| --- | --- | --- |
| 技术社区内容编辑 | [编辑器体验升级-Vditor-v1](modules/community/编辑器体验升级-Vditor-v1.md) | Vditor 所见即所得编辑、Markdown 存储与既有安全渲染；无迁移 |
| 管理后台内容管理 | [管理后台内容管理轮-v1](modules/community/管理后台内容管理轮-v1.md) | V13 可见状态、管理员隐藏/恢复/物理删除与用户端反枚举 |

## modules/personal：点赞收藏与个人中心

### 文件清单

- [点赞收藏与个人中心-后端-v1](modules/personal/点赞收藏与个人中心-后端-v1.md)
- [点赞收藏与个人中心-后端-v1-review](modules/personal/点赞收藏与个人中心-后端-v1-review.md)
- [点赞收藏与个人中心-前端-v1](modules/personal/点赞收藏与个人中心-前端-v1.md)
- [点赞收藏与个人中心-前端-v1-review](modules/personal/点赞收藏与个人中心-前端-v1-review.md)

### 最新指针

| 主题 | 最新指针 | 说明 |
| --- | --- | --- |
| 点赞收藏与个人中心后端 | [点赞收藏与个人中心-后端-v1](modules/personal/点赞收藏与个人中心-后端-v1.md) | V12 互动关系、计数与本人中心接口 |
| 点赞收藏与个人中心前端 | [点赞收藏与个人中心-前端-v1](modules/personal/点赞收藏与个人中心-前端-v1.md) | 用户端互动按钮、个人中心与会话重登 |

## modules/account：账号安全与个人中心补齐

### 文件清单

- [账号与个人中心闭环轮-v1](modules/account/账号与个人中心闭环轮-v1.md)
- [账号与个人中心闭环轮-v1-review](modules/account/账号与个人中心闭环轮-v1-review.md)
- [账号凭据存储与前端凭据表单修缮轮-v1](modules/account/账号凭据存储与前端凭据表单修缮轮-v1.md)
- [账号凭据存储与前端凭据表单修缮轮-v1-review](modules/account/账号凭据存储与前端凭据表单修缮轮-v1-review.md)
- [账号合规收尾轮-v1](modules/account/账号合规收尾轮-v1.md)
- [账号合规收尾轮-v1-review](modules/account/账号合规收尾轮-v1-review.md)

### 最新指针

| 主题 | 最新指针 | 说明 |
| --- | --- | --- |
| 账号安全与个人中心补齐 | [账号与个人中心闭环轮-v1](modules/account/账号与个人中心闭环轮-v1.md) | 验证码用途隔离、我的评论、改邮箱、忘记密码与按用户吊销会话；无迁移 |
| 账号凭据存储与凭据表单修缮 | [账号凭据存储与前端凭据表单修缮轮-v1](modules/account/账号凭据存储与前端凭据表单修缮轮-v1.md) | Redis 键名规范化（`jiyu:` 前缀 + sha256 定长化）、存储门面、弹窗保存密码提示修复；无迁移 |
| 账号合规收尾 | [账号合规收尾轮-v1](modules/account/账号合规收尾轮-v1.md) | V16 首次登录强制改密（claims 方案 + 403 拦截）、修改密码弹窗收口补齐 |

## modules/ai：AI 助手底座

### 文件清单

- [AI助手底座轮-v1](modules/ai/AI助手底座轮-v1.md)
- [AI助手底座轮-v1-review](modules/ai/AI助手底座轮-v1-review.md)
- [AI助手底座小修轮-v1](modules/ai/AI助手底座小修轮-v1.md)
- [AI助手底座小修轮-v1-review](modules/ai/AI助手底座小修轮-v1-review.md)
- [AI助手增强轮-v1](modules/ai/AI助手增强轮-v1.md)
- [AI助手增强轮-v1-review](modules/ai/AI助手增强轮-v1-review.md)
- [AI助手流式与检索深化轮-v1](modules/ai/AI助手流式与检索深化轮-v1.md)
- [AI助手流式与检索深化轮-v1-review](modules/ai/AI助手流式与检索深化轮-v1-review.md)

### 最新指针

| 主题 | 最新指针 | 说明 |
| --- | --- | --- |
| AI 助手底座 | [AI助手底座轮-v1](modules/ai/AI助手底座轮-v1.md) | V17 会话/消息/调用日志三表、**Spring AI 1.0.3（BOM 锁定 + OpenAI 兼容端点）**、限额与降级、统计与正文分表；先跑依赖兼容前置轮；检索增强留 AI-2 |
| AI 助手底座小修 | [AI助手底座小修轮-v1](modules/ai/AI助手底座小修轮-v1.md) | V18 调用日志与会话解耦（`ON DELETE SET NULL` + 统计不缩水回归）、前端 AI 会话状态抽共享 Pinia store 实现删除联动 |
| AI 助手增强 | [AI助手增强轮-v1](modules/ai/AI助手增强轮-v1.md) | V19 引用来源与会话商品上下文、商品/文章服务端召回注入（价格不得编造）、顶部与商品页入口、上下文裁剪、额度口径；流式留 AI-3 |
| AI 助手流式与检索深化 | [AI助手流式与检索深化轮-v1](modules/ai/AI助手流式与检索深化轮-v1.md) | V20 `incomplete` 标记、SSE 流式（不引依赖/不改 WebFlux、断开须取消上游）、文章正文命中片段注入 |

## modules/media：内容与媒体

### 文件清单

- [内容与媒体轮-v1](modules/media/内容与媒体轮-v1.md)
- [内容与媒体轮-v1-review](modules/media/内容与媒体轮-v1-review.md)

### 最新指针

| 主题 | 最新指针 | 说明 |
| --- | --- | --- |
| 内容与媒体 | [内容与媒体轮-v1](modules/media/内容与媒体轮-v1.md) | V21 本地媒体上传、公开读取、Range、引用保护、孤立清理与三处前端接入 |

## modules/ops：运行、演示与收尾

### 文件清单

- [收尾与演示轮-v1](modules/ops/收尾与演示轮-v1.md)
- [运行手册-v1](modules/ops/运行手册-v1.md)
- [演示动线-v1](modules/ops/演示动线-v1.md)
- [收尾与演示轮-v1-review](modules/ops/收尾与演示轮-v1-review.md)

### 最新指针

| 主题 | 最新指针 | 说明 |
| --- | --- | --- |
| 运行与演示 | [收尾与演示轮-v1](modules/ops/收尾与演示轮-v1.md) | 运行手册、演示动线、构建体积分包与媒体轮 R3 清账（本轮） |

## modules/spec：PRD 规格缺口补全

### 文件清单

- [规格补全轮-v1](modules/spec/规格补全轮-v1.md)
- [规格补全轮-v1-review](modules/spec/规格补全轮-v1-review.md)

### 最新指针

| 主题 | 最新指针 | 说明 |
| --- | --- | --- |
| 规格补全 | [规格补全轮-v1](modules/spec/规格补全轮-v1.md) | PRD §4.4 动态推荐/最新/热门排序与求助状态、§5.6 个人资料技术方向（本轮） |

## modules/product：商品域与管理后台商品

### 文件清单

- [管理后台商品管理轮-v1](modules/product/管理后台商品管理轮-v1.md)
- [管理后台商品管理轮-v1-review](modules/product/管理后台商品管理轮-v1-review.md)
- [购买意愿管理轮-v1](modules/product/购买意愿管理轮-v1.md)
- [购买意愿管理轮-v1-review](modules/product/购买意愿管理轮-v1-review.md)

### 最新指针

| 主题 | 最新指针 | 说明 |
| --- | --- | --- |
| 管理后台商品 | [管理后台商品管理轮-v1](modules/product/管理后台商品管理轮-v1.md) | V14 推荐标记、商品与 SKU 编辑、后台筛选与前台推荐优先 |
| 购买意愿 | [购买意愿管理轮-v1](modules/product/购买意愿管理轮-v1.md) | V15 用户咨询/采购意向、个人中心撤回与后台状态跟进 |

## modules/admin：管理端一致性与测试自洁

### 文件清单

- [测试自洁与管理端概览修复-v1](modules/admin/测试自洁与管理端概览修复-v1.md)
- [测试自洁与管理端概览修复-v1-review](modules/admin/测试自洁与管理端概览修复-v1-review.md)
- [管理后台用户与概览轮-v1](modules/admin/管理后台用户与概览轮-v1.md)
- [管理后台用户与概览轮-v1-review](modules/admin/管理后台用户与概览轮-v1-review.md)

### 最新指针

| 主题 | 最新指针 | 说明 |
| --- | --- | --- |
| 测试自洁与管理端概览 | [测试自洁与管理端概览修复-v1](modules/admin/测试自洁与管理端概览修复-v1.md) | 测试事务回滚、`jiyu_test` 安全重置与管理端过期文案修复 |
| 管理后台用户与概览 | [管理后台用户与概览轮-v1](modules/admin/管理后台用户与概览轮-v1.md) | 用户分页/状态管理、单接口概览与管理端用户入口 |

## archive：历史与过期说明

- [后端基础设施-v1](archive/后端基础设施-v1.md)：早期后端公共底座阶段记录，当前实现以 rules 与模块任务书为准。
- [后端脚手架建设记录-v1](archive/后端脚手架建设记录-v1.md)：脚手架建设过程与验收原文，当前约定已迁入代码质量规范。
- [后端基础设施任务交接说明-v1](archive/后端基础设施任务交接说明-v1.md)：执行员交接摘要，已不再作为任务指令源。
- [新会话工作交接说明-v1](archive/新会话工作交接说明-v1.md)：旧目录结构与阶段状态说明，已由本索引和最新模块指针替代。

archive 文档只用于追溯历史背景；如与当前规则、模块任务书或代码不一致，不得据此执行变更。

## 给新会话/新 Codex 的阅读顺序

1. 先读本页，确认分区、最新指针和当前模块。
2. 读 [`rules/开发协作规则-v1.md`](rules/开发协作规则-v1.md) 与 [`rules/代码质量规范-v1.md`](rules/代码质量规范-v1.md)，建立协作和代码约束。
3. 按任务范围读取对应主题的最新指针；当前认证相关工作依次读后端登录鉴权、前端登录鉴权、用户持久化和 api-client 文档。
4. 需要了解产品或视觉时，再读 `design/` 中的产品需求、UI 规范和原型关系文档；根目录设计文件的历史来源已收敛到对应正文章节。
5. Review 跟进文档只用于了解已发现问题和复审记录，不把它们当作第二份任务书。
6. `archive/` 仅在需要追溯历史背景时阅读，不能覆盖当前规则或最新指针。

## 文档治理约定

- 每个主题只保留一份最新任务书作为执行指针。
- 新增或迁移文档后，先更新本页索引，再进行代码工作。
- 验收记录保留在原任务书或对应 Review 文档中，不在索引页复制。
- 口令、JWT secret、访问 token 等敏感值不得写入任何文档或提交。
