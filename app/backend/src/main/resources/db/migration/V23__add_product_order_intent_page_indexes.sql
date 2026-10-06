-- 服务商品推荐分页：recommended DESC、id DESC；配合逐商品 SKU 汇总，使首页只读取所需商品。
-- title/created_at 覆盖旧简化基线查询，计划从 Seq Scan 转为 Index Only Scan + Incremental Sort。
CREATE INDEX idx_product_on_sale_recommended_id
    ON product (recommended DESC, id DESC)
    INCLUDE (title, created_at)
    WHERE status = 'ON_SALE';

-- 服务管理端订单时间倒序与状态筛选分页；避免读取全部订单后排序，预期 Index Scan + Limit。
-- 用户列表仍可选择既有 user_id/created_at 索引，不替换其用户范围检索能力。
CREATE INDEX idx_orders_created ON orders (created_at DESC);

-- 服务购买意愿管理端 created_at DESC、id DESC 分页及旧 status=PENDING 简化基线。
-- 可选筛选在有序读取时应用，精确 product_id 等条件仍可选择既有过滤索引。
CREATE INDEX idx_purchase_intent_created_id ON purchase_intent (created_at DESC, id DESC);
