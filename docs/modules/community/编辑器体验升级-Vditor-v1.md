# 编辑器体验升级：Vditor 所见即所得 v1（任务书）

> 为 codex 落地任务书与评审验收依据。背景：上一版用 `md-editor-v3`（源码式 Markdown 编辑器）无法满足"像写 Word / CSDN"的预期——空选区点工具栏会插入成对标记、正文可见 `**`，属范式问题而非配置问题。
> 已定决策：**换用 Vditor 的所见即所得模式（wysiwyg）**；**存储仍是 Markdown 源码**（后端与数据库零改动，既有 `markdown-it + DOMPurify` 详情渲染管道与历史纯文本文章全部继续兼容）；顺带做**粘滞工具栏 + 全屏 + 字数统计**。
> 惯例：Review 五段式；双端 typecheck/build；依赖变更与体积写入 Review。

## 一、本轮范围

- `ArticlePublishView` 编辑器由 `md-editor-v3` 替换为 **Vditor（mode: wysiwyg）**；移除 `md-editor-v3` 依赖与样式导入，新增 `vditor` 依赖。
- 保留并沿用上一轮已验证的页面稳定 min-height、`overflow: visible` 与图片插入走 URL 对话框的做法；编辑器正文改为随内容增长，Vditor 使用 `height: "auto"` 与 `minHeight: 560` 保持首屏可用高度。
- 明确不做：存储改 HTML（本轮不引入 HTML 富文本范式）、真实文件上传、动态正文改 Markdown（动态仍纯文本）、草稿自动保存、粘贴/拖拽图片特殊处理。

## 二、依赖变更

```text
apps/web 移除：md-editor-v3（含 lib/style.css 导入与 @types 相关引用）
apps/web 新增：vditor（+ 其样式 vditor/dist/index.css）
保留不动：markdown-it、dompurify（详情渲染与消毒管道不变）
```
- 版本与产物体积变化（含编辑器是否仍为异步 chunk）记录到 Review；Vditor 是命令式编辑器类，使用动态 `import()` 在挂载时按需加载。

## 三、编辑器接入要求（关键配置）

1. **所见即所得**：`mode: 'wysiwyg'`（正文不出现 `**`/`***`；选中文字点工具栏按钮即变粗/斜体）。
2. **内容自适应高度**：Vditor 使用 `height: "auto"` 与 `minHeight: 560`，正文随内容增长由页面整体滚动；`ArticlePublishView` 页面保持 min-height/`overflow: visible`，工具栏下拉不得被裁剪，挂载成功不得自动抢焦点或改变进入页面时的滚动位置。
3. **粘滞工具栏**：`toolbarConfig: { pin: true }`——正文滚动时工具栏保持在顶部可点。
4. **全屏**：工具栏保留 `fullscreen` 项；全屏进入/退出不得残留滚动锁定（退出后页面可正常滚动）。
5. **字数统计与上限**：使用 Vditor 计数能力（如 `counter: { enable: true, max: 20000 }`）或 `input` 回调自算，页面 hint 显示 `字符数 / 20000`；超限前端拦截并提示，**后端 `@Size(max=20000)` 仍是最终防线**（后端不改）。
6. **工具栏精简**：只保留技术写作所需项（标题、加粗、斜体、引用、列表、代码块、行内代码、链接、图片、表格、分割线、撤销重做、全屏、预览切换可不要——wysiwyg 下无需源码预览）；**不要**出现 KaTeX/Mermaid/目录/导出等无关项。
7. **图片插入**：使用自定义 `insert-image` 工具栏按钮直接弹 `ElMessageBox.prompt` 输入 http(s) URL（校验非空与协议），成功即插入图片节点；不启用 Vditor 原生 `upload`，避免先打开系统文件选择框再丢弃用户选中的文件；取消时安全返回、不插入空图。
8. **取值与存储**：提交时取 Vditor 的 Markdown 值（`getValue()`）作为 `content` 提交——**保证写入数据库的仍是 Markdown 源码**；新建提交走 `createArticle`、编辑走 `updateArticle`（接口不变）。
9. **编辑回填与往返**：编辑模式先把既有 Markdown 灌入 Vditor（wysiwyg 自动转换），**必须验证往返**：拿一篇含标题、加粗、无序列表、代码块、图片的文章走"载入 → 原样保存"，对比保存前后 `content` 差异；若 Vditor 对 Markdown 做了规范化（列表符号、空行等），在 Review 记录差异样例并说明可接受性（不允许大范围无意义重排）。

## 四、验收标准

1. `pnpm --filter @jiyu/web typecheck`、`build` 通过；Review 记录依赖增减、体积与 chunk 归属变化。
2. 浏览器手测：
   - 写正文时**看不到任何 `**`/`***`**，选中文字点"粗体/斜体"直接生效；空选区点击不再出现孤立标记（若无选区，按钮无效果或按 Vditor 默认行为，但不得残留难懂字符）；
   - 滚动长正文时工具栏保持可见（pin 生效）；全屏进入/退出正常；
   - 字数统计随输入更新，超过 20000 前端拦截并提示；
   - 代码块（含语言选择）、表格、图片 URL 插入、链接均可用；
   - 编辑旧文章：内容正确回填、保存后详情渲染正常、点赞/收藏计数不变；往返 diff 已记录；
   - 窄屏（<1024px）可正常写作，不出现横向滚动或布局错位。
3. 后端零改动（PUT/校验/渲染管道不变）；Review 五段式；结论交评审，不自行提交。

## 五、提交建议

```text
feat: 文章编辑器换用 Vditor 所见即所得并补充写作体验
docs: 补充编辑器体验升级任务书、Review 记录与文档索引
```

## 验收结果

- 已实现：`ArticlePublishView` 改用 Vditor `wysiwyg`，内容自适应高度（`height: "auto"`、`minHeight: 560`）、粘滞工具栏、全屏、Markdown 计数上限 20000、图片 URL 对话框插入；提交使用 `getValue()`，详情 Markdown-it + DOMPurify 管道与后端接口未改。
- 自动化：`pnpm --filter @jiyu/web typecheck`、`pnpm --filter @jiyu/web build` 通过；旧 Markdown 往返检查记录于本轮 Review，差异为 Vditor 规范化产生的末尾换行。
- 浏览器手测：本轮未由执行环境实际点击，待评审按第四节逐项确认；本记录不作评审通过结论。
