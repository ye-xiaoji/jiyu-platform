# 机域数据库表：字段与索引说明（对照 `schema-v25.sql`）

> **版本提示（2026-11-11）**：本页仍是 V25 快照。MVC 重构二期已新增 V26（枚举/数量 CHECK、索引整理）与 V27（`media_reference` 引用关系表及历史回填），尚未并入本页；当前实际结构以 `app/backend/src/main/resources/db/migration/` 中 V1–V27 为准。
>
> 表结构以 [`schema-v25.sql`](schema-v25.sql) 为准（已与实测库 `jiyu_test` 做表/列/约束/索引/序列五类语义比对，完全一致）；本文件补充**每个字段与每个索引的中文解释**。
> 这份解释与飞书知识库「项目配置相关文件」页 `8. 详细字段与表详情解读` 一节逐字同源（该节以嵌入式电子表格呈现），仓库原文为准。
> 类型列中的 `now()` 即 DDL 写法 `CURRENT_TIMESTAMP`；`PK` / `UQ` 分别指主键与唯一约束参与列。
> 统计口径：17 张表 · 184 个字段 · 39 项约束（17 主键 · 10 唯一 · 5 外键 · 7 CHECK）· 62 个索引（含 5 个部分索引、3 个带 INCLUDE）。

## 1. sys_user —— 系统用户表，保存普通用户和管理员账户信息

### 字段

| 字段 | 类型/定义 | 说明 |
| --- | --- | --- |
| `id` | bigint PK 自增 | 用户主键 |
| `username` | varchar(32) UQ | 用户名，大小写不敏感且唯一 |
| `email` | varchar(128) UQ | 邮箱地址，大小写不敏感且唯一 |
| `password_hash` | varchar(255) | 密码哈希，不保存明文密码 |
| `nickname` | varchar(64) | 用户昵称 |
| `role` | varchar(16) 默认 USER | 用户角色：USER 普通用户，ADMIN 管理员 |
| `status` | varchar(16) 默认 UNVERIFIED | 用户状态：UNVERIFIED 未验证，NORMAL 正常，DISABLED 禁用，DELETED 删除 |
| `email_verified` | boolean 默认 false | 邮箱是否已验证 |
| `version` | bigint 默认 0 | 乐观锁版本号 |
| `created_at` | timestamp with time zone 默认 now() | 创建时间 |
| `updated_at` | timestamp with time zone 默认 now() | 最后更新时间 |
| `avatar_url` | varchar(512) 可空 | 用户头像 URL，可空；本轮不提供文件上传。 |
| `bio` | varchar(200) 可空 | 个人简介，最多 200 个字符，可空。 |
| `must_change_password` | boolean 默认 false | 是否必须首次登录修改密码；管理员初始账号为 TRUE，改密成功后为 FALSE |
| `tech_direction` | varchar(32) 可空 | 用户技术方向，复用文章分类领域词表，可空，最多 32 个字符。 |

### 索引与约束

| 索引/约束 | 类型/定义 | 支撑的查询 |
| --- | --- | --- |
| `uk_sys_user_username_lower` | 唯一索引 (lower(username)) | 表达式唯一索引。让用户名大小写不敏感地唯一——Alice 与 alice 视为同一人，注册与登录校验都只认这一条。 |
| `uk_sys_user_email_lower` | 唯一索引 (lower(email)) | 同上，邮箱大小写不敏感唯一；邮箱登录与找回密码依赖它做唯一命中。 |
| `idx_sys_user_role_status` | (role, status) | 管理端按「角色 + 状态」组合筛选用户（如列出全部被禁用的普通用户）。 |
| `idx_sys_user_created_id_v25` | (created_at DESC, id DESC) | 用户列表按注册时间倒序分页；第二列 id 作稳定次序键，避免同一秒注册的用户在翻页时重复或漏项。 |
| `idx_sys_user_status_created_id_v25` | (status, created_at DESC, id DESC) | 先按状态过滤、再按时间倒序分页（如待验证用户列表），同样用 id 保证分页稳定。 |

## 2. product_category —— 商品分类表，保存目录展示分类及启用状态

### 字段

| 字段 | 类型/定义 | 说明 |
| --- | --- | --- |
| `id` | bigint PK 自增 | 分类主键 |
| `name` | varchar(32) | 分类名称 |
| `sort` | integer 默认 0 | 展示排序值，数值越小越靠前 |
| `status` | varchar(16) 默认 ENABLED | 分类状态：ENABLED 启用，DISABLED 停用 |
| `version` | bigint 默认 0 | 乐观锁版本号 |
| `created_at` | timestamp with time zone 默认 now() | 创建时间 |
| `updated_at` | timestamp with time zone 默认 now() | 最后更新时间 |

### 索引与约束

| 索引/约束 | 类型/定义 | 支撑的查询 |
| --- | --- | --- |
| （无显式索引） |  | 该表数据量极小，靠主键即可，不需要额外索引。 |

## 3. product —— 商品 SPU 表，保存商品基础信息及销售状态

### 字段

| 字段 | 类型/定义 | 说明 |
| --- | --- | --- |
| `id` | bigint PK 自增 | 商品 SPU 主键 |
| `title` | varchar(64) | 商品标题 |
| `subtitle` | varchar(128) 可空 | 商品副标题 |
| `brand` | varchar(32) 可空 | 品牌名称 |
| `category_id` | bigint | 所属分类主键 |
| `cover_url` | varchar(512) | 商品封面地址 |
| `images` | jsonb 默认 [] | 商品图片 URL 数组，JSONB 格式 |
| `video_url` | varchar(512) 可空 | 商品视频地址 |
| `description` | text 可空 | 商品描述 |
| `params` | jsonb 默认 {} | 商品技术参数，JSONB 键值对象 |
| `scenario` | text 可空 | 商品使用场景 |
| `sales` | integer 默认 0 | 累计销量 |
| `status` | varchar(16) 默认 ON_SALE | 商品状态：ON_SALE 上架，OFF_SHELF 下架 |
| `version` | bigint 默认 0 | 乐观锁版本号 |
| `created_at` | timestamp with time zone 默认 now() | 创建时间 |
| `updated_at` | timestamp with time zone 默认 now() | 最后更新时间 |
| `favorite_count` | integer 默认 0 | 商品被收藏数，原子维护且不低于 0。 |
| `recommended` | boolean 默认 false | 商品推荐标记：TRUE 推荐，FALSE 非推荐；仅影响展示排序，不改变销量和收藏数 |

### 索引与约束

| 索引/约束 | 类型/定义 | 支撑的查询 |
| --- | --- | --- |
| `idx_product_category` | (category_id) | 按分类取商品列表。 |
| `idx_product_status` | (status) | 按上架状态过滤商品。 |
| `idx_product_on_sale_recommended_id` | (recommended DESC, id DESC) INCLUDE (title, created_at) WHERE status = 'ON_SALE' | 部分索引 + INCLUDE。只索引在售商品，首页推荐位按推荐值倒序分页；INCLUDE 把标题与上架时间带进索引，列表查询免回表。 |

## 4. product_sku —— 商品 SKU 表，保存规格、价格与内部库存

### 字段

| 字段 | 类型/定义 | 说明 |
| --- | --- | --- |
| `id` | bigint PK 自增 | SKU 主键 |
| `product_id` | bigint | 所属商品 SPU 主键 |
| `spec_label` | varchar(64) UQ | 规格摘要，同一商品内唯一 |
| `spec` | jsonb | 规格键值对象，JSONB 格式 |
| `price_cents` | bigint | 单价，单位：分 |
| `stock` | integer 默认 0 | 内部库存数量，不直接对外返回 |
| `status` | varchar(16) 默认 ENABLED | SKU 状态：ENABLED 启用，DISABLED 停用 |
| `version` | bigint 默认 0 | 乐观锁版本号 |
| `created_at` | timestamp with time zone 默认 now() | 创建时间 |
| `updated_at` | timestamp with time zone 默认 now() | 最后更新时间 |

### 索引与约束

| 索引/约束 | 类型/定义 | 支撑的查询 |
| --- | --- | --- |
| `uk_product_sku_product_spec` | UNIQUE (product_id, spec_label) | 同一商品下的规格名不可重复（如不能有两个「白色」）。 |
| `idx_product_sku_product_status` | (product_id, status) | 取某商品在当前状态下的规格列表。 |

## 5. cart_item —— 用户购物车条目表；每个用户和 SKU 至多一条可合并条目

### 字段

| 字段 | 类型/定义 | 说明 |
| --- | --- | --- |
| `id` | bigint PK 自增 | 购物车条目主键，数据库自增 |
| `user_id` | bigint | 所属用户 ID |
| `sku_id` | bigint UQ | 商品 SKU ID |
| `quantity` | integer 默认 1 | 购买数量，正整数 |
| `version` | bigint 默认 0 | 乐观锁版本号 |
| `created_at` | timestamp with time zone 默认 now() | 创建时间 |
| `updated_at` | timestamp with time zone 默认 now() | 最后更新时间 |

### 索引与约束

| 索引/约束 | 类型/定义 | 支撑的查询 |
| --- | --- | --- |
| `uk_cart_item_user_sku` | UNIQUE (user_id, sku_id) | 同一用户同一 SKU 只允许一条购物车记录；重复加购走数量累加而不是新增行。 |
| `idx_cart_item_user` | (user_id) | 取某用户的购物车明细。 |

## 6. orders —— 用户订单主表；记录下单快照汇总、支付状态和幂等请求信息

### 字段

| 字段 | 类型/定义 | 说明 |
| --- | --- | --- |
| `id` | bigint PK 自增 | 订单主键，数据库自增 |
| `user_id` | bigint | 所属用户 ID，仅本人可查询和操作 |
| `order_no` | varchar(32) UQ | 对外展示的订单号，必须全局唯一 |
| `status` | varchar(16) 默认 PENDING_PAYMENT | 订单状态：PENDING_PAYMENT 待支付、PAID 已支付、SHIPPED 已发货、COMPLETED 已完成、CANCELLED 已取消 |
| `total_price_cents` | bigint | 订单快照总价，单位：分 |
| `contact_name` | varchar(32) | 收货/联系人姓名 |
| `contact_email` | varchar(128) | 收货/联系人邮箱 |
| `remark` | varchar(255) 可空 | 用户下单备注，可为空 |
| `client_request_id` | varchar(64) UQ 可空 | 客户端幂等键；同一用户和幂等键只创建一笔订单，可为空 |
| `paid_at` | timestamp with time zone 可空 | 支付成功时间；未支付或支付失败时为空 |
| `version` | bigint 默认 0 | 订单乐观锁版本号 |
| `created_at` | timestamp with time zone 默认 now() | 订单创建时间 |
| `updated_at` | timestamp with time zone 默认 now() | 订单最后更新时间 |

### 索引与约束

| 索引/约束 | 类型/定义 | 支撑的查询 |
| --- | --- | --- |
| `uk_orders_order_no` | UNIQUE (order_no) | 订单号全局唯一——这是对外暴露的业务号，必须唯一且可直接用于查单。 |
| `uk_orders_user_request` | UNIQUE (user_id, client_request_id) | 下单幂等键。同一用户携带同一客户端请求号只会落一单，网络重试或重复点击不会生成第二笔订单。 |
| `idx_orders_created` | (created_at DESC) | 管理端按时间倒序查看全量订单。 |
| `idx_orders_user_created` | (user_id, created_at DESC) | 「我的订单」按时间倒序分页。 |

## 7. order_item —— 订单明细快照表；保存下单时的商品、规格、价格和数量

### 字段

| 字段 | 类型/定义 | 说明 |
| --- | --- | --- |
| `id` | bigint PK 自增 | 订单明细主键，数据库自增 |
| `order_id` | bigint | 所属订单 ID |
| `sku_id` | bigint | 下单时的商品 SKU ID |
| `product_id` | bigint | 下单时的商品 ID |
| `title_snapshot` | varchar(128) | 下单时的商品标题快照 |
| `cover_url_snapshot` | varchar(512) | 下单时的商品封面地址快照 |
| `spec_label_snapshot` | varchar(64) | 下单时的规格展示文本快照 |
| `spec_snapshot` | jsonb | 下单时的规格结构快照，JSONB 格式 |
| `price_cents_snapshot` | bigint | 下单时的商品单价快照，单位：分 |
| `quantity` | integer | 下单数量，正整数 |
| `version` | bigint 默认 0 | 订单明细乐观锁版本号 |
| `created_at` | timestamp with time zone 默认 now() | 订单明细创建时间 |
| `updated_at` | timestamp with time zone 默认 now() | 订单明细最后更新时间 |

### 索引与约束

| 索引/约束 | 类型/定义 | 支撑的查询 |
| --- | --- | --- |
| `idx_order_item_order` | (order_id) | 按订单读取明细行（下单快照）。 |

## 8. post —— 技术社区动态，保存轻量交流内容及媒体 URL

### 字段

| 字段 | 类型/定义 | 说明 |
| --- | --- | --- |
| `id` | bigint PK 自增 | 动态主键。 |
| `user_id` | bigint | 发布者用户 ID。 |
| `type` | varchar(16) | 动态类型：DEVLOG 日常开发、PROJECT 项目进展、TECH_DEMO 技术展示、HELP 技术求助。 |
| `text` | varchar(500) | 动态正文，最多 500 个字符，按纯文本多行展示。 |
| `images` | jsonb 默认 [] | 图片 URL 数组，最多 9 个；与 video_url 二选一。 |
| `video_url` | varchar(512) 可空 | 视频 URL，可空；与 images 二选一。 |
| `version` | bigint 默认 0 | 乐观锁版本号。 |
| `created_at` | timestamp with time zone 默认 now() | 创建时间。 |
| `updated_at` | timestamp with time zone 默认 now() | 最后更新时间。 |
| `like_count` | integer 默认 0 | 动态收到的点赞数，原子维护且不低于 0。 |
| `favorite_count` | integer 默认 0 | 动态被收藏数，原子维护且不低于 0。 |
| `visibility_status` | varchar(16) 默认 VISIBLE | 动态可见状态：VISIBLE 可见、HIDDEN 隐藏；隐藏对所有用户不可见且不改变互动计数。 |
| `help_status` | varchar(16) 可空 | 技术求助状态：OPEN 待解决、RESOLVED 已解决；仅 HELP 类型动态允许有值。 |

### 索引与约束

| 索引/约束 | 类型/定义 | 支撑的查询 |
| --- | --- | --- |
| `ck_post_help_status` | CHECK (help_status IS NULL OR help_status IN ('OPEN', 'RESOLVED')) | 求助状态只允许这两个值；非求助类动态置空。 |
| `idx_post_created_at` | (created_at DESC) | 动态广场按发布时间倒序。 |
| `idx_post_user` | (user_id) | 某用户发布的动态列表。 |

## 9. article —— 技术社区文章，保存论坛中的技术沉淀内容

### 字段

| 字段 | 类型/定义 | 说明 |
| --- | --- | --- |
| `id` | bigint PK 自增 | 文章主键。 |
| `user_id` | bigint | 作者用户 ID。 |
| `category` | varchar(24) | 文章分类：硬件、软件、算法、ROS_ROS2、控制与运动、计算机视觉、嵌入式、机械结构、项目展示。 |
| `title` | varchar(64) | 文章标题，最多 64 个字符。 |
| `cover_url` | varchar(512) 可空 | 封面图片 URL，可空。 |
| `summary` | varchar(200) 可空 | 文章摘要，可空，最多 200 个字符。 |
| `content` | text | 文章正文，纯文本多行内容，不保存富文本标记。 |
| `version` | bigint 默认 0 | 乐观锁版本号。 |
| `created_at` | timestamp with time zone 默认 now() | 创建时间。 |
| `updated_at` | timestamp with time zone 默认 now() | 最后更新时间。 |
| `like_count` | integer 默认 0 | 文章收到的点赞数，原子维护且不低于 0。 |
| `favorite_count` | integer 默认 0 | 文章被收藏数，原子维护且不低于 0。 |
| `visibility_status` | varchar(16) 默认 VISIBLE | 文章可见状态：VISIBLE 可见、HIDDEN 隐藏；隐藏对所有用户不可见且不改变互动计数。 |

### 索引与约束

| 索引/约束 | 类型/定义 | 支撑的查询 |
| --- | --- | --- |
| `idx_article_category_created` | (category, created_at DESC) | 分类文章列表按时间倒序。 |
| `idx_article_created_id` | (created_at DESC, id DESC) | 全部文章按时间倒序分页；id 列保证同秒发布的文章分页稳定。 |

## 10. comment —— 技术社区统一评论，支持动态或文章下的一级回复

### 字段

| 字段 | 类型/定义 | 说明 |
| --- | --- | --- |
| `id` | bigint PK 自增 | 评论主键。 |
| `target_type` | varchar(16) | 评论目标类型：POST 动态、ARTICLE 文章。 |
| `target_id` | bigint | 评论目标 ID。 |
| `parent_id` | bigint 可空 | 一级回复指向的父评论 ID，可空；不允许多级回复。 |
| `user_id` | bigint | 评论者用户 ID。 |
| `content` | varchar(500) | 评论正文，最多 500 个字符，按纯文本展示。 |
| `version` | bigint 默认 0 | 乐观锁版本号。 |
| `created_at` | timestamp with time zone 默认 now() | 创建时间。 |
| `updated_at` | timestamp with time zone 默认 now() | 最后更新时间。 |
| `visibility_status` | varchar(16) 默认 VISIBLE | 评论可见状态：VISIBLE 可见、HIDDEN 隐藏；隐藏父评论时其直接回复对用户不可见。 |

### 索引与约束

| 索引/约束 | 类型/定义 | 支撑的查询 |
| --- | --- | --- |
| `idx_comment_target` | (target_type, target_id, id) | 取某个对象（动态/文章/商品）下的评论，支撑评论计数与按序读取。 |
| `idx_comment_user` | (user_id) | 某用户发出的评论列表。 |
| `idx_comment_created_id` | (created_at DESC, id DESC) | 管理端评论列表按时间倒序分页；id 列作稳定次序键。 |
| `idx_comment_hidden_id` | (id) WHERE visibility_status = 'HIDDEN' | 部分索引。只索引「被隐藏」的评论——数量很少，管理端查看被隐藏内容时不必扫描全表。 |
| `idx_comment_visible_target_created` | (target_type, target_id, created_at, id) INCLUDE (parent_id) WHERE visibility_status = 'VISIBLE' | 部分索引 + INCLUDE。前台只读「可见」评论，按目标 + 时间序分页；parent_id 随索引带出，渲染楼中楼无回表。 |

## 11. content_like —— 动态与文章点赞关系；物理删除内容时由应用事务级联清理

### 字段

| 字段 | 类型/定义 | 说明 |
| --- | --- | --- |
| `id` | bigint PK 自增 | 点赞关系主键。 |
| `user_id` | bigint | 点赞用户 ID。 |
| `target_type` | varchar(16) UQ | 点赞目标类型：POST 动态、ARTICLE 文章。 |
| `target_id` | bigint UQ | 点赞目标 ID。 |
| `version` | bigint 默认 0 | 乐观锁版本号。 |
| `created_at` | timestamp with time zone 默认 now() | 点赞关系创建时间。 |
| `updated_at` | timestamp with time zone 默认 now() | 点赞关系更新时间。 |

### 索引与约束

| 索引/约束 | 类型/定义 | 支撑的查询 |
| --- | --- | --- |
| `uk_content_like_user_target` | UNIQUE (user_id, target_type, target_id) | 防重复点赞的数据库兜底：并发点赞下由唯一约束保证一人一赞，业务层捕获冲突即视为已赞。 |
| `idx_content_like_target` | (target_type, target_id) | 某对象的点赞数与被点赞人列表。 |
| `idx_content_like_user` | (user_id) | 某用户点赞过的内容（用于「我赞过」与取消点赞）。 |

## 12. favorite —— 商品、动态与文章收藏关系；物理删除内容时由应用事务级联清理

### 字段

| 字段 | 类型/定义 | 说明 |
| --- | --- | --- |
| `id` | bigint PK 自增 | 收藏关系主键。 |
| `user_id` | bigint | 收藏用户 ID。 |
| `target_type` | varchar(16) UQ | 收藏目标类型：POST 动态、ARTICLE 文章、PRODUCT 商品。 |
| `target_id` | bigint UQ | 收藏目标 ID。 |
| `version` | bigint 默认 0 | 乐观锁版本号。 |
| `created_at` | timestamp with time zone 默认 now() | 收藏关系创建时间。 |
| `updated_at` | timestamp with time zone 默认 now() | 收藏关系更新时间。 |

### 索引与约束

| 索引/约束 | 类型/定义 | 支撑的查询 |
| --- | --- | --- |
| `uk_favorite_user_target` | UNIQUE (user_id, target_type, target_id) | 防重复收藏，与点赞同款唯一约束设计；PRODUCT 收藏同样走这条约束。 |
| `idx_favorite_target` | (target_type, target_id) | 某对象被收藏的次数。 |
| `idx_favorite_user` | (user_id) | 某用户的收藏列表。 |

## 13. purchase_intent —— 用户对商品提交的咨询或采购意向，独立于订单且保留撤回记录

### 字段

| 字段 | 类型/定义 | 说明 |
| --- | --- | --- |
| `id` | bigint PK 自增 | 购买意愿主键。 |
| `user_id` | bigint | 提交意愿的用户 ID。 |
| `product_id` | bigint UQ | 意向商品 ID；列表展示通过商品关联读取标题，不做上架状态过滤。 |
| `sku_id` | bigint 可空 | 可选的商品规格 ID；不保存价格或库存快照。 |
| `type` | varchar(16) UQ | 意向类型：CONSULT 咨询、PURCHASE 采购。 |
| `message` | varchar(500) | 意向说明，必填，最多 500 个字符。 |
| `contact` | varchar(128) 可空 | 提交时可选的联系方式；为空时后台使用用户昵称和邮箱联系。 |
| `status` | varchar(16) 默认 PENDING | 处理状态：PENDING 待处理、CONTACTED 已联系、CLOSED 已关闭、CANCELED 用户已撤回。 |
| `version` | bigint 默认 0 | 乐观锁版本号。 |
| `created_at` | timestamp with time zone 默认 now() | 意向提交时间。 |
| `updated_at` | timestamp with time zone 默认 now() | 意向最后状态变更时间。 |

### 索引与约束

| 索引/约束 | 类型/定义 | 支撑的查询 |
| --- | --- | --- |
| `ck_purchase_intent_status` | CHECK (status IN ('PENDING', 'CONTACTED', 'CLOSED', 'CANCELED')) | 意向状态机只允许这四个值。 |
| `ck_purchase_intent_type` | CHECK (type IN ('CONSULT', 'PURCHASE')) | 意向类型只允许「咨询」「采购」两类。 |
| `uk_purchase_intent_pending` | UNIQUE (user_id, product_id, type) WHERE status = 'PENDING' | 部分唯一索引。只在「待处理」状态下唯一：同一用户对同一商品的同类意向同时只能有一条未处理线索；关闭后可再次提交。 |
| `idx_purchase_intent_admin_filter` | (status, type, product_id, created_at DESC) | 管理端按状态/类型/商品组合筛选并按时间倒序，一条索引覆盖后台常用的多条件查询。 |
| `idx_purchase_intent_created_id` | (created_at DESC, id DESC) | 意向列表按时间倒序分页，id 保证稳定次序。 |
| `idx_purchase_intent_user_created` | (user_id, created_at DESC) | 某用户提交的意向列表。 |

## 14. ai_session —— 用户 AI 对话会话，仅本人可见

### 字段

| 字段 | 类型/定义 | 说明 |
| --- | --- | --- |
| `id` | bigint PK 自增 | AI 会话主键。 |
| `user_id` | bigint | 会话所属用户 ID，不接受接口传入他人用户 ID。 |
| `title` | varchar(30) | 会话标题，取首条用户消息前 30 个字符。 |
| `created_at` | timestamp with time zone 默认 now() | 会话创建时间。 |
| `updated_at` | timestamp with time zone 默认 now() | 最近一次消息成功写入后的更新时间。 |
| `context_product_id` | bigint 可空 | 会话级商品上下文，来自商品详情页快捷咨询入口；检索时无条件优先注入该商品。 |

### 索引与约束

| 索引/约束 | 类型/定义 | 支撑的查询 |
| --- | --- | --- |
| `ai_session_user_id_fkey` | FOREIGN KEY (user_id) → sys_user(id) | 会话归属用户（数据库强制外键，全库少数真实外键之一）。 |
| `idx_ai_session_user_updated` | (user_id, updated_at DESC, id DESC) | 某用户的会话列表按「最近活跃」倒序——这是 AI 会话侧栏的默认排序。 |

## 15. ai_message —— AI 会话正文，仅用户本人可读，管理员查询不得关联此表

### 字段

| 字段 | 类型/定义 | 说明 |
| --- | --- | --- |
| `id` | bigint PK 自增 | AI 消息主键。 |
| `session_id` | bigint | 所属 AI 会话 ID。 |
| `role` | varchar(16) | 消息角色：USER 用户消息、ASSISTANT 助手消息。 |
| `content` | text | 消息正文；不保存 reasoning_content 思考过程。 |
| `prompt_tokens` | integer 默认 0 | 该消息关联调用的输入 token 数；用户消息通常为 0。 |
| `completion_tokens` | integer 默认 0 | 该消息关联调用的输出 token 数；助手消息记录实际用量。 |
| `created_at` | timestamp with time zone 默认 now() | 消息创建时间。 |
| `sources` | jsonb 默认 [] | 助手消息的引用来源，仅保存本次服务端实际注入的商品或文章召回结果。 |
| `incomplete` | boolean 默认 false | 流式中断或用户停止时落库的部分回答，TRUE 表示回答未完成。 |

### 索引与约束

| 索引/约束 | 类型/定义 | 支撑的查询 |
| --- | --- | --- |
| `ck_ai_message_role` | CHECK (role IN ('USER', 'ASSISTANT')) | 消息角色只有用户与助手两种。 |
| `ai_message_session_id_fkey` | FOREIGN KEY (session_id) → ai_session(id) ON DELETE CASCADE | 会话删除时级联删除其消息——AI 正文不留残影。 |
| `idx_ai_message_session_created` | (session_id, created_at, id) | 按会话正序取消息（聊天记录从旧到新），支撑向上滚动加载历史。 |

## 16. ai_call_log —— AI 调用统计日志，不保存提示词、回答正文或密钥

### 字段

| 字段 | 类型/定义 | 说明 |
| --- | --- | --- |
| `id` | bigint PK 自增 | AI 调用日志主键。 |
| `user_id` | bigint | 发起调用的用户 ID。 |
| `session_id` | bigint 可空 | 关联 AI 会话 ID；会话删除后置空，调用日志留存用于历史统计。 |
| `provider` | varchar(32) | 模型服务提供方标识。 |
| `model` | varchar(64) | 实际请求模型名称。 |
| `status` | varchar(16) | 调用状态：SUCCESS 成功、FAILED 失败。 |
| `error_code` | varchar(64) 可空 | 失败分类码；成功时为空。 |
| `prompt_tokens` | integer 默认 0 | 模型报告的输入 token 数，取不到时为 0。 |
| `completion_tokens` | integer 默认 0 | 模型报告的输出 token 数，取不到时为 0。 |
| `reasoning_tokens` | integer 默认 0 | 模型报告的推理 token 数，取不到时为 0。 |
| `latency_ms` | bigint 默认 0 | 本次模型调用耗时，单位毫秒。 |
| `created_at` | timestamp with time zone 默认 now() | 调用日志创建时间。 |

### 索引与约束

| 索引/约束 | 类型/定义 | 支撑的查询 |
| --- | --- | --- |
| `ck_ai_call_log_status` | CHECK (status IN ('SUCCESS', 'FAILED')) | 调用结果只有成功与失败两种。 |
| `ai_call_log_user_id_fkey` | FOREIGN KEY (user_id) → sys_user(id) | 调用日志归属用户。 |
| `ai_call_log_session_id_fkey` | FOREIGN KEY (session_id) → ai_session(id) ON DELETE SET NULL | 会话删除后日志保留、仅置空来源——留痕是为了历史统计完整，不随会话消失。 |
| `idx_ai_call_log_created` | (created_at DESC) | 调用趋势按时间倒序。 |
| `idx_ai_call_log_session` | (session_id) | 按会话查该会话的调用记录。 |
| `idx_ai_call_log_created_status_v25` | (created_at) INCLUDE (status) | 近 6 天成功率趋势；INCLUDE 把状态带进索引，统计免回表。 |
| `idx_ai_call_log_failed_error_v25` | (error_code) WHERE status = 'FAILED' AND error_code IS NOT NULL | 部分索引。只索引「失败且有错误码」的行——行数远小于全表，错误分布统计因此很快。 |

## 17. media_file —— 媒体文件元数据表，文件内容存放在本地媒体目录

### 字段

| 字段 | 类型/定义 | 说明 |
| --- | --- | --- |
| `id` | bigint PK 序列自增 | 媒体文件主键 |
| `owner_id` | bigint 可空 | 上传者用户 ID，用户删除后保留媒体记录 |
| `media_type` | varchar(16) | 媒体类型：IMAGE 图片或 VIDEO 视频 |
| `storage_key` | varchar(255) UQ | 服务端生成的相对存储键，不含原始文件名 |
| `original_name` | varchar(255) 可空 | 上传时的原始文件名，仅用于展示 |
| `mime_type` | varchar(64) | 服务端根据文件内容嗅探出的 MIME 类型 |
| `size_bytes` | bigint | 媒体文件大小，单位字节 |
| `width` | integer 可空 | 图片宽度，单位像素，视频可空 |
| `height` | integer 可空 | 图片高度，单位像素，视频可空 |
| `version` | bigint 默认 0 | 乐观锁版本号 |
| `created_at` | timestamp with time zone 默认 now() | 上传时间 |
| `updated_at` | timestamp with time zone 默认 now() | 最后更新时间 |
| `deleted_at` | timestamp with time zone 可空 | 软删除时间，非空时媒体不可读取 |

### 索引与约束

| 索引/约束 | 类型/定义 | 支撑的查询 |
| --- | --- | --- |
| `media_file_storage_key_key` | UNIQUE (storage_key) | 存储键唯一，同一文件不会重复入库。 |
| `media_file_media_type_check` | CHECK (media_type IN ('IMAGE', 'VIDEO')) | 媒体类型只允许图片与视频。 |
| `media_file_size_bytes_check` | CHECK (size_bytes >= 0) | 文件大小不允许为负。 |
| `media_file_owner_id_fkey` | FOREIGN KEY (owner_id) → sys_user(id) ON DELETE SET NULL | 上传者删除后媒体留存、归属置空，后续由孤立媒体清理流程接管（不因用户注销而丢文件）。 |
| `idx_media_file_created_at` | (created_at) | 清理任务按时间扫描待处理媒体。 |
| `idx_media_file_owner_id` | (owner_id) | 按上传者查看其媒体。 |
