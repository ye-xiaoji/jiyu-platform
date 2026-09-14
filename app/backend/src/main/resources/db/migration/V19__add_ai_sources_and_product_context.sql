ALTER TABLE ai_message
    ADD COLUMN sources JSONB NOT NULL DEFAULT '[]'::jsonb;

ALTER TABLE ai_session
    ADD COLUMN context_product_id BIGINT;

COMMENT ON COLUMN ai_message.sources IS '助手消息的引用来源，仅保存本次服务端实际注入的商品或文章召回结果。';
COMMENT ON COLUMN ai_session.context_product_id IS '会话级商品上下文，来自商品详情页快捷咨询入口；检索时无条件优先注入该商品。';
