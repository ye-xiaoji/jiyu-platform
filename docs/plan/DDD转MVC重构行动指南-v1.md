# DDD 转 MVC 重构行动指南 v1

> 日期：2026-10-31。
> 分支：`refactor/ddd-to-mvc`，从 `dev` 的 `7d6f64c` 创建。
> 分工：Claude 负责方案与独立审核；Codex 负责实现、自测、交付记录；所有者负责基线归档、环境协助和需要扩大范围的决策。
> 状态：行动指南，**尚未实施、尚未运行构建或测试，不代表重构已通过审核**。

## 1. 目标与结论

将后端由 DDD 风格的目录组织改为**按业务模块组织的 MVC 三层结构**：Controller → Service → Mapper。保留现有产品能力、HTTP 契约、数据库与并发保障，减少理解和维护目录的成本。

当前工程本来就使用 Spring MVC，`application` 中的 Service 已经直接调用 MyBatis Mapper，`domain` 主要承载枚举与常量。因此，这不是从一种 Web 框架迁往另一种框架，也不是重写领域模型；主要工作是**目录重组、职责明确、DTO 脱离 Controller 包、消除旧包名与文档冲突**。

### 1.1 已选定的技术方案

| 项目 | 决定 | 原因 |
| --- | --- | --- |
| 应用形态 | 保留单仓库、模块化单体 | 不引入服务拆分、分布式事务与额外部署成本 |
| 后端基础 | 保留 Java 21、Spring Boot 3.4.5、Spring MVC | 当前已满足需求；框架升级不与架构迁移混做 |
| 持久层 | 保留 MyBatis-Plus 3.5.17、PostgreSQL、Flyway | 已有手写 SQL、索引与并发逻辑不应重写 |
| 安全与辅助能力 | 保留 Spring Security、JJWT、Redis 及现有认证机制 | MVC 不意味着降低安全要求 |
| AI | 保留 Spring AI BOM 1.0.3 与现有模型 starter | 不更换模型接入方式，不引 WebFlux、向量库或网关 |
| 前端 | 原样保留 Vue 用户端、管理端与共享包 | HTTP 不变，前端原则上不需要配合改动 |
| Service 形式 | 默认具体类 + `@Service` | 不批量制造只有一个实现的 `IService/ServiceImpl` |
| 数据模型 | 保留 `XxxDO`、`BaseDO` 命名，移入 `entity` | 目录简化不要求同步重命名全部 Java 类型 |
| 对外对象 | 现有 `XxxDtos` 容器移入 `dto`，内部 record 先保留 | 避免一次同时改变包名、类型名与序列化行为 |

不采用：JPA 替换 MyBatis、微服务拆分、全项目扁平化、统一 CRUD 基类、为所有 Service 加接口、为所有 DO 加一套同字段的领域实体、按参考项目整套复制依赖。

### 1.2 本轮边界

**做：** 后端 Java 包迁移、Java/XML/测试引用修正、DTO 位置调整、必要的架构约束测试、当前规范与文档入口同步。

**不做：** 新功能、业务规则修正、性能 SQL 重写、数据库 schema 变更、认证协议更换、Redis 键改名、前端视觉修改、媒体文件搬迁、依赖升级、全仓格式整理。

若发现旧缺陷，单独登记；阻塞行为等价验收时先交评审裁决，不能借重构悄悄修复。安全上不宜继续运行的缺陷应立即停止相关验证并报告。

## 2. 已核实的当前工程事实

### 2.1 规模与结构

本次只读盘点时，主代码共 185 个 Java 文件，测试共 23 个 `*Test.java` 文件（包含未跟踪的购物车并发测试），Mapper XML 共 10 个。数量仅为快照，不作为测试用例数。

业务模块：`admin`、`ai`、`auth`、`cart`、`community`、`intent`、`interaction`、`media`、`order`、`product`、`user`；公共能力位于 `common`。

- 启动类：`app/backend/src/main/java/com/jiyu/JiyuApplication.java`，已有 `@EnableScheduling`。
- `product/application/ProductQueryService.java` 直接依赖 Mapper，并引用 `product/web/ProductDtos`、`ProductQuery`。
- `cart/application/CartService.java`、`order/application/OrderService.java` 已承担事务与业务编排，不能把这些逻辑搬入 Controller。
- `user/infrastructure/persistence/UserMapper.java` 引用 `admin` 的查询投影；XML 也引用该类型，不能只按模块内 import 搜索。
- XML 包含 namespace、resultType、resultMap 的 type、constructor arg 的 javaType 等完整类名。
- `application.yml` 的 Mapper 资源路径为 `classpath*:mapper/**/*.xml`。保留 XML 资源目录，可以减少配置变更。
- `AbstractIntegrationTest` 使用真实 Spring 上下文、`test` profile、事务和 `AiTestConfiguration`，不是 H2 单元测试。
- 当前迁移最高版本为 V25；根 README 仍有“当前 V22”等过期说明，需要在文档收口时核实修正。

### 2.2 现有未提交工作必须保留

建分支时，14 个已跟踪文件存在修改，另有多项未跟踪文件。重要内容包括：

- `CartService`、`CartItemMapper` 的原子加购及冲突处理；
- `OrderService` 的金额溢出保护与相关测试；
- `JwtTokenProvider` 及安全测试；
- `ProductConstants`、`ProductMapper`、`AdminProductDtos` 与商品测试；
- `application-dev.yml`、用户端 `MeView.vue`；
- 未跟踪的 `CartConcurrencyIntegrationTest.java`、文档、临时目录和 `http-client.env.json`。

这些内容**不因新建分支自动成为 Git 提交**。不得以 `git reset --hard`、`git clean`、批量 checkout、覆盖文件等方式“清理基线”。不得把临时目录、凭据或不相关文件一并加入提交。

### 2.3 规范与实现不一致项

1. `docs/rules/代码质量规范-v1.md` §4.1 要求 DDD 分层，与本次目标冲突：由本指南替代该节的后端分层约定，其他安全、注释、数据等规则继续生效；R0 同步修正文档，不能让 Codex 两边择一猜测。
2. 同规范称 Spotless 已上线并绑定 verify，但当前 `pom.xml` 未声明 Spotless 插件。R0 检查有效 POM 后记录事实；未配置时不得宣称已执行格式门禁，也不要擅自加插件并全仓格式化。
3. 旧工程骨架中的“未实现登录/业务”等阶段描述已经过期。收口时标明历史状态，不照旧限制本次工作。
4. `common/web` 中有稳定的 HTTP 公共能力；保留它不等于业务模块未迁完。完成度扫描须区分允许保留的公共包与旧业务包。

## 3. 目标目录与依赖规则

### 3.1 目标样例

```text
com.jiyu
├── JiyuApplication.java
├── common
│   ├── config
│   ├── error
│   ├── persistence         # BaseDO，保留
│   ├── security            # 认证过滤器、JWT、安全配置，保留
│   ├── web                 # ApiResponse、分页、异常处理、健康接口，保留
│   └── redis               # RedisStringStore
├── product
│   ├── controller          # ProductController、AdminProductController、CategoryController
│   ├── service             # ProductQueryService、AdminProductService、CategoryService
│   ├── mapper              # ProductMapper、ProductSkuMapper、CategoryMapper
│   ├── entity              # ProductDO、ProductSkuDO、CategoryDO
│   ├── dto                 # ProductDtos、AdminProductDtos、ProductQuery
│   ├── projection          # ProductPageRow、ProductAdminPageRow
│   ├── enums               # ProductStatus、SkuStatus、StockLevel
│   └── constants           # ProductConstants
└── 其他业务模块             # 按实际职责创建相应子包，不创建空目录
```

这里的 MVC 是前后端分离下的工程惯用说法：Controller 接 HTTP，Service 实现业务，Mapper 访问数据库，JSON DTO/前端负责呈现；**不引入 Thymeleaf/JSP，不把数据库实体当作 View**。

### 3.2 完整迁移规则

| 原位置/职责 | 目标 | 约束 |
| --- | --- | --- |
| `<模块>.web.*Controller` | `<模块>.controller` | HTTP 路由、注解、权限、返回结构不变 |
| `<模块>.web.*Dtos`、`ProductQuery` | `<模块>.dto` | 首轮保持外层类名、record 名与字段不变，允许入参与出参暂同容器 |
| `<模块>.application.*Service` | `<模块>.service` | 方法签名、事务和业务步骤不变 |
| `OrderNoGenerator`、`VerificationCodeCheck` 等非配置业务辅助类型 | 对应模块 `.service` | 保持类名，不为凑层次建立接口 |
| `application` 或 `infrastructure` 中 `*Properties`、配置类、初始化装配类 | 对应模块 `.config` | 包括 `AdminAccountInitializer`；保持注解、初始化时机和属性前缀 |
| `infrastructure.persistence.*Mapper` | 对应模块 `.mapper` | 同步修改 XML namespace |
| `infrastructure.persistence.*DO` | 对应模块 `.entity` | 保留表名、字段映射、继承和审计行为 |
| 各种 `*Row` 查询投影 | 原所属模块 `.projection` | 不冒充持久化实体，不直接作为公开 HTTP 响应 |
| `domain` 中枚举 | 对应模块 `.enums` | 保留枚举常量、序列化与数据库取值 |
| `domain` 中常量类 | 对应模块 `.constants` | 不重算/更改阈值 |
| auth 的 Store 接口及内存/Redis 实现、`AuthRedisKeys` | `auth.store` | 分别从 application 与 infrastructure/storage 汇入；保留 profile/条件装配 |
| AI quota Store、内存/Redis 实现、键规则 | `ai.store` | 保留限额与原子操作语义 |
| `EmailSender`、`ConsoleEmailSender` | `auth.mail` | 仅迁移，不在本轮实现真实邮件服务 |
| `MediaStorage`、`LocalMediaStorage` | `media.storage` | 文件系统不属于 Mapper，不删掉确有必要的接口 |
| `common.infrastructure.redis.RedisStringStore` | `common.redis` | 统一门面继续保留 |
| 各模块 `package-info.java` | 原模块根包更新说明 | 不写仍存在 DDD 三层的过期说明 |

R0 必须补齐**每个现有主代码文件**的旧 FQCN → 新 FQCN 清单，上表未列出的类型先按职责归类并提交审核，不自行留下 `application/infrastructure/domain` 孤岛。资源目录 `resources/mapper/<模块>`、Flyway SQL 和测试业务分组原则上保留。

### 3.3 职责和依赖

- Controller：绑定、校验参数，取得当前身份，调用 Service，封装响应；不能注入 Mapper、拼 SQL、承担事务与状态机。
- Service：业务规则、权限归属判断、事务、并发流程和 DTO 组装；不依赖 `.controller`，也不依赖 HTTP 的 Request/Response/Authentication 对象。
- Mapper：SQL、DO 和查询投影；不依赖 Controller、Service 或 HTTP DTO，不为追求纯粹架构重写既有 SQL。
- entity / projection / enums / constants：不依赖 Controller、Service；实体继续使用 MyBatis 注解，不要求“框架无关”。
- dto：可用 Jakarta Validation、Jackson、分页及业务枚举；不引用 Controller、Mapper、DO 或 Service，不暴露数据库实体。
- config / store / storage / mail：保留有实际价值的基础设施封装，MVC 不等于所有东西都塞进三层。
- 禁止构造器循环依赖，禁止用 `@Lazy` 或开启允许循环引用来掩盖新增的循环。

**跨业务访问的渐进策略：** R0 记录现有跨模块 Service/Mapper/投影依赖；本轮允许等价保留这些依赖，例如订单访问商品库存 Mapper、UserMapper 返回 admin 查询投影。不要为“模块解耦”把它们一并改成跨 Service 的多段读写，避免破坏事务和锁顺序。未来新增能力优先经业务 Service；本轮不新增跨模块 Mapper 依赖，也不新增模块间循环。Controller 仍不得直接访问任何模块的 Mapper。

**不强制逐个拆 DTO：** 本轮让 `XxxDtos` 从 web 移到 dto 即可。独立 `Request/Response/VO` 拆分属于后续可选小批次，不能作为本次验收必要条件；真要做，需先单独评审命名与 JSON 等价测试。

## 4. 必须冻结的行为契约

### 4.1 HTTP、数据和运行

- 路径、HTTP 方法、请求字段、验证约束、默认值、分页、排序及响应字段保持不变。
- `ApiResponse` 及错误码保持不变；不借本轮把“HTTP 200 + 业务错误码”统一改为 4xx。
- 保留例外：`AI_SESSION_NOT_FOUND` 的 404、安全的 401/403、框架 4xx/5xx；媒体与流式接口不能强套 JSON 信封。
- JSON 的 boolean 字段（例如 `isFavorited`）、null、枚举、时间、金额单位与精度必须对比；金额继续以分表示。
- 保留所有 `@TableName`、`@TableId`、`@Version`、自动填充和枚举映射，不新增 `@TableLogic`。
- 不新增或改写 Flyway 迁移；包名迁移不需要改表名，不修改既有迁移 checksum。
- 不改 Redis 键格式、hash、TTL、序列化或原子操作。不因 store 迁移丢掉测试内存实现与生产 Redis 实现的隔离。
- 启动类仍覆盖业务包；保留定时任务配置、profile、条件注解及 ConfigurationProperties 注册。
- 后端启动工作目录保持 `app/backend`，媒体相对路径 `var/media` 不变；不移动现存文件。

### 4.2 各模块高风险项

| 业务 | 必须保留并复测 |
| --- | --- |
| auth / user / common.security | RS256、签名与 claims 校验、刷新轮换和吊销、验证码用途/次数/冷却/限流、防枚举、禁用账号、强制改密、方法级与 URL 级权限 |
| product / cart | 商品可见性与 SKU 状态、库存展示口径、原子加购、唯一键冲突回退、最大购买数量、乐观锁冲突码、金额溢出拒绝 |
| order | 幂等键、订单号冲突处理、购物车行锁和消费顺序、条件扣库存、快照、同事务回滚、支付/取消/超时互斥及库存恰好恢复一次 |
| community / interaction | 内容可见性和反枚举、本人写入权限、点赞收藏唯一关系、计数一致性、PostgreSQL advisory transaction lock 及既有锁顺序 |
| intent / admin | 待处理意向去重、允许的状态迁移、用户/管理员数据范围、后台脱敏、查询筛选和分页排序 |
| media | 上传类型/大小/权限、Range/响应头、引用保护、GC 防误删、数据库事务与文件系统操作的既有配合 |
| ai | 无密钥启动与业务守卫、本人会话、管理员统计无正文、SSE 事件/完成/错误/取消、上游取消、额度归还/扣除、日志与正文隔离 |

迁移 `@Transactional` 方法时，保留可见性、方法注解、代理调用路径、传播和回滚条件。不能顺便拆成同类自调用，也不能把事务挪到 private 方法。`@Scheduled` 与 `TransactionTemplate` 的迁移同样需要检查，不能只搜索注解事务。

## 5. 分批行动与审核闸门

**每批完成即停，提交证据供 Claude 审核；未经本批放行，不进入下一批。** 每批保持可以编译和运行，禁止迁到一半的 Mapper/DTO 提交。提交和推送需要所有者明确授权，不默认执行。

### R0：基线和开工准备（先交这一批，不迁业务代码）

1. 记录 `git status --short`、分支、HEAD、全部已跟踪与未跟踪改动的归属。由所有者确认哪些既有业务修改纳入重构起点；优先由所有者审阅后选择性提交基线。
2. 特别检查 `http-client.env.json` 是否含敏感值，不能把它当成普通源码提交；不要把其内容写入报告。临时目录和历史资产不自动纳入重构。
3. 若所有者暂不提交，需提供受保护的本地备份与文件哈希清单，并明确这不等于可供 Git 回退的基线；基线未确认不得开始文件移动。不由执行者擅自 stash 未跟踪资产。
4. 生成逐文件迁移清单与现有跨模块依赖清单；冻结 HTTP 端点清单与代表性请求响应。记录普通 JSON、SSE、媒体三类契约。
5. 检查工具链、有效 POM 与测试库连接。禁止使用主库跑集成测试、禁止擅自运行 `scripts/reset-jiyu-test.sql`。
6. 在明确的测试环境运行原有 `mvn verify`，记录总 tests/failures/errors/skipped 与失败项；必要时在 R0 为未被自动化覆盖的关键契约补测试，后续重构不得降低断言强度。
7. 现有并发测试须识别其独立连接、提交与清理策略：测试基类的线程绑定事务不会自动回滚工作线程写入，不可盲目统一继承。
8. 更新 `代码质量规范-v1.md` §4.1 的 MVC 目标约定及协作规则中的交付阅读顺序；说明迁移期旧包仅允许存在于尚未处理模块。格式工具按有效构建事实记录，不顺带建立新格式基线。

**交付：** `docs/plan/DDD转MVC-R0基线与迁移映射-v1.md`，含所有者基线决定、逐文件映射、HTTP/依赖清单、命令与结果、已知失败、阻塞项。含敏感配置的内容不得贴入文档。

**放行条件：** 基线可追溯，未提交工作归属明确，测试环境安全，现有失败可区分，映射覆盖所有主代码类，架构规则无冲突。

### R1：公共目录与配置归位

- 仅迁移 `common.infrastructure.redis` → `common.redis`；公共 `web/error/security/persistence/config` 原则上保留。
- 将各模块配置/属性/初始化装配类型按清单移入 `.config`，更新对应引用、测试配置与属性注册。
- 不改变 JWT、安全过滤器内部逻辑，不修改属性名、默认值和 profile。
- 若 Bean 名未变，测试使用的名称仍应相同；检查配置属性能加载、初始化器不重复执行、测试替身不与真实实现冲突。

**验证：** 上下文装配、`JwtTokenProviderTest`、`GlobalExceptionHandlerTest`、`AdminAccountInitializerTest`、`AiConfigurationGuardTest`，并执行完整 verify。

### R2：商品模块试点

- 完整迁移 product 的 controller/service/mapper/entity/dto/projection/enums/constants。
- 同批更新所有调用方与测试的 import，包括 cart/order/interaction/ai 等真实引用；不要求这些模块本批换目录。
- 修改 product XML 完整类名，不改 SQL 本体、列顺序、参数与 resultMap 构造参数顺序。
- 形成一条可阅读调用链：`ProductController → ProductQueryService → ProductMapper → ProductDO/ProductPageRow`。

**验证：** `ProductIntegrationTest`、`AdminProductIntegrationTest`，以及依赖 product 的购物车/订单/互动回归；完整 verify；商品列表/详情/管理商品浏览器冒烟。

**放行条件：** 样板结构认可，接口序列化等价，XML 实际执行成功，后续批次沿用本批规范而不是各造一套。

### R3：购物车、订单与购买意向

- 完整迁移 cart、order、intent；保留订单号辅助类与状态枚举。
- 保留 Mapper 的 `ON CONFLICT`、条件 UPDATE、行锁、受影响行数判断以及原先全部业务顺序。
- 不强制把订单调用商品/购物车 Mapper 改成 Service 调用，不拆订单事务。
- 保留定时超时取消的入口与事务执行方式，不让同一个任务注册两次。

**验证：** `CartIntegrationTest`、`CartConcurrencyIntegrationTest`、`OrderIntegrationTest`、`AdminOrderIntegrationTest`、`PurchaseIntentIntegrationTest`；并发失败回滚、支付/取消竞争、金额溢出和重复请求复验；完整 verify。

### R4：社区、互动与媒体

- 完整迁移 community、interaction、media，保留既有公共组件调用关系。
- 不把 `MediaStorage` 当作 DDD 遗留删除，不把文件写入/删除硬塞入 Mapper。
- 锁 key、加锁位置、发布和删除的引用校验、TransactionTemplate 边界均保持。

**验证：** `CommunityIntegrationTest`、`AdminContentIntegrationTest`、`InteractionIntegrationTest`、`MediaIntegrationTest`；增加或复用计数并发与媒体引用竞态证据；完整 verify；内容读写、互动、本人中心、上传/Range/删除保护冒烟。

### R5：认证、账号与后台

- 完整迁移 auth、user、admin；Store/邮件实现按 §3.2 归位。
- UserMapper 与 admin projection 的 Java/XML 引用同时处理，避免一处改成新包一处仍留旧包。
- 通用 security 留在 common，不新建另一套 Jwt 工具或会话存储。

**验证：** `AuthIntegrationTest`、`AccountIntegrationTest`、`AdminUserIntegrationTest`、`UserMapperIntegrationTest`、`AuthRedisKeysTest`、`InMemoryAuthStoreConcurrencyTest` 与相关安全测试；匿名/本人/他人/管理员/禁用/强制改密矩阵；完整 verify。

### R6：AI 与全量文档收口

- 完整迁移 ai，包括 controller/service/entity/mapper/dto/projection/enums/store，复核之前已迁的 config。
- 不拆或重写流式处理链；不开展真实模型质量评测，不花费模型调用预算。
- 完成所有模块 `package-info.java`，扫描所有生产代码、测试、XML、配置、可执行脚本中的旧 FQCN。
- 当前有效文档更新为 MVC；历史 Review/任务书保留当时事实并给迁移指针，不批量把历史 DDD 文字替换为 MVC。
- 更新根 README、`docs/README.md`、代码质量规范与工程骨架当前说明、`docs/kb/02-架构与领域模型.md`。盘点 `docs/architecture` 和 `docs/kb` 中仍用作当前入口的图源，只更新受包/层次变化影响的当前架构图；历史资料明确标注，不改外部飞书发布面。

**验证：** `AiIntegrationTest`、`AiConfigurationGuardTest`、完整 verify、前端 typecheck/build、全站关键业务冒烟、§6 静态扫描与最终审阅。

## 6. 验证命令与通过标准

以下命令由 Codex 在相应批次执行。本指南编写阶段未执行这些构建和测试。

```bash
# 后端命令均在 app/backend 执行；先按运行手册导入环境变量
java -version
mvn -version
mvn help:effective-pom
mvn verify

# 批次定向测试示例，不替代最终完整 verify
mvn -Dtest=ProductIntegrationTest,AdminProductIntegrationTest test

# 编译与测试不能只用旧 target 增量产物；R0/最终验收执行一次 clean verify
mvn clean verify

# 在 app/frontend 执行
pnpm typecheck
pnpm build

# 仓库根目录
# 不显示敏感配置内容；仅检查差异格式和变更范围
git diff --check
git diff --stat
git status --short

# 检查是否还有业务旧包引用；最终应仅剩被允许的历史文档，不应匹配这些代码位置
rg -n 'com\.jiyu\.[a-z]+\.(application|domain|infrastructure)\b' \
  app/backend/src/main app/backend/src/test app/backend/scripts

# 旧业务 web 包应清零，common.web 明确保留
rg -n 'com\.jiyu\.(admin|ai|auth|cart|community|intent|interaction|media|order|product|user)\.web\b' \
  app/backend/src/main app/backend/src/test app/backend/scripts
```

`rg` 无匹配通常退出 1，应解释为扫描通过而非命令故障；不能把扫描规则未覆盖的“目录仍存在但包已变”等问题漏掉。R0 若环境没有 rg，改用等价工具并注明。

### 6.1 必须提供的自动化保障

在现有测试依赖下新增 `app/backend/src/test/java/com/jiyu/architecture/MvcArchitectureTest.java`，不为此引入新框架。至少验证：

1. 最终主代码无旧业务分层包，且 package 与相对目录一致。
2. Controller 无 Mapper 依赖；Service 无 controller/旧 web 包依赖；entity/projection 不反向依赖 Service/Controller。
3. Mapper XML 的 namespace/type/resultType/javaType 所引用的项目类型可解析；Java 别名（如 long/string）须正确放行。
4. 如果采用源文本检查，不能只扫某一行 import：覆盖完整文件、全限定类名和静态 import；写出检测器的边界，不能声称它等价于完整字节码依赖分析。

此外，用真实集成请求覆盖每个修改过的 XML 自定义查询，尤其 user/admin 投影与嵌套 DTO，不能仅凭类可加载判定映射成功。

### 6.2 验收证据口径

- 后端所有原有测试保留，测试数、用例数、失败/错误/跳过分别记录。不能删测试、放松断言、加大范围 skip 来换绿灯。
- 全量构建必须包含真实 PostgreSQL 测试库；缺少环境时明确“阻塞/未执行”，不以 `-DskipTests` 的 package 成功冒充验收。
- Redis 内存实现测试不等于真实 Redis 验证。R0 判断是否具备隔离的 Redis 测试环境；若没有，对真实 Redis 装配/行为保留待验项，先向所有者申请环境，不连共享实例做破坏性测试。
- HTTP 清单前后比较：方法/路径集合相同；请求约束、响应字段、错误码与状态相同；按白名单归一化 token、时间、生成 ID 等非确定字段，不能直接删掉业务字段。
- SSE 与文件不能只比 OpenAPI：用测试替身验证 SSE 事件顺序/终态/取消；验证媒体 Content-Type、Range、206/416 和鉴权。禁止为了验证自动调用真实模型或向外发送聊天正文。
- 并发要走实际事务与独立连接，不用普通串行单测冒充；记录工作线程数据清理策略。
- SQL：除类型引用外保持文本与参数映射；若出现查询结构变更、结果顺序变化或执行计划退化迹象，停止迁移并单独评审，不在本轮继续优化。
- 前端原则上零业务 diff；仍做最终 typecheck/build 与登录、商品、购物车下单、后台、内容/媒体、AI 测试替身冒烟。浏览器未执行时明确待验。
- 不在重构记录中复制 token、邮箱、验证码、数据库口令、密钥或真实聊天正文。

## 7. Codex 每批交付格式与审核方式

除 R0 专用文档外，每批建立 `docs/plan/DDD转MVC-R<批次号>执行记录-v1.md`。执行者只写事实，不自行写“评审通过”。审核结论由 Claude 追加，执行者不得覆盖；后续修复在文末追加说明。

记录必须包含：

1. **基线**：开工 HEAD、当前分支、批前既有改动与归属、授权范围。
2. **完整文件清单**：新增/修改/删除/移动逐项列出；移动列旧路径 → 新路径，区分纯迁移、必要引用变化、实际语义修改。
3. **推荐阅读顺序**：配置/枚举/常量 → entity/projection/dto → mapper/XML → service → controller → 测试 → 文档，说明每组核对什么。
4. **契约差异**：默认应为无；若有列出并先获批准。
5. **验证证据**：命令、工作目录、退出码、测试分布、报告位置、HTTP/并发/浏览器步骤与结果；未执行项及原因。
6. **偏差与阻塞**：新增问题、旧失败、待所有者决策、环境和安全留白。
7. **进入下一批的条件**：仅记录待审核，不擅自标记放行。

Claude 审核顺序：

- 先核对基线是否完整保留，使用 `git diff --find-renames`/逐文件映射检查移动，不只看新增目录。
- 再看是否出现范围外框架/配置/SQL/状态机改动，检查所有引用和 Spring/MyBatis 运行时装配。
- 对权限、事务、锁、金额、SSE、媒体引用保护做专项检查。
- 独立运行受影响测试与必要请求；最终批次独立执行完整构建/测试与关键冒烟。
- 给出“通过 / 返修 / 阻塞”，列明严重性、文件定位、复现条件和复验要求。未执行的关键验收不能包装为通过。

### 停止条件

以下任一项出现，Codex 应立即停止当前批次并报告：基线工作丢失；测试误连主库；需要迁移/删数据；需要升级依赖；接口必须改变；锁或事务无法原样保留；框架扫描失败且需大范围改配置；新增循环依赖；需要真实密钥/真实模型预算；业务行为与 R0 无法对齐。

### 回退原则

- 每个已批准且已提交的批次是逻辑回退单元；回退优先使用可审阅的反向提交，不重置共享分支历史。
- 没有独立提交的未提交基线不能靠 `git revert` 恢复，必须先满足 R0 的归档条件。
- 不回滚已上线 Flyway 历史、不删除数据库/Redis/媒体目录，不触碰不相关用户文件。
- 本指南不授权自动提交、推送、删分支或操作外部服务。

## 8. 给 Codex 的首条任务

```text
请先阅读 docs/README.md、docs/rules/开发协作规则-v1.md、
docs/rules/代码质量规范-v1.md，以及
 docs/plan/DDD转MVC重构行动指南-v1.md。

只执行指南 R0，不进行业务 Java 包移动，不执行 R1 及后续批次。
当前分支应为 refactor/ddd-to-mvc；开工重新检查 git status。
保留所有既有未提交修改，不能 reset/clean/批量覆盖或自动 stash。
先提交基线归属建议，由所有者确认纳入范围及归档方式；未经授权不要 commit/push。
不得把 http-client.env.json、临时目录或敏感值写入提交和报告。
盘点逐文件迁移映射、跨模块依赖、HTTP 契约与真实构建/测试条件，
同步本指南授权的当前分层规范，产出 R0 基线与迁移映射文档。
缺测试库/环境变量时报告阻塞，不连主库，不用跳过测试伪装通过。
交付事实、命令结果和待确认项后停止，等待 Claude 审核。
```

## 9. 参考项目调研

参考项目只作为分层风格与实现取舍的对照，不构成复制依赖、数据库、安全策略或业务模型的授权。以下为静态源码/POM 抽查，没有运行参考工程的构建、测试或服务。

### 9.1 aimeetingall：借鉴模块组织，不照搬混合架构

实际 Maven 根目录为：

`E:/projectfamily/web-project/aimeetingall/AI-Meeting-main/AI-Meeting-main`

后端主代码根目录为上述目录的 `admin/src/main/java/com/hewei/hzyjy/xunzhi/`。

- 用户模块代表链路：`user/api/UserController.java` → `user/service/impl/UserServiceImpl.java` → `user/dao/mapper/UserMapper.java` → `user/dao/entity/UserDO.java`。
- 请求响应对象位于 `api/io/req`、`api/io/resp`，说明 ResponseDTO 可以承担 VO 职责，并不需要再制造一套同字段 VO。
- 实际并非纯 MVC：auth 仍有 application/domain/infrastructure，面试业务还有 Facade/flow。故不应把它描述为“完整 DDD 转 MVC 的成熟模板”。
- 使用 Java 17、Boot 3.4.4、MyBatis-Plus 3.5.9；还有 MySQL、MongoDB、Redis/Redisson、Sa-Token、WebFlux/WebSocket、工作流等能力，不迁入机域。
- 值得参考的测试：`admin/src/test/java/com/hewei/hzyjy/xunzhi/ai/service/impl/AiConversationServiceImplAuthTest.java` 对本人/他人会话权限进行隔离测试。
- 注意：`.github/workflows/backend-ci.yml` 中构建命令使用 `-Dmaven.test.skip=true`。测试源码存在不代表 CI 执行测试，不能照搬其 CI 作为机域验收。

### 9.2 zhiguangall：更适合借鉴的 MVC 目录风格

实际后端根目录为：

`E:/projectfamily/web-project/zhiguangall/zhiguang_be`

主代码根目录为上述目录的 `src/main/java/com/tongji/`。

- 代表链路：`knowpost/api/KnowPostController.java` → `knowpost/service/impl/KnowPostServiceImpl.java` → `knowpost/mapper/KnowPostMapper.java` → `resources/mapper/KnowPostMapper.xml`。
- 数据对象位于 `knowpost/model/KnowPost.java`，HTTP 对象位于 `knowpost/api/dto`；整体按业务模块组织，而不是根目录统一放全部 Controller/Service。
- Service 承担事务，更新 SQL 同时使用资源 ID 与创建者 ID 限定，并检查影响行数；这些职责边界值得借鉴。
- 使用 Java 21、Boot 3.2.4、普通 MyBatis 3.0.3 + XML，**不是 MyBatis-Plus**。其 MySQL、Kafka、Canal、Elasticsearch、OSS、Redisson 等不属于 MVC 必选项。
- 实际测试目录抽查仅见 JWT 与热点检测两类测试，不据此认定业务事务、权限和并发行为已经充分验证。
- 缓存、索引、消息等外部副作用与数据库事务的配合不能仅凭 `@Transactional` 或文档中的 Outbox 字样判断可靠；机域本轮不复制这类实现，也不因此增加新中间件。

### 9.3 最终取舍

采用 zhiguang 的**业务模块内三层**思路，参考 aimeeting 的**权限隔离测试**思路；不复制两者的 Service 接口样板、认证替换、中间件清单与错误响应策略。机域保留自己现有且有测试支持的安全、SQL、事务、流式和媒体能力。参考项目是对照，不是比当前实现更高优先级的规范。
