# 模块优化 C：账号权限、管理端与媒体轮 v1

日期：2026-10-06。路线图 2-8（旧编号 2-7）。基点 dev / `f769f5f6f7c428cecdba44b9e5d6f722f5a6719d`，HEAD == origin/dev。

**本轮状态：DATA_SAFETY_STOP，尚未完成，未验收。** 媒体 GC 正确性实测发现“清理候选读取后、新引用已提交，GC 仍误删该媒体”，已立即回报并停止。该问题是数据安全缺陷，不作为指标放弃内部消化；未擅自修复、未继续性能优化或门禁。

## 一、范围与完整文件清单

本轮只新增下列两文件，没有修改业务代码、Mapper/SQL、迁移、依赖、前端、prototypes 或 packages；2-6/2-7 与 V23/V24 保持 HEAD 内容。未暂存、未提交、未推送。

| 类型 | 完整路径 | 用途 |
| --- | --- | --- |
| 新增 | app/backend/scripts/perf/measure-media-gc.mjs | 固定 jiyu_test 的媒体 GC/批查正确性测量，真实 API 上传/引用、受控并发窗口、finally 复位和夹具物理清理 |
| 新增 | docs/plan/模块优化C账号权限管理端与媒体轮-v1.md | 盘点、基线、鉴权实际矩阵、GC 数据安全停止证据与未执行清单 |

前置例外：首次检查发现 V23 最后一行多一个空格（非本轮写入）。用户明确回复“请仅撤销 V23 末尾新增空格，恢复为 HEAD”；已备份至 `$env:TEMP/jiyu28/V23-before-authorized-space-removal.sql`，断言只有该字节差异后仅删除最后一个空格，恢复干净。V23 没有进入本轮交付改动，未改写历史迁移语义。

推荐阅读：第二节 GC 安全停止 → 第三节盘点 → 第四节 SQL 基线 → 第五节真实 token 全表 → 第六节指标卡进度 → 第七/八节门禁、复现与限制。原始证据位于 `C:/Users/a123/AppData/Local/Temp/jiyu28`（下文 `$artifact`），未新建 review/ADR。

## 二、媒体 GC 数据安全缺陷与停止记录

受影响代码：`app/backend/src/main/java/com/jiyu/media/application/MediaService.java:179` 的 cleanupOrphans 先调用 orphanMedia 得到 Java 候选列表，随后逐项 mediaStorage.delete + softDelete，没有逐项重新校验引用，也没有与内容引用写入共同协调。`orphanMedia:192` 使用批量引用快照；同一事务并不使文件删除或后续 JSON URL 引用自动受保护。

实际证明：

| 时点 | 媒体 7 的状态/动作 |
| --- | --- |
| 候选读取后，清理停在媒体 8 的 softDelete 行锁 | 媒体 7 活跃、物理文件存在、引用数 0 |
| 发布引用媒体 7 的新动态，API 成功返回后 | 新动态 id=5 已提交；媒体 7 引用数 1、元数据活跃、文件仍存在 |
| 释放本轮测试锁，GC 继续 | cleanup 返回 count=2，媒体 8 与媒体 7 都被清理 |
| 最终状态 | 媒体 7 引用数仍为 1；文件不存在，元数据 deleted=true |
| 真实 GET /api/media/7 | HTTP 200 + MEDIA_NOT_FOUND（现有业务失败响应契约）；内容留下不可读取媒体引用 |

实测误删 **1 个已被新内容引用的媒体**。测量脚本退出 2（DATA_SAFETY_STOP），findings 含 GC_DELETED_NEWLY_REFERENCED_MEDIA；不能把 failures=[]（普通夹具断言错误为零）写成 GC 安全通过。JSON 保存全部阶段状态，后端 DEBUG 日志另证明软删顺序 8→7 与最终 selectActiveById 返回 0。

窗口控制仅用 jiyu_test 事务 SELECT FOR UPDATE 暂停本轮媒体 8 元数据更新，不改服务实现；媒体 7 在新引用 API 返回时仍有真实物理文件，排除了“引用已被删文件后才创建”的伪证。新引用先于媒体 7 删除提交，GC 用的是旧候选。不是仅凭代码推测。

发现后立即停止，没有补跑第二次破坏性场景、没有内置修复、没有继续 GC 性能/索引/V25 工作。只释放锁、结束请求、自动复位测试库、删除本轮上传物理夹具、停止自建隔离实例与保存文档。修复需审批者继续裁决；候选方向应协调引用写入与删除，并在物理删除前重新核对引用，单次重查后仍可能有窗口，不能宣称仅加一次 countReferences 就必然安全。

普通正确性夹具与预览：orphanGracePeriod=24h，除近期媒体 6 外，其余正常夹具通过 jiyu_test SQL 调整为两天前；引用创建/内容删除走真实 API。preview 只计达到宽限期的孤立媒体，不等同管理列表 orphan=true 的所有媒体。

| 标签 | 媒体 id | 初始引用数 | 24h 宽限期后 GC 候选 | 普通 cleanup 后物理/元数据 |
| --- | --- | --- | --- | --- |
| referenced | 1 | 1 | 否 | 文件存在 / 活跃 |
| orphan | 2 | 0 | 是 | 文件不存在 / 软删 |
| multi-reference | 3 | 2 | 否 | 文件存在 / 活跃 |
| deleted-content | 4 | 0 | 是 | 文件不存在 / 软删 |
| preview-new-reference | 5 | 0 | 是 | 文件存在 / 活跃 |
| recent-grace | 6 | 0 | 否 | 文件存在 / 活跃 |

初次 preview=3，逐个候选为媒体 2（原孤立）、4（引用内容已删除）、5（预览后新增引用测试）。媒体 1 有 1 条引用，3 有 2 条引用，6 虽无引用但在 24h 宽限期内，均不纳入 GC。preview 后先给媒体 5 添加引用，第二次 preview=2；普通 cleanup 实际=2，只删除 2/4，5 保留。此“预览后、调用清理前”窗口正确；另测“清理已读候选、删除下一项之前”窗口失败，不能用前者掩盖后者。正常夹具文件/活跃元数据一致，竞态造成的是已提交内容引用悬空。

## 三、第 0.1 阶段盘点（逐条证据）

### 3.1 管理端 AI 统计

证据：`app/backend/src/main/java/com/jiyu/ai/application/AdminAiService.java`、`app/backend/src/main/resources/mapper/ai/AiCallLogMapper.xml:26/37/45`、`app/backend/src/main/java/com/jiyu/ai/infrastructure/persistence/AiCallLogMapper.java`。

真实 stats 接口有 4 条 SQL：全量调用日志统计 COUNT、SUCCESS/FAILED FILTER、AVG latency（cast bigint）、三种 token SUM；ai_session COUNT；FAILED 且 error_code 非 NULL 的错误码分组、count DESC/error_code ASC；created_at >= Instant.now()-6 days 的逐日趋势（created_at::date，成功/失败 FILTER，day ASC）。无 JOIN、无子查询连接消息表。简化 ai-call-stats 仅 GROUP BY status + count，不能代表这四条真实 SQL，更不能用其索引命中替代总览/趋势/错误组收益。

既有 ai_call_log 索引：pkey(id)、idx_ai_call_log_created(created_at DESC)、idx_ai_call_log_session(session_id)。没有 status/error_code 复合索引。

### 3.2 管理端用户列表

证据：`app/backend/src/main/java/com/jiyu/admin/application/AdminUserService.java`、`app/backend/src/main/resources/mapper/user/UserMapper.xml:17`、`app/backend/src/main/resources/db/migration/V1__create_user_table.sql`，实际 pg_indexes 输出 index-inventory.txt。

选择 8 个列表字段；可选 status，keyword 先 trim 后 username/email/nickname 三列 OR ILIKE %keyword%。sort 白名单：created_desc（date/id DESC）、created_asc（ASC）、username_asc（LOWER username/id ASC）、email_asc（LOWER email/id ASC）、status（status ASC/date/id DESC）。MyBatis 分页读取及另取总数；转 View 不逐行查关联。既有 pkey、LOWER(username) UNIQUE、LOWER(email) UNIQUE、(role,status) 普通索引。未新增时间/status/表达式索引，没有安装 pg_trgm。

### 3.3 媒体列表全链路

证据：`app/backend/src/main/java/com/jiyu/media/application/MediaService.java:150/208/226`、`app/backend/src/main/java/com/jiyu/media/infrastructure/persistence/MediaFileMapper.java`、media-gc-before.json.listing 及 backend-gc.stdout.log。

selectActive 一次读取全部 deleted_at IS NULL 媒体，created_at DESC；selectReferencesByMediaIds 用同一批媒体 id，CROSS JOIN post/article/sys_user，3 分支 UNION ALL，按 JSON images / video_url / cover_url / article content / avatar URL 匹配；去重 ownerIds 后 selectOwnerUsernames IN 批查。然后 Java 映射 referenceCount/orphan，按 media type/orphan 过滤，created_asc 在内存排序，最后 subList 内存分页，total 也是内存 filtered.size。不是数据库分页；orphan 判定也不是 SQL NOT EXISTS。

实测页大小 1/2/6，total 均为 6，每次读取分别返回 1/2/6 行，DEBUG Preparing 条数均 **3**（活跃媒体、批引用、批 owner）；条数不随返回行数增长，仍无历史 N+1。读的媒体与引用集合仍覆盖全部活跃项，本轮没有声称内存分页已优化、扫描工作量 O(page size) 或复杂 regex/CROSS JOIN 已优化。

| 页大小 | 返回行数 | total | 实际 SQL 条数 |
| --- | --- | --- | --- |
| 1 | 1 | 6 | 3 |
| 2 | 2 | 6 | 3 |
| 6 | 6 | 6 | 3 |

### 3.4 AdminShell 概览

证据：前端只读 `app/frontend/apps/admin/src/components/AdminShell.vue` （提供概览导航），实际 adminGetOverview 调用位于 `app/frontend/apps/admin/src/views/home/AdminHomeView.vue:17`，以及 `app/backend/src/main/java/com/jiyu/admin/application/AdminOverviewService.java`、`app/backend/src/main/resources/mapper/admin/AdminOverviewMapper.xml`。真实 selectOverview 一条 SQL 包含 **33 个标量 COUNT 子查询**，涉及 sys_user/product/product_sku/orders/purchase_intent/post/article/comment/ai_call_log/ai_session。没有逐项 Java 查询，但一条 SQL 内有多次同表扫描，不能用“只有 1 SQL”声明工作量固定；100k 夹具 before 三轮为 391.826/461.996/278.495ms。

## 四、SQL 复测与真实查询 before

沿用裁决：只判断简化 100k 三轮中位数相对 33.147ms 是否双向超 2 倍；低档与单轮離散不剔除、不作停止依据。原 measure-sql-scale.ps1 连续三次运行，每次固定 jiyu_test 并自动复位；没有改脚本。每轮前 CPU 2 秒采样检查非 PowerShell 重负载，日志保留。SQL、构建、真实 SQL 取材严格串行。

| 档位 | 三轮 Execution Time ms | 中位数 ms | 第 2 轮扫描节点/行数 | 判定 |
| --- | --- | --- | --- | --- |
| 1000 | 0.263 / 0.280 / 0.502 | 0.280 | Seq Scan ai_call_log: 1000.000（Loops=1） | 非停止依据 |
| 10000 | 2.442 / 2.028 / 2.603 | 2.442 | Seq Scan ai_call_log: 10000.000（Loops=1） | 非停止依据 |
| 100000 | 27.462 / 21.635 / 19.547 | 21.635 | Seq Scan ai_call_log: 100000.000（Loops=1） | 比例 0.653，无漂移 |

真实 before 受控取材：旧/当前 SQL 相同（尚未优化），直接从 MyBatis XML 用内嵌解释器生成；复用原脚本 100k 种子，增加到 100k 用户并分配 NORMAL/DISABLED，AI 日志分布 30 天、错误码 3 类、非零延迟/token，主动 ANALYZE 后逐查询三轮 EXPLAIN (ANALYZE, BUFFERS, FORMAT JSON)。具体 SQL 参数与全部行聚合结果保存在 sql-real-before.json；它与原简化基线的数据/统计协议不同，不能合并成 before/after 收益。没有候选索引，未撤既有 V23/V24，finally 已复位。扫描口径：(Actual Rows + Rows Removed by Filter) × Actual Loops，逐节点记录，Bitmap Index TID/父 Heap 节点不当作互斥业务行数相加。

| 真实查询 | before 三轮 ms | 中位数 ms | 第 2 轮扫描节点/行数 | after |
| --- | --- | --- | --- | --- |
| ai-stats | 170.812 / 167.575 / 150.212 | 167.575 | Seq Scan ai_call_log: 100000.000（Loops=2） | 待执行：安全停止 |
| ai-errors | 26.686 / 24.362 / 15.724 | 24.362 | Seq Scan ai_call_log: 100000.000（Loops=1） | 待执行：安全停止 |
| ai-trend | 28.071 / 25.704 / 23.131 | 25.704 | Bitmap Heap Scan ai_call_log: 20003.000（Loops=1）; Bitmap Index Scan idx_ai_call_log_created: 120003.000（Loops=1） | 待执行：安全停止 |
| users-latest | 106.730 / 108.384 / 115.057 | 108.384 | Seq Scan sys_user: 100000.000（Loops=2） | 待执行：安全停止 |
| users-status | 11.094 / 10.887 / 10.424 | 10.887 | Bitmap Heap Scan sys_user: 10000.000（Loops=1）; Bitmap Index Scan idx_sys_user_role_status: 10000.000（Loops=1） | 待执行：安全停止 |
| users-keyword | 137.019 / 140.290 / 124.028 | 137.019 | Seq Scan sys_user: 99999.000（Loops=2） | 待执行：安全停止 |
| users-username | 0.143 / 0.273 / 0.132 | 0.143 | Index Scan uk_sys_user_username_lower: 21.000（Loops=1） | 待执行：安全停止 |
| users-email | 0.127 / 0.140 / 0.148 | 0.140 | Index Scan uk_sys_user_email_lower: 21.000（Loops=1） | 待执行：安全停止 |
| users-status-sort | 149.669 / 165.334 / 279.769 | 165.334 | Seq Scan sys_user: 100000.000（Loops=2） | 待执行：安全停止 |
| overview | 391.826 / 461.996 / 278.495 | 391.826 | Seq Scan sys_user: 100000.000（Loops=1）; Seq Scan sys_user: 100000.000（Loops=1）; Bitmap Heap Scan sys_user: 10000.000（Loops=1）; Bitmap Index Scan idx_sys_user_role_status: 10000.000（Loops=1）; Index Only Scan idx_sys_user_role_status: 0.000（Loops=1）; Seq Scan product: 100000.000（Loops=1）; Index Only Scan idx_product_status: 0.000（Loops=1）; Seq Scan product: 100000.000（Loops=1）; Seq Scan product_sku: 100000.000（Loops=1）; Seq Scan orders: 100000.000（Loops=1）; Seq Scan orders: 100000.000（Loops=1）; Seq Scan orders: 100000.000（Loops=1）; Seq Scan orders: 100000.000（Loops=1）; Seq Scan orders: 100000.000（Loops=1）; Seq Scan orders: 100000.000（Loops=1）; Seq Scan orders: 100000.000（Loops=1）; Seq Scan purchase_intent: 100000.000（Loops=1）; Seq Scan purchase_intent: 100000.000（Loops=1）; Index Only Scan idx_purchase_intent_admin_filter: 0.000（Loops=1）; Index Only Scan idx_purchase_intent_admin_filter: 0.000（Loops=1）; Index Only Scan idx_purchase_intent_admin_filter: 0.000（Loops=1）; Seq Scan post: 100000.000（Loops=1）; Seq Scan post: 100000.000（Loops=1）; Seq Scan post: 100000.000（Loops=1）; Seq Scan article: 100000.000（Loops=1）; Seq Scan article: 100000.000（Loops=1）; Seq Scan article: 100000.000（Loops=1）; Seq Scan comment: 100000.000（Loops=1）; Seq Scan comment: 100000.000（Loops=1）; Index Only Scan idx_comment_hidden_id: 0.000（Loops=1）; Bitmap Heap Scan ai_call_log: 3333.000（Loops=1）; Bitmap Index Scan idx_ai_call_log_created: 52916.000（Loops=1）; Seq Scan ai_call_log: 100000.000（Loops=1）; Seq Scan ai_session: 100000.000（Loops=1）; Seq Scan ai_call_log: 100000.000（Loops=1） | 待执行：安全停止 |

## 五、真实 token 鉴权矩阵（全部已采样行）

普通用户走注册/登录 API；仅用 jiyu_test SQL 激活邮箱/状态与设置测试 mustChangePassword，token 均为真实登录/refresh 签发，未伪造 claims。管理员 review_admin 在脚本 reset 后重启隔离实例重建，再在测试库清除首次改密标记后真实登录。只保存请求方法/路径、HTTP/业务码与 fixture id，不保存 JWT、refresh 或口令。

共 37 格已采样，37 格符合所列契约，未发现越权或契约偏差；不将这句话扩展为所有未采样边界均安全。个人资料写契约为 PATCH（没有臆造 PUT /me/profile）；本人/他人内容写实际测试 PUT /posts/:id。公开动态 GET 允许匿名/ADMIN 读取；USER 行的动态是该用户本人所发，普通用户“他人公开 GET”尚未独立补采，不混写为已完成。隐藏动态即使所有者也沿用 CONTENT_NOT_FOUND。

| 身份 | 场景 | 方法/路径 | 实际 HTTP/业务码 | 期望 HTTP/业务码 | 核对 |
| --- | --- | --- | --- | --- | --- |
| ANONYMOUS | 本人资料 GET | GET /api/me/profile | 401/AUTH_REQUIRED | 401/AUTH_REQUIRED | 符合 |
| ANONYMOUS | 本人资料写（契约为 PATCH） | PATCH /api/me/profile | 401/AUTH_REQUIRED | 401/AUTH_REQUIRED | 符合 |
| ANONYMOUS | 公开他人资源 GET | GET /api/posts/1 | 200/OK | 200/OK | 符合 |
| ANONYMOUS | 隐藏资源 GET 反枚举 | GET /api/posts/2 | 200/CONTENT_NOT_FOUND | 200/CONTENT_NOT_FOUND | 符合 |
| ANONYMOUS | 管理端读 | GET /api/admin/users?page=1&size=10 | 401/AUTH_REQUIRED | 401/AUTH_REQUIRED | 符合 |
| ANONYMOUS | 管理端写（保持用户 NORMAL） | PATCH /api/admin/users/3/status | 401/AUTH_REQUIRED | 401/AUTH_REQUIRED | 符合 |
| ANONYMOUS | 受保护列表 | GET /api/me/favorites?page=1&size=10 | 401/AUTH_REQUIRED | 401/AUTH_REQUIRED | 符合 |
| USER | 本人资料 GET | GET /api/me/profile | 200/OK | 200/OK | 符合 |
| USER | 本人资料写（契约为 PATCH） | PATCH /api/me/profile | 200/OK | 200/OK | 符合 |
| USER | 本人公开动态 GET（其余身份为他人） | GET /api/posts/1 | 200/OK | 200/OK | 符合 |
| USER | 隐藏资源 GET 反枚举 | GET /api/posts/2 | 200/CONTENT_NOT_FOUND | 200/CONTENT_NOT_FOUND | 符合 |
| USER | 管理端读 | GET /api/admin/users?page=1&size=10 | 403/FORBIDDEN | 403/FORBIDDEN | 符合 |
| USER | 管理端写（保持用户 NORMAL） | PATCH /api/admin/users/3/status | 403/FORBIDDEN | 403/FORBIDDEN | 符合 |
| USER | 受保护列表 | GET /api/me/favorites?page=1&size=10 | 200/OK | 200/OK | 符合 |
| ADMIN | 本人资料 GET | GET /api/me/profile | 200/OK | 200/OK | 符合 |
| ADMIN | 本人资料写（契约为 PATCH） | PATCH /api/me/profile | 200/OK | 200/OK | 符合 |
| ADMIN | 公开他人资源 GET | GET /api/posts/1 | 200/OK | 200/OK | 符合 |
| ADMIN | 隐藏资源 GET 反枚举 | GET /api/posts/2 | 200/CONTENT_NOT_FOUND | 200/CONTENT_NOT_FOUND | 符合 |
| ADMIN | 管理端读 | GET /api/admin/users?page=1&size=10 | 200/OK | 200/OK | 符合 |
| ADMIN | 管理端写（保持用户 NORMAL） | PATCH /api/admin/users/3/status | 200/OK | 200/OK | 符合 |
| ADMIN | 受保护列表 | GET /api/me/favorites?page=1&size=10 | 200/OK | 200/OK | 符合 |
| USER | 本人内容 PUT | PUT /api/posts/1 | 200/OK | 200/OK | 符合 |
| ANONYMOUS | 他人内容 PUT | PUT /api/posts/1 | 401/AUTH_REQUIRED | 401/AUTH_REQUIRED | 符合 |
| OTHER_USER | 他人内容 PUT | PUT /api/posts/1 | 200/CONTENT_NOT_FOUND | 200/CONTENT_NOT_FOUND | 符合 |
| ADMIN | 他人内容 PUT | PUT /api/posts/1 | 200/CONTENT_NOT_FOUND | 200/CONTENT_NOT_FOUND | 符合 |
| ADMIN | ADMIN 不可禁用自己 | PATCH /api/admin/users/1/status | 200/SELF_STATUS_CHANGE_FORBIDDEN | 200/SELF_STATUS_CHANGE_FORBIDDEN | 符合 |
| MUST_CHANGE | 强制改密资料 GET 白名单 | GET /api/me/profile | 200/OK | 200/OK | 符合 |
| MUST_CHANGE | 强制改密其他端点门槛 | GET /api/me/favorites | 403/PASSWORD_CHANGE_REQUIRED | 403/PASSWORD_CHANGE_REQUIRED | 符合 |
| MUST_CHANGE | 强制改密资料写门槛 | PATCH /api/me/profile | 403/PASSWORD_CHANGE_REQUIRED | 403/PASSWORD_CHANGE_REQUIRED | 符合 |
| MUST_CHANGE | 强制改密 POST 密码白名单 | POST /api/me/password | 200/OK | 200/OK | 符合 |
| MUST_CHANGE | 改密后 refresh 吊销 | POST /api/auth/refresh | 200/REFRESH_TOKEN_INVALID | 200/REFRESH_TOKEN_INVALID | 符合 |
| USER | refresh 正常轮换 | POST /api/auth/refresh | 200/OK | 200/OK | 符合 |
| USER | 旧 refresh 重用 | POST /api/auth/refresh | 200/REFRESH_TOKEN_INVALID | 200/REFRESH_TOKEN_INVALID | 符合 |
| USER | 轮换后旧 access 窗口 | GET /api/me/profile | 200/OK | 200/OK | 符合 |
| USER | logout | POST /api/auth/logout | 200/OK | 200/OK | 符合 |
| USER | logout 后 refresh 吊销 | POST /api/auth/refresh | 200/REFRESH_TOKEN_INVALID | 200/REFRESH_TOKEN_INVALID | 符合 |
| USER | logout 后旧 access 窗口 | GET /api/me/profile | 200/OK | 200/OK | 符合 |

契约证据：`docs/modules/auth/登录鉴权基础-v1.md`、`docs/modules/auth/代码Review跟进-登录鉴权基础-v1.md`、`docs/modules/account/账号与个人中心闭环轮-v1.md`、`app/backend/src/main/java/com/jiyu/common/security/SecurityConfig.java`、`JwtAuthenticationFilter.java`、`app/backend/src/main/java/com/jiyu/common/web/GlobalExceptionHandler.java` 与 AdminUserService。业务失败通常 HTTP200+code，方法级拒绝 403/FORBIDDEN，强制改密门槛 403/PASSWORD_CHANGE_REQUIRED；refresh 重用/退出后失效为 200/REFRESH_TOKEN_INVALID。refresh/退出不会吊销未过期 access，实测旧 access 仍可读 profile；登录返回 expiresIn=1800s，符合明确不做 access 黑名单的旧契约，不冒称其立即失效。

403 双路径限制：生产 SecurityConfig 对 ADMIN 端点没有 URL 级 hasRole matcher，普通用户实际由 @PreAuthorize 经 GlobalExceptionHandler 拒绝。RestAccessDeniedHandler 的 URL 层 FORBIDDEN 实现存在，但没有生产角色匹配端点可供本轮真实 token 采样，未伪造该路径“通过”。尚未采样 forced refresh/logout 白名单与等满 30 分钟的到期窗口。GC 停止后未继续补采。

## 六、指标卡交付状态

本轮安全停止优先于优化验收。未结案卡不填写“实测达标/如实放弃”来冒充已完成；结论栏保持待执行，待审批者允许继续后才能形成限定的两种结论。GC 缺陷在第二节作为阻断事项单独回报，不归类为“如实放弃”。

## 指标卡：管理端-AI 统计聚合（未结案）

- 问题现象：真实总览需全量 FILTER/AVG/SUM；错误组和近六天趋势的查询不同，不能简化代替。
- 基线：简化 1k/10k/100k 中位 0.280/2.442/21.635ms，无决策档漂移；真实总览 167.575ms、错误分组 24.362ms、趋势 25.704ms，三轮/扫描见第四节。
- 目标：沿用“统计聚合不随日志表线性退化”；不能把更快的全量扫描声明成复杂度目标实现。
- 手段：索引/改写候选待执行，尚未实施。
- 实测 after：待执行，没有候选索引命中或分组语义等价断言。
- 副作用：未实施，因此没有已测回归或索引写入成本；真实全量聚合仍扫描 100k。
- 结论栏：待执行（GC 数据安全停止，尚未形成采纳/放弃结论）。
- 复现命令：第八节原规模脚本、sql-real-before.mjs；before 不能标作 after。

## 指标卡：管理端-用户列表（未结案）

- 问题现象：created/status 排序以及 ILIKE %keyword% 的实际计划有全扫描/排序。
- 基线：100k 用户 latest 108.384ms、status 10.887ms、keyword 137.019ms、username/email 0.143/0.140ms、status-sort 165.334ms；扫描节点与三轮第四节。
- 目标：验证真实状态/排序分页支撑索引；keyword 必须维持任意子串语义，不能换成前缀；精确总数也须保持。
- 手段：索引候选待执行；不自行安装 pg_trgm、新扩展/依赖。
- 实测 after：待执行，未声明优化收益。
- 副作用：未实施；未观测生产用户分布、低选择率/深 offset。
- 结论栏：待执行（数据安全停止）。
- 复现命令：sql-real-before.mjs；各查询参数保存在 JSON。

## 指标卡：管理端-媒体列表批查现状

- 问题现象：核对历史 N+1 已修的现状，不重复修；关注一次列表是否逐行查询。
- 基线：阅读现有代码是 active + batch references + batch owner 的 3 SQL；本轮真实 6 媒体夹具取材。
- 目标：非空、有 owner 的列表请求 SQL 条数=3，随页返回条数增加不增长。
- 手段：无代码修改；开启仅 MediaFileMapper 的 DEBUG SQL 日志，按每次请求前后截取 Preparing。
- 实测：页大小 1/2/6、返回 1/2/6、total=6，每次 3 SQL，无逐行查询；无优化前后速度声明。
- 副作用：全量活跃媒体/引用读取、正则 CROSS JOIN 与内存分页仍在，3 SQL 不代表 O(page size)；未做规模性能取材。
- 结论：实测达标（仅无 N+1/固定 SQL 条数现状；未声明列表性能已优化）。
- 复现命令：measure-media-gc.mjs --sql-log，日志与 JSON.listing 保留三次证据。

## 指标卡：媒体-GC 正确性（未结案，安全阻断）

- 问题现象：旧候选读取到真实文件删除间可提交新引用。
- 基线：6 普通媒体 fixture；preview=3，调用 cleanup 前新引用后 preview=2，正常实际删 2；并发候选另有 2 个。
- 目标：预览 eligible 数符合宽限期/引用事实；被引用文件误删数=0，物理/元数据/内容引用一致。
- 手段：本轮只测，未修。受控行锁暂停第一个候选的 softDelete，给仍存在的第二候选提交真实引用。
- 实测：before 误删=1；媒体 7 新引用提交后仍被清理，读取 MEDIA_NOT_FOUND。after 待执行，未采样。
- 副作用：实际 test fixture 出现悬内容引用；脚本 finally 已复位数据库并清除自有物理文件，主库未操作。
- 结论栏：未验收，安全停止；不得填“如实放弃”掩盖数据缺陷。
- 复现命令：第八节脚本；发现后退出 2，不进入删除性能测试。

## 指标卡：鉴权-边界矩阵（未结案）

- 问题现象：旧报告没有真实 token 矩阵，本轮补采实际身份与业务码。
- 基线：旧记录留白；本轮 37 格实际 HTTP/业务码见第五节。
- 目标：所有覆盖格符合自身/他人边界、反枚举、管理保护、强制改密及既有 access/refresh 窗口。
- 手段：不改鉴权，不新增安全功能；真实 register/login/refresh token。
- 实测：37/37 已采样格符合，未发现越权；覆盖缺口单列，未虚报全矩阵完成。
- 副作用：只有测试账号变更并 finally 复位；未证明所有状态/时间边界。
- 结论栏：待执行（需补齐覆盖，不能仅据 37 格宣称全鉴权安全）。
- 复现命令：auth-matrix.mjs；返回状态与 code 为正向核对，不仅检测 401 快路径。

缓存/扩展：未评估至 D3 决策阶段，没有引入缓存/扩展/中间件，没有 pg_trgm 安装或 ADR。不得将没测过的方案写成“如实放弃 + 收益证据”。概览 33 子查询只盘点与 before 取材，未选择优化方案。

## 七、迁移、门禁、浏览器与未执行项

没有新增 V25，也未作已验证无收益的“放弃 V25”技术结论：索引候选验证尚未开始，因安全门槛停止。主库没有 migrate，只有只读 schema 核对；两库仍 V24，checksum=-1009338683、success=true，测试库 V23 checksum=-1102591540。

实际已执行：`mvn -q -DskipTests package` 退出 0，仅用于获取基点隔离后端 jar（package-before.log）；跳过测试，绝不写成 verify 通过。SQL 规模/真实 SQL 在构建前后分别串行，无测量与构建重叠。

| 任务 | 状态 | 原因/证据 |
| --- | --- | --- |
| mvn -q verify | 待执行 | GC 数据安全停止，未运行 |
| 指定集成测试 test | 待执行 | 确切类名已确认：AuthIntegrationTest、AdminUserIntegrationTest、AiIntegrationTest、MediaIntegrationTest、UserMapperIntegrationTest、InteractionIntegrationTest；未运行 |
| 管理端 /users /ai /media /，1440/390 | 待执行 | 未启动 Vite 或浏览器，不能写成通过 |
| 用户端 /me 收藏/购买意愿 tab | 待执行 | 未跑浏览器 |
| V25 候选索引 / SQL 改写 / after 三轮 / 结果等价 | 待执行 | 发现 GC 缺陷即停止 |
| GC 修复与集成测试 / after 正确性 | 待执行 | 未擅自修复，等审批者裁决 |
| GC 频率/批量删除性能 | 待执行 | 正确性未达标 |
| 鉴权覆盖缺口 | 待执行/限制 | 普通用户他人公开 GET、forced refresh/logout、完整到期窗口未补采；URL 角色级 403 无当前生产 matcher 可采样 |

停止后的复位核对：jiyu_test product=5、product_sku=8、sys_user/media_file/post/article=0，本轮 GC blocker 连接数=0；TEMP/jiyu28/media 剩余物理文件=0。隔离端口 18093 不再监听；没有停止用户自有进程。原 V23 末尾空格经授权恢复后，最终 tracked diff 为空，本轮仅两新增文件；无清单外修改，没有暂存/commit/push。

## 八、复现命令与证据清单

命令以仓库根运行，psql 固定 jiyu_test。复现会再次触发数据缺陷，只允许本机隔离测试库与 TEMP 媒体根；复位清掉 review_admin 后需要重启自建后端并按测试夹具准备管理员。密码/JWT 只在进程环境或内存，不输出。

```powershell
$artifact=Join-Path $env:TEMP "jiyu28"
& "$env:TEMP/jiyu27/check-load.ps1"
Push-Location app/backend
1..3 | ForEach-Object {
  powershell.exe -NoProfile -ExecutionPolicy Bypass -File ./scripts/perf/measure-sql-scale.ps1 -PsqlPath E:/PostgreSQL/18/bin/psql.exe -Output "$artifact/sql-scale-repro-$_.json"
}
Pop-Location
# 与任何构建严格串行；真实 before，脚本 finally 复位
node "$artifact/sql-real-before.mjs"
Push-Location app/backend
mvn -q -DskipTests package
Pop-Location
& "$artifact/start-backend.ps1" -Phase baseline
$env:PGPASSWORD=$env:DB_PASSWORD
& E:/PostgreSQL/18/bin/psql.exe -X --no-password -U postgres -d jiyu_test -c "UPDATE sys_user SET must_change_password=false WHERE username='review_admin' AND role='ADMIN';"
node "$artifact/auth-matrix.mjs"
# auth 脚本复位；先停止自己 baseline 实例，再启动 gc（18093），不要两个实例共用测试库
& "$artifact/start-backend.ps1" -Phase gc
& E:/PostgreSQL/18/bin/psql.exe -X --no-password -U postgres -d jiyu_test -c "UPDATE sys_user SET must_change_password=false WHERE username='review_admin' AND role='ADMIN';"
node app/backend/scripts/perf/measure-media-gc.mjs --base-url=http://127.0.0.1:18093 --media-root="$artifact/media" --sql-log="$artifact/backend-gc.stdout.log" --output="$artifact/media-gc-before.json"
# 目前应退出2，报告GC误删；finally复位/清除本轮文件，停止后端
```

受控 XML 解释器/真实 SQL脚本以及鉴权脚本是 TEMP 证据工具，不是新增仓库文件；异机复现需复制这些源码与启动配置。GC 脚本是本轮明确授权的仓库新增交付，读取/写入固定 jiyu_test，校验上传元数据 owner/id 与 API 一致，物理夹具只限 TEMP/jiyu28 内本轮上传路径；不递归删除未知目录。

| 证据文件（$artifact 内） | SHA-256 |
| --- | --- |
| baseline-ai.json | 0eaac3a93ae2fa27ab2dde4054aa67db2a4fd4ec68e0664eed6c2e2ef305b0d9 |
| sql-scale-before-1.json | 65403ef32562d2a33718224bd3e59d2491ff4866283b1eacefebd42c145fc400 |
| sql-scale-before-2.json | bfc259dee17c6b09c73457c5a3b4e1546a174254d0bbeb210475c91ccd7037f6 |
| sql-scale-before-3.json | 525e23d7ef24b5976eac899923fcedc8209d9cb5f2d643c1c519afedd06e4890 |
| sql-real-before.mjs | 559f634980011e5fde6002665cb76d54cda334d90825e1a639c21d834b89dbc0 |
| sql-real-before.json | d06a510a6fdde00639b9c426da4029a5716197d77ae17e232c767a48d40e1cbf |
| sql-real-before.log | 09409af74753b5e34395248ad1d3f86257934994e56040a82d9c843becc83ad2 |
| auth-matrix.mjs | c19409e4dded4d2f803764925f8eab963bcb949098c3d78e41eabb2c3838b925 |
| auth-matrix.json | 6d0fc214d7517a6d75a273d48e857c3d4b6042cd73b71dd2f4ec923b760c15f3 |
| auth-matrix.log | 51db0df98bd67f5b328f5605e5c135db5438944cc605273281643d3c3be72a78 |
| start-backend.ps1 | e4429381db5429f2d33eeb8d2dbfc6451d8d6e20c3a8369d638b968a4f9a4007 |
| media-gc-before.json | 2af2c3d3b83caec231a0e291fe5375ba520c49436d30bcf7389b71e87e5c75eb |
| media-gc-before.log | 82b86763ac76fc0ba47e44dbeac3b47cfde5c8f31e804ad2d3a9b209c8ef570a |
| backend-gc.stdout.log | 782ce363283edfcfebc5e6070133eee5c2f3a340d54268b0b4e4ad7398a6cf19 |
| index-inventory.txt | 2a1ead314c569c88c9ffa36fa9047d47a5c6ed3a89547cf488386c11dd68f3ff |
| final-reset-proof.txt | dcf86928bc6e946cba6a662253be500b47aa281687044eced2ed49ff598a0d02 |
| schema-jiyu.txt | fccd862120b46e0a9d5faa8814772ba418f2d7e348ddf6d3b1ddb18242f8c6a2 |
| schema-jiyu_test.txt | 5c639117d29dce7cb9b6981fb41f5c8466210554ad2af09e24919bdeb933f0ad |
| package-before.log | e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855 |


## 九、审批者授权修复与续作记录

2026-10-06：审批者复核确认 GC 数据安全缺陷并授权修复、续作及收口。本节是当前结案记录；前八节保留当时的停止事实和未结案状态，不改写历史。没有替所有者新增决策，没有提交或推送。

### 9.1 范围、完整文件清单与阅读顺序

| 路径 | 更新说明 |
| --- | --- |
| `app/backend/src/main/java/com/jiyu/media/application/MediaService.java` | 改动：逐项独立提交条件软删，提交后删文件，失败日志 |
| `app/backend/src/main/java/com/jiyu/media/infrastructure/persistence/MediaFileMapper.java` | 改动：新增完整引用谓词的原子条件 UPDATE |
| `app/backend/src/test/java/com/jiyu/media/MediaIntegrationTest.java` | 改动：陈旧候选引用保护、磁盘失败残留测试；原 GC 测试改用已提交夹具并清理 |
| `app/backend/scripts/perf/measure-media-gc.mjs` | 本轮原有新增交付，续作最小适配：改用数据库阻塞定位暂停点，断言提交前文件仍存在 |
| `app/backend/src/main/resources/db/migration/V25__admin_ai_and_user_query_indexes.sql` | 新增：四条已验证索引 |
| `docs/plan/模块优化C账号权限管理端与媒体轮-v1.md` | 本轮原有新增交付，本次仅追加第九节 |

原 §一 的两个新增文件仍在清单内，本次补记三处 Java 改动和 V25。推荐阅读本节 GC 修复/实证 → 受控 SQL 三轮对照与指标卡 → 鉴权补采 → 门禁/浏览器 → 限制。其他交付未变：所有原有迁移（含 V23/V24）、AI/User/Overview Mapper XML、前端、prototypes、packages、依赖/锁文件、其他文档均未改动。

### 9.2 GC 核心 diff、竞态复验与残留语义

MediaFileMapper.softDeleteIfOrphan 使用单条 UPDATE：置 deleted_at/updated_at=CURRENT_TIMESTAMP、version+1；条件为 id=?、deleted_at IS NULL，以及 post/article/sys_user 三分支 NOT EXISTS。完整沿用批查的五种 URL 匹配：post.images::text 正则数字边界、post.video_url 精确 URL、article.cover_url 精确 URL、article.content 正则数字边界、sys_user.avatar_url 精确 URL；隐藏内容仍保护引用，不额外加可见性条件。

cleanupOrphans 不把整批包在事务里（NOT_SUPPORTED）；每项 TransactionTemplate REQUIRES_NEW 完成条件软删并提交后，返回 1 才调用 mediaStorage.delete。返回 0 跳过。这样不会在数据库提交失败/外层事务回滚前先不可逆地删掉文件。代码注释说明候选快照后新增引用的窗口和独立提交原因。

物理删除 IOException 会 WARN 记录 mediaId 和异常；计数为已提交软删数量。此时软删已提交、磁盘文件残留，现有 active 候选查询不会重试这种残留，本轮未实现残留回收。失败路径集成测试以非空目录强制删除失败：软删数 1、元数据已软删、文件保留，下一次 GC 计数 0，随后测试自行移除夹具；不声称此路径零残留。

竞态脚本只适配暂停点：旧版等 barrier 文件先消失，现改为 pg_blocking_pids/pg_stat_activity 等待本轮 blocker 的行锁阻塞，额外断言 barrier 元数据未软删且文件尚存。保留原六个普通夹具与 victim7/barrier8、新引用 API、物理/元数据/可读性判定，未改引用侧代码。

普通预览 3（候选 2,4,5）→ 提交预览后新引用 → 预览 2；普通 cleanup=2。

| 场景 | id | 清理后引用数 | 元数据软删 | 文件存在 |
| --- | --- | --- | --- | --- |
| referenced | 1 | 1 | false | true |
| orphan | 2 | 0 | true | false |
| multi-reference | 3 | 2 | false | true |
| deleted-content | 4 | 0 | true | false |
| preview-new-reference | 5 | 1 | false | true |
| recent-grace | 6 | 0 | false | true |

原 race before：media7 在新 post 引用已提交后仍被软删并删文件，误删 1；脚本退出 2，详见保留的 media-gc-before.json。修复 after：barrier8 被阻塞时 fileExists=true、deleted=false；victim7 新引用在放锁前已提交，引用数=1；清理后引用数=1、deleted=false、fileExists=true、读取=200/BINARY。race cleanup=1（只删 barrier8），误删 **0**，findings/failures 均空，脚本退出 0。finally 复位=true，本轮上传物理夹具清理=true。

MediaIntegrationTest 新增“陈旧候选列表后新引用不能软删”覆盖五个匹配条件、隐藏 post、数字边界和重复软删返回 0；另新增提交后物理失败残留用例，原宽限期/幂等测试改用已提交夹具以验证真实提交边界。单独该类早期复验 15 项零失败，最终门禁计数见后。

### 9.3 发布侧先在缺口（仅记录，待所有者裁决）

**CommunityService.validatePostMedia 不校验媒体存在/活跃，用户可引用已清理媒体 URL，属先在缺口、与 GC 竞态无关。** 证据：app/backend/src/main/java/com/jiyu/community/application/CommunityService.java 的 createPost/updatePost 均调用 validatePostMedia；该方法仅检查图片与视频不能同时使用，不查询 media_file 的活跃状态或归属。本轮没有修改此方法。

候选修法：发布/编辑时校验媒体活跃 + 归属，并设计引用写入与清理的同步边界；新增失败分支属于业务行为变更，需所有者裁决契约、存量内容兼容及并发边界。本次条件软删保护删除语句快照前已提交的引用，不声称与无约束发布端构成跨资源全局互斥，也不声称用户今后无法引用已清理 URL。

### 9.4 SQL 索引实证、放弃候选及口径

既有三档复测未改写：ai-call-stats 1k/10k/100k 中位 0.280/2.442/21.635ms，100k 对旧 33.147ms 比例 0.653，处于 [0.5,2]，无决策档漂移。原真实首批 167.575/24.362/25.704ms 与用户 108.384/137.019/165.334ms 保留作现象来源，不能和以下不同 VACUUM/ANALYZE 受控协议直接相除冒充收益。

最终采用原 100k seed + 100k 用户（90% NORMAL / 10% DISABLED）、30 天日志（10% FAILED、三个错误码、非零延迟/token）为同一数据集；先建四个候选索引、VACUUM ANALYZE；before 在事务内撤候选索引、执行真实查询后 ROLLBACK，after 使用候选。真实 trend 固定同一 cutoff，三轮按 before/after 交替，每次 EXPLAIN 前独立空闲检查。均 EXPLAIN (ANALYZE, BUFFERS, FORMAT JSON)。后台 Typora/Docker/IDEA/Qoder 活动触发空闲重试的记录完整保留，未在检查失败时采样；所有离群样本保留。未与任何构建并行。

扫描行数为关系扫描节点 (Actual Rows + Rows Removed by Filter) × Actual Loops，各关系节点求和；不重复计 Bitmap Index Scan 的索引条目。并行节点平均值可能带小数舍入；全部树及 buffers/heap fetch 见 JSON。用户页 size=20/offset=0 与真实 Mapper 相同；160 组 status/keyword/sort/offset 的全列、有序页结果逐项对照均一致（不是仅比较 ID 集合）。总数真实谓词另作对照。

| 查询 | before 三轮 ms → 中位 | after 三轮 ms → 中位 | 扫描行数（三轮，含过滤）before → after | 扫描节点/索引 before → after | 结果逐值对照 |
| --- | --- | --- | --- | --- | --- |
| ai-stats | 175.17/94.011/155.008 → **155.008** | 111.636/224.547/135.97 → **135.97** | 100000/100000/100000 → 100000/100000/100000 | Seq Scan → Seq Scan | 一致 |
| ai-sessions | 7.097/7.507/15.663 → **7.507** | 6.743/9.904/7.688 → **7.688** | 100000/100000/100000 → 100000/100000/100000 | Seq Scan → Seq Scan | 一致 |
| ai-errors | 9.736/9.699/19.799 → **9.736** | 2.052/1.203/1.764 → **1.764** | 100000/100000/100000 → 10000/10000/10000 | Seq Scan → Index Only Scan(idx_ai_call_log_failed_error_v25) | 一致 |
| ai-trend | 17.595/11.806/11.921 → **11.921** | 5.853/4.677/4.057 → **4.677** | 20003/20003/20003 → 20003/20003/20003 | Bitmap Heap Scan → Index Only Scan(idx_ai_call_log_created_status_v25) | 一致 |
| users-latest | 96.337/176.711/97.203 → **97.203** | 0.055/0.089/0.048 → **0.055** | 100000/100000/100000 → 20/20/20 | Seq Scan → Index Scan(idx_sys_user_created_id_v25) | 一致 |
| users-status | 13.163/10.828/9.882 → **10.828** | 0.066/0.059/0.138 → **0.066** | 10000/10000/10000 → 20/20/20 | Bitmap Heap Scan → Index Scan(idx_sys_user_status_created_id_v25) | 一致 |
| users-keyword | 244.709/188.648/159.838 → **188.648** | 175.097/204.337/193.771 → **193.771** | 99999/99999/99999 → 99999/99999/99999 | Seq Scan → Seq Scan | 一致 |
| users-username | 0.138/0.143/0.121 → **0.138** | 0.122/0.167/0.117 → **0.122** | 21/21/21 → 21/21/21 | Index Scan(uk_sys_user_username_lower) → Index Scan(uk_sys_user_username_lower) | 一致 |
| users-email | 0.163/0.166/0.113 → **0.163** | 0.163/0.177/0.23 → **0.177** | 21/21/21 → 21/21/21 | Index Scan(uk_sys_user_email_lower) → Index Scan(uk_sys_user_email_lower) | 一致 |
| users-status-sort | 117.683/144.778/128.919 → **128.919** | 0.079/0.103/0.051 → **0.079** | 100000/100000/100000 → 20/20/20 | Seq Scan → Index Scan(idx_sys_user_status_created_id_v25) | 一致 |
| overview | 244.631/325.255/362.342 → **325.255** | 676.667/533.959/858.304 → **676.667** | 2503333/2503333/2503333 → 999999.99/999999.99/999999.99 | Index Only Scan(idx_sys_user_role_status) / Index Only Scan(idx_product_status) / Seq Scan / Index Only Scan(uk_orders_user_request) / Index Only Scan(idx_purchase_intent_admin_filter) / Index Only Scan(idx_post_user) / Index Only Scan(article_pkey) / Index Only Scan(idx_comment_user) / Index Only Scan(idx_comment_hidden_id) / Index Only Scan(idx_ai_call_log_created) → Index Only Scan(idx_sys_user_role_status) / Seq Scan / Index Only Scan(idx_ai_call_log_created_status_v25) | 一致 |

概览 AFTER 行是**放弃的合并 FILTER 聚合候选**，33 个标量值一致，但中位 325.255→676.667ms，退化 2.080 倍；未改 AdminOverviewMapper.xml。为核对保留 SQL 在索引下的表现，另用相同协议重测原概览、简化 AI GROUP BY、用户总数与 keyword 总数：

| 查询 | before 三轮 ms → 中位 | after 三轮 ms → 中位 | 扫描行数（三轮，含过滤）before → after | 扫描节点/索引 before → after | 结果逐值对照 |
| --- | --- | --- | --- | --- | --- |
| overview | 267.282/374.013/344.645 → **344.645** | 286.357/222.234/299.909 → **286.357** | 2503333/2503333/2503333 → 2503333/2503333/2503333 | Index Only Scan(idx_sys_user_role_status) / Seq Scan / Index Only Scan(idx_product_status) / Index Only Scan(idx_purchase_intent_admin_filter) / Index Only Scan(idx_comment_hidden_id) / Index Only Scan(idx_ai_call_log_created) → Index Only Scan(idx_sys_user_role_status) / Index Only Scan(idx_sys_user_status_created_id_v25) / Seq Scan / Index Only Scan(idx_product_status) / Index Only Scan(idx_purchase_intent_admin_filter) / Index Only Scan(idx_comment_hidden_id) / Index Only Scan(idx_ai_call_log_created) / Index Only Scan(idx_ai_call_log_created_status_v25) / Index Only Scan(uk_orders_user_request) / Index Only Scan(idx_post_user) / Index Only Scan(article_pkey) / Index Only Scan(idx_comment_user) | 一致 |
| ai-simplified | 17.949/19.825/38.418 → **19.825** | 17.314/18.771/15.164 → **17.314** | 100000/100000/100000 → 100000/100000/100000 | Seq Scan → Index Only Scan(idx_ai_call_log_created_status_v25) | 一致 |
| users-total | 8.875/9.878/14.749 → **9.878** | 7.854/13.807/7.422 → **7.854** | 100000/100000/100000 → 100000/100000/100000 | Index Only Scan(idx_sys_user_role_status) → Index Only Scan(idx_sys_user_role_status) | 一致 |
| users-keyword-total | 137.922/180.856/143.259 → **143.259** | 112.711/125.39/156.104 → **125.39** | 100000/100000/100000 → 100000/100000/100000 | Seq Scan → Seq Scan | 一致 |

AI 四条真实 SQL 都已测：selectStats、session COUNT、selectErrorCounts、selectTrend；前三类分组/汇总值及 session 总数逐值一致，trend 每日四个字段/顺序一致。错误分组命中 idx_ai_call_log_failed_error_v25，近期趋势命中 idx_ai_call_log_created_status_v25（受控数据 vacuum 后 Index Only Scan，heap fetch 见原始计划）。用户 latest/status/status-sort 命中两条新有序索引；username/email 仍用既有 lower 唯一索引，任意子串关键词仍 Seq Scan，没有删筛选/改变排序。保留的概览中位 344.645→286.357ms，33 值一致，未见本样本下退化；不推广为生产无回归保证。

### 9.5 指标卡结案更新（限定结论）

## 指标卡：管理端-AI 全历史统计聚合

- 问题现象：精确全历史 COUNT/AVG/SUM 随日志量扫描。
- 基线：受控 selectStats 中位 155.008ms，扫描100000；session COUNT 7.507ms，100000。
- 目标：全历史统计不随日志表线性退化。
- 手段：验证 status/error_code/created_at 局部候选，保留现有全量统计 SQL。
- 实测：135.970ms/100000 Seq Scan；session 7.688ms/100000 Seq Scan；三轮见9.4，未解决线性目标。
- 副作用：精确契约不变；未引入缓存、预聚合表或新依赖，不声称已穷尽所有未来方案。
- 结论：如实放弃（证据：仍全量扫描；原因：本轮已验证局部索引不消除精确全量 AVG/SUM/COUNT 的线性工作）。
- 复现命令：`node "$env:TEMP/jiyu28/sql-replay-v25.mjs"`（安全复现源码已备，要求V25；只在事务内撤索引/ROLLBACK，finally只复位数据，保留迁移索引；本次未重复执行重放变体，实证为原V24候选实验与保留查询实验）。

## 指标卡：管理端-AI 错误分组与近期趋势

- 问题现象：失败分组全表过滤，近期趋势需回表。
- 基线：错误9.736ms/100000 Seq；趋势11.921ms/20003 Bitmap Heap。
- 目标：100k 这两条真实 SQL 命中新索引，结果相等，时延至少减半；不承诺全历史统计目标。
- 手段：V25 部分 error_code 索引与 created_at INCLUDE status。
- 实测：错误1.764ms/10000 Index Only，趋势4.677ms/20003 Index Only，三轮/分组全部见9.4。
- 副作用：新增索引占空间并增加写入维护；生产未及时 vacuum 时可能回表。错误数或近期记录数增长仍会增加扫描工作。
- 结论：实测达标（仅两条局部查询在本100k夹具/协议下的命中和收益）。
- 复现命令：`node "$env:TEMP/jiyu28/sql-replay-v25.mjs"`（安全复现源码已备，要求V25；只在事务内撤索引/ROLLBACK，finally只复位数据，保留迁移索引；本次未重复执行重放变体，实证为原V24候选实验与保留查询实验）。

## 指标卡：管理端-用户有序分页

- 问题现象：latest/status-sort 全表排序，status 先读10000行。
- 基线：97.203/10.828/128.919ms；100000/10000/100000行。
- 目标：100k有序第一页扫描页大小级记录，排序/筛选/页结果与总数不变。
- 手段：V25 created_at/id 与 status/created_at/id 两条索引；不改User Mapper SQL。
- 实测：0.055/0.066/0.079ms，三个路径均 Index Scan、20行；160组全列序列一致，计数一致。
- 副作用：两条索引写入/存储成本；深分页仍有OFFSET工作，精确总数仍扫描，不声称全链路O(1)。
- 结论：实测达标（受控100k有序分页）。
- 复现命令：`node "$env:TEMP/jiyu28/sql-replay-v25.mjs"`（安全复现源码已备，要求V25；只在事务内撤索引/ROLLBACK，finally只复位数据，保留迁移索引；本次未重复执行重放变体，实证为原V24候选实验与保留查询实验）。

## 指标卡：管理端-用户任意子串搜索

- 问题现象：三列 ILIKE %kw% 必须保持任意子串语义。
- 基线：页中位188.648ms、Seq扫描99999；keyword总数143.259ms。
- 目标：保留语义并缩小扫描/获得稳定收益。
- 手段：在新排序索引下验证，未安装 pg_trgm。
- 实测：页193.771ms/99999 Seq，未改善；总数125.390ms仍全量过滤。
- 副作用：不把较小总数样本时延解释为消除线性扫描；ILIKE通配符语义、lower排序均不变。
- 结论：如实放弃（证据：页仍Seq且中位无收益；原因：已验证Btree不支持该任意子串过滤目标）。
- 复现命令：`node "$env:TEMP/jiyu28/sql-replay-v25.mjs"`（安全复现源码已备，要求V25；只在事务内撤索引/ROLLBACK，finally只复位数据，保留迁移索引；本次未重复执行重放变体，实证为原V24候选实验与保留查询实验）。

## 指标卡：管理端-概览聚合候选

- 问题现象：33个标量子查询重复读表。
- 基线：候选协议旧SQL325.255ms。
- 目标：33值等价且耗时下降。
- 手段：TEMP尝试每表一次COUNT/FILTER + CROSS JOIN，未落地改写。
- 实测：候选676.667ms、33值一致，变慢2.080倍；保留旧SQL在V25下另测344.645→286.357ms。
- 副作用：合并多个FILTER并不保证更便宜；原SQL未改，无新增SQL行为。
- 结论：如实放弃（证据：实测退化；原因：收益不足）。
- 复现命令：`node "$env:TEMP/jiyu28/sql-replay-v25.mjs"`（安全复现源码已备，要求V25；只在事务内撤索引/ROLLBACK，finally只复位数据，保留迁移索引；本次未重复执行重放变体，实证为原V24候选实验与保留查询实验）。

## 指标卡：管理端-媒体列表批查现状

- 问题现象：历史N+1已修，现全量读取后内存分页。
- 基线：原脚本每页size1/2/6均3条SQL。
- 目标：仅SQL条数固定，无逐行补查。
- 手段：盘点+DEBUG Preparing实测；按审批范围不优化全量读取/内存分页。
- 实测：修复后每页size1/2/6仍3条，引用/owner批查；普通夹具总数6正确。
- 副作用：3条固定不等于扫描量/内存恒定；全量读取和Java分页限制仍存在。
- 结论：实测达标（仅每页SQL条数固定、无N+1）。
- 复现命令：`node app/backend/scripts/perf/measure-media-gc.mjs --base-url=http://127.0.0.1:18093 --media-root="$env:TEMP/jiyu28/media" --sql-log="$env:TEMP/jiyu28/backend-gc-after.stdout.log" --output="$env:TEMP/jiyu28/media-gc-after.json"`

## 指标卡：媒体-GC正确性

- 问题现象：快照→删除窗口导致已引用media7误删。
- 基线：原race误删1、cleanup2、media7引用1但软删+文件缺失。
- 目标：已提交新引用零误删，普通预览/宽限期/多引用保护不退化。
- 手段：完整NOT EXISTS条件UPDATE，逐项独立提交后才物理删，返回0跳过。
- 实测：race误删0、cleanup1；media7引用1/活跃/文件在/200 BINARY；普通cleanup2且仅media2/4被清，全部assert通过。
- 副作用：磁盘失败允许软删+残留且有WARN；单项提交使整批可能部分完成；发布侧存在9.3先在缺口，未声称全局互斥。
- 结论：实测达标（当前授权竞态及普通夹具）；物理失败残留已如实记录。
- 复现命令：同媒体列表脚本；`mvn -q "-Dtest=MediaIntegrationTest" test`

## 指标卡：鉴权-边界矩阵

- 问题现象：原37格缺普通他人公开GET及forced refresh/logout覆盖。
- 基线：37格符合，30分钟旧access到期未采；原USER公开GET实际为本人公开post。
- 目标：新增格按真实token符合契约，已采样格全部符合。
- 手段：固定jiyu_test，API注册/登录；forced续签与退出后重新登录再测改密吊销，避免用已失效refresh冒充改密吊销证明。
- 实测：40格全部符合、findings0；补采OTHER_USER公开GET=200/OK，forced refresh=200/OK、forced logout=200/OK。
- 副作用：不加安全功能；生产无ADMIN URL matcher，URL级403无端点可采；未等30分钟到期。旧access窗口实测存在，符合当前契约。
- 结论：实测达标（已采样格全部符合契约，覆盖清单如下，不含未执行窗口）。
- 复现命令：`node "$env:TEMP/jiyu28/auth-matrix-after.mjs"`

## 指标卡：缓存/扩展-评估结论

- 问题现象：全量精确统计/任意子串过滤尚有线性工作。
- 基线：9.4提供瓶颈及局部无依赖优化证据。
- 目标：遵守D3，不自行新增中间件/扩展。
- 手段：未引入Redis缓存/pg_trgm/新依赖，不改精确统计契约。
- 实测：依赖和锁文件无变化；本轮未做缓存改善实测或运维成本评估。
- 副作用：不能声称已穷尽全部无依赖方案；如未来申请引入，须独立补齐ADR四条件。
- 结论：如实放弃（本轮不引入，未形成满足D3的量化准入证据）。
- 复现命令：`git diff --name-only` 与完整文件清单对照。

### 9.6 鉴权补采矩阵（全部实际格）

| 采样项 | 身份 | 方法/端点 | 实际 HTTP/业务码 | 与契约一致 |
| --- | --- | --- | --- | --- |
| 本人资料 GET | ANONYMOUS | GET /api/me/profile | 401/AUTH_REQUIRED | 是 |
| 本人资料写（契约为 PATCH） | ANONYMOUS | PATCH /api/me/profile | 401/AUTH_REQUIRED | 是 |
| 公开他人资源 GET | ANONYMOUS | GET /api/posts/33 | 200/OK | 是 |
| 隐藏资源 GET 反枚举 | ANONYMOUS | GET /api/posts/34 | 200/CONTENT_NOT_FOUND | 是 |
| 管理端读 | ANONYMOUS | GET /api/admin/users?page=1&size=10 | 401/AUTH_REQUIRED | 是 |
| 管理端写（保持用户 NORMAL） | ANONYMOUS | PATCH /api/admin/users/259/status | 401/AUTH_REQUIRED | 是 |
| 受保护列表 | ANONYMOUS | GET /api/me/favorites?page=1&size=10 | 401/AUTH_REQUIRED | 是 |
| 本人资料 GET | USER | GET /api/me/profile | 200/OK | 是 |
| 本人资料写（契约为 PATCH） | USER | PATCH /api/me/profile | 200/OK | 是 |
| 公开他人资源 GET | USER | GET /api/posts/33 | 200/OK | 是 |
| 隐藏资源 GET 反枚举 | USER | GET /api/posts/34 | 200/CONTENT_NOT_FOUND | 是 |
| 管理端读 | USER | GET /api/admin/users?page=1&size=10 | 403/FORBIDDEN | 是 |
| 管理端写（保持用户 NORMAL） | USER | PATCH /api/admin/users/259/status | 403/FORBIDDEN | 是 |
| 受保护列表 | USER | GET /api/me/favorites?page=1&size=10 | 200/OK | 是 |
| 本人资料 GET | ADMIN | GET /api/me/profile | 200/OK | 是 |
| 本人资料写（契约为 PATCH） | ADMIN | PATCH /api/me/profile | 200/OK | 是 |
| 公开他人资源 GET | ADMIN | GET /api/posts/33 | 200/OK | 是 |
| 隐藏资源 GET 反枚举 | ADMIN | GET /api/posts/34 | 200/CONTENT_NOT_FOUND | 是 |
| 管理端读 | ADMIN | GET /api/admin/users?page=1&size=10 | 200/OK | 是 |
| 管理端写（保持用户 NORMAL） | ADMIN | PATCH /api/admin/users/259/status | 200/OK | 是 |
| 受保护列表 | ADMIN | GET /api/me/favorites?page=1&size=10 | 200/OK | 是 |
| 普通用户他人公开 GET | OTHER_USER | GET /api/posts/33 | 200/OK | 是 |
| 本人内容 PUT | USER | PUT /api/posts/33 | 200/OK | 是 |
| 他人内容 PUT | ANONYMOUS | PUT /api/posts/33 | 401/AUTH_REQUIRED | 是 |
| 他人内容 PUT | OTHER_USER | PUT /api/posts/33 | 200/CONTENT_NOT_FOUND | 是 |
| 他人内容 PUT | ADMIN | PUT /api/posts/33 | 200/CONTENT_NOT_FOUND | 是 |
| ADMIN 不可禁用自己 | ADMIN | PATCH /api/admin/users/257/status | 200/SELF_STATUS_CHANGE_FORBIDDEN | 是 |
| 强制改密资料 GET 白名单 | MUST_CHANGE | GET /api/me/profile | 200/OK | 是 |
| 强制改密其他端点门槛 | MUST_CHANGE | GET /api/me/favorites | 403/PASSWORD_CHANGE_REQUIRED | 是 |
| 强制改密资料写门槛 | MUST_CHANGE | PATCH /api/me/profile | 403/PASSWORD_CHANGE_REQUIRED | 是 |
| 强制改密 refresh 白名单 | MUST_CHANGE | POST /api/auth/refresh | 200/OK | 是 |
| 强制改密 logout 白名单 | MUST_CHANGE | POST /api/auth/logout | 200/OK | 是 |
| 强制改密 POST 密码白名单 | MUST_CHANGE | POST /api/me/password | 200/OK | 是 |
| 改密后 refresh 吊销 | MUST_CHANGE | POST /api/auth/refresh | 200/REFRESH_TOKEN_INVALID | 是 |
| refresh 正常轮换 | USER | POST /api/auth/refresh | 200/OK | 是 |
| 旧 refresh 重用 | USER | POST /api/auth/refresh | 200/REFRESH_TOKEN_INVALID | 是 |
| 轮换后旧 access 窗口 | USER | GET /api/me/profile | 200/OK | 是 |
| logout | USER | POST /api/auth/logout | 200/OK | 是 |
| logout 后 refresh 吊销 | USER | POST /api/auth/refresh | 200/REFRESH_TOKEN_INVALID | 是 |
| logout 后旧 access 窗口 | USER | GET /api/me/profile | 200/OK | 是 |

本次40格，身份/资源实际关系按 fixture owner/other/admin 区分。补采普通 OTHER_USER→owner公开post 是明确的他人GET；原37格中USER→owner公开GET是本人，前文表述保留为历史，不能将该格充作他人GET。forced refresh/logout 都使用带 mustChangePassword 的真实 token，之后重新登录获得尚未吊销 refresh，再改密验证吊销。结案限已采样清单，不包含未等待的30分钟过期，也不包含无生产端点的URL级ADMIN403。

### 9.7 迁移、两库版本与门禁

V25完整内容如下（只有四条实证索引，无死迁移；没有概览SQL改写）：

```sql
-- 管理端 AI 错误码分组：仅枚举失败且有错误码的日志，
-- 100k 受控实测从 Seq Scan（100000 行）变为 Index Only Scan（10000 行）。
CREATE INDEX idx_ai_call_log_failed_error_v25
    ON ai_call_log (error_code)
    WHERE status = 'FAILED' AND error_code IS NOT NULL;

-- 管理端 AI 近期趋势：created_at 范围过滤，并在索引中读取 status 进行分组计数；
-- 预期 Bitmap Heap Scan 转为 Index Only Scan，避免回表读取近期日志。
-- 该索引不解决全历史 AVG/SUM 或会话精确总数随数据量增长的问题。
CREATE INDEX idx_ai_call_log_created_status_v25
    ON ai_call_log (created_at) INCLUDE (status);

-- 管理端用户最近/最早创建分页：按 created_at/id 有序读取，避免全表扫描后排序。
CREATE INDEX idx_sys_user_created_id_v25
    ON sys_user (created_at DESC, id DESC);

-- 管理端用户状态筛选及 status/created_at/id 排序分页：
-- 预期 Bitmap Heap Scan/Seq Scan + Sort 转为 Index Scan + Limit。
CREATE INDEX idx_sys_user_status_created_id_v25
    ON sys_user (status, created_at DESC, id DESC);
```

主库只执行一次 Flyway migrate + 只读 schema核对，无种子/复位。

- jiyu_test：database=jiyu_test version=25 checksum=1828409521 success=true
- jiyu：database=jiyu version=25 checksum=1828409521 success=true
- 两库V25版本号、checksum与success一致；既有迁移无改写。
- `mvn -q verify`：退出0；95项，failure=0、error=0、skip=0。报告快照 verify-TEST-*.xml 与 verify.log。
- `mvn -q "-Dtest=AuthIntegrationTest,AdminUserIntegrationTest,AiIntegrationTest,MediaIntegrationTest,UserMapperIntegrationTest,InteractionIntegrationTest" test`：退出0；55项，failure=0、error=0、skip=0。targeted.log与targeted-TEST-*.xml。
- 构建与SQL测量严格串行；故意触发的物理删除失败WARN是集成测试证明，不作为门禁失败。

### 9.8 真实浏览器实测

隔离后端18093、VITE_API_PROXY_TARGET=18093；管理端5174和用户端5173均--strictPort。Chrome真实表单登录（admin=true, user=true），预热后填入，未注入token绕过登录。

| 页面 | 宽度 | 文档/内容宽度 | 实际接口 HTTP/业务码 | 数据核对 | 横向溢出/错误数 |
| --- | --- | --- | --- | --- | --- |
| /users | 1440 | 1440/1440 | 200/OK | 符合夹具 | 无/0 |
| /ai | 1440 | 1425/1425 | 200/OK | 符合夹具 | 无/0 |
| /media | 1440 | 1440/1440 | 200/OK | 符合夹具 | 无/0 |
| / | 1440 | 1425/1425 | 200/OK | 符合夹具 | 无/0 |
| /users | 390 | 390/390 | 200/OK | 符合夹具 | 无/0 |
| /ai | 390 | 375/375 | 200/OK | 符合夹具 | 无/0 |
| /media | 390 | 390/390 | 200/OK | 符合夹具 | 无/0 |
| / | 390 | 375/375 | 200/OK | 符合夹具 | 无/0 |
| /me?tab=favorites | 1440 | 1425/1425 | 200/OK | 符合夹具 | 无/0 |
| /me?tab=intents | 1440 | 1425/1425 | 200/OK | 符合夹具 | 无/0 |
| /me?tab=favorites | 390 | 375/375 | 200/OK | 符合夹具 | 无/0 |
| /me?tab=intents | 390 | 375/375 | 200/OK | 符合夹具 | 无/0 |

共12项：管理端四页×1440/390；用户/me收藏与购买意愿tab×1440/390。首次脚本运行的12项页面检查均通过，但媒体孤立筛选因脚本对 el-select 根节点的程序点击未打开下拉框，2项筛选失败、退出1；原始 browser-first-browser.json/log 保留。改为CDP真实鼠标点击第二个select wrapper后复验，不改前端；首轮并非完整通过，最终结果如下。全部无文档横向溢出、无console/runtime/network错误；users排序与真实keyword单用户过滤、media已关联/孤立筛选、AI2调用/1失败/1会话、概览与/me夹具真实核对。筛选4项全部通过。截图和响应摘要见 browser.json；finally测试库复位=true，本轮媒体文件清理=true。

### 9.9 复现、安全边界与证据

以下命令均从仓库根执行；所有种子/复位工具硬编码jiyu_test，不可改库。TEMP实验脚本是本机证据工具，不是新增仓库交付文件；异机复现须复制其源码、JSON和启动配置，不能只拿摘要复现。本轮已有V25后，**不可直接运行尚未落地时的候选脚本默认CREATE/最终DROP**：已备安全重放变体 sql-replay-v25.mjs，跳过CREATE并检查V25/四条索引存在，以BEGIN/DROP候选/EXPLAIN/ROLLBACK采before，以现有V25采after，finally只复位数据，不删除已验收索引；仅在可复位jiyu_test运行，保留schema checksum。该重放变体只做源码与语法核对，本次不重复采样，不冒充已执行证据。原始实验确实在V24时执行，最终删除的仅当轮未迁移候选。

```powershell
$artifact = Join-Path $env:TEMP 'jiyu28'
# 已完成：V24候选实验，三轮与全列分页对照，finally复位。已迁移环境使用上述受控变体。
node "$artifact/sql-replay-v25.mjs" # 安全重放源码，非本次已执行测量命令
# 严格等测量结束再构建
Push-Location app/backend
mvn -q verify
mvn -q "-Dtest=AuthIntegrationTest,AdminUserIntegrationTest,AiIntegrationTest,MediaIntegrationTest,UserMapperIntegrationTest,InteractionIntegrationTest" test
Pop-Location
# 主库仅 Flyway migrate 一次；运行时库来自已构建jar的BOOT-INF/lib，不启动主库业务初始化
java -cp "$artifact/boot/BOOT-INF/lib/*" "$artifact/MigrateJiyu28.java"
# 自建实例，每个复位脚本后停止自有PID，再重启实例并在测试库准备管理员
& "$artifact/start-backend.ps1" -Phase auth-after
$env:PGPASSWORD=$env:DB_PASSWORD
& E:/PostgreSQL/18/bin/psql.exe -X --no-password -U postgres -d jiyu_test -c "UPDATE sys_user SET must_change_password=false WHERE username='review_admin' AND role='ADMIN';"
node "$artifact/auth-matrix-after.mjs"
# 重启自有实例 -Phase gc-after，按同样方式准备管理员
node app/backend/scripts/perf/measure-media-gc.mjs --base-url=http://127.0.0.1:18093 --media-root="$artifact/media" --sql-log="$artifact/backend-gc-after.stdout.log" --output="$artifact/media-gc-after.json"
# 再重启 -Phase browser，准备管理员，启动两端（各自strictPort）
& "$artifact/start-admin.ps1"
& "$artifact/start-web.ps1"
node "$artifact/browser-account-media.mjs"
```

| TEMP/jiyu28 证据文件 | SHA-256 |
| --- | --- |
| sql-replay-v25.mjs | 38864764fc87bd56fa85c76ce5b0c09bf6c6341af7250932b9b5f410c804f86f |
| sql-candidates.mjs | f7a44422d36c2fe4d7beba826f7bf256660bdc410b62959c980350e95208a026 |
| sql-candidates.json | 90777129203f118b33d55126ec7f7bf3605b87ef8849743971dd75647b426d5b |
| sql-candidates.log | 06125c5892cce0622179a5d1e5351d14ebdb96ffda674031cd2441d1e196d064 |
| load-candidates.log | a13fa3fdb4fc91246c7cad772187fb9fb1be69aade8d30bd54bd9044fe82a5ab |
| sql-kept-queries.mjs | 841e0a42bb28d84f6751333a95f1746ab7594e33ea4af196f56988bfc1be6eaa |
| sql-kept-queries.json | 93c10ed601bdfbde9c47b08d577c41c07c23cae215ad027f2dbbafaecabc39eb |
| sql-kept-queries.log | 595559666fd7770377c5f4f961550f3a9fa2d3fccbbff1ce47d9fb443a5f960e |
| load-kept-queries.log | dd44395b6e6b5275ea7bb9d280549a8a743b6b6436dea593d9fe1a7bc3c3a68e |
| overview-candidate.sql | 2f53883c5d97744454b905aaba924506f6f282a7e27db18f9cddbc456b26a2cb |
| measure-media-gc-before.mjs | a7466aa9955eac15791fbc6edc6cf5e2b5b6ee3a2d513937f0a37708a3c20c64 |
| media-gc-before.json | 2af2c3d3b83caec231a0e291fe5375ba520c49436d30bcf7389b71e87e5c75eb |
| media-gc-after.json | fe7dec65ec9ff503cf2adf89801a098b75b364fb18fe46f714ffe629055d4499 |
| media-gc-after.log | 5a2eccd5c76b0fd234c738caecbe11162e2b90c4d1de16ea3fc5cba9d629b176 |
| backend-gc-after.stdout.log | cf4c56e06c861c9305ee2c305ec433a3ef9bda7dbed0537e0410a2bfea6626b2 |
| auth-matrix-after.mjs | b5b80e659c2003af997acab78d4b266c2d2d3ddba7686f073af63673e251ecea |
| auth-matrix-after.json | f329cd40b3057b307e61c116ab7a2c37abda061f7b0bf6f8e8f9a367e58b4ca6 |
| auth-matrix-after.log | a82f06839a3a39d14f661260aff5cf9814a723944097df66e35c2f52de9b9745 |
| browser-account-media.mjs | 98fe06524212c28c35afa14e5cab82742d3feccb84c7c170982ba6da650d91f5 |
| browser.json | 53597e0fc8fc3230f28279733c44cdb72f63077ff305ae797b98db05a35630f2 |
| browser.log | ae3471e6fa34e0be56defe055c4ec8705183a5c4069069aefd53470771994fa3 |
| browser-first-browser.json | 6b1aa10b5a2fd33ef924c0e2d6bf739d08d4d1d4a6a7835882c1318b70dd3dc6 |
| browser-first-browser.log | b9bac6f39d40e7030e8ac30aeebc6fbd688ea7bd73f2f88092aef38399f0a578 |
| index-definitions-after.txt | 7f996d042cb837f19852316aa7b7e9491fdeb60d6435de86dca37a27ed33e4b9 |
| verify.log | f5a6a483b0347d7c2f2a8a1bf28bd9623fe6275d7985777a103558ba2e5a2bc8 |
| targeted.log | 2f65a6f412039b8d762026fa54f739804760f8c9cf9b8279e3d517b6041c29c7 |
| gate-summary.json | 3882e8eb7497e6b84bd40aaca73787280dbaa828a89d7848d9e54691b45bf579 |
| main-migrate.log | acd4c9bd0ab7f42e0ec44caf6068dad01cb29b1601ac0dccb7f11ba0f077e46c |
| schema-after-jiyu.txt | deca1072f5dc8782550431838be4c199cfdfeb8616d658bf78c0dad88735ff03 |
| schema-after-jiyu_test.txt | f419f5dc8a29b25468838ac80d7d84afec148261c3e93c5cebd5dcb10b882c38 |
| final-reset-after-proof.txt | ad8522e11a337cfe275aeeec8233ed459765b245d41d1bfd9290e70332c547df |
| record-before-authorization.md | 8a56dc1226a0866718f6c0e83003ba92a0396901ace37de5d9de0c007616a841 |

### 9.10 未执行项与限制

- 发布侧活跃/归属校验与引用-清理同步：仅记录9.3，待所有者裁决，未实现。
- 30分钟旧access自然到期：按审批要求未等待；URL级ADMIN403：生产无角色matcher端点，无实采记录。
- 全历史AI汇总和会话总数消除线性扫描：未达标，如实放弃；任意子串搜索、概览合并聚合候选如实放弃。
- 媒体全量读取/内存分页：仅盘点，不优化。GC频率/大批量删除时延未另采样，不作性能结论。
- 删除磁盘失败时残留允许且有日志，未实现磁盘残留回收/重试，不声称零残留。
- 索引收益来自本机合成100k、固定cutoff和vacuum后的样本；真实分布、深分页和vacuum滞后未作生产性能承诺。
- 未引入缓存、新中间件、扩展或依赖；未提交、未推送。

本节追加前八节的字节前缀与 record-before-authorization.md 完全一致；追加后用脚本验证前缀仍完整，范围仅清单6文件。最终复位与schema核对见 final-reset-after-proof.txt。

### 9.11 复现补充与范围证明

9.5 概览弃候选的专用安全复现命令为 `node "$env:TEMP/jiyu28/sql-replay-overview-v25.mjs"`：同样检查V25/四索引存在、事务内撤索引/ROLLBACK、finally只复位数据，after读取 overview-candidate.sql 重放弃候选。9.5通用 sql-replay-v25.mjs 采保留的原概览SQL，不能将其after充作弃候选。这两个重放变体均仅作语法核对，未再次运行，不新增测量结论。专用脚本SHA-256：`152782c69aa5db3c1ea6ab8e99b5738db2e8c7a898f2cbca65d5febff1a34b1d`。

最终范围自查：`git -c core.quotepath=false status --porcelain` 恰为9.1列出的6文件；其他原有Mapper XML与文档均未改动；`git diff --check`通过。以保存的31473字节前缀比对前八节，逐字节一致；V23工作树规范化blob与HEAD相等。命令和文件哈希在 TEMP/jiyu28/final-scope-after-proof.json，dev/HEAD/origin/dev仍为f769f5f6f7c428cecdba44b9e5d6f722f5a6719d，未提交/推送。
