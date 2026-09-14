ALTER TABLE ai_message
    ADD COLUMN incomplete BOOLEAN NOT NULL DEFAULT FALSE;

COMMENT ON COLUMN ai_message.incomplete IS '流式中断或用户停止时落库的部分回答，TRUE 表示回答未完成。';
