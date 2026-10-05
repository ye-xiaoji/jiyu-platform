# 正式前端迁移批次 E v1 Review

## 一、结论

**通过。** 动态、动态发布/编辑、动态详情与评论、论坛、文章发布/编辑和文章详情完成正式视觉迁移，正式 API、Markdown 消毒、媒体上传、评论互动、求助状态和权限边界保持不回退。

## 二、完整文件清单与推荐阅读顺序

1. `app/frontend/apps/web/src/utils/markdown.ts`：检查 HTML 禁用、DOMPurify 和同源 Markdown 图片过滤。
2. `app/frontend/apps/web/src/components/CommunityComments.vue`：检查评论分页、加载更多错误、重试、发布和删除权限。
3. `app/frontend/apps/web/src/views/community/CommunityHomeView.vue`：检查动态卡片矩阵、真实评论数、排序、求助状态和权限动作。
4. `app/frontend/apps/web/src/views/community/CommunityPublishView.vue`：检查发布/编辑、媒体上传、预览、权限和保存。
5. `app/frontend/apps/web/src/views/community/PostDetailView.vue`：检查详情、媒体 fallback、求助状态、互动和评论。
6. `app/frontend/apps/web/src/views/forum/ForumView.vue`：检查分类、本页搜索说明、分页和封面 fallback。
7. `app/frontend/apps/web/src/views/forum/ArticlePublishView.vue`：检查 Vditor、封面上传、发布/编辑状态。
8. `app/frontend/apps/web/src/views/forum/ArticleDetailView.vue`：检查来源栏、安全 Markdown、互动和评论。
9. `docs/plan/正式前端迁移批次E-v1.md`：执行、返修和验证证据。
10. `docs/README.md`：文档入口。

## 三、行为差异与兼容影响

- 动态列表使用正式分页、排序、作者、互动、求助状态和媒体字段，不复制原型静态数据。
- 评论组件改为服务端分页并补充加载更多错误和重试。
- 论坛增加当前页搜索说明和分页；分类仍由正式 API 参数控制。
- 文章详情继续通过 `renderMarkdown` 输出，外部 Markdown 图片被拒绝。
- 动态、文章发布/编辑继续使用正式上传和保存 API，不生成伪媒体 ID。
- 未修改 API client、shared 类型、auth/AI store、router guard、后端、依赖或其他业务页面。

## 四、独立验证

- 提交：`a4e5c2a feat(web): 迁移社区论坛文章与媒体视觉`
- `pnpm --filter @jiyu/web typecheck/build`：通过。
- `pnpm --filter @jiyu/admin typecheck/build`：通过。
- `CommunityIntegrationTest`、`InteractionIntegrationTest`、`MediaIntegrationTest`：通过。
- `/community` 动态矩阵、排序、真实评论数、求助状态和详情入口通过。
- `/posts/7` 九图矩阵、互动和评论区通过。
- `/forum` 分类、本页搜索说明、分页和详情入口通过。
- `/articles/6` Markdown 正文、来源栏、互动和评论区通过。
- 隔离验证确认外部 Markdown 图片不进入 DOM，script 不形成可执行节点。
- 评论加载更多失败会保留已有评论、显示错误和“重试加载”，重试后可恢复。
- 1440、1024、390px 无横向溢出、破图或外部请求。

## 五、偏差与留白

- 未使用真实 USER 会话完成发布、编辑、上传成功、评论发布和删除；未创建临时账号或伪造 token。
- 论坛搜索仅作用于当前页，UI 已明确说明；跨页服务端搜索需另立 API 契约任务。
- 评论加载更多已覆盖失败 UI，但现有真实数据不足以触发多页加载更多。
- 动态列表评论总数使用逐条评论接口补取，大数据量性能未压测。
- 未执行移动真机、Safari、Firefox、触控和辅助技术测试。
