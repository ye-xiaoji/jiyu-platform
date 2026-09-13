CREATE TABLE ai_session (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES sys_user (id),
    title VARCHAR(30) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE ai_message (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    session_id BIGINT NOT NULL REFERENCES ai_session (id) ON DELETE CASCADE,
    role VARCHAR(16) NOT NULL,
    content TEXT NOT NULL,
    prompt_tokens INTEGER NOT NULL DEFAULT 0,
    completion_tokens INTEGER NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_ai_message_role CHECK (role IN ('USER', 'ASSISTANT'))
);

CREATE TABLE ai_call_log (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES sys_user (id),
    session_id BIGINT NOT NULL REFERENCES ai_session (id) ON DELETE CASCADE,
    provider VARCHAR(32) NOT NULL,
    model VARCHAR(64) NOT NULL,
    status VARCHAR(16) NOT NULL,
    error_code VARCHAR(64),
    prompt_tokens INTEGER NOT NULL DEFAULT 0,
    completion_tokens INTEGER NOT NULL DEFAULT 0,
    reasoning_tokens INTEGER NOT NULL DEFAULT 0,
    latency_ms BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_ai_call_log_status CHECK (status IN ('SUCCESS', 'FAILED'))
);

CREATE INDEX idx_ai_session_user_updated ON ai_session (user_id, updated_at DESC, id DESC);
CREATE INDEX idx_ai_message_session_created ON ai_message (session_id, created_at, id);
CREATE INDEX idx_ai_call_log_created ON ai_call_log (created_at DESC);
CREATE INDEX idx_ai_call_log_session ON ai_call_log (session_id);

COMMENT ON TABLE ai_session IS '用户 AI 对话会话，仅本人可见。';
COMMENT ON COLUMN ai_session.id IS 'AI 会话主键。';
COMMENT ON COLUMN ai_session.user_id IS '会话所属用户 ID，不接受接口传入他人用户 ID。';
COMMENT ON COLUMN ai_session.title IS '会话标题，取首条用户消息前 30 个字符。';
COMMENT ON COLUMN ai_session.created_at IS '会话创建时间。';
COMMENT ON COLUMN ai_session.updated_at IS '最近一次消息成功写入后的更新时间。';

COMMENT ON TABLE ai_message IS 'AI 会话正文，仅用户本人可读，管理员查询不得关联此表。';
COMMENT ON COLUMN ai_message.id IS 'AI 消息主键。';
COMMENT ON COLUMN ai_message.session_id IS '所属 AI 会话 ID。';
COMMENT ON COLUMN ai_message.role IS '消息角色：USER 用户消息、ASSISTANT 助手消息。';
COMMENT ON COLUMN ai_message.content IS '消息正文；不保存 reasoning_content 思考过程。';
COMMENT ON COLUMN ai_message.prompt_tokens IS '该消息关联调用的输入 token 数；用户消息通常为 0。';
COMMENT ON COLUMN ai_message.completion_tokens IS '该消息关联调用的输出 token 数；助手消息记录实际用量。';
COMMENT ON COLUMN ai_message.created_at IS '消息创建时间。';

COMMENT ON TABLE ai_call_log IS 'AI 调用统计日志，不保存提示词、回答正文或密钥。';
COMMENT ON COLUMN ai_call_log.id IS 'AI 调用日志主键。';
COMMENT ON COLUMN ai_call_log.user_id IS '发起调用的用户 ID。';
COMMENT ON COLUMN ai_call_log.session_id IS '关联的 AI 会话 ID。';
COMMENT ON COLUMN ai_call_log.provider IS '模型服务提供方标识。';
COMMENT ON COLUMN ai_call_log.model IS '实际请求模型名称。';
COMMENT ON COLUMN ai_call_log.status IS '调用状态：SUCCESS 成功、FAILED 失败。';
COMMENT ON COLUMN ai_call_log.error_code IS '失败分类码；成功时为空。';
COMMENT ON COLUMN ai_call_log.prompt_tokens IS '模型报告的输入 token 数，取不到时为 0。';
COMMENT ON COLUMN ai_call_log.completion_tokens IS '模型报告的输出 token 数，取不到时为 0。';
COMMENT ON COLUMN ai_call_log.reasoning_tokens IS '模型报告的推理 token 数，取不到时为 0。';
COMMENT ON COLUMN ai_call_log.latency_ms IS '本次模型调用耗时，单位毫秒。';
COMMENT ON COLUMN ai_call_log.created_at IS '调用日志创建时间。';
