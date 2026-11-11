# MVC 重构二期阶段 B1 执行记录 v1

> 日期：2026-11-10。范围仅为 B1 JSONB 字段类型收敛，等待 Claude 审核；不进入 B2/B3，不自评通过，不 commit/push。基线 HEAD 为 `331f24dd2c67972d05df9cdb41d83b9b839cc287`；阶段 A 已审核的未提交改动作为本轮起点保留。

## 1. 行为与范围

- ProductDO.images/params、ProductSkuDO.spec、PostDO.images 改为 JsonNode，实体开启 autoResultMap，字段使用 JacksonTypeHandler。
- 不修改 HTTP/DTO、数据库结构、Redis、权限、事务、计数、库存规则、查询条件、排序或前端。
- 商品公开接口保留原先 Java null → 空对象回退（原实现对 images 也使用空对象）；管理端 images 回退为空数组，params/spec 为空对象；购物车 spec 保持空对象回退。
- CommunityService 保留一组图片读写助手：valueToTree 写入 List，读取 JsonNode 转 List；null/非数组/转换失败仍返回空列表，顺序不变。
- OrderService 按要求直接将 sku.getSpec() 设为订单快照。当前 SKU spec 列有 NOT NULL 约束，不通过修改数据库约束制造非法 JSON/SQL NULL；数据库 JSONB 本身不能存非法 JSON 文本。
- ProductQueryService、AdminProductService、CartService、OrderService 删除不再使用的 ObjectMapper 字段/import 和重复解析/序列化助手。CommunityService 仍需要 ObjectMapper，不删除。

## 2. 完整文件清单与阅读顺序

路径均相对于 `app/backend`，除文档项外。本轮相对阶段 A 工作区共修改 19 个既有文件，新增本记录 1 份；不是将阶段 A 与 B1 混合按 HEAD diff 计数。

| 顺序 | 文件 | 核对点 |
| --- | --- | --- |
| 1 | src/main/java/com/jiyu/product/entity/ProductDO.java | images/params 为 JsonNode，自动结果映射和 handler |
| 2 | src/main/java/com/jiyu/product/entity/ProductSkuDO.java | spec 的同类映射 |
| 3 | src/main/java/com/jiyu/community/entity/PostDO.java | images 的同类映射 |
| 4 | src/main/java/com/jiyu/product/mapper/ProductMapper.java | 商品编辑两列 JSONB 显式 handler + CAST |
| 5 | src/main/java/com/jiyu/product/mapper/ProductSkuMapper.java | SKU 编辑 spec 显式 handler + CAST |
| 6 | src/main/java/com/jiyu/community/mapper/PostMapper.java | 创建/编辑动态 images 显式 handler + CAST |
| 7 | src/main/resources/mapper/community/PostMapper.xml | 动态分页独立 resultMap，images 显式 JsonNode/handler，其他列自动映射 |
| 8 | src/main/java/com/jiyu/cart/projection/CartItemRow.java | spec 为 JsonNode |
| 9 | src/main/resources/mapper/cart/CartItemMapper.xml | constructor arg spec 配置 JsonNode/handler，移除 spec::text，JOIN/WHERE/ORDER 不变 |
| 10 | src/main/java/com/jiyu/product/service/ProductQueryService.java | 直接使用节点和原 null 回退，删除 parseJsonOrEmpty |
| 11 | src/main/java/com/jiyu/product/service/AdminProductService.java | 请求节点直接传 Mapper，详情直接返回节点，删除 json/parseJson |
| 12 | src/main/java/com/jiyu/cart/service/CartService.java | 删除 parseSpec，节点直传及 null 回退 |
| 13 | src/main/java/com/jiyu/order/service/OrderService.java | saveItems 直接传 SKU 节点，删除 parseSpec；阶段 A 逐单事务保持 |
| 14 | src/main/java/com/jiyu/community/service/CommunityService.java | valueToTree 与节点到 List 的单组助手，阶段 A 批量作者查询保持 |
| 15 | src/test/java/com/jiyu/product/ProductIntegrationTest.java | 公开详情 SKU spec 是对象 |
| 16 | src/test/java/com/jiyu/product/AdminProductIntegrationTest.java | 公开/管理详情结构，更新后重新 GET 商品/SKU，快照保持初始 spec |
| 17 | src/test/java/com/jiyu/cart/CartIntegrationTest.java | 购物车 spec 是对象且 label 内容一致 |
| 18 | src/test/java/com/jiyu/community/CommunityIntegrationTest.java | 创建/更新后 GET 图片内容及顺序；分页图片读取 |
| 19 | src/test/java/com/jiyu/order/OrderIntegrationTest.java | 下单响应 spec 结构及内容与 SKU fixture 一致，阶段 A 断言保持 |
| 20 | docs/plan/MVC重构二期阶段B1执行记录-v1.md（仓库根） | 本执行记录与证据边界 |

## 3. 写入 SQL 逐项检查

每个 JSONB 参数均采用 `CAST(#{x, typeHandler=com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler} AS jsonb)`，Mapper 参数对应 JsonNode。

| 方法 | 参数/列 | 处理 |
| --- | --- | --- |
| ProductMapper.updateAdminProduct | images / images；params / params | 两列逐个添加 handler，保留原 CAST；版本与更新条件不变 |
| ProductSkuMapper.updateAdminSku | spec / spec | 添加 handler，保留原 CAST；价格/库存/状态与版本条件不变 |
| PostMapper.insertCommunityPost | images / images | 添加 handler，保留原 CAST；生成 ID、时间与版本初值不变 |
| PostMapper.updateCommunityPost | images / images | 添加 handler，保留原 CAST；所有者/可见性条件不变 |

全生产源集扫描 ProductMapper/SkuMapper/PostMapper 调用点及 INSERT/UPDATE：当前 JSONB 写入路径仅上述四个方法；推荐、计数、上下架/可见性、扣库存/回补等方法不写这些列。订单 spec_snapshot 继续使用既有 OrderItemMapper.insertSnapshot 的 handler+CAST，没有改该 SQL。当前没有业务调用 BaseMapper.insert/updateById 写入这三类实体；本轮没有新增这种写入路径。

额外读映射检查：PostMapper.xml 原来独立使用 resultType，无法依赖 BaseMapper 生成的 autoResultMap 自动处理 JsonNode；本轮改为显式 images 结果映射，SQL 本体保持。

## 4. 测试与失败记录

- 原 124 个测试用例全部保留；不新增测试方法、不移除断言、不 skip。扩展五个现有集成测试文件，新增 37 个 MockMvc andExpect 检查（包括 HTTP 状态检查），不将 124 tests 误写成只有 124 条底层断言。
- 在初次测试补充脚本中，工作目录为仓库根却使用 backend 相对路径，导致 FileNotFoundError；该脚本未修改测试。随后在 backend 目录正确补齐断言。
- 首轮 `mvn -q -f app/backend/pom.xml clean verify` 在补充断言前启动，exit 1，124 tests / 1 failure / 0 errors / 0 skipped。唯一失败为 `MediaIntegrationTest.referenceIdsUseNumericBoundariesInBothDirectionsAndAdminListsDetails:223`，未在列表首行读到 `references[0].type`。媒体源码和该测试本轮均未改动；未证明根因，不以 B1 为由夹带媒体修复，也没有降低断言。
- 本轮未遇到历史 Surefire tracking file 权限阻塞。最终命令在所有断言补齐后重新执行，结果见后续小节。

## 5. 证据与未验证项

- 当前集成测试使用既有 test profile 和 PostgreSQL jiyu_test，Flyway 验证 V25 且无新迁移；没有更改 schema、Maven settings/仓库、ACL 或安装依赖。
- HTTP/DTO/POM/Flyway/应用配置/前端文件不在 B1 修改清单；既有用户资产、阶段 A 文件与审核结论保留。
- JSONB SQL 读写证据由上述实际集成断言与静态写路径扫描支撑，不宣称逐字节键顺序一致（JSONB 对象键顺序由数据库决定）；数组内容与顺序有显式断言。
- 未做浏览器、真实 Redis、真实模型或性能验证；不属于 B1 类型收敛验证结论。
- 完成后交 Claude 审核，不进入 B2/B3，不 commit/push。

## 6. 最终验证结果

全部 B1 修改与 37 个新增 andExpect 检查完成后，在仓库根执行：

```text
mvn -q -f app/backend/pom.xml clean verify
```

**exit 0，23 份 Surefire XML 报告，124 tests / 0 failures / 0 errors / 0 skipped。** 首轮媒体失败在最终完整运行中未复现；本轮未改媒体代码/测试，故只记录复跑事实，不推断已修复媒体问题。

最终报告分布（全部 failure/error/skipped 为 0）：

| 测试类 | tests |
| --- | ---: |
| AccountIntegrationTest | 5 |
| AdminUserIntegrationTest | 3 |
| AiConfigurationGuardTest | 1 |
| AiIntegrationTest | 22 |
| MvcArchitectureTest | 5 |
| AdminAccountInitializerTest | 1 |
| AuthIntegrationTest | 9 |
| AuthRedisKeysTest | 1 |
| InMemoryAuthStoreConcurrencyTest | 2 |
| CartConcurrencyIntegrationTest | 1 |
| CartIntegrationTest | 3 |
| JwtTokenProviderTest | 6 |
| GlobalExceptionHandlerTest | 6 |
| AdminContentIntegrationTest | 2 |
| CommunityIntegrationTest | 7 |
| PurchaseIntentIntegrationTest | 4 |
| InteractionIntegrationTest | 8 |
| MediaIntegrationTest | 15 |
| AdminOrderIntegrationTest | 3 |
| OrderIntegrationTest | 11 |
| AdminProductIntegrationTest | 4 |
| ProductIntegrationTest | 3 |
| UserMapperIntegrationTest | 2 |
| 合计 | 124 |

本地日志位于系统临时目录的 `jiyu-b1-final-clean-verify-20261110.log`，不归档原始日志、不复制凭据或敏感值。`git diff --check` exit 0（仅既有 LF/CRLF 提示）；暂存区仍为空，HEAD 未变。19 个 B1 既有文件的范围依据开始时的工作区快照比对，阶段 A 其他既有源码保持不变。本记录交 Claude 审核，不代表执行者自行批准阶段 B1。
