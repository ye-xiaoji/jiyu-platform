# 模块卡：product

> 汇总自 `E:/projectfamily/web-project/robotdemo1/docs/modules/product/后端商品目录模块-v1.md`；`E:/projectfamily/web-project/robotdemo1/docs/modules/product/代码Review跟进-商品目录模块-v1.md`；`E:/projectfamily/web-project/robotdemo1/docs/modules/product/管理后台商品管理轮-v1.md`；`E:/projectfamily/web-project/robotdemo1/docs/modules/product/管理后台商品管理轮-v1-review.md`；`E:/projectfamily/web-project/robotdemo1/docs/plan/模块优化A商品与订单轮-v1.md`；`E:/projectfamily/web-project/robotdemo1/docs/plan/模块优化A商品与订单轮-v1-review.md`；`E:/projectfamily/web-project/robotdemo1/app/backend/src/main/resources/db/migration/V3__create_product_tables.sql`；`E:/projectfamily/web-project/robotdemo1/app/backend/src/main/resources/db/migration/V6__alter_product_sku_price_bigint.sql`；`E:/projectfamily/web-project/robotdemo1/app/backend/src/main/resources/db/migration/V14__add_product_recommended.sql`；`E:/projectfamily/web-project/robotdemo1/app/backend/src/main/resources/db/migration/V23__add_product_order_intent_page_indexes.sql`；`E:/projectfamily/web-project/robotdemo1/app/backend/src/main/java/com/jiyu/product/controller/AdminProductController.java`；`E:/projectfamily/web-project/robotdemo1/app/backend/src/main/resources/mapper/product/ProductPageQuery.xml`；以仓库原文为准，本文为发布面摘要。

仓库素材使用绝对路径说明（飞书中不可点）；知识库相对链接只导航本册子页面。

## 1. 职责边界（做什么 / 不做什么）

公开商品目录/详情/SKU、管理编辑及推荐标记；不实现真实支付，不把库存档位视作精确库存公开接口。

## 2. 对外接口（路径、方法、鉴权、关键参数）

GET /api/categories、/api/products、/api/products/{id}；公开筛选/page/size/sort见任务书。ADMIN GET/PUT /api/admin/products/{id}、PATCH /{id}/recommendation、GET /{id}/skus、PUT /{productId}/skus/{skuId}。

## 3. 涉及的表与字段（含迁移版本、关键约束）

product_category/product/product_sku；price_cents为BIGINT分（V6），(product_id,spec_label)唯一；product.status ON_SALE/OFF_SHELF，SKU ENABLED/DISABLED；V14 recommended，V23推荐有序部分索引。

## 4. 关键流程（含状态机、事务边界、幂等点）

管理编辑携带version参与乐观锁；推荐分页先取商品，再LATERAL汇总启用SKU，避免无筛选首页全聚合。SKU库存扣减由order事务执行；商品删除/上下架不应破坏历史订单快照。

## 5. 依赖与外部系统（Redis/存储/模型服务）

PostgreSQL；interaction读取商品收藏关系；theme为前端共同视觉事实。无新增商品缓存。

## 6. 已知坑与红线

价格排序/聚合筛选仍可线性扫描，深offset/精确count不宣称常数。AI只标注“价格”的MIN SKU语义与缺stock/spec是2-9待决能力问题。

## 7. 测试与验收（自动化用例 + 手测清单 + 本次指标）

ProductIntegrationTest、AdminProductIntegrationTest；2-6推荐查询中位287.567→0.266ms，读商品/SKU各12行，仅限定无聚合筛选首屏；其余卡见`E:/projectfamily/web-project/robotdemo1/docs/plan/模块优化A商品与订单轮-v1.md` §8.6。评审记录见`E:/projectfamily/web-project/robotdemo1/docs/plan/模块优化A商品与订单轮-v1-review.md` §一/四。

## 8. 关联文档与 ADR

商品目录/管理任务书及Review；V3/V6/V14/V23；完整指标索引见[07-指标卡](../07-指标卡.md)。

[00-项目主页](../00-项目主页.md) · [04-数据字典](../04-数据字典.md)
