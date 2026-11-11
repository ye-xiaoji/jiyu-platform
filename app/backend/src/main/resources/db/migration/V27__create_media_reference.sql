CREATE TABLE media_reference (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    media_id BIGINT NOT NULL,
    target_type VARCHAR(16) NOT NULL,
    target_id BIGINT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_media_reference UNIQUE (media_id, target_type, target_id),
    CONSTRAINT ck_media_reference_target_type CHECK (target_type IN ('POST','ARTICLE','USER'))
);
CREATE INDEX idx_media_reference_media ON media_reference(media_id);
CREATE INDEX idx_media_reference_target ON media_reference(target_type, target_id);
COMMENT ON TABLE media_reference IS '媒体与内容及用户头像的引用关系';
COMMENT ON COLUMN media_reference.id IS '引用关系主键';
COMMENT ON COLUMN media_reference.media_id IS '媒体编号，不使用外键';
COMMENT ON COLUMN media_reference.target_type IS '引用目标类型：POST动态、ARTICLE文章、USER用户';
COMMENT ON COLUMN media_reference.target_id IS '引用目标编号';
COMMENT ON COLUMN media_reference.created_at IS '引用关系创建时间';

-- 回填所有媒体（含软删）及隐藏内容，保持原数字边界。
INSERT INTO media_reference (media_id, target_type, target_id)
SELECT m.id, 'POST', p.id FROM media_file m CROSS JOIN post p
WHERE p.images::text ~ ('/api/media/' || m.id || '([^0-9]|$)')
   OR p.video_url = CONCAT('/api/media/', m.id)
UNION ALL
SELECT m.id, 'ARTICLE', a.id FROM media_file m CROSS JOIN article a
WHERE a.cover_url = CONCAT('/api/media/', m.id)
   OR a.content ~ ('/api/media/' || m.id || '([^0-9]|$)')
UNION ALL
SELECT m.id, 'USER', u.id FROM media_file m CROSS JOIN sys_user u
WHERE u.avatar_url = CONCAT('/api/media/', m.id)
ON CONFLICT DO NOTHING;
