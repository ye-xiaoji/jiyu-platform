# 模块卡：cart

> 汇总自 `E:/projectfamily/web-project/robotdemo1/docs/modules/cart/购物车轮-v1.md`；`E:/projectfamily/web-project/robotdemo1/docs/modules/cart/代码Review跟进-购物车轮-v1.md`；`E:/projectfamily/web-project/robotdemo1/docs/modules/order/订单与模拟支付轮-v1.md`；`E:/projectfamily/web-project/robotdemo1/docs/plan/模块优化A商品与订单轮-v1.md`；`E:/projectfamily/web-project/robotdemo1/app/backend/src/main/resources/db/migration/V7__create_cart_item_table.sql`；`E:/projectfamily/web-project/robotdemo1/app/backend/src/main/resources/db/migration/V9__comment_order_cart_tables.sql`；`E:/projectfamily/web-project/robotdemo1/app/backend/src/main/java/com/jiyu/cart/service/CartService.java`；`E:/projectfamily/web-project/robotdemo1/app/backend/src/main/java/com/jiyu/cart/controller/CartController.java`；以仓库原文为准，本文为发布面摘要。

仓库素材使用绝对路径说明（飞书中不可点）；知识库相对链接只导航本册子页面。

## 1. 职责边界（做什么 / 不做什么）

按本人维护购物车和结算预览；不预占库存、不替订单计算最终金额。

## 2. 对外接口（路径、方法、鉴权、关键参数）

登录用户GET /api/cart、POST /api/cart/items（skuId/quantity）、PATCH/DELETE /api/cart/items/{id}；所有者由token确定，不接受他人userId。

## 3. 涉及的表与字段（含迁移版本、关键约束）

cart_item user_id/sku_id/quantity/version；V7 (user_id,sku_id)唯一，V9列注释；商品/SKU可用性由应用校验。

## 4. 关键流程（含状态机、事务边界、幂等点）

同用户同SKU合并数量；更新/删除先核对本人。结算创建订单时重新核对SKU/价格/库存、保存快照，购物车显示不构成库存承诺。见CartService及订单任务书流程。

## 5. 依赖与外部系统（Redis/存储/模型服务）

product查询与order结算；PostgreSQL，没有独立缓存/库存服务。

## 6. 已知坑与红线

本人隔离、数量边界和不可用SKU须按服务端响应；不能以客户端选择状态代替订单创建守卫。

## 7. 测试与验收（自动化用例 + 手测清单 + 本次指标）

CartIntegrationTest；2-6购物车p95观测5.822→5.000ms，仅小夹具观测、不声称独立API优化，见`E:/projectfamily/web-project/robotdemo1/docs/plan/模块优化A商品与订单轮-v1.md` §8.7及订单-业务API与购物车参照卡。验收见`E:/projectfamily/web-project/robotdemo1/docs/modules/cart/代码Review跟进-购物车轮-v1.md` §三/四。

## 8. 关联文档与 ADR

购物车任务书/Review、V7/V9、订单快照任务书；参照[order](order.md)。

[00-项目主页](../00-项目主页.md) · [04-数据字典](../04-数据字典.md)
