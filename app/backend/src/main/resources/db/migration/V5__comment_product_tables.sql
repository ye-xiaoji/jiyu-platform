COMMENT ON TABLE product_category IS '商品分类表，保存目录展示分类及启用状态';
COMMENT ON TABLE product IS '商品 SPU 表，保存商品基础信息及销售状态';
COMMENT ON TABLE product_sku IS '商品 SKU 表，保存规格、价格与内部库存';

COMMENT ON COLUMN product_category.id IS '分类主键';
COMMENT ON COLUMN product_category.name IS '分类名称';
COMMENT ON COLUMN product_category.sort IS '展示排序值，数值越小越靠前';
COMMENT ON COLUMN product_category.status IS '分类状态：ENABLED 启用，DISABLED 停用';
COMMENT ON COLUMN product_category.version IS '乐观锁版本号';
COMMENT ON COLUMN product_category.created_at IS '创建时间';
COMMENT ON COLUMN product_category.updated_at IS '最后更新时间';

COMMENT ON COLUMN product.id IS '商品 SPU 主键';
COMMENT ON COLUMN product.title IS '商品标题';
COMMENT ON COLUMN product.subtitle IS '商品副标题';
COMMENT ON COLUMN product.brand IS '品牌名称';
COMMENT ON COLUMN product.category_id IS '所属分类主键';
COMMENT ON COLUMN product.cover_url IS '商品封面地址';
COMMENT ON COLUMN product.images IS '商品图片 URL 数组，JSONB 格式';
COMMENT ON COLUMN product.video_url IS '商品视频地址';
COMMENT ON COLUMN product.description IS '商品描述';
COMMENT ON COLUMN product.params IS '商品技术参数，JSONB 键值对象';
COMMENT ON COLUMN product.scenario IS '商品使用场景';
COMMENT ON COLUMN product.sales IS '累计销量';
COMMENT ON COLUMN product.status IS '商品状态：ON_SALE 上架，OFF_SHELF 下架';
COMMENT ON COLUMN product.version IS '乐观锁版本号';
COMMENT ON COLUMN product.created_at IS '创建时间';
COMMENT ON COLUMN product.updated_at IS '最后更新时间';

COMMENT ON COLUMN product_sku.id IS 'SKU 主键';
COMMENT ON COLUMN product_sku.product_id IS '所属商品 SPU 主键';
COMMENT ON COLUMN product_sku.spec_label IS '规格摘要，同一商品内唯一';
COMMENT ON COLUMN product_sku.spec IS '规格键值对象，JSONB 格式';
COMMENT ON COLUMN product_sku.price_cents IS '单价，单位：分';
COMMENT ON COLUMN product_sku.stock IS '内部库存数量，不直接对外返回';
COMMENT ON COLUMN product_sku.status IS 'SKU 状态：ENABLED 启用，DISABLED 停用';
COMMENT ON COLUMN product_sku.version IS '乐观锁版本号';
COMMENT ON COLUMN product_sku.created_at IS '创建时间';
COMMENT ON COLUMN product_sku.updated_at IS '最后更新时间';
