# 模块卡：interaction（like/favorite）

> 汇总自 `E:/projectfamily/web-project/robotdemo1/docs/modules/personal/点赞收藏与个人中心-后端-v1.md`；`E:/projectfamily/web-project/robotdemo1/docs/modules/personal/点赞收藏与个人中心-后端-v1-review.md`；`E:/projectfamily/web-project/robotdemo1/docs/plan/模块优化B社区与互动轮-v1.md`；`E:/projectfamily/web-project/robotdemo1/docs/plan/模块优化B社区与互动轮-v1-review.md`；`E:/projectfamily/web-project/robotdemo1/app/backend/src/main/resources/db/migration/V12__add_interaction_and_personal_data.sql`；`E:/projectfamily/web-project/robotdemo1/app/backend/src/main/java/com/jiyu/interaction/application/InteractionService.java`；`E:/projectfamily/web-project/robotdemo1/app/backend/src/main/java/com/jiyu/interaction/infrastructure/persistence/FavoriteMapper.java`；`E:/projectfamily/web-project/robotdemo1/app/backend/src/main/java/com/jiyu/interaction/infrastructure/persistence/ContentLikeMapper.java`；以仓库原文为准，本文为发布面摘要。

仓库素材使用绝对路径说明（飞书中不可点）；知识库相对链接只导航本册子页面。

## 1. 职责边界（做什么 / 不做什么）

POST/ARTICLE点赞；POST/ARTICLE/PRODUCT收藏；本人列表与关系计数维护，不把toggle当作幂等set操作。

## 2. 对外接口（路径、方法、鉴权、关键参数）

登录POST /api/likes/toggle、/api/favorites/toggle，参数targetType/targetId；GET /api/me/favorites等本人查询由token限定。

## 3. 涉及的表与字段（含迁移版本、关键约束）

V12 content_like/favorite唯一(user_id,target_type,target_id)；post/article的like_count/favorite_count与product.favorite_count由同事务增减；不复制用户记录。

## 4. 关键流程（含状态机、事务边界、幂等点）

取同用户、操作命名空间、目标类型与ID的PostgreSQL advisory事务锁 → 检查目标可用 → insertIgnore或deleteByUserTarget → 同事务增减计数 → 提交释放。点赞与收藏命名空间不同。PRODUCT和POST/ARTICLE收藏同构，返修后全部加锁。toggle每次成功均翻转，偶数次回原态；不是同请求重复可忽略的API幂等。

## 5. 依赖与外部系统（Redis/存储/模型服务）

community/product目标，user/intent/auth为个人中心服务依赖；仅既有数据库锁，不新增Redis锁。

## 6. 已知坑与红线

只看计数字段==关系行不能发现翻转丢失；还需按成功toggle次数验证终态。原PRODUCT锁豁免已修，不能沿用原§四“PRODUCT不加锁”历史描述。

## 7. 测试与验收（自动化用例 + 手测清单 + 本次指标）

InteractionIntegrationTest；2-7 ARTICLE同用户收藏丢失1组→0；POST/ARTICLE after90组一致。PRODUCT补证18组576/0成功失败、差额/重复/丢失0；PRODUCT before未单独采样，不能冒用ARTICLE数字。见`E:/projectfamily/web-project/robotdemo1/docs/plan/模块优化B社区与互动轮-v1.md` §九；评审结论见`E:/projectfamily/web-project/robotdemo1/docs/plan/模块优化B社区与互动轮-v1-review.md` §四.6–7。

## 8. 关联文档与 ADR

互动任务书/Review、V12、2-7返修；来源的历史段落不改写，当前锁口径以追加记录及代码为准。

[00-项目主页](../00-项目主页.md) · [04-数据字典](../04-数据字典.md)
