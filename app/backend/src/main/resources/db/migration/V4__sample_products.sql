-- 开发演示数据，仅供目录浏览与联调验证；不得作为业务数据或测试断言来源。
INSERT INTO product_category (name, sort, status) VALUES
    ('人形机器人', 10, 'ENABLED'), ('机械臂', 20, 'ENABLED'), ('智能配件', 30, 'ENABLED'),
    ('历史设备', 40, 'DISABLED');

INSERT INTO product (title, subtitle, brand, category_id, cover_url, description, sales, status)
SELECT '灵巧人形机器人', '面向开发者的开放式机器人平台', 'Jiyu', id, 'https://example.com/robot.png', '开发演示商品', 128, 'ON_SALE'
FROM product_category WHERE name = '人形机器人';
INSERT INTO product (title, subtitle, brand, category_id, cover_url, description, sales, status)
SELECT '协作机械臂 C1', '安全易用的桌面协作机械臂', 'Jiyu', id, 'https://example.com/arm.png', '开发演示商品', 96, 'ON_SALE'
FROM product_category WHERE name = '机械臂';
INSERT INTO product (title, subtitle, brand, category_id, cover_url, description, sales, status)
SELECT '视觉传感器套装', '为机器人增加环境感知能力', 'VisionLab', id, 'https://example.com/sensor.png', '开发演示商品', 64, 'ON_SALE'
FROM product_category WHERE name = '智能配件';
INSERT INTO product (title, subtitle, brand, category_id, cover_url, description, sales, status)
SELECT '教育开发套件', '适合课程与实验室使用', 'Jiyu', id, 'https://example.com/edu.png', '开发演示商品', 42, 'ON_SALE'
FROM product_category WHERE name = '人形机器人';
INSERT INTO product (title, subtitle, brand, category_id, cover_url, description, sales, status)
SELECT '旧款执行器', '已停止销售的演示商品', 'Jiyu', id, 'https://example.com/old.png', '开发演示商品', 12, 'OFF_SHELF'
FROM product_category WHERE name = '机械臂';

INSERT INTO product_sku (product_id, spec_label, spec, price_cents, stock, status)
SELECT id, '标准版', '{"版本":"标准版"}', 199900, 30, 'ENABLED' FROM product WHERE title = '灵巧人形机器人';
INSERT INTO product_sku (product_id, spec_label, spec, price_cents, stock, status)
SELECT id, '专业版', '{"版本":"专业版"}', 299900, 5, 'ENABLED' FROM product WHERE title = '灵巧人形机器人';
INSERT INTO product_sku (product_id, spec_label, spec, price_cents, stock, status)
SELECT id, '桌面版', '{"版本":"桌面版"}', 89900, 10, 'ENABLED' FROM product WHERE title = '协作机械臂 C1';
INSERT INTO product_sku (product_id, spec_label, spec, price_cents, stock, status)
SELECT id, '深度版', '{"版本":"深度版"}', 129900, 0, 'ENABLED' FROM product WHERE title = '协作机械臂 C1';
INSERT INTO product_sku (product_id, spec_label, spec, price_cents, stock, status)
SELECT id, '基础套装', '{"套装":"基础"}', 29900, 1, 'ENABLED' FROM product WHERE title = '视觉传感器套装';
INSERT INTO product_sku (product_id, spec_label, spec, price_cents, stock, status)
SELECT id, '实验室版', '{"套装":"实验室"}', 59900, 30, 'ENABLED' FROM product WHERE title = '教育开发套件';
INSERT INTO product_sku (product_id, spec_label, spec, price_cents, stock, status)
SELECT id, '历史版', '{"版本":"历史版"}', 49900, 30, 'ENABLED' FROM product WHERE title = '旧款执行器';
INSERT INTO product_sku (product_id, spec_label, spec, price_cents, stock, status)
SELECT id, '隐藏版', '{"版本":"隐藏版"}', 69900, 30, 'DISABLED' FROM product WHERE title = '教育开发套件';
