# 模块卡：auth（含admin认证）

> 汇总自 `E:/projectfamily/web-project/robotdemo1/docs/modules/auth/登录鉴权基础-v1.md`；`E:/projectfamily/web-project/robotdemo1/docs/modules/auth/代码Review跟进-登录鉴权基础-v1.md`；`E:/projectfamily/web-project/robotdemo1/docs/modules/account/账号合规收尾轮-v1.md`；`E:/projectfamily/web-project/robotdemo1/docs/modules/account/账号合规收尾轮-v1-review.md`；`E:/projectfamily/web-project/robotdemo1/docs/plan/模块优化C账号权限管理端与媒体轮-v1.md`；`E:/projectfamily/web-project/robotdemo1/docs/plan/模块优化C账号权限管理端与媒体轮-v1-review.md`；`E:/projectfamily/web-project/robotdemo1/app/backend/src/main/resources/db/migration/V1__create_user_table.sql`；`E:/projectfamily/web-project/robotdemo1/app/backend/src/main/resources/db/migration/V16__add_must_change_password.sql`；`E:/projectfamily/web-project/robotdemo1/app/backend/src/main/java/com/jiyu/auth/controller/AuthController.java`；`E:/projectfamily/web-project/robotdemo1/app/backend/src/main/java/com/jiyu/common/security/JwtAuthenticationFilter.java`；以仓库原文为准，本文为发布面摘要。

仓库素材使用绝对路径说明（飞书中不可点）；知识库相对链接只导航本册子页面。

## 1. 职责边界（做什么 / 不做什么）

注册、邮箱验证、登录、刷新与退出；ADMIN共用认证体系，由角色边界保护管理接口。不是独立管理员身份库，也未引入access黑名单。

## 2. 对外接口（路径、方法、鉴权、关键参数）

POST /api/auth/register、login、refresh、logout；验证码/重置密码端点见AuthController；GET /api/auth/me。受保护资源用真实access token；不在知识库写token、密码或验证码样例值。

## 3. 涉及的表与字段（含迁移版本、关键约束）

sys_user：username/email的lower唯一索引、password_hash、role/status/email_verified；V16 must_change_password。字段定义与约束见数据字典及V1/V16。

## 4. 关键流程（含状态机、事务边界、幂等点）

UNVERIFIED经验证进入NORMAL；禁用状态由ADMIN管理。首次改密：must_change_password=true → 仅GET /api/me/profile、POST /api/me/password、/api/auth/refresh、/api/auth/logout可通过 → 改密清标志并吊销refresh → 重新认证。其余端点403/PASSWORD_CHANGE_REQUIRED，见账号合规收尾轮与JwtAuthenticationFilter。refresh轮换/旧refresh重用失效；logout不立即吊销已发access，旧access窗口属现有契约。

## 5. 依赖与外部系统（Redis/存储/模型服务）

JWT由环境注入密钥；Redis存验证码和refresh，测试profile用内存存储。存储门面/键名规范见代码质量 §4.6，不新增缓存依赖。

## 6. 已知坑与红线

不得把401快路径当成角色验证；管理端方法级403和强制改密403是不同路径。旧access到期30分钟窗口未实际等待，不声称覆盖。

## 7. 测试与验收（自动化用例 + 手测清单 + 本次指标）

AuthIntegrationTest、AccountIntegrationTest、AdminUserIntegrationTest；2-8真实token矩阵40格已采样符合，覆盖及未采窗口见`E:/projectfamily/web-project/robotdemo1/docs/plan/模块优化C账号权限管理端与媒体轮-v1.md` §9.6；评审结论见`E:/projectfamily/web-project/robotdemo1/docs/plan/模块优化C账号权限管理端与媒体轮-v1-review.md` §一/四/五，本页不复制结论原文。

## 8. 关联文档与 ADR

原认证任务书、代码Review跟进；账号合规收尾轮；2-8鉴权矩阵；ADR边界见[06-决策记录-ADR](../06-决策记录-ADR.md)。

[00-项目主页](../00-项目主页.md) · [04-数据字典](../04-数据字典.md)
