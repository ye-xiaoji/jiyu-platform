# 前端商城列表与详情页 v1：代码 Review 跟进指南

> 目的：帮助评审者按固定顺序检查用户端商城列表、商品详情、共享契约与请求状态同步。

## 一、推荐阅读顺序

### 1. 先看任务书，锁定边界

文件：`docs/modules/product/前端商城列表与详情页-v1.md`

重点确认：本轮只新增用户端公开商城列表与详情页；不改后端、登录、管理端和原型；金额仅在展示层由分转元；库存只展示状态文案，不展示原始数字。

### 2. 看共享契约与 API 封装

文件：

- `app/frontend/packages/shared/src/index.ts`
- `app/frontend/packages/api-client/src/index.ts`

核对商品列表、详情、SKU、分页和库存枚举与后端契约逐字段对应；列表 query 只发送已定义且非空字段；金额字段保持 number，展示统一使用 `formatPriceCents`。

### 3. 看路由与导航

文件：

- `app/frontend/apps/web/src/router/index.ts`
- `app/frontend/apps/web/src/components/SiteHeader.vue`

确认 `/mall` 与 `/products/:id` 为公开路由，不触发登录守卫；首页和商城导航使用路由链接。

### 4. 看商城列表数据流

文件：

- `app/frontend/apps/web/src/views/mall/MallListView.vue`
- `app/frontend/apps/web/src/components/ProductCard.vue`

重点检查：筛选、搜索防抖、排序、库存、价格区间和分页都通过 URL query 表达，筛选/翻页处理器只调用 `syncUrl()`；`route.query` 的 watch 是唯一自动加载入口，避免重复请求与乱序覆盖。商品卡片不得输出原始库存数字，价格统一按元展示。

### 5. 看商品详情交互

文件：

- `app/frontend/apps/web/src/views/product/ProductDetailView.vue`

确认首个可用 SKU 默认选中；SKU 切换同步价格、库存文案和数量上限；无货 SKU 禁用数量与占位动作；详情错误按后端响应展示；图片、参数和描述为空时有安全占位。

## 二、本轮复审修复

| 问题 | 修复位置 | 处理结果 |
|---|---|---|
| 筛选/翻页可能触发重复商品请求 | `MallListView.vue` | 删除 `.then(loadProducts)`；处理器只同步 URL，由 query watch 统一加载 |
| URL 同步可能造成自循环 | `MallListView.vue` | watch 只恢复筛选并加载，不反向调用 `syncUrl()` |
| 商品分页初始值被推断为 `never[]` | `MallListView.vue` | 使用 `PageResult<ProductListView>` 明确响应类型 |
| 根目录误生成临时文档 | 仓库根目录 | 删除未跟踪的 `PRODUCT.md` |

## 三、验证结果

- `vue-tsc --noEmit`（用户端工作区）：通过。
- `git diff --check`：通过；仅有既有换行符提示，无空白错误。
- 已确认 `MallListView.vue` 不再存在 `.then(loadProducts)`。
- 未修改后端、管理端、登录逻辑或原型文件。
- 本轮未提交口令、JWT secret 或访问 token。

## 四、Review 结论模板

```text
阻塞问题：无 / <问题及文件、行号>
非阻塞问题：<可选>
单一数据流：通过 / 不通过
类型检查：通过 / 不通过
结论：通过 / 返修后复审
```
