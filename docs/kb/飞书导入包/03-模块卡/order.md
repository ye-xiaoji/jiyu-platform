# 模块卡：order

> 汇总自 `E:/projectfamily/web-project/robotdemo1/docs/modules/order/订单与模拟支付轮-v1.md`；`E:/projectfamily/web-project/robotdemo1/docs/modules/order/订单与模拟支付轮-v1-review.md`；`E:/projectfamily/web-project/robotdemo1/docs/modules/order/管理后台订单管理轮-v1.md`；`E:/projectfamily/web-project/robotdemo1/docs/modules/order/管理后台订单管理轮-v1-review.md`；`E:/projectfamily/web-project/robotdemo1/docs/plan/模块优化A商品与订单轮-v1.md`；`E:/projectfamily/web-project/robotdemo1/docs/plan/模块优化A商品与订单轮-v1-review.md`；`E:/projectfamily/web-project/robotdemo1/app/backend/src/main/resources/db/migration/V8__create_order_tables.sql`；`E:/projectfamily/web-project/robotdemo1/app/backend/src/main/resources/db/migration/V10__comment_order_status_values.sql`；`E:/projectfamily/web-project/robotdemo1/app/backend/src/main/resources/db/migration/V23__add_product_order_intent_page_indexes.sql`；`E:/projectfamily/web-project/robotdemo1/app/backend/src/main/java/com/jiyu/order/application/OrderService.java`；`E:/projectfamily/web-project/robotdemo1/app/backend/src/main/java/com/jiyu/order/infrastructure/persistence/OrderMapper.java`；`E:/projectfamily/web-project/robotdemo1/app/backend/src/main/java/com/jiyu/order/web/OrderDtos.java`；以仓库原文为准，本文为发布面摘要。

仓库素材使用绝对路径说明（飞书中不可点）；知识库相对链接只导航本册子页面。

## 1. 职责边界（做什么 / 不做什么）

创建本人订单、模拟支付/取消、管理员履约与超时取消；不接真实支付网关。

## 2. 对外接口（路径、方法、鉴权、关键参数）

登录POST/GET /api/orders、GET /{id}、POST /{id}/pay、/{id}/cancel；创建source CART/BUY_NOW及idempotencyKey，具体数量/SKU条件见DTO。ADMIN GET列表/详情、POST /api/admin/orders/{id}/ship、/{id}/complete。

## 3. 涉及的表与字段（含迁移版本、关键约束）

orders/client_request_id映射API idempotencyKey，(user_id,client_request_id)唯一；order_no唯一；order_item保存标题/封面/规格/分价格快照。V8/V9/V10与V23时间索引。

## 4. 关键流程（含状态机、事务边界、幂等点）

PENDING_PAYMENT → PAID → SHIPPED → COMPLETED；PENDING_PAYMENT → CANCELLED（本人取消或超时）。模拟支付失败保留待支付；条件UPDATE状态只成功迁移一次。创建与扣库/快照/购物车处理同事务；同key重复返回同单。取消只有迁移成功才回补库存。不同单争用库存可返回冲突，不能把首次失败率抹掉；见OrderService/OrderMapper及`E:/projectfamily/web-project/robotdemo1/docs/plan/模块优化A商品与订单轮-v1.md` §8.8。

## 5. 依赖与外部系统（Redis/存储/模型服务）

cart/product、PostgreSQL事务及唯一约束；无新Redis库存锁/真实支付依赖。

## 6. 已知坑与红线

时间索引收益不代表全选择率/深分页/精确count常数；只重试可重试库存冲突，不把业务拒绝写作系统错误。

## 7. 测试与验收（自动化用例 + 手测清单 + 本次指标）

OrderIntegrationTest、AdminOrderIntegrationTest；2-6七类32并发×3轮×3批实测重复/超卖/库存差额均0，正常不同key最终288/0但首次失败率仍85.417%，见原卡。评审结论见`E:/projectfamily/web-project/robotdemo1/docs/plan/模块优化A商品与订单轮-v1-review.md` §四.2–3。

## 8. 关联文档与 ADR

用户侧/管理侧订单任务书及Review、V8–V10/V23；见[07-指标卡](../07-指标卡.md)全部七类卡。

[00-项目主页](../00-项目主页.md) · [04-数据字典](../04-数据字典.md)
