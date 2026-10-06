# 模块卡：ai

> 汇总自 `E:/projectfamily/web-project/robotdemo1/docs/modules/ai/AI助手底座轮-v1.md`；`E:/projectfamily/web-project/robotdemo1/docs/modules/ai/AI助手底座轮-v1-review.md`；`E:/projectfamily/web-project/robotdemo1/docs/modules/ai/AI助手底座小修轮-v1.md`；`E:/projectfamily/web-project/robotdemo1/docs/modules/ai/AI助手底座小修轮-v1-review.md`；`E:/projectfamily/web-project/robotdemo1/docs/modules/ai/AI助手增强轮-v1.md`；`E:/projectfamily/web-project/robotdemo1/docs/modules/ai/AI助手增强轮-v1-review.md`；`E:/projectfamily/web-project/robotdemo1/docs/modules/ai/AI助手流式与检索深化轮-v1.md`；`E:/projectfamily/web-project/robotdemo1/docs/modules/ai/AI助手流式与检索深化轮-v1-review.md`；`E:/projectfamily/web-project/robotdemo1/docs/plan/AI模块专项轮-v1.md`；`E:/projectfamily/web-project/robotdemo1/docs/plan/AI模块专项轮-v1-review.md`；`E:/projectfamily/web-project/robotdemo1/docs/rules/代码质量规范-v1.md`；`E:/projectfamily/web-project/robotdemo1/app/backend/src/main/resources/db/migration/V17__create_ai_tables.sql`；`E:/projectfamily/web-project/robotdemo1/app/backend/src/main/resources/db/migration/V18__decouple_ai_call_log_session.sql`；`E:/projectfamily/web-project/robotdemo1/app/backend/src/main/resources/db/migration/V19__add_ai_sources_and_product_context.sql`；`E:/projectfamily/web-project/robotdemo1/app/backend/src/main/resources/db/migration/V20__add_ai_message_incomplete.sql`；`E:/projectfamily/web-project/robotdemo1/app/backend/src/main/java/com/jiyu/ai/application/AiService.java`；`E:/projectfamily/web-project/robotdemo1/app/backend/src/main/resources/mapper/ai/AiKnowledgeMapper.xml`；以仓库原文为准，本文为发布面摘要。

仓库素材使用绝对路径说明（飞书中不可点）；知识库相对链接只导航本册子页面。

## 1. 职责边界（做什么 / 不做什么）

本人会话/消息、PRODUCT/ARTICLE固定查询召回、流式/停止、每日配额与零正文管理统计；不生成SQL、不让模型直连库、不引向量库/外部网关。

## 2. 对外接口（路径、方法、鉴权、关键参数）

登录GET /api/ai/status、GET/POST /api/ai/sessions、GET/DELETE /{id}、POST /{id}/messages及/messages/stream；可选productId上下文。ADMIN GET /api/admin/ai/stats仅元数据。

## 3. 涉及的表与字段（含迁移版本、关键约束）

V17 ai_session/ai_message/ai_call_log分表；V18日志session_id可空、ON DELETE SET NULL；V19 sources与context_product_id；V20 incomplete；V25统计局部索引不解决精确全历史线性聚合。

## 4. 关键流程（含状态机、事务边界、幂等点）

守卫配置/本人归属/文本/会话/配额 → 固定召回+裁剪历史 → 实发模型且配额扣1 → 完整保存助手及元数据。中途stop取消上游，已有部分回答incomplete=true、FAILED/CANCELLED，仍扣1；未收到usage记未知，日志0不等于零成本。sources由服务端注入候选过滤/回退，不等同模型逐句引用。

## 5. 依赖与外部系统（Redis/存储/模型服务）

既有Spring AI/OpenAI兼容模型、PostgreSQL、Redis配额；真实密钥只来自环境。模块任务书的旧provider/model值与实际application配置可能版本不同，以轮次记录/配置为准。

## 6. 已知坑与红线

2-9仅商品/文章召回，POST不支持；MIN SKU价格只标“价格”、缺stock/spec，检索卡已如实放弃。已知夹具38份prompt无PII不等于任意自由正文已脱敏；能力变更待所有者。

## 7. 测试与验收（自动化用例 + 手测清单 + 本次指标）

AiIntegrationTest用固定ChatModel；真实专项冻结15问两采30次，完整稳定8/15、编造5/30、隐藏保护2/2；6流式场景及52条引用有限范围达标，见`E:/projectfamily/web-project/robotdemo1/docs/plan/AI模块专项轮-v1.md` §五–八。Review结论见`E:/projectfamily/web-project/robotdemo1/docs/plan/AI模块专项轮-v1-review.md` §一/四/五，不复制结论段落。

## 8. 关联文档与 ADR

四轮AI任务书与Review、2-9专项与冻结资产[README](../ai/README.md)；安全结构规范§4.7。

[00-项目主页](../00-项目主页.md) · [04-数据字典](../04-数据字典.md)
