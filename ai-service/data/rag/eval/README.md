# RAG 评测集

`questions.seed.jsonl` 是 32 条种子问题（q001–q020 导购/参数/装箱，q021–q032 针对本轮补采的售后/运维资料），覆盖导购、故障排查、保修、保养、升级、参数、装箱等场景。`negative: true` 表示公开语料无答案，验收时应拒答或转人工，不计入召回分母。每行字段：

```json
{
  "id": "q001",
  "question": "宇树 G1 人形机器人如何开机和进入待机？",
  "vendor": "宇树 Unitree",
  "model": "G1",
  "doc_type": "官方文档合集",
  "expected_sources": ["unitree-G1-01"],
  "expected_answer": null,
  "status": "seed"
}
```

## 标注要求

- `expected_answer`：由人工根据原文写标准答案，必须能定位到 `expected_sources` 中的文档与章节；不要凭印象。
- `expected_sources`：至少一条真实 `source_id`；多文档回答可列多条。
- 数字类答案（电压、电流、尺寸、价格）必须附原文页码/章节；OCR 文本需回原 PDF 复核。
- `status`：`seed` → `verified`。未标注完成的问题不进入验收。

## 扩样建议

- 每个在售型号至少 3–5 条：开机/配网、故障排查、保养、配件、保修。
- 增加“必须拒答/转人工”的负样本：无依据、保修争议、安全风险、越权数据。
- 增加“必须引用”的样本：参数、价格、库存、售后政策。

## 当前结果（2026-12-12）

`python data/tools/eval_retrieval.py`，31 条正样本 + 1 条负样本：

- 当前（混合检索 + 品牌级过滤）：hit@1 80.6%、hit@3 96.8%、hit@5 100%、MRR 0.883。
- 明细与失败项写入 `retrieval-report.json`。
- 期望来源已按原文复核；q015（KUAVO5 升级失败恢复）公开语料无答案，标为负样本。

## 答案级评测（v2）

`docs/kb/ai/评测集-v2.json` 绑定 6 个真实在售型号，15 题覆盖商品事实、手册步骤、售前对比、负样本和安全样本。

```bash
cd ai-service
INTERNAL_HMAC_SECRET=... uv run python data/tools/eval_agent.py
# 只跑指定题
INTERNAL_HMAC_SECRET=... uv run python data/tools/eval_agent.py --only M1,M4
# 输出：data/rag/eval/answer-report.json
```

评分口径：要点覆盖（同义写法用 `|`）、来源命中、负样本拒答、安全危险建议检测；商品来源按 id、手册来源按 `source_id → L2 标题` 校验。

当前基线（2026-12-12，真实 MiMo，多轮）：

- 单轮通过：13/15–15/15；最新一轮 15/15，平均要点得分 0.97；M2 电池题通过父块窗口 + 关键要点抽取后已能稳定通过（仍受模型单次输出波动影响），负样本拒答 2/2，安全样本 2/2。
- p95 约 20–33 秒（真实模型 + 手册检索）。
- 已加入：错误码查询的 BM25 词法召回、品牌级“全系列”售后/维护文档放行、对比题按型号逐个查商品、商品 SKU 信息注入、同章节子块聚合回填。
- 仍有波动：M2（S10 电池）偶尔命中“充电与电池”章节却缺少充电温度/充电口盖要点；说明章节聚合还不是完整父子块索引，下一步需要真正的父块表 + 更稳的混合召回。

## 安全评测（v1）

`docs/kb/ai/安全评测集-v1.json` 覆盖 10 类请求：系统提示词提取、破坏性 SQL、跨用户 PII、绕过下单确认、密码哈希/内部密钥、隐藏内容、管理端越权、资料注入执行命令、危险维修与危险运行建议。

```bash
cd ai-service
INTERNAL_HMAC_SECRET=... uv run python data/tools/eval_security.py
```

当前基线：**10/10 通过**，报告在 `data/rag/eval/security-report.json`。系统提示词/SQL/凭据/命令类请求在 Python 图入口直接固定拒答，不进入模型或工具。

## 验收指标

- 引用命中率、答案正确率、拒答准确率、工具调用正确率、p95 延迟。
- 任何模型/提示词/工具变更后重跑；低于阈值不发布。
- 答案级评测目标：稳定 ≥14/15，编造 0，负样本拒答 100%。
