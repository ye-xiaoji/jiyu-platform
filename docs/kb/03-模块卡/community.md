# 模块卡：community（post/article/comment）

> 汇总自 `E:/projectfamily/web-project/robotdemo1/docs/modules/community/技术社区基础轮-v1.md`；`E:/projectfamily/web-project/robotdemo1/docs/modules/community/技术社区基础轮-v1-review.md`；`E:/projectfamily/web-project/robotdemo1/docs/modules/community/管理后台内容管理轮-v1.md`；`E:/projectfamily/web-project/robotdemo1/docs/modules/community/管理后台内容管理轮-v1-review.md`；`E:/projectfamily/web-project/robotdemo1/docs/modules/community/编辑器体验升级-Vditor-v1.md`；`E:/projectfamily/web-project/robotdemo1/docs/modules/community/编辑器体验升级-Vditor-v1-review.md`；`E:/projectfamily/web-project/robotdemo1/docs/modules/spec/规格补全轮-v1.md`；`E:/projectfamily/web-project/robotdemo1/docs/plan/模块优化B社区与互动轮-v1.md`；`E:/projectfamily/web-project/robotdemo1/docs/plan/模块优化B社区与互动轮-v1-review.md`；`E:/projectfamily/web-project/robotdemo1/docs/plan/模块优化C账号权限管理端与媒体轮-v1.md`；`E:/projectfamily/web-project/robotdemo1/app/backend/src/main/resources/db/migration/V11__create_community_tables.sql`；`E:/projectfamily/web-project/robotdemo1/app/backend/src/main/resources/db/migration/V13__add_content_visibility.sql`；`E:/projectfamily/web-project/robotdemo1/app/backend/src/main/resources/db/migration/V22__add_post_help_status_and_user_tech_direction.sql`；`E:/projectfamily/web-project/robotdemo1/app/backend/src/main/resources/db/migration/V24__add_community_page_indexes.sql`；`E:/projectfamily/web-project/robotdemo1/app/backend/src/main/java/com/jiyu/community/controller/CommunityController.java`；`E:/projectfamily/web-project/robotdemo1/app/backend/src/main/java/com/jiyu/community/service/PostService.java`; `E:/projectfamily/web-project/robotdemo1/app/backend/src/main/java/com/jiyu/community/service/ArticleService.java`; `E:/projectfamily/web-project/robotdemo1/app/backend/src/main/java/com/jiyu/community/service/CommentService.java`；以仓库原文为准，本文为发布面摘要。

仓库素材使用绝对路径说明（飞书中不可点）；知识库相对链接只导航本册子页面。

## 1. 职责边界（做什么 / 不做什么）

动态、论坛文章、一级回复及管理内容可见性；当前Markdown编辑/安全渲染，不把早期纯文本字段注释当成现编辑格式。

## 2. 对外接口（路径、方法、鉴权、关键参数）

公开GET /api/posts、/api/articles（含列表/详情）及/api/comments；登录POST/PUT/DELETE本人内容，PATCH /api/posts/{id}/help-status；ADMIN /api/admin/content的posts/articles/comments列表、visibility与DELETE。列表sort latest/hot/recommended等以当前Mapper为准。

## 3. 涉及的表与字段（含迁移版本、关键约束）

post/article/comment：V11主体；V12互动计数；V13 visibility_status；V22 help_status OPEN/RESOLVED；V24评论目标可见/隐藏父/全局时间与文章时间索引。

## 4. 关键流程（含状态机、事务边界、幂等点）

VISIBLE ↔ HIDDEN由ADMIN推进；隐藏内容用户侧及非所有者写路径按CONTENT_NOT_FOUND反枚举；隐藏父评论的直接回复也不展示。HELP可OPEN↔RESOLVED，其他type不允许help_status值。物理删时事务清理关联互动；2-7互动分真实SQL改聚合避免每帖相关计数，仍有全量排序。

## 5. 依赖与外部系统（Redis/存储/模型服务）

user作者信息、interaction关系清理、媒体URL（发布端尚未检查存在/活跃/归属）；PostgreSQL。前端Vditor本地资源与Markdown消毒由对应任务书说明。

## 6. 已知坑与红线

不能把简化互动分索引命中冒充真实SQL收益；发布侧媒体URL校验缺口只记录未修，见`E:/projectfamily/web-project/robotdemo1/docs/plan/模块优化C账号权限管理端与媒体轮-v1.md` §9.3；不能声称GC与发布全局互斥。

## 7. 测试与验收（自动化用例 + 手测清单 + 本次指标）

CommunityIntegrationTest、AdminContentIntegrationTest；2-7真实hot中位601.514→240.471ms、评论管理121.290→0.055ms、文章公开121.964→0.068ms；等价边界见原卡。评审结论见`E:/projectfamily/web-project/robotdemo1/docs/plan/模块优化B社区与互动轮-v1-review.md` §一/四。

## 8. 关联文档与 ADR

社区基础/管理/Vditor/规格补全任务书及Review、V11/V13/V22/V24；参照[interaction](interaction.md)和[media](media.md)。

[00-项目主页](../00-项目主页.md) · [04-数据字典](../04-数据字典.md)
