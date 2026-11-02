# DDD 转 MVC R5 审核记录 v1

> 日期：2026-11-01。
> 依据：行动指南 R5、R4 审核第5节、R5 执行记录。Git 基线仍为 a641be6，R1–R4 是已经审核的既有未提交迁移。

## 1. 已独立完成的验证

- 33 个主代码类型：auth 19、user 5、admin 9。应用各批旧→新完整类名映射并去除 package/import 后，主体全部与基线一致。
- UserMapper.xml、AdminOverviewMapper.xml 只变化类型引用；映射后全文与基线一致，SQL、枚举映射、projection 构造参数顺序未变。
- UserMapperIntegrationTest、AuthRedisKeysTest、InMemoryAuthStoreConcurrencyTest 路径/package 已同步，测试主体与断言保持。
- common.security/common.web、POM、Flyway、运行配置、前端相对基线无变化；没有第二套 JWT 或会话机制。
- 当前暂存区无文件，HEAD 仍为 a641be6；未提交或推送。

## 2. 审核方独立全量验证

```bash
mvn -q -f app/backend/pom.xml clean verify
```

结果：**exit 0，22份报告，113 tests、0 failures、0 errors、0 skipped**。本次报告时间为 2026-11-01 23:44:12–23:45:10。

包含账号5、管理员用户3、认证9、Redis键名1、内存Store并发2、JWT6、UserMapper2及异常处理等现有回归。`git diff --check` 无空白错误，保留既有换行提示。

日志：当前环境 `/tmp/jiyu-r5-review-clean-verify-20261101.log`，不原样提交或外发。

Codex 原先 clean/compile/testCompile 成功、Surefire 因其本地 tracking file 写权限退出的记录保持原样。此次成功由审核方正常环境独立取得；未改其ACL、settings或仓库，不宣称修复了其执行环境。

## 3. 边界及偏差

- 真实 Redis、真实邮件、浏览器与外部模型未运行；内存替身测试不等于生产 Redis 验证。
- VerificationCodeCheck 作为原子验证码消费的结果枚举归 auth.store，与原逐文件映射建议的 service 不同；根据其唯一职责和调用关系，本次接受这项内聚性归类，不要求为无行为价值的路径再迁移。
- 原113条测试不等于全新完整身份矩阵实测；仅认可实际执行的断言和源码等价，不扩大覆盖声称。
- 既有文档与用户资产继续保留，不夹带修复旧安全/邮件业务问题，不重开先前批次。

## 4. 代码审核结论

**R5 审核通过，未发现本轮新增正确性缺陷。允许 Codex 仅进入 R6 AI 迁移与最终收口，完成后停止，由 Claude 最终审核。**

## 5. R6 交接与最终验收要求

1. 按指南迁移 AI controller/service/mapper/entity/dto/projection/enums/store，保留 R1 config；不改流式事件协议、上游取消/配额/日志正文隔离、SQL、DTO或模型能力，不调用真实模型，不做付费质量评测。
2. 完成所有模块 package-info 的当前 MVC 说明；扫描生产/测试/XML/配置/脚本的旧FQCN和旧目录；历史文档保留事实并标注迁移指针，不机械改写历史评审结论。
3. 在现有测试依赖下实现指南 §6.1 的 MvcArchitectureTest：包与目录一致、无旧业务层包、Controller不依赖Mapper、Service不依赖Controller/业务web、entity/projection不反向依赖Service/Controller、XML namespace/type/resultType/javaType项目类型可解析。检测完整源码的FQCN/静态import，正确放行框架别名并说明检测边界；不要以空正则/仅当前正确代码断言代替实际约束，不引新依赖。
4. 根README、docs入口、当前代码规范/工程骨架、知识库当前架构页及实际用作当前入口的架构图源同步；飞书导入包/历史资料不批量覆盖，不对外发布。
5. 保留全部原113条测试和断言；执行AI定向、最终clean verify、正式前端typecheck/build、旧包扫描及完整文件清单。若权限阻塞如实报告，由Claude正常环境独立验证，不改ACL/仓库配置或提权。
6. HTTP端点、JSON字段、校验/默认值、错误码/状态、SSE及媒体契约与R0/后续校正基线比对；元数据/生成ID归一化应有白名单，不删除业务字段来换等价。
7. 全站关键业务浏览器冒烟、真实Redis、真实连接取消等若仍缺环境，逐项列待验与所需协助，不冒称完成，也不自行建账号/改密码/启容器/安装浏览器。R2手动通过仅适用于当时商品冒烟，不扩写为全站最终已验收。
8. 创建独立R6执行记录与全量迁移总结/后续待验清单。最终交付明确区分“代码迁移完成”“自动化通过”“真实环境待验”，不得自称评审通过。
9. 保留用户资产和所有未提交修改/评审结论，不整仓reset/clean，不commit/push，不在R6后自建新优化任务。交付后停止，由Claude终审并决定是否需要用户协助。
