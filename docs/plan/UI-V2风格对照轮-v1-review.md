# UI V2 风格对照轮 v1 Review

- 轮次：第二阶段 2-2a
- 执行范围：保留 v2-1，新增 v2-2 白/银/黑科技风
- 本记录：执行员自评与可复现实测；不替代评审结论

## 一、范围与依据

本轮依据 `docs/plan/UI-V2风格对照轮-v1.md`、`docs/plan/UI-V2原型轮-v1-review.md` 与 `docs/plan/阶段二路线图-v2.md` 执行。原 `prototypes/v2` 原样改名为 `prototypes/v2-1`，再复制为 `prototypes/v2-2`；原型轮第 3 步全量页面继续暂停。

两版固定使用 `/`、`/home-brand`、`/products/1`、`/admin/products` 四条路由，保持同一文案、区块顺序、卡片数量、表格列和槽位体系。v2-2 只替换 tokens、占位图形与组件样式，未改页面结构、路由或数据文案。

## 二、文件清单

### 目录与文档

- `prototypes/v2/` → `prototypes/v2-1/`：原型目录改名；补充自身路径说明。
- `prototypes/v2-2/README.md`：新增风格对照说明、色板表、启动方式。
- `prototypes/README.md`：更新为 v1、v2-1、v2-2 三版说明与并行端口。
- `docs/README.md`：登记本 Review 条目。
- `docs/plan/UI-V2风格对照轮-v1-review.md`：本记录。

### v2-1 修订与 v2-2 复制

- `prototypes/v2-1/package.json`：依赖声明固定为正式前端已使用的版本；无新增第三方包。
- `prototypes/v2-1/src/components/MediaSlot.vue`：按 `slot` 从 manifest 读取 label，页面 label 仅作缺省值；修复上一轮 P3，行为与 v2-2 一致。
- `prototypes/v2-1/README.md`：路径说明改为 v2-1。
- `prototypes/v2-2/index.html`、`package.json`、`pnpm-lock.yaml`、`tsconfig.json`、`vite.config.ts`：复制基线；端口改为 5178、依赖声明固定。
- `prototypes/v2-2/src/main.ts`、`router.ts`、`env.d.ts`、`data/content.ts`、`assets/placeholders/manifest.json`：复制基线，槽位元数据未改。
- `prototypes/v2-2/src/pages/HomePage.vue`、`HomeBrandPage.vue`、`ProductDetailPage.vue`、`AdminProductListPage.vue`：结构与文案保持一致，仅样式层改动。
- `prototypes/v2-2/src/components/IconSlot.vue`、`PageHeader.vue`：结构保持一致；本地图标颜色换为唯一冷钢蓝强调色。
- `prototypes/v2-2/src/components/MediaSlot.vue`：占位图形、边界与中性色换肤；props 与 `?slots=1` 行为不变，label 仍由 manifest 单一事实源提供。
- `prototypes/v2-2/src/styles/tokens.css`：白/银/石墨黑/单一冷钢蓝色板、8/10/12px 圆角、克制阴影。
- `prototypes/v2-2/src/assets/icons/*.svg`：6 个本地图标仅调整描边颜色，无图标库和外链。
- `prototypes/v2-2/README.md`：新增色板对照表、差异说明与端口说明。

### 对照证据

- `docs/plan/assets/ui-v2-compare/home.v2-1.png`、`home.v2-2.png`
- `docs/plan/assets/ui-v2-compare/home-brand.v2-1.png`、`home-brand.v2-2.png`
- `docs/plan/assets/ui-v2-compare/product-detail.v2-1.png`、`product-detail.v2-2.png`
- `docs/plan/assets/ui-v2-compare/admin-product-list.v2-1.png`、`admin-product-list.v2-2.png`
- `docs/plan/assets/ui-v2-compare/comparison.json`：CDP 逐页正文、槽位数量和外部请求采集结果。

构建产生的 `dist/`、`node_modules/` 与临时 TypeScript build info 未纳入交付文件。

## 三、对照证据与自动化验证

### 3.1 逐页正文和槽位对照

采集方式：两个 dev server 分别监听 5177/5178；无头 Chrome 访问同一路由并追加 `?slots=1`，等待 `#app` 实际挂载后读取 `document.body.innerText`，同时读取 `.media-slot` 数量与资源时序表。结果原始输出：

```text
home: mounted=true/true textEqual=true slots=4/4 external=0/0
home-brand: mounted=true/true textEqual=true slots=1/1 external=0/0
product-detail: mounted=true/true textEqual=true slots=3/3 external=0/0
admin-product-list: mounted=true/true textEqual=true slots=3/3 external=0/0
```

`manifest.json` Node 校验结果：9 个槽位，必需字段齐全；页面实际使用的 `home-hero`、`brand-hero`、`home-product-1/2/3`、`product-hero`、`product-detail-1/2`、`admin-product-thumb` 均命中，`missing=[]`。两版 manifest 的 `slot/label/ratio/recommended` 字段逐项一致。

### 3.2 构建与类型

两版均执行了 `pnpm typecheck` 与 `pnpm build`，原始退出码：

```text
V21_TYPECHECK_EXIT=0 V21_BUILD_EXIT=0
V22_TYPECHECK_EXIT=0 V22_BUILD_EXIT=0
```

两版均使用 Vite 8.2.2；构建成功，未引入新依赖。`package.json` 已从 `latest` 固定为正式前端当前版本：Vue 3.5.42、Vue Router 5.3.1、Vite 8.2.2、`@vitejs/plugin-vue` 6.0.8、TypeScript 5.7.3、vue-tsc 2.2.10。

### 3.3 网络与禁止清单

四条路由 × 两个版本的 CDP `performance.getEntriesByType("resource")` 外部过滤结果均为 `external=0/0`。图标来自本地 SVG；占位图形为 CSS 几何形状；无图片 CDN、字体文件、图标库、密钥或真实用户数据。

代码复核确认 v2-2 只保留一个强调色 `#2E6C8E`；其余为白、近白、银灰、石墨和中性灰。未发现彩色大面积渐变、霓虹光晕、彩色阴影、粒子/网格铺满全屏或玻璃拟态。占位背景使用轻微银灰渐变，符合任务书允许范围；`prefers-reduced-motion` 规则沿用 v2-1。

### 3.4 端口清理

两版均曾同时启动并完成采集；采集后已停止。结束检查命令：

```powershell
netstat -ano | Select-String ':5177|:5178'
```

应以无输出作为清理标准，停止后未保留 5177/5178 监听进程。

## 四、偏差与已知留白

- 本轮严格停在风格对照，不铺开登录、商城列表、购物车、社区、个人中心和管理端其它页面；这些留给方向确定后的 2-3/后续轮次。
- 为修复上一轮 label 与 manifest 不一致，`MediaSlot` 在两版都增加了 manifest label 读取。这是两版共同的占位体系修复，不构成 v2-1/v2-2 的视觉差异。
- v2-2 的 `/home-brand` 仍保留石墨黑主视觉块，但页面整体不是全暗色；白色导航与后续近白分区保留，符合“白底为主、允许主视觉深色块面”的口径。
- 截图为 1440×900 桌面视口；本轮未新增移动端页面，也未改正式应用。

## 五、建议处理

请所有者优先对比 `home`、`product-detail`、`admin-product-list` 三组截图，再决定采用 v2-1、v2-2，或指定局部混合方案。方向确认后再进入 2-3 骨架轮，并将选定 tokens 作为正式前端增量设计依据；本轮不自行判定方向、不提交推送。

---

# 评审复核与所有者决定（评审方，2026-09-16）

## 一、所有者决定（生效）

**采用 v2-1 方向**（现有克制风格：白底 + 品牌青蓝强调 + 信息层级优先）。该决定记入路线图决策项 **D5**。

- `prototypes/v2-1/` = **采用方向，后续原型与正式前端的视觉基准**；
- `prototypes/v2-2/`（白/银/黑科技风）= **未采用备选**，停止维护（保留/删除由所有者另行决定，见路线图 D5 备注）。

## 二、对照有效性复核（通过）

对照实验成立的前提是"两版只差视觉层"，评审独立核实：

| 检查项 | 结果 |
| --- | --- |
| 页面源码差异 | `git diff --no-index` 显示 pages 仅 **2 行**（`AdminProductListPage`、`HomeBrandPage` 各 1 处），`HomePage` / `ProductDetailPage` 页面模板**逐字相同**（HomePage template 两端均为 2152 字符、内容相等）✓ |
| 组件差异 | 仅 `MediaSlot.vue` 5 行（manifest label 修复），其余组件一致 ✓ |
| `manifest.json` | **零差异**（slot/label/ratio/recommended 全一致）✓ 符合"槽位体系不变"的要求 |
| 执行员证据 | 4 条路由 × 2 版：`textEqual=true`、`slots=4/4、1/1、3/3、3/3`、`external=0/0` ✓ 与评审的判断一致 |
| 构建 | 两版 `typecheck`/`build` 退出码均 0 ✓；依赖已 pin（Vue 3.5.42 / Vue Router 5.3.1 / Vite 8.2.2 / plugin-vue 6.0.8 / TS 5.7.3 / vue-tsc 2.2.10）✓ |

## 三、三条待修项的闭环（均通过）

1. **label 与 manifest 不一致** → `MediaSlot` 现在 `import manifest` 并按 `slot` 取 `resolvedLabel = slotMeta?.label ?? props.label` ✓；对照文本中已显示"首页商品卡 1"，不再是"机械臂" ✓；
2. **dev server 遗留** → 复核时 5177 / 5178 **均无监听** ✓；
3. **依赖写 `latest`** → 已 pin（见上表）✓。

## 四、评审方缺陷披露

本轮评审**未在 2-2a 交付时先行复核**（所有者已直接看图定方向），属流程倒置：正常顺序应是"评审先确认对照有效性 → 所有者再决策"。本次经独立复核确认对照有效，**结论不受影响**；但若当时两版存在结构性差异，所有者的比较会被污染。后续同类"对照类"轮次，评审将在**所有者看图之前**先出有效性结论。

## 五、下一步（待所有者选择，见路线图）

- **路线 A（推荐）**：按 v2-1 铺满原型全量页面 → 所有者再审 → 落地正式前端（改动前可见，返工最小）；
- **路线 B**：跳过原型铺页，直接进 2-3 骨架轮 + 逐页落地正式前端（原型只保留 4 页方向样张）；
- 无论哪条，**2-3 骨架轮的放行条件不变**（admin HTML 骨架、首屏资产审计、规范 v2 增量按 v2-1 风格、布局骨架、a11y 基线）。
