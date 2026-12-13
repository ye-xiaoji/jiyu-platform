-- 父块索引：同一来源连续子块聚合成约 1600 字的上下文窗口，子块召回后按需回填。
ALTER TABLE ai_chunk ADD COLUMN parent_id VARCHAR(180);
ALTER TABLE ai_chunk ADD COLUMN parent_text TEXT NOT NULL DEFAULT '';

CREATE INDEX idx_ai_chunk_parent ON ai_chunk (parent_id);

COMMENT ON COLUMN ai_chunk.parent_id IS '父块稳定 ID：<source_id>#P<序号>';
COMMENT ON COLUMN ai_chunk.parent_text IS '同一来源连续子块聚合的上下文窗口，用于子块召回后的父级回填';
