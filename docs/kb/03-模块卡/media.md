# 模块卡：media

> 汇总自 `E:/projectfamily/web-project/robotdemo1/docs/modules/media/内容与媒体轮-v1.md`；`E:/projectfamily/web-project/robotdemo1/docs/modules/media/内容与媒体轮-v1-review.md`；`E:/projectfamily/web-project/robotdemo1/docs/plan/模块优化C账号权限管理端与媒体轮-v1.md`；`E:/projectfamily/web-project/robotdemo1/docs/plan/模块优化C账号权限管理端与媒体轮-v1-review.md`；`E:/projectfamily/web-project/robotdemo1/app/backend/src/main/resources/db/migration/V21__create_media_file.sql`；`E:/projectfamily/web-project/robotdemo1/app/backend/src/main/java/com/jiyu/media/service/MediaService.java`；`E:/projectfamily/web-project/robotdemo1/app/backend/src/main/java/com/jiyu/media/mapper/MediaFileMapper.java`；以仓库原文为准，本文为发布面摘要。

仓库素材使用绝对路径说明（飞书中不可点）；知识库相对链接只导航本册子页面。

## 1. 职责边界（做什么 / 不做什么）

本地图片/视频上传、公开读取/Range、删除保护、管理员媒体列表与孤立清理；不提供云对象存储/转码，不修发布侧既有URL验证缺口。

## 2. 对外接口（路径、方法、鉴权、关键参数）

登录POST /api/media（multipart）、DELETE /api/media/{id}按归属/引用保护；公开GET /api/media/{id}支持Range；ADMIN GET /api/admin/media、DELETE /api/admin/media/{id}、GET /api/admin/media/orphans/preview、POST /api/admin/media/orphans/cleanup。

## 3. 涉及的表与字段（含迁移版本、关键约束）

V21 media_file：storage_key唯一、owner_id FK ON DELETE SET NULL、media_type IMAGE/VIDEO、size_bytes非负CHECK、deleted_at软删；V27 新增 media_reference 关系表，写入侧维护 POST、ARTICLE、USER 引用并供 GC 条件保护查询。

## 4. 关键流程（含状态机、事务边界、幂等点）

listAdmin全量活跃记录+引用批查+owner批查后Java分页；非空有owner样例固定3SQL。GC先按宽限期/引用预览候选，再逐项原子UPDATE deleted_at WHERE活跃AND NOT EXISTS完整post/article/sys_user引用谓词；返回1独立提交后才物理删，返回0跳过。物理删除失败保留软删+磁盘残留并WARN，整批可部分完成。

## 5. 依赖与外部系统（Redis/存储/模型服务）

PostgreSQL元数据、本地JIYU_MEDIA_ROOT文件；引用SQL涉及post.images/video_url、article.cover_url/content、sys_user.avatar_url。没有新中间件。

## 6. 已知坑与红线

保护删除语句快照前已提交引用，不保证发布/GC全局互斥。CommunityService仅检查媒体互斥、不检查存在/活跃/归属，新增发布失败分支待所有者；磁盘失败残留不能声称零残留。

## 7. 测试与验收（自动化用例 + 手测清单 + 本次指标）

MediaIntegrationTest陈旧候选与物理失败用例；2-8 race误删1→0、media7引用1且活跃/文件在、普通cleanup2；完整边界见`E:/projectfamily/web-project/robotdemo1/docs/plan/模块优化C账号权限管理端与媒体轮-v1.md` §9.2–9.3及GC卡。评审结论见`E:/projectfamily/web-project/robotdemo1/docs/plan/模块优化C账号权限管理端与媒体轮-v1-review.md` §四.2/五。

## 8. 关联文档与 ADR

媒体任务书/Review、V21、2-8授权修复；数据安全不足不得归类“性能指标放弃”。

[00-项目主页](../00-项目主页.md) · [04-数据字典](../04-数据字典.md)
