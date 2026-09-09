ALTER TABLE sys_user
    ADD COLUMN avatar_url VARCHAR(512),
    ADD COLUMN bio VARCHAR(200);

ALTER TABLE post
    ADD COLUMN like_count INT NOT NULL DEFAULT 0,
    ADD COLUMN favorite_count INT NOT NULL DEFAULT 0;

ALTER TABLE article
    ADD COLUMN like_count INT NOT NULL DEFAULT 0,
    ADD COLUMN favorite_count INT NOT NULL DEFAULT 0;

ALTER TABLE product
    ADD COLUMN favorite_count INT NOT NULL DEFAULT 0;

CREATE TABLE content_like (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id BIGINT NOT NULL,
    target_type VARCHAR(16) NOT NULL,
    target_id BIGINT NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_content_like_user_target UNIQUE (user_id, target_type, target_id)
);

CREATE INDEX idx_content_like_target ON content_like (target_type, target_id);
CREATE INDEX idx_content_like_user ON content_like (user_id);

CREATE TABLE favorite (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id BIGINT NOT NULL,
    target_type VARCHAR(16) NOT NULL,
    target_id BIGINT NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_favorite_user_target UNIQUE (user_id, target_type, target_id)
);

CREATE INDEX idx_favorite_target ON favorite (target_type, target_id);
CREATE INDEX idx_favorite_user ON favorite (user_id);

COMMENT ON COLUMN sys_user.avatar_url IS '用户头像 URL，可空；本轮不提供文件上传。';
COMMENT ON COLUMN sys_user.bio IS '个人简介，最多 200 个字符，可空。';

COMMENT ON COLUMN post.like_count IS '动态收到的点赞数，原子维护且不低于 0。';
COMMENT ON COLUMN post.favorite_count IS '动态被收藏数，原子维护且不低于 0。';
COMMENT ON COLUMN article.like_count IS '文章收到的点赞数，原子维护且不低于 0。';
COMMENT ON COLUMN article.favorite_count IS '文章被收藏数，原子维护且不低于 0。';
COMMENT ON COLUMN product.favorite_count IS '商品被收藏数，原子维护且不低于 0。';

COMMENT ON TABLE content_like IS '动态与文章点赞关系；物理删除内容时由应用事务级联清理。';
COMMENT ON COLUMN content_like.id IS '点赞关系主键。';
COMMENT ON COLUMN content_like.user_id IS '点赞用户 ID。';
COMMENT ON COLUMN content_like.target_type IS '点赞目标类型：POST 动态、ARTICLE 文章。';
COMMENT ON COLUMN content_like.target_id IS '点赞目标 ID。';
COMMENT ON COLUMN content_like.version IS '乐观锁版本号。';
COMMENT ON COLUMN content_like.created_at IS '点赞关系创建时间。';
COMMENT ON COLUMN content_like.updated_at IS '点赞关系更新时间。';

COMMENT ON TABLE favorite IS '商品、动态与文章收藏关系；物理删除内容时由应用事务级联清理。';
COMMENT ON COLUMN favorite.id IS '收藏关系主键。';
COMMENT ON COLUMN favorite.user_id IS '收藏用户 ID。';
COMMENT ON COLUMN favorite.target_type IS '收藏目标类型：POST 动态、ARTICLE 文章、PRODUCT 商品。';
COMMENT ON COLUMN favorite.target_id IS '收藏目标 ID。';
COMMENT ON COLUMN favorite.version IS '乐观锁版本号。';
COMMENT ON COLUMN favorite.created_at IS '收藏关系创建时间。';
COMMENT ON COLUMN favorite.updated_at IS '收藏关系更新时间。';
