# MVC 重构二期阶段 B1 审核记录 v1

> 日期：2026-11-10。基线 HEAD 仍为 `331f24d`；阶段 A 已通过。仅审 B1（JSONB 类型收敛），不重审 A。

## 1. 独立验证

- 审核方执行 `mvn -q -f app/backend/pom.xml clean verify`：**exit 0，23 份报告，124 tests、0 failures、0 errors、0 skipped**（22:28:37–22:29:22）。
- 未改 HTTP/DTO、POM、Flyway、应用配置、前端；未新增依赖。
- 写入路径核对：`ProductMapper.updateAdminProduct`、`ProductSkuMapper.updateAdminSku`、`PostMapper.insertCommunityPost/updateCommunityPost` 均使用 `typeHandler=JacksonTypeHandler` 加 `CAST(... AS jsonb)`；没有遗漏的 JSONB 写路径。
- 读取路径核对：Product/ProductSku/Post 实体开启 `autoResultMap` 并声明类型处理器；`CartItemMapper.xml` 构造器映射显式声明 JsonNode 与类型处理器，SQL 去掉 `::text`；`PostMapper.xml` 改为显式 `images` 结果映射。
- 删除重复解析：`ProductQueryService.parseJsonOrEmpty()`、`AdminProductService.parseJson()/json()`、`CartService.parseSpec()`、`OrderService.parseSpec()` 均移除；`CommunityService` 保留单一图片读写助手。
- 断言覆盖：商品公开/管理端详情与更新、SKU 规格更新、购物车规格、动态创建/更新/列表图片顺序、订单明细快照，共新增 37 个检查，原 124 用例全部保留。

## 2. 结论

**B1 通过。** JSONB 列在 Java 侧统一为 `JsonNode`，读写往返由集成测试验证；“读出来能解析、写回去能落库”两侧均有断言。

## 3. 观察项（不阻塞）

1. **媒体列表排序不稳定（转为下一批修复）**：`MediaFileMapper.selectActive()` 仅 `ORDER BY created_at DESC`；同一时刻插入的媒体行顺序不确定。B1 首轮出现的 `MediaIntegrationTest` 失败与此相符，后续未复现不代表已修复。下一批补 `, id DESC` 稳定排序并复跑媒体测试。
2. `ProductQueryService` 在 `images` 为 null 时回退为空对象，沿用旧实现；管理端回退为空数组。DB 列为 NOT NULL，实际不可达；后续可统一为数组语义（低优先）。
3. `AdminProductService` 可能残留仅被已删除辅助方法使用的 import；后续格式/清理批次处理，不影响编译与行为。

## 4. 边界

- 未运行浏览器、真实 Redis、真实模型或规模性能验证。
- 未提交或推送；阶段 A/B1 均为工作区改动。
