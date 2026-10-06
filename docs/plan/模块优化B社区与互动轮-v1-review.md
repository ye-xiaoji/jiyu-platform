# 模块优化 B：社区与互动轮 v1 Review

> 交付：`V24__add_community_page_indexes.sql`（4 条索引）+ `PostMapper.xml`（互动排序聚合改写）+ `InteractionService`/`FavoriteMapper`（toggle 事务级 advisory lock）+ `InteractionIntegrationTest`（并发一致性回归，含 PRODUCT）+ `measure-interaction-consistency.mjs`（新测量脚本）+ 执行记录（7 张指标卡 + 返修记录 §九）。
> 评审基点：`0dafdfa`；本轮含一次返修（审批者发现 PRODUCT 收藏锁豁免缺陷，返修后复验通过）。
> 本轮涉及数据库迁移 V24，两库 schema 口径见第四节 4。

## 一、结论

**通过（含一次返修闭环）。**

1. **动态互动分排序（hot/recommended）达标**：真实 SQL 由"每帖一次可见评论相关计数（10 万次索引子查询）"改为"无作者筛选时一次 GROUP BY 派表聚合 + LEFT JOIN"，100k 下 hot 601→约 240ms、recommended 479→约 231ms（消除 10 万次相关计数；剩余的线性聚合排序在指标卡中如实记为限制）。27 组分页 + 27 组去 LIMIT 全量顺序等价断言通过。
2. **评论与文章分页达标**：管理端评论 121→约 0.06ms、公开热点评论（10 万同目标）233→约 0.1ms、隐藏父/可见回复场景 33/25/18→约 1.9/0.6/1.0ms（`idx_comment_visible_target_created` + `idx_comment_hidden_id`）；文章公开/管理/作者 118–129ms→约 0.06ms（`idx_article_created_id`）。
3. **计数一致性达标（含返修）**：实测在 ARTICLE 抓到 1 组同用户并发 toggle 丢失翻转（32 次后终态 1 而非 0）；以 PostgreSQL advisory xact lock（同用户/操作/目标串行，事务级自动释放）修复。**返修补齐了审批者发现的 PRODUCT 豁免缺口**（见第四节 7）：修复后 PRODUCT 两场景 18 组 × 32 并发零丢失。修复未改 API 契约。
4. **三张如实放弃卡核验成立**：静态互动分表达式索引（简化查询命中但真实查询无收益，未留死迁移）、业务 API 延迟（实测无收益，未粉饰）、缓存（D3 四条件未满足，未引入任何中间件/依赖）。
5. **迁移 V24**：4 条部分/普通索引均有中文注释说明服务的查询与预期计划；两库 schema **24/24、checksum 一致**；V1–V23 未改写。

## 二、完整文件清单与推荐阅读顺序

| 文件 | 类型 | 说明 |
| --- | --- | --- |
| `app/backend/src/main/resources/db/migration/V24__add_community_page_indexes.sql` | 新增 | 4 条索引（评论×3、文章×1），逐条中文注释 |
| `app/backend/src/main/resources/mapper/community/PostMapper.xml` | 修改 | `aggregateComments` bind：无作者的 hot/recommended 用派表聚合替代逐帖相关子查询；作者筛选与 latest 保留原形态 |
| `app/backend/src/main/java/com/jiyu/interaction/application/InteractionService.java` | 修改 | toggleLike/toggleFavorite 先取事务级 advisory lock（PRODUCT 与 POST/ARTICLE 同构同锁，返修后无条件） |
| `app/backend/src/main/java/com/jiyu/interaction/infrastructure/persistence/FavoriteMapper.java` | 修改 | `lockToggle`（`favorite:` 命名空间） |
| `app/backend/src/main/java/com/jiyu/interaction/infrastructure/persistence/ContentLikeMapper.java` | 修改 | `lockToggle`（`like:` 命名空间） |
| `app/backend/src/test/java/com/jiyu/interaction/InteractionIntegrationTest.java` | 修改 | POST/ARTICLE 与 PRODUCT 的并发/连续 toggle 一致性回归（终态、计数列、关系行、奇偶切换） |
| `app/backend/scripts/perf/measure-interaction-consistency.mjs` | 新增 | 一致性/延迟测量脚本：硬编码 jiyu_test、复位、`--targets` 可选 POST/ARTICLE/PRODUCT |
| `docs/plan/模块优化B社区与互动轮-v1.md` | 新增 | 执行记录 + 7 张指标卡 + §九返修记录 |

推荐阅读顺序：

1. 执行记录 §四指标卡：**社区-动态互动分排序**（手段与"剩余线性排序"限制）、**互动-计数一致性**（before 抓到的 1 组丢失与锁方案）、三张放弃卡。
2. `PostMapper.xml` diff：`aggregateComments` 条件——确认作者筛选/latest 路径零变化。
3. `InteractionService` + 两个 Mapper：锁的位置（ensure 目标之前）、命名空间、事务级语义；`InteractionIntegrationTest` 的 PRODUCT 用例（32/33 并发 + 两次串行切换）。
4. 执行记录 §五（20 组受控对照表、并列夹具失败的真实记录）、§九（返修记录）。
5. `V24__*.sql` 与执行记录 §五 末尾的两库 schema 证明。

## 三、行为差异与兼容影响

- **API 契约**：零变化（toggle 语义仍是"每次翻转"，未改为请求键 setter）。
- **SQL 语义**：聚合改写经 27 组分页等价 + 27 组去 LIMIT 全量顺序 MD5 等价（同数据、同夹具）证明不变。**已知理论限制（执行者如实记录）**：真实数据中同评分且同 `created_at` 的并列行相对顺序无保证（原 SQL 无 id 次排序，本轮不擅自加 id 改契约）；首轮等价实验因人为制造同时间并列失败，记录保留未删。
- **并发行为（有意的唯一行为变更）**：同用户对同目标的点赞/收藏 toggle 串行化；哈希碰撞只会增加等待；代价是同用户 burst 场景 p95 上升（约 17→90ms，执行记录完整披露），多用户并发场景延迟基本不变。不同用户之间无额外串行。
- **计划选择**：`idx_article_created_id` 上线后，均匀分类夹具下的分类查询从 `idx_article_category_created` 改选全局时间索引（亚毫秒级计划交叉）——执行者如实记录为"无分类提速声明"，属优化器自主选择，两类索引并存可回退。
- **未优化项（如实放弃）**：hot/recommended 的线性聚合排序（约 230–280ms@100k）与作者筛选路径的每帖计数（Index Only Scan × 10 万 Loops）、API 小夹具延迟无收益、缓存未引入。
- **依赖/中间件**：零新增（advisory lock 是 PostgreSQL 内置能力，非新依赖）。

## 四、独立验证

1. **范围**：`git status` 恰为上述 8 个路径；前端、prototypes、packages、既有迁移零改动；未提交未推送。返修"未变动"声明经 diffstat 与 diff 内容复核属实（ContentLikeMapper/FavoriteMapper/PostMapper/V24 与返修前审批版本一致）。
2. **门禁（评审实跑）**：`mvn -q verify` 退出码 0；返修后 `mvn -q "-Dtest=InteractionIntegrationTest" test` 与首轮三类定向测试均退出码 0。
3. **两库 schema（评审 psql 实查）**：`jiyu` 与 `jiyu_test` 均 **V24、checksum `-1009338683`、success=true**；4 条索引在两库 `pg_indexes` 均存在。
4. **受控 SQL 实验整体重跑（评审独立执行 `sql-community.mjs --final`）**：等价断言 **27/27 rowsEqual=true**（含 mixed 并列修复后夹具、dense、隐藏父回复）；关键数字全部复现——评论管理端 121ms→0.09ms、文章公开/管理 121/129ms→0.05/0.06ms、dense 166–186→0.07ms、隐藏父回复 18–33→0.6–1.9ms、`posts-hot` after 224–280ms（Seq Scan post 100k + comment 聚合 20 万次访问，与"线性排序仍存"限制一致）、`posts-author-*` 走 `idx_comment_visible_target_created` Index Only × 10 万 Loops；`resetCompleted=true`。
5. **全量顺序等价（评审独立执行 `sql-equivalence-full.mjs --final`）**：27/27 通过（去 LIMIT、完整行有序串联比对）。
6. **PRODUCT 一致性实测（评审自建隔离实例 18092 + 独立运行 `measure-interaction-consistency.mjs --targets=PRODUCT --mode=consistency`）**：**18 组（2 场景 × 3 轮 × 3 批）× 32 并发全部通过**——multi-user-favorite 终态 `favoriteCount=favoriteRows=32`、same-user-burst-favorite 终态 `0/0`，差额/重复/丢失全 0，与执行记录 §9.3 一致；`resetCompleted=true`，无失败请求。
7. **返修缺陷复核（审批者发现 → 修复确认）**：返修前 `toggleFavorite` 以 `targetType != PRODUCT` 跳过锁，而 PRODUCT 与 POST/ARTICLE 共同执行 `insertIgnore → deleteByUserTarget → 增减计数`（逐行核对同构，ProductMapper 原子增减无法补回丢失的关系翻转）；返修后 PRODUCT 无条件取同一把锁（注释说明同构），新增 PRODUCT 并发集成测试，一致性脚本加入 PRODUCT 目标。执行记录 §九如实写明"before 未单独采样、以 ARTICLE 实测丢失为同类证据"，未把 ARTICLE 数字冒充 PRODUCT before。
8. **advisory lock 设计审读**：每事务仅取一把锁（无锁序死锁环）、xact 级自动释放、哈希碰撞仅增加等待；锁在 `ensure` 目标之前取得，语义正确。
9. **浏览器实测（执行者交付，评审抽查复核其方法）**：两端真实登录、10 页面/视口（/community、/forum、/posts/1、/articles/1、/content × 1440/390）零溢出零错误，hot/recommended 切换、点赞收藏、评论呈现与隐藏父过滤均实测通过；返修未改 UI 与 SQL，浏览器验收不需重跑（交互路径由 PRODUCT 集成测试与一致性实测覆盖）。
10. **数据终态**：`jiyu_test` 复位后为种子状态；评审自建实例已停止。

## 五、偏差与留白

- **返修一次**：PRODUCT 收藏锁豁免（审批者审核发现）——返修内容、同构论证与诚实口径见执行记录 §九；此为最终交付的一部分，不影响通过结论。
- **未优化项（明确留白）**：hot/recommended 线性聚合排序与作者路径每帖计数（约 230–500ms@100k，视路径）；API 小夹具延迟无收益；缓存按 D3 未引入。后续如需处理应另立指标卡或 ADR。
- **等价的理论边界**：同评分同时间并列行的相对顺序无保证（原契约无 id 次排序）；修复它属于行为变更，留待所有者决定。
- **锁的吞吐代价**：同用户 burst p95 约 17→90ms 是正确性换等待，执行记录已披露；未设延迟 SLA。极高频同用户 burst 场景（真实产品中罕见）未做更大规模外推。
- **简化基线 after 的无 ANALYZE 退化样本**（posts-latest/articles-page 100k Seq Scan）如实保留，未用它宣称收益或回退；生产环境统计信息与冷热缓存差异须另行观测。
- **未执行**：移动真机/Safari/Firefox；主库以外的长期运行观测；`format:check` 之外的前端门禁（本轮前端零改动）。
- 本记录结论段由评审维护；执行者执行记录与 §九均未自评验收结论。
