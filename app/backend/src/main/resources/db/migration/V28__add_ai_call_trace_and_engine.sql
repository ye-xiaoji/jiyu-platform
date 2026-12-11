-- AI 服务 Python 化 P1：补调用可追溯字段（引擎、追踪 ID、提示词版本）。
ALTER TABLE ai_call_log
    ADD COLUMN trace_id VARCHAR(64);

ALTER TABLE ai_call_log
    ADD COLUMN engine VARCHAR(16) NOT NULL DEFAULT 'java';

ALTER TABLE ai_message
    ADD COLUMN prompt_version VARCHAR(32);

COMMENT ON COLUMN ai_call_log.trace_id IS '贯穿 Java、Python 与模型的服务端追踪 ID；历史行为空';
COMMENT ON COLUMN ai_call_log.engine IS '本次调用实际使用的引擎：java 为进程内 Spring AI，python 为外部 AI 服务';
COMMENT ON COLUMN ai_message.prompt_version IS '生成该助手回答时使用的提示词版本；用户消息为空';

CREATE INDEX idx_ai_call_log_trace_id ON ai_call_log (trace_id);
