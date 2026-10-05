# 正式前端迁移批次 A v1

## 范围

本轮迁移 v2-3 中可正式复用的非 AI 设计语义和用户端全局页脚/纵向壳层；不迁移业务页面，不修改正式路由、认证、购物车、API client、store 或 AI 浮层行为。

## 完整文件清单

| 文件 | 变更 |
|---|---|
| `app/frontend/packages/theme/tokens.css` | 增量补充布局、Header、Section、阴影、动效和圆角语义 token |
| `app/frontend/apps/web/src/components/SiteFooter.vue` | 新增正式用户端四栏页脚 |
| `app/frontend/apps/web/src/App.vue` | 增加纵向 `app-shell`、内容区与全局 Footer |
| `app/frontend/apps/web/src/components/SiteHeader.vue` | 使用 Header/版心/圆角/焦点 token，行为不变 |
| `app/frontend/README.md` | 修正过期的“预留工程”说明 |
| `docs/plan/正式前端迁移批次A-v1.md` | 本批次交付文档 |
| `docs/README.md` | plan 分区入口 |

未修改 `app/frontend/apps/web/src/views`、store、API client、router、`app/frontend/apps/admin` 业务页面、`app/backend`、`prototypes/v2-3`、依赖或锁文件。

## 推荐阅读顺序

1. `app/frontend/packages/theme/tokens.css`：先核对新增 token 是否保持旧 token 不变。
2. `app/frontend/apps/web/src/components/SiteFooter.vue`：核对四栏结构、AI 入口和禁用占位项。
3. `app/frontend/apps/web/src/App.vue`：核对纵向壳层、路由内容、Footer 和 AI 浮层顺序。
4. `app/frontend/apps/web/src/components/SiteHeader.vue`：核对只做 token 对齐，导航与 actions 行为未变。
5. `app/frontend/README.md`：核对正式工程现状和启动命令。
6. `docs/plan/正式前端迁移批次A-v1.md`：核对验证结果、限制和影响范围。

## Token 映射说明

新增 token 均使用正式 `--jiyu-*` 前缀，原 token 与 Element Plus 映射未删除、未重命名：

| 新增 token | 值 | 用途 |
|---|---|---|
| `--jiyu-layout-page-max` | `1200px` | 用户端常规模块版心 |
| `--jiyu-layout-wide-max` | `1440px` | 全宽 Footer/大屏参考宽度 |
| `--jiyu-header-height` | `76px` | Header 常规高度 |
| `--jiyu-header-height-compact` | `56px` | Header 紧凑高度 |
| `--jiyu-header-scroll-threshold` | `24px` | 滚动收紧阈值 |
| `--jiyu-section-spacing` | `80px` | 页面 section 间距参考 |
| `--jiyu-shadow-hover` | `0 12px 28px rgb(23 50 77 / 13%)` | hover/悬浮层阴影 |
| `--jiyu-motion-duration-fast` | `150ms` | 快速交互 |
| `--jiyu-motion-duration-ease` | `200ms` | 常规过渡 |
| `--jiyu-motion-duration-reveal` | `450ms` | 进入视口动画 |
| `--jiyu-motion-ease-out` | `cubic-bezier(0.22, 0.61, 0.36, 1)` | 统一缓动 |
| `--jiyu-reveal-distance` | `14px` | 动效位移 |
| `--jiyu-radius-card` | `var(--jiyu-radius-md)` | 卡片圆角别名 |
| `--jiyu-radius-composer` | `18px` | 输入/编辑器容器圆角 |
| `--jiyu-radius-control` | `var(--jiyu-radius-sm)` | 控件、品牌标记和焦点圆角 |

AI 色继续使用既有 `--jiyu-color-ai`，本批次未修改紫色值，也未裁决最终 AI 颜色。新增 token 目前只被批次 A 的 Footer 和 Header 使用；未批量替换既有页面样式。

## Footer 与 App Shell 行为

- `App.vue` 新增 `.app-shell`，使用纵向 flex 和 `min-height: 100vh`。
- `.app-shell__content` 使用 `flex: 1 0 auto`，承载现有 RouterView。
- 现有路由内容、路由守卫、各页面自己的 SiteHeader、AI 浮层顺序均未改变。
- `SiteFooter.vue` 包含品牌区、站点入口、关于占位、法务占位、备案占位和版权行。
- Footer 使用正式 `--jiyu-*` token、`RouterLink` 和正式 AI store；不新增 `/ai` 路由。
- 未登录时 Footer 的 AI 入口保持禁用；登录后打开现有 AI 浮层。
- Footer 位于页面内容之后，长页面不遮挡表格、表单和操作按钮；短页面通过文档流贴底。

## 自动化验证

在 `app/frontend` 执行：

| 命令 | 结果 |
|---|---|
| `pnpm --filter @jiyu/web typecheck` | 通过 |
| `pnpm --filter @jiyu/web build` | 通过 |
| `pnpm --filter @jiyu/admin typecheck` | 通过 |
| `pnpm --filter @jiyu/admin build` | 通过 |

构建产物未进入 Git。共享 theme token 为增量变更，管理端没有业务源码改动。

## 浏览器检查结果

使用本机 Chrome Headless 检查正式用户端 dev 服务；后端未启动，因此 `/mall` 的真实数据请求可能失败，但不影响本次壳层/Footer 检查，也未伪造接口数据。

| 页面 | 视口 | Footer | Header 数量 | 购物车入口 | 横向溢出 |
|---|---:|---|---:|---|---:|
| `/login` | 1400 | 存在，位于 main 后 | 1 | 存在 | 0 |
| `/login` | 1024 | 存在，位于 main 后 | 1 | 存在 | 0 |
| `/login` | 390 | 存在，位于 main 后 | 1 | 存在 | 0 |
| `/mall` | 1400 | 存在，位于长内容后 | 1 | 存在 | 0 |
| `/mall` | 1024 | 存在，位于长内容后 | 1 | 存在 | 0 |
| `/mall` | 390 | 存在，位于长内容后 | 1 | 存在 | 0 |

补充测量：

- `/login` 的 Footer 文档顶部等于视口底部，随后进入文档滚动；不覆盖 main。
- `/mall` Footer 位于 main 之后，长内容不会穿过 Footer。
- 所有检查组合 `documentElement.scrollWidth === clientWidth`。
- 每个检查页面仅有一个 `header.site-header`，未重复渲染 Header。
- `SiteHeader` 的 actions slot 内容仍存在；`/login` 保留搜索、购物车和登录入口，`/mall` 保留购物车入口。

## 与任务书的差异

- 无范围扩大：没有迁移业务页面、没有新增依赖、没有创建新组件以外的基础件。
- Footer 的 AI 入口使用现有 `useAiStore` 打开浮层，而不是新增 `/ai` 路由。
- 新增 token 未批量替换页面旧样式，以避免现有页面可见回归。

## 是否影响管理端

- `app/frontend/apps/admin` 业务源码未修改。
- `packages/theme/tokens.css` 只增加变量，不删除、不重命名旧变量。
- 管理端 `typecheck` 与 `build` 均通过。
- 本批次未运行管理端浏览器视觉回归，不能据此宣称管理端视觉完全无变化；目前只能确认编译和依赖契约未回归。

## 未执行项

- 未启动正式后端，因此未验证真实商品数据加载、登录提交、购物车角标数据或 AI 浮层真实接口。
- 未测试登录成功跳转、AI 浮层打开后的流式消息和真实页面权限。
- 未执行管理端浏览器回归。
- 未验证真实移动设备、Safari 或 Firefox。
- 未将 v2-3 的 OKLCH token 原样复制到正式运行时。
