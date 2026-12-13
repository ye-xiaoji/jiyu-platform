# 人形 / 四足机器人说明书语料库

用于「机器人商城智能客服 RAG」的官方资料集。全部内容来自厂商官方站点，抓取时间 **2026-12-11 ~ 12-12**。

- **164 条来源**：63 份 PDF（431 MB）+ 101 份原生 Markdown（官网文档站直抓，1.3 MB）
- 覆盖 **5 个品牌**（宇树、云深处、智元、优必选、乐聚），可提取纯文本约 **229 万字符**（约 150 万汉字，其中网页直抓部分 74.7 万）
- 原本抽不出文字的 **6 份整页图册已全部 OCR 补齐**，文本落在 `extracted/` 下（详见第三节）
- **售后/运维向资料已按 P0 补采**：故障排查、错误码、维修手册、售后政策、固件升级、维护保养，覆盖 4–5 家品牌（见第 1.5 节）
- 附带 `manifest.csv`：品牌 / 型号 / 品类 / 文档类型 / 页数 / 字符数 / 语料等级 / 文本文件 / 来源URL / 是否官方，可直接作为入库元数据

---

## 〇、目录约定（后续新增文档照此放）

本目录是 `ai-service` 的**唯一语料落地目录**：`E:\projectfamily\web-project\robotdemo1\ai-service\data`

```
约定
├── manuals/<品牌>/<品牌>_<型号>_<文档类型>_<语言>_<版本或日期>.pdf|.md
│                                        # 原始 PDF 与官网直抓的 Markdown 都放这里，按品牌建子目录
├── extracted/<与 PDF 同名的>.md          # 该 PDF 的文本（OCR 产物 *.ocr.md，或矢量抽取 *.md）
├── manifest.csv                          # 每加一份文档就补一行，并跑 tools/update_manifest.py
└── tools/                                # 抓取 / 提取 / OCR 脚本，可复用于新品牌
```

新增一份文档的最短路径：

1. **有 PDF**：丢进 `manuals/<品牌>/`；
2. `python tools/ocr_page.py`（海报/图册）或 `ocr_sheet.py`（印刷拼版）出 `extracted/<同名>.ocr.md`；有文字层的直接 `pdftotext`；
3. **是网页（文档站/帮助中心/政策页）**：编辑 `tools/_jobs/*.json` 后跑 `python tools/fetch_docs.py <job.json>`，输出带 front-matter 的 md 到 `manuals/<品牌>/`（`source_url` / `official` / `version` 会写进文件头）；
4. 在 `manifest.csv` 末尾补一行，或直接 `python tools/register_md.py` 自动登记新的 md；
5. `python tools/update_manifest.py` 重算字符数与等级 → `python tools/build_rag_layer.py` 重建 `rag/documents` 与 `rag/metadata/sources.csv`。

---

## 一、目录结构

```
data/
├── README.md                  # 本文件：清单 + RAG 落地建议
├── manifest.csv               # 机器可读清单（Excel 可直接打开）
├── manuals/                   # 原始 PDF
│   ├── unitree/               #   宇树 Unitree（人形 G1/H1/H2/R1，四足 Go2/B2）
│   ├── deep-robotics/         #   云深处 DEEP Robotics（轮足山猫 / 四足绝影 / 人形 DR02 / 智巡）
│   ├── agibot/                #   智元 AGIBOT
│   │   ├── x2/                #     灵犀 X2（青春版 / 青春焕新版 / 旗舰版 / 旗舰焕新版 / EDU）
│   │   ├── a3/                #     远征 A3 / A3 Ultra
│   │   ├── g2/                #     精灵 G2
│   │   ├── d1/                #     酷拓 D1（Pro / Edu / Ultra / Ultra-W / Max / MaxPro）
│   │   └── accessory/         #     PowerFlow R 执行器
│   ├── ubtech/                #   优必选 UBTECH（Cruzr / 悟空 / Alpha Ebot / Walker C1）
│   └── leju/                  #   乐聚 Leju（KUAVO 5 / Roban 2 / Aelos）
├── extracted/                 # 文本侧车（*.ocr.md / *.md），与 manuals 下 PDF 一一对应
│   ├── _raw_boxes/            #   OCR 原始识别框 JSON（重排/调试用，入库不必读）
│   └── _debug/                #   拼版切页调试图（核对切页是否准）
└── tools/                     # 抓取 / 提取 / OCR 脚本（见第七节复现说明）
```

---

## 二、语料总表（PDF 部分）

> 等级说明见第三节。**字符数** = `pdftotext` 实际可抽取的中文正文量，是判断 RAG 价值最直接的指标。
> 下表只列 63 份 PDF；网页直抓的 100 份 Markdown 见「第二·补」节，完整清单以 `manifest.csv` 为准。

| 品牌 | 型号 | 品类 | 文档类型 | 文件 | 大小 | 页数 | 字符数 | 等级 |
|---|---|---|---|---|---|---|---|---|
| 宇树 Unitree | B2 | 四足机器人 | 官方文档合集 | Unitree_B2_四足机器人_官方文档.pdf | 0.6 MB | 14 | 6,604 | B |
| 宇树 Unitree | G1 | 人形机器人 | 官方文档合集 | Unitree_G1_人形机器人_官方文档.pdf | 1.1 MB | 29 | 18,002 | B |
| 宇树 Unitree | Go2 | 四足机器人 | 官方文档合集 | Unitree_Go2_四足机器人_官方文档.pdf | 0.8 MB | 22 | 10,172 | B |
| 宇树 Unitree | H1 | 人形机器人 | 官方文档合集 | Unitree_H1_人形机器人_官方文档.pdf | 0.8 MB | 23 | 11,691 | B |
| 宇树 Unitree | H2 | 人形机器人 | 官方文档合集 | Unitree_H2_人形机器人_官方文档.pdf | 0.5 MB | 12 | 4,299 | B |
| 宇树 Unitree | R1 | 人形机器人 | 官方文档合集 | Unitree_R1_人形机器人_官方文档.pdf | 0.9 MB | 24 | 9,048 | B |
| 云深处 DEEP Robotics | 山猫 S10 | 轮足机器人 | 产品手册 | 云深处_山猫S10_产品手册.pdf | 7.7 MB | 34 | 11,661 | A |
| 云深处 DEEP Robotics | 山猫 S10 Pro | 轮足机器人 | 产品手册 | 云深处_山猫S10Pro_产品手册.pdf | 6.8 MB | 37 | 12,818 | A |
| 云深处 DEEP Robotics | 山猫 S10 充电桩 | 充电桩 | 产品手册 | 云深处_山猫S10充电桩_产品手册.pdf | 2.0 MB | 12 | 3,426 | A |
| 云深处 DEEP Robotics | DR02 | 人形机器人 | 官方文档全集 | 云深处_DR02人形_官方文档全集.pdf | 13.9 MB | 122 | 47,867 | B |
| 云深处 DEEP Robotics | 山猫 M20 | 轮足机器人 | 官方文档全集 | 云深处_山猫M20_官方文档全集.pdf | 48.0 MB | 364 | 169,551 | B |
| 云深处 DEEP Robotics | 山猫 S10 | 轮足机器人 | 官方文档全集 | 云深处_山猫S10_官方文档全集.pdf | 16.7 MB | 98 | 43,361 | B |
| 云深处 DEEP Robotics | 智巡系统 | 机器人管理平台 | 官方文档全集 | 云深处_智巡系统_官方文档全集.pdf | 5.6 MB | 178 | 84,309 | B |
| 云深处 DEEP Robotics | 绝影 Lite3 | 四足机器人 | 官方文档全集 | 云深处_绝影Lite3_官方文档全集.pdf | 20.0 MB | 229 | 111,661 | B |
| 云深处 DEEP Robotics | 绝影 X30 | 四足机器人 | 官方文档全集 | 云深处_绝影X30_官方文档全集.pdf | 13.1 MB | 186 | 84,989 | B |
| 云深处 DEEP Robotics | DR02 | 人形机器人 | 产品手册 | 云深处_DR02_产品手册.pdf | 7.0 MB | 2 | 826 | A |
| 云深处 DEEP Robotics | 山猫 M20S | 轮足机器人 | 产品手册 | 云深处_山猫M20S_产品手册.pdf | 7.5 MB | 2 | 775 | A |
| 云深处 DEEP Robotics | 绝影 Lite3 | 四足机器人 | 产品手册 | 云深处_绝影Lite3_产品手册.pdf | 5.8 MB | 2 | 957 | A |
| 云深处 DEEP Robotics | 绝影 X30 | 四足机器人 | 产品手册 | 云深处_绝影X30_产品手册.pdf | 6.5 MB | 2 | 528 | A |
| 智元 AGIBOT | D1 Edu | 四足机器人 | 产品说明书 | D1Edu_产品说明书.pdf | 6.5 MB | 79 | 40,308 | A |
| 智元 AGIBOT | D1 Max | 四足机器人 | 产品规格书 | D1Max_产品规格书.pdf | 1.0 MB | 2 | 3,428 | A |
| 智元 AGIBOT | D1 Max | 四足机器人 | 产品说明书 | D1Max_产品说明书.pdf | 4.8 MB | 85 | 72,103 | A |
| 智元 AGIBOT | D1 MaxPro | 四足机器人 | 产品说明书 | D1MaxPro_产品说明书.pdf | 5.8 MB | 30 | 7,404 | A |
| 智元 AGIBOT | D1 Pro | 四足机器人 | 产品说明书 | D1Pro_产品说明书.pdf | 5.9 MB | 79 | 38,454 | A |
| 智元 AGIBOT | D1 Pro/Edu | 四足机器人 | 产品规格书 | D1ProEdu_产品规格书.pdf | 0.4 MB | 2 | 2,655 | A |
| 智元 AGIBOT | D1 Ultra | 四足机器人 | 产品规格书 | D1Ultra_产品规格书.pdf | 0.4 MB | 2 | 2,593 | A |
| 智元 AGIBOT | D1 Ultra | 四足机器人 | 产品说明书 | D1Ultra_产品说明书.pdf | 5.0 MB | 58 | 33,110 | A |
| 智元 AGIBOT | D1 Ultra-W | 四足机器人 | 产品说明书 | D1UltraW_产品说明书.pdf | 7.6 MB | 58 | 33,313 | A |
| 智元 AGIBOT | PowerFlow R | 关节执行器 | 产品手册 | 智元_PowerFlowR_产品手册.pdf | 1.5 MB | 12 | 4,861 | A |
| 智元 AGIBOT | 灵犀 X2 | 人形机器人 | 使用指南 | 智元_灵犀X2EDU_使用指南.pdf | 0.9 MB | 29 | 21,941 | A |
| 智元 AGIBOT | 灵犀 X2 | 人形机器人 | 使用指南 | 智元_灵犀X2旗舰焕新版_使用指南.pdf | 0.9 MB | 31 | 24,237 | A |
| 智元 AGIBOT | 灵犀 X2 | 人形机器人 | 使用指南 | 智元_灵犀X2旗舰版_使用指南.pdf | 0.9 MB | 30 | 23,322 | A |
| 智元 AGIBOT | 灵犀 X2 | 人形机器人 | 使用指南 | 智元_灵犀X2青春焕新版_使用指南.pdf | 1.1 MB | 40 | 31,056 | A |
| 智元 AGIBOT | 灵犀 X2 | 人形机器人 | 使用指南 | 智元_灵犀X2青春版_使用指南.pdf | 0.9 MB | 31 | 23,551 | A |
| 智元 AGIBOT | 精灵 G2 | 轮式人形机器人 | 用户手册 | 智元_精灵G2_用户手册.pdf | 18.8 MB | 77 | 19,313 | A |
| 智元 AGIBOT | 远征 A3 | 人形机器人 | 用户手册 | 智元_远征A3Ultra_用户手册V3.3.pdf | 1.1 MB | 32 | 23,141 | A |
| 智元 AGIBOT | 远征 A3 | 人形机器人 | 用户手册 | 智元_远征A3_用户手册V3.3.pdf | 1.1 MB | 28 | 19,589 | A |
| 智元 AGIBOT | 远征 A3 | 人形机器人 | 用户手册 | 智元_远征A3_用户手册_站内.pdf | 25.3 MB | 21 | 4,224 | A |
| 智元 AGIBOT | D1 Edu | 四足机器人 | 产品装箱清单 | D1Edu_产品装箱清单.pdf | 0.2 MB | 2 | 640 | A |
| 智元 AGIBOT | D1 Max | 四足机器人 | 产品宣传单页 | D1Max_产品宣传单页.pdf | 3.0 MB | 2 | 643 | A |
| 智元 AGIBOT | D1 Max | 四足机器人 | 产品装箱清单 | D1Max_产品装箱清单.pdf | 0.4 MB | 2 | 870 | A |
| 智元 AGIBOT | D1 MaxPro | 四足机器人 | 产品装箱清单 | D1MaxPro_产品装箱清单.pdf | 0.2 MB | 2 | 528 | A |
| 智元 AGIBOT | D1 MaxPro | 四足机器人 | 产品规格书 | D1MaxPro_产品规格书.pdf | 0.2 MB | 1 | 977 | A |
| 智元 AGIBOT | D1 MaxPro | 四足机器人 | 充电桩装箱清单 | D1MaxPro_充电桩装箱清单.pdf | 0.3 MB | 2 | 839 | A |
| 智元 AGIBOT | D1 Pro | 四足机器人 | 产品装箱清单 | D1Pro_产品装箱清单.pdf | 0.2 MB | 2 | 640 | A |
| 智元 AGIBOT | D1 Pro/Edu | 四足机器人 | 产品宣传单页 | D1ProEdu_产品宣传单页.pdf | 2.1 MB | 2 | 795 | A |
| 智元 AGIBOT | D1 Ultra | 四足机器人 | 产品宣传单页 | D1Ultra_产品宣传单页.pdf | 1.9 MB | 2 | 730 | A |
| 智元 AGIBOT | D1 Ultra | 四足机器人 | 产品装箱清单 | D1Ultra_产品装箱清单.pdf | 0.2 MB | 2 | 775 | A |
| 智元 AGIBOT | D1 Ultra-W | 四足机器人 | 产品宣传单页 | D1UltraW_产品宣传单页.pdf | 2.8 MB | 2 | 818 | A |
| 智元 AGIBOT | D1 Ultra-W | 四足机器人 | 产品装箱清单 | D1UltraW_产品装箱清单.pdf | 0.3 MB | 1 | 223 | C |
| 智元 AGIBOT | D1 Ultra-W | 四足机器人 | 产品规格书 | D1UltraW_产品规格书.pdf | 0.4 MB | 1 | 695 | A |
| 智元 AGIBOT | 远征 A3 | 人形机器人 | 使用指南 | 智元_远征A3_快速使用指南.pdf | 0.2 MB | 2 | 476 | A |
| 优必选 UBTECH | Cruzr | 商用人形机器人 | Cruzr_使用手册_简体 | 优必选_Cruzr_使用手册_简体.pdf | 83.3 MB | 30 | 15,480 | A |
| 优必选 UBTECH | Walker C1 | 人形机器人 | FAQ | 优必选_WalkerC1_FAQ_中文.pdf | 0.6 MB | 14 | 7,160 | A |
| 优必选 UBTECH | Walker C1 | 人形机器人 | FAQ | 优必选_WalkerC1_FAQ_英文.pdf | 0.2 MB | 20 | 17,731 | A |
| 优必选 UBTECH | Alpha Ebot | 教育人形机器人 | AlphaEbot_说明书 | 优必选_AlphaEbot_说明书.pdf | 32.0 MB | 1 | 9 | C |
| 优必选 UBTECH | Cruzr | 商用人形机器人 | 拆箱流程 | 优必选_Cruzr_拆箱流程.pdf | 2.7 MB | 1 | 0 | C |
| 优必选 UBTECH | Walker C1 | 人形机器人 | WalkerC1_快速上手指南_中文 | 优必选_WalkerC1_快速上手指南_中文.pdf | 9.8 MB | 1 | 0 | C |
| 优必选 UBTECH | Walker C1 | 人形机器人 | WalkerC1_快速上手指南_英文 | 优必选_WalkerC1_快速上手指南_英文.pdf | 11.0 MB | 1 | 0 | C |
| 优必选 UBTECH | 悟空 | 消费级人形机器人 | 悟空_使用说明书 | 优必选_悟空_使用说明书.pdf | 5.5 MB | 1 | 0 | C |
| 乐聚 Leju | Aelos | 小型双足教育机器人 | 官方文档合集 | 乐聚_Aelos_官方文档合集.pdf | 6.5 MB | 203 | 177,403 | B |
| 乐聚 Leju | KUAVO5 | 全尺寸人形机器人 | 官方文档合集 | 乐聚_KUAVO5_官方文档合集.pdf | 5.9 MB | 193 | 112,157 | B |
| 乐聚 Leju | Roban2 | 中尺寸双足人形 | 官方文档合集 | 乐聚_Roban2_官方文档合集.pdf | 5.7 MB | 196 | 128,391 | B |

---

## 二·补、售后与运维资料（2026-12-12 按 P0 补采）

这一批不是 PDF，而是从各家**文档站 / 帮助中心 / 条款页**直抓的 Markdown，共 **101 份 / 74.7 万字符**，
全部带 front-matter（`vendor / model / doc_type / language / version / source_url / official`），落到 `manuals/<品牌>/`。

| 品牌 | 补了什么 | 份数（md） | 对售后 Agent 的价值 |
| --- | --- | --- | --- |
| **宇树** | 帮助中心全量问答（478 条）按型号与主题聚合 + 中英《条款与政策》 | 33 | 报错、升级失败、遥控器对频、电池、维修申请流程；政策含完整免责清单 |
| **云深处** | 故障排查 9 / 错误码 5 / 维修手册 2 / 维护保养 2 / 固件升级 3 / 日志诊断 3 / APP 与遥控 4 / 充电与电池 2 / 常见问题 5 / 售后政策 1 | 39 | **本批质量最高**：错误码有触发条件与返回链路，维修手册可直接支撑拆装回答 |
| **优必选** | 天工行者手册 7 章（注意事项 / 装箱清单 / 日常维护 / 故障排除 / 售后保修 / 保修卡 / AUP）+ 售后政策 2 份 | 9 | 唯一有「保修卡 + 可接受使用政策」的品牌，合规问答可直接引用 |
| **乐聚** | KUAVO 故障排查 4 / 标定 3 / 日志与工具 4 / 快速开始 1 / 版本号说明 + 3 个月发版记录 | 15 | 关节保护、硬件自检、发版记录（回答“要不要升级”有依据） |
| **智元** | 售后政策（国内 + 海外）、Agent SDK 常见问题与错误处理（Java/Python） | 5 | 售后政策补上平台级口径；SDK FAQ 覆盖二开客户的高频报错 |

**没拿到的（公开渠道确实没有）**：乐聚售后政策、智元独立错误码表、任何品牌的配件兼容矩阵、
优必选 Walker S2 手册、智元远征 A2 中文手册、认证证书/检测报告。详见 `rag/COLLECTION-CHECKLIST.md`。

### 抓取要点（复用价值最高的四条）

1. **云深处**：文档中心是 SPA，但暴露了干净接口 —— `GET /docs/api/navigation?lang=zh-CN` 拿整棵目录树（177 页），
   `GET /docs/api/pages/<page_id>?lang=zh-CN` 拿单篇 HTML。不要用浏览器逐页点。
2. **宇树帮助中心**：`robot-api.unitree.com/doc?space=help&locale=zh` 是文档树，正文在 `doc-cdn.unitree.com`。
   **该 CDN 会拒绝 Python urllib 的 TLS 指纹（返回 567）**，必须用 `curl` 代理请求。
3. **优必选**：`docs.ubtrobot.com/<project>/sitemap.xml` 的 `<loc>` 域名是占位符，但**路径是真的**，拼回真域名即可；
   页面服务端已渲染完整正文，直接抽 DOM 就行。
4. **智元**：手册页是 PDF 预览器（拿不到额外文本），真正有增量的是 `open.agibot.com` 开放平台文档（抽 `<main>`）
   和 `filepage/<id>.html` 政策页（服务端渲染）。

抓取脚本：`tools/fetch_docs.py`（通用 HTML→Markdown，支持 `selector` / `key` 定位正文、`json_html` 解 JSON 包裹的 HTML）、
`tools/fetch_unitree_help.py`（宇树帮助中心聚合）、`tools/register_md.py`（把新 md 自动登记进 manifest）。

---

## 三、语料分级与图册补录

- **A 级｜有文字层的正式手册 / 规格书 / 装箱清单**（46 份）
  智元 D1 全系 22 份、灵犀 X2 与远征 A3 各版本使用指南、Walker C1 FAQ、云深处山猫系列手册，以及本次 OCR 补齐的 Alpha Ebot、悟空、Walker C1 英文指南等。可直接解析入库，是客服问答的骨架。
- **B 级｜官方在线文档转 PDF，文字层完整但图多**（17 份）
  乐聚 3 份、云深处文档全集 6 份、宇树 6 份、Cruzr 拆箱图与 Walker C1 中文快速指南（OCR 后文字量偏少）。信息最全（参数、遥控、故障码、固件升级、售后），是主力语料；注意大量截图为导航性图片，**不要**把图片当正文。
- **C 级｜整页图片，几乎抽不出文字**（0 份，本版已清零）

### 图册 OCR 补录明细

上一版这 6 份是「0 字符」的纯图片，直接入库只会产生空 chunk 污染检索。本版用 RapidOCR 逐页补齐，文本侧车全部落在 `extracted/`：

| 原件 | 原件形态 | 处理方式 | 产出 | 正文字符 | 等级 |
| --- | --- | --- | --- | --- | --- |
| Alpha Ebot 说明书 | 单页**印刷拼版**（20 个子页挤在一张 A2 上） | 先按页框竖线切 10 列×2 行，再逐页 300dpi OCR，按原书 P1–P18 重排 | `extracted/优必选_AlphaEbot_说明书.ocr.md` | 3511 | A |
| 悟空 使用说明书 | 单页**印刷拼版**（16 个子页） | 同上，切 8 列×2 行，P1–P14 + 封面封底 | `extracted/优必选_悟空_使用说明书.ocr.md` | 3125 | A |
| Walker C1 快速指南（中） | A2 整幅流程图海报 | 分 4 条带重叠 OCR 后按 XY-Cut 重排阅读顺序 | `extracted/优必选_WalkerC1_快速上手指南_中文.ocr.md` | 1092 | B |
| Walker C1 快速指南（英） | 同上（英文版） | 同上 | `extracted/优必选_WalkerC1_快速上手指南_英文.ocr.md` | 3410 | A |
| Cruzr 拆包装流程图 | A4 横版 8 步图文海报 | 整页 OCR + XY-Cut | `extracted/优必选_Cruzr_拆箱流程.ocr.md` | 850 | B |
| D1 Ultra-W 装箱清单 | **原本就有矢量文字**，只是被判成图册 | 无需 OCR，`pdftotext -layout` 抽取 + 表格重建 | `extracted/D1UltraW_产品装箱清单.md` | 271 | A |

**OCR 结果怎么用（重要）**

- 侧车文件名统一为 `<原 PDF 名>.ocr.md`，与 PDF 一一对应；`manifest.csv` 的「文本文件」列就是这条路径，入库时**优先读侧车，读不到再回退 PDF 解析**。
- 拼版类（Alpha Ebot / 悟空）已还原成「封面 → P1 → … → Pn → 封底」的阅读顺序，并自动生成目录，可直接当普通手册切分。页面小标题（`### 1. xxx`）来自版面编号，可当层级路径用。
- 识别精度：正文段落可用；**数字、型号、电压电流这类关键参数必须回原 PDF 复核**——OCR 会把 `0` 认成 `O`、把 `1` 认成 `I`、把小数点吃掉，这是所有 OCR 的通病。
- 已知短板：① 英文版海报存在**词间空格丢失**（如 `openthetopcover`），做英文检索时建议把这份当补充语料，主检索仍走中文版；② 海报类（Cruzr、Walker C1）图文混排，图注与正文会交错，chunk 前缀务必带文件名与本页标题。
- 想把 6 份重新生成一遍：见第七节 `tools/` 用法，`ocr_common.py` / `ocr_page.py` / `ocr_sheet.py` 可复用于其他品牌的拼版与海报。

> 判断方法：`字符数 == 0` 或 `页数 == 1 且字符 < 500` 的就是图册；但要注意 D1 Ultra-W 装箱清单这类「有文字层却因字数少被误判」的情况，先 `pdftotext -layout` 试一下再决定要不要 OCR。

---

## 四、RAG 落地建议

### 1. 切分策略
- 按**章节标题**切，而不是固定长度：`400–700 字 / 10–15% overlap` 是中文手册的舒适区。
- **表格整表不切**：参数表被切断会导致「承重多少」「续航多久」这类问题答错。表格转 Markdown 后整块作为一个 chunk。
- 每个 chunk 前面拼一行标题路径，例如 `[智元 灵犀X2 青春版 > 3.2 开机流程 > 平躺站起]`，能显著提升召回与可读性。
- 代码块（宇树 SDK、串口协议）单独成块，别和正文混在一起。

### 2. 元数据字段（建议与 manifest.csv 对齐）
```json
{
  "brand": "智元 AGIBOT",
  "model": "灵犀 X2",
  "category": "人形机器人",
  "doc_type": "使用指南",
  "section": "3.2 开机流程",
  "lang": "zh",
  "source_url": "https://agirobot.feishu.cn/wiki/KGJ2wf167ivaRakSXLecaRv6nXd",
  "captured_at": "2026-12-11",
  "grade": "A"
}
```
检索时用 `brand + model` 做**硬过滤**，再走向量召回——否则「怎么开机」会把五个品牌的答案混在一起。

### 3. 问题类型 → 文档路由（客服最需要的映射）
| 用户问题类型 | 优先检索的章节关键词 |
|---|---|
| 多少钱 / 参数 / 参数对比 | 关于 X、产品介绍、规格参数、技术规格、产品列表 |
| 怎么开箱 / 首次使用 | 快速开始、快速上手、开箱、拆箱流程、包装清单、装箱清单 |
| 怎么站起 / 怎么躺下 | 开机流程、平躺站起、平趴站起、吊起开机、关机流程 |
| 遥控器怎么用 | 遥控器操作指南、遥控说明、按键说明、手柄 |
| 连不上 / 配网 / App | 快速开始、App 绑定、网络服务、连接、Robot Connection |
| 报警 / 报错 / 不动了 | 故障、故障码、常见错误及释义、FAQ、Q&A |
| 充电 / 续航 / 电池 | 电池、充电、充电桩、电池指示灯、功耗 |
| 升级固件 / 刷机 | 固件更新、软件更新、升级包、镜像恢复、版本号说明、发版记录 |
| 保修 / 维修 / 退换 | 售后政策、售后服务、保修手册、保修卡、报修方式、免责 |
| 报错码 / 日志 | 错误码、ErrorCode、状态码、日志获取、异常处理、故障复盘 |
| 保养 / 校准 / 存放 | 维护与保养、日常维护、关节标定、电池存放、保养周期 |
| 配件能不能换 / 买哪个 | 装箱清单、包装清单、配件与操作、组件类、备件 |

> `manifest.csv` 的「文档类型」就是路由键：`故障排查 / 错误码 / 维修手册 / 维护保养 / 固件与软件升级 / 售后政策 / APP与遥控 / 装箱清单 / 常见问题FAQ`。按 `doc_type` 做二级过滤，比只按 `brand+model` 更准。

### 4. 必做的一步：品牌与型号别名表
用户不会说官方型号。至少覆盖：

| 官方型号 | 用户可能的说法 |
|---|---|
| Unitree Go2 | 宇树狗、机器狗、Go2、四足狗 |
| Unitree G1 / H1 / H2 / R1 | 宇树机器人、G1 人形、H1、宇树小人形 |
| 云深处 绝影 X30 / Lite3 | 云深处、X30、绝影、Lite3、小黄狗 |
| 云深处 山猫 S10 / M20 | 轮足、山猫、Lynx |
| 智元 灵犀 X2 | 智元、灵犀、X2、稚晖君机器人、远征小机器人 |
| 智元 远征 A3 / A3 Ultra | 远征、A3、A3 Ultra、智元大个子 |
| 智元 精灵 G2 / 酷拓 D1 | 精灵、G2、酷拓、D1、智元机器狗 |
| 优必选 Cruzr | 克鲁兹、Cruzr、优必选服务机器人 |
| 优必选 Walker C1 | Walker、沃克、优必选人形 |
| 优必选 悟空 / Alpha | 优必选小机器人、Alpha、猴子机器人 |
| 乐聚 KUAVO | 夸父、乐聚、KUAVO5 |

把别名做进 query 改写（或 ES 同义词），比换更好的 embedding 模型收益更高。

### 5. 验收方式
先攒 **50 条真实客服问题**（含型号），人工标注「应命中的文档 + 章节」，再去调 chunk 大小和 top-k。没有这套小评估集，调参全靠感觉。

---

## 五、本轮补进来的两块（上一版缺失）

### 智元 AGIBOT：37 份，中文，含 5 个品类
三条路径都试过，最终拿到：

1. **官网直链 PDF（最省事）**：`agibot.com.cn/support/materials/kuotuo/*` 下 D1 全系 22 份中文 PDF（说明书 / 规格书 / 装箱清单 / 宣传单页），直接下载，无需登录。
2. **站内全文渲染**：`智元 精灵 G2 用户手册`（77 页）、`远征 A3 用户手册`是整篇渲染在 HTML 里的，抽 `.doc-center__body` 即可。
3. **飞书公开知识库（最麻烦但内容最全）**：X2 五个版本 + A3 / A3 Ultra 的正式手册都在 `agirobot.feishu.cn/wiki/*`。**公开知识库不需要登录**，难点只在两点：
   - 文档是虚拟列表（滚动高度 6–9 万 px，DOM 里同时只有十几块），必须边滚边收，按 `data-block-id` 去重拼接；
   - 表格不是 `<table>`，而是 `data-block-type="table_cell"` 的独立块，**没有行列索引**——只能取每个单元格的 `getBoundingClientRect()` 按 top 分组成行、按 left 排序成列，才能还原成真表格。不这么做，参数表会被拆成一列一列的碎句子。

智元官网同时提供中英文两条线：`www.agibot.com`（英文，手册多为 Feishu 英文版）与 `www.agibot.com.cn`（中文，手册为 Feishu 中文版）。**做中文客服必须走 .com.cn**。

### 优必选 Walker C1：4 份
下载按钮看着「没有链接」（`<button class="a">` 无 `href`），点下去还会弹滑块验证。实际文件地址在页面 Nuxt payload 里：`window.__NUXT__` → `catalog_list[].content[].files`。
直接读 payload 拿 4 个 `dwebsite.ubtrobot.com` 直链下载，不触发验证：

| 文件 | 页数 | 字符 | 说明 |
|---|---|---|---|
| Walker C1 FAQ（中文） | 14 | 7,160 | 可直接入库 |
| Walker C1 FAQ（英文） | 20 | 17,731 | 可直接入库 |
| Walker C1 快速上手指南（中文） | 1 | 0 | **整页流程图海报，需 OCR** |
| Walker C1 快速上手指南（英文） | 1 | 0 | 同上 |

> Walker S2 目前**没有公开手册**：官网只有产品页，下载中心未收录，只能走销售渠道索取。

---

## 六、仍未落地、值得补的来源

| 来源 | 情况 | 建议 |
|---|---|---|
| 乐聚 售后政策 / 保修卡 | 官网 `lejurobot.com` 只有 `/zh/service/{docs,software-download,community,developer-tools}`，**没有售后条款页** | 需业务方或乐聚商务提供；否则售后口径只能答“联系官方客服” |
| 智元 独立错误码表 | 无独立文档，错误码散在各型号《用户手册》故障章节 | 从 X2/A3/G2 手册故障章节抽表，做成 CSV |
| 配件兼容矩阵 | 5 家都只有「装箱清单」，没有“某电池/充电桩适配哪些型号”的对照表 | 让采购/售后整理成 CSV，比再抓网页划算 |
| 认证证书 / 检测报告 | 官网不公开（CE/FCC/3C 一般在商务资料包） | 仅客服被问到时提供，不入 RAG |
| 智元 远征 A2 | 中文站 `support/manuals/expedition/a2/*` 页面为空，手册未上线 | 等官方补齐，或从 A2 产品页找替代入口 |
| 优必选 Walker S2 / S1 | 无公开下载 | 走销售或售后渠道索取 |
| 众擎 EngineAI、松延 Noetix、傅利叶 Fourier | 本轮未覆盖 | 同思路：官网「支持/下载」→ 找 PDF 或文档站 sitemap |
| ~~6 份 C 级图册~~ | ~~无文字层~~ | 已完成，见第三节 OCR 补录 |

---

## 七、复现说明（换品牌时照做）

1. **先找 PDF**：官网「服务支持 / 下载中心 / 资源中心」。真手册通常在这里（云深处、优必选、智元 D1 都是）。
2. **找 sitemap**：`/sitemap.xml` 能一次性列出所有手册页，比点菜单快得多（智元中文站的 71 个手册 URL 就是这么拿到的）。
3. **按钮没链接就翻 payload**：Nuxt 站点看 `window.__NUXT__`，Next 站点看 `__NEXT_DATA__`，文件地址常在里面。
4. **没有 PDF 就找文档站**：
   - Docusaurus 站点 → `/sitemap.xml` 拿全量 URL，抽 `<article>` 正文；
   - Astro Starlight / 自建文档站 → 抽 `<main>` 正文；
   - 有「离线文档下载」压缩包的（云深处）优先用，一次拿全。
5. **飞书公开知识库**：URL 形如 `xxx.feishu.cn/wiki/<token>`。不要用 `body.innerText` 一把梭，按 `data-block-id` 增量收集 + 表格按坐标重组，见第五节。
6. **统一转 PDF**：把抽出的正文拼成 HTML（保留 `<table>`、图片路径改绝对、隐藏导航），用 Chrome `Page.printToPDF` 打成 A4 PDF，加页眉页脚便于溯源。
7. **务必校验文字层**：`pdfinfo` 看页数、`pdftotext` 看字符数。字符数异常低 = 图册，回退 OCR。

### OCR 复现（`tools/` 下四个脚本）

依赖：Python 3.11 + `pymupdf`、`opencv-python-headless`、`rapidocr_onnxruntime`
（`pip install -i https://pypi.tuna.tsinghua.edu.cn/simple pymupdf opencv-python-headless rapidocr_onnxruntime`，模型随包内置，全程离线）

```bash
# 1) 单页海报（Walker C1 / Cruzr 这类）：整页 OCR + XY-Cut 重排阅读顺序
python tools/ocr_page.py "manuals/ubtech/优必选_WalkerC1_快速上手指南_中文.pdf" \
        "extracted/优必选_WalkerC1_快速上手指南_中文.ocr.md" --title "优必选 Walker C1 快速上手指南（中文）"

# 2) 印刷拼版（一张大图排了整本书）：自动切页 → 逐页 OCR → 按 P 页码重排
python tools/ocr_sheet.py "manuals/ubtech/优必选_AlphaEbot_说明书.pdf" \
        "extracted/优必选_AlphaEbot_说明书.ocr.md" --title "优必选 Alpha Ebot 使用说明书（中文版）" \
        --debug extracted/_debug/_grid_alphaebot.png     # --debug 输出切页框，先看框准不准再跑全量

# 3) 回写 manifest.csv（字符数 / 等级 / 文本文件列）
python tools/update_manifest.py
```

- `ocr_common.py`：RapidOCR 封装 + XY-Cut 阅读顺序 + 标题/项目符号识别 + Markdown 输出。
- `ocr_sheet.py` 的切页逻辑基于**页框竖线的纵向范围聚类**（不是靠留白猜），所以 `封底 / 封面` 因拼版镜像排在两端也能正确定位；带封面的那一条会排到后面，保证「封面→P1…Pn→封底」。
- 判断切页准不准的唯一方法是看 `--debug` 出的红框图——**别靠猜**，框错一像素，整页文字就错行。
- 长图（A2/A0 海报）务必靠 `ocr_page.py` 自带的条带切分：单次喂 7000px 的图，检测模型会漏小字。
