-- 真实目标评论分页：target_type/target_id + VISIBLE，created_at/id 正序；
-- 从目标全量读取后排序转为有序 Index Scan + Limit；覆盖 parent_id 供可见父评论过滤与计数。
CREATE INDEX idx_comment_visible_target_created
    ON comment (target_type, target_id, created_at, id)
    INCLUDE (parent_id)
    WHERE visibility_status = 'VISIBLE';

-- 用户评论的隐藏父评论 NOT IN 子查询：避免为寻找少量隐藏父评论扫描全部评论。
-- 预期从 Seq Scan 转为只枚举隐藏 id 的 Index Only Scan。
CREATE INDEX idx_comment_hidden_id ON comment (id) WHERE visibility_status = 'HIDDEN';

-- 管理端评论全局时间/id 倒序与旧简化可见评论分页；预期 Index Scan + Limit，避免全表排序。
CREATE INDEX idx_comment_created_id ON comment (created_at DESC, id DESC);

-- 公开文章时间倒序、管理端时间/id 倒序；预期 Index Scan + Limit。
-- 保留既有 category/created_at 索引，不替换其分类范围查询能力。
CREATE INDEX idx_article_created_id ON article (created_at DESC, id DESC);
