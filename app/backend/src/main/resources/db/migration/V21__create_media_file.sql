CREATE TABLE media_file (
    id BIGSERIAL PRIMARY KEY,
    owner_id BIGINT REFERENCES sys_user(id) ON DELETE SET NULL,
    media_type VARCHAR(16) NOT NULL CHECK (media_type IN ('IMAGE', 'VIDEO')),
    storage_key VARCHAR(255) NOT NULL UNIQUE,
    original_name VARCHAR(255),
    mime_type VARCHAR(64) NOT NULL,
    size_bytes BIGINT NOT NULL CHECK (size_bytes >= 0),
    width INTEGER,
    height INTEGER,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted_at TIMESTAMPTZ
);

COMMENT ON TABLE media_file IS '媒体文件元数据表，文件内容存放在本地媒体目录';
COMMENT ON COLUMN media_file.id IS '媒体文件主键';
COMMENT ON COLUMN media_file.owner_id IS '上传者用户 ID，用户删除后保留媒体记录';
COMMENT ON COLUMN media_file.media_type IS '媒体类型：IMAGE 图片或 VIDEO 视频';
COMMENT ON COLUMN media_file.storage_key IS '服务端生成的相对存储键，不含原始文件名';
COMMENT ON COLUMN media_file.original_name IS '上传时的原始文件名，仅用于展示';
COMMENT ON COLUMN media_file.mime_type IS '服务端根据文件内容嗅探出的 MIME 类型';
COMMENT ON COLUMN media_file.size_bytes IS '媒体文件大小，单位字节';
COMMENT ON COLUMN media_file.width IS '图片宽度，单位像素，视频可空';
COMMENT ON COLUMN media_file.height IS '图片高度，单位像素，视频可空';
COMMENT ON COLUMN media_file.version IS '乐观锁版本号';
COMMENT ON COLUMN media_file.created_at IS '上传时间';
COMMENT ON COLUMN media_file.updated_at IS '最后更新时间';
COMMENT ON COLUMN media_file.deleted_at IS '软删除时间，非空时媒体不可读取';

CREATE INDEX idx_media_file_owner_id ON media_file (owner_id);
CREATE INDEX idx_media_file_created_at ON media_file (created_at);
