CREATE TABLE post (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id BIGINT NOT NULL,
    type VARCHAR(16) NOT NULL,
    text VARCHAR(500) NOT NULL,
    images JSONB NOT NULL DEFAULT '[]'::jsonb,
    video_url VARCHAR(512),
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_post_user ON post (user_id);
CREATE INDEX idx_post_created_at ON post (created_at DESC);

CREATE TABLE article (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id BIGINT NOT NULL,
    category VARCHAR(24) NOT NULL,
    title VARCHAR(64) NOT NULL,
    cover_url VARCHAR(512),
    summary VARCHAR(200),
    content TEXT NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_article_category_created ON article (category, created_at DESC);

CREATE TABLE comment (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    target_type VARCHAR(16) NOT NULL,
    target_id BIGINT NOT NULL,
    parent_id BIGINT,
    user_id BIGINT NOT NULL,
    content VARCHAR(500) NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_comment_target ON comment (target_type, target_id, id);
CREATE INDEX idx_comment_user ON comment (user_id);

COMMENT ON TABLE post IS '技术社区动态，保存轻量交流内容及媒体 URL。';
COMMENT ON COLUMN post.id IS '动态主键。';
COMMENT ON COLUMN post.user_id IS '发布者用户 ID。';
COMMENT ON COLUMN post.type IS '动态类型：DEVLOG 日常开发、PROJECT 项目进展、TECH_DEMO 技术展示、HELP 技术求助。';
COMMENT ON COLUMN post.text IS '动态正文，最多 500 个字符，按纯文本多行展示。';
COMMENT ON COLUMN post.images IS '图片 URL 数组，最多 9 个；与 video_url 二选一。';
COMMENT ON COLUMN post.video_url IS '视频 URL，可空；与 images 二选一。';
COMMENT ON COLUMN post.version IS '乐观锁版本号。';
COMMENT ON COLUMN post.created_at IS '创建时间。';
COMMENT ON COLUMN post.updated_at IS '最后更新时间。';

COMMENT ON TABLE article IS '技术社区文章，保存论坛中的技术沉淀内容。';
COMMENT ON COLUMN article.id IS '文章主键。';
COMMENT ON COLUMN article.user_id IS '作者用户 ID。';
COMMENT ON COLUMN article.category IS '文章分类：硬件、软件、算法、ROS_ROS2、控制与运动、计算机视觉、嵌入式、机械结构、项目展示。';
COMMENT ON COLUMN article.title IS '文章标题，最多 64 个字符。';
COMMENT ON COLUMN article.cover_url IS '封面图片 URL，可空。';
COMMENT ON COLUMN article.summary IS '文章摘要，可空，最多 200 个字符。';
COMMENT ON COLUMN article.content IS '文章正文，纯文本多行内容，不保存富文本标记。';
COMMENT ON COLUMN article.version IS '乐观锁版本号。';
COMMENT ON COLUMN article.created_at IS '创建时间。';
COMMENT ON COLUMN article.updated_at IS '最后更新时间。';

COMMENT ON TABLE comment IS '技术社区统一评论，支持动态或文章下的一级回复。';
COMMENT ON COLUMN comment.id IS '评论主键。';
COMMENT ON COLUMN comment.target_type IS '评论目标类型：POST 动态、ARTICLE 文章。';
COMMENT ON COLUMN comment.target_id IS '评论目标 ID。';
COMMENT ON COLUMN comment.parent_id IS '一级回复指向的父评论 ID，可空；不允许多级回复。';
COMMENT ON COLUMN comment.user_id IS '评论者用户 ID。';
COMMENT ON COLUMN comment.content IS '评论正文，最多 500 个字符，按纯文本展示。';
COMMENT ON COLUMN comment.version IS '乐观锁版本号。';
COMMENT ON COLUMN comment.created_at IS '创建时间。';
COMMENT ON COLUMN comment.updated_at IS '最后更新时间。';
