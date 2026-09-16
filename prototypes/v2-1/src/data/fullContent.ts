export const catalog = [
  { id: 1, name: 'RoboArm M2 协作机械臂', category: '机械臂', price: '¥ 8,680', status: '在售', stock: '库存充足', recommended: true },
  { id: 2, name: 'Vision Core 视觉套件', category: '视觉', price: '¥ 1,299', status: '在售', stock: '库存紧张', recommended: false },
  { id: 3, name: 'Drive X2 运动控制器', category: '控制', price: '¥ 2,480', status: '在售', stock: '库存充足', recommended: true },
  { id: 4, name: 'Sense Lite 触觉模组', category: '传感', price: '¥ 680', status: '在售', stock: '库存充足', recommended: false },
  { id: 5, name: 'ROS2 开发套件', category: '软件', price: '¥ 1,980', status: '在售', stock: '库存紧张', recommended: true },
  { id: 6, name: 'Grip Mini 末端夹具', category: '末端执行器', price: '¥ 450', status: '已下架', stock: '暂时无货', recommended: false },
]

export const communityPosts = [
  { id: 1, tag: '项目复盘', title: '让机械臂在真实工作台上稳定运行', excerpt: '记录一次从标定、碰撞边界到现场调试的完整过程。', meta: '8 分钟阅读 · 24 个回应', media: 'post-card-1' },
  { id: 2, tag: '技术求助', title: '视觉标定中，如何处理光照变化？', excerpt: '在不同时间段采集的数据差异很大，想听听大家的实践。', meta: '待解决 · 12 个回应', media: 'post-card-2' },
  { id: 3, tag: '开源实践', title: '一套可观测的 ROS2 节点调试习惯', excerpt: '把日志、参数和复现步骤整理成团队都能使用的模板。', meta: '5 分钟阅读 · 18 个回应', media: 'post-card-3' },
]

export const articles = [
  { id: 1, category: '控制与运动', title: '从回差到重复定位：机械臂选型时的三个判断', excerpt: '一份面向项目早期的选型检查清单。', meta: '2026-09-16 · 6 分钟阅读', cover: 'forum-article-cover-1' },
  { id: 2, category: '计算机视觉', title: '视觉系统的光照设计，不只是选一盏灯', excerpt: '从稳定性、标定到维护成本重新看待光源。', meta: '2026-09-15 · 9 分钟阅读', cover: 'forum-article-cover-2' },
  { id: 3, category: 'ROS / ROS2', title: '用生命周期管理降低机器人系统的启动不确定性', excerpt: '从节点状态到部署顺序，拆开一套可靠的启动流程。', meta: '2026-09-14 · 7 分钟阅读', cover: 'forum-article-cover-3' },
]

export const orderItems = [
  { name: 'RoboArm M2 协作机械臂', spec: '标准版', quantity: 1, price: '¥ 8,680', media: 'product-hero' },
  { name: 'Sense Lite 触觉模组', spec: 'USB-C', quantity: 2, price: '¥ 680', media: 'product-detail-1' },
]

export const adminUsers = [
  { name: '演示用户一', username: 'demo-user-01', role: 'USER', status: '正常', joined: '2026-09-08' },
  { name: '演示用户二', username: 'demo-user-02', role: 'USER', status: '正常', joined: '2026-09-06' },
  { name: '运营管理员', username: 'ops-admin', role: 'ADMIN', status: '正常', joined: '2026-08-21' },
]

export const intentRows = [
  { product: 'RoboArm M2 协作机械臂', type: '采购', status: '待跟进', user: '演示用户一', time: '今天 09:42' },
  { product: 'Vision Core 视觉套件', type: '咨询', status: '已联系', user: '演示用户二', time: '昨天 16:18' },
  { product: 'Drive X2 运动控制器', type: '采购', status: '已关闭', user: '演示用户一', time: '09-12' },
]
