# 正式前端迁移批次 F v1

## 范围与结论边界

本轮迁移正式用户个人中心视觉，覆盖资料摘要、编辑资料、账号安全、内容与互动 Tab、购买意愿和 AI 会话入口。

本轮未修改 API client 函数签名、shared 类型、auth/AI store 业务语义、router guard、`app/backend`、社区、论坛、商城、订单、AI 页面或管理端。浏览器中的完整个人中心数据使用 CDP 隔离鉴权响应验证，不视为真实账号写入或安全操作成功。

## 完整文件清单

| 文件 | 变更 |
|---|---|
| `app/frontend/apps/web/src/views/me/MeView.vue` | 迁移个人工作台视觉；增加头像/收藏媒体过滤、资料/统计错误态和强制改密安全 gate |
| `docs/plan/正式前端迁移批次F-v1.md` | 本批次交付文档 |
| `docs/README.md` | plan 分区入口 |

未新增个人中心组件、依赖、外部字体或 CDN。

## 推荐阅读顺序

1. `app/frontend/apps/web/src/views/me/MeView.vue`：核对资料、统计、Tab、分页、安全弹窗和购买意愿撤回。
2. `app/frontend/apps/web/src/stores/auth.ts`：确认未修改会话、refresh、logout 和 mustChangePassword 状态语义。
3. `app/frontend/packages/api-client/src/index.ts`：确认个人资料、内容、评论、收藏、购买意愿和账号安全 API 签名未变。
4. `docs/plan/正式前端迁移批次F-v1.md`：核对验证证据和未执行项。

## API 映射

| 功能 | 正式 API | UI 行为 |
|---|---|---|
| 个人资料 | `getMyProfile` | 头像、昵称、用户名、简介、技术方向、邮箱、加入时间 |
| 资料编辑 | `updateMyProfile` | Element Plus 表单；昵称/简介/技术方向校验 |
| 上传头像 | `uploadMedia` | 只使用后端返回 URL；头像预览经过媒体白名单 |
| 修改密码 | `changePassword` | 原密码、新密码、确认密码；8–64 位且含字母和数字 |
| 发送新邮箱验证码 | `sendChangeEmailCode` | 新邮箱、当前密码、冷却倒计时 |
| 修改邮箱 | `changeMyEmail` | 6 位验证码；成功后清会话回登录 |
| 个人统计 | `getMyStats` | 动态、文章、收藏、收到的赞 |
| 我的动态 | `getMyPosts(page, 12)` | 正式分页、详情/互动、编辑权限由详情页处理 |
| 我的文章 | `getMyArticles(page, 12)` | 正式分页、详情/互动、编辑权限由详情页处理 |
| 我的收藏 | `getMyFavorites(targetType, page, 12)` | 商品/动态/文章分类、详情路由和取消收藏 |
| 我的评论 | `getMyComments(page, 12)` | 目标类型、目标存在性、隐藏状态和目标详情链接 |
| 购买意愿 | `getMyPurchaseIntents(page, 12)` | 状态/类型、待处理撤回 |
| 撤回购买意愿 | `cancelPurchaseIntent` | 只在 PENDING 状态显示，成功后更新服务端返回状态 |
| AI 会话 | `MyAiSessions` + AI store | 复用正式会话列表和删除语义 |

## Tab 与分页边界

现有六个 Tab 全部保留：

1. 我的动态
2. 我的文章
3. 我的收藏
4. 我的购买意愿
5. 我的评论
6. 我的 AI 会话

动态、文章、收藏、购买意愿和评论均使用正式分页字段 `page`、`size`、`total`。收藏还保留商品/动态/文章三个服务端 `targetType` 请求。AI 会话沿用现有 store 与组件，不迁移原型静态会话。

## 资料与账号安全边界

- 资料编辑保留昵称、头像 URL、简介、技术方向字段；头像 URL 继续检查长度和媒体形态。
- 头像显示和资料预览使用 `utils/media.ts` 白名单；外部地址显示 CSS fallback。
- 邮箱修改保留验证码发送、冷却倒计时、6 位验证码和登录态失效处理。
- 密码修改保留原密码、新密码、确认密码和强度规则；修改成功后清除会话并回登录。
- `mustChangePassword=true` 时页面隐藏资料/内容工作区，停止加载其他数据，自动打开正式改密弹窗；普通用户流程不变。
- 未生成假 token、未绕过 auth store、未修改 refresh/logout 逻辑。
- 内容媒体和收藏封面经 `safeMediaUrl` 过滤，失败显示 CSS fallback。

## 行为差异与兼容影响

- 个人中心头部改为工作台式账号摘要，资料卡、统计卡、内容工作区层级更清晰。
- 资料/统计请求失败新增可见错误态和重试入口，不再只依赖 toast。
- 头像和收藏媒体不再直接请求外部 URL。
- 购买意愿撤回只在 `PENDING` 状态展示，继续使用服务端返回状态更新。
- Tab、分页、详情路由、编辑/删除权限和安全弹窗逻辑保持不变。
- 未新增依赖、图标库、字体、CDN 或第二套 token。

## 自动化验证

在 `app/frontend` 执行：

| 命令 | 结果 |
|---|---|
| `pnpm --filter @jiyu/web typecheck` | 通过 |
| `pnpm --filter @jiyu/web build` | 通过 |
| `pnpm --filter @jiyu/admin typecheck` | 通过 |
| `pnpm --filter @jiyu/admin build` | 通过 |

在 `app/backend` 执行：

```text
mvn -q "-Dtest=AccountIntegrationTest,InteractionIntegrationTest,PurchaseIntentIntegrationTest,MediaIntegrationTest" test
```

结果：通过，退出码 0。Flyway 22 个迁移校验通过；日志中的 PostgreSQL 版本提示、Mockito/JDK agent 提示不影响结果。

## 浏览器验证结果

环境：Chrome Headless `154.0.8037.97`，Vite `5173`，后端 `8084`。

隔离鉴权数据结果：

- 未登录访问 `/me` 跳转 `/login`。
- 头像外部 URL 未进入 DOM，显示 CSS fallback。
- 统计显示 25 动态、13 文章、8 收藏、36 收到的赞。
- 六个 Tab 全部存在：
  - 我的动态
  - 我的文章
  - 我的收藏
  - 我的购买意愿
  - 我的评论
  - 我的 AI 会话
- 我的动态第 1 页 12 条、第 2 页 12 条，分页状态正常。
- 我的文章、我的收藏、我的评论、购买意愿、AI 会话空态均正常。
- 收藏包含商品/动态/文章子筛选，封面外部 URL 使用 fallback，无外部图片请求。
- 购买意愿 `PENDING` 显示撤回；撤回后状态显示“已撤回”。
- 资料弹窗保留昵称、技术方向、头像和简介字段。
- 密码弹窗包含 3 个密码字段，弱密码提示“新密码需为 8–64 位且包含字母和数字”。
- 邮箱弹窗包含新邮箱、当前密码、验证码和发送按钮；验证码发送后按钮显示 `60s 后重发`。
- 强制改密：资料/内容工作区隐藏，安全 gate 可见，改密弹窗自动打开，资料 API 调用数为 0。
- `1440`、`1024`、`390px`：横向溢出为 0。

## 未执行项与限制

- 未使用真实 USER 会话完成资料修改、头像上传、密码修改、邮箱修改、收藏取消和购买意愿撤回成功落库。
- 隔离鉴权页面数据不代表真实账号内容；没有伪造 token 或绕过 auth store。
- 未执行真实头像文件上传成功和媒体删除成功。
- 未执行真实邮箱验证码发送成功后的完整邮箱变更闭环。
- 未执行移动真机、Safari、Firefox、触控和辅助技术测试。
- 资料/统计错误态已通过隔离失败响应验证；分页错误和部分空态未逐一制造。

## 未修改 API/store/后端确认

- `app/frontend/packages/api-client/src/index.ts` 未修改。
- `app/frontend/packages/shared/src/index.ts` 未修改。
- `app/frontend/apps/web/src/stores/auth.ts`、AI store 未修改。
- router guard 未修改。
- `app/backend` 业务代码未修改。
- 未新增依赖或锁文件。

## 返修记录

### 头像媒体 URL 校验

旧 `saveProfile` 使用正则直接允许任意 `http(s)` 地址，并在大多数情况下只识别 `/api/media/{id}`，存在外部图片被提交、站内 `/media/...` 被拒绝和 URL 语义不统一的问题。

本轮统一改为 `normalizeAvatarUrl`：

1. 空值返回空字符串，允许清空头像。
2. `data:`、`blob:` 直接拒绝。
3. 非空值必须通过 `safeMediaUrl`。
4. 解析后必须与当前前端同源。
5. 只允许路径以 `/media/` 或 `/api/media/` 开头。
6. 保存时写入规范化站内路径，不把等价绝对 URL 或外部 URL 原样提交。
7. 校验失败提示“头像必须使用站内媒体地址”，并且不会调用 `updateMyProfile`。

头像预览继续使用 `safeMediaUrl`；失效 URL 显示“头像预览不可用” CSS fallback，不产生外部图片请求。

### 复验命令与结果

在 `app/frontend` 执行：

| 命令 | 结果 |
|---|---|
| `pnpm --filter @jiyu/web typecheck` | 通过 |
| `pnpm --filter @jiyu/web build` | 通过 |

隔离鉴权浏览器结果：

| 场景 | 实测 |
|---|---|
| `https://example.com/a.png` | 预览显示 fallback；保存被阻止；`updateMyProfile` 调用数 0 |
| `/api/media/1` | 允许保存；调用数 1；提交值为 `/api/media/1` |
| 上传返回 `/api/media/42` | 预览显示 `/api/media/42`；保存调用数 2；提交值为 `/api/media/42` |
| 外部图片请求 | 0 |
| 1400 / 1024 / 390px | 横向溢出均为 0 |
