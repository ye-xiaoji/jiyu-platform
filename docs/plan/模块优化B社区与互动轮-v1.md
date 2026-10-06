# 模块优化 B：社区与互动轮 v1

日期：2026-10-06。路线图 2-7（旧编号 2-6）。执行基点 dev / `0dafdfae5ffc70315e36192bca6aba2b6b721cc4`，开始时 HEAD == origin/dev、工作区干净。本轮未提交、未推送，等待审批。

## 一、范围、文件清单与推荐阅读顺序

只优化社区查询与 POST/ARTICLE 互动一致性；不修改 API 契约、前端、prototypes、packages、依赖、V23 或商品/订单业务。没有新增 review、ADR 或其他计划文档。

| 类型 | 完整路径 | 用途 |
| --- | --- | --- |
| 新增 | app/backend/scripts/perf/measure-interaction-consistency.mjs | API 延迟、32 并发互动、隐藏父评论过滤测量；硬编码 jiyu_test、finally 复位、无认证秘密输出 |
| 新增 | app/backend/src/main/resources/db/migration/V24__add_community_page_indexes.sql | 4 条真实查询已验证索引及中文说明 |
| 修改 | app/backend/src/main/resources/mapper/community/PostMapper.xml | 无作者筛选的 hot/recommended 一次汇总可见评论；latest/作者过滤保留旧 SQL |
| 修改 | app/backend/src/main/java/com/jiyu/interaction/application/InteractionService.java | POST/ARTICLE toggle 事务内取得同用户同目标锁；PRODUCT 收藏路径不变 |
| 修改 | app/backend/src/main/java/com/jiyu/interaction/infrastructure/persistence/ContentLikeMapper.java | PostgreSQL 事务 advisory lock |
| 修改 | app/backend/src/main/java/com/jiyu/interaction/infrastructure/persistence/FavoriteMapper.java | 收藏事务 advisory lock |
| 修改 | app/backend/src/test/java/com/jiyu/interaction/InteractionIntegrationTest.java | 32/33 次 POST/ARTICLE 点赞/收藏并发回归及提交夹具清理 |
| 新增 | docs/plan/模块优化B社区与互动轮-v1.md | 本记录 |

推荐阅读：本记录第三节真实 SQL 差异 → 第四节指标卡与原始样本 → V24 / PostMapper.xml → InteractionService 与两个关系 Mapper → 并发集成测试 → 测量脚本 → 第六节门禁与限制。

证据目录：`C:/Users/a123/AppData/Local/Temp/jiyu27`（下文 `$artifact`）。原始 JSON 保留所有轮次、原始请求耗时、EXPLAIN JSON/BUFFERS 和失败样本；不是仓库交付文件。

## 二、第 0 阶段复测与测量纪律

PostgreSQL 18.6，固定 jiyu_test。沿用审批协议：只以 100k 三轮中位数相对旧基线的双向 2 倍判断漂移；1k/10k 不作停止依据。测量、SQL 受控实验、构建严格串行；测量前 `check-load.ps1` 采样进程 CPU 2 秒，非 PowerShell 进程超过 0.5 CPU 秒则等待重试，保留每次日志。没有终止用户进程。三次原脚本 before/after 均自动复位成功。

| 简化查询 | 档位 | before 三轮 ms（不剔除） | 中位数 ms | 逐轮扫描节点与行数 | 与旧 100k 比例/判定 |
| --- | --- | --- | --- | --- | --- |
| posts-score | 1000 | 0.396 / 0.627 / 0.735 | 0.627 | Seq Scan post: 1000.000（Loops=1）<br>Seq Scan post: 1000.000（Loops=1）<br>Seq Scan post: 1000.000（Loops=1） | 非停止依据 |
| posts-score | 10000 | 3.493 / 2.598 / 2.833 | 2.833 | Seq Scan post: 10000.000（Loops=1）<br>Seq Scan post: 10000.000（Loops=1）<br>Seq Scan post: 10000.000（Loops=1） | 非停止依据 |
| posts-score | 100000 | 39.155 / 38.108 / 34.344 | 38.108 | Seq Scan post: 100000.000（Loops=1）<br>Seq Scan post: 100000.000（Loops=1）<br>Seq Scan post: 100000.000（Loops=1） | 0.776；无漂移 |
| comments-page | 1000 | 0.365 / 0.582 / 0.632 | 0.582 | Seq Scan comment: 1000.000（Loops=1）<br>Seq Scan comment: 1000.000（Loops=1）<br>Seq Scan comment: 1000.000（Loops=1） | 非停止依据 |
| comments-page | 10000 | 2.671 / 2.418 / 2.441 | 2.441 | Seq Scan comment: 10000.000（Loops=1）<br>Seq Scan comment: 10000.000（Loops=1）<br>Seq Scan comment: 10000.000（Loops=1） | 非停止依据 |
| comments-page | 100000 | 151.160 / 147.793 / 97.783 | 147.793 | Seq Scan comment: 100000.000（Loops=2）<br>Seq Scan comment: 100000.000（Loops=2）<br>Seq Scan comment: 100000.000（Loops=2） | 0.761；无漂移 |
| articles-page | 1000 | 0.565 / 0.401 / 0.435 | 0.435 | Seq Scan article: 1000.000（Loops=1）<br>Seq Scan article: 1000.000（Loops=1）<br>Seq Scan article: 1000.000（Loops=1） | 非停止依据 |
| articles-page | 10000 | 3.847 / 2.997 / 2.864 | 2.997 | Seq Scan article: 10000.000（Loops=1）<br>Seq Scan article: 10000.000（Loops=1）<br>Seq Scan article: 10000.000（Loops=1） | 非停止依据 |
| articles-page | 100000 | 34.669 / 43.547 / 27.330 | 34.669 | Seq Scan article: 100000.000（Loops=1）<br>Seq Scan article: 100000.000（Loops=1）<br>Seq Scan article: 100000.000（Loops=1） | 0.613；无漂移 |

离散样本全部保留：comments-page 100k 第三轮 97.783ms，articles-page 100k 三轮 34.669/43.547/27.330ms；未剔除低值或高值。100k 三项比例均在 [0.5,2] 内，允许继续。

以下为同一原脚本改造后补采三轮；它不含 ANALYZE，不能用来冒充真实 Mapper 索引收益：

| 查询 | 档位 | after 三轮 ms | before → after 中位数 ms | 逐轮 after 扫描节点/行数 |
| --- | --- | --- | --- | --- |
| posts-score | 1000 | 0.595 / 0.317 / 0.362 | 0.627 → 0.362 | Seq Scan post: 1000.000（Loops=1）<br>Seq Scan post: 1000.000（Loops=1）<br>Seq Scan post: 1000.000（Loops=1） |
| posts-score | 10000 | 2.739 / 2.173 / 2.113 | 2.833 → 2.173 | Seq Scan post: 10000.000（Loops=1）<br>Seq Scan post: 10000.000（Loops=1）<br>Seq Scan post: 10000.000（Loops=1） |
| posts-score | 100000 | 25.384 / 26.286 / 26.024 | 38.108 → 26.024 | Seq Scan post: 100000.000（Loops=1）<br>Seq Scan post: 100000.000（Loops=1）<br>Seq Scan post: 100000.000（Loops=1） |
| comments-page | 1000 | 0.046 / 0.061 / 0.045 | 0.582 → 0.046 | Index Scan idx_comment_created_id: 20.000（Loops=1）<br>Index Scan idx_comment_created_id: 20.000（Loops=1）<br>Index Scan idx_comment_created_id: 20.000（Loops=1） |
| comments-page | 10000 | 0.032 / 0.031 / 0.031 | 2.441 → 0.031 | Index Scan idx_comment_created_id: 20.000（Loops=1）<br>Index Scan idx_comment_created_id: 20.000（Loops=1）<br>Index Scan idx_comment_created_id: 20.000（Loops=1） |
| comments-page | 100000 | 0.066 / 0.093 / 0.076 | 147.793 → 0.076 | Index Scan idx_comment_created_id: 20.000（Loops=1）<br>Index Scan idx_comment_created_id: 20.000（Loops=1）<br>Index Scan idx_comment_created_id: 20.000（Loops=1） |
| articles-page | 1000 | 0.616 / 0.327 / 0.372 | 0.435 → 0.372 | Seq Scan article: 1000.000（Loops=1）<br>Seq Scan article: 1000.000（Loops=1）<br>Seq Scan article: 1000.000（Loops=1） |
| articles-page | 10000 | 2.766 / 2.420 / 2.266 | 2.997 → 2.420 | Seq Scan article: 10000.000（Loops=1）<br>Seq Scan article: 10000.000（Loops=1）<br>Seq Scan article: 10000.000（Loops=1） |
| articles-page | 100000 | 25.719 / 34.584 / 26.042 | 34.669 → 26.042 | Seq Scan article: 100000.000（Loops=1）<br>Seq Scan article: 100000.000（Loops=1）<br>Seq Scan article: 100000.000（Loops=1） |
| posts-latest | 1000 | 0.531 / 0.372 / 0.305 | 0.069 → 0.372 | Seq Scan post: 1000.000（Loops=1）<br>Seq Scan post: 1000.000（Loops=1）<br>Seq Scan post: 1000.000（Loops=1） |
| posts-latest | 10000 | 2.186 / 2.006 / 1.952 | 0.064 → 2.006 | Seq Scan post: 10000.000（Loops=1）<br>Seq Scan post: 10000.000（Loops=1）<br>Seq Scan post: 10000.000（Loops=1） |
| posts-latest | 100000 | 27.130 / 21.140 / 23.911 | 0.138 → 23.911 | Seq Scan post: 100000.000（Loops=1）<br>Seq Scan post: 100000.000（Loops=1）<br>Seq Scan post: 100000.000（Loops=1） |

重要限制：这组 after 中 posts-latest 与 articles-page 在 100k 退为 Seq Scan（扫描 100000 行），计划估算仅 1 行。脚本不主动 ANALYZE，连续 TRUNCATE/小夹具/规模种子后的统计信息不代表当前 100k 数据；保留全部退化样本，不宣称简化文章收益或 latest 提速。下述同一数据、主动 ANALYZE、事务内撤 V24 索引的真实 SQL 对照中 latest 始终命中既有 idx_post_created_at，0.046 → 0.054ms；未修改其 SQL 或索引。生产数据统计信息、选择率与冷热缓存不同，须另行观测。

## 三、真实 SQL 与简化基线差异

核对来源：`app/backend/src/main/resources/mapper/community/PostMapper.xml`、`CommentMapper.xml`；`app/backend/src/main/java/com/jiyu/community/application/CommunityService.java`、`AdminContentService.java`；对应 PostMapper/CommentMapper/ArticleMapper 接口与 QueryWrapper。下面仅写社区内容管理查询，不扩展 2-8 权限优化。

| 路径 | 真实查询形态 | 简化基线遗漏/不同 |
| --- | --- | --- |
| 动态 latest | VISIBLE，可选 user_id；p.*，created_at DESC；既有 idx_post_created_at | 基线只取 id |
| 动态 recommended | like_count + favorite_count*2 + 可见 POST 评论数*3；score DESC, created_at DESC；可选作者 | 简化 score 不计评论，无作者；不是实际互动分 |
| 动态 hot | 同完整评分；若存在近 7 天可见帖（同作者条件），旧帖分组在后；再 score/date | 简化无 7 天规则和评论相关计数 |
| 公开评论 | target_type/target_id/VISIBLE，排除隐藏父评论的可见子评论；created_at ASC,id ASC | 简化为全局 VISIBLE，created_at DESC，不筛目标/父评论 |
| 我的评论 | user_id，LEFT JOIN post/article 获取目标标题并校验目标存在；自己的隐藏评论仍可见；日期/id 顺序 | 简化无 JOIN/用户/目标存在性 |
| 管理端评论 | 可选 visibility_status；created_at DESC,id DESC，完整行 | 全局日期分页相似，但有 id 次排序和状态条件 |
| 公开文章 | VISIBLE，可选 category/user_id；完整 DO，created_at DESC | 简化只投影 id/title，无 category/user_id |
| 管理端文章 | 可选 visibility_status；created_at DESC,id DESC，完整行 | 简化无 id 次排序/可选状态 |
| 管理端动态 | 可选 visibility_status，created_at DESC,id DESC | 不是 hot/recommended；保留既有 created_at 索引 |

分页总数由分页插件另取；作者信息由服务逐项查询，点赞/收藏标记另作批量关系查询。没有把这些服务调用写成主列表 SQL 的 JOIN。真实查询验证包含公开/作者/分类/管理端状态筛选与我的评论，详见第五节 20 组查询。

原互动实现在同一事务内 insert-on-conflict/delete 关系和原子增减计数（GREATEST 防负数）。唯一约束避免重复关系，仍不能保证同用户并发 toggle 的每次状态翻转都发生。toggle 的既有语义是每次翻转，不是带请求键的重放 setter；本轮不改变 API。

## 四、指标卡

下面 SQL 时间为 Execution Time，全部三轮见第五节。扫描行数采用 `(Actual Rows + Rows Removed by Filter) × Actual Loops`，按扫描节点分别报告，不把父子节点求和为去重业务行数；并行节点也按 Loops 计算。未过滤节点的 removed 视为 0，未执行子计划 Loops=0。

## 指标卡：社区-动态互动分排序

- 问题现象：真实 hot/recommended 每条候选帖单独计数评论，100k 次相关子查询。
- 基线：简化 100k 复测 38.108ms（旧 49.139ms，无漂移）；真实受控 hot 601.514ms、recommended 479.238ms，帖子扫描 100000，评论索引子查询 Loops=100000。两组口径不可互换。
- 目标：消除全站排序每帖重复计数，保持评分、7 天分组、可见性、作者筛选、完整结果与总数；本轮对实测时间下降至少 25% 作执行判据，不增订所有者 SLA。
- 手段：先验证静态分索引不足，再将无作者的全站评分评论数 GROUP BY target_id 一次汇总 LEFT JOIN；作者筛选与 latest SQL 保留原形态。
- 实测：hot 601.514 → 240.471ms（下降 60.022%）；recommended 479.238 → 231.291ms（下降 51.738%）。after post Seq Scan 100000；评论聚合 Seq Scan 节点 100000 × 2 Loops = 200000 次扫描访问，因计划聚合被并行外侧重复执行，并不是只读 100k 一遍；消除了 100k 次相关索引计数。27 组分页完整行/总数等价，另有 27 组去 LIMIT 全量有序完整行摘要对照（无并列键夹具）通过。
- 副作用：聚合与全站排序仍是随数据增长的工作量；没有达到“仅索引消除互动分全表扫描”。作者过滤在稀疏数据上的收益未声明；小夹具 API 未提速。
- 结论：实测达标（重复计数消除和上述执行判据）；剩余线性排序另记限制。
- 复现命令：第五/七节 `node $artifact/sql-community.mjs --final`、`node $artifact/sql-equivalence-full.mjs --final`。

## 指标卡：社区-静态互动分索引候选

- 问题现象：简化评分看似可建表达式索引，但真实评分还含动态评论数。
- 基线：候选实验真实 hot 428.965ms、recommended 287.851ms。
- 目标：只靠索引服务真实评分并消除全表扫描。
- 手段：临时 idx_post_visible_base_score，(like_count+favorite_count*2 DESC,created_at DESC) WHERE VISIBLE；同时 EXPLAIN 简化与真实查询。
- 实测：简化 177.826 → 0.075ms，真实 hot 428.965 → 494.477ms、recommended 287.851 → 303.094ms，仍有 100k 评论相关计数。三轮全部在 sql-candidate.json，不用简化命中冒充真实收益。
- 副作用：额外互动写入索引维护且无真实收益；候选实验 finally 删除。V24 不含该索引，无死迁移。
- 结论：如实放弃（真实排序键不同且真实查询无收益）。
- 复现命令：候选需独立 V23 的 jiyu_test 快照，运行 $artifact/sql-candidate-source.mjs；不要在已迁移库直接回退 Flyway。当前 V24 可以用第七节受控撤索引方法另做临时表达式候选，不能伪称原候选字节未变化。

## 指标卡：社区-评论分页

- 问题现象：管理端全局倒序扫描排序；公开热点评论需要目标/可见性/正序，隐藏父评论子计划需要排除隐藏父 id。均匀每帖 1 评论的公开查询原本已快。
- 基线：简化 100k 147.793ms（旧 194.233ms，无漂移）。真实管理端 121.290ms；均匀公开 0.038ms；100k 评论同目标 233.354ms；5001 目标评论且隐藏父/可见回复夹具 15.811ms。
- 目标：全局/热点真实分页进入有序索引 + Limit，隐藏父子过滤正确，返回顺序/总数不变。
- 手段：V24 三条 comment 索引，保留真实 SQL。
- 实测：管理端 121.290 → 0.055ms（100000 Seq Scan → idx_comment_created_id 20）；同目标 233.354 → 0.116ms（并行 Seq Scan 约 100000 → 全局时间索引反向 20）；隐藏父回复 15.811 → 0.564ms（目标 Bitmap Heap 5001、旧 bitmap 索引 TID 106839、隐藏 Seq 100000 → idx_comment_visible_target_created 39、idx_comment_hidden_id Index Only 1，后者 Loops=1 实际执行）。隐藏回复正确过滤，总数 2501 一致；旧 bitmap TID 包括更新夹具的 MVCC 条目，不把 106839 写成存活评论数。公开均匀 0.038 → 0.076ms，未宣称其提速；我的评论 99.987 → 0.111ms，已有目标 JOIN 完整行对照通过。
- 副作用：3 索引写入/空间开销；部分候选最初均匀父 id 全空，隐藏父子计划 Loops=0，随后补充热点父回复夹具取得实际执行证据；同目标密集夹具由规划器选择全局时间索引反向，并不冒称它命中目标索引。
- 结论：实测达标（真实热点、管理列表、过滤正确性）；不声明所有数据分布必选相同索引。
- 复现命令：`node $artifact/sql-community.mjs --final`、新测量脚本 --mode=consistency。

## 指标卡：社区-文章分页

- 问题现象：公开与管理端全局时间分页 Seq Scan + Sort，分类已有索引。
- 基线：简化 100k 34.669ms（旧 56.596ms，无漂移）；真实公开 121.964ms、管理端 128.886ms、分类 0.032ms。
- 目标：真实全局列表命中有序索引 + Limit，分类/作者/管理状态与返回完整行、总数不变。
- 手段：idx_article_created_id(created_at DESC,id DESC)，既有 category/created_at 索引保留。
- 实测：公开 121.964 → 0.068ms（Seq 100000 → Index Scan 12）；管理 128.886 → 0.056ms（Seq 100000 → Index Scan 20）；作者 118.401 → 0.062ms；分类 0.032 → 0.062ms（本均匀夹具同分类，规划器改选全局索引 12，属于亚毫秒计划交叉，无分类提速声明）。简化原脚本 after 未 ANALYZE 的 Seq Scan 样本保留于第二节。
- 副作用：新增时间索引写入/空间成本；稀疏类别/作者、高 offset 未额外取材。
- 结论：实测达标（ANALYZE 同数据真实全局查询）；未把无 ANALYZE 的简化 after 当作达标证据。
- 复现命令：受控 SQL 最终脚本及指定 Community/AdminContentIntegrationTest。

## 指标卡：互动-计数一致性

- 问题现象：计数字段与关系行本来同事务保持一致，但并发 insert-conflict 后多个 delete 可能丢一次 toggle。
- 基线：32 并发 × 3 轮 × 3 批 × POST/ARTICLE × 5 场景 = 90 组、2880 请求，2880 成功/0 失败；字段/关系差额全为 0、重复行 0，但 ARTICLE 同用户连续收藏第 1 轮第 3 批发生 1 组丢失：32 次成功后预期 0，实际 favoriteCount=favoriteRows=1。
- 目标：字段 == 关系数、重复 0、每次成功 toggle 翻转不丢失；32 连续翻转从未设置状态回到 0，混合 16 原点赞 + 16 未点赞终态 16。
- 手段：同用户/操作类型/目标 PostgreSQL advisory 事务锁；已用数据库能力，无新中间件。点赞/收藏用不同命名空间，PRODUCT 收藏不加锁。哈希碰撞只增加等待；事务提交/回滚自动释放。
- 实测：after 90 组、2880 成功/0 失败；字段/关系差额 0，重复行 0，丢失/终态错误 0。POST/ARTICLE 隐藏父/可见回复过滤共 6 组，before/after 均通过。并发回归覆盖 32/33 次、两目标、两操作。下表每行 9 组 × 32 = 288 请求；延迟为 9 组 p50/p95 的中位数，不是合并百分位。
- 副作用：同用户热目标串行带来 p95 等待成本（下表完整披露），没有延迟达标声明；有限样本不能证明无限并发下绝无错误。
- 结论：实测达标（计数和状态翻转一致性）。
- 复现命令：第七节新脚本 --mode=all；InteractionIntegrationTest。

| 目标 | 场景 | 终态计数 | 成功/失败 before → after | 丢失组数 before → after | 组 p50/p95 中位数 ms before → after |
| --- | --- | --- | --- | --- | --- |
| POST | multi-user-like | 32 | 288/0 → 288/0 | 0 → 0 | 18.856 / 33.137 → 28.418 / 40.341 |
| POST | same-user-burst-like | 0 | 288/0 → 288/0 | 0 → 0 | 11.955 / 17.213 → 44.690 / 86.481 |
| POST | mixed-like-cancel | 16 | 288/0 → 288/0 | 0 → 0 | 20.087 / 30.327 → 24.507 / 34.426 |
| POST | multi-user-favorite | 32 | 288/0 → 288/0 | 0 → 0 | 19.492 / 30.584 → 31.310 / 38.774 |
| POST | same-user-burst-favorite | 0 | 288/0 → 288/0 | 0 → 0 | 17.321 / 21.247 → 57.279 / 96.767 |
| ARTICLE | multi-user-like | 32 | 288/0 → 288/0 | 0 → 0 | 17.681 / 27.860 → 28.759 / 37.742 |
| ARTICLE | same-user-burst-like | 0 | 288/0 → 288/0 | 0 → 0 | 14.529 / 18.438 → 49.243 / 90.795 |
| ARTICLE | mixed-like-cancel | 16 | 288/0 → 288/0 | 0 → 0 | 16.490 / 23.665 → 25.635 / 33.586 |
| ARTICLE | multi-user-favorite | 32 | 288/0 → 288/0 | 0 → 0 | 17.140 / 30.498 → 24.691 / 33.428 |
| ARTICLE | same-user-burst-favorite | 0 | 288/0 → 288/0 | 1 → 0 | 11.423 / 15.899 → 49.533 / 90.862 |

每轮每场景明细（每项聚合该轮 3 批成功/失败；p50/p95 为 3 批中位数）：

| 目标/场景 | 轮 | before 成功/失败；p50/p95 | after 成功/失败；p50/p95 | after 计数/实际行；差额/重复 |
| --- | --- | --- | --- | --- |
| POST/multi-user-like | 1 | 96/0；38.012 / 67.482 | 96/0；34.500 / 55.464 | 32/32；0/0; 32/32；0/0; 32/32；0/0 |
| POST/multi-user-like | 2 | 96/0；17.483 / 33.137 | 96/0；36.050 / 37.990 | 32/32；0/0; 32/32；0/0; 32/32；0/0 |
| POST/multi-user-like | 3 | 96/0；18.856 / 31.693 | 96/0；26.198 / 31.834 | 32/32；0/0; 32/32；0/0; 32/32；0/0 |
| POST/same-user-burst-like | 1 | 96/0；11.836 / 17.461 | 96/0；69.152 / 114.889 | 0/0；0/0; 0/0；0/0; 0/0；0/0 |
| POST/same-user-burst-like | 2 | 96/0；13.987 / 17.213 | 96/0；41.286 / 66.662 | 0/0；0/0; 0/0；0/0; 0/0；0/0 |
| POST/same-user-burst-like | 3 | 96/0；11.955 / 17.141 | 96/0；44.690 / 86.481 | 0/0；0/0; 0/0；0/0; 0/0；0/0 |
| POST/mixed-like-cancel | 1 | 96/0；13.664 / 20.983 | 96/0；33.111 / 37.960 | 16/16；0/0; 16/16；0/0; 16/16；0/0 |
| POST/mixed-like-cancel | 2 | 96/0；20.829 / 31.633 | 96/0；19.377 / 29.109 | 16/16；0/0; 16/16；0/0; 16/16；0/0 |
| POST/mixed-like-cancel | 3 | 96/0；20.087 / 30.327 | 96/0；23.344 / 33.432 | 16/16；0/0; 16/16；0/0; 16/16；0/0 |
| POST/multi-user-favorite | 1 | 96/0；24.806 / 36.853 | 96/0；39.524 / 43.926 | 32/32；0/0; 32/32；0/0; 32/32；0/0 |
| POST/multi-user-favorite | 2 | 96/0；18.899 / 28.408 | 96/0；21.605 / 29.602 | 32/32；0/0; 32/32；0/0; 32/32；0/0 |
| POST/multi-user-favorite | 3 | 96/0；19.492 / 30.584 | 96/0；31.310 / 38.774 | 32/32；0/0; 32/32；0/0; 32/32；0/0 |
| POST/same-user-burst-favorite | 1 | 96/0；15.956 / 21.586 | 96/0；60.714 / 105.537 | 0/0；0/0; 0/0；0/0; 0/0；0/0 |
| POST/same-user-burst-favorite | 2 | 96/0；17.321 / 20.411 | 96/0；48.098 / 87.228 | 0/0；0/0; 0/0；0/0; 0/0；0/0 |
| POST/same-user-burst-favorite | 3 | 96/0；18.305 / 21.247 | 96/0；56.947 / 96.767 | 0/0；0/0; 0/0；0/0; 0/0；0/0 |
| ARTICLE/multi-user-like | 1 | 96/0；19.984 / 27.860 | 96/0；31.871 / 38.751 | 32/32；0/0; 32/32；0/0; 32/32；0/0 |
| ARTICLE/multi-user-like | 2 | 96/0；17.681 / 28.099 | 96/0；25.365 / 35.244 | 32/32；0/0; 32/32；0/0; 32/32；0/0 |
| ARTICLE/multi-user-like | 3 | 96/0；14.730 / 23.034 | 96/0；32.222 / 43.527 | 32/32；0/0; 32/32；0/0; 32/32；0/0 |
| ARTICLE/same-user-burst-like | 1 | 96/0；14.870 / 21.238 | 96/0；56.536 / 101.247 | 0/0；0/0; 0/0；0/0; 0/0；0/0 |
| ARTICLE/same-user-burst-like | 2 | 96/0；14.529 / 18.438 | 96/0；49.243 / 90.795 | 0/0；0/0; 0/0；0/0; 0/0；0/0 |
| ARTICLE/same-user-burst-like | 3 | 96/0；10.508 / 15.127 | 96/0；40.157 / 68.261 | 0/0；0/0; 0/0；0/0; 0/0；0/0 |
| ARTICLE/mixed-like-cancel | 1 | 96/0；17.546 / 29.215 | 96/0；25.635 / 37.403 | 16/16；0/0; 16/16；0/0; 16/16；0/0 |
| ARTICLE/mixed-like-cancel | 2 | 96/0；16.872 / 25.084 | 96/0；28.340 / 33.586 | 16/16；0/0; 16/16；0/0; 16/16；0/0 |
| ARTICLE/mixed-like-cancel | 3 | 96/0；12.859 / 21.780 | 96/0；24.654 / 32.310 | 16/16；0/0; 16/16；0/0; 16/16；0/0 |
| ARTICLE/multi-user-favorite | 1 | 96/0；17.140 / 30.498 | 96/0；24.691 / 34.295 | 32/32；0/0; 32/32；0/0; 32/32；0/0 |
| ARTICLE/multi-user-favorite | 2 | 96/0；18.078 / 32.212 | 96/0；26.529 / 29.199 | 32/32；0/0; 32/32；0/0; 32/32；0/0 |
| ARTICLE/multi-user-favorite | 3 | 96/0；13.125 / 22.940 | 96/0；21.472 / 29.687 | 32/32；0/0; 32/32；0/0; 32/32；0/0 |
| ARTICLE/same-user-burst-favorite | 1 | 96/0；13.187 / 17.295 | 96/0；51.341 / 92.460 | 0/0；0/0; 0/0；0/0; 0/0；0/0 |
| ARTICLE/same-user-burst-favorite | 2 | 96/0；8.913 / 12.699 | 96/0；37.360 / 69.703 | 0/0；0/0; 0/0；0/0; 0/0；0/0 |
| ARTICLE/same-user-burst-favorite | 3 | 96/0；11.423 / 15.899 | 96/0；40.890 / 66.838 | 0/0；0/0; 0/0；0/0; 0/0；0/0 |

## 指标卡：互动-业务 API 延迟观测

- 问题现象：原报告 API 留白，本轮先补真实普通用户注册/登录后的 6 GET 路由样本。
- 基线：before 每路由 3 轮，每轮预热 100 + 正式 50；每阶段 900 正式请求；单用户、1 动态/1 文章小夹具，与 100k SQL 不能等同。
- 目标：补齐 p50/p95/max、无删样本；没有产品 API SLA，不将 SQL 提升推导成 HTTP 提升。
- 手段：相同脚本/参数与独立后端 18092，改前改后分别重启隔离实例；Node fetch 从发出到解析响应，nearest-rank 百分位。
- 实测：before/after 正式请求均 900/900 HTTP200+OK；下表完整三轮。latest p95 中位数 9.727 → 13.430ms，hot 14.702 → 18.970ms，recommended 7.504 → 11.088ms，文章列表 9.210 → 10.429ms；整体没有改善。hot after 第 2 轮 max 68.729ms 也保留。
- 副作用：该小样本含框架/连接/JIT/宿主调度耗时，不适合隔离 SQL 收益；未证明延迟回退的唯一根因，也未追加跨范围服务/缓存改动。
- 结论：如实放弃（独立 API 提速声明：实测没有收益；延迟观测已交付）。
- 复现命令：第七节脚本 --mode=api 或 --mode=all。

| 路由 | 轮 | before p50/p95/max ms | after p50/p95/max ms |
| --- | --- | --- | --- |
| /api/posts?page=1&size=12&sort=latest | 1 | 7.234 / 9.727 / 10.715 | 9.993 / 22.459 / 27.056 |
| /api/posts?page=1&size=12&sort=latest | 2 | 7.613 / 9.485 / 11.305 | 9.452 / 13.430 / 33.845 |
| /api/posts?page=1&size=12&sort=latest | 3 | 5.677 / 10.210 / 15.317 | 8.616 / 9.792 / 14.082 |
| /api/posts?page=1&size=12&sort=hot | 1 | 11.180 / 14.702 / 21.039 | 10.569 / 18.970 / 30.847 |
| /api/posts?page=1&size=12&sort=hot | 2 | 9.845 / 15.154 / 44.499 | 11.601 / 16.329 / 68.729 |
| /api/posts?page=1&size=12&sort=hot | 3 | 6.237 / 8.008 / 14.553 | 13.416 / 21.089 / 31.734 |
| /api/posts?page=1&size=12&sort=recommended | 1 | 5.042 / 6.906 / 13.797 | 9.933 / 11.088 / 26.267 |
| /api/posts?page=1&size=12&sort=recommended | 2 | 6.067 / 7.504 / 8.045 | 9.315 / 10.696 / 22.627 |
| /api/posts?page=1&size=12&sort=recommended | 3 | 5.112 / 7.866 / 8.717 | 9.778 / 11.338 / 12.575 |
| /api/posts/1 | 1 | 7.419 / 8.926 / 10.292 | 7.737 / 10.356 / 13.215 |
| /api/posts/1 | 2 | 6.715 / 7.724 / 8.171 | 7.966 / 8.547 / 9.432 |
| /api/posts/1 | 3 | 5.628 / 6.936 / 7.184 | 7.990 / 11.049 / 15.281 |
| /api/articles?page=1&size=12 | 1 | 6.010 / 7.929 / 9.637 | 8.510 / 10.429 / 14.840 |
| /api/articles?page=1&size=12 | 2 | 8.368 / 9.210 / 15.984 | 8.339 / 9.930 / 20.855 |
| /api/articles?page=1&size=12 | 3 | 8.540 / 9.212 / 19.066 | 8.477 / 13.663 / 24.756 |
| /api/articles/1 | 1 | 6.172 / 7.812 / 17.607 | 6.944 / 9.510 / 18.600 |
| /api/articles/1 | 2 | 5.974 / 7.277 / 12.426 | 6.979 / 8.645 / 13.325 |
| /api/articles/1 | 3 | 5.106 / 6.640 / 7.037 | 7.043 / 9.301 / 19.139 |

## 指标卡：缓存-评估结论

- 问题现象：候选范围包含缓存，但只有真实瓶颈与穷尽无依赖方案后才进入 D3。
- 基线：真实 hot/recommended 601.514/479.238ms，管理评论/公开文章 121.290/121.964ms；小夹具 API p95 见上卡。
- 目标：核对 D3 四条件，不自行引入 Redis 缓存/依赖。
- 手段：先索引、聚合 SQL、事务内一致性修复；结合实测逐项评估。
- 实测：上述 SQL 已改善到 240.471/231.291ms、0.055/0.068ms；同用户正确性有等待成本，API 小夹具未提速，但尚未证明它由可缓存 SQL 所致。
- 副作用：动态互动缓存另需一致性/失效/回退与运维成本，未执行缓存前后测量，也未穷尽无依赖手段。
- 结论：如实放弃（D3 准入条件未满足；未引入缓存、未新建 ADR）。
- 复现命令：依照 SQL 与 API 卡复跑；本卡没有虚构缓存 after 数字。

## 五、SQL 三轮完整对照、等价断言与 V24

`sql-community.mjs --final`：复用原脚本 100k 种子，ANALYZE 三张社区表；before 在同一连接事务内临时 DROP V24 索引、执行旧 PostMapper SQL，ROLLBACK 恢复；after 当前 Mapper + V24。每查询三轮 EXPLAIN (ANALYZE, BUFFERS, FORMAT JSON)，包含简化和真实查询。两阶段数据不变，不使用禁用 Seq Scan 等强制规划器选项。以下扫描取第 2 轮；全部逐轮 plan/BUFFERS 在 sql-final.json。简化原脚本与本受控脚本的统计信息协议不同，不合并为一组 before/after。

| 查询 | before 三轮 ms | after 三轮 ms | 中位数 ms | 扫描节点/行数 before → after |
| --- | --- | --- | --- | --- |
| legacy-posts-latest | 0.101 / 0.039 / 0.042 | 0.051 / 0.049 / 0.047 | 0.042 → 0.049 | Index Scan idx_post_created_at: 12.000（Loops=1） → Index Scan idx_post_created_at: 12.000（Loops=1） |
| legacy-posts-score | 148.574 / 134.974 / 173.469 | 98.976 / 97.322 / 82.959 | 148.574 → 97.322 | Seq Scan post: 100000.000（Loops=2） → Seq Scan post: 100000.000（Loops=2） |
| legacy-articles-page | 151.810 / 161.715 / 144.006 | 0.083 / 0.049 / 0.061 | 151.810 → 0.061 | Seq Scan article: 100000.000（Loops=2） → Index Scan idx_article_created_id: 12.000（Loops=1） |
| legacy-comments-page | 141.575 / 143.243 / 146.388 | 0.083 / 0.053 / 0.054 | 143.243 → 0.054 | Seq Scan comment: 100000.000（Loops=2） → Index Scan idx_comment_created_id: 20.000（Loops=1） |
| posts-latest | 0.096 / 0.043 / 0.046 | 0.054 / 0.057 / 0.053 | 0.046 → 0.054 | Index Scan idx_post_created_at: 12.000（Loops=1） → Index Scan idx_post_created_at: 12.000（Loops=1） |
| posts-hot | 601.514 / 467.372 / 651.388 | 240.471 / 251.323 / 224.271 | 601.514 → 240.471 | Seq Scan post: 1.000（Loops=1）; Seq Scan post: 100000.000（Loops=2）; Index Scan idx_comment_target: 100000.000（Loops=100000） → Seq Scan post: 1.000（Loops=1）; Seq Scan post: 100000.000（Loops=2）; Seq Scan comment: 200000.000（Loops=2） |
| posts-recommended | 532.194 / 479.238 / 470.318 | 231.291 / 252.540 / 227.749 | 479.238 → 231.291 | Seq Scan post: 100000.000（Loops=1）; Index Scan idx_comment_target: 100000.000（Loops=100000） → Seq Scan post: 100000.000（Loops=2）; Seq Scan comment: 200000.000（Loops=2） |
| posts-author-hot | 646.733 / 620.230 / 679.800 | 500.132 / 495.945 / 571.374 | 646.733 → 500.132 | Seq Scan post: 1.000（Loops=1）; Seq Scan post: 100000.000（Loops=2）; Index Scan idx_comment_target: 100000.000（Loops=100000） → Seq Scan post: 1.000（Loops=1）; Seq Scan post: 100000.000（Loops=2）; Index Only Scan idx_comment_visible_target_created: 100000.000（Loops=100000） |
| posts-author-recommended | 495.029 / 472.445 / 468.101 | 475.438 / 461.144 / 421.978 | 472.445 → 461.144 | Seq Scan post: 100000.000（Loops=1）; Index Scan idx_comment_target: 100000.000（Loops=100000） → Seq Scan post: 100000.000（Loops=1）; Index Only Scan idx_comment_visible_target_created: 100000.000（Loops=100000） |
| posts-admin | 0.052 / 0.035 / 0.029 | 0.190 / 0.201 / 0.232 | 0.035 → 0.201 | Index Scan idx_post_created_at: 21.000（Loops=1） → Index Scan idx_post_created_at: 21.000（Loops=1） |
| posts-admin-visible | 0.029 / 0.027 / 0.025 | 0.102 / 0.196 / 0.181 | 0.027 → 0.181 | Index Scan idx_post_created_at: 21.000（Loops=1） → Index Scan idx_post_created_at: 21.000（Loops=1） |
| articles-public | 121.964 / 135.378 / 120.739 | 0.095 / 0.062 / 0.068 | 121.964 → 0.068 | Seq Scan article: 100000.000（Loops=2） → Index Scan idx_article_created_id: 12.000（Loops=1） |
| articles-category | 0.097 / 0.032 / 0.031 | 0.055 / 0.062 / 0.094 | 0.032 → 0.062 | Index Scan idx_article_category_created: 12.000（Loops=1） → Index Scan idx_article_created_id: 12.000（Loops=1） |
| articles-author | 112.620 / 118.401 / 126.951 | 0.062 / 0.064 / 0.058 | 118.401 → 0.062 | Seq Scan article: 100000.000（Loops=2） → Index Scan idx_article_created_id: 12.000（Loops=1） |
| articles-admin | 121.051 / 134.794 / 128.886 | 0.060 / 0.056 / 0.050 | 128.886 → 0.056 | Seq Scan article: 100000.000（Loops=2） → Index Scan idx_article_created_id: 20.000（Loops=1） |
| articles-admin-visible | 110.066 / 110.715 / 128.768 | 0.057 / 0.050 / 0.047 | 110.715 → 0.050 | Seq Scan article: 100000.000（Loops=2） → Index Scan idx_article_created_id: 20.000（Loops=1） |
| comments-public | 0.053 / 0.038 / 0.033 | 0.092 / 0.075 / 0.076 | 0.038 → 0.076 | Index Scan idx_comment_target: 1.000（Loops=1）; Seq Scan comment: 0.000（Loops=0） → Index Scan idx_comment_visible_target_created: 1.000（Loops=1）; Index Only Scan idx_comment_hidden_id: 0.000（Loops=0） |
| comments-admin | 121.290 / 115.894 / 132.341 | 0.055 / 0.059 / 0.047 | 121.290 → 0.055 | Seq Scan comment: 100000.000（Loops=2） → Index Scan idx_comment_created_id: 20.000（Loops=1） |
| comments-admin-visible | 112.564 / 129.342 / 118.235 | 0.042 / 0.043 / 0.053 | 118.235 → 0.043 | Seq Scan comment: 100000.000（Loops=2） → Index Scan idx_comment_created_id: 20.000（Loops=1） |
| comments-mine | 112.791 / 99.987 / 80.699 | 0.109 / 0.111 / 0.126 | 99.987 → 0.111 | Seq Scan comment: 100000.000（Loops=2）; Index Scan post_pkey: 20.000（Loops=20）; Index Scan article_pkey: 20.000（Loops=20） → Index Scan idx_comment_created_id: 20.000（Loops=1）; Index Scan post_pkey: 20.000（Loops=20）; Index Scan article_pkey: 20.000（Loops=20） |

| 附加评论夹具 | before 三轮 ms | after 三轮 ms | 中位数 ms | 扫描节点/行数 before → after |
| --- | --- | --- | --- | --- |
| comments-public-dense | 229.850 / 233.354 / 278.144 | 0.116 / 0.149 / 0.107 | 233.354 → 0.116 | Seq Scan comment: 99999.990（Loops=3）; Seq Scan comment: 0.000（Loops=0） → Index Scan idx_comment_created_id: 20.000（Loops=1）; Index Only Scan idx_comment_hidden_id: 0.000（Loops=0） |
| comments-replies-hidden-parent | 32.167 / 15.811 / 15.546 | 1.648 / 0.489 / 0.564 | 15.811 → 0.564 | Bitmap Heap Scan comment: 5001.000（Loops=1）; Bitmap Index Scan idx_comment_target: 106839.000（Loops=1）; Seq Scan comment: 100000.000（Loops=1） → Index Scan idx_comment_visible_target_created: 39.000（Loops=1）; Index Only Scan idx_comment_hidden_id: 1.000（Loops=1） |

等价断言：受控脚本 27/27 组分页返回完整行 JSON 顺序与去 LIMIT 总数一致；补充 `sql-equivalence-full.mjs` 去 LIMIT，比对完整行有序串联 MD5 与总数，27/27 组通过（摘要碰撞是验证方法的理论限制）。包括原/新动态 latest/hot/recommended、作者筛选、隐藏帖、可见/隐藏父评论、100k 密集目标、分类/管理端筛选和我的评论 JOIN。

首次补充全量顺序实验在 mixed-posts-hot 失败（记录保留 sql-equivalence-full-ties.*）：夹具将所有旧帖更新成同一 created_at，形成同评分/同时间并列；原 SQL 不含 id 次排序，执行计划变化不能保证这类并列行的相对顺序。本轮不擅自添加 id 改契约。随后仅把实验旧帖日期设置为 30 天前减 id 秒，保留同样旧/新、可见/隐藏、作者/评论关系，消除人为并列，再取得 27 组全量严格顺序一致。真实数据同分同时间并列的相对顺序仍无保证，列入限制；不将失败样本删除或写成通过。

V24 内容（没有静态动态分索引）：

```sql
-- 真实目标评论分页：target_type/target_id + VISIBLE，created_at/id 正序；
-- 从目标全量读取后排序转为有序 Index Scan + Limit；覆盖 parent_id 供可见父评论过滤与计数。
CREATE INDEX idx_comment_visible_target_created
    ON comment (target_type, target_id, created_at, id)
    INCLUDE (parent_id)
    WHERE visibility_status = 'VISIBLE';

-- 用户评论的隐藏父评论 NOT IN 子查询：避免为寻找少量隐藏父评论扫描全部评论。
-- 预期从 Seq Scan 转为只枚举隐藏 id 的 Index Only Scan。
CREATE INDEX idx_comment_hidden_id ON comment (id) WHERE visibility_status = 'HIDDEN';

-- 管理端评论全局时间/id 倒序与旧简化可见评论分页；预期 Index Scan + Limit，避免全表排序。
CREATE INDEX idx_comment_created_id ON comment (created_at DESC, id DESC);

-- 公开文章时间倒序、管理端时间/id 倒序；预期 Index Scan + Limit。
-- 保留既有 category/created_at 索引，不替换其分类范围查询能力。
CREATE INDEX idx_article_created_id ON article (created_at DESC, id DESC);
```

主库只运行一次现有 Flyway migrate（未启动业务服务、未写主库种子）；测试库由 mvn verify 自动迁移。两库最终 `version=24`、`checksum=-1009338683`、`success=true`，脚本 `V24__add_community_page_indexes.sql` 一致。main-migrate.log 记录迁移数量 1、23→24；schema-jiyu.txt/schema-jiyu_test.txt 是只读查询输出。既有迁移包含 V23 均未改写，应用后没有更改 V24 内容。Flyway 提示 PG18.6 新于其已测试 PG17，实际 validate/migrate 成功；未引入依赖升级。

## 六、门禁与浏览器实测

执行 `mvn -q verify`：最终 19 suites / 92 tests，failure=error=skipped=0（verify-final.log、verify-summary.json、verify-TEST-*.xml）。首轮新增并发测试因父测试事务未提交，其他线程看不到夹具而失败；已改为该用例 NOT_SUPPORTED 并显式清理夹具，再完整重跑成功。该首次失败记录 verify.log 保留，未算作通过。

执行 `mvn -q "-Dtest=CommunityIntegrationTest,AdminContentIntegrationTest,InteractionIntegrationTest" test`：Community 6、AdminContent 2、Interaction 6，共 14 项全绿（targeted.log / 最终 surefire XML）。既有社区集成测试覆盖评论权重与 hot 新旧帖分组；新增互动测试覆盖偶数/奇数并发状态与字段/关系一致性。

浏览器：隔离后端 18092，用户端 5173 与管理端 5174，均 --strictPort / VITE_API_PROXY_TARGET 指向隔离实例；Vite 预热后通过真实表单登录（未注入 storage token）。浏览器普通用户通过注册 API 创建后按原测试流程 SQL 激活；数据创建与点赞/收藏/评论均走 API，仅测试隐藏/旧帖状态用 jiyu_test SQL。两个端的真实登录结果：{"web":true,"admin":true}。

| 页面 | 视口 | clientWidth / scrollWidth / bodyWidth | 数据/排序/评论检查 | 横向溢出 | 控制台/网络错误 |
| --- | --- | --- | --- | --- | --- |
| /community | 1440 | 1425.000 / 1425.000 / 1425.000 | 通过 | 无 | 0 |
| /forum | 1440 | 1425.000 / 1425.000 / 1425.000 | 通过 | 无 | 0 |
| /posts/1 | 1440 | 1425.000 / 1425.000 / 1425.000 | 通过 | 无 | 0 |
| /articles/1 | 1440 | 1425.000 / 1425.000 / 1425.000 | 通过 | 无 | 0 |
| /community | 390 | 375.000 / 375.000 / 375.000 | 通过 | 无 | 0 |
| /forum | 390 | 375.000 / 375.000 / 375.000 | 通过 | 无 | 0 |
| /posts/1 | 390 | 375.000 / 375.000 / 375.000 | 通过 | 无 | 0 |
| /articles/1 | 390 | 375.000 / 375.000 / 375.000 | 通过 | 无 | 0 |
| /content | 1440 | 1425.000 / 1425.000 / 1425.000 | 通过 | 无 | 0 |
| /content | 390 | 375.000 / 375.000 / 375.000 | 通过 | 无 | 0 |

热门/推荐实际按钮切换 4 次，4 次通过；管理端内容 tabs 动态/文章/评论 6 项，6 项通过。普通动态/文章详情点赞/收藏显示 1、已点赞/收藏按钮正常；可见评论呈现，隐藏父及其可见回复不出现。错误列表：`[]`。截图与 browser.json/browser.log 在证据目录。10 个页面/视口全部完成，1440/390 均无横向溢出及控制台错误。

## 七、复现命令与证据清单

PowerShell；密码只从已注入环境读取，不写报告。SQL/并发脚本会清空测试数据并复位，运行前停止其他连接 jiyu_test 的自建测量实例；主库不跑种子/复位。

```powershell
$artifact = Join-Path $env:TEMP "jiyu27"
# 每次测量前检查空闲；不得与任何构建并行
& "$artifact/check-load.ps1"
# 原始三档，before/after 各实际执行 3 次；下例变更后重跑
Push-Location app/backend
1..3 | ForEach-Object {
  powershell.exe -NoProfile -ExecutionPolicy Bypass -File ./scripts/perf/measure-sql-scale.ps1 -PsqlPath E:/PostgreSQL/18/bin/psql.exe -Output "$artifact/sql-scale-repro-$_.json"
}
Pop-Location
# 受控真实 SQL：版本必须 24，旧 PostMapper 快照已保存在证据目录
node "$artifact/sql-community.mjs" --final
node "$artifact/sql-equivalence-full.mjs" --final
# 构建完成、SQL 测量结束后再启动隔离后端；启动配置见 start-backend.ps1
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "$artifact/start-backend.ps1" -Phase repro
node app/backend/scripts/perf/measure-interaction-consistency.mjs --mode=all --base-url=http://127.0.0.1:18092 --rounds=3 --batches=3 --concurrency=32 --output="$artifact/api-consistency-repro.json"
# 脚本 finally 复位账号；浏览器前重启自建后端、再准备管理员
# 性能测量完成后，单独运行门禁
Push-Location app/backend
mvn -q verify
mvn -q "-Dtest=CommunityIntegrationTest,AdminContentIntegrationTest,InteractionIntegrationTest" test
Pop-Location
# 浏览器准备：空闲 5173/5174；先停止前一个18092实例，再启动 browser phase
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "$artifact/start-backend.ps1" -Phase browser
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "$artifact/start-web.ps1"
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "$artifact/start-admin.ps1"
node "$artifact/browser-community.mjs"
# schema 只读证明（通过 env 设置 PGPASSWORD；不要输出它）
$env:PGPASSWORD=$env:DB_PASSWORD
foreach($dbName in @('jiyu','jiyu_test')) {
  & E:/PostgreSQL/18/bin/psql.exe -X --no-password -U postgres -d $dbName -c "SELECT version,script,checksum,success FROM flyway_schema_history WHERE version='24';"
}
```

当前 before 来源：执行基点旧 Mapper / V23 的原始 API 与候选记录；不能在最终代码上直接运行 --mode=all 并称其输出为 before。SQL 受控脚本可在 V24 用事务撤索引与旧 Mapper 复现 before，不回退迁移历史。

关键证据文件 SHA-256（由原文件生成；本机可读路径 `$artifact/<文件>`）。原始响应没有密码/JWT；fixture 只有测试 id。TEMP 不随 Git 提交，清理前请保留证据；若在另一机器复跑，需要复制脚本及旧 Mapper 快照。候选源码 sql-candidate-source.mjs 是候选实验后补入隐藏父回复夹具的版本，原实验 JSON 才是此次候选三轮的权威记录；此差异不隐瞒。

| 证据文件 | SHA-256 |
| --- | --- |
| PostMapper-before.xml | 30b890f8ce1db16e9195f54938af3fcc35f5604978814384d9e2d0953a52cadb |
| sql-community.mjs | d9ae2848df5a4abd71960342a8227aad00b1d4288758c88d39bffeb2f4e2286c |
| sql-equivalence-full.mjs | ecac27c93ec875b87fe5bd35b2c204de8bb1ed8ebcf703c57a4d3d56e71bed8b |
| sql-equivalence-full-ties.mjs | 9dcd914e6da57ba17cc4fd5db93e2e2aaed08f7e025a32248df44f7d3f6cb8c1 |
| sql-candidate-source.mjs | cec63ba6f0d4719089406342a65a95af7c934c0eafcf7611cc76f730f1f03ba3 |
| check-load.ps1 | fbbcf2f11191462bc629fc1082c1acf1cc4ac3097809d0e74799837294f1bfd3 |
| start-backend.ps1 | fe5b2105a95d31d668c92620fb15525bd4270be998d73f26c20b638a2d554e3c |
| start-web.ps1 | 2f87869c8aa6be0957e9d3a514bed0bd3c379b17ace976071e00ef157158eb66 |
| start-admin.ps1 | fafa2d71169530e0b157631bcda35f904fac325ca7f3d6b66c55092ae1d23ad2 |
| browser-community.mjs | 05c8d4761d384fe7dabc99809e9f6392f26fc03f7daa3d484b8c67c5bf3afe1a |
| baseline-summary.json | 1354c1be50ad4c4110cbb0681a739afc521f2c65f956205c1eb293aaae1e0738 |
| sql-scale-before-1.json | 851b63a8f43bb5010dca9cd666c659cba7d2b697f5200cfbe0c5dbf689662f26 |
| sql-scale-after-1.json | cea11f4122506dc81549b7ce7a21372a169d9d27c4216f96af82f95513cd320f |
| sql-scale-before-2.json | 4ccd8a6e0f51d813aa3f677a0c64985f2203c72b970499f80505450af79b91fc |
| sql-scale-after-2.json | 228554b055eeedab04ec667d6b91fc91cb8320906ad54c7ca952ceace707db86 |
| sql-scale-before-3.json | bc33c524ebba81a1aa3a30014e177e7101ac0a055b67b946f2d1d53a9b8521f0 |
| sql-scale-after-3.json | b1dba2c59322dd294453e36ed8c89ce121e02f961205aed35d1f99d56ca19cd7 |
| sql-candidate.json | cdce2df412544ad3393a11ebe672eee2bb4eba08366c58294461ccaaddcb92bb |
| sql-final.json | 082ada0c32c956bab87c3d1c10354e1334f6ac7e3426a119b0e81ea1a684b3d2 |
| sql-equivalence-full.json | b1692fbb6749ac46c44ac86c4ce675c6c5c7e9ae58c468afafc4d32d4e9b7cbc |
| sql-equivalence-full-ties.json | 9213ec446be5153c1841049d647bed3b23fec5902469a4c915c1e710aff5efe0 |
| api-consistency-before.json | 712728c6e9d06fcc52924e4ae03d3dbc387bf86b10cd28de7349438c76c8a437 |
| api-consistency-after.json | 9bfd20b27839eaadaa3da4a74ebee8080867ee284d9d6af8b9390a83da3a552f |
| verify-final.log | 7a78f2e4ae75dbaa25e9645e650b6eecb8cf600f41bc0c5b5a544a2403119f64 |
| verify-summary.json | 9e083d7880f5d51be1b8e6da5703e845f6fbe265f5852cd2c084b3557e8af9b6 |
| targeted.log | cdea007f8f89d32009da092ebc1a6c3b8a8b5b64154fdce54e9fb79e9478f81d |
| browser.json | 930df698bda674092c08f83be06c0912e0001e3e4c0d45f4c23f700ef910e5d8 |
| main-migrate.log | e2b21d56dc30a711f56f7f68791b7e46fd136a6f1d4670d743b77236a098652b |
| schema-jiyu.txt | fccd862120b46e0a9d5faa8814772ba418f2d7e348ddf6d3b1ddb18242f8c6a2 |
| schema-jiyu_test.txt | 5c639117d29dce7cb9b6981fb41f5c8466210554ad2af09e24919bdeb933f0ad |

## 八、未执行项、限制与工作区自查

本轮要求的复测、真实 SQL 验证、并发/计数、API 三轮、两库迁移、两项 Maven 门禁、浏览器五页两档均已实际执行。未做缓存实现/缓存 after 测量（如实放弃，D3 不满足）；未做真实生产数据/高 offset/稀疏作者或分类的性能取材、长时耐久/断网/数据库故障注入、真实同分同时间稳定排序设计。后续如要求稳定 tie 顺序，应由所有者另定契约；本轮不新增排序键。

动态分排序仍有全表聚合排序，小夹具 API 整体延迟上升、同用户 toggle 串行等待上升；未宣称解决这些剩余瓶颈。原规模脚本缺 ANALYZE 的计划退化全部披露，不改原脚本来隐藏样本。没有前端代码改动，未执行前端 build；浏览器实际加载现有用户/管理端做冒烟。

结束后已停止本轮自建后端/Vite/Chrome；18092/5173/5174/9237 无遗留监听。jiyu_test 已用既有 reset-jiyu-test.sql 复位：product=5、product_sku=8、sys_user/post/article/comment 均为 0，Flyway V24 保留（final-reset-proof.txt）。主库业务数据未写入。

最终范围自查：5 个已跟踪修改 + 3 个新文件，逐项与第一节 8 文件清单相等（final-scope-proof.json）；`git diff --check` 通过。`git diff --name-only -- app/frontend prototypes packages app/backend/pom.xml ':(glob)**/package.json' ':(glob)**/*lock*' app/backend/scripts/perf/measure-order-concurrency.mjs ':(glob)**/V23*' app/backend/src/main/java/com/jiyu/order app/backend/src/main/java/com/jiyu/product docs/design docs/plan docs/README.md` 无输出（新记录为 untracked，另由清单断言覆盖）。Node 脚本语法检查通过；分支仍 dev，HEAD 与 origin/dev 均为 `0dafdfae5ffc70315e36192bca6aba2b6b721cc4`。没有清单外修改、暂存、提交或推送；等待审批，不新建 review、不修改历史结论。

补充并列顺序诊断：`node $artifact/sql-ties-diagnostic.mjs --final` 在首次同分同时间夹具上，仅在实验比较器给原/新查询同时追加 `p.id ASC`，mixed-posts-hot 的全部 92308 行有序完整行摘要与总数一致，退出 0、复位成功（sql-ties-diagnostic.json/log）。这验证了首次全序差异来自原排序键并列的相对先后；该比较器排序键没有进入生产 SQL。没有把原并列夹具的严格全序失败改写成通过。

| 补充证据文件 | SHA-256 |
| --- | --- |
| sql-ties-diagnostic.mjs | 3d08265b6e3c525e714b696a094958211cafc92d9f11fe0e36d394298a3c1bab |
| sql-ties-diagnostic.json | 749ced20a8993d8a45437fe2483dab03d6e899ff471b67261f94e999c9eb7fa0 |
| final-scope-proof.json | 9695dc9aebd0e4d0d7982635f330e72fa494a9efadc147dd92cbda0544acd7ad |

## 九、返修记录

日期：2026-10-06。根据审批者对 2-7 的必修裁决，只追加本节，前文与原指标卡/结论逐字保留。前文“PRODUCT 不加锁/商品路径不变”描述的是返修前实现；本次经审批者明确授权，将同构的 PRODUCT 收藏竞态纳入修复。未改任何生产 Mapper 行、SQL、V24 或 SQL 等价实验，本轮返修不重跑已通过的 SQL/浏览器验收。

### 9.1 缺陷与代码同构证据

审批者逐行发现 InteractionService.toggleFavorite 用 targetType != PRODUCT 条件排除了商品事务锁。三种目标随后共同执行 favoriteMapper.insertIgnore → 冲突时 deleteByUserTarget → 增减目标计数；仅目标存在性与计数所属表分派不同。FavoriteMapper 关系 SQL/唯一约束相同，ProductMapper 原子增减列无法补回被丢失的关系翻转。

例如原关系已存在，两个事务均 insertIgnore 返回 0，先后 delete 返回 1/0，则两个成功请求只删除一次关系，第二次翻转丢失；关系行与字段仍可能相等，单查计数差额不足以发现。代码证据：InteractionService.toggleFavorite、incrementFavoriteCount/decrementFavoriteCount，FavoriteMapper.insertIgnore/deleteByUserTarget，ProductMapper.incrementFavoriteCount/decrementFavoriteCount（以上 Mapper 均未改动）。

### 9.2 修复内容与文件清单补记

- InteractionService：去掉 PRODUCT 排除条件，所有收藏目标先取原 favoriteMapper.lockToggle。沿用原 `favorite:userId:targetType:targetId` 键与事务释放行为，注释明确 PRODUCT/POST/ARTICLE 路径同构。
- InteractionIntegrationTest：新增 PRODUCT 同用户 32/33 次并发及后续两次连续 toggle 测试，核对终态、收藏列与关系行；复用非事务并发夹具与显式清理，其他用例不改。
- measure-interaction-consistency.mjs：加入种子商品目标（固定 jiyu_test 选首个 ON_SALE 商品），仅运行 multi-user-favorite/same-user-burst-favorite；PRODUCT 不调用点赞/评论接口，不访问不存在的 like_count。新增 --targets 选项，本次仅 PRODUCT；默认目标现为 POST,ARTICLE,PRODUCT，原 POST/ARTICLE 场景保持。
- 本文：仅在原内容末尾追加第九节。

| 全轮文件清单（沿用原 §一） | 本次返修 |
| --- | --- |
| app/backend/src/main/java/com/jiyu/interaction/application/InteractionService.java | 修改：商品同锁与注释 |
| app/backend/src/test/java/com/jiyu/interaction/InteractionIntegrationTest.java | 修改：新增商品并发/连续切换用例 |
| app/backend/scripts/perf/measure-interaction-consistency.mjs | 修改：种子商品目标、两个场景及目标选择 |
| docs/plan/模块优化B社区与互动轮-v1.md | 修改：仅追加本节 |
| app/backend/src/main/java/com/jiyu/interaction/infrastructure/persistence/ContentLikeMapper.java | 未变动（与审批版本字节一致） |
| app/backend/src/main/java/com/jiyu/interaction/infrastructure/persistence/FavoriteMapper.java | 未变动（与审批版本字节一致） |
| app/backend/src/main/resources/mapper/community/PostMapper.xml | 未变动（与审批版本字节一致） |
| app/backend/src/main/resources/db/migration/V24__add_community_page_indexes.sql | 未变动（与审批版本字节一致） |

### 9.3 指标卡“互动-计数一致性”的 PRODUCT 补充

- 问题现象：同构收藏路径未加锁，存在同用户成功 toggle 丢失翻转竞态。
- 基线：PRODUCT 原路径与 POST/ARTICLE 同构（代码同构论证），丢失竞态成立；before 未单独采样，以 ARTICLE same-user-burst-favorite 实测丢失 1 组为同类证据；after 实测 PRODUCT 零丢失。不能将 ARTICLE 的数字标作 PRODUCT before 实测。旧实测证据仍为 $env:TEMP/jiyu27/api-consistency-before.json（第 1 轮、第 3 批，32 成功，预期 0、实际收藏字段/关系行均为 1）。
- 目标：商品两场景每组 32 并发，三轮三批；字段等于关系数，重复/丢失均为 0，多用户终态 32，同用户偶数次终态 0。
- 手段：使用已验证的原收藏事务锁，无新锁 SQL、新依赖或 API 契约变化；测试目标为种子商品 1。
- 实测：18 组 × 32 = 576 请求，576 成功/0 失败；18 组差额 0、重复 0、丢失 0，脚本退出 0，finally resetCompleted=true。下表保留全部 18 组耗时，没有剔除离群样本。
- 副作用：同用户同商品串行增加等待；无 PRODUCT before 延迟样本，因此不声明商品 p50/p95 改善，数据只用于正确性补证。
- 结论：实测达标（PRODUCT 收藏终态、计数/关系行、零重复、零丢失）；before 仅同构证据，未回退代码采样。
- 复现命令：见 9.5，测量与构建严格串行，测量前检查宿主无重负载。

| 场景 | 组数/并发 | 成功/失败 | 每组终态字段/关系行 | 差额/重复/丢失 | 组 p50/p95 中位数 ms |
| --- | --- | --- | --- | --- | --- |
| multi-user-favorite | 9 / 32 | 288 / 0 | 32 / 32 | 0 / 0 / 0 | 64.274 / 69.280 |
| same-user-burst-favorite | 9 / 32 | 288 / 0 | 0 / 0 | 0 / 0 / 0 | 83.141 / 130.269 |

| 场景 | 轮/批 | 成功/失败 | favoriteCount/favoriteRows | 差额/重复/丢失 | p50/p95/max ms |
| --- | --- | --- | --- | --- | --- |
| multi-user-favorite | 1/1 | 32/0 | 32/32 | 0/0/0 | 116.601 / 165.240 / 176.227 |
| same-user-burst-favorite | 1/1 | 32/0 | 0/0 | 0/0/0 | 132.522 / 218.177 / 227.499 |
| multi-user-favorite | 1/2 | 32/0 | 32/32 | 0/0/0 | 66.996 / 71.345 / 71.466 |
| same-user-burst-favorite | 1/2 | 32/0 | 0/0 | 0/0/0 | 83.141 / 130.269 / 135.633 |
| multi-user-favorite | 1/3 | 32/0 | 32/32 | 0/0/0 | 64.784 / 69.417 / 69.559 |
| same-user-burst-favorite | 1/3 | 32/0 | 0/0 | 0/0/0 | 108.134 / 138.880 / 142.268 |
| multi-user-favorite | 2/1 | 32/0 | 32/32 | 0/0/0 | 64.274 / 67.997 / 69.877 |
| same-user-burst-favorite | 2/1 | 32/0 | 0/0 | 0/0/0 | 85.605 / 146.923 / 151.407 |
| multi-user-favorite | 2/2 | 32/0 | 32/32 | 0/0/0 | 66.637 / 71.112 / 74.353 |
| same-user-burst-favorite | 2/2 | 32/0 | 0/0 | 0/0/0 | 108.264 / 141.124 / 141.217 |
| multi-user-favorite | 2/3 | 32/0 | 32/32 | 0/0/0 | 62.763 / 69.280 / 69.467 |
| same-user-burst-favorite | 2/3 | 32/0 | 0/0 | 0/0/0 | 62.553 / 103.598 / 107.423 |
| multi-user-favorite | 3/1 | 32/0 | 32/32 | 0/0/0 | 55.730 / 59.861 / 60.037 |
| same-user-burst-favorite | 3/1 | 32/0 | 0/0 | 0/0/0 | 75.849 / 119.647 / 122.538 |
| multi-user-favorite | 3/2 | 32/0 | 32/32 | 0/0/0 | 48.036 / 51.615 / 52.451 |
| same-user-burst-favorite | 3/2 | 32/0 | 0/0 | 0/0/0 | 66.251 / 105.754 / 108.375 |
| multi-user-favorite | 3/3 | 32/0 | 32/32 | 0/0/0 | 32.419 / 36.149 / 36.569 |
| same-user-burst-favorite | 3/3 | 32/0 | 0/0 | 0/0/0 | 56.105 / 113.734 / 116.392 |

### 9.4 门禁、复位与边界自查

`mvn -q verify` 最终退出 0：19 suites / 93 tests，failure=error=skipped=0。首轮 PRODUCT 测试已通过，但 verify 因新增 Java 行 LF/CRLF 格式被 Spotless 拦住；保留 verify.log，统一两个已授权 Java 文件的格式后完整重跑成功（verify-final.log / verify-summary.json / verify-TEST-*.xml）。未把首轮 verify 写成通过。

`mvn -q "-Dtest=CommunityIntegrationTest,AdminContentIntegrationTest,InteractionIntegrationTest" test` 退出 0：AdminContentIntegrationTest 2、CommunityIntegrationTest 6、InteractionIntegrationTest 7，共 15 项，failure=error=skipped=0（targeted.log / targeted-summary.json）。构建全部完成后才启动修复后的隔离 jar 实例，测量前 CPU 检查通过。

finally 复位只作用于 jiyu_test；复位只读证明为 product=5、product_sku=8、sys_user/post/article/comment/favorite/content_like 均为 0（product-reset-proof.txt），Flyway 仍 V24 / checksum=-1009338683 / success=true。没有重跑主库 migrate，没有新增迁移。隔离后端已停止，18092 无本轮遗留监听。

四文件返修范围按返修前快照 SHA-256 断言；其他四个已审核文件逐字节不变，全文原记录为追加后内容的原始字节前缀（未重写前文）。全轮仍 8 文件（5 个 tracked 修改 + 3 个 untracked 新文件），未新增仓库文件。git diff --check、脚本语法自查通过，dev / HEAD==origin/dev==0dafdfae5ffc70315e36192bca6aba2b6b721cc4 不变。没有提交或推送。

### 9.5 复现命令与证据

证据目录：`C:/Users/a123/AppData/Local/Temp/jiyu27-repair`。DB_PASSWORD 仅取环境，不输出密钥。下列门禁与测量必须按顺序运行；启动后端配置仍为原 $env:TEMP/jiyu27/start-backend.ps1（jiyu_test / 18092 / review_admin / 随机 JWT_SECRET），启动前确认端口空闲。

```powershell
Push-Location app/backend
mvn -q verify
mvn -q "-Dtest=CommunityIntegrationTest,AdminContentIntegrationTest,InteractionIntegrationTest" test
Pop-Location
& "$env:TEMP/jiyu27/start-backend.ps1" -Phase product-repair
& "$env:TEMP/jiyu27/check-load.ps1"
node app/backend/scripts/perf/measure-interaction-consistency.mjs --mode=consistency --targets=PRODUCT --base-url=http://127.0.0.1:18092 --concurrency=32 --rounds=3 --batches=3 --output="$env:TEMP/jiyu27-repair/product-after.json"
# finally 已自动复位；读库确认，完成后停止本轮自行启动的后端
$env:PGPASSWORD=$env:DB_PASSWORD
& E:/PostgreSQL/18/bin/psql.exe -X --no-password -U postgres -d jiyu_test -A -t -c "SELECT (SELECT count(*) FROM product),(SELECT count(*) FROM product_sku),(SELECT count(*) FROM sys_user),(SELECT count(*) FROM favorite),(SELECT count(*) FROM content_like);"
```

| 证据文件 | SHA-256 |
| --- | --- |
| before-hashes.json | fbb7d686fdfba5c7439e7dd24eedefbc4bd24c473ebfbc8e5556c17cf029f5b9 |
| product-after.json | 175aded56a437c11d3bf83e718a8f144e06bb48b33d8e0b0d7f62f67b55181b4 |
| product-after.log | 4f7ecf145f7d98a8c039c151c74f1efb8e1c365f756afad2c8f80f12ee5f0cf6 |
| product-reset-proof.txt | 55d787605451f8b25e96ed1a726c8cc3cc8a43dd50c3735e7b85ff2a1a2ab1c5 |
| verify.log | d223122b8ec4aee5d3eddbc489db77c21a30d2661416f4e0ad85036310dda512 |
| verify-final.log | c0ea379d930d214654ff4670af9c275487da92a394fbf4292dbea98faef49ecb |
| verify-summary.json | e3a5853409be6db7733f4fbfa389d0e5e4e63df1e629ef9e12faf68e63376af1 |
| targeted.log | 207f6ce2db1f7d2e9857ac16528e844aba3cc07104c557db0d478a403787f1e1 |
| targeted-summary.json | 6b26ceaee2d48e33eb07e07a1b336972e646749693a91e824e3f9651569aaa84 |
