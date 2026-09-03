<script setup lang="ts">
import { computed, ref } from "vue";
import UiStatePanel from "./components/UiStatePanel.vue";

type Product = {
  name: string;
  category: string;
  description: string;
  price: string;
  accent: string;
  icon: string;
  skus: string[];
};

const navItems = ["首页", "商城", "技术社区", "AI 助手"];
const activeNav = ref("首页");
const screen = ref("home");
const adminTab = ref<"dashboard" | "products" | "orders" | "intents">(
  "dashboard",
);
const adminDetail = ref<"product" | "order" | "intent" | null>(null);
const isAdminPreview = window.location.search.includes("admin=1");
if (isAdminPreview) screen.value = "admin";
const showAi = ref(false);
const cartCount = ref(2);
const selectedProduct = ref<Product | null>(null);
const selectedSku = ref("标准版");
const checkoutStep = ref<"cart" | "checkout" | "paid">("cart");
const communityTab = ref<"feed" | "forum">("feed");
const authMode = ref<"login" | "register">("login");
const isLoggedIn = ref(false);
const showUserMenu = ref(false);
const detailKind = ref<"post" | "article">("post");
const publishMode = ref<"post" | "article">("post");
const isPaying = ref(false);
const isPublishing = ref(false);
const authError = ref("");
const intentEditing = ref(false);
const intentCancelled = ref(false);
const confirmIntentCancel = ref(false);
const intentNote = ref("希望了解室内巡检和视觉导航的配置差异。");
const sort = ref("精选推荐");
const toast = ref("");
const query = ref("");
const chatInput = ref("");
const messages = ref([
  {
    role: "assistant",
    text: "你好，我是机域助手。你可以问我机器人产品、技术文章或开发方案。",
  },
]);
const aiContext = ref("");

const products: Product[] = [
  {
    name: "Astra 家庭服务机器人",
    category: "服务机器人",
    description: "为家庭陪护与智能交互而生的桌面伙伴。",
    price: "¥ 12,999 起",
    accent: "violet",
    icon: "✦",
    skus: ["标准版", "专业版"],
  },
  {
    name: "M-02 协作机械臂",
    category: "协作机器人",
    description: "面向轻量装配、教育与实验室场景。",
    price: "¥ 28,800 起",
    accent: "blue",
    icon: "◒",
    skus: ["3kg 负载", "5kg 负载"],
  },
  {
    name: "Rover 巡检平台",
    category: "移动机器人",
    description: "用于室内巡检、环境感知与远程运维。",
    price: "¥ 46,500 起",
    accent: "green",
    icon: "⌁",
    skus: ["基础导航", "视觉导航"],
  },
  {
    name: "Vision Kit 视觉套件",
    category: "开发套件",
    description: "从相机、算力到算法工具的一体化实验套件。",
    price: "¥ 2,999 起",
    accent: "orange",
    icon: "◈",
    skus: ["入门套装", "进阶套装"],
  },
];

const filteredProducts = computed(() => {
  if (!query.value.trim()) return products;
  const keyword = query.value.toLowerCase();
  return products.filter((product) =>
    `${product.name}${product.category}${product.description}`
      .toLowerCase()
      .includes(keyword),
  );
});

const productState = computed<"normal" | "empty" | "loading" | "error">(() => {
  const keyword = query.value.trim().toLowerCase();
  if (keyword === "加载中") return "loading";
  if (keyword === "加载失败") return "error";
  if (keyword === "空状态") return "empty";
  return filteredProducts.value.length ? "normal" : "empty";
});

function navigate(item: string) {
  activeNav.value = item;
  if (item === "AI 助手") openAi();
  else if (item === "商城") screen.value = "shop";
  else if (item === "首页") screen.value = "home";
  else if (item === "技术社区") {
    screen.value = "community";
    communityTab.value = "feed";
  } else if (item === "个人中心") {
    if (isLoggedIn.value) screen.value = "profile";
    else {
      screen.value = "auth";
      authMode.value = "login";
      toast.value = "请先登录后再进入个人中心";
    }
  } else if (item === "登录") {
    screen.value = "auth";
    authMode.value = "login";
  } else toast.value = `${item}页面原型将在下一阶段补充`;
  window.setTimeout(() => (toast.value = ""), 2200);
}

function openProduct(product: Product) {
  selectedProduct.value = product;
  selectedSku.value = product.skus[0];
  screen.value = "detail";
  activeNav.value = "商城";
}

function buyProduct() {
  cartCount.value += 1;
  screen.value = "cart";
  checkoutStep.value = "cart";
  toast.value = "已加入购物车";
  window.setTimeout(() => (toast.value = ""), 2200);
}

function goCheckout() {
  screen.value = "cart";
  checkoutStep.value = "checkout";
}

function payDemo() {
  isPaying.value = true;
  window.setTimeout(() => {
    isPaying.value = false;
    checkoutStep.value = "paid";
  }, 700);
}

function publishDemo() {
  if (isPublishing.value) return;
  isPublishing.value = true;
  window.setTimeout(() => {
    isPublishing.value = false;
    toast.value =
      publishMode.value === "post" ? "动态发布成功" : "文章发布成功";
    screen.value = "community";
  }, 650);
}

function submitAuth() {
  authError.value = "";
  if (authMode.value === "login") {
    isLoggedIn.value = true;
    screen.value = "profile";
    toast.value = "登录成功，已进入个人中心";
  } else {
    screen.value = "auth";
    toast.value = "验证邮件已发送，请查收邮箱";
  }
}

function showForgotPassword() {
  authError.value = "请输入注册邮箱，我们会发送密码重置链接。";
}

function logout() {
  isLoggedIn.value = false;
  showUserMenu.value = false;
  showAi.value = false;
  screen.value = "home";
  toast.value = "已退出登录";
}

function openOrderDetail() {
  screen.value = "order-detail";
}

function openIntentDetail() {
  screen.value = "intent-detail";
}

function openAdminTab(tab: "dashboard" | "products" | "orders" | "intents") {
  adminTab.value = tab;
  adminDetail.value = null;
}

function openAdminDetail(kind: "product" | "order" | "intent") {
  adminDetail.value = kind;
}

function adminLogin() {
  screen.value = "admin";
  adminTab.value = "dashboard";
  adminDetail.value = null;
  toast.value = "管理员登录成功";
}

function openProductAi() {
  if (!selectedProduct.value) return;
  if (!isLoggedIn.value) {
    screen.value = "auth";
    authMode.value = "login";
    toast.value = "请先登录后使用 AI 助手";
    return;
  }
  aiContext.value = selectedProduct.value.name;
  showAi.value = true;
  messages.value.push({
    role: "assistant",
    text: `我正在参考「${selectedProduct.value.name}」为你提供配置、场景和技术方面的建议。`,
  });
}

function openAi() {
  if (!isLoggedIn.value) {
    screen.value = "auth";
    authMode.value = "login";
    toast.value = "请先登录后使用 AI 助手";
    return;
  }
  showAi.value = true;
}

function saveIntentNote() {
  intentEditing.value = false;
  toast.value = "备注已更新";
}

function cancelIntent() {
  if (!window.confirm("确定取消这条购买意愿吗？")) return;
  intentCancelled.value = true;
  confirmIntentCancel.value = false;
  toast.value = "购买意愿已取消";
}

function openContent(kind: "post" | "article") {
  detailKind.value = kind;
  screen.value = "content-detail";
}

function openCommunity(tab: "feed" | "forum") {
  activeNav.value = "技术社区";
  communityTab.value = tab;
  screen.value = "community";
}

function openPublish(mode: "post" | "article") {
  publishMode.value = mode;
  screen.value = mode === "post" ? "publish-post" : "publish-article";
}

function addToCart() {
  cartCount.value += 1;
  toast.value = "已加入购物车";
  window.setTimeout(() => (toast.value = ""), 2200);
}

function sendMessage() {
  const text = chatInput.value.trim();
  if (!text) return;
  messages.value.push({ role: "user", text });
  chatInput.value = "";
  window.setTimeout(
    () =>
      messages.value.push({
        role: "assistant",
        text: "这是演示模式。我会根据你的问题，帮你查找机域中的商品和机器人技术内容。",
      }),
    350,
  );
}
</script>

<template>
  <div class="app-shell">
    <header class="site-header">
      <a
        class="brand"
        href="#"
        aria-label="机域首页"
        @click.prevent="navigate('首页')"
      >
        <span class="brand-mark"><span>R</span><i></i><b></b></span>
        <span class="brand-copy"
          ><strong>机域</strong><small>ROBOTICS &amp; AI COMMUNITY</small></span
        >
      </a>

      <nav class="main-nav" aria-label="主导航">
        <button
          v-for="item in navItems"
          :key="item"
          :class="{ active: activeNav === item }"
          @click="navigate(item)"
        >
          {{ item }}
        </button>
      </nav>

      <div class="header-actions">
        <label class="header-search">
          <span class="search-icon">⌕</span>
          <input
            v-model="query"
            type="search"
            placeholder="搜索机器人或技术内容"
            aria-label="搜索机器人或技术内容"
          />
        </label>
        <button
          class="icon-button cart-button"
          aria-label="购物车"
          @click="navigate('商城')"
        >
          <span>▱</span><em>{{ cartCount }}</em>
        </button>
        <button
          v-if="!isLoggedIn"
          class="login-button"
          @click="navigate('登录')"
        >
          登录 / 注册
        </button>
        <div v-else class="user-menu-wrap">
          <button
            class="user-entry"
            aria-label="打开用户菜单"
            @click="showUserMenu = !showUserMenu"
          >
            <span class="user-avatar">R</span><span>robot_dev</span
            ><span class="user-chevron">⌄</span>
          </button>
          <div v-if="showUserMenu" class="user-menu">
            <button
              @click="
                showUserMenu = false;
                navigate('个人中心');
              "
            >
              个人中心
            </button>
            <button @click="logout">退出登录</button>
          </div>
        </div>
      </div>
    </header>

    <main v-if="screen === 'admin-auth'" class="admin-auth-shell">
      <section class="admin-auth-card">
        <div class="admin-auth-mark">R</div>
        <p class="eyebrow">ROBOTICS CONSOLE</p>
        <h1>管理员登录</h1>
        <p class="admin-auth-copy">
          这是后台原型入口。正式开发时，这里会接入独立的管理员权限校验。
        </p>
        <form class="admin-auth-form" @submit.prevent="adminLogin">
          <label>管理员账号<input value="admin" required /></label>
          <label
            >登录密码<input type="password" value="demo123" required
          /></label>
          <button class="primary-button" type="submit">
            进入管理后台 <span>→</span>
          </button>
        </form>
        <button class="text-button admin-back-button" @click="screen = 'home'">
          返回用户端
        </button>
      </section>
    </main>

    <main v-else-if="screen === 'admin'" class="admin-shell">
      <aside class="admin-sidebar">
        <div class="admin-brand">
          <span class="user-avatar">R</span>
          <div><strong>机域后台</strong><small>ROBOTICS CONSOLE</small></div>
        </div>
        <p class="admin-label">工作台</p>
        <button
          :class="{ selected: adminTab === 'dashboard' }"
          @click="openAdminTab('dashboard')"
        >
          概览
        </button>
        <p class="admin-label">业务管理</p>
        <button
          :class="{ selected: adminTab === 'products' }"
          @click="openAdminTab('products')"
        >
          商品管理</button
        ><button
          :class="{ selected: adminTab === 'orders' }"
          @click="openAdminTab('orders')"
        >
          订单管理</button
        ><button
          :class="{ selected: adminTab === 'intents' }"
          @click="openAdminTab('intents')"
        >
          购买意愿
        </button>
        <p class="admin-label">内容与系统</p>
        <button @click="toast = '内容管理将在后台第二阶段补充'">内容管理</button
        ><button @click="toast = '用户管理将在后台第二阶段补充'">
          用户管理</button
        ><button @click="screen = 'home'">返回用户端</button>
      </aside>
      <section class="admin-main">
        <header class="admin-topbar">
          <div>
            <span class="admin-breadcrumb">管理后台 / </span
            ><strong>{{
              adminTab === "dashboard"
                ? "工作台"
                : adminTab === "products"
                  ? "商品管理"
                  : adminTab === "orders"
                    ? "订单管理"
                    : "购买意愿"
            }}</strong>
          </div>
          <div class="admin-top-actions">
            <span>管理员 admin</span
            ><button @click="screen = 'admin-auth'">退出后台</button>
          </div>
        </header>
        <div
          v-if="!adminDetail && adminTab === 'dashboard'"
          class="admin-content"
        >
          <div class="admin-page-heading">
            <div>
              <p class="eyebrow">OVERVIEW</p>
              <h1>今天的机域工作台</h1>
              <p>关注商品、订单和购买意愿的演示数据变化。</p>
            </div>
            <button class="primary-button" @click="openAdminTab('products')">
              管理商品 <span>→</span>
            </button>
          </div>
          <div class="admin-metrics">
            <article>
              <span>商品总数</span><strong>24</strong><small>+3 本月新增</small>
            </article>
            <article>
              <span>待跟进意愿</span><strong>8</strong
              ><small class="warm">需要关注</small>
            </article>
            <article>
              <span>模拟订单</span><strong>36</strong><small>+12% 较上月</small>
            </article>
            <article>
              <span>社区内容</span><strong>128</strong
              ><small>+18 本周新增</small>
            </article>
          </div>
          <div class="admin-columns">
            <section class="admin-panel">
              <div class="admin-panel-head">
                <h2>最近订单</h2>
                <button @click="openAdminTab('orders')">查看全部 →</button>
              </div>
              <div class="admin-table">
                <div class="admin-table-head">
                  <span>订单号</span><span>商品</span><span>状态</span
                  ><span>金额</span>
                </div>
                <div class="admin-table-row">
                  <span>RB20260902001</span><strong>M-02 协作机械臂</strong
                  ><em class="status-green">已完成</em><b>¥ 28,800</b>
                </div>
                <div class="admin-table-row">
                  <span>RB20260828002</span><strong>Vision Kit 视觉套件</strong
                  ><em class="status-green">已完成</em><b>¥ 2,999</b>
                </div>
                <div class="admin-table-row">
                  <span>RB20260825003</span><strong>Rover 巡检平台</strong
                  ><em class="status-blue">待跟进</em><b>¥ 46,500</b>
                </div>
              </div>
            </section>
            <section class="admin-panel">
              <div class="admin-panel-head">
                <h2>待跟进购买意愿</h2>
                <button @click="openAdminTab('intents')">查看全部 →</button>
              </div>
              <div class="admin-intent">
                <div class="order-thumb green">⌁</div>
                <div>
                  <strong>Rover 巡检平台</strong
                  ><small>视觉导航 · 2 小时前</small>
                </div>
                <button @click="openAdminTab('intents')">跟进 →</button>
              </div>
              <div class="admin-intent">
                <div class="order-thumb violet">✦</div>
                <div>
                  <strong>Astra 家庭服务机器人</strong
                  ><small>专业版 · 昨天</small>
                </div>
                <button @click="openAdminTab('intents')">跟进 →</button>
              </div>
            </section>
          </div>
        </div>
        <div v-else-if="adminDetail" class="admin-content">
          <button class="back-button" @click="adminDetail = null">
            ← 返回列表
          </button>
          <div class="admin-page-heading">
            <div>
              <p class="eyebrow">
                {{
                  adminDetail === "product"
                    ? "SPU / SKU EDITOR"
                    : adminDetail === "order"
                      ? "ORDER DETAIL"
                      : "FOLLOW-UP RECORD"
                }}
              </p>
              <h1>
                {{
                  adminDetail === "product"
                    ? "编辑商品"
                    : adminDetail === "order"
                      ? "订单详情"
                      : "购买意愿跟进"
                }}
              </h1>
              <p>
                {{
                  adminDetail === "product"
                    ? "维护商品基础信息和 SKU 配置。"
                    : adminDetail === "order"
                      ? "查看模拟订单状态和关联购买意愿。"
                      : "记录用户咨询、联系进度和后续结果。"
                }}
              </p>
            </div>
            <span
              :class="adminDetail === 'intent' ? 'status-blue' : 'status-green'"
              >{{ adminDetail === "intent" ? "待跟进" : "演示数据" }}</span
            >
          </div>
          <div class="admin-detail-grid">
            <section class="admin-panel admin-form-panel">
              <template v-if="adminDetail === 'product'"
                ><label>商品名称<input value="M-02 协作机械臂" /></label
                ><label
                  >商品分类<select>
                    <option>协作机器人</option>
                    <option>服务机器人</option>
                  </select></label
                ><label
                  >商品简介<textarea>面向轻量装配、教育与实验室场景。</textarea>
                </label>
                <h3>SKU 配置</h3>
                <div class="sku-admin-row">
                  <strong>3kg 负载</strong><span>¥ 28,800</span
                  ><button class="table-action">编辑</button>
                </div>
                <div class="sku-admin-row">
                  <strong>5kg 负载</strong><span>¥ 36,800</span
                  ><button class="table-action">编辑</button>
                </div></template
              ><template v-else-if="adminDetail === 'order'"
                ><div class="admin-detail-summary">
                  <strong>RB20260902001</strong
                  ><span class="status-green">模拟已完成</span>
                </div>
                <div class="detail-info-row">
                  <span>用户</span><span>robot_dev</span>
                </div>
                <div class="detail-info-row">
                  <span>商品</span><span>M-02 协作机械臂 · 5kg 负载</span>
                </div>
                <div class="detail-info-row">
                  <span>金额</span><strong>¥ 28,800 起</strong>
                </div>
                <div class="detail-info-row">
                  <span>支付时间</span><span>2026-09-02 14:21</span>
                </div></template
              ><template v-else
                ><div class="admin-detail-summary">
                  <strong>robot_dev · Rover 巡检平台</strong
                  ><span class="status-blue">待跟进</span>
                </div>
                <label
                  >跟进状态<select>
                    <option>待跟进</option>
                    <option>已联系</option>
                    <option>已完成</option>
                    <option>已取消</option>
                  </select></label
                ><label
                  >跟进记录<textarea
                    placeholder="记录联系时间、咨询内容和下一步计划..."
                  ></textarea></label
                ><label
                  >内部备注<textarea>用户关注视觉导航配置差异。</textarea>
                </label></template
              >
              <div class="admin-form-actions">
                <button class="secondary-button" @click="adminDetail = null">
                  取消</button
                ><button
                  class="primary-button"
                  @click="
                    toast = '演示保存成功';
                    adminDetail = null;
                  "
                >
                  保存
                </button>
              </div>
            </section>
            <aside class="admin-panel">
              <h2>操作说明</h2>
              <p>
                {{
                  adminDetail === "product"
                    ? "商品编辑页后续接入 SPU、SKU、分类和上下架状态。"
                    : adminDetail === "order"
                      ? "订单状态由支付结果驱动，物流信息当前不在项目范围内。"
                      : "跟进记录只对管理员可见，用户侧仅看到意愿状态。"
                }}
              </p>
            </aside>
          </div>
        </div>
        <div v-else class="admin-content">
          <div class="admin-page-heading compact-admin-heading">
            <div>
              <p class="eyebrow">
                {{
                  adminTab === "products"
                    ? "PRODUCT CATALOG"
                    : adminTab === "orders"
                      ? "ORDER CENTER"
                      : "PURCHASE INTEREST"
                }}
              </p>
              <h1>
                {{
                  adminTab === "products"
                    ? "商品管理"
                    : adminTab === "orders"
                      ? "订单管理"
                      : "购买意愿跟进"
                }}
              </h1>
              <p>
                {{
                  adminTab === "products"
                    ? "管理 SPU、SKU 和商品展示状态。"
                    : adminTab === "orders"
                      ? "查看模拟订单和支付状态。"
                      : "记录用户关注，推进产品咨询。"
                }}
              </p>
            </div>
            <button
              class="primary-button"
              @click="
                toast =
                  adminTab === 'products'
                    ? '商品编辑表单将在下一步补充'
                    : '这是演示操作'
              "
            >
              {{ adminTab === "products" ? "新增商品" : "导出数据" }}
              <span>＋</span>
            </button>
          </div>
          <div class="admin-filter">
            <input placeholder="搜索名称、订单号或用户" /><select>
              <option>全部状态</option>
              <option>已完成</option>
              <option>待跟进</option>
              <option>已取消</option></select
            ><button class="secondary-button">筛选</button>
          </div>
          <section class="admin-panel admin-full-panel">
            <div class="admin-table">
              <div class="admin-table-head">
                <span>{{
                  adminTab === "products"
                    ? "商品名称"
                    : adminTab === "orders"
                      ? "订单号"
                      : "用户 / 意愿"
                }}</span
                ><span>{{
                  adminTab === "products" ? "分类 / SKU" : "关联内容"
                }}</span
                ><span>状态</span><span>操作</span>
              </div>
              <div
                v-for="(row, index) in adminTab === 'products'
                  ? [
                      'Astra 家庭服务机器人',
                      'M-02 协作机械臂',
                      'Rover 巡检平台',
                      'Vision Kit 视觉套件',
                    ]
                  : adminTab === 'orders'
                    ? ['RB20260902001', 'RB20260828002', 'RB20260825003']
                    : [
                        'robot_dev · Rover 巡检平台',
                        'mika · Astra 家庭服务机器人',
                        'zoe · Vision Kit 视觉套件',
                      ]"
                :key="row"
                class="admin-table-row"
              >
                <strong>{{ row }}</strong
                ><span>{{
                  adminTab === "products"
                    ? [
                        "服务机器人 · 2 个 SKU",
                        "协作机器人 · 2 个 SKU",
                        "移动机器人 · 2 个 SKU",
                        "开发套件 · 2 个 SKU",
                      ][index]
                    : adminTab === "orders"
                      ? "模拟订单 · 2026-09-02"
                      : "关注配置 · 最近更新"
                }}</span
                ><em
                  :class="
                    index === 2 && adminTab === 'intents'
                      ? 'status-blue'
                      : 'status-green'
                  "
                  >{{
                    index === 2 && adminTab === "intents"
                      ? "待跟进"
                      : adminTab === "products"
                        ? "上架中"
                        : "已完成"
                  }}</em
                ><button
                  class="table-action"
                  @click="
                    openAdminDetail(
                      adminTab === 'products'
                        ? 'product'
                        : adminTab === 'orders'
                          ? 'order'
                          : 'intent',
                    )
                  "
                >
                  查看详情
                </button>
              </div>
            </div>
          </section>
        </div>
      </section>
    </main>

    <main v-else-if="screen === 'home'">
      <section class="hero section-frame">
        <div class="hero-copy">
          <p class="eyebrow">
            <span class="eyebrow-dot"></span> ROBOTICS, MADE OPEN
          </p>
          <h1>探索机器人技术，<br /><span>把想法变成现实。</span></h1>
          <p class="hero-lede">
            发现真实的机器人产品与开发经验，在一个开放平台里连接灵感、工具与实践。
          </p>
          <div class="hero-actions">
            <button class="primary-button" @click="navigate('商城')">
              浏览机器人 <span>↗</span>
            </button>
            <button class="text-button" @click="navigate('技术社区')">
              进入动态广场 <span>→</span>
            </button>
          </div>
          <div class="hero-proof">
            <span class="proof-line"></span><span>产品 · 项目 · 技术社区</span>
          </div>
        </div>
        <div class="hero-art" aria-label="机器人主视觉示意">
          <div class="orbit orbit-one"></div>
          <div class="orbit orbit-two"></div>
          <div class="robot-card">
            <div class="robot-card-top">
              <span>MODEL / R-01</span><span class="live-dot">LIVE</span>
            </div>
            <div class="robot-head">
              <span class="eye left"></span><span class="eye right"></span
              ><span class="head-glow"></span>
            </div>
            <div class="robot-body">
              <span class="body-core"></span><span class="body-line one"></span
              ><span class="body-line two"></span>
            </div>
            <div class="robot-base">
              <span></span><span></span><span></span>
            </div>
            <div class="signal signal-a">01 / PERCEPTION</div>
            <div class="signal signal-b">02 / MOTION</div>
          </div>
          <div class="art-caption">
            <span class="caption-index">01</span
            ><span>INTELLIGENT<br />MOTION SYSTEM</span>
          </div>
        </div>
      </section>

      <section class="section-frame section-block">
        <div class="section-heading">
          <div>
            <p class="eyebrow">精选产品</p>
            <h2>让机器人真正进入你的场景</h2>
          </div>
          <button class="link-button" @click="navigate('商城')">
            查看全部商品 <span>↗</span>
          </button>
        </div>
        <div v-if="productState === 'normal'" class="product-grid">
          <article
            v-for="product in filteredProducts"
            :key="product.name"
            class="product-card"
            @click="openProduct(product)"
          >
            <div :class="['product-visual', product.accent]">
              <span class="visual-label">{{ product.category }}</span
              ><strong>{{ product.icon }}</strong
              ><span class="visual-grid"></span>
            </div>
            <div class="product-info">
              <div>
                <p class="product-category">{{ product.category }}</p>
                <h3>{{ product.name }}</h3>
                <p>{{ product.description }}</p>
              </div>
              <button class="round-arrow" aria-label="查看商品">↗</button>
            </div>
            <div class="product-meta">
              <span>{{ product.price }}</span
              ><button class="add-button" @click.stop="addToCart">
                加入购物车
              </button>
            </div>
          </article>
        </div>
        <UiStatePanel
          v-else
          :kind="productState"
          :title="
            productState === 'loading'
              ? '正在加载机器人产品'
              : productState === 'error'
                ? '商品加载失败'
                : '没有找到匹配商品'
          "
          :description="
            productState === 'loading'
              ? '正在从机域产品库获取配置，请稍候。'
              : productState === 'error'
                ? '演示网络暂时不可用，可以稍后重试。'
                : '试试搜索 ROS2、机械臂或视觉套件。'
          "
          :action="productState === 'error' ? '重新加载' : undefined"
          @action="query = ''"
        />
      </section>

      <section class="section-frame insight-grid">
        <div class="section-heading compact">
          <div>
            <p class="eyebrow">开发者动态</p>
            <h2>看看大家最近在做什么</h2>
          </div>
          <button class="link-button" @click="navigate('技术社区')">
            动态广场 <span>↗</span>
          </button>
        </div>
        <div class="feed-list">
          <article class="feed-item">
            <div class="avatar avatar-violet">L</div>
            <div class="feed-content">
              <div class="feed-meta">
                <strong>Lin · 项目进展</strong><span>2 小时前</span>
              </div>
              <h3>让机械臂完成第一次颜色识别与目标抓取。</h3>
              <div class="tag-row">
                <span>#OpenCV</span><span>#机械臂</span><span>#项目进展</span>
              </div>
              <div class="feed-stats">
                <span>♡ 24</span><span>◌ 8 条评论</span><span>收藏</span>
              </div>
            </div>
            <div class="feed-thumb thumb-arm"></div>
          </article>
          <article class="feed-item">
            <div class="avatar avatar-orange">Z</div>
            <div class="feed-content">
              <div class="feed-meta">
                <strong>Zoe · 技术求助</strong><span>5 小时前</span>
              </div>
              <h3>ROS2 中如何处理多个传感器消息同步？</h3>
              <div class="tag-row">
                <span>#ROS2</span><span>#传感器</span
                ><span class="solving">待解决</span>
              </div>
              <div class="feed-stats">
                <span>♡ 12</span><span>◌ 6 条评论</span><span>收藏</span>
              </div>
            </div>
            <div class="feed-thumb thumb-sensor"></div>
          </article>
        </div>
      </section>

      <section class="section-frame article-section">
        <div class="section-heading">
          <div>
            <p class="eyebrow">技术论坛</p>
            <h2>把实践沉淀成知识</h2>
          </div>
          <button class="link-button" @click="openCommunity('forum')">
            进入技术论坛 <span>↗</span>
          </button>
        </div>
        <div class="article-grid">
          <article class="article-card featured">
            <div class="article-image image-ros"><span>ROS 2</span></div>
            <div class="article-copy">
              <p class="product-category">软件 · ROS2 · OpenCV</p>
              <h3>ROS2 机械臂视觉抓取实践</h3>
              <p>
                从传感器数据处理到机械臂控制，记录一次完整的机器人视觉项目实践。
              </p>
              <div class="article-meta">阅读 328 · 12 分钟阅读</div>
            </div>
          </article>
          <article class="article-card">
            <div class="article-image image-control"><span>CONTROL</span></div>
            <div class="article-copy">
              <p class="product-category">控制与运动</p>
              <h3>移动机器人底盘选型与运动控制</h3>
              <p>从场景出发，拆解移动底盘的关键参数。</p>
              <div class="article-meta">阅读 156 · 8 分钟阅读</div>
            </div>
          </article>
          <article class="article-card">
            <div class="article-image image-vision"><span>VISION</span></div>
            <div class="article-copy">
              <p class="product-category">计算机视觉</p>
              <h3>让相机真正看懂工作空间</h3>
              <p>机器人视觉系统的光照、标定与识别。</p>
              <div class="article-meta">阅读 92 · 6 分钟阅读</div>
            </div>
          </article>
        </div>
      </section>

      <section class="ai-promo section-frame">
        <div class="ai-orb">
          <span class="ai-orb-ring"></span
          ><span class="ai-orb-face"><i></i><i></i></span>
        </div>
        <div>
          <p class="eyebrow">机域 AI 助手</p>
          <h2>从一个问题开始探索。</h2>
          <p>
            查找机器人、比较配置、理解技术文章，让复杂的机器人世界更容易开始。
          </p>
        </div>
        <button class="primary-button ai-cta" @click="openAi">
          开始咨询 <span>↗</span>
        </button>
      </section>
    </main>

    <main v-else-if="screen === 'shop'" class="section-frame page-shell">
      <div class="page-heading">
        <div>
          <p class="eyebrow">ROBOTICS STORE</p>
          <h1>选择你的机器人工作伙伴</h1>
          <p>从完整配置、应用场景和开发能力出发，找到适合你的设备。</p>
        </div>
        <button class="secondary-button" @click="screen = 'cart'">
          购物车 · {{ cartCount }}
        </button>
      </div>
      <div class="shop-toolbar">
        <strong>全部产品</strong
        ><span>共 {{ filteredProducts.length }} 件演示商品</span
        ><label
          ><select v-model="sort">
            <option>精选推荐</option>
            <option>价格从低到高</option>
            <option>最新上架</option>
          </select></label
        >
      </div>
      <div class="product-grid product-grid-large">
        <article
          v-for="product in filteredProducts"
          :key="product.name"
          class="product-card"
          @click="openProduct(product)"
        >
          <div :class="['product-visual', product.accent]">
            <span class="visual-label">{{ product.category }}</span
            ><strong>{{ product.icon }}</strong
            ><span class="visual-grid"></span>
          </div>
          <div class="product-info">
            <div>
              <p class="product-category">{{ product.category }}</p>
              <h3>{{ product.name }}</h3>
              <p>{{ product.description }}</p>
            </div>
            <button class="round-arrow" aria-label="查看商品">↗</button>
          </div>
          <div class="product-meta">
            <span>{{ product.price }}</span
            ><button class="add-button" @click.stop="openProduct(product)">
              查看配置
            </button>
          </div>
        </article>
      </div>
    </main>

    <main
      v-else-if="screen === 'detail' && selectedProduct"
      class="section-frame page-shell"
    >
      <button class="back-button" @click="screen = 'shop'">
        ← 返回商品列表
      </button>
      <div class="detail-layout">
        <div :class="['detail-visual', selectedProduct.accent]">
          <span>{{ selectedProduct.icon }}</span
          ><small>{{ selectedProduct.category }} / DEMO PRODUCT</small>
        </div>
        <section class="detail-copy">
          <p class="eyebrow">{{ selectedProduct.category }}</p>
          <h1>{{ selectedProduct.name }}</h1>
          <p class="detail-lede">
            {{ selectedProduct.description }}
            适用于学习、实验和机器人项目展示，当前页面为购买流程演示。
          </p>
          <div class="detail-divider"></div>
          <h3>选择配置</h3>
          <div class="sku-options">
            <button
              v-for="sku in selectedProduct.skus"
              :key="sku"
              :class="{ selected: selectedSku === sku }"
              @click="selectedSku = sku"
            >
              {{ sku
              }}<span>{{
                sku === selectedProduct.skus[0] ? "推荐" : "进阶"
              }}</span>
            </button>
          </div>
          <div class="detail-purchase">
            <div>
              <small>演示价格</small
              ><strong>{{ selectedProduct.price }}</strong>
            </div>
            <button class="primary-button" @click="buyProduct">
              加入购物车 <span>→</span>
            </button>
            <button
              class="text-button product-ai-button"
              @click="openProductAi"
            >
              咨询 AI <span>→</span>
            </button>
          </div>
          <p class="demo-note">
            购买不会产生真实扣款，仅用于展示 SKU、订单和模拟支付流程。
          </p>
        </section>
      </div>
    </main>

    <main
      v-else-if="screen === 'community'"
      class="section-frame page-shell community-shell"
    >
      <div class="page-heading">
        <div>
          <p class="eyebrow">ROBOTICS COMMUNITY</p>
          <h1>一起做点真实的机器人</h1>
          <p>记录开发日常，分享项目进展，也把遇到的问题留在讨论里。</p>
        </div>
        <button
          class="primary-button"
          @click="toast = '发布功能将在登录后开放'"
        >
          发布内容 <span>＋</span>
        </button>
      </div>
      <div class="community-tabs">
        <button
          :class="{ selected: communityTab === 'feed' }"
          @click="communityTab = 'feed'"
        >
          动态广场</button
        ><button
          :class="{ selected: communityTab === 'forum' }"
          @click="communityTab = 'forum'"
        >
          技术论坛</button
        ><span>围绕机器人软硬件的开放交流</span>
      </div>
      <div v-if="communityTab === 'feed'" class="community-layout">
        <section class="community-main">
          <article class="publish-box">
            <div class="avatar avatar-violet">R</div>
            <button @click="toast = '登录后可以发布机器人动态'">
              分享你的机器人进展、问题或想法...
            </button>
          </article>
          <article class="community-post" @click="openContent('post')">
            <div class="post-head">
              <div class="avatar avatar-violet">L</div>
              <div>
                <strong>Lin · 项目进展</strong><small>2 小时前 · 公开</small>
              </div>
              <button class="more-button" @click.stop>···</button>
            </div>
            <h2>让机械臂完成第一次颜色识别与目标抓取。</h2>
            <p>
              今天把相机标定、目标识别和末端控制串起来了。虽然抓取成功率还不够稳定，但已经可以看到完整闭环的样子。
            </p>
            <div class="post-media thumb-arm"></div>
            <div class="post-tags">
              <span>#OpenCV</span><span>#机械臂</span><span>#项目进展</span>
            </div>
            <div class="post-actions">
              <button @click.stop>♡ 24</button
              ><button @click.stop>◌ 8 条评论</button
              ><button @click.stop>收藏</button>
            </div>
          </article>
          <article class="community-post" @click="openContent('post')">
            <div class="post-head">
              <div class="avatar avatar-orange">Z</div>
              <div>
                <strong>Zoe · 技术求助</strong><small>5 小时前 · 公开</small>
              </div>
              <button class="more-button" @click.stop>···</button>
            </div>
            <h2>ROS2 中如何处理多个传感器消息同步？</h2>
            <p>
              目前使用 message_filters
              后仍然会出现时间戳偏移，想听听大家在实际项目中的处理方式。
            </p>
            <div class="post-tags">
              <span>#ROS2</span><span>#传感器</span
              ><span class="solving">待解决</span>
            </div>
            <div class="post-actions">
              <button @click.stop>♡ 12</button
              ><button @click.stop>◌ 6 条评论</button
              ><button @click.stop>收藏</button>
            </div>
          </article>
        </section>
        <aside class="community-side">
          <div class="side-card">
            <h3>社区分类</h3>
            <button>硬件实践 <span>36</span></button
            ><button>软件与 ROS2 <span>52</span></button
            ><button>算法与视觉 <span>41</span></button
            ><button>项目展示 <span>28</span></button>
          </div>
          <div class="side-card">
            <h3>热门标签</h3>
            <div class="post-tags">
              <span>#ROS2</span><span>#计算机视觉</span><span>#机械臂</span
              ><span>#导航</span>
            </div>
          </div>
        </aside>
      </div>
      <div v-else class="forum-layout">
        <section class="forum-list">
          <div class="forum-toolbar">
            <strong>技术文章</strong
            ><button class="secondary-button">最新发布 ▾</button>
          </div>
          <article class="forum-row" @click="openContent('article')">
            <div>
              <p class="product-category">软件 · ROS2 · OpenCV</p>
              <h2>ROS2 机械臂视觉抓取实践</h2>
              <p>
                从传感器数据处理到机械臂控制，记录一次完整的机器人视觉项目实践。
              </p>
              <div class="forum-meta">Lin · 12 分钟阅读 · 328 阅读</div>
            </div>
            <div class="article-image image-ros"><span>ROS 2</span></div>
          </article>
          <article class="forum-row" @click="openContent('article')">
            <div>
              <p class="product-category">控制与运动</p>
              <h2>移动机器人底盘选型与运动控制</h2>
              <p>从应用场景出发，拆解移动底盘的关键参数与控制策略。</p>
              <div class="forum-meta">robot_dev · 8 分钟阅读 · 156 阅读</div>
            </div>
            <div class="article-image image-control"><span>CONTROL</span></div>
          </article>
          <article class="forum-row" @click="openContent('article')">
            <div>
              <p class="product-category">计算机视觉</p>
              <h2>让相机真正看懂工作空间</h2>
              <p>从光照、标定到识别，建立可用于机器人项目的视觉系统。</p>
              <div class="forum-meta">Mika · 6 分钟阅读 · 92 阅读</div>
            </div>
            <div class="article-image image-vision"><span>VISION</span></div>
          </article>
        </section>
        <aside class="community-side">
          <div class="side-card">
            <h3>论坛分类</h3>
            <button>硬件 <span>12</span></button
            ><button>软件 <span>24</span></button
            ><button>算法 <span>18</span></button
            ><button>控制与运动 <span>16</span></button>
          </div>
        </aside>
      </div>
    </main>

    <main
      v-else-if="screen === 'publish-post' || screen === 'publish-article'"
      class="section-frame page-shell publish-shell"
    >
      <div class="page-heading compact-heading">
        <div>
          <button class="back-button" @click="screen = 'profile'">
            ← 返回个人中心
          </button>
          <p class="eyebrow">
            {{
              publishMode === "post"
                ? "NEW COMMUNITY POST"
                : "NEW TECHNICAL ARTICLE"
            }}
          </p>
          <h1>
            {{
              publishMode === "post" ? "分享一条机器人动态" : "沉淀一篇技术文章"
            }}
          </h1>
        </div>
        <button class="secondary-button" @click="screen = 'profile'">
          保存草稿
        </button>
      </div>
      <div class="publish-layout">
        <section class="editor-card">
          <div class="editor-context">
            <span class="context-mark">{{
              publishMode === "post" ? "●" : "▤"
            }}</span>
            <div>
              <strong>{{
                publishMode === "post" ? "动态发布" : "文章发布"
              }}</strong
              ><small>{{
                publishMode === "post"
                  ? "轻量记录，快速交流"
                  : "专业内容，长期沉淀"
              }}</small>
            </div>
          </div>
          <label
            >{{ publishMode === "post" ? "正文" : "文章标题"
            }}<input
              :placeholder="
                publishMode === 'post'
                  ? '例如：今天让机械臂完成了第一次抓取'
                  : '输入技术文章标题'
              " /></label
          ><label
            >{{ publishMode === "post" ? "补充内容" : "文章内容"
            }}<textarea
              :placeholder="
                publishMode === 'post'
                  ? '记录你的开发日常、项目进展或技术问题...'
                  : '支持富文本、图片、动图和代码块...'
              "
            />
          </label>
          <div v-if="publishMode === 'article'" class="editor-tools">
            <button>图片</button><button>动图</button><button>代码块</button
            ><button>引用</button>
          </div>
          <div class="upload-placeholder">
            <span>＋</span>
            <div>
              <strong>{{
                publishMode === "post" ? "添加图片或视频" : "添加文章封面"
              }}</strong
              ><small>{{
                publishMode === "post"
                  ? "最多 9 张图片，或上传 1 个视频（二选一）"
                  : "支持图片、动图和技术配图"
              }}</small>
            </div>
          </div>
          <div class="publish-footer">
            <span>公开发布 · 所有人可见</span
            ><button
              class="primary-button"
              :disabled="isPublishing"
              @click="publishDemo"
            >
              {{
                isPublishing
                  ? "发布中..."
                  : publishMode === "post"
                    ? "发布动态"
                    : "发布文章"
              }}
              <span v-if="!isPublishing">→</span>
            </button>
          </div>
        </section>
        <aside class="publish-side">
          <h3>
            {{ publishMode === "post" ? "动态发布提示" : "文章发布提示" }}
          </h3>
          <p>
            {{
              publishMode === "post"
                ? "动态适合记录开发日常、项目进展、技术演示和问题求助。"
                : "文章适合沉淀完整的实践过程、原理说明和可复用经验。"
            }}
          </p>
          <div class="side-tip">
            <strong>内容主题</strong
            ><span>#机器人硬件　#ROS2　#计算机视觉</span>
          </div>
          <div class="side-tip">
            <strong>可见范围</strong><span>公开 · 登录用户可评论</span>
          </div>
        </aside>
      </div>
    </main>

    <main
      v-else-if="screen === 'orders'"
      class="section-frame page-shell order-history-shell"
    >
      <div class="page-heading">
        <div>
          <button class="back-button" @click="screen = 'profile'">
            ← 返回个人中心
          </button>
          <p class="eyebrow">ORDER HISTORY</p>
          <h1>我的订单</h1>
          <p>查看模拟订单状态和购买意愿跟进信息。</p>
        </div>
        <button class="secondary-button" @click="screen = 'shop'">
          继续选购 →
        </button>
      </div>
      <div class="order-tabs">
        <button class="selected">全部订单 <span>2</span></button
        ><button>待付款 <span>0</span></button
        ><button>已完成 <span>2</span></button>
      </div>
      <div class="history-list">
        <article class="history-item">
          <div class="history-head">
            <strong>订单号：RB20260902001</strong
            ><span class="order-status">模拟已完成</span>
          </div>
          <div class="history-body">
            <div class="order-thumb blue">◒</div>
            <div>
              <h3>M-02 协作机械臂</h3>
              <p>5kg 负载 · 数量 1 · 购买意愿：已提交</p>
            </div>
            <b>¥ 28,800 起</b>
          </div>
          <div class="history-actions">
            <span>下单时间：2026-09-02 14:20</span
            ><button class="link-button" @click="openOrderDetail">
              查看详情 →
            </button>
          </div>
        </article>
        <article class="history-item">
          <div class="history-head">
            <strong>订单号：RB20260828002</strong
            ><span class="order-status">模拟已完成</span>
          </div>
          <div class="history-body">
            <div class="order-thumb orange">◈</div>
            <div>
              <h3>Vision Kit 视觉套件</h3>
              <p>进阶套装 · 数量 1 · 购买意愿：待跟进</p>
            </div>
            <b>¥ 2,999 起</b>
          </div>
          <div class="history-actions">
            <span>下单时间：2026-08-28 09:12</span
            ><button class="link-button" @click="openOrderDetail">
              查看详情 →
            </button>
          </div>
        </article>
      </div>
    </main>

    <main
      v-else-if="screen === 'intent'"
      class="section-frame page-shell intent-shell"
    >
      <div class="page-heading">
        <div>
          <button class="back-button" @click="screen = 'profile'">
            ← 返回个人中心
          </button>
          <p class="eyebrow">PURCHASE INTEREST</p>
          <h1>我的购买意愿</h1>
          <p>这里记录你对产品的关注，方便后续了解配置和演示信息。</p>
        </div>
        <button class="secondary-button" @click="screen = 'shop'">
          浏览商城 →
        </button>
      </div>
      <div class="intent-list">
        <article class="intent-item">
          <div :class="['order-thumb', 'green']">⌁</div>
          <div>
            <h3>Rover 巡检平台</h3>
            <p>关注配置：视觉导航 · 提交时间：2026-09-02</p>
          </div>
          <span class="intent-status">待跟进</span
          ><button class="link-button" @click="openIntentDetail">
            查看详情 →
          </button>
        </article>
        <article class="intent-item">
          <div :class="['order-thumb', 'violet']">✦</div>
          <div>
            <h3>Astra 家庭服务机器人</h3>
            <p>关注配置：专业版 · 提交时间：2026-08-24</p>
          </div>
          <span class="intent-status done">已记录</span
          ><button class="link-button" @click="openIntentDetail">
            查看详情 →
          </button>
        </article>
      </div>
    </main>

    <main
      v-else-if="screen === 'order-detail'"
      class="section-frame page-shell detail-page-shell"
    >
      <button class="back-button" @click="screen = 'orders'">
        ← 返回订单列表
      </button>
      <div class="detail-page-heading">
        <p class="eyebrow">ORDER DETAIL</p>
        <h1>订单详情</h1>
        <span class="order-status">模拟已完成</span>
      </div>
      <div class="detail-page-grid">
        <section class="detail-info-card">
          <div class="history-head">
            <strong>订单号：RB20260902001</strong><span>2026-09-02 14:20</span>
          </div>
          <div class="history-body">
            <div class="order-thumb blue">◒</div>
            <div>
              <h3>M-02 协作机械臂</h3>
              <p>配置：5kg 负载 · 数量：1</p>
            </div>
            <b>¥ 28,800 起</b>
          </div>
          <div class="order-timeline">
            <div class="timeline-step done">
              <span>✓</span>
              <div>
                <strong>订单创建</strong><small>2026-09-02 14:20</small>
              </div>
            </div>
            <div class="timeline-step done">
              <span>✓</span>
              <div>
                <strong>模拟支付成功</strong><small>2026-09-02 14:21</small>
              </div>
            </div>
            <div class="timeline-step done">
              <span>✓</span>
              <div><strong>订单完成</strong><small>当前状态</small></div>
            </div>
          </div>
          <div class="detail-info-row">
            <span>订单状态</span><strong>模拟支付已完成</strong>
          </div>
          <div class="detail-info-row">
            <span>配送状态</span><span>本项目暂不涉及真实物流</span>
          </div>
          <div class="detail-info-row">
            <span>购买意愿</span><span>已提交，等待后续跟进</span>
          </div>
        </section>
        <aside class="summary-card">
          <h3>演示说明</h3>
          <p>这是用于展示订单状态流转的模拟详情页。</p>
          <p>不会发生真实扣款，也不会产生真实配送。</p>
          <button class="primary-button full-button" @click="screen = 'intent'">
            查看购买意愿 <span>→</span>
          </button>
        </aside>
      </div>
    </main>

    <main
      v-else-if="screen === 'intent-detail'"
      class="section-frame page-shell detail-page-shell"
    >
      <button class="back-button" @click="screen = 'intent'">
        ← 返回购买意愿
      </button>
      <div class="detail-page-heading">
        <p class="eyebrow">PURCHASE INTEREST DETAIL</p>
        <h1>购买意愿详情</h1>
        <span class="intent-status">待跟进</span>
      </div>
      <div class="detail-page-grid">
        <section class="detail-info-card">
          <div class="intent-product">
            <div class="order-thumb green">⌁</div>
            <div>
              <h3>Rover 巡检平台</h3>
              <p>关注配置：视觉导航</p>
            </div>
          </div>
          <div class="detail-info-row">
            <span>提交时间</span><span>2026-09-02 10:40</span>
          </div>
          <div class="detail-info-row">
            <span>状态</span
            ><strong class="intent-highlight">{{
              intentCancelled ? "已取消" : "待跟进"
            }}</strong>
          </div>
          <div class="detail-info-row">
            <span>备注</span
            ><textarea
              v-if="intentEditing"
              v-model="intentNote"
              class="intent-note-input"
            ></textarea
            ><span v-else>{{ intentNote }}</span>
          </div>
          <div class="intent-detail-actions">
            <button
              v-if="intentEditing"
              class="primary-button"
              @click="saveIntentNote"
            >
              保存备注</button
            ><button
              v-else
              class="secondary-button"
              @click="intentEditing = true"
            >
              修改备注</button
            ><button
              v-if="!intentCancelled"
              class="danger-button"
              @click="cancelIntent"
            >
              取消意愿
            </button>
          </div>
        </section>
        <aside class="summary-card">
          <h3>后续说明</h3>
          <p>企业场景中，这里可以由管理员记录联系进度和产品咨询结果。</p>
          <p>当前仅作为购买意愿展示，不触发真实订单或库存变化。</p>
          <button class="primary-button full-button" @click="screen = 'shop'">
            继续浏览商品 <span>→</span>
          </button>
        </aside>
      </div>
    </main>

    <main v-else-if="screen === 'auth'" class="section-frame auth-shell">
      <section class="auth-card">
        <div class="auth-brand">
          <span class="brand-mark"><span>R</span><i></i><b></b></span
          ><strong>机域</strong>
        </div>
        <p class="eyebrow">WELCOME TO ROBOSPHERE</p>
        <h1>
          {{
            authMode === "login" ? "回到你的机器人工作台" : "创建你的机域账号"
          }}
        </h1>
        <p class="auth-lede">
          {{
            authMode === "login"
              ? "登录后可以发布动态、收藏内容并使用 AI 助手。"
              : "注册后即可参与机器人技术交流。"
          }}
        </p>
        <div class="auth-tabs">
          <button
            :class="{ selected: authMode === 'login' }"
            @click="authMode = 'login'"
          >
            账号登录</button
          ><button
            :class="{ selected: authMode === 'register' }"
            @click="authMode = 'register'"
          >
            邮箱注册
          </button>
        </div>
        <form class="auth-form" @submit.prevent="submitAuth">
          <label v-if="authMode === 'register'"
            >邮箱<input
              type="email"
              placeholder="name@example.com"
              required /></label
          ><label v-if="authMode === 'register'"
            >用户名<input placeholder="例如 robot_dev" required /></label
          ><label v-if="authMode === 'login'"
            >邮箱或用户名<input
              placeholder="请输入邮箱或用户名"
              required /></label
          ><label
            >密码<input
              type="password"
              placeholder="请输入密码（至少 8 位）"
              required /></label
          ><label v-if="authMode === 'register'"
            >邮箱验证码
            <div class="code-field">
              <input placeholder="6 位验证码" /><button type="button">
                获取验证码
              </button>
            </div></label
          ><button class="primary-button full-button" type="submit">
            {{ authMode === "login" ? "登录机域" : "注册并验证邮箱" }}
            <span>→</span>
          </button>
        </form>
        <button
          v-if="authMode === 'login'"
          class="auth-link"
          type="button"
          @click="showForgotPassword"
        >
          忘记密码？
        </button>
        <p v-if="authError" class="auth-error" role="alert">{{ authError }}</p>
        <p class="auth-note">演示原型：不发送真实邮件，不保存真实账号。</p>
      </section>
      <button class="back-button auth-back" @click="screen = 'home'">
        ← 返回首页
      </button>
    </main>

    <main
      v-else-if="screen === 'content-detail'"
      class="section-frame page-shell content-detail-shell"
    >
      <button class="back-button" @click="screen = 'community'">
        ← 返回社区
      </button>
      <div class="content-detail-head">
        <p class="eyebrow">
          {{
            detailKind === "article" ? "TECHNICAL ARTICLE" : "COMMUNITY POST"
          }}
        </p>
        <h1>
          {{
            detailKind === "article"
              ? "ROS2 机械臂视觉抓取实践"
              : "让机械臂完成第一次颜色识别与目标抓取。"
          }}
        </h1>
        <div class="detail-byline">
          <div class="avatar avatar-violet">L</div>
          <span
            >Lin · 2026-09-02 ·
            {{ detailKind === "article" ? "12 分钟阅读" : "公开动态" }}</span
          >
        </div>
      </div>
      <div
        :class="[
          'content-detail-layout',
          { 'post-detail-layout': detailKind === 'post' },
        ]"
      >
        <article class="long-content">
          <div v-if="detailKind === 'article'" class="article-hero image-ros">
            ROS 2 / VISION GRASPING
          </div>
          <div v-else class="post-media thumb-arm"></div>
          <p>
            今天把相机标定、目标识别和末端控制串起来了。虽然抓取成功率还不够稳定，但已经可以看到完整闭环的样子。
          </p>
          <h2>
            {{
              detailKind === "article" ? "从感知到动作的完整链路" : "项目记录"
            }}
          </h2>
          <p>
            对于机器人项目来说，真正困难的往往不是单个模块，而是让传感器、算法和控制在同一个节奏里工作。本文记录这次实践中的思考、调试过程和下一步计划。
          </p>
          <div v-if="detailKind === 'article'" class="code-block">
            camera → perception → planning → motion<br />
            ROS2 topics / services / actions
          </div>
          <p>
            后续会继续补充异常处理、数据记录和可复现的实验环境，让这次实践从一次成功演示变成可以持续迭代的工程。
          </p>
        </article>
        <aside class="comment-panel">
          <h3>评论 · 8</h3>
          <div class="comment-input">
            <input
              placeholder="登录后参与讨论..."
              @focus="screen = 'auth'"
            /><button @click="screen = 'auth'">评论</button>
          </div>
          <div class="comment">
            <div class="avatar avatar-orange">Z</div>
            <div>
              <strong>Zoe</strong>
              <p>这个闭环思路很清晰，期待后续的标定细节。</p>
              <small>1 小时前 · 回复</small>
            </div>
          </div>
          <div class="comment">
            <div class="avatar avatar-violet">M</div>
            <div>
              <strong>Mika</strong>
              <p>可以试试记录不同光照下的识别成功率。</p>
              <small>38 分钟前 · 回复</small>
            </div>
          </div>
        </aside>
      </div>
    </main>

    <main
      v-else-if="screen === 'profile'"
      class="section-frame page-shell profile-shell"
    >
      <div class="profile-cover">
        <div class="profile-avatar">R</div>
        <div>
          <p class="eyebrow">MY WORKBENCH</p>
          <h1>robot_dev</h1>
          <p>机器人视觉 · ROS2 · 全栈实践者</p>
        </div>
        <button class="secondary-button" @click="openPublish('post')">
          发布动态</button
        ><button class="secondary-button" @click="openPublish('article')">
          写技术文章
        </button>
        <button class="profile-logout" @click="logout">退出登录</button>
      </div>
      <div class="profile-layout">
        <aside class="profile-nav">
          <button class="active">个人资料</button
          ><button @click="openContent('post')">我的动态 <span>12</span></button
          ><button @click="openContent('article')">
            我的文章 <span>4</span></button
          ><button @click="toast = '我的评论页面将在后续补充'">我的评论</button
          ><button @click="toast = '我的收藏页面将在后续补充'">我的收藏</button
          ><button @click="screen = 'orders'">我的订单 <span>2</span></button
          ><button @click="screen = 'intent'">我的购买意愿</button
          ><button @click="toast = '账号设置页面将在后续补充'">账号设置</button>
        </aside>
        <section class="profile-content">
          <div class="profile-section">
            <div class="section-heading compact">
              <div>
                <p class="eyebrow">ACTIVITY</p>
                <h2>最近的内容</h2>
              </div>
              <button class="link-button" @click="openCommunity('feed')">
                查看全部 →
              </button>
            </div>
            <article class="profile-content-row">
              <div class="avatar avatar-violet">R</div>
              <div>
                <strong>完成了机械臂颜色识别模块的第一次联调</strong>
                <p>动态 · 2026-09-02 · 24 个赞 · 8 条评论</p>
              </div>
            </article>
            <article class="profile-content-row">
              <div class="article-mini image-ros">ROS 2</div>
              <div>
                <strong>ROS2 机械臂视觉抓取实践</strong>
                <p>技术文章 · 2026-08-28 · 328 次阅读</p>
              </div>
            </article>
          </div>
          <div class="profile-section">
            <div class="section-heading compact">
              <div>
                <p class="eyebrow">ORDERS</p>
                <h2>最近订单</h2>
              </div>
              <button class="link-button" @click="screen = 'orders'">
                订单中心 →
              </button>
            </div>
            <div class="profile-order">
              <span class="order-status">模拟已完成</span
              ><strong>M-02 协作机械臂</strong><span>¥ 28,800 起</span>
            </div>
          </div>
        </section>
      </div>
    </main>

    <main v-else-if="screen === 'cart'" class="section-frame page-shell">
      <div v-if="checkoutStep === 'cart'" class="order-shell">
        <div class="page-heading compact-heading">
          <div>
            <p class="eyebrow">YOUR WORKBENCH</p>
            <h1>购物车</h1>
            <p>确认配置后进入订单演示。</p>
          </div>
          <button class="back-button" @click="screen = 'shop'">
            继续选购 →
          </button>
        </div>
        <div class="order-grid">
          <section class="order-list">
            <article class="order-item">
              <div :class="['order-thumb', selectedProduct?.accent || 'blue']">
                {{ selectedProduct?.icon || "◒" }}
              </div>
              <div>
                <strong>{{
                  selectedProduct?.name || "M-02 协作机械臂"
                }}</strong>
                <p>配置：{{ selectedSku }} · 数量：1</p>
              </div>
              <b>{{ selectedProduct?.price || "¥ 28,800 起" }}</b>
            </article>
            <div class="order-hint">
              这是一个演示购物车。真实项目中这里将支持多商品、多
              SKU、数量修改和删除。
            </div>
          </section>
          <aside class="summary-card">
            <h3>订单摘要</h3>
            <p>
              <span>商品小计</span
              ><b>{{ selectedProduct?.price || "¥ 28,800 起" }}</b>
            </p>
            <p><span>配送</span><span>演示免配送</span></p>
            <div class="summary-total">
              <span>合计</span
              ><strong>{{ selectedProduct?.price || "¥ 28,800 起" }}</strong>
            </div>
            <button class="primary-button full-button" @click="goCheckout">
              提交订单 <span>→</span>
            </button>
          </aside>
        </div>
      </div>
      <div v-else-if="checkoutStep === 'checkout'" class="order-shell">
        <button class="back-button" @click="checkoutStep = 'cart'">
          ← 返回购物车
        </button>
        <div class="checkout-heading">
          <p class="eyebrow">DEMO CHECKOUT</p>
          <h1>确认订单</h1>
          <p>填写演示信息，下一步进入模拟支付。</p>
        </div>
        <div class="checkout-grid">
          <section class="form-card">
            <h3>联系信息</h3>
            <label>收货人<input value="robot_dev" /></label
            ><label>联系邮箱<input value="robot@example.com" /></label
            ><label
              >备注<textarea
                placeholder="例如：希望了解 ROS2 开发支持"
              ></textarea>
            </label>
          </section>
          <aside class="summary-card">
            <h3>确认内容</h3>
            <p>
              <span>{{ selectedProduct?.name || "M-02 协作机械臂" }}</span
              ><b>× 1</b>
            </p>
            <p>
              <span>SKU：{{ selectedSku }}</span>
            </p>
            <div class="summary-total">
              <span>应付金额</span
              ><strong>{{ selectedProduct?.price || "¥ 28,800 起" }}</strong>
            </div>
            <button
              class="primary-button full-button"
              :disabled="isPaying"
              @click="payDemo"
            >
              {{ isPaying ? "支付处理中..." : "进入模拟支付" }}
              <span v-if="!isPaying">→</span>
            </button>
          </aside>
        </div>
      </div>
      <div v-else class="paid-state">
        <div class="paid-mark">✓</div>
        <p class="eyebrow">PAYMENT DEMO COMPLETE</p>
        <h1>订单演示已完成</h1>
        <p>
          本次支付为沙箱模拟，不会产生真实扣款。后续可在这里接入订单详情和购买意愿跟进。
        </p>
        <button class="primary-button" @click="screen = 'shop'">
          返回商城 <span>→</span>
        </button>
      </div>
    </main>

    <button class="floating-ai" aria-label="打开 AI 助手" @click="openAi">
      <span class="floating-pulse"></span><span>R</span>
    </button>
    <div v-if="toast" class="toast" role="status">{{ toast }}</div>

    <div v-if="showAi" class="ai-overlay" @click.self="showAi = false">
      <aside class="ai-panel" aria-label="机域 AI 助手">
        <div class="ai-panel-head">
          <div>
            <p class="eyebrow">机域 AI</p>
            <h2>智能助手</h2>
          </div>
          <button
            class="close-button"
            aria-label="关闭 AI 助手"
            @click="showAi = false"
          >
            ×
          </button>
        </div>
        <div class="ai-status"><span></span> 在线 · 可以开始提问</div>
        <div v-if="aiContext" class="ai-context">
          当前参考商品：<strong>{{ aiContext }}</strong
          ><button type="button" @click="aiContext = ''">×</button>
        </div>
        <div class="chat-messages">
          <div
            v-for="(message, index) in messages"
            :key="index"
            :class="['chat-message', message.role]"
          >
            <span v-if="message.role === 'assistant'" class="mini-avatar"
              >R</span
            >
            <p>{{ message.text }}</p>
          </div>
        </div>
        <div class="quick-prompts">
          <button @click="chatInput = '推荐适合家庭使用的机器人'">
            家庭机器人推荐</button
          ><button @click="chatInput = 'ROS2 学习路线怎么规划？'">
            ROS2 学习路线
          </button>
        </div>
        <form class="chat-form" @submit.prevent="sendMessage">
          <input v-model="chatInput" placeholder="问问机域助手..." /><button
            aria-label="发送"
          >
            ↑
          </button>
        </form>
      </aside>
    </div>
  </div>
</template>
