# UI-V2 功能缺口修复轮 v1

## 基线

- 仓库：`E:\projectfamily\web-project\robotdemo1`
- HEAD：`d72b48e`
- 分支：`dev`
- 本轮仍为 v2-3 离线原型，不接正式后端 API，不生成真实 token，不产生真实支付或订单落库。

## 完整文件清单

| 文件 | 变更 |
|---|---|
| `prototypes/v2-3/src/pages/LoginPage.vue` | 登录/注册校验、验证码倒计时、错误状态 |
| `prototypes/v2-3/src/pages/CheckoutPage.vue` | 配送字段校验、两种支付方式、提交阻断 |
| `prototypes/v2-3/src/pages/OrdersPage.vue` | 订单状态真实过滤与空态 |
| `prototypes/v2-3/src/pages/AdminLoginPage.vue` | 管理登录校验、成功示意、安全提示 |
| `prototypes/v2-3/src/pages/AdminProductListPage.vue` | 推荐/状态/搜索/分类组合过滤 |
| `prototypes/v2-3/src/pages/AdminOrderListPage.vue` | 订单状态、订单号/买家组合过滤 |
| `prototypes/v2-3/src/pages/AdminPurchaseIntentPage.vue` | 状态、类型、商品关键词组合过滤 |
| `prototypes/v2-3/src/pages/AdminUserListPage.vue` | 状态、用户名/昵称即时空态过滤 |
| `prototypes/v2-3/index.html` | 增加本地 SVG favicon 声明 |
| `prototypes/v2-3/public/favicon.svg` | 新增品牌蓝白 favicon |
| `docs/README.md` | 增加本轮文档入口 |
| `docs/plan/UI-V2功能缺口修复轮-v1.md` | 本轮交付文档 |

本轮修改的 9 个 P2/P3 缺陷文件全部位于 v2-3 原型边界内；未修改 `app/frontend`、`app/backend`、数据库、依赖或锁文件，也未修改已验收的媒体映射。

## 推荐阅读顺序

1. `docs/plan/UI-V2功能缺口修复轮-v1.md`：先看缺陷编号、修复行为和验证结果。
2. `prototypes/v2-3/src/pages/LoginPage.vue`：核对登录/注册校验、验证码倒计时、模式切换清状态。
3. `prototypes/v2-3/src/pages/CheckoutPage.vue`：核对配送字段、支付方式和提交阻断。
4. `prototypes/v2-3/src/pages/OrdersPage.vue`：核对订单状态过滤、动作入口和空态。
5. `prototypes/v2-3/src/pages/AdminLoginPage.vue`：核对 ADMIN 登录示意与安全提示。
6. `prototypes/v2-3/src/pages/AdminProductListPage.vue`：核对多条件组合过滤、数量、空态和星标。
7. `prototypes/v2-3/src/pages/AdminOrderListPage.vue`：核对状态与搜索组合过滤。
8. `prototypes/v2-3/src/pages/AdminPurchaseIntentPage.vue`：核对状态、类型、关键词三条件。
9. `prototypes/v2-3/src/pages/AdminUserListPage.vue`：核对即时空态、数量和管理员禁用语义。
10. `prototypes/v2-3/index.html` 与 `prototypes/v2-3/public/favicon.svg`：核对本地图标接入。

## 每条缺陷的修复行为

| 编号 | 修复结果 | 关键行为 |
|---|---|---|
| P2-01 | 已修复 | 登录要求账号和密码；注册要求昵称、邮箱、密码和验证码；空值/无效邮箱显示字段错误；注册验证码按钮进入 60 秒禁用倒计时；切换模式清空错误和计时器 |
| P2-02 | 已修复 | 结算增加“到店 / 项目对接确认”和“模拟在线支付”两个 radio；默认不选中；联系人、电话、地址、支付方式缺失均阻止提交；完整后显示“原型提交已完成” |
| P2-03 | 已修复 | 订单 Tab 按状态过滤，全部/待付款/待发货/已完成行数为 3/1/1/1；详情、去支付、再次购买仍按状态显示；列表为空时显示空态 |
| P2-04 | 已修复 | 管理登录账号/密码必填；空密码显示错误；非空值显示“登录示意已通过”和 `/admin/` 入口；明确提示原型不代替后端 ADMIN 权限校验 |
| P2-05 | 已修复 | 商品管理支持推荐/在售/已下架筛选、商品名或 SKU 搜索、分类组合过滤；显示匹配数量和无结果空态；星标和编辑入口保留 |
| P2-06 | 已修复 | 管理订单支持状态和订单号/买家搜索组合过滤；实时更新数量；详情入口保留 |
| P3-07 | 已修复 | 购买意愿支持状态、类型、商品关键词三条件组合；显示匹配数量、空态；状态更新控件继续禁用并标注接口待接入 |
| P3-08 | 已修复 | 用户管理支持状态和用户名/昵称即时过滤；显示匹配数量、空态；管理员账号继续不可禁用 |
| P3-09 | 已修复 | `index.html` 声明 `/favicon.svg`；本地品牌蓝白 SVG 返回 200；浏览器不再请求 `/favicon.ico` 并返回 404 |

## 行为差异与兼容影响

- 登录页由“直接进入已提交示意”变为“先校验，再进入示意”；原有登录/注册切换仍保留。
- 结算页新增支付方式区，提交条件更严格；原有商品快照、金额和返回购物车入口未改变。
- 订单列表由视觉 Tab 改为真实前端过滤，动作路由未改变。
- 管理端四个列表由视觉筛选改为基于本地数组的 computed 过滤，不引入后端接口，不改变演示数据、分页结构和禁用按钮语义。
- favicon 为增量本地资源，不改变页面布局或媒体映射；自动请求的 `/favicon.ico` 已消失。
- 未修改 `commerceMedia.ts`、`contentMedia.ts`、`adminMedia.ts`、图片素材或 `public/media/` 中已有映射。

## 自动化验证

在 `E:\projectfamily\web-project\robotdemo1\prototypes\v2-3` 执行：

- `pnpm typecheck`：通过。
- `pnpm build`：通过，退出码 0。
- build 仍有既有 Lightning CSS `:deep` 非阻断警告。
- `git diff --check`：通过。
- v2-3 路由复扫：32 路由 × 1440/1024/390，共 96 次加载；主文档全部 HTTP 200，页面主体均出现。
- 路由复扫汇总：总请求 4915，`/media/` 请求 273，media 404 为 0，全部 404 为 0，加载失败 0，外部请求 0，console error 0，console warning 0，运行时错误 0，破图 0，横向溢出 0。
- 复扫脚本内部 `assertionFailureCount=9`，来自 `/`、`/home-brand`、`/products/1` 的专用根节点未被通用根选择器识别；三个页面三档均有正文和主文档 HTTP 200，人工复核确认不是加载失败。

## 浏览器交互验证

定向交互脚本：`.tmp/ui-v2-full-validation/fix_verification.py`

结果文件：`.tmp/ui-v2-full-validation/fix_verification.json`

| 项目 | 检查 |
|---|---|
| P2-01 | 登录空表单错误；注册 4 个字段；验证码 `60→59` 秒且禁用；完整表单可提交；模式切换清状态 |
| P2-02 | 2 个支付选项且默认未选；缺字段显示 4 条错误；缺支付方式仍阻断；完整后显示“原型提交已完成” |
| P2-03 | 全部/待付款/待发货/已完成 = 3/1/1/1；待付款保留详情和去支付入口 |
| P2-04 | 空密码错误、无成功态；非空后显示成功示意与 `/admin/`；安全提示存在 |
| P2-05 | 推荐 3→2；`Drive X2 + 推荐 + 控制` = 1；无结果为 0 并显示空态 |
| P2-06 | 待付款 3→1；再叠加买家搜索 = 1；无结果显示空态 |
| P3-07 | 待跟进 = 1；再叠加采购和 RoboArm = 1；无结果空态且动作禁用 |
| P3-08 | 已禁用 = 0；关键词“演示用户一” = 1；无结果空态；管理员按钮禁用 |
| P3-09 | `/favicon.svg` HTTP 200、`image/svg+xml`；无 `/favicon.ico` 404 |

定向检查共 27 项，全部通过。

## 素材与网络结果

- 外部请求：0。
- `/media/` 404：0。
- 全部 404：0。
- 破坏图片：0。
- favicon：`/favicon.svg` 本地 SVG，HTTP 200。
- 槽位模式 `?slots=1` 仍可查看原有槽位名、比例和建议尺寸；本轮未改变媒体映射。

## 未执行项

- 未执行真实后端登录、token 生成、ADMIN 权限校验、下单、支付或用户状态持久化；原型只做前端状态闭环。
- 未执行真实短信/邮件验证码发送；倒计时仅为本地原型交互。
- 未执行真实支付、退款、订单创建或库存扣减。
- 未执行真实上传、媒体清理或文件管理接口。
- 未执行真实移动设备、触控手势、Safari/Firefox 等跨浏览器测试；仅完成 Chrome Headless 的 1440/1024/390 视口复扫。
- 订单空态代码已实现；当前 3 条演示数据使“待付款/待发货/已完成”均有结果，因此没有通过合法页面操作进入订单空态的入口。
