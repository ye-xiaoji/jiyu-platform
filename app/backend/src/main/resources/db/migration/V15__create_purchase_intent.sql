CREATE TABLE purchase_intent (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    sku_id BIGINT,
    type VARCHAR(16) NOT NULL,
    message VARCHAR(500) NOT NULL,
    contact VARCHAR(128),
    status VARCHAR(16) NOT NULL DEFAULT 'PENDING',
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_purchase_intent_type CHECK (type IN ('CONSULT', 'PURCHASE')),
    CONSTRAINT ck_purchase_intent_status CHECK (status IN ('PENDING', 'CONTACTED', 'CLOSED', 'CANCELED'))
);

CREATE UNIQUE INDEX uk_purchase_intent_pending
    ON purchase_intent (user_id, product_id, type)
    WHERE status = 'PENDING';
CREATE INDEX idx_purchase_intent_user_created ON purchase_intent (user_id, created_at DESC);
CREATE INDEX idx_purchase_intent_admin_filter
    ON purchase_intent (status, type, product_id, created_at DESC);

COMMENT ON TABLE purchase_intent IS '用户对商品提交的咨询或采购意向，独立于订单且保留撤回记录。';
COMMENT ON COLUMN purchase_intent.id IS '购买意愿主键。';
COMMENT ON COLUMN purchase_intent.user_id IS '提交意愿的用户 ID。';
COMMENT ON COLUMN purchase_intent.product_id IS '意向商品 ID；列表展示通过商品关联读取标题，不做上架状态过滤。';
COMMENT ON COLUMN purchase_intent.sku_id IS '可选的商品规格 ID；不保存价格或库存快照。';
COMMENT ON COLUMN purchase_intent.type IS '意向类型：CONSULT 咨询、PURCHASE 采购。';
COMMENT ON COLUMN purchase_intent.message IS '意向说明，必填，最多 500 个字符。';
COMMENT ON COLUMN purchase_intent.contact IS '提交时可选的联系方式；为空时后台使用用户昵称和邮箱联系。';
COMMENT ON COLUMN purchase_intent.status IS '处理状态：PENDING 待处理、CONTACTED 已联系、CLOSED 已关闭、CANCELED 用户已撤回。';
COMMENT ON COLUMN purchase_intent.version IS '乐观锁版本号。';
COMMENT ON COLUMN purchase_intent.created_at IS '意向提交时间。';
COMMENT ON COLUMN purchase_intent.updated_at IS '意向最后状态变更时间。';
