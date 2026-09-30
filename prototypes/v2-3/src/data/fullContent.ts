// 6 件种子商品 + 3 件所有者批准的演示商品 → 两级分类（任务书 §3.3 / §3.4）。
export const catalog = [
  { id: 1, name: 'RoboArm M2 协作机械臂', primary: '配套组件', secondary: '机械臂', price: '¥ 8,680', status: '在售', stock: '库存充足', recommended: true, demo: false, media: '/media/home/products/roboarm-m2.png' },
  { id: 6, name: 'Grip Mini 末端夹具', primary: '配套组件', secondary: '机械手/夹爪', price: '¥ 450', status: '已下架', stock: '暂时无货', recommended: false, demo: false, media: '/media/home/products/grip-mini.png' },
  { id: 7, name: 'Humanoid H1 人形整机', primary: '通用人形', secondary: 'origin', price: '¥ 39,800（演示）', status: '演示数据', stock: '库存占位', recommended: true, demo: true, media: '/media/home/products/humanoid-h1.png' },
  { id: 8, name: 'Quadruped Q4 四足机械狗', primary: '机械生命', secondary: '四足机械狗', price: '¥ 18,800（演示）', status: '演示数据', stock: '库存占位', recommended: true, demo: true, media: '/media/home/products/quadruped-q4.png' },
  { id: 9, name: 'AeroScout D1 无人机', primary: '灵动机甲', secondary: '无人机', price: '¥ 6,800（演示）', status: '演示数据', stock: '库存占位', recommended: false, demo: true, media: '/media/home/products/aeroscout-d1.png' },
  { id: 10, name: 'Sentinel M1 载人机甲', primary: '灵动机甲', secondary: '载人机甲', price: '¥ 12,800（演示）', status: '演示数据', stock: '库存占位', recommended: false, demo: true, media: '/media/home/products/sentinel-m1.png' },
]

// 动态只有分类、正文和媒体；首页与动态广场共用前六条，避免同一内容出现两套口径。
export const communityFeed = [
  { id: 'one', shape: '1 图', tag: '日常开发', body: '桌上的小机器人终于能自己把积木夹起来了，先发一张留个纪念。', meta: '1 张图 · 12 个回应', media: ['post-card-1'] },
  { id: 'two', shape: '2 图', tag: '现场记录', body: '机器狗今天在走廊里试跑，前后两张是起步和转弯。', meta: '2 张图 · 8 个回应', media: ['post-card-1', 'post-card-2'] },
  { id: 'three', shape: '3 图', tag: '日常开发', body: '给无人机换了桨叶，顺手拍了三张，明天去空地试飞。', meta: '3 张图 · 15 个回应', media: ['post-card-1', 'post-card-2', 'post-card-3'] },
  { id: 'four', shape: '4 图', tag: '项目进展', body: '小机械臂从零件到上电，一共拍了四步，最后还真动起来了。', meta: '4 张图 · 21 个回应', media: ['post-card-1', 'post-card-2', 'post-card-3', 'post-card-1'] },
  { id: 'five', shape: '2 图', tag: '日常开发', body: '把小机器人的外壳换成银色了，前后对比一下。', meta: '2 张图 · 9 个回应', media: ['post-card-2', 'post-card-3'] },
  { id: 'six', shape: '1 图', tag: '参数调试', body: '机器狗原地转圈总有点飘，改了点参数后好很多。', meta: '1 张图 · 7 个回应', media: ['post-card-3'] },
]

// 论坛演示文章：9 个领域每个至少 1 篇，其余 3 篇补在内容较厚的领域；封面槽位按 1/2/3 循环复用。
export const articles = [
  { id: 1, category: '控制与运动', title: '从回差到重复定位：机械臂选型时的三个判断', excerpt: '一份面向项目早期的选型检查清单。', meta: '2026-09-16 · 6 分钟阅读', cover: 'forum-article-cover-1' },
  { id: 2, category: '计算机视觉', title: '视觉系统的光照设计，不只是选一盏灯', excerpt: '从稳定性、标定到维护成本重新看待光源。', meta: '2026-09-15 · 9 分钟阅读', cover: 'forum-article-cover-2' },
  { id: 3, category: 'ROS / ROS2', title: '用生命周期管理降低机器人系统的启动不确定性', excerpt: '从节点状态到部署顺序，拆开一套可靠的启动流程。', meta: '2026-09-14 · 7 分钟阅读', cover: 'forum-article-cover-3' },
  { id: 4, category: '机械设计与结构', title: '换一体件之前，先把刚度、热变形和公差算一遍', excerpt: '结构改型省下的装配时间，常常被重新标定吃回去。', meta: '2026-09-13 · 8 分钟阅读', cover: 'forum-article-cover-1' },
  { id: 5, category: '嵌入式与驱动', title: 'CAN 总线掉线，先别急着换线束', excerpt: '终端电阻、屏蔽接地、供电地环路，掉线原因通常不在线材本身。', meta: '2026-09-12 · 6 分钟阅读', cover: 'forum-article-cover-2' },
  { id: 6, category: 'AI 算法与边缘部署', title: '把模型塞进 Jetson 之前，先量一次现场帧率', excerpt: '纸面算力和现场帧率之间，隔着预处理和内存带宽。', meta: '2026-09-11 · 9 分钟阅读', cover: 'forum-article-cover-3' },
  { id: 7, category: '硬件选型与采购', title: '同一颗电机，三份报价差在哪', excerpt: '线圈、编码器、减速箱和质检口径，差价通常出在看不见的地方。', meta: '2026-09-10 · 7 分钟阅读', cover: 'forum-article-cover-1' },
  { id: 8, category: '项目实战与复盘', title: '交付延期两周，问题出在第 3 周才写下的验收标准', excerpt: '把验收标准提前写死，能省下后面两周的返工。', meta: '2026-09-09 · 10 分钟阅读', cover: 'forum-article-cover-2' },
  { id: 9, category: '其他', title: '工作台改造：走线、照明、防静电这些杂项', excerpt: '零碎但每次都救命的经验，先归到这里。', meta: '2026-09-08 · 5 分钟阅读', cover: 'forum-article-cover-3' },
  { id: 10, category: '运动控制与标定', title: '伺服增益调不好，先回头看机械刚性和惯量比', excerpt: '整定之前，先把机械侧的问题排掉。', meta: '2026-09-07 · 7 分钟阅读', cover: 'forum-article-cover-1' },
  { id: 11, category: '视觉与感知', title: '标定板选多大，取决于你的工作距离', excerpt: '视野、景深和标定精度之间是一组取舍。', meta: '2026-09-06 · 6 分钟阅读', cover: 'forum-article-cover-2' },
  { id: 12, category: 'ROS 与工具链', title: '把仿真环境接到真机上：一次 DDS 配置排查', excerpt: '话题通不了，多半是域号、QoS 或网卡绑定。', meta: '2026-09-05 · 8 分钟阅读', cover: 'forum-article-cover-3' },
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
