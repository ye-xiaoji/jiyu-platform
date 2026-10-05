# 正式前端迁移批次 C2 v1 Review

## 一、结论

**通过。** 商城列表与商品详情已完成正式视觉迁移，真实筛选、分页、SKU、购物车、收藏、购买意愿和 AI 咨询边界保持不变；媒体 URL helper 已收敛为单一实现。

## 二、完整文件清单与推荐阅读顺序

1. `app/frontend/apps/web/src/components/ProductCard.vue`：检查商品卡真实字段、收藏、详情链接、媒体 fallback。
2. `app/frontend/apps/web/src/views/mall/MallListView.vue`：检查分类、关键词、排序、库存、价格、URL 同步、分页和状态。
3. `app/frontend/apps/web/src/views/product/ProductDetailView.vue`：检查图库、SKU、数量、购买动作、购买意愿、AI、详情 Tab 与错误状态。
4. `app/frontend/apps/web/src/utils/media.ts`：检查唯一媒体白名单实现。
5. `app/frontend/apps/web/src/components/home/HomeProductCard.vue`、`HomePostCard.vue`、`HomeArticleCard.vue`：检查统一 helper 引用。
6. `docs/plan/正式前端迁移批次C2-v1.md`：执行、返修和验证记录。
7. `docs/README.md`：文档入口。

## 三、行为差异与兼容影响

- 商城列表使用真实 CategoryView 和 ProductListView，不复制原型静态商品、二级分类或假库存。
- 保留全部正式筛选参数、URL query、请求序列保护、分页与错误状态。
- 商品详情继续使用正式详情、SKU、收藏、购物车、购买意向和 AI API。
- 未登录的收藏、加购、购买、意向和 AI 咨询继续携带 redirect 跳登录。
- 视频只在真实 videoUrl 存在时渲染；外部媒体 URL 被拒绝并使用 CSS fallback。
- `homeMedia.ts` 已删除，`utils/media.ts` 是正式 web 中唯一 safeMediaUrl 定义。
- 未修改 API client、shared 类型、store、后端、依赖或其他业务页面。

## 四、独立验证

- 提交：`e1c7a01 feat(web): 迁移商城列表与商品详情视觉`
- `pnpm --filter @jiyu/web typecheck/build`：通过。
- `pnpm --filter @jiyu/admin typecheck/build`：通过。
- `ProductIntegrationTest`、`AdminProductIntegrationTest`：通过。
- 商城分类、关键词、排序、库存、价格和组合过滤均与正式 API 映射一致。
- 商品列表与商品详情在 1440、1024、390px 下无横向滚动。
- SKU 切换、库存禁用、数量、详情 Tab、收藏、加购、立即购买、购买意愿和 AI 咨询路径通过或按未登录 redirect 验证。
- 商品不存在和加载错误有明确状态与重试。
- 外部图片/CDN 请求为 0，媒体安全 helper 只保留一份。

## 五、偏差与留白

- 当前正式种子商品媒体多为外部 URL，页面通过安全 helper 使用 CSS fallback；未用外部 CDN 绕过规则。
- 当前种子没有真实视频和同源商品图库，视频播放与缩略图正向切换未验证。
- 分页第 2 页通过浏览器隔离响应验证，不代表真实种子存在第二页。
- 未执行已登录成功的加购、购买、意向提交、收藏和 AI 会话创建，因为未创建用户会话或伪造 token。
