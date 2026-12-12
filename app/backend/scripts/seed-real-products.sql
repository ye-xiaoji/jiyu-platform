-- 真实型号演示商品种子；幂等，可重复执行。
-- 旧演示商品只下架不删除，避免已有订单/购物车引用断掉。
-- 价格为演示用，不代表厂商真实报价；参数以官方手册为准。

INSERT INTO product_category (name, sort, status)
SELECT '四足机器人', 40, 'ENABLED'
WHERE NOT EXISTS (SELECT 1 FROM product_category WHERE name = '四足机器人');

INSERT INTO product_category (name, sort, status)
SELECT '轮足机器人', 50, 'ENABLED'
WHERE NOT EXISTS (SELECT 1 FROM product_category WHERE name = '轮足机器人');

UPDATE product SET status = 'OFF_SHELF', updated_at = CURRENT_TIMESTAMP
WHERE id IN (1, 2, 3, 4) AND status = 'ON_SALE';

INSERT INTO product (title, subtitle, brand, category_id, cover_url, images, description, params,
                     scenario, sales, favorite_count, recommended, status, version)
SELECT '宇树 G1 人形机器人', '人形机器人 · 官方手册已接入', '宇树 Unitree', c.id,
       '/product-covers/unitree-g1.png', jsonb_build_array('/product-covers/unitree-g1.png'),
       '演示商品：面向科研与开发的人形机器人，支持二次开发与运动控制。参数与操作以官方手册为准。',
       jsonb_build_object('品牌', '宇树 Unitree', '型号', 'G1', '类型', '人形机器人', '资料', '官方文档合集'),
       '科研教学、机器人开发、展厅演示', 18, 6, TRUE, 'ON_SALE', 0
FROM product_category c
WHERE c.name = '人形机器人'
  AND NOT EXISTS (SELECT 1 FROM product WHERE title = '宇树 G1 人形机器人');

INSERT INTO product (title, subtitle, brand, category_id, cover_url, images, description, params,
                     scenario, sales, favorite_count, recommended, status, version)
SELECT '智元 D1 Max 四足机器人', '四足机器人 · 官方手册已接入', '智元 AGIBOT', c.id,
       '/product-covers/agibot-d1-max.png', jsonb_build_array('/product-covers/agibot-d1-max.png'),
       '演示商品：面向科研与行业应用的四足机器人平台，具备稳定的运动与扩展能力。参数与操作以官方手册为准。',
       jsonb_build_object('品牌', '智元 AGIBOT', '型号', 'D1 Max', '类型', '四足机器人', '资料', '产品说明书'),
       '科研教学、巡检、二次开发', 12, 4, FALSE, 'ON_SALE', 0
FROM product_category c
WHERE c.name = '四足机器人'
  AND NOT EXISTS (SELECT 1 FROM product WHERE title = '智元 D1 Max 四足机器人');

INSERT INTO product (title, subtitle, brand, category_id, cover_url, images, description, params,
                     scenario, sales, favorite_count, recommended, status, version)
SELECT '云深处 山猫 S10 轮足机器人', '轮足机器人 · 官方手册已接入', '云深处 DEEP Robotics', c.id,
       '/product-covers/deeprobotics-s10.png', jsonb_build_array('/product-covers/deeprobotics-s10.png'),
       '演示商品：兼顾轮式效率与足式越障的轮足机器人，适合巡检与复杂地形作业。参数与操作以官方手册为准。',
       jsonb_build_object('品牌', '云深处 DEEP Robotics', '型号', '山猫 S10', '类型', '轮足机器人', '资料', '产品手册'),
       '园区巡检、复杂地形、科研', 9, 5, TRUE, 'ON_SALE', 0
FROM product_category c
WHERE c.name = '轮足机器人'
  AND NOT EXISTS (SELECT 1 FROM product WHERE title = '云深处 山猫 S10 轮足机器人');

INSERT INTO product (title, subtitle, brand, category_id, cover_url, images, description, params,
                     scenario, sales, favorite_count, recommended, status, version)
SELECT '优必选 Walker C1 人形机器人', '人形机器人 · FAQ 已接入', '优必选 UBTECH', c.id,
       '/product-covers/ubtech-walker-c1.png', jsonb_build_array('/product-covers/ubtech-walker-c1.png'),
       '演示商品：面向商用与展示场景的人形机器人。开箱、遥控与急停操作请先阅读官方快速指南。',
       jsonb_build_object('品牌', '优必选 UBTECH', '型号', 'Walker C1', '类型', '人形机器人', '资料', 'FAQ / 快速上手指南'),
       '商用展示、导览、科研', 6, 7, FALSE, 'ON_SALE', 0
FROM product_category c
WHERE c.name = '人形机器人'
  AND NOT EXISTS (SELECT 1 FROM product WHERE title = '优必选 Walker C1 人形机器人');

INSERT INTO product (title, subtitle, brand, category_id, cover_url, images, description, params,
                     scenario, sales, favorite_count, recommended, status, version)
SELECT '乐聚 KUAVO5 全尺寸人形机器人', '全尺寸人形 · 官方文档已接入', '乐聚 Leju', c.id,
       '/product-covers/leju-kuavo5.png', jsonb_build_array('/product-covers/leju-kuavo5.png'),
       '演示商品：全尺寸人形机器人平台，适合科研、教育与二次开发。参数与操作以官方文档为准。',
       jsonb_build_object('品牌', '乐聚 Leju', '型号', 'KUAVO5', '类型', '全尺寸人形机器人', '资料', '官方文档合集'),
       '科研教学、二次开发、展示', 4, 3, FALSE, 'ON_SALE', 0
FROM product_category c
WHERE c.name = '人形机器人'
  AND NOT EXISTS (SELECT 1 FROM product WHERE title = '乐聚 KUAVO5 全尺寸人形机器人');

INSERT INTO product (title, subtitle, brand, category_id, cover_url, images, description, params,
                     scenario, sales, favorite_count, recommended, status, version)
SELECT '智元 灵犀 X2 人形机器人', '人形机器人 · 使用指南已接入', '智元 AGIBOT', c.id,
       '/product-covers/agibot-x2.png', jsonb_build_array('/product-covers/agibot-x2.png'),
       '演示商品：面向交互与服务场景的人形机器人。首次开机与操作请阅读官方使用指南。',
       jsonb_build_object('品牌', '智元 AGIBOT', '型号', '灵犀 X2', '类型', '人形机器人', '资料', '使用指南'),
       '交互服务、展示、科研', 7, 8, FALSE, 'ON_SALE', 0
FROM product_category c
WHERE c.name = '人形机器人'
  AND NOT EXISTS (SELECT 1 FROM product WHERE title = '智元 灵犀 X2 人形机器人');

-- SKU：每个演示商品一个标准版；价格仅为演示。
INSERT INTO product_sku (product_id, spec_label, spec, price_cents, stock, status, version)
SELECT p.id, '标准版', jsonb_build_object('版本', '标准版'), v.price, v.stock, 'ENABLED', 0
FROM product p
JOIN (VALUES
    ('宇树 G1 人形机器人', 15990000::bigint, 8),
    ('智元 D1 Max 四足机器人', 6990000::bigint, 12),
    ('云深处 山猫 S10 轮足机器人', 12990000::bigint, 5),
    ('优必选 Walker C1 人形机器人', 29990000::bigint, 3),
    ('乐聚 KUAVO5 全尺寸人形机器人', 19990000::bigint, 6),
    ('智元 灵犀 X2 人形机器人', 8990000::bigint, 10)
) AS v(title, price, stock) ON v.title = p.title
WHERE NOT EXISTS (
    SELECT 1 FROM product_sku s WHERE s.product_id = p.id AND s.spec_label = '标准版'
);
