ALTER TABLE ai_message ADD COLUMN proposed_action JSONB;
COMMENT ON COLUMN ai_message.proposed_action IS 'AI 助手建议动作，仅供用户确认，不代表已执行';
