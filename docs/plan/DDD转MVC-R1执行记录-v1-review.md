# DDD 转 MVC R1 审核记录 v1

> 审核日期：2026-11-01。
> 实现基线：`a641be60347a9a236e26d4e944576318da0d47a7`，当前分支 `refactor/ddd-to-mvc`。
> 执行记录当前位于 `DDD转MVC-R0基线与迁移映射-v1.md` §14。该位置与指南的独立轮次文档命名不同，作为本轮非阻塞文档偏差接受；后续轮次应恢复独立执行记录，不继续往 R0 追加。

## 1. 结论

**R1 审核通过，允许 Codex 按指南仅进入 R2 商品模块试点。未发现本轮引入的正确性缺陷。** 不重开已关闭的 R0 契约和基线归档问题。

通过范围是公共 Redis 门面目录与 AI/Auth/Media 配置类型归位、相应引用修正和 test profile 回归；不表示真实 Redis 运行验证或 AI 真实连接取消已通过。

## 2. 变更核验

- 九个迁移类全部按 R1 目标归位：RedisStringStore；AiProperties、AiConfiguration；AdminAccountInitializer、AdminProperties、AuthPropertiesConfiguration、AuthSecurityProperties；MediaConfiguration、MediaProperties。
- 对照基线，排除 package/import 后九个类主体逐项一致，没有发现属性前缀、默认值、初始化逻辑、Bean 注解或行为改写。
- 调用方及初始化器测试修改限于引用；没有提前迁移 product，也没有更改 SQL、Flyway、POM、前端业务或 JWT 内部逻辑。
- Spring 扫描仍覆盖新包；配置属性注册、初始化器和 test 内存替身边界未见本轮破坏。
- 原有两份 R0 未提交审核文档更新得到保留；无关未跟踪资产仍未纳入提交，本轮未提交或推送。

## 3. 审核方独立验证

命令从仓库根目录通过 `-f app/backend/pom.xml` 执行；测试实际日志显示 test profile 和 `jdbc:postgresql://localhost:5432/jiyu_test`，Flyway 校验 25 项，未新增迁移。

| 命令 | 结果 |
| --- | --- |
| `mvn -q -f app/backend/pom.xml -DskipTests compile` | exit 0，仅作为编译检查，不冒充测试 |
| `mvn -q -f app/backend/pom.xml -Dtest=JwtTokenProviderTest,GlobalExceptionHandlerTest,AdminAccountInitializerTest test` | exit 0，三个定向类通过 |
| `mvn -q -f app/backend/pom.xml verify` | exit 0，22 份报告、113 tests、0 failures/errors/skipped |
| `mvn -q -f app/backend/pom.xml clean verify` | exit 0，22 份报告、113 tests、0 failures/errors/skipped；包含 AiConfigurationGuardTest，覆盖 R1 全部指定测试类 |
| `git diff --check` | 无空白错误，已有 LF/CRLF 提示不作为语义差异 |

最终 clean verify 报告时间为 2026-11-01 17:16:52–17:17:34，晚于被审 Java 源码。

初查 Codex 报告虽为本轮新报告，但早于部分源码时间；审核方因此没有直接认定最终状态已测。增量 verify 后还发现旧 `auth/application/AuthSecurityProperties.class` 残留，随后执行 clean verify，确认旧类已不存在且全部测试仍通过。这是构建产物清理，不是要求修改业务代码的返修缺陷。

完整日志保存在当前环境 `/tmp/jiyu-r1-review-verify-20261101.log` 与 `/tmp/jiyu-r1-review-clean-verify-20261101.log`；包含测试过程输出，不应原样提交或对外发布。Surefire 报告位于 `app/backend/target/surefire-reports`。Mockito 动态 agent 与 PostgreSQL/Flyway 兼容性警告仍存在，测试未失败。

## 4. 已知验证边界

- 测试使用内存 Store，不覆盖真实 Redis 键名/TTL/Lua/吊销/配额的实际服务端执行。隔离 Redis 环境尚未提供，继续保留 smoke 待验，不自行写共享实例、不安装中间件。此次只认可生产适配器的静态引用与编译，没有宣称生产 Redis 行为已验证。
- AI 真实连接取消后的 partial/incomplete/日志持久化仍按 AI 批次补证据。
- 未运行前端构建或浏览器：R1 没有前端/HTTP 契约改动，不要求因此扩大本批验证。
- 本次 clean verify 仅清理 Maven target，不清理未跟踪用户资产；未运行 reset SQL、真实模型请求或主库操作。

## 5. R2 放行范围与交付要求

1. 仅执行商品模块完整垂直迁移，按指南 R2 处理 controller/service/mapper/entity/dto/projection/enums/constants；ProductConstants 进入 constants，common.web 保留。
2. 同批更新所有真实调用方和测试的 import，以及 product XML namespace、resultType 等完整类名；不得改写 SQL、DTO 字段、权限、库存口径和事务。
3. 先保存本批必要验证证据并识别当前未提交 R1 源码与评审文档，不 reset/覆盖。R1 放行不是自动提交或推送授权；若要形成独立 R1 提交，先取得所有者授权，不重写基线历史。
4. R2 单独建立 `docs/plan/DDD转MVC-R2执行记录-v1.md`，列出完整移动/引用文件清单、推荐阅读顺序、命令/测试分布、HTTP 等价与商品浏览器冒烟证据、未执行项。不要再把新轮次塞入 R0 文档。
5. 包迁移后的最终验收使用 clean verify，避免旧 FQCN class 掩盖遗漏；定向商品/购物车/订单/互动回归和指南要求的冒烟照常执行。
6. R2 完成后停止，交 Claude 审核，不提前进入 R3。不引新依赖、不动数据库结构、不自动调用真实模型、不自动 commit/push。
