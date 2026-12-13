-- 本地 RAG 向量层：chunk 元数据与 embedding 同表存放。
-- 当前规模（约 4k chunk × 512 维）由 Python 进程内做余弦检索，不依赖 pgvector；
-- 后续若启用 pgvector，可将 embedding 列迁移为 vector(512) 并加 HNSW 索引。
CREATE TABLE ai_chunk (
    id BIGSERIAL PRIMARY KEY,
    chunk_id VARCHAR(160) NOT NULL UNIQUE,
    source_id VARCHAR(160) NOT NULL,
    source_title VARCHAR(300) NOT NULL DEFAULT '',
    vendor VARCHAR(120) NOT NULL,
    model VARCHAR(120) NOT NULL,
    doc_type VARCHAR(80) NOT NULL DEFAULT '',
    language VARCHAR(16) NOT NULL DEFAULT 'zh',
    section VARCHAR(500) NOT NULL DEFAULT '',
    text TEXT NOT NULL,
    chars INTEGER NOT NULL CHECK (chars > 0),
    source_url VARCHAR(500) NOT NULL DEFAULT '',
    official BOOLEAN NOT NULL DEFAULT TRUE,
    content_hash CHAR(64) NOT NULL,
    embedding_model VARCHAR(120) NOT NULL,
    embedding_dim SMALLINT NOT NULL CHECK (embedding_dim > 0),
    embedding REAL[] NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_ai_chunk_source ON ai_chunk (source_id);
CREATE INDEX idx_ai_chunk_vendor_model ON ai_chunk (vendor, model);
CREATE INDEX idx_ai_chunk_doc_type ON ai_chunk (doc_type);

COMMENT ON TABLE ai_chunk IS 'RAG 手册切块；embedding 由 AI 服务本地模型生成，仅用于召回';
COMMENT ON COLUMN ai_chunk.chunk_id IS '稳定切块 ID：<source_id>#<序号>';
COMMENT ON COLUMN ai_chunk.source_id IS '来源文档 ID，可追溯到 data/rag/metadata/sources.csv';
COMMENT ON COLUMN ai_chunk.content_hash IS '切块正文 SHA-256，用于增量重建';
COMMENT ON COLUMN ai_chunk.embedding_model IS '生成向量的模型名；模型变更后整表重建';
COMMENT ON COLUMN ai_chunk.embedding IS 'L2 归一化后的 float32 向量；当前 512 维';
