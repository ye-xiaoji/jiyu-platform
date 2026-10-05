# 正式前端迁移批次 F v1 Review

## 一、结论

**通过。** 用户个人中心与互动数据完成正式视觉迁移，资料、账号安全、内容/收藏/评论/购买意愿/AI 会话、分页和强制改密边界保持不回退。

## 二、完整文件清单与推荐阅读顺序

1. `app/frontend/apps/web/src/views/me/MeView.vue`：检查资料、统计、六个 Tab、分页、媒体 fallback、账号安全弹窗和强制改密 gate。
2. `docs/plan/正式前端迁移批次F-v1.md`：执行、返修、集成测试和浏览器证据。
3. `docs/README.md`：文档入口。

关联只读契约：
- `app/frontend/apps/web/src/stores/auth.ts`
- `app/frontend/apps/web/src/stores/ai.ts`
- `app/frontend/packages/shared/src/index.ts`
- `app/frontend/packages/api-client/src/index.ts`

## 三、行为差异与兼容影响

- 个人中心头部、资料卡、统计卡、内容面板和安全面板统一为现有 v2-3 视觉方向。
- 六个 Tab 保留：动态、文章、收藏、购买意愿、评论、AI 会话。
- 资料、统计请求失败新增可见错误态与重试，不再只依赖 toast。
- 头像和收藏封面统一使用 `safeMediaUrl`，外部 URL 不进入图片 DOM。
- 头像保存会归一化为站内媒体路径；外部 URL、data 和 blob 均被阻断。
- `mustChangePassword=true` 时停止加载个人数据并强制改密，普通用户行为不变。
- 未修改 API client、shared 类型、auth/AI store、router guard、后端、依赖或其他业务页面。

## 四、独立验证

- 提交：`6645ec5 feat(web): 迁移个人中心与互动数据视觉`
- `pnpm --filter @jiyu/web typecheck/build`：通过。
- `pnpm --filter @jiyu/admin typecheck/build`：通过。
- `AccountIntegrationTest`、`InteractionIntegrationTest`、`PurchaseIntentIntegrationTest`、`MediaIntegrationTest`：通过。
- 隔离鉴权验证覆盖未登录跳转、资料/统计、头像 fallback、六个 Tab、分页和空态。
- 我的动态分页、收藏子筛选、购买意愿撤回、密码/邮箱弹窗和验证码冷却均有验证结果。
- 外部头像 URL 被阻止保存，`updateMyProfile` 调用数为 0；站内媒体路径可正常保存。
- 强制改密时资料/内容停止加载，改密流程自动打开。
- 1440、1024、390px 无横向溢出，无外部图片/CDN 请求。

## 五、偏差与留白

- 未使用真实 USER 会话完成资料修改、头像上传、密码修改、邮箱修改和购买意愿撤回的成功落库。
- 隔离鉴权数据仅用于页面与状态分支验证，不视为真实账号写入。
- 部分分页错误与空态未逐一制造独立证据。
- 未执行移动真机、Safari、Firefox、触控和辅助技术测试。
