-- =====================================================================
-- 机域（Jiyu）数据库 schema —— Flyway V27 整理版
--
-- 以 docs/kb/schema-v25.sql 为历史基础，追加仓库真实 V26/V27 迁移原文。
-- 当前应用的唯一演进入口仍是 app/backend/src/main/resources/db/migration/。
-- 本文件只用于知识库阅读和审阅，不接入应用，也不建议手工执行到既有库。
-- =====================================================================
-- =====================================================================
-- 机域（Jiyu）数据库 schema —— Flyway V25 快照（手写整理版）
--
-- 与 app/backend/src/main/resources/db/migration（V1–V25）的最终产物
-- 逐对象一致：17 张表、184 条中文列注释、全部约束与索引。
-- 已用临时库 + pg_dump 语义比对验证（表/列/约束/索引逐项一致）。
--
-- 注意：本文件只是知识库快照；真实 schema 演进一律走 Flyway 新迁移，
-- 不要把本文件接入应用或手工执行到既有库。
-- =====================================================================

-- ---------------------------------------------------------------------
-- 一、用户
-- ---------------------------------------------------------------------

CREATE TABLE public.sys_user (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    username character varying(32) NOT NULL,
    email character varying(128) NOT NULL,
    password_hash character varying(255) NOT NULL,
    nickname character varying(64) NOT NULL,
    role character varying(16) DEFAULT 'USER'::character varying NOT NULL,
    status character varying(16) DEFAULT 'UNVERIFIED'::character varying NOT NULL,
    email_verified boolean DEFAULT false NOT NULL,
    version bigint DEFAULT 0 NOT NULL,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    avatar_url character varying(512),
    bio character varying(200),
    must_change_password boolean DEFAULT false NOT NULL,
    tech_direction character varying(32)
);
COMMENT ON TABLE public.sys_user IS '系统用户表，保存普通用户和管理员账户信息';
COMMENT ON COLUMN public.sys_user.id IS '用户主键';
COMMENT ON COLUMN public.sys_user.username IS '用户名，大小写不敏感且唯一';
COMMENT ON COLUMN public.sys_user.email IS '邮箱地址，大小写不敏感且唯一';
COMMENT ON COLUMN public.sys_user.password_hash IS '密码哈希，不保存明文密码';
COMMENT ON COLUMN public.sys_user.nickname IS '用户昵称';
COMMENT ON COLUMN public.sys_user.role IS '用户角色：USER 普通用户，ADMIN 管理员';
COMMENT ON COLUMN public.sys_user.status IS '用户状态：UNVERIFIED 未验证，NORMAL 正常，DISABLED 禁用，DELETED 删除';
COMMENT ON COLUMN public.sys_user.email_verified IS '邮箱是否已验证';
COMMENT ON COLUMN public.sys_user.version IS '乐观锁版本号';
COMMENT ON COLUMN public.sys_user.created_at IS '创建时间';
COMMENT ON COLUMN public.sys_user.updated_at IS '最后更新时间';
COMMENT ON COLUMN public.sys_user.avatar_url IS '用户头像 URL，可空；本轮不提供文件上传。';
COMMENT ON COLUMN public.sys_user.bio IS '个人简介，最多 200 个字符，可空。';
COMMENT ON COLUMN public.sys_user.must_change_password IS '是否必须首次登录修改密码；管理员初始账号为 TRUE，改密成功后为 FALSE';
COMMENT ON COLUMN public.sys_user.tech_direction IS '用户技术方向，复用文章分类领域词表，可空，最多 32 个字符。';

CREATE UNIQUE INDEX uk_sys_user_username_lower ON public.sys_user USING btree (lower((username)::text));
CREATE UNIQUE INDEX uk_sys_user_email_lower ON public.sys_user USING btree (lower((email)::text));
CREATE INDEX idx_sys_user_role_status ON public.sys_user USING btree (role, status);
CREATE INDEX idx_sys_user_created_id_v25 ON public.sys_user USING btree (created_at DESC, id DESC);
CREATE INDEX idx_sys_user_status_created_id_v25 ON public.sys_user USING btree (status, created_at DESC, id DESC);

-- ---------------------------------------------------------------------
-- 二、商品（分类 / SPU / SKU）
-- ---------------------------------------------------------------------

CREATE TABLE public.product_category (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name character varying(32) NOT NULL,
    sort integer DEFAULT 0 NOT NULL,
    status character varying(16) DEFAULT 'ENABLED'::character varying NOT NULL,
    version bigint DEFAULT 0 NOT NULL,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL
);
COMMENT ON TABLE public.product_category IS '商品分类表，保存目录展示分类及启用状态';
COMMENT ON COLUMN public.product_category.id IS '分类主键';
COMMENT ON COLUMN public.product_category.name IS '分类名称';
COMMENT ON COLUMN public.product_category.sort IS '展示排序值，数值越小越靠前';
COMMENT ON COLUMN public.product_category.status IS '分类状态：ENABLED 启用，DISABLED 停用';
COMMENT ON COLUMN public.product_category.version IS '乐观锁版本号';
COMMENT ON COLUMN public.product_category.created_at IS '创建时间';
COMMENT ON COLUMN public.product_category.updated_at IS '最后更新时间';

CREATE TABLE public.product (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    title character varying(64) NOT NULL,
    subtitle character varying(128),
    brand character varying(32),
    category_id bigint CONSTRAINT product_category_id_not_null1 NOT NULL,
    cover_url character varying(512) NOT NULL,
    images jsonb DEFAULT '[]'::jsonb NOT NULL,
    video_url character varying(512),
    description text,
    params jsonb DEFAULT '{}'::jsonb NOT NULL,
    scenario text,
    sales integer DEFAULT 0 NOT NULL,
    status character varying(16) DEFAULT 'ON_SALE'::character varying NOT NULL,
    version bigint DEFAULT 0 NOT NULL,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    favorite_count integer DEFAULT 0 NOT NULL,
    recommended boolean DEFAULT false NOT NULL
);
COMMENT ON TABLE public.product IS '商品 SPU 表，保存商品基础信息及销售状态';
COMMENT ON COLUMN public.product.id IS '商品 SPU 主键';
COMMENT ON COLUMN public.product.title IS '商品标题';
COMMENT ON COLUMN public.product.subtitle IS '商品副标题';
COMMENT ON COLUMN public.product.brand IS '品牌名称';
COMMENT ON COLUMN public.product.category_id IS '所属分类主键';
COMMENT ON COLUMN public.product.cover_url IS '商品封面地址';
COMMENT ON COLUMN public.product.images IS '商品图片 URL 数组，JSONB 格式';
COMMENT ON COLUMN public.product.video_url IS '商品视频地址';
COMMENT ON COLUMN public.product.description IS '商品描述';
COMMENT ON COLUMN public.product.params IS '商品技术参数，JSONB 键值对象';
COMMENT ON COLUMN public.product.scenario IS '商品使用场景';
COMMENT ON COLUMN public.product.sales IS '累计销量';
COMMENT ON COLUMN public.product.status IS '商品状态：ON_SALE 上架，OFF_SHELF 下架';
COMMENT ON COLUMN public.product.version IS '乐观锁版本号';
COMMENT ON COLUMN public.product.created_at IS '创建时间';
COMMENT ON COLUMN public.product.updated_at IS '最后更新时间';
COMMENT ON COLUMN public.product.favorite_count IS '商品被收藏数，原子维护且不低于 0。';
COMMENT ON COLUMN public.product.recommended IS '商品推荐标记：TRUE 推荐，FALSE 非推荐；仅影响展示排序，不改变销量和收藏数';

CREATE INDEX idx_product_category ON public.product USING btree (category_id);
CREATE INDEX idx_product_status ON public.product USING btree (status);
CREATE INDEX idx_product_on_sale_recommended_id ON public.product USING btree (recommended DESC, id DESC) INCLUDE (title, created_at) WHERE ((status)::text = 'ON_SALE'::text);

CREATE TABLE public.product_sku (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    product_id bigint NOT NULL,
    spec_label character varying(64) NOT NULL,
    spec jsonb NOT NULL,
    price_cents bigint NOT NULL,
    stock integer DEFAULT 0 NOT NULL,
    status character varying(16) DEFAULT 'ENABLED'::character varying NOT NULL,
    version bigint DEFAULT 0 NOT NULL,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT uk_product_sku_product_spec UNIQUE (product_id, spec_label)
);
COMMENT ON TABLE public.product_sku IS '商品 SKU 表，保存规格、价格与内部库存';
COMMENT ON COLUMN public.product_sku.id IS 'SKU 主键';
COMMENT ON COLUMN public.product_sku.product_id IS '所属商品 SPU 主键';
COMMENT ON COLUMN public.product_sku.spec_label IS '规格摘要，同一商品内唯一';
COMMENT ON COLUMN public.product_sku.spec IS '规格键值对象，JSONB 格式';
COMMENT ON COLUMN public.product_sku.price_cents IS '单价，单位：分';
COMMENT ON COLUMN public.product_sku.stock IS '内部库存数量，不直接对外返回';
COMMENT ON COLUMN public.product_sku.status IS 'SKU 状态：ENABLED 启用，DISABLED 停用';
COMMENT ON COLUMN public.product_sku.version IS '乐观锁版本号';
COMMENT ON COLUMN public.product_sku.created_at IS '创建时间';
COMMENT ON COLUMN public.product_sku.updated_at IS '最后更新时间';

CREATE INDEX idx_product_sku_product_status ON public.product_sku USING btree (product_id, status);

-- ---------------------------------------------------------------------
-- 三、购物车
-- ---------------------------------------------------------------------

CREATE TABLE public.cart_item (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id bigint NOT NULL,
    sku_id bigint NOT NULL,
    quantity integer DEFAULT 1 NOT NULL,
    version bigint DEFAULT 0 NOT NULL,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT uk_cart_item_user_sku UNIQUE (user_id, sku_id)
);
COMMENT ON TABLE public.cart_item IS '用户购物车条目表；每个用户和 SKU 至多一条可合并条目';
COMMENT ON COLUMN public.cart_item.id IS '购物车条目主键，数据库自增';
COMMENT ON COLUMN public.cart_item.user_id IS '所属用户 ID';
COMMENT ON COLUMN public.cart_item.sku_id IS '商品 SKU ID';
COMMENT ON COLUMN public.cart_item.quantity IS '购买数量，正整数';
COMMENT ON COLUMN public.cart_item.version IS '乐观锁版本号';
COMMENT ON COLUMN public.cart_item.created_at IS '创建时间';
COMMENT ON COLUMN public.cart_item.updated_at IS '最后更新时间';

CREATE INDEX idx_cart_item_user ON public.cart_item USING btree (user_id);

-- ---------------------------------------------------------------------
-- 四、订单（主表 + 明细快照）
-- ---------------------------------------------------------------------

CREATE TABLE public.orders (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id bigint NOT NULL,
    order_no character varying(32) NOT NULL,
    status character varying(16) DEFAULT 'PENDING_PAYMENT'::character varying NOT NULL,
    total_price_cents bigint NOT NULL,
    contact_name character varying(32) NOT NULL,
    contact_email character varying(128) NOT NULL,
    remark character varying(255),
    client_request_id character varying(64),
    paid_at timestamp with time zone,
    version bigint DEFAULT 0 NOT NULL,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT uk_orders_order_no UNIQUE (order_no),
    CONSTRAINT uk_orders_user_request UNIQUE (user_id, client_request_id)
);
COMMENT ON TABLE public.orders IS '用户订单主表；记录下单快照汇总、支付状态和幂等请求信息';
COMMENT ON COLUMN public.orders.id IS '订单主键，数据库自增';
COMMENT ON COLUMN public.orders.user_id IS '所属用户 ID，仅本人可查询和操作';
COMMENT ON COLUMN public.orders.order_no IS '对外展示的订单号，必须全局唯一';
COMMENT ON COLUMN public.orders.status IS '订单状态：PENDING_PAYMENT 待支付、PAID 已支付、SHIPPED 已发货、COMPLETED 已完成、CANCELLED 已取消';
COMMENT ON COLUMN public.orders.total_price_cents IS '订单快照总价，单位：分';
COMMENT ON COLUMN public.orders.contact_name IS '收货/联系人姓名';
COMMENT ON COLUMN public.orders.contact_email IS '收货/联系人邮箱';
COMMENT ON COLUMN public.orders.remark IS '用户下单备注，可为空';
COMMENT ON COLUMN public.orders.client_request_id IS '客户端幂等键；同一用户和幂等键只创建一笔订单，可为空';
COMMENT ON COLUMN public.orders.paid_at IS '支付成功时间；未支付或支付失败时为空';
COMMENT ON COLUMN public.orders.version IS '订单乐观锁版本号';
COMMENT ON COLUMN public.orders.created_at IS '订单创建时间';
COMMENT ON COLUMN public.orders.updated_at IS '订单最后更新时间';

CREATE INDEX idx_orders_created ON public.orders USING btree (created_at DESC);
CREATE INDEX idx_orders_user_created ON public.orders USING btree (user_id, created_at DESC);

CREATE TABLE public.order_item (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    order_id bigint NOT NULL,
    sku_id bigint NOT NULL,
    product_id bigint NOT NULL,
    title_snapshot character varying(128) NOT NULL,
    cover_url_snapshot character varying(512) NOT NULL,
    spec_label_snapshot character varying(64) NOT NULL,
    spec_snapshot jsonb NOT NULL,
    price_cents_snapshot bigint NOT NULL,
    quantity integer NOT NULL,
    version bigint DEFAULT 0 NOT NULL,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL
);
COMMENT ON TABLE public.order_item IS '订单明细快照表；保存下单时的商品、规格、价格和数量';
COMMENT ON COLUMN public.order_item.id IS '订单明细主键，数据库自增';
COMMENT ON COLUMN public.order_item.order_id IS '所属订单 ID';
COMMENT ON COLUMN public.order_item.sku_id IS '下单时的商品 SKU ID';
COMMENT ON COLUMN public.order_item.product_id IS '下单时的商品 ID';
COMMENT ON COLUMN public.order_item.title_snapshot IS '下单时的商品标题快照';
COMMENT ON COLUMN public.order_item.cover_url_snapshot IS '下单时的商品封面地址快照';
COMMENT ON COLUMN public.order_item.spec_label_snapshot IS '下单时的规格展示文本快照';
COMMENT ON COLUMN public.order_item.spec_snapshot IS '下单时的规格结构快照，JSONB 格式';
COMMENT ON COLUMN public.order_item.price_cents_snapshot IS '下单时的商品单价快照，单位：分';
COMMENT ON COLUMN public.order_item.quantity IS '下单数量，正整数';
COMMENT ON COLUMN public.order_item.version IS '订单明细乐观锁版本号';
COMMENT ON COLUMN public.order_item.created_at IS '订单明细创建时间';
COMMENT ON COLUMN public.order_item.updated_at IS '订单明细最后更新时间';

CREATE INDEX idx_order_item_order ON public.order_item USING btree (order_id);

-- ---------------------------------------------------------------------
-- 五、社区内容（动态 / 文章 / 评论）
-- ---------------------------------------------------------------------

CREATE TABLE public.post (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id bigint NOT NULL,
    type character varying(16) NOT NULL,
    text character varying(500) NOT NULL,
    images jsonb DEFAULT '[]'::jsonb NOT NULL,
    video_url character varying(512),
    version bigint DEFAULT 0 NOT NULL,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    like_count integer DEFAULT 0 NOT NULL,
    favorite_count integer DEFAULT 0 NOT NULL,
    visibility_status character varying(16) DEFAULT 'VISIBLE'::character varying NOT NULL,
    help_status character varying(16),
    CONSTRAINT ck_post_help_status CHECK (help_status IS NULL OR help_status IN ('OPEN', 'RESOLVED'))
);
COMMENT ON TABLE public.post IS '技术社区动态，保存轻量交流内容及媒体 URL。';
COMMENT ON COLUMN public.post.id IS '动态主键。';
COMMENT ON COLUMN public.post.user_id IS '发布者用户 ID。';
COMMENT ON COLUMN public.post.type IS '动态类型：DEVLOG 日常开发、PROJECT 项目进展、TECH_DEMO 技术展示、HELP 技术求助。';
COMMENT ON COLUMN public.post.text IS '动态正文，最多 500 个字符，按纯文本多行展示。';
COMMENT ON COLUMN public.post.images IS '图片 URL 数组，最多 9 个；与 video_url 二选一。';
COMMENT ON COLUMN public.post.video_url IS '视频 URL，可空；与 images 二选一。';
COMMENT ON COLUMN public.post.version IS '乐观锁版本号。';
COMMENT ON COLUMN public.post.created_at IS '创建时间。';
COMMENT ON COLUMN public.post.updated_at IS '最后更新时间。';
COMMENT ON COLUMN public.post.like_count IS '动态收到的点赞数，原子维护且不低于 0。';
COMMENT ON COLUMN public.post.favorite_count IS '动态被收藏数，原子维护且不低于 0。';
COMMENT ON COLUMN public.post.visibility_status IS '动态可见状态：VISIBLE 可见、HIDDEN 隐藏；隐藏对所有用户不可见且不改变互动计数。';
COMMENT ON COLUMN public.post.help_status IS '技术求助状态：OPEN 待解决、RESOLVED 已解决；仅 HELP 类型动态允许有值。';

CREATE INDEX idx_post_created_at ON public.post USING btree (created_at DESC);
CREATE INDEX idx_post_user ON public.post USING btree (user_id);

CREATE TABLE public.article (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id bigint NOT NULL,
    category character varying(24) NOT NULL,
    title character varying(64) NOT NULL,
    cover_url character varying(512),
    summary character varying(200),
    content text NOT NULL,
    version bigint DEFAULT 0 NOT NULL,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    like_count integer DEFAULT 0 NOT NULL,
    favorite_count integer DEFAULT 0 NOT NULL,
    visibility_status character varying(16) DEFAULT 'VISIBLE'::character varying NOT NULL
);
COMMENT ON TABLE public.article IS '技术社区文章，保存论坛中的技术沉淀内容。';
COMMENT ON COLUMN public.article.id IS '文章主键。';
COMMENT ON COLUMN public.article.user_id IS '作者用户 ID。';
COMMENT ON COLUMN public.article.category IS '文章分类：硬件、软件、算法、ROS_ROS2、控制与运动、计算机视觉、嵌入式、机械结构、项目展示。';
COMMENT ON COLUMN public.article.title IS '文章标题，最多 64 个字符。';
COMMENT ON COLUMN public.article.cover_url IS '封面图片 URL，可空。';
COMMENT ON COLUMN public.article.summary IS '文章摘要，可空，最多 200 个字符。';
COMMENT ON COLUMN public.article.content IS '文章正文，纯文本多行内容，不保存富文本标记。';
COMMENT ON COLUMN public.article.version IS '乐观锁版本号。';
COMMENT ON COLUMN public.article.created_at IS '创建时间。';
COMMENT ON COLUMN public.article.updated_at IS '最后更新时间。';
COMMENT ON COLUMN public.article.like_count IS '文章收到的点赞数，原子维护且不低于 0。';
COMMENT ON COLUMN public.article.favorite_count IS '文章被收藏数，原子维护且不低于 0。';
COMMENT ON COLUMN public.article.visibility_status IS '文章可见状态：VISIBLE 可见、HIDDEN 隐藏；隐藏对所有用户不可见且不改变互动计数。';

CREATE INDEX idx_article_category_created ON public.article USING btree (category, created_at DESC);
CREATE INDEX idx_article_created_id ON public.article USING btree (created_at DESC, id DESC);

CREATE TABLE public.comment (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    target_type character varying(16) NOT NULL,
    target_id bigint NOT NULL,
    parent_id bigint,
    user_id bigint NOT NULL,
    content character varying(500) NOT NULL,
    version bigint DEFAULT 0 NOT NULL,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    visibility_status character varying(16) DEFAULT 'VISIBLE'::character varying NOT NULL
);
COMMENT ON TABLE public.comment IS '技术社区统一评论，支持动态或文章下的一级回复。';
COMMENT ON COLUMN public.comment.id IS '评论主键。';
COMMENT ON COLUMN public.comment.target_type IS '评论目标类型：POST 动态、ARTICLE 文章。';
COMMENT ON COLUMN public.comment.target_id IS '评论目标 ID。';
COMMENT ON COLUMN public.comment.parent_id IS '一级回复指向的父评论 ID，可空；不允许多级回复。';
COMMENT ON COLUMN public.comment.user_id IS '评论者用户 ID。';
COMMENT ON COLUMN public.comment.content IS '评论正文，最多 500 个字符，按纯文本展示。';
COMMENT ON COLUMN public.comment.version IS '乐观锁版本号。';
COMMENT ON COLUMN public.comment.created_at IS '创建时间。';
COMMENT ON COLUMN public.comment.updated_at IS '最后更新时间。';
COMMENT ON COLUMN public.comment.visibility_status IS '评论可见状态：VISIBLE 可见、HIDDEN 隐藏；隐藏父评论时其直接回复对用户不可见。';

CREATE INDEX idx_comment_target ON public.comment USING btree (target_type, target_id, id);
CREATE INDEX idx_comment_user ON public.comment USING btree (user_id);
CREATE INDEX idx_comment_created_id ON public.comment USING btree (created_at DESC, id DESC);
CREATE INDEX idx_comment_hidden_id ON public.comment USING btree (id) WHERE ((visibility_status)::text = 'HIDDEN'::text);
CREATE INDEX idx_comment_visible_target_created ON public.comment USING btree (target_type, target_id, created_at, id) INCLUDE (parent_id) WHERE ((visibility_status)::text = 'VISIBLE'::text);

-- ---------------------------------------------------------------------
-- 六、互动（点赞 / 收藏）
-- ---------------------------------------------------------------------

CREATE TABLE public.content_like (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id bigint NOT NULL,
    target_type character varying(16) NOT NULL,
    target_id bigint NOT NULL,
    version bigint DEFAULT 0 NOT NULL,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT uk_content_like_user_target UNIQUE (user_id, target_type, target_id)
);
COMMENT ON TABLE public.content_like IS '动态与文章点赞关系；物理删除内容时由应用事务级联清理。';
COMMENT ON COLUMN public.content_like.id IS '点赞关系主键。';
COMMENT ON COLUMN public.content_like.user_id IS '点赞用户 ID。';
COMMENT ON COLUMN public.content_like.target_type IS '点赞目标类型：POST 动态、ARTICLE 文章。';
COMMENT ON COLUMN public.content_like.target_id IS '点赞目标 ID。';
COMMENT ON COLUMN public.content_like.version IS '乐观锁版本号。';
COMMENT ON COLUMN public.content_like.created_at IS '点赞关系创建时间。';
COMMENT ON COLUMN public.content_like.updated_at IS '点赞关系更新时间。';

CREATE INDEX idx_content_like_target ON public.content_like USING btree (target_type, target_id);
CREATE INDEX idx_content_like_user ON public.content_like USING btree (user_id);

CREATE TABLE public.favorite (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id bigint NOT NULL,
    target_type character varying(16) NOT NULL,
    target_id bigint NOT NULL,
    version bigint DEFAULT 0 NOT NULL,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT uk_favorite_user_target UNIQUE (user_id, target_type, target_id)
);
COMMENT ON TABLE public.favorite IS '商品、动态与文章收藏关系；物理删除内容时由应用事务级联清理。';
COMMENT ON COLUMN public.favorite.id IS '收藏关系主键。';
COMMENT ON COLUMN public.favorite.user_id IS '收藏用户 ID。';
COMMENT ON COLUMN public.favorite.target_type IS '收藏目标类型：POST 动态、ARTICLE 文章、PRODUCT 商品。';
COMMENT ON COLUMN public.favorite.target_id IS '收藏目标 ID。';
COMMENT ON COLUMN public.favorite.version IS '乐观锁版本号。';
COMMENT ON COLUMN public.favorite.created_at IS '收藏关系创建时间。';
COMMENT ON COLUMN public.favorite.updated_at IS '收藏关系更新时间。';

CREATE INDEX idx_favorite_target ON public.favorite USING btree (target_type, target_id);
CREATE INDEX idx_favorite_user ON public.favorite USING btree (user_id);

-- ---------------------------------------------------------------------
-- 七、购买意向
-- ---------------------------------------------------------------------

CREATE TABLE public.purchase_intent (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id bigint NOT NULL,
    product_id bigint NOT NULL,
    sku_id bigint,
    type character varying(16) NOT NULL,
    message character varying(500) NOT NULL,
    contact character varying(128),
    status character varying(16) DEFAULT 'PENDING'::character varying NOT NULL,
    version bigint DEFAULT 0 NOT NULL,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT ck_purchase_intent_status CHECK (status IN ('PENDING', 'CONTACTED', 'CLOSED', 'CANCELED')),
    CONSTRAINT ck_purchase_intent_type CHECK (type IN ('CONSULT', 'PURCHASE'))
);
COMMENT ON TABLE public.purchase_intent IS '用户对商品提交的咨询或采购意向，独立于订单且保留撤回记录。';
COMMENT ON COLUMN public.purchase_intent.id IS '购买意愿主键。';
COMMENT ON COLUMN public.purchase_intent.user_id IS '提交意愿的用户 ID。';
COMMENT ON COLUMN public.purchase_intent.product_id IS '意向商品 ID；列表展示通过商品关联读取标题，不做上架状态过滤。';
COMMENT ON COLUMN public.purchase_intent.sku_id IS '可选的商品规格 ID；不保存价格或库存快照。';
COMMENT ON COLUMN public.purchase_intent.type IS '意向类型：CONSULT 咨询、PURCHASE 采购。';
COMMENT ON COLUMN public.purchase_intent.message IS '意向说明，必填，最多 500 个字符。';
COMMENT ON COLUMN public.purchase_intent.contact IS '提交时可选的联系方式；为空时后台使用用户昵称和邮箱联系。';
COMMENT ON COLUMN public.purchase_intent.status IS '处理状态：PENDING 待处理、CONTACTED 已联系、CLOSED 已关闭、CANCELED 用户已撤回。';
COMMENT ON COLUMN public.purchase_intent.version IS '乐观锁版本号。';
COMMENT ON COLUMN public.purchase_intent.created_at IS '意向提交时间。';
COMMENT ON COLUMN public.purchase_intent.updated_at IS '意向最后状态变更时间。';

CREATE UNIQUE INDEX uk_purchase_intent_pending ON public.purchase_intent USING btree (user_id, product_id, type) WHERE ((status)::text = 'PENDING'::text);
CREATE INDEX idx_purchase_intent_admin_filter ON public.purchase_intent USING btree (status, type, product_id, created_at DESC);
CREATE INDEX idx_purchase_intent_created_id ON public.purchase_intent USING btree (created_at DESC, id DESC);
CREATE INDEX idx_purchase_intent_user_created ON public.purchase_intent USING btree (user_id, created_at DESC);

-- ---------------------------------------------------------------------
-- 八、AI 助手（会话 / 消息正文 / 调用日志）
-- ---------------------------------------------------------------------

CREATE TABLE public.ai_session (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id bigint NOT NULL,
    title character varying(30) NOT NULL,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    context_product_id bigint,
    CONSTRAINT ai_session_user_id_fkey FOREIGN KEY (user_id) REFERENCES public.sys_user(id)
);
COMMENT ON TABLE public.ai_session IS '用户 AI 对话会话，仅本人可见。';
COMMENT ON COLUMN public.ai_session.id IS 'AI 会话主键。';
COMMENT ON COLUMN public.ai_session.user_id IS '会话所属用户 ID，不接受接口传入他人用户 ID。';
COMMENT ON COLUMN public.ai_session.title IS '会话标题，取首条用户消息前 30 个字符。';
COMMENT ON COLUMN public.ai_session.created_at IS '会话创建时间。';
COMMENT ON COLUMN public.ai_session.updated_at IS '最近一次消息成功写入后的更新时间。';
COMMENT ON COLUMN public.ai_session.context_product_id IS '会话级商品上下文，来自商品详情页快捷咨询入口；检索时无条件优先注入该商品。';

CREATE INDEX idx_ai_session_user_updated ON public.ai_session USING btree (user_id, updated_at DESC, id DESC);

CREATE TABLE public.ai_message (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    session_id bigint NOT NULL,
    role character varying(16) NOT NULL,
    content text NOT NULL,
    prompt_tokens integer DEFAULT 0 NOT NULL,
    completion_tokens integer DEFAULT 0 NOT NULL,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    sources jsonb DEFAULT '[]'::jsonb NOT NULL,
    incomplete boolean DEFAULT false NOT NULL,
    CONSTRAINT ck_ai_message_role CHECK (role IN ('USER', 'ASSISTANT')),
    CONSTRAINT ai_message_session_id_fkey FOREIGN KEY (session_id) REFERENCES public.ai_session(id) ON DELETE CASCADE
);
COMMENT ON TABLE public.ai_message IS 'AI 会话正文，仅用户本人可读，管理员查询不得关联此表。';
COMMENT ON COLUMN public.ai_message.id IS 'AI 消息主键。';
COMMENT ON COLUMN public.ai_message.session_id IS '所属 AI 会话 ID。';
COMMENT ON COLUMN public.ai_message.role IS '消息角色：USER 用户消息、ASSISTANT 助手消息。';
COMMENT ON COLUMN public.ai_message.content IS '消息正文；不保存 reasoning_content 思考过程。';
COMMENT ON COLUMN public.ai_message.prompt_tokens IS '该消息关联调用的输入 token 数；用户消息通常为 0。';
COMMENT ON COLUMN public.ai_message.completion_tokens IS '该消息关联调用的输出 token 数；助手消息记录实际用量。';
COMMENT ON COLUMN public.ai_message.created_at IS '消息创建时间。';
COMMENT ON COLUMN public.ai_message.sources IS '助手消息的引用来源，仅保存本次服务端实际注入的商品或文章召回结果。';
COMMENT ON COLUMN public.ai_message.incomplete IS '流式中断或用户停止时落库的部分回答，TRUE 表示回答未完成。';

CREATE INDEX idx_ai_message_session_created ON public.ai_message USING btree (session_id, created_at, id);

CREATE TABLE public.ai_call_log (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id bigint NOT NULL,
    session_id bigint,
    provider character varying(32) NOT NULL,
    model character varying(64) NOT NULL,
    status character varying(16) NOT NULL,
    error_code character varying(64),
    prompt_tokens integer DEFAULT 0 NOT NULL,
    completion_tokens integer DEFAULT 0 NOT NULL,
    reasoning_tokens integer DEFAULT 0 NOT NULL,
    latency_ms bigint DEFAULT 0 NOT NULL,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT ck_ai_call_log_status CHECK (status IN ('SUCCESS', 'FAILED')),
    CONSTRAINT ai_call_log_user_id_fkey FOREIGN KEY (user_id) REFERENCES public.sys_user(id),
    CONSTRAINT ai_call_log_session_id_fkey FOREIGN KEY (session_id) REFERENCES public.ai_session(id) ON DELETE SET NULL
);
COMMENT ON TABLE public.ai_call_log IS 'AI 调用统计日志，不保存提示词、回答正文或密钥。';
COMMENT ON COLUMN public.ai_call_log.id IS 'AI 调用日志主键。';
COMMENT ON COLUMN public.ai_call_log.user_id IS '发起调用的用户 ID。';
COMMENT ON COLUMN public.ai_call_log.session_id IS '关联 AI 会话 ID；会话删除后置空，调用日志留存用于历史统计。';
COMMENT ON COLUMN public.ai_call_log.provider IS '模型服务提供方标识。';
COMMENT ON COLUMN public.ai_call_log.model IS '实际请求模型名称。';
COMMENT ON COLUMN public.ai_call_log.status IS '调用状态：SUCCESS 成功、FAILED 失败。';
COMMENT ON COLUMN public.ai_call_log.error_code IS '失败分类码；成功时为空。';
COMMENT ON COLUMN public.ai_call_log.prompt_tokens IS '模型报告的输入 token 数，取不到时为 0。';
COMMENT ON COLUMN public.ai_call_log.completion_tokens IS '模型报告的输出 token 数，取不到时为 0。';
COMMENT ON COLUMN public.ai_call_log.reasoning_tokens IS '模型报告的推理 token 数，取不到时为 0。';
COMMENT ON COLUMN public.ai_call_log.latency_ms IS '本次模型调用耗时，单位毫秒。';
COMMENT ON COLUMN public.ai_call_log.created_at IS '调用日志创建时间。';

CREATE INDEX idx_ai_call_log_created ON public.ai_call_log USING btree (created_at DESC);
CREATE INDEX idx_ai_call_log_session ON public.ai_call_log USING btree (session_id);
CREATE INDEX idx_ai_call_log_created_status_v25 ON public.ai_call_log USING btree (created_at) INCLUDE (status);
CREATE INDEX idx_ai_call_log_failed_error_v25 ON public.ai_call_log USING btree (error_code) WHERE (((status)::text = 'FAILED'::text) AND (error_code IS NOT NULL));

-- ---------------------------------------------------------------------
-- 九、媒体
-- ---------------------------------------------------------------------

CREATE SEQUENCE public.media_file_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;

CREATE TABLE public.media_file (
    id bigint NOT NULL DEFAULT nextval('public.media_file_id_seq'::regclass),
    owner_id bigint,
    media_type character varying(16) NOT NULL,
    storage_key character varying(255) NOT NULL,
    original_name character varying(255),
    mime_type character varying(64) NOT NULL,
    size_bytes bigint NOT NULL,
    width integer,
    height integer,
    version bigint DEFAULT 0 NOT NULL,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    deleted_at timestamp with time zone,
    CONSTRAINT media_file_pkey PRIMARY KEY (id),
    CONSTRAINT media_file_storage_key_key UNIQUE (storage_key),
    CONSTRAINT media_file_media_type_check CHECK (media_type IN ('IMAGE', 'VIDEO')),
    CONSTRAINT media_file_size_bytes_check CHECK ((size_bytes >= 0)),
    CONSTRAINT media_file_owner_id_fkey FOREIGN KEY (owner_id) REFERENCES public.sys_user(id) ON DELETE SET NULL
);
COMMENT ON TABLE public.media_file IS '媒体文件元数据表，文件内容存放在本地媒体目录';
COMMENT ON COLUMN public.media_file.id IS '媒体文件主键';
COMMENT ON COLUMN public.media_file.owner_id IS '上传者用户 ID，用户删除后保留媒体记录';
COMMENT ON COLUMN public.media_file.media_type IS '媒体类型：IMAGE 图片或 VIDEO 视频';
COMMENT ON COLUMN public.media_file.storage_key IS '服务端生成的相对存储键，不含原始文件名';
COMMENT ON COLUMN public.media_file.original_name IS '上传时的原始文件名，仅用于展示';
COMMENT ON COLUMN public.media_file.mime_type IS '服务端根据文件内容嗅探出的 MIME 类型';
COMMENT ON COLUMN public.media_file.size_bytes IS '媒体文件大小，单位字节';
COMMENT ON COLUMN public.media_file.width IS '图片宽度，单位像素，视频可空';
COMMENT ON COLUMN public.media_file.height IS '图片高度，单位像素，视频可空';
COMMENT ON COLUMN public.media_file.version IS '乐观锁版本号';
COMMENT ON COLUMN public.media_file.created_at IS '上传时间';
COMMENT ON COLUMN public.media_file.updated_at IS '最后更新时间';
COMMENT ON COLUMN public.media_file.deleted_at IS '软删除时间，非空时媒体不可读取';

ALTER SEQUENCE public.media_file_id_seq OWNED BY public.media_file.id;

CREATE INDEX idx_media_file_created_at ON public.media_file USING btree (created_at);
CREATE INDEX idx_media_file_owner_id ON public.media_file USING btree (owner_id);


-- ---------------------------------------------------------------------
-- V26：约束与索引加固
-- ---------------------------------------------------------------------
-- 商品状态使用 NOT VALID，避免历史异常状态阻塞迁移；新增和更新仍受约束。
ALTER TABLE product ADD CONSTRAINT ck_product_status
    CHECK (status IN ('ON_SALE', 'OFF_SHELF')) NOT VALID;

-- SKU 状态使用 NOT VALID，避免历史异常状态阻塞迁移；新增和更新仍受约束。
ALTER TABLE product_sku ADD CONSTRAINT ck_product_sku_status
    CHECK (status IN ('ENABLED', 'DISABLED')) NOT VALID;

-- 分类状态使用 NOT VALID，避免历史异常状态阻塞迁移；新增和更新仍受约束。
ALTER TABLE product_category ADD CONSTRAINT ck_product_category_status
    CHECK (status IN ('ENABLED', 'DISABLED')) NOT VALID;

-- 订单状态使用 NOT VALID，避免历史异常状态阻塞迁移；新增和更新仍受约束。
ALTER TABLE orders ADD CONSTRAINT ck_orders_status
    CHECK (status IN ('PENDING_PAYMENT', 'PAID', 'CANCELLED', 'SHIPPED', 'COMPLETED')) NOT VALID;

-- 购物车数量使用 NOT VALID，避免历史非正数量阻塞迁移；新增和更新仍受约束。
ALTER TABLE cart_item ADD CONSTRAINT ck_cart_item_quantity
    CHECK (quantity > 0) NOT VALID;

-- 点赞目标类型使用 NOT VALID，避免历史异常类型阻塞迁移；新增和更新仍受约束。
ALTER TABLE content_like ADD CONSTRAINT ck_content_like_target_type
    CHECK (target_type IN ('POST', 'ARTICLE')) NOT VALID;

-- 收藏目标类型使用 NOT VALID，避免历史异常类型阻塞迁移；新增和更新仍受约束。
ALTER TABLE favorite ADD CONSTRAINT ck_favorite_target_type
    CHECK (target_type IN ('POST', 'ARTICLE', 'PRODUCT')) NOT VALID;

-- 状态筛选和用户收藏按时间及主键稳定排序；保留无状态筛选使用的 idx_orders_created。
CREATE INDEX idx_orders_status_created_id ON orders (status, created_at DESC, id DESC);
CREATE INDEX idx_favorite_user_created_id ON favorite (user_id, created_at DESC, id DESC);

-- 动态和媒体以主键打破同一创建时间的并列，先建立替代索引再删除旧索引。
CREATE INDEX idx_post_created_id ON post (created_at DESC, id DESC);
CREATE INDEX idx_media_file_created_id ON media_file (created_at DESC, id DESC);

DROP INDEX idx_post_created_at;
DROP INDEX idx_media_file_created_at;

-- V25 的 created_at 索引已可支持时间范围查询和双向排序，并额外包含 status。
DROP INDEX idx_ai_call_log_created;


-- ---------------------------------------------------------------------
-- V27：媒体引用关系表与历史回填
-- ---------------------------------------------------------------------
CREATE TABLE media_reference (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    media_id BIGINT NOT NULL,
    target_type VARCHAR(16) NOT NULL,
    target_id BIGINT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_media_reference UNIQUE (media_id, target_type, target_id),
    CONSTRAINT ck_media_reference_target_type CHECK (target_type IN ('POST','ARTICLE','USER'))
);
CREATE INDEX idx_media_reference_media ON media_reference(media_id);
CREATE INDEX idx_media_reference_target ON media_reference(target_type, target_id);
COMMENT ON TABLE media_reference IS '媒体与内容及用户头像的引用关系';
COMMENT ON COLUMN media_reference.id IS '引用关系主键';
COMMENT ON COLUMN media_reference.media_id IS '媒体编号，不使用外键';
COMMENT ON COLUMN media_reference.target_type IS '引用目标类型：POST动态、ARTICLE文章、USER用户';
COMMENT ON COLUMN media_reference.target_id IS '引用目标编号';
COMMENT ON COLUMN media_reference.created_at IS '引用关系创建时间';

-- 回填所有媒体（含软删）及隐藏内容，保持原数字边界。
INSERT INTO media_reference (media_id, target_type, target_id)
SELECT m.id, 'POST', p.id FROM media_file m CROSS JOIN post p
WHERE p.images::text ~ ('/api/media/' || m.id || '([^0-9]|$)')
   OR p.video_url = CONCAT('/api/media/', m.id)
UNION ALL
SELECT m.id, 'ARTICLE', a.id FROM media_file m CROSS JOIN article a
WHERE a.cover_url = CONCAT('/api/media/', m.id)
   OR a.content ~ ('/api/media/' || m.id || '([^0-9]|$)')
UNION ALL
SELECT m.id, 'USER', u.id FROM media_file m CROSS JOIN sys_user u
WHERE u.avatar_url = CONCAT('/api/media/', m.id)
ON CONFLICT DO NOTHING;
