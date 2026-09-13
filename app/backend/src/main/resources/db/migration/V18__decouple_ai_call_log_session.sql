ALTER TABLE ai_call_log
    ALTER COLUMN session_id DROP NOT NULL;

ALTER TABLE ai_call_log
    DROP CONSTRAINT ai_call_log_session_id_fkey;

ALTER TABLE ai_call_log
    ADD CONSTRAINT ai_call_log_session_id_fkey
        FOREIGN KEY (session_id) REFERENCES ai_session (id) ON DELETE SET NULL;

COMMENT ON COLUMN ai_call_log.session_id IS '关联 AI 会话 ID；会话删除后置空，调用日志留存用于历史统计。';
