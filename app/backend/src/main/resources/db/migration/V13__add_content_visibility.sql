ALTER TABLE post
    ADD COLUMN visibility_status VARCHAR(16) NOT NULL DEFAULT 'VISIBLE';

ALTER TABLE article
    ADD COLUMN visibility_status VARCHAR(16) NOT NULL DEFAULT 'VISIBLE';

ALTER TABLE comment
    ADD COLUMN visibility_status VARCHAR(16) NOT NULL DEFAULT 'VISIBLE';

COMMENT ON COLUMN post.visibility_status IS '动态可见状态：VISIBLE 可见、HIDDEN 隐藏；隐藏对所有用户不可见且不改变互动计数。';
COMMENT ON COLUMN article.visibility_status IS '文章可见状态：VISIBLE 可见、HIDDEN 隐藏；隐藏对所有用户不可见且不改变互动计数。';
COMMENT ON COLUMN comment.visibility_status IS '评论可见状态：VISIBLE 可见、HIDDEN 隐藏；隐藏父评论时其直接回复对用户不可见。';
