# 模块卡：purchase-intent

> 汇总自 `E:/projectfamily/web-project/robotdemo1/docs/modules/product/购买意愿管理轮-v1.md`；`E:/projectfamily/web-project/robotdemo1/docs/modules/product/购买意愿管理轮-v1-review.md`；`E:/projectfamily/web-project/robotdemo1/docs/plan/模块优化A商品与订单轮-v1.md`；`E:/projectfamily/web-project/robotdemo1/docs/plan/模块优化A商品与订单轮-v1-review.md`；`E:/projectfamily/web-project/robotdemo1/app/backend/src/main/resources/db/migration/V15__create_purchase_intent.sql`；`E:/projectfamily/web-project/robotdemo1/app/backend/src/main/resources/db/migration/V23__add_product_order_intent_page_indexes.sql`；`E:/projectfamily/web-project/robotdemo1/app/backend/src/main/java/com/jiyu/intent/service/PurchaseIntentService.java`；`E:/projectfamily/web-project/robotdemo1/app/backend/src/main/java/com/jiyu/intent/controller/PurchaseIntentController.java`；以仓库原文为准，本文为发布面摘要。

仓库素材使用绝对路径说明（飞书中不可点）；知识库相对链接只导航本册子页面。

## 1. 职责边界（做什么 / 不做什么）

商品咨询/采购意向，独立于订单；不扣库存、不保存价格/库存快照，不等于真实支付交易。

## 2. 对外接口（路径、方法、鉴权、关键参数）

登录POST /api/purchase-intents（productId、可选skuId、type/message/contact）、POST /{id}/cancel；GET /api/me/purchase-intents；ADMIN GET /api/admin/purchase-intents、PATCH /{id}/status。

## 3. 涉及的表与字段（含迁移版本、关键约束）

purchase_intent V15：type CONSULT/PURCHASE；status PENDING/CONTACTED/CLOSED/CANCELED的CHECK；PENDING部分唯一(user_id,product_id,type)；V23 created_at/id索引。联系方式字段名说明不包含任何真实数据。

## 4. 关键流程（含状态机、事务边界、幂等点）

PENDING→CONTACTED→CLOSED；本人仅PENDING→CANCELED，重复撤回返回既有撤回状态；ADMIN重复设置相同状态幂等。同待处理意向参数完全一致复用记录，参数不同报重复业务码。应用先核对商品/SKU关联与在售状态。

## 5. 依赖与外部系统（Redis/存储/模型服务）

product与PostgreSQL；后台展示通过JOIN读当前商品/用户，不把当前标题当成订单历史快照。

## 6. 已知坑与红线

列表可能展示后来下架的商品，不在列表JOIN时过滤在售；创建仍检查在售。数据源中的10k旧基线一次性高估已裁决，不能用旧值夸大收益。

## 7. 测试与验收（自动化用例 + 手测清单 + 本次指标）

PurchaseIntentIntegrationTest；2-6管理首屏153.294→0.145ms，20行；精确商品/用户过滤与选择率限制见`E:/projectfamily/web-project/robotdemo1/docs/plan/模块优化A商品与订单轮-v1.md` 订单-购买意愿时间倒序分页卡。Review见`E:/projectfamily/web-project/robotdemo1/docs/modules/product/购买意愿管理轮-v1-review.md` §四/五。

## 8. 关联文档与 ADR

购买意愿任务书/Review、V15/V23；指标见[07-指标卡](../07-指标卡.md)，基线裁决见[08-踩坑与红线](../08-踩坑与红线.md)。

[00-项目主页](../00-项目主页.md) · [04-数据字典](../04-数据字典.md)
