# 模块卡：user/admin

> 汇总自 `E:/projectfamily/web-project/robotdemo1/docs/modules/account/账号与个人中心闭环轮-v1.md`；`E:/projectfamily/web-project/robotdemo1/docs/modules/account/账号与个人中心闭环轮-v1-review.md`；`E:/projectfamily/web-project/robotdemo1/docs/modules/admin/管理后台用户与概览轮-v1.md`；`E:/projectfamily/web-project/robotdemo1/docs/modules/admin/管理后台用户与概览轮-v1-review.md`；`E:/projectfamily/web-project/robotdemo1/docs/modules/admin/测试自洁与管理端概览修复-v1.md`；`E:/projectfamily/web-project/robotdemo1/docs/modules/spec/规格补全轮-v1.md`；`E:/projectfamily/web-project/robotdemo1/docs/plan/模块优化C账号权限管理端与媒体轮-v1.md`；`E:/projectfamily/web-project/robotdemo1/docs/plan/模块优化C账号权限管理端与媒体轮-v1-review.md`；`E:/projectfamily/web-project/robotdemo1/app/backend/src/main/resources/db/migration/V12__add_interaction_and_personal_data.sql`；`E:/projectfamily/web-project/robotdemo1/app/backend/src/main/resources/db/migration/V16__add_must_change_password.sql`；`E:/projectfamily/web-project/robotdemo1/app/backend/src/main/resources/db/migration/V22__add_post_help_status_and_user_tech_direction.sql`；`E:/projectfamily/web-project/robotdemo1/app/backend/src/main/resources/db/migration/V25__admin_ai_and_user_query_indexes.sql`；`E:/projectfamily/web-project/robotdemo1/app/backend/src/main/java/com/jiyu/user/application/UserAccountService.java`；`E:/projectfamily/web-project/robotdemo1/app/backend/src/main/java/com/jiyu/admin/application/AdminUserService.java`；`E:/projectfamily/web-project/robotdemo1/app/backend/src/main/resources/mapper/admin/AdminOverviewMapper.xml`；`E:/projectfamily/web-project/robotdemo1/app/frontend/apps/admin/src/components/AdminShell.vue`；以仓库原文为准，本文为发布面摘要。

仓库素材使用绝对路径说明（飞书中不可点）；知识库相对链接只导航本册子页面。

## 1. 职责边界（做什么 / 不做什么）

本人资料/账号安全/个人内容入口，ADMIN用户状态与概览；本人正文隔离由后端执行，不靠管理UI隐藏。

## 2. 对外接口（路径、方法、鉴权、关键参数）

登录GET/PATCH /api/me/profile、POST /password、POST /email/send-code、PATCH /email；本人posts/articles/comments/favorites/stats/intents。ADMIN GET /api/admin/users、PATCH /{id}/status、GET /api/admin/overview；keyword/status/sort/page/size由服务端解释。

## 3. 涉及的表与字段（含迁移版本、关键约束）

sys_user V1/V12头像简介、V16强制改密、V22 tech_direction；V25 created_at/id与status/created_at/id索引。资料字段必须用白名单DTO，不能暴露password_hash。

## 4. 关键流程（含状态机、事务边界、幂等点）

NORMAL/UNVERIFIED/DISABLED状态含邮箱验证不变量；ADMIN不可禁用自己，返回SELF_STATUS_CHANGE_FORBIDDEN。改密/重置后吊销refresh，access窗口按现契约。后台overview保留33个标量值的原查询；所有业务页面复用AdminShell，独立强制改密页是安全流程例外。

## 5. 依赖与外部系统（Redis/存储/模型服务）

auth验证码/refresh、community本人内容、admin列表/概览SQL、共享前端shell；实际跨域引用见架构页，不冒称严格解耦。

## 6. 已知坑与红线

任意子串ILIKE仍Seq Scan，不装pg_trgm；概览合并FILTER候选退化2.080倍，未落地。媒体列表固定SQL条数不等于内存/工作量常数。

## 7. 测试与验收（自动化用例 + 手测清单 + 本次指标）

AccountIntegrationTest、AdminUserIntegrationTest、UserMapperIntegrationTest；2-8用户有序页97.203/10.828/128.919→0.055/0.066/0.079ms，各20行；keyword放弃，33值等价候选也放弃。验收结论见`E:/projectfamily/web-project/robotdemo1/docs/plan/模块优化C账号权限管理端与媒体轮-v1-review.md` §一/四/五。

## 8. 关联文档与 ADR

账号/admin/规格任务书及Review、2-8结案卡、V12/V16/V22/V25；后台结构与测试方法见[05-测试与验收](../05-测试与验收.md)。

[00-项目主页](../00-项目主页.md) · [04-数据字典](../04-数据字典.md)
