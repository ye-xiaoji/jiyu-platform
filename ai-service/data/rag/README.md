# RAG 语料分层说明

本目录把 `data/manuals` 的原始资料转换为可入库的 RAG 文档层；**不改动原始 PDF**，也不包含 embedding。

## 1. 分层

| 层 | 目录 | 内容 | 是否入库 |
| --- | --- | --- | --- |
| L0 原始层 | `../manuals/` | 厂商原始 PDF，按品牌/型号 | 否，只做追溯 |
| L1 OCR 侧车 | `../extracted/` | 图册 OCR 或矢量文本抽取结果 | 否，构建 L2 时优先使用 |
| L2 文档层 | `rag/documents/<vendor>/<model>/<source_id>.md` | 带 frontmatter 的规范化 Markdown | **是** |
| L3 元数据 | `rag/metadata/sources.csv` | 一条 source 一行，供切块/过滤/引用 | **是** |
| L4 切块层 | `rag/chunks/` | 按标题与段落切块，带 source_id、章节路径 | **是，已生成** |
| L5 索引层 | PostgreSQL `ai_chunk` | BGE-small-zh 512 维向量，进程内余弦检索 | **是，已入库** |
| 评测层 | `rag/eval/` | 问题种子、人工答案、引用标注 | 用于验收 |

## 2. 目录

```text
data/
├── manuals/                     # L0 原始 PDF（保持不动）
├── extracted/                   # L1 OCR/文本侧车（保持不动）
├── manifest.csv                 # 原始清单
├── rag/
│   ├── README.md                # 本文件
│   ├── COLLECTION-CHECKLIST.md  # 缺失资料清单
│   ├── documents/               # L2 规范化 Markdown
│   ├── metadata/sources.csv     # L3 元数据
│   └── eval/                    # 评测问题与答案
└── tools/
    ├── build_rag_layer.py       # 由 manifest 生成 L2/L3
    └── ...                      # 原有抓取/OCR/清单脚本
```

## 3. source_id 与 frontmatter

- `source_id`：`<vendor>-<model>-<序号>`，同一型号按文档序号递增；只使用 ASCII、数字和连字符。
- 每个 L2 文件头包含 YAML frontmatter：

```yaml
source_id: ubtech-Walker-C1-01
vendor: 优必选 UBTECH
model: Walker C1
category: 人形机器人
doc_type: FAQ
language: zh
raw_path: manuals/ubtech/优必选_WalkerC1_FAQ_中文.pdf
pages: 14
manifest_chars: 7160
grade: A
text_status: sidecar
text_sha256_16: ...
source_url: https://...
official: 是
```

`text_status` 取值：`ok`（pdftotext 正常）、`sidecar`（OCR/侧车）、`empty_text`、`missing_raw`、`pdftotext_failed` 等。状态不是 `ok`/`sidecar` 的文档不应进入索引。

## 4. 构建

```bash
cd ai-service
python data/tools/build_rag_layer.py
```

脚本会：

1. 读取 `manifest.csv`；
2. 有 `文本文件` 时优先使用侧车，否则 `pdftotext -layout` 抽取；
3. 输出 `rag/documents/**/*.md` 与 `rag/metadata/sources.csv`；
4. 不覆盖原始 PDF，不生成 embedding。

当前结果：**164 份文档，3,797,667 字符，L2 约 6.1 MB**；57 份 PDF 走 `pdftotext`，107 份走侧车（101 份原生 Markdown + 6 份 OCR）。`text_status` 全部为 `ok/sidecar`，无空文本或低字符文档。

来源覆盖：宇树 39、云深处 52、智元 38、优必选 17、乐聚 18。`sources.csv` 已包含来源 URL 与是否官方标记。

演示商品映射见 `rag/metadata/product_sources.csv`：6 个真实型号分别关联型号手册、品牌 FAQ、售后政策与故障/维护文档。

切块层：`python data/tools/build_chunks.py` 生成 **8,041 个 chunk**（40–520 字，按标题层级 + 段落切分，表格按行切分），并把同来源连续子块聚合成约 1,600 字的父块窗口，写入 `rag/chunks/`，汇总在 `rag/metadata/chunks_summary.csv`。上限按 BGE 512 token 上下文收紧，避免尾部截断。

向量层：`python data/tools/ingest_chunks.py` 调用本地 `BAAI/bge-small-zh-v1.5`（512 维）写入 `ai_chunk`。32 条种子问题（1 条负样本）当前召回：hit@1 80.6%、hit@3 96.8%、hit@5 100%、MRR 0.883；报告在 `rag/eval/retrieval-report.json`。

答案级评测见 `rag/eval/README.md`：15 题真实链路多轮 13/15–15/15，最新 15/15、平均要点 0.97、负样本拒答 2/2；评测脚本为 `data/tools/eval_agent.py`。

## 5. 入库契约

- 只索引 `text_status in (ok, sidecar)` 且 `chars > 300` 的文档。
- 切块必须携带：`source_id`、`vendor`、`model`、`doc_type`、`language`、章节路径（标题层级）、原文页码/标题（能从 PDF 回填时）。
- 表格类文档（规格书、装箱清单、错误码）按行/按表切块，不按固定字数硬切。
- 引用返回 `source_id + 章节 + 标题`；不得把 OCR 数字当作最终事实，涉及电压/电流/尺寸时提示回原 PDF 复核。
- 原始 PDF 共 438 MB，属于外部语料，不建议直接提交 Git；`.gitignore` 已排除 `data/manuals/`、`data/extracted/`、`data/rag/documents/`、`data/rag/chunks/` 与本地模型。
- 当前 `ai_chunk.embedding` 为 `REAL[]`，不依赖 pgvector；部署库虽使用 pgvector 镜像，但暂未启用 ANN 索引。
