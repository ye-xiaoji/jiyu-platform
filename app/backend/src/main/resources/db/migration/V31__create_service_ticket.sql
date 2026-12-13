-- 售后工单：AI 诊断结果经用户确认后落单，保留诊断摘要与引用，供用户和管理员追踪。
CREATE TABLE service_ticket (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES sys_user (id) ON DELETE CASCADE,
    product_id BIGINT REFERENCES product (id) ON DELETE SET NULL,
    product_title VARCHAR(200) NOT NULL DEFAULT '',
    symptom VARCHAR(500) NOT NULL DEFAULT '',
    error_code VARCHAR(32) NOT NULL DEFAULT '',
    summary TEXT NOT NULL DEFAULT '',
    sources JSONB NOT NULL DEFAULT '[]'::jsonb,
    status VARCHAR(16) NOT NULL DEFAULT 'OPEN',
    admin_note VARCHAR(2000) NOT NULL DEFAULT '',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_service_ticket_user_created ON service_ticket (user_id, created_at DESC, id DESC);
CREATE INDEX idx_service_ticket_status_created ON service_ticket (status, created_at DESC, id DESC);

COMMENT ON TABLE service_ticket IS '机器人售后工单；由用户确认 AI 诊断后创建';
COMMENT ON COLUMN service_ticket.summary IS '诊断摘要，可由 AI 回答或用户补充';
COMMENT ON COLUMN service_ticket.sources IS '诊断引用：source_id、文档标题、章节等，不包含聊天正文';
COMMENT ON COLUMN service_ticket.status IS 'OPEN/PROCESSING/RESOLVED/CLOSED';
