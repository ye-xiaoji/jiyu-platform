ALTER TABLE product
    ADD COLUMN recommended BOOLEAN NOT NULL DEFAULT FALSE;

COMMENT ON COLUMN product.recommended IS '商品推荐标记：TRUE 推荐，FALSE 非推荐；仅影响展示排序，不改变销量和收藏数';
