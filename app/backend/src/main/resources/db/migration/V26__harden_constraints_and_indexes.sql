-- 商品状态使用 NOT VALID，避免历史异常状态阻塞迁移；新增和更新仍受约束。
ALTER TABLE product ADD CONSTRAINT ck_product_status
    CHECK (status IN ('ON_SALE', 'OFF_SHELF')) NOT VALID;

-- SKU 状态使用 NOT VALID，避免历史异常状态阻塞迁移；新增和更新仍受约束。
ALTER TABLE product_sku ADD CONSTRAINT ck_product_sku_status
    CHECK (status IN ('ENABLED', 'DISABLED')) NOT VALID;

-- 分类状态使用 NOT VALID，避免历史异常状态阻塞迁移；新增和更新仍受约束。
ALTER TABLE product_category ADD CONSTRAINT ck_product_category_status
    CHECK (status IN ('ENABLED', 'DISABLED')) NOT VALID;

-- 订单状态使用 NOT VALID，避免历史异常状态阻塞迁移；新增和更新仍受约束。
ALTER TABLE orders ADD CONSTRAINT ck_orders_status
    CHECK (status IN ('PENDING_PAYMENT', 'PAID', 'CANCELLED', 'SHIPPED', 'COMPLETED')) NOT VALID;

-- 购物车数量使用 NOT VALID，避免历史非正数量阻塞迁移；新增和更新仍受约束。
ALTER TABLE cart_item ADD CONSTRAINT ck_cart_item_quantity
    CHECK (quantity > 0) NOT VALID;

-- 点赞目标类型使用 NOT VALID，避免历史异常类型阻塞迁移；新增和更新仍受约束。
ALTER TABLE content_like ADD CONSTRAINT ck_content_like_target_type
    CHECK (target_type IN ('POST', 'ARTICLE')) NOT VALID;

-- 收藏目标类型使用 NOT VALID，避免历史异常类型阻塞迁移；新增和更新仍受约束。
ALTER TABLE favorite ADD CONSTRAINT ck_favorite_target_type
    CHECK (target_type IN ('POST', 'ARTICLE', 'PRODUCT')) NOT VALID;

-- 状态筛选和用户收藏按时间及主键稳定排序；保留无状态筛选使用的 idx_orders_created。
CREATE INDEX idx_orders_status_created_id ON orders (status, created_at DESC, id DESC);
CREATE INDEX idx_favorite_user_created_id ON favorite (user_id, created_at DESC, id DESC);

-- 动态和媒体以主键打破同一创建时间的并列，先建立替代索引再删除旧索引。
CREATE INDEX idx_post_created_id ON post (created_at DESC, id DESC);
CREATE INDEX idx_media_file_created_id ON media_file (created_at DESC, id DESC);

DROP INDEX idx_post_created_at;
DROP INDEX idx_media_file_created_at;

-- V25 的 created_at 索引已可支持时间范围查询和双向排序，并额外包含 status。
DROP INDEX idx_ai_call_log_created;
