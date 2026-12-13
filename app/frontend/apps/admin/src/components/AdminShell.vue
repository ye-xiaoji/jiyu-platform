<script setup lang="ts">
import { computed, ref, watch } from "vue";
import { useRoute, useRouter } from "vue-router";
import { useAuthStore } from "../stores/auth";

const props = defineProps<{ title: string; eyebrow?: string }>();

const route = useRoute();
const router = useRouter();
const auth = useAuthStore();
const navOpen = ref(false);
const orderActive = computed(() => route.path.startsWith("/orders"));
const contentActive = computed(() => route.path.startsWith("/content"));
const productActive = computed(() => route.path.startsWith("/products"));
const intentActive = computed(() => route.path.startsWith("/purchase-intents"));
const ticketActive = computed(() => route.path.startsWith("/service-tickets"));
const userActive = computed(() => route.path.startsWith("/users"));
const aiActive = computed(() => route.path.startsWith("/ai"));
const mediaActive = computed(() => route.path.startsWith("/media"));

function closeNav() {
  navOpen.value = false;
}

watch(
  () => route.fullPath,
  () => closeNav(),
);

async function signOut() {
  closeNav();
  await auth.signOut();
  await router.push("/login");
}
</script>

<template>
  <main class="admin-shell">
    <button
      v-if="navOpen"
      class="sidebar-overlay"
      type="button"
      aria-label="关闭管理导航"
      @click="closeNav"
    />
    <aside id="admin-sidebar" class="sidebar" :class="{ open: navOpen }" aria-label="管理端导航">
      <div class="sidebar-head">
        <RouterLink class="brand" to="/" @click="closeNav">
          <span class="brand-mark">R</span>
          <span><strong>机域后台</strong><small>ROBOTICS CONSOLE</small></span>
        </RouterLink>
        <button class="sidebar-close" type="button" @click="closeNav">收起</button>
      </div>
      <nav class="sidebar-nav">
        <p class="sidebar-label">工作台</p>
        <RouterLink class="nav-item" to="/" active-class="active" @click="closeNav"
          >概览</RouterLink
        >
        <p class="sidebar-label">业务管理</p>
        <RouterLink
          class="nav-item"
          :class="{ active: productActive }"
          to="/products"
          @click="closeNav"
        >
          商品管理
        </RouterLink>
        <RouterLink
          class="nav-item"
          :class="{ active: orderActive }"
          to="/orders"
          @click="closeNav"
        >
          订单管理
        </RouterLink>
        <RouterLink
          class="nav-item"
          :class="{ active: intentActive }"
          to="/purchase-intents"
          @click="closeNav"
        >
          购买意愿
        </RouterLink>
        <RouterLink
          class="nav-item"
          :class="{ active: ticketActive }"
          to="/service-tickets"
          @click="closeNav"
        >
          售后工单
        </RouterLink>
        <p class="sidebar-label">内容与系统</p>
        <RouterLink
          class="nav-item"
          :class="{ active: contentActive }"
          to="/content"
          @click="closeNav"
        >
          内容管理
        </RouterLink>
        <RouterLink class="nav-item" :class="{ active: userActive }" to="/users" @click="closeNav">
          用户管理
        </RouterLink>
        <RouterLink class="nav-item" :class="{ active: aiActive }" to="/ai" @click="closeNav">
          AI 助手
        </RouterLink>
        <RouterLink class="nav-item" :class="{ active: mediaActive }" to="/media" @click="closeNav">
          文件管理
        </RouterLink>
      </nav>
      <p class="sidebar-foot">机域运营后台<br />ROBOTICS &amp; AI COMMUNITY</p>
    </aside>
    <section class="admin-main">
      <header>
        <div class="header-title">
          <button
            class="nav-toggle"
            type="button"
            aria-label="打开管理导航"
            aria-controls="admin-sidebar"
            :aria-expanded="navOpen"
            @click="navOpen = true"
          >
            菜单
          </button>
          <span class="header-copy">
            <small>管理后台 / {{ props.eyebrow || "OPERATIONS" }}</small>
            <strong>{{ props.title }}</strong>
          </span>
        </div>
        <span class="operator"
          ><strong>{{ auth.user?.nickname || auth.user?.username }}</strong
          ><button type="button" @click="signOut">退出后台</button></span
        >
      </header>
      <div class="admin-content">
        <slot />
      </div>
    </section>
  </main>
</template>

<style scoped>
.admin-shell {
  position: relative;
  min-height: 100vh;
  display: grid;
  grid-template-columns: 248px minmax(0, 1fr);
  color: var(--jiyu-color-ink);
  background: var(--jiyu-color-bg);
}
.sidebar {
  position: sticky;
  z-index: 20;
  top: 0;
  height: 100vh;
  overflow-y: auto;
  overscroll-behavior: contain;
  padding: var(--jiyu-space-lg);
  color: var(--jiyu-color-on-dark);
  background:
    radial-gradient(
      circle at 0 0,
      color-mix(in srgb, var(--jiyu-color-cyan) 14%, transparent),
      transparent 18rem
    ),
    var(--jiyu-color-primary-deep);
}
.sidebar-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--jiyu-space-sm);
  margin-bottom: var(--jiyu-space-xl);
}
.brand {
  display: flex;
  align-items: center;
  gap: var(--jiyu-space-sm);
  color: inherit;
  text-decoration: none;
}
.brand-mark {
  display: grid;
  width: 40px;
  height: 40px;
  flex: 0 0 40px;
  place-items: center;
  border: 1px solid var(--jiyu-color-cyan);
  border-radius: var(--jiyu-radius-control);
  color: var(--jiyu-color-cyan);
  font-family: Georgia, serif;
  font-size: var(--jiyu-font-headline);
  transform: rotate(-7deg);
}
.brand strong,
.brand small {
  display: block;
}
.brand strong {
  font-size: var(--jiyu-font-title);
}
.brand small {
  color: var(--jiyu-color-on-dark-muted);
  font-size: var(--jiyu-font-label);
  letter-spacing: var(--jiyu-letter-label);
}
.sidebar-close,
.sidebar-overlay,
.nav-toggle {
  display: none;
}
.sidebar-nav {
  display: grid;
  gap: 2px;
}
.sidebar-foot {
  margin: var(--jiyu-space-xl) var(--jiyu-space-sm) 0;
  padding-top: var(--jiyu-space-lg);
  border-top: 1px solid color-mix(in srgb, var(--jiyu-color-on-dark) 14%, transparent);
  color: var(--jiyu-color-on-dark-muted);
  font-size: var(--jiyu-font-label);
  line-height: 1.7;
  letter-spacing: var(--jiyu-letter-label);
}
.sidebar-label {
  margin: var(--jiyu-space-lg) var(--jiyu-space-sm) var(--jiyu-space-xs);
  color: var(--jiyu-color-on-dark-muted);
  font-size: var(--jiyu-font-label);
  letter-spacing: var(--jiyu-letter-label);
}
.nav-item {
  display: flex;
  min-height: 40px;
  align-items: center;
  padding: 0 var(--jiyu-space-md);
  border-radius: var(--jiyu-radius-control);
  color: var(--jiyu-color-on-dark-muted);
  text-decoration: none;
}
.nav-item:hover,
.nav-item.active {
  color: var(--jiyu-color-primary-deep);
  background: var(--jiyu-color-mint);
  font-weight: var(--jiyu-font-weight-title);
}
.admin-main {
  min-width: 0;
}
.admin-main > header {
  position: sticky;
  z-index: 10;
  top: 0;
  display: flex;
  min-height: 76px;
  align-items: center;
  justify-content: space-between;
  gap: var(--jiyu-space-md);
  padding: var(--jiyu-space-md) var(--jiyu-space-xl);
  border-bottom: 1px solid var(--jiyu-color-border);
  background: color-mix(in srgb, var(--jiyu-color-surface) 96%, transparent);
  backdrop-filter: blur(10px);
}
.header-title {
  display: flex;
  align-items: center;
  gap: var(--jiyu-space-md);
}
.header-copy {
  display: grid;
  gap: 2px;
}
.header-copy strong {
  color: var(--jiyu-color-primary-deep);
  font-size: var(--jiyu-font-title);
}
.admin-main > header small {
  color: var(--jiyu-color-muted);
  font-weight: var(--jiyu-font-weight-regular);
  letter-spacing: var(--jiyu-letter-label);
}
.operator {
  display: flex;
  align-items: center;
  gap: var(--jiyu-space-md);
}
.operator strong {
  max-width: 180px;
  overflow: hidden;
  color: var(--jiyu-color-primary-deep);
  text-overflow: ellipsis;
  white-space: nowrap;
}
.operator button {
  padding: 0;
  border: 0;
  color: var(--jiyu-color-primary);
  background: transparent;
  cursor: pointer;
  font: inherit;
}
.admin-content {
  min-width: 0;
  padding: var(--jiyu-space-section) var(--jiyu-space-xl);
}
@media (max-width: 900px) {
  .admin-shell {
    grid-template-columns: 1fr;
  }
  .sidebar {
    position: fixed;
    top: 0;
    bottom: 0;
    left: 0;
    width: min(86vw, 320px);
    transform: translateX(-105%);
    transition: transform var(--jiyu-motion-duration-ease) var(--jiyu-motion-ease-out);
    box-shadow: 20px 0 60px rgb(10 30 45 / 24%);
  }
  .sidebar.open {
    transform: translateX(0);
  }
  .sidebar-close {
    display: inline-flex;
    align-items: center;
    min-height: var(--jiyu-control-height);
    padding: 0 var(--jiyu-space-sm);
    border: 1px solid color-mix(in srgb, var(--jiyu-color-on-dark) 24%, transparent);
    border-radius: var(--jiyu-radius-control);
    color: var(--jiyu-color-on-dark-muted);
    background: transparent;
    cursor: pointer;
  }
  .sidebar-overlay {
    position: fixed;
    z-index: 15;
    inset: 0;
    display: block;
    border: 0;
    background: rgb(10 30 45 / 35%);
  }
  .nav-toggle {
    display: inline-flex;
    min-height: var(--jiyu-control-height);
    align-items: center;
    padding: 0 var(--jiyu-space-sm);
    border: 1px solid var(--jiyu-color-border-strong);
    border-radius: var(--jiyu-radius-control);
    color: var(--jiyu-color-primary-deep);
    background: var(--jiyu-color-surface);
    cursor: pointer;
    font: inherit;
  }
  .admin-main > header,
  .admin-content {
    padding-inline: var(--jiyu-space-lg);
  }
}
@media (max-width: 560px) {
  .admin-main > header,
  .admin-content {
    padding-inline: var(--jiyu-space-md);
  }
  .operator strong {
    display: none;
  }
  .admin-content {
    padding-top: var(--jiyu-space-xl);
  }
}
@media (prefers-reduced-motion: reduce) {
  .sidebar {
    transition: none;
  }
}
</style>
