# MVC 重构二期阶段 B6 审核记录 v1（认证与后台用户边界）

> 日期：2026-11-11。基线 HEAD `5152e8a`；最终提交 `b1f272e`。

## 1. 独立验证

- 审核方 `clean verify`：**162 tests、0 failures、0 errors、0 skipped**（13:40:38–13:41:15）。
- 删除已无语句的 `resources/mapper/user/UserMapper.xml` 后再次全量验证，结果一致。
- `git diff --check` 通过；代码提交 `b1f272e`，未推送。

## 2. 核验项

| 项 | 结果 |
| --- | --- |
| AuthService | 密码重置改经 `UserAccountService.resetPassword`（内部编码）；换邮箱改经 `changeEmail`（内部归一化）；不再 import `UserMapper`；登录防枚举的 `PasswordEncoder` 仍保留 |
| AdminUserService | 分页改用 `AdminUserQueryMapper`（SQL/排序/投影原样迁移）；读取与状态迁移改用 `UserAccountService`；ADMIN/自身/状态机校验不变 |
| UserMapper | 删除 `selectAdminPage` 与 `AdminUserPageRow` 反向 import；空 XML 删除 |
| 架构测试 | auth/admin service 禁止引用 `user.mapper`，含正反例 |
| 测试 | 新增写入集成断言；原 160 条全部保留，总计 162 |

## 3. 结论

**B6 通过。** 认证与后台用户不再直接依赖用户模块 Mapper；行为、错误码、事务与权限校验保持。

## 4. 剩余刻意保留

- `MeService` 个人中心聚合读模型直接读取动态/文章/评论/商品/用户表。
- `ProductQueryService` 依赖 `InteractionService` 获取收藏态（Bean 层无循环）。
- `UserDO`/`UserMapper` 仍引用 `community.enums.ArticleCategory`（`tech_direction` 存储与 API 共用该枚举）。

三处继续拆分的收益低于风险，代码重构到此收口；后续如要做，应单独评估读模型与枚举归属。
