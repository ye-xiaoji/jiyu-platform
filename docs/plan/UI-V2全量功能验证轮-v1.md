# UI-V2 全量功能验证轮 v1

## 结论边界

本轮只验证 `prototypes/v2-3` 原型，不测试正式前后端 API，不启动 `app/frontend`、`app/backend`，不修改页面、组件、数据或依赖。以下内容只记录事实、覆盖范围和缺陷，不自行给出最终通过结论。

- 基线：`a72fa8a`，分支 `dev`
- 正式路由：32 条（用户端 20 条，管理端 12 条，不含 catch-all 重定向）
- 视口：1440、1024、390px
- 路由加载：32/32 在三个视口均成功加载
- 关键交互：29 项，21 项通过、8 项失败、0 项未执行
- 素材网络：外部请求 0，`/media/` 404 为 0
- 缺陷统计：P0 0、P1 0、P2 6、P3 3

## 验证环境与命令

| 项目 | 实测 |
|---|---|
| Node.js | `v24.15.0` |
| pnpm | `11.22.0` |
| Chrome | `154.0.8037.97` |
| dev 地址 | `http://127.0.0.1:5193` |
| 证据目录 | `.tmp/ui-v2-full-validation/` |

### 基础门禁

| 命令 | 结果 | 说明 |
|---|---|---|
| `pnpm typecheck` | 通过 | `vue-tsc --noEmit` |
| `pnpm build` | 通过 | 退出码 0；存在既有 Lightning CSS `:deep` 非阻断警告 |

## 路由总表

说明：`console error` 为三档累计；`破图` 使用三档最终复核结果；`404` 为三档累计；所有路由的文档级横向溢出均为 0。

| 路由 | 1440 | 1024 | 390 | console error | 破图 | 404 | 横向溢出 | 备注 |
|---|---:|---:|---:|---:|---:|---:|---:|---|
| `/` | ✅ | ✅ | ✅ | 1 | 0 | 1 | 0 | 390px 懒加载复核后 0 破图；favicon 404 |
| `/home-brand` | ✅ | ✅ | ✅ | 0 | 0 | 0 | 0 | 页面根节点使用专有类，不影响加载 |
| `/login` | ✅ | ✅ | ✅ | 0 | 0 | 0 | 0 | 正常 |
| `/password-reset` | ✅ | ✅ | ✅ | 0 | 0 | 0 | 0 | 正常 |
| `/mall` | ✅ | ✅ | ✅ | 0 | 0 | 0 | 0 | 正常 |
| `/products/1` | ✅ | ✅ | ✅ | 0 | 0 | 0 | 0 | 页面根节点使用专有类，不影响加载 |
| `/cart` | ✅ | ✅ | ✅ | 0 | 0 | 0 | 0 | 正常 |
| `/checkout` | ✅ | ✅ | ✅ | 0 | 0 | 0 | 0 | 正常 |
| `/orders` | ✅ | ✅ | ✅ | 0 | 0 | 0 | 0 | 正常 |
| `/orders/1` | ✅ | ✅ | ✅ | 0 | 0 | 0 | 0 | 正常 |
| `/me` | ✅ | ✅ | ✅ | 0 | 0 | 0 | 0 | 正常 |
| `/community` | ✅ | ✅ | ✅ | 0 | 0 | 0 | 0 | 正常 |
| `/community/publish` | ✅ | ✅ | ✅ | 0 | 0 | 0 | 0 | 正常 |
| `/posts/1` | ✅ | ✅ | ✅ | 0 | 0 | 0 | 0 | 正常 |
| `/posts/1/edit` | ✅ | ✅ | ✅ | 0 | 0 | 0 | 0 | 正常 |
| `/forum` | ✅ | ✅ | ✅ | 0 | 0 | 0 | 0 | 正常 |
| `/ai` | ✅ | ✅ | ✅ | 0 | 0 | 0 | 0 | 正常 |
| `/forum/publish` | ✅ | ✅ | ✅ | 0 | 0 | 0 | 0 | 正常 |
| `/articles/1` | ✅ | ✅ | ✅ | 0 | 0 | 0 | 0 | 正常 |
| `/articles/1/edit` | ✅ | ✅ | ✅ | 0 | 0 | 0 | 0 | 正常 |
| `/admin/login` | ✅ | ✅ | ✅ | 0 | 0 | 0 | 0 | 正常 |
| `/admin/change-password` | ✅ | ✅ | ✅ | 0 | 0 | 0 | 0 | 正常 |
| `/admin/` | ✅ | ✅ | ✅ | 0 | 0 | 0 | 0 | 正常 |
| `/admin/orders` | ✅ | ✅ | ✅ | 0 | 0 | 0 | 0 | 正常 |
| `/admin/orders/1` | ✅ | ✅ | ✅ | 0 | 0 | 0 | 0 | 正常 |
| `/admin/content` | ✅ | ✅ | ✅ | 0 | 0 | 0 | 0 | 正常 |
| `/admin/products` | ✅ | ✅ | ✅ | 0 | 0 | 0 | 0 | 正常 |
| `/admin/products/1` | ✅ | ✅ | ✅ | 0 | 0 | 0 | 0 | 正常 |
| `/admin/purchase-intents` | ✅ | ✅ | ✅ | 0 | 0 | 0 | 0 | 正常 |
| `/admin/users` | ✅ | ✅ | ✅ | 0 | 0 | 0 | 0 | 正常 |
| `/admin/ai` | ✅ | ✅ | ✅ | 0 | 0 | 0 | 0 | 正常 |
| `/admin/media` | ✅ | ✅ | ✅ | 0 | 0 | 0 | 0 | 正常 |

### 路由复核说明

- `/` 在 390px 扫描时曾记录 4 个“尚未 complete”的懒加载图片；独立复核等待后全部 `complete=true` 且 `naturalWidth>0`，最终破图数为 0。
- `/home-brand` 与 `/products/1` 使用专有页面根节点，不是通用 `.prototype-root`；正文、标题与媒体均已加载，不构成空页缺陷。
- 唯一 404 为首屏额外请求的 `/favicon.ico`，不计入 `/media/` 素材失败。

## 交互清单

| 编号 | 流程 | 操作 | 预期 | 实测 | 结论 |
|---:|---|---|---|---|---|
| 1 | 首页：hero、世界轮播、商城入口 | 等待 hero 轮播；点击下一张世界轮播；点击商城标题入口 | 轮播切换且商城入口到 /mall | heroBefore="首页横幅人物"；heroAfter="首页横幅机器人"；worldBefore="把想法变成可以运行的东西"；worldAfter="让热爱有地方发生" | 通过 |
| 2 | 登录页：登录/注册切换、倒计时、必填校验 | 点击立即注册；空表单点击注册账号 | 注册字段出现；验证码倒计时可用；必填校验阻止提交 | 未发现验证码发送/倒计时控件；必填字段未设置 required；空表单仍进入已提交状态，未做必填校验 | 失败 |
| 3 | 找回密码：邮箱步骤切换与验证码状态 | 输入邮箱和验证码；点击发送验证码；点击验证并继续 | 验证码状态更新并进入新密码步骤 | step1=true；sentText="验证码已发送"；step2=true | 通过 |
| 4 | 商城：一级/二级、排序、空态与重置 | 切换一级类目；切换二级类目；选择空类目；点击看看全部商品；切换价格排序 | 筛选/空态/重置/排序均生效 | initialCards=6；subfilter=true；componentCards=2；armCards=1 | 通过 |
| 5 | 商品详情：媒体、Tab、SKU、收藏、购物车、咨询 | 切换三个 Tab；选择可用 SKU；点击收藏；加入购物车；点击开始咨询 | 全部状态正常且缺货项禁用 | images=3；tabs=[{"tab":"商品详情","active":"商品详情","heading":"把重复的机械动作交给可靠的伙伴。"},{"tab":"规格参数","active":"规格...；disabled=["700 mm缺货","10 kg缺货"]；skuSummary="已选规格：300 mm · 3 kg · EtherCAT" | 通过 |
| 6 | 购物车：全选、单品、数量、删除、小计、结算 | 切换全选；切换单品；增加数量；删除商品；点击去结算 | 选择状态、数量、小计与路由正确 | rowsBefore=2；allSelectedBefore=true；checkedAfterAllOff=0；checkedAfterSingle=1 | 通过 |
| 7 | 结算：表单、支付方式、提交、返回购物车 | 填写表单；检查支付方式；提交订单；返回购物车 | 字段/支付方式可操作并出现提交示意 | 未发现支付方式控件 | 失败 |
| 8 | 订单列表：状态筛选与动作入口 | 点击待付款；检查去支付/再次购买/详情入口 | 列表按状态过滤且动作路由正确 | 待付款筛选后仍为 3 条，未实际过滤 | 失败 |
| 9 | 订单详情：返回列表与立即支付 | 检查返回链接；检查立即支付链接 | 链接分别指向 /orders 与 /checkout | backHref="/orders"；payHref="/checkout" | 通过 |
| 10 | 个人中心：Tab、编辑资料、撤回、内容入口 | 切换四个 Tab；编辑资料；进入购买意愿并撤回；检查内容入口 | Tab、编辑状态、撤回和内容路由正常 | tabs=[{"tab":"我的动态","active":"我的动态","rows":2},{"tab":"我的文章","active":"我的文章","rows":2},{"tab"...；editNotice=true；intentsBefore=2；intentsAfter=1 | 通过 |
| 11 | 动态广场：排序与卡片矩阵 | 切换最新/热门/推荐；检查单图、多图、五图、九图、视频 poster | 排序可切换且矩阵数量与 poster 正确 | initialCards=10；sortStates=[{"sort":"热门","clicked":true,"active":"热门","count":10},{"sort":"推荐","clicked":true,"act...；counts={"one":1,"two":2,"manyFive":5,"many":9,"videoPoster":1}；videoCount=0 | 通过 |
| 12 | 动态发布与编辑态 | 切换分类；点击发布；进入编辑态；点击保存修改 | 发布/编辑标题、正文和保存状态正确 | publishHeading="发布一条动态"；activeType="项目进展"；publishSaved="已保存示意"；editHeading="编辑这条动态" | 通过 |
| 13 | 动态详情：点赞、编辑、返回 | 点击点赞；检查编辑/返回链接 | 点赞 24→25，链接正确 | beforeLike="24"；afterLike="25"；editHref="/posts/1/edit"；backHref="/community" | 通过 |
| 14 | 论坛：领域、搜索、空态、入口 | 切换领域；搜索命中词；搜索无结果词；清除筛选；检查入口 | 筛选/搜索/空态/清空与入口正确 | initialRows=12；filteredRows=2；searchRows=0；empty="没找到？换个词。" | 通过 |
| 15 | 文章发布与编辑态 | 检查媒体；点击发布；进入编辑态；点击保存修改 | 发布/编辑、封面插图、保存状态正确 | publishHeading="写一篇文章"；cover="/media/forum-article-cover-1.webp"；inline=2；publishSaved="已保存示意" | 通过 |
| 16 | 文章详情：收藏、编辑、返回 | 点击收藏；检查编辑/返回链接 | 收藏态切换且入口正确 | before="收藏文章"；after="已收藏文章"；editHref="/articles/1/edit"；backHref="/forum" | 通过 |
| 17 | AI 助手：示例、发送、打字机、停止、新会话、切换、引用 | 点击示例；发送；停止生成；新建会话；切换会话；再次发送并等待回答 | 会话和引用状态正确 | examples=2；draft="如何为小型工作站选择协作机械臂？"；userTexts=["如何为小型工作站选择协作机械臂？"]；messagesDuringTyping=2 | 通过 |
| 18 | 管理登录：账号校验、登录示意、安全提示 | 检查账号；空密码点击进入工作台 | 有校验、反馈与安全提示 | 密码未设置必填；缺少安全提示；登录动作无校验/反馈/跳转 | 失败 |
| 19 | 强制改密：密码规则、提交示意、返回登录 | 检查三个密码字段；点击更新密码；检查返回登录 | 字段、提交示意、返回入口正确 | fields=true；backHref="/admin/login"；saved=true | 通过 |
| 20 | 工作台：指标与快捷入口 | 检查指标卡；检查快捷入口 | 4 个指标和 4 个快捷入口 | metrics=4；quick=4；quickHrefs=["/admin/products","/admin/content","/admin/purchase-intents","/admin/media"] | 通过 |
| 21 | 商品管理：筛选、搜索、分类、推荐、编辑 | 点击推荐筛选；输入搜索词；选择分类；切换星标；检查编辑入口 | 筛选/搜索/分类生效且星标与编辑正常 | 推荐筛选后 3 行，未实际过滤；商品搜索后 3 行，未实际过滤；分类选择后 3 行，未实际过滤 | 失败 |
| 22 | 商品编辑：字段、上下架、推荐、媒体、SKU、保存 | 检查字段和媒体；检查 SKU 表；点击保存商品 | 表单、媒体、SKU 和保存状态正确 | fields=8；media=3；skuRows=2；statusOptions=2 | 通过 |
| 23 | 订单列表：筛选与详情入口 | 选择待付款；输入订单号；检查详情入口 | 筛选/搜索生效且详情入口正确 | 状态筛选未实际过滤订单；订单搜索未实际过滤 | 失败 |
| 24 | 订单详情：快照、返回、禁用语义 | 检查快照；检查返回链接；检查禁用按钮 | 快照存在且操作禁用语义正确 | image="/media/home/products/roboarm-m2.png"；backHref="/admin/orders"；disabled=true | 通过 |
| 25 | 内容管理：Tab、状态、禁用操作语义 | 切换文章 Tab；检查状态和按钮 | Tab 可切换，状态与禁用语义正确 | rows=3；active="文章"；states=["可见","可见","已隐藏"]；disabled=true | 通过 |
| 26 | 购买意愿：筛选、状态、禁用语义 | 选择待跟进；检查动作控件 | 筛选生效且动作禁用 | 状态筛选后 3 行，未实际过滤 | 失败 |
| 27 | 用户管理：筛选、状态切换、分页状态 | 选择正常状态；输入用户名搜索；检查管理员禁用 | 筛选/搜索生效且分页状态保留 | 正常状态筛选后 3 行，未实际过滤；搜索后 3 行，未实际过滤 | 失败 |
| 28 | AI 管理：统计口径与本地趋势图 | 检查指标卡；检查趋势图与口径 | 4 指标、图表和元数据说明存在 | metrics=4；chart={"src":"/media/admin/admin-ai-trend.svg","loaded":true,"tag":true,"caption":"周一至周日 · 不含... | 通过 |
| 29 | 文件管理：筛选、搜索、缩略图、poster、孤立状态 | 检查三行媒体；选择视频类型；输入文件名；检查孤立状态 | 三行媒体正确、视频仅 poster、控件和孤立状态存在 | rows=3；media=[{"name":"project-hero.png","img":"/media/home/products/roboarm-m2.png","video":false,"...；controls={"type":"视频","search":"calibration-demo"}；isolated=true | 通过 |

## 素材与网络结果

路由扫描对 32 个路由执行了 1440、1024、390 三档加载，共 96 次页面加载。

| 指标 | 实测 |
|---|---:|
| 总请求响应记录 | 4915 |
| `/media/` 请求 | 273 |
| `/media/` 404 | 0 |
| 全部 404 | 1（`/favicon.ico`） |
| 加载失败 | 0 |
| 外部请求 | 0 |
| console error | 1（`/favicon.ico` 404） |
| console warning | 0 |
| JavaScript 运行时错误 | 0 |
| 最终破图 | 0 |

素材存在时 `MediaSlot` 正常显示本地图片；无媒体源时不出现空白图片，而是显示受控占位或视频 poster。

### 槽位模式抽查

以下页面追加 `?slots=1` 后均显示槽位名、比例和建议尺寸，且无横向溢出。

| 页面 | 槽位结果 |
|---|---|
| `/me` | `me-avatar · 1:1 · 256×256`，图片 |
| `/products/1` | `product-hero`、`product-detail-1/2`，全部为图片 |
| `/community` | 普通动态为“图片”，视频卡为“视频海报” |
| `/articles/1` | 封面和两张正文插图为图片 |
| `/forum` | 12 个文章封面均为图片 |
| `/admin/media` | 第 1/3 行为图片，第 2 行为“视频海报” |
| `/admin/ai` | `admin-ai-chart · 16:9 · 960×540`，图片 |
| `/ai` | `ai-demo-video · 16:9 · 00:42`，显示“视频占位” |

“图片”“视频海报”“视频占位”三类在抽查页面中没有互相混淆。

## 缺陷清单

### P2-01 登录页缺少验证码倒计时与必填校验

- 复现步骤：进入 `/login`，点击“立即注册”，检查验证码控件；保持空表单点击“注册账号”。
- 预期：存在验证码发送/倒计时交互；必填字段阻止提交并给出校验反馈。
- 实际：没有验证码发送/倒计时控件；账号、密码、验证码没有 `required`；空表单点击后立即显示“已提交注册示意”。
- 证据：`.tmp/ui-v2-full-validation/interactions/02-login-register.png`、`interaction_scan.json#2`
- 是否阻塞正式开发：否；但会影响认证原型交互定稿，正式开发前必须补齐或明确延期。

### P2-02 结算页缺少支付方式控件

- 复现步骤：进入 `/checkout`，检查表单和支付相关控件。
- 预期：存在可选支付方式，并能与提交状态形成完整结算流程。
- 实际：页面只有联系人、电话、地址；`input[type=radio], select` 数量为 0；点击“提交订单”后仅切换为“已提交示意”。
- 证据：`.tmp/ui-v2-full-validation/interactions/07-checkout.png`、`interaction_scan.json#7`
- 是否阻塞正式开发：否；但结算原型缺少支付方式信息层级。

### P2-03 订单列表状态筛选未过滤数据

- 复现步骤：进入 `/orders`，点击“待付款”。
- 预期：只显示待付款订单。
- 实际：Tab 变为“待付款”，列表仍显示 3 条订单，未按状态过滤。
- 证据：`.tmp/ui-v2-full-validation/interactions/08-orders.png`、`interaction_scan.json#8`
- 是否阻塞正式开发：否；但订单列表筛选契约未在原型中成立。

### P2-04 管理登录缺少校验、反馈和安全提示

- 复现步骤：进入 `/admin/login`，保持密码为空点击“进入工作台”。
- 预期：账号/密码校验、登录示意反馈和 ADMIN 安全提示至少存在其一且状态明确。
- 实际：密码未设置 `required`，无安全提示，无错误提示，点击后不跳转、不改变按钮状态。
- 证据：`.tmp/ui-v2-full-validation/interactions/18-admin-login.png`、`interaction_scan.json#18`
- 是否阻塞正式开发：否；但管理端入口的安全与校验语义不足。

### P2-05 商品管理筛选、搜索和分类不生效

- 复现步骤：进入 `/admin/products`，点击“推荐”；输入 `Drive X2`；选择“控制”分类。
- 预期：列表分别收窄到匹配行。
- 实际：筛选后仍为 3 行，搜索后仍为 3 行，分类选择后仍为 3 行；推荐星标和编辑入口正常。
- 证据：`.tmp/ui-v2-full-validation/interactions/21-admin-products.png`、`interaction_scan.json#21`
- 是否阻塞正式开发：否；管理列表交互仅为视觉态，不能作为功能验收依据。

### P2-06 管理订单筛选和搜索不生效

- 复现步骤：进入 `/admin/orders`，选择“待付款”；输入订单号 `JY20260916001`。
- 预期：订单表只保留匹配记录。
- 实际：状态筛选和搜索后仍为 3 行；详情入口正常。
- 证据：`.tmp/ui-v2-full-validation/interactions/23-admin-orders.png`、`interaction_scan.json#23`
- 是否阻塞正式开发：否；但订单管理筛选流程未成立。

### P3-07 购买意愿状态筛选不生效

- 复现步骤：进入 `/admin/purchase-intents`，选择“待跟进”。
- 预期：只显示待跟进记录。
- 实际：仍显示 3 行；更新状态控件保持禁用。
- 证据：`.tmp/ui-v2-full-validation/interactions/26-admin-intents.png`、`interaction_scan.json#26`
- 是否阻塞正式开发：否。

### P3-08 用户管理状态筛选和搜索不生效

- 复现步骤：进入 `/admin/users`，选择“正常”；输入“演示用户一”并点击“搜索”。
- 预期：列表缩小到匹配用户。
- 实际：两次操作后均仍显示 3 行；管理员不可禁用语义存在。
- 证据：`.tmp/ui-v2-full-validation/interactions/27-admin-users.png`、`interaction_scan.json#27`
- 是否阻塞正式开发：否。

### P3-09 favicon 404

- 复现步骤：打开任意页面，观察网络面板。
- 预期：首屏资源无无意义 404。
- 实际：浏览器额外请求 `/favicon.ico`，返回 404；不产生页面破图。
- 证据：`.tmp/ui-v2-full-validation/route_scan.json`、`route_summary.json`
- 是否阻塞正式开发：否；属于站点图标配置问题。

## 未执行项与限制

- 未测试真实后端 API、登录鉴权、支付、订单状态流转、上传、媒体清理和持久化，因为本轮只允许验证 v2-3 原型。
- 未测试真实视频播放；原型没有真实视频源，视频场景只验证 poster/占位。
- 未测试真实 AI 模型调用、用户会话持久化和检索接口；AI 页面只验证静态原型交互。
- 未测试物理移动设备、触控手势、Safari/Firefox 等跨浏览器行为；本轮只使用 Chrome Headless 的 390/1024/1440 视口。
- 未执行真实上传、发布或保存落库；页面中的“已保存示意”“已提交示意”仅代表前端状态切换。
- 未将 route scan 的 390px 懒加载初始 incomplete 记录判为破图：独立等待复核后图片 `naturalWidth>0` 且最终破图数为 0。
- 报告不包含“整体完全没问题”或“可以上线”的批准性结论。

## 复现入口

- 路由扫描脚本：`.tmp/ui-v2-full-validation/route_scan.py`
- 路由结果：`.tmp/ui-v2-full-validation/route_scan.json`
- 路由汇总：`.tmp/ui-v2-full-validation/route_summary.json`
- 交互扫描脚本：`.tmp/ui-v2-full-validation/interaction_scan.py`
- 交互结果：`.tmp/ui-v2-full-validation/interaction_scan.json`
- 交互汇总：`.tmp/ui-v2-full-validation/interaction_summary.json`
- 槽位抽查：`.tmp/ui-v2-full-validation/focused_route_slots.json`、`slot_extra.json`、`slot_ai.json`
- 路由截图：`.tmp/ui-v2-full-validation/screenshots/1440/`
- 交互截图：`.tmp/ui-v2-full-validation/interactions/`
