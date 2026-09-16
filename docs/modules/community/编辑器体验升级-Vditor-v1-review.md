# 编辑器体验升级：Vditor 所见即所得 v1 Review 记录

## 一、完整文件清单

本轮仅替换用户端文章编辑器与相应依赖、任务记录和索引；无后端、迁移、接口、共享类型、admin 或 `prototypes/v1` 改动，无删除文件。上一轮尚未提交的社区编辑功能文件不重复计入本轮；工作区中既存的 `docs/rules/代码质量规范-v1.md` 修改与 `docs/design/SpringSecurity认知参考-v1.md` 未跟随本轮修改，也不纳入清单。

### 迁移

- 无迁移文件：数据库 schema、`article.content` 字段及两库均不变。

### domain

- 无 domain 文件变更：继续使用既有 `ArticleCategory` 与文章请求/响应契约。

### application

- 无 application 文件变更：创建/编辑服务、Markdown 存储语义与权限逻辑不变。

### infrastructure

- 无 infrastructure 文件变更：未改文章表、Mapper 或持久化列。

### web

- 无后端 web 文件变更：未改 Controller、DTO、SecurityConfig 或 API 路径。

### 测试

- 无后端测试文件变更：本轮没有新增后端契约；前端构建校验与编辑器转换往返检查见第四节。

### shared / api-client

- `app/frontend/apps/web/package.json`：移除本轮原编辑器依赖 `md-editor-v3`，新增 `vditor@^4.0.0`；保留上一轮已引入且本轮继续使用的 `markdown-it`、`dompurify` 和 `@types/markdown-it`；新增 `postinstall` 资源复制及 build 前复制脚本。
- `app/frontend/pnpm-lock.yaml`：锁定 Vditor 及其运行时传递依赖，并移除 md-editor-v3 依赖链；未新增其它直接依赖。锁文件中 Vite、Node 类型等既有版本未作为本轮目标变更。
- 无 shared 类型、api-client 文件变更：`createArticle`/`updateArticle` 的 `content` 仍为 Markdown 字符串，接口与后端零改动。

### 页面组件

- `app/frontend/apps/web/src/views/forum/ArticlePublishView.vue`：移除 MdEditor 组件和样式导入，改为动态加载 Vditor 命令式实例；由 JS 创建独立挂载子节点，避免 Vue 重写 Vditor 宿主 class；正文由 `<label>` 改为 `.field`，保留 `wysiwyg`、粘滞工具栏、精简工具栏、全屏、Markdown 计数上限和图片 URL `ElMessageBox.prompt`；高度改为 `auto + minHeight: 560`，创建/编辑提交统一取 `getValue()` 写入既有 `content`。
- `app/frontend/apps/web/src/views/forum/ArticleDetailView.vue`：删除 Markdown 详情容器上的 `white-space: pre-wrap`，保留 `overflow-wrap: anywhere` 与 `line-height`，修复文章详情排版异常/空白；未改纯文本动态详情。
- `app/frontend/apps/web/scripts/copy-vditor.mjs`：新增纯 Node 资源复制脚本，将 `node_modules/vditor/dist` 复制到被忽略的 `public/vditor/dist`，供 Vditor 的 `/vditor/dist/...` 运行时请求使用。
- `app/frontend/apps/web/index.html`：补全 HTML5 文档骨架、UTF-8 与 viewport 声明；移除全局 Lute preload，新增空 favicon data URL，避免非编辑器页面无效预加载与 favicon 404。

### 文档与索引

- `docs/modules/community/编辑器体验升级-Vditor-v1.md`：本轮任务书验收结果回填，仅文档。
- `docs/modules/community/编辑器体验升级-Vditor-v1-review.md`：本 Review 记录，仅文档。
- `docs/README.md`：补充 Vditor 任务书/Review 文件清单并将社区内容编辑最新指针更新为 Vditor 轮，仅文档。
- `.gitignore`：忽略生成的 `app/frontend/apps/web/public/vditor/` 第三方资源目录。

## 二、推荐阅读顺序

1. 迁移：先确认“无迁移、`article.content` 不变”，核对本轮没有把存储格式从 Markdown 改成 HTML。
2. domain：确认“无 domain 改动”，检查文章分类与内容契约仍沿用上一轮。
3. application：确认“无 application 改动”，核对创建/编辑权限、计数、作者和创建时间逻辑没有被编辑器替换牵连。
4. infrastructure：确认“无 infrastructure 改动”，核对没有新增列或改变文章保存 SQL。
5. web：确认“无后端 web 改动”，核对 `/api/articles/**`、校验和 SecurityConfig 均未变化。
6. 测试：确认“无后端测试改动”，再看第四节前端 typecheck/build 与 Lute 往返证据，避免把构建通过误读成浏览器验收通过。
7. `app/frontend/apps/web/package.json`、`app/frontend/pnpm-lock.yaml`：看 md-editor-v3 → Vditor 的依赖切换，核对没有新增任务书以外的直接依赖，且 markdown-it/DOMPurify 仍保留。
8. `app/frontend/apps/web/src/views/forum/ArticlePublishView.vue`：按“动态 import → JS 创建 mountNode → Vditor options → `getValue()` 提交 → destroy/移除节点”阅读；重点核对 Vue 只管理 wrapper、`mode: wysiwyg`、`height: "auto"`、`minHeight: 560`、`toolbarConfig.pin`、fullscreen、counter max 20000、图片 URL 校验/取消安全和正文字段不再被隐式 label 包裹。
9. `docs/modules/community/编辑器体验升级-Vditor-v1.md`：查看任务边界、手测清单与验收回填；
10. `docs/README.md`：确认新任务书与 Review 已进入社区索引，最新指针没有跳过上一轮背景。

## 三、与任务书/上一轮差异、兼容影响与已知留白

- 相比上一轮 `md-editor-v3` 方案，本轮改用 Vditor `mode: "wysiwyg"`；编辑正文不再把 `**`、`*` 等源码标记作为主要编辑体验，工具栏保留标题、强调、引用、列表、代码、链接、图片、表格、分割线、撤销/重做和全屏。
- Vditor 通过动态 `import("vditor")` 在挂载时加载。它是命令式编辑器类，不使用 `defineAsyncComponent` 包装；提交仍调用实例 `getValue()` 获取 Markdown，未改变接口或数据库语义。
- **本轮根因与修复**：此前把 Vditor 直接挂在 Vue 管理的 `editorHost` 上；Vditor 会向该节点写入 `class="vditor"`，而 Vue 的 `:class` 在加载/错误/纯文本状态切换时会重写宿主 class，把 `vditor` 类抹掉，导致 Vditor 布局 CSS 失效，表现为工具栏塌陷和正文错位。现由 `mountEditor()` 创建独立 `mountNode` 后传给 Vditor，`editorHost` 只做纯 wrapper；判据额外核对 `instance.vditor.element === mountNode` 且已连接，清理按 destroy → 移除节点 → 重置引用执行，并在挂载开始清掉残留子节点。**`mountNode` 禁止挪回模板，否则会重现 Vue/Vditor 的 class 争用。**
- Vditor 运行时资源改为本地：`copy-vditor.mjs` 在 `postinstall` 与 `build` 前复制 `node_modules/vditor/dist` 中实际需要的 `index.css`、`js/lute`、`js/icons`、`js/i18n`、`css/content-theme`、`images/emoji` 到 `public/vditor/dist`，初始化使用 `cdn: "/vditor"` 与 `cache: { enable: false }`，避免 unpkg/jsdelivr 和陈旧 localStorage 缓存；补齐内容主题与 emoji 目录，避免 Vite fallback 将缺失资源返回为 HTML。
- 挂载失败不再静默：编辑器初始化包裹 `try/catch`，记录 `console.error`、弹出分因提示并显示可操作错误态；挂载后按 200ms 间隔轮询当前实例 `after` 回调与独立 mountNode 的 connected 状态，最长等待 5 秒，成功后只清除加载态，不自动聚焦，避免进入页面时滚动到编辑器。
- Vditor 内部 `addScript` 在资源失败时会以原始 `Event` reject Promise，控制台可能出现一条 `Uncaught (in promise) Event`；这是第三方库行为，本轮不添加全局 `unhandledrejection` 吞异常，以免掩盖真实加载问题。
- 失败诊断除记录 `#vditorLuteScript` 是否存在及其 src 外，还从 `performance.getEntriesByType("resource")` 过滤 `/lute.min.js`，记录实际失败/请求 URL、耗时与 `responseStatus`；因为失败时 Vditor 可能已移除 script 元素，不能只依赖 DOM 节点字段。若使用 DevTools Request blocking，拦截请求可能不产生 resource entry，`luteResources` 为空不等于没有发请求。
- 浏览器加载判据：保留 Resource Timing 的 `responseStatus`；真实缺失脚本以“HTTP 404 + `window.Lute === undefined`”联合判断。之前用 `Invoke-WebRequest`（`Accept: */*`）探测缺失资源得到 200 HTML，是探测方式造成的假象，不代表浏览器 `<script src>` 的行为。探针中的 `VUE_ROUTER_R0004 No match found for path "/"` 由迷你路由未注册探针路径造成，不是应用路由问题。
- `console.error(cause)` 对第三方原始 `Event` 的序列化信息量有限（实测可能只有 `{}`），同时补记 `cause.type` 与目标脚本 `src`，不通过全局异常监听吞掉该 Promise 异常。
- 5 秒仍未完成时保留错误态，并提供“刷新重试”和“改用纯文本编辑”；降级 textarea 继续绑定同一个 `content`，提交仍以当前实例 `getValue()` 为优先、不可用时回退 `content`，避免白屏和丢稿。
- 编辑器正文使用 `height: "auto"`、Vditor 选项 `minHeight: 560` 随内容增长，编辑面板保留稳定 `min-height: 1040px`，`.editor-shell`/`.editor-panel` 均为 `overflow: visible`，以避免工具栏下拉被裁剪；页面整体承担长正文滚动。
- `index.html` 现为完整 HTML5 骨架，声明 UTF-8 以避免动态加载的 `zh_CN.js` 出现 `æ...` 乱码；已移除全局 Lute preload，并用空 favicon data URL 消除 favicon 404。
- 图片按钮没有接真实上传：已移除 Vditor 原生 `upload.handler`，改为自定义 `insert-image` 工具栏按钮，点击即打开 Element Plus `ElMessageBox.prompt`，只接受非空 `http(s)` URL；避免先弹系统文件选择框再丢弃所选文件；取消或空值不会插入空图片。
- 详情页 Markdown-it + DOMPurify 渲染管道未改；后端、shared/api-client、路由权限和计数逻辑均未改。
- **文章详情空白修复（本轮补录）**：`.content` 上的 `white-space: pre-wrap` 会把 Markdown 渲染结果的换行文本节点再次按原始换行展示，实测详情内容区域高度为 777px；删除后按正常块级排版为 365px，约为 2.13 倍差异。修复前渲染结果残留 32 个 `\n`，块间距实测为 38–59px；删除后由 `breaks: true` 负责 Markdown 单换行转 `<br>`，历史纯文本换行不会丢失。**不要动 `PostDetailView.vue` 的 `.post-text { white-space: pre-wrap }`，那是纯文本容器。**
- **旧文章往返验证**：使用 Vditor 同源的 Lute 转换链 `Md2VditorDOM → VditorDOM2Md` 对含标题、加粗、斜体、无序列表、代码块、表格和图片的历史 Markdown 做“载入→取值”检查。输入长度 130、输出长度 131；正文内容和语法均保持，唯一差异是输出末尾增加一个换行 `\n`。这是编辑器规范化的边界差异，不是大范围重排；保存后仍是可被既有 Markdown-it 管道消费的 Markdown。
- 已知留白：没有可用的浏览器自动化环境，因此本轮未在真实浏览器点击完成粘滞、全屏、窄屏、图片对话框和网络请求检查；这些仍由评审按第四节手测确认。
- 本次裁剪后的本地 Vditor 资源共 37 个文件、3,972,391 bytes，不入库，依赖安装或构建时可再生；未复制 echarts、mermaid、katex、plantuml 等无用资源。

## 四、自动化验证与手动步骤

### 自动化验证

- `pnpm --filter @jiyu/web typecheck`：通过，Vue/TypeScript 类型检查无错误。
- `node scripts/copy-vditor.mjs`：通过；生成 37 个本地资源文件，共 3,972,391 bytes，`git check-ignore` 确认命中 `.gitignore`。
- 本地 Vite 静态资源检查：各路径均同时核对 HTTP 状态、Content-Type 与字节数，而非只看 200：`index.css` 为 200 / `text/css` / 47,618 bytes，`lute.min.js` 为 200 / `text/javascript` / 3,743,299 bytes，icons `ant.js` 为 200 / `text/javascript` / 42,983 bytes、`material.js` 为 200 / `text/javascript` / 20,896 bytes，`zh_CN.js` 为 200 / `text/javascript` / 2,564 bytes，`content-theme/light.css` 为 200 / `text/css` / 3,085 bytes，emoji `huaji.gif` 为 200 / `image/gif` / 13,662 bytes；浏览器 `<script src>` 请求缺失资源时应返回 404，此前用 `Invoke-WebRequest`（`Accept: */*`）探测得到 200 HTML，是探测方式造成的假象。首页已移除 Lute preload 并包含空 favicon data URL，未做外网请求验证。
- `pnpm --filter @jiyu/web build`：通过（Vite 8.2.2，1738 modules transformed）；最新产物 CSS 465.88 kB（gzip 64.13 kB）、异步编辑器 chunk 291.13 kB（gzip 70.73 kB）、首屏主入口 1,275.55 kB（gzip 422.34 kB）。本轮挂载隔离、正文 `.field`、HTML5 骨架、自动高度配置与失败诊断使首屏入口相较上一条记录再增加约 0.37 kB（gzip 增加约 0.17 kB）；本地 Vditor 运行时资源不进入 JS bundle，按动态 import 进入异步编辑器 chunk；仅有既有 chunk 体积提示。
- 旧文章往返检查：通过。执行 Vditor 4.0.0 内置 Lute 的 `Md2VditorDOM` 与 `VditorDOM2Md`，差异仅为末尾单个换行，详见第三节；该链路对应 Vditor WYSIWYG 的 `getValue()` Markdown 取值路径。
- 依赖核对：前端直接新增仅 `vditor`；`md-editor-v3` 及其样式导入已从应用代码/依赖中移除；`markdown-it`、`dompurify` 保留，后端与 API 客户端未改。

### 手动步骤（部分评审实测，剩余项待评审）

1. 清缓存（Ctrl+F5）后登录进入 `/forum` →“写文章”，先确认显示“编辑器加载中…”，随后出现 WYSIWYG 编辑器；正文不出现 `**`/`***`，选中文字后点粗体/斜体直接作用于选区。
2. 进入写文章页后确认 `scrollY` 不因挂载自动跳到正文；输入长正文，确认编辑器随内容增长、页面整体滚动且工具栏 `pin` 生效；打开工具栏下拉、切换全屏并退出，确认没有裁剪或滚动锁死。
3. 用工具栏创建标题、列表、代码块、表格和链接；点自定义图片 URL 按钮，确认不弹系统文件选择框而直接弹出统一 `ElMessageBox`，输入合法/非法 URL 与取消分别符合校验和不插入要求。
4. 打开一篇已有旧 Markdown 文章，确认内容回填；不改内容直接保存，检查请求体 `content` 仍为 Markdown，并与第三节记录的仅末尾换行差异一致；详情渲染正常，点赞/收藏计数不变。
5. 在窄屏（小于 1024px）打开新建/编辑页，确认默认仍为单栏可编辑、不出现横向滚动；检查未登录引导和本人编辑权限行为未被改动。
6. DevTools Network 过滤 `vditor`，确认请求全部为本地 `/vditor/dist/...` 且状态 200；Dev 模式不要直接断开外网，应使用 Request blocking 屏蔽需要验证的外部资源或指定 Lute URL；若验证整站断网，仅在构建后的生产静态产物下执行，确认编辑器仍出现并可输入。
7. 清缓存后，在 Dev 模式用 DevTools 的 Request blocking 添加 `/vditor/dist/js/lute/lute.min.js`（不要直接断开网络，以免 Vite 应用本身无法加载）观察失败降级；若需验证整站断网，只在已构建并由静态服务器提供的生产产物下执行。确认错误态提供“刷新重试”和“改用纯文本编辑”，点击降级入口后 textarea 可输入、仍可正常提交 Markdown，并记录实际耗时与 `typeof window.Lute` 诊断。

**评审实测（2026-09-11）**：① 冷缓存（全新浏览器配置、无 preload）下编辑器在 2 轮轮询内就绪，加载态出现后正常清除，`roots=1`、根节点 `display:flex/flex-direction:column`、工具栏 `y900 h36`、正文 `y936 w816 h522`、`window.Lute=object`、正文 `pointer-events:auto`，无错误态；② 临时移除 `lute.min.js` 制造真实失败：约 5.2s 触发错误态“解析引擎加载失败”，“改用纯文本编辑”后 textarea 可输入，输入 10 字后字数提示更新为 `10/20000`（兜底与提交共用同一 `content`）；③ 诊断输出已能记录失败 URL。慢网络下的冷启动耗时仍未测，故 5 秒超时保持不动。

## 五、偏差与已知留白

- 评审已补录冷缓存与真实失败降级数据；仍未覆盖 `scrollY`、旧文章真实保存、工具栏 pin、全屏退出、图片对话框和窄屏布局等完整手测。慢网络下的冷启动耗时仍未测，5 秒超时保持不变，不据猜测改成 8 秒。
- 当前执行环境无法复现评审所用的浏览器慢速场景；自动化侧已完成静态资源 200 + 正确 MIME + 字节数核验、资源复制、首页骨架构建、typecheck/build，以及运行时轮询/降级分支的静态构建验证。注意 Request blocking 可能没有 Resource Timing 记录，必须结合 `console.error(cause)`、cause 详情和页面错误态判断。
- Vditor 会把部分 Markdown 表示做轻量规范化；本轮已用代表性旧文章实测，当前样本只有末尾换行差异，没有列表、代码块、图片或正文的大范围重排。
- **点击文章收藏偶发 500（已闭环，非代码结论）**：现象在后端进程重启后不再复现；期间 `app/backend/src` 零改动，运行实例接口面与代码一致，DB schema 与 INSERT/DELETE 事务内试跑均正常，当前代码逐条接口实测全部 200。判定为进程内瞬时故障（最可能为连接池空闲连接失效），**未取得堆栈，故不做代码层根因结论**。若再次复现，必须先抓 `未预期的接口异常` 堆栈再定因。
- 本轮无后端和数据库变更，不重复运行 Maven 验收；后端/API 契约沿用上一轮已验证结果。
- 当前工作区中的其它社区、规则与设计文件变更属于此前工作或用户既有改动，本 Review 不把它们冒充为本轮变更。

本记录只陈述实现、验证和留白事实，不写评审通过结论；完成后停下等待评审。
