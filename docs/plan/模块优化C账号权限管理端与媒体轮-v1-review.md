# 模块优化 C：账号权限、管理端与媒体轮 v1 Review

> 交付：`V25__admin_ai_and_user_query_indexes.sql`（4 条索引）+ 媒体 GC 数据安全修复（`MediaService`/`MediaFileMapper`）+ `MediaIntegrationTest`（引用保护与残留语义回归）+ `measure-media-gc.mjs`（新测量脚本）+ 执行记录（§1–8 停止报告 + §9 续作记录，11 张指标卡）。
> 评审基点：`f769f5f`；本轮含一次数据安全停止（GC 误删缺陷）与一次审批者授权修复后续作。
> 本轮涉及数据库迁移 V25，两库 schema 口径见第四节 3。

## 一、结论

**通过（含一次数据安全停止与修复闭环）。**

1. **媒体 GC 数据安全缺陷（本轮最重要的产出）**：执行者在 0.4 阶段实测发现并实证——`cleanupOrphans` 先取孤立候选快照、循环内**先物理删文件后 softDelete、无逐项引用重查**，受控窗口内新引用已提交的媒体被误删（实证：media 7 引用数=1 仍被清理，内容留下不可读取引用）。执行者按任务书立即停止、未擅自修复、未用"预览→清理窗口安全"掩盖"候选→删除窗口不安全"，处置完全正确。**授权修复后经评审独立复测：同一竞态场景误删=0**（victim7 引用数=1 存活、文件在、可读取；cleanup 只删真孤立 barrier8）。
2. **GC 修复设计正确**：逐项原子条件软删（单条 UPDATE，NOT EXISTS 引用谓词与 `selectReferencesByMediaIds` 逐字等价，且与既有 `countReferences` 三方一致）+ 软删独立提交后才物理删文件（顺序反转，消除"文件先没了"的不可逆路径）+ 物理删除失败 WARN 记录、磁盘残留如实文档化（有集成测试锁定该语义）。
3. **V25 四条索引达标**：AI 错误分组 9.6–14.4→1.1–2.5ms（部分索引 Index Only）、AI 近期趋势 9.4–13.3→4.1–4.5ms（INCLUDE status 免回表）、用户 latest/status/status-sort 105–233ms→0.04–0.12ms（两条有序索引）；160 组全列分页对照逐值一致。
4. **四处如实放弃核验成立**：AI 全历史统计（135.970ms 仍全量扫描，本轮局部索引不消除精确 AVG/SUM/COUNT 线性工作）、用户任意子串搜索（193.771ms 仍 Seq，Btree 不支持 %kw%，pg_trgm 未安装）、概览合并 FILTER 聚合候选（实测**退化 2.08 倍**，放弃并保留 SQL）、媒体内存分页（仅盘点不优化）。
5. **鉴权边界矩阵**：40 格真实 token 采样全部符合契约（含反枚举、ADMIN 自保护、强制改密白名单/门槛、refresh 轮换与重用吊销、logout 后 access 窗口）；补采把首轮"USER 本人 GET"误标为他人 GET 的口径错误更正（新增 OTHER_USER 真·他人格），并明确"不扩展为全矩阵安全、30 分钟到期窗口与 URL 级 403 未采"。

## 二、完整文件清单与推荐阅读顺序

| 文件 | 类型 | 说明 |
| --- | --- | --- |
| `app/backend/src/main/resources/db/migration/V25__admin_ai_and_user_query_indexes.sql` | 新增 | 4 条索引（AI×2、用户×2），逐条中文注释 |
| `app/backend/src/main/java/com/jiyu/media/application/MediaService.java` | 修改 | cleanupOrphans 改 NOT_SUPPORTED + 逐项 REQUIRES_NEW 条件软删，提交后删文件，失败 WARN |
| `app/backend/src/main/java/com/jiyu/media/infrastructure/persistence/MediaFileMapper.java` | 修改 | 新增 `softDeleteIfOrphan`（完整引用谓词的原子条件 UPDATE） |
| `app/backend/src/test/java/com/jiyu/media/MediaIntegrationTest.java` | 修改 | 陈旧候选引用保护（五匹配条件/隐藏帖/数字边界/重复软删）、物理删除失败残留语义用例 |
| `app/backend/scripts/perf/measure-media-gc.mjs` | 新增 | GC/批查正确性测量：固定 jiyu_test、MEDIA 根与库校验、竞态注入（pg_blocking_pids 定位）、finally 复位与夹具清理 |
| `docs/plan/模块优化C账号权限管理端与媒体轮-v1.md` | 新增 | 停止报告（§1–8）+ 授权修复与续作记录（§9，11 张指标卡） |

推荐阅读顺序：

1. 执行记录 §二（GC 缺陷实证表）→ §9.2（修复 diff、竞态复验、残留语义）→ §9.3（发布侧先在缺口记录，**待所有者裁决**）。
2. `MediaFileMapper.softDeleteIfOrphan`：与 `selectReferencesByMediaIds`/`countReferences` 三方谓词逐字比对。
3. `MediaService.cleanupOrphans`：NOT_SUPPORTED + REQUIRES_NEW 的事务边界与"软删提交后才删文件"顺序。
4. `V25` 与执行记录 §9.4（受控对照表，含概览候选 2.08 倍退化的放弃证据）。
5. §五/§9.6 鉴权矩阵与 §9.5 指标卡结案更新。

## 三、行为差异与兼容影响

- **GC 行为（有意的安全修复）**：清理计数语义从"软删计数"保持不变，但删除决策从快照驱动变为逐项原子条件驱动；新增软删已提交但物理删除失败的**已文档残留语义**（磁盘文件留下、元数据已删、WARN 日志，本轮未实现残留回收）。
- **API 契约**：零变化（GC 仍是管理端 count 返回；发布路径未改——**发布不校验媒体存在/活跃的先在缺口仅记录未修**，属所有者待决事项）。
- **查询语义**：160 组用户分页 + AI 分组/趋势逐值等价；概览未改 SQL。
- **鉴权**：零代码改动，纯采样。
- **依赖/扩展**：零新增（pg_trgm 未安装）。
- **已知留白（如实放弃，非遗漏）**：AI 全历史 COUNT/AVG/SUM 与会话总数仍随日志量线性；任意子串搜索仍全表扫；概览 33 子查询保留原 SQL；媒体列表全量读取/内存分页维持现状；GC 频率/大批量删除时延未采样。

## 四、独立验证

1. **范围**：`git status` 恰为上述 6 个路径；前端、prototypes、既有迁移（V23/V24）、packages、锁文件零改动。
2. **GC 缺陷与修复（评审全程亲验）**：
   - 缺陷确认：读 `MediaService.cleanupOrphans` 原始代码（快照→循环物理删→softDelete，无重查）+ 执行者 `media-gc-before.json` 的 `GC_DELETED_NEWLY_REFERENCED_MEDIA` finding（mediaId=7、references=1、fileExists=false）；
   - 谓词等价：`softDeleteIfOrphan` 的三组 NOT EXISTS 与 `selectReferencesByMediaIds` 两分支 UNION、`countReferences` 逐字符比对一致（post.images 正则数字边界、post.video_url/article.cover_url/sys_user.avatar_url 精确 URL、article.content 正则）；
   - **竞态复测（评审自建隔离实例 18093 + 独立运行 GC 脚本）**：脚本退出 0，`findings=[]`、`failures=[]`——barrier 8 行锁阻塞期间 victim 7 被提交真实引用（references=1），cleanup count=1 仅删 barrier 8，**victim7 deleted=false、fileExists=true、GET 200/BINARY**；`resetCompleted=true`、自有夹具文件清理=true。同一脚本同一场景在修复前退出 2 误删 1（保留证据），修复后通过——修复有效。
3. **门禁（评审实跑）**：`mvn -q verify` 退出码 0；六类定向集成测试退出码 0。
4. **两库 schema（评审 psql 实查）**：`jiyu` 与 `jiyu_test` 均 **V25、checksum `1828409521`**、4 条 `_v25` 索引齐备且两库 indexdef 哈希一致。
5. **SQL 主张（评审独立执行 `sql-replay-v25.mjs`，事务内撤索引 before/ROLLBACK）**：11 组查询 160 项等价检查全过；关键数字复现——ai-errors 9.6–14.4→1.1–2.5ms、ai-trend 9.4–13.3→4.1–4.5ms、users-latest 104–189→0.04–0.08ms、users-status 9.6–11.8→0.06ms、users-status-sort 131–233→0.05–0.12ms；**ai-stats（95–141→106–109）、users-keyword（115–186 仍 Seq）、overview（248–448 无稳定收益）均无改善**——与三张如实放弃卡一致，无粉饰。
6. **浏览器（执行者证据 `browser.json` 评审复核）**：12 组（管理端 /users、/ai、/media、/ × 1440/390 + 用户端 /me favorites/intents × 1440/390）全部零溢出、valid、API 200/OK，双端真实 UI 登录，零运行时错误。
7. **脚本安全**：`measure-media-gc.mjs` 固定 jiyu_test + `current_database()` 校验 + MEDIA 根必须在 TEMP/jiyu28 内 + 后端 MEDIA 根匹配校验 + finally 复位与夹具清理——评审在错误媒体根下被正确拒绝（脚本拒跑），安全设计有效。

**评审过程事件披露**：评审曾误用迁移前时代的 `sql-candidates.mjs` 于已迁移库，其 finally 分支删除了 jiyu_test 的 4 条 V25 索引；**当即用 V25 原文 DDL 恢复**，恢复后索引数 4/4、indexdef 与主库哈希一致（flyway_schema_history 未受影响，两库仍 25/25 同 checksum）。后续 replay 均在恢复后执行。该事件无残留影响，如实记录。

## 五、偏差与留白

- **发布侧媒体校验缺口（待所有者裁决，本轮未修）**：`CommunityService.validatePostMedia` 仅校验图片/视频互斥，不校验媒体存在/活跃/归属——用户可引用已清理媒体的 URL，属与 GC 竞态无关的先在缺口（执行记录 §9.3）。候选修法（发布/编辑校验媒体活跃+归属）属行为变更，需所有者拍板契约与存量兼容。
- **GC 残留语义**：软删已提交但物理删除失败时磁盘文件残留（WARN 日志），本轮未实现残留回收；有集成测试锁定该语义，不声称零残留。
- **GC 与发布的跨资源边界**：条件软删保护"删除语句快照前已提交"的引用；在发布不校验媒体的前提下，不声称与发布端构成全局互斥（§9.3 如实声明）。
- **性能留白（如实放弃）**：AI 全历史聚合/会话总数线性、任意子串搜索、概览 33 子查询、媒体内存分页；概览合并候选实测退化 2.08 倍（证据保留）。
- **鉴权未采格**：30 分钟 access 自然到期窗口（按审批指令未等待）、URL 级 ADMIN 403（生产无角色 matcher 端点可采）；已采 40 格结案为"已采样格全部符合契约"。
- **迁移命名**：V25 索引名带 `_v25` 后缀（此前索引无此惯例）——功能无影响，风格上略偏，记录备查。
- **未执行**：GC 频率/批量删除性能；移动真机/Safari/Firefox；`format:check` 之外前端门禁（前端零改动）。
- 本记录结论段由评审维护；执行者停止报告与 §九均未自评验收结论。
