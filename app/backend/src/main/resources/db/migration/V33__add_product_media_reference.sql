-- 商品封面/图集/视频同样纳入媒体引用保护，避免商品媒体被孤儿清理误删。
ALTER TABLE media_reference DROP CONSTRAINT IF EXISTS ck_media_reference_target_type;

ALTER TABLE media_reference ADD CONSTRAINT ck_media_reference_target_type
    CHECK (target_type IN ('POST', 'ARTICLE', 'USER', 'PRODUCT')) NOT VALID;

COMMENT ON COLUMN media_reference.target_type IS '引用目标类型：POST动态、ARTICLE文章、USER用户、PRODUCT商品';
