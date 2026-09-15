ALTER TABLE post
    ADD COLUMN help_status VARCHAR(16);

ALTER TABLE sys_user
    ADD COLUMN tech_direction VARCHAR(32);

ALTER TABLE post
    ADD CONSTRAINT ck_post_help_status
        CHECK (help_status IS NULL OR help_status IN ('OPEN', 'RESOLVED'));

COMMENT ON COLUMN post.help_status IS '技术求助状态：OPEN 待解决、RESOLVED 已解决；仅 HELP 类型动态允许有值。';
COMMENT ON COLUMN sys_user.tech_direction IS '用户技术方向，复用文章分类领域词表，可空，最多 32 个字符。';
