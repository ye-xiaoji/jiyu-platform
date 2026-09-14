-- 仅允许对 jiyu_test 执行；不要把数据库名替换为 jiyu。
-- 重置会清空 sys_user，因此不会保留管理员账号；管理端手测前需另行准备测试账号。
DO $$
BEGIN
    IF current_database() <> 'jiyu_test' THEN
        RAISE EXCEPTION '安全拦截：本脚本只能在 jiyu_test 执行，当前数据库为 %', current_database();
    END IF;
END $$;

BEGIN;

TRUNCATE TABLE
    sys_user,
    cart_item,
    orders,
    order_item,
    post,
    article,
    comment,
    content_like,
    favorite,
    media_file,
    purchase_intent,
    ai_message,
    ai_call_log,
    ai_session,
    product_sku,
    product,
    product_category
RESTART IDENTITY CASCADE;

-- 恢复 V4 的分类/商品/SKU 演示种子；不触碰 flyway_schema_history。
INSERT INTO product_category (name, sort, status) VALUES
    ('人形机器人', 10, 'ENABLED'),
    ('机械臂', 20, 'ENABLED'),
    ('智能配件', 30, 'ENABLED'),
    ('历史设备', 40, 'DISABLED');

INSERT INTO product (title, subtitle, brand, category_id, cover_url, description, sales, status)
SELECT '灵巧人形机器人', '面向开发者的开放式机器人平台', 'Jiyu', id,
       'https://example.com/robot.png', '开发演示商品', 128, 'ON_SALE'
FROM product_category WHERE name = '人形机器人';
INSERT INTO product (title, subtitle, brand, category_id, cover_url, description, sales, status)
SELECT '协作机械臂 C1', '安全易用的桌面协作机械臂', 'Jiyu', id,
       'https://example.com/arm.png', '开发演示商品', 96, 'ON_SALE'
FROM product_category WHERE name = '机械臂';
INSERT INTO product (title, subtitle, brand, category_id, cover_url, description, sales, status)
SELECT '视觉传感器套装', '为机器人增加环境感知能力', 'VisionLab', id,
       'https://example.com/sensor.png', '开发演示商品', 64, 'ON_SALE'
FROM product_category WHERE name = '智能配件';
INSERT INTO product (title, subtitle, brand, category_id, cover_url, description, sales, status)
SELECT '教育开发套件', '适合课程与实验室使用', 'Jiyu', id,
       'https://example.com/edu.png', '开发演示商品', 42, 'ON_SALE'
FROM product_category WHERE name = '人形机器人';
INSERT INTO product (title, subtitle, brand, category_id, cover_url, description, sales, status)
SELECT '旧款执行器', '已停止销售的演示商品', 'Jiyu', id,
       'https://example.com/old.png', '开发演示商品', 12, 'OFF_SHELF'
FROM product_category WHERE name = '机械臂';

INSERT INTO product_sku (product_id, spec_label, spec, price_cents, stock, status)
SELECT id, '标准版', '{"版本":"标准版"}', 199900, 30, 'ENABLED'
FROM product WHERE title = '灵巧人形机器人';
INSERT INTO product_sku (product_id, spec_label, spec, price_cents, stock, status)
SELECT id, '专业版', '{"版本":"专业版"}', 299900, 5, 'ENABLED'
FROM product WHERE title = '灵巧人形机器人';
INSERT INTO product_sku (product_id, spec_label, spec, price_cents, stock, status)
SELECT id, '桌面版', '{"版本":"桌面版"}', 89900, 10, 'ENABLED'
FROM product WHERE title = '协作机械臂 C1';
INSERT INTO product_sku (product_id, spec_label, spec, price_cents, stock, status)
SELECT id, '深度版', '{"版本":"深度版"}', 129900, 0, 'ENABLED'
FROM product WHERE title = '协作机械臂 C1';
INSERT INTO product_sku (product_id, spec_label, spec, price_cents, stock, status)
SELECT id, '基础套装', '{"套装":"基础"}', 29900, 1, 'ENABLED'
FROM product WHERE title = '视觉传感器套装';
INSERT INTO product_sku (product_id, spec_label, spec, price_cents, stock, status)
SELECT id, '实验室版', '{"套装":"实验室"}', 59900, 30, 'ENABLED'
FROM product WHERE title = '教育开发套件';
INSERT INTO product_sku (product_id, spec_label, spec, price_cents, stock, status)
SELECT id, '历史版', '{"版本":"历史版"}', 49900, 30, 'ENABLED'
FROM product WHERE title = '旧款执行器';
INSERT INTO product_sku (product_id, spec_label, spec, price_cents, stock, status)
SELECT id, '隐藏版', '{"版本":"隐藏版"}', 69900, 30, 'DISABLED'
FROM product WHERE title = '教育开发套件';

COMMIT;

SELECT 'sys_user' AS table_name, COUNT(*) AS row_count FROM sys_user
UNION ALL SELECT 'post', COUNT(*) FROM post
UNION ALL SELECT 'article', COUNT(*) FROM article
UNION ALL SELECT 'comment', COUNT(*) FROM comment
UNION ALL SELECT 'purchase_intent', COUNT(*) FROM purchase_intent
UNION ALL SELECT 'cart_item', COUNT(*) FROM cart_item
UNION ALL SELECT 'orders', COUNT(*) FROM orders
UNION ALL SELECT 'order_item', COUNT(*) FROM order_item
UNION ALL SELECT 'favorite', COUNT(*) FROM favorite
UNION ALL SELECT 'content_like', COUNT(*) FROM content_like
UNION ALL SELECT 'ai_session', COUNT(*) FROM ai_session
UNION ALL SELECT 'ai_message', COUNT(*) FROM ai_message
UNION ALL SELECT 'ai_call_log', COUNT(*) FROM ai_call_log
UNION ALL SELECT 'media_file', COUNT(*) FROM media_file
UNION ALL SELECT 'product_category', COUNT(*) FROM product_category
UNION ALL SELECT 'product', COUNT(*) FROM product
UNION ALL SELECT 'product_sku', COUNT(*) FROM product_sku
ORDER BY table_name;
