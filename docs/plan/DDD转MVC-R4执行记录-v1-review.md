# DDD 转 MVC R4 审核记录 v1

> 日期：2026-11-01。
> 依据：行动指南 R4、R3 审核第5节及 R4 执行记录。审查仅覆盖本轮 community/interaction/media 迁移，不重开 R0–R3。

## 1. 结论

**R4 审核通过，允许同一 Codex 会话仅进入 R5：auth、user、admin。** 未发现本轮新增正确性缺陷。

Codex 的测试受本地 Maven tracking file 写权限阻塞，未执行测试；该记录保持原样。本次放行依据是代码等价核查与审核方当前正常环境独立 clean verify 成功，不是把 Codex 编译或历史报告当成测试通过。

## 2. 独立实现核验

- community 17 类、interaction 13 类、media 11 类，共41个迁移类；去除 package/import 并应用已通过的跨批 FQCN 映射后，全部主体与基线一致。
- community/CommentMapper.xml、PostMapper.xml 应用完整类名映射后与基线全文一致；SQL、列、条件、排序、结果构造映射未变。
- 内容可见性、反枚举、归属权限、计数、事务入口、advisory lock/key/顺序未见本轮改写。
- MediaStorage 抽象、Range/206/416、路径、引用保护、GC 防误删、TransactionTemplate 及文件系统协作保持。
- 跨模块投影、调用方与测试类型引用未见遗漏；R1 的 media.config 保留，不提前实施 R5。
- POM、Flyway 和前端相对基线无差异；未引新框架或改数据库结构。

## 3. 审核方独立验证

```bash
mvn -q -f app/backend/pom.xml clean verify
```

**exit 0；22份 Surefire 报告，113 tests、0 failures、0 errors、0 skipped**。本次报告时间为 2026-11-01 23:24:39–23:25:33。

指定回归包含在独立全量执行中：

| 类 | tests | failures/errors/skipped |
| --- | ---: | --- |
| CommunityIntegrationTest | 7 | 0/0/0 |
| AdminContentIntegrationTest | 2 | 0/0/0 |
| InteractionIntegrationTest | 7 | 0/0/0 |
| MediaIntegrationTest | 15 | 0/0/0 |

`git diff --check` 无空白错误，存在既有 LF/CRLF 提示。日志为当前环境 `/tmp/jiyu-r4-review-clean-verify-20261101.log`，不直接入库或外发。

没有修改 Maven 仓库 ACL、没有提权/强制解除文件锁、没有修改 settings 或为 Codex 绕开其失败路径。两个进程的构建环境结果不同，不将其描述为已经修复了 Codex 本地仓库权限问题。后续若其测试仍受阻，应如实记录，最终门禁继续使用明确记录来源的正常环境结果。

## 4. 保留边界

- 测试覆盖是现有113条与静态等价，不声称额外完成了所有媒体GC/互动并发排列的独立压力验证。
- 没有新增浏览器、真实 Redis、真实模型或真实连接取消验证；这些能力保持既有待验，不因源码迁移通过而扩写为已测。
- 不操作共享Redis，不安装中间件、不创建账号或改密码，不提交或推送。
- 多批次未提交迁移及用户资产继续保留，不重写已确认基线。

## 5. R5 交接边界

1. 阅读行动指南 R5，只完整迁移 auth/user/admin，既有 config 归位不重做；Store 接口/内存和Redis实现保留必要抽象并归入 auth.store，邮件类型归 auth.mail。
2. 保留 common.security 与 common.web，不引入第二套JWT/会话机制，不改变RS256、claims、刷新轮换/吊销、验证码用途/限流、防枚举、禁用账号、强制改密和权限语义。
3. 同步 UserMapper 与 admin projection 的 Java/XML 引用、枚举 javaType 和全部调用方/测试，SQL/结果顺序/DTO/表结构保持。
4. 不改密码/日志/邮件等既有业务行为来扩展范围；发现原有问题登记，不夹带修复。
5. 回归 AuthIntegrationTest、AccountIntegrationTest、AdminUserIntegrationTest、UserMapperIntegrationTest、AuthRedisKeysTest、InMemoryAuthStoreConcurrencyTest 及安全测试，最终 clean verify。仓库权限受阻则停止受阻命令并如实报告，不提权、不修改ACL或构建仓库配置。
6. 新建独立R5执行记录，完整移动/引用清单、推荐阅读顺序、静态/自动化/待验来源分开；不把内存Store测试作为真实Redis结果。
7. 保留既有未提交改动、审核结论与无关资产，不整仓reset/clean，不commit/push，不提前R6。
8. 完成后停止，由Claude独立审核，用户无需复制提示词。
