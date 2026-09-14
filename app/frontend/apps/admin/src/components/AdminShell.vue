<script setup lang="ts">
import { computed } from "vue";
import { useRoute, useRouter } from "vue-router";
import { useAuthStore } from "../stores/auth";

defineProps<{ title: string; eyebrow?: string }>();

const route = useRoute();
const router = useRouter();
const auth = useAuthStore();
const orderActive = computed(() => route.path.startsWith("/orders"));
const contentActive = computed(() => route.path.startsWith("/content"));
const productActive = computed(() => route.path.startsWith("/products"));
const intentActive = computed(() => route.path.startsWith("/purchase-intents"));
const userActive = computed(() => route.path.startsWith("/users"));
const aiActive = computed(() => route.path.startsWith("/ai"));

async function signOut() {
  await auth.signOut();
  await router.push("/login");
}
</script>

<template>
  <main class="admin-shell">
    <aside class="sidebar">
      <RouterLink class="brand" to="/">
        <span class="brand-mark">R</span>
        <span><strong>机域后台</strong><small>ROBOTICS CONSOLE</small></span>
      </RouterLink>
      <p class="sidebar-label">工作台</p>
      <RouterLink class="nav-item" to="/" active-class="active">概览</RouterLink>
      <p class="sidebar-label">业务管理</p>
      <RouterLink class="nav-item" :class="{ active: productActive }" to="/products"
        >商品管理</RouterLink
      >
      <RouterLink class="nav-item" :class="{ active: orderActive }" to="/orders"
        >订单管理</RouterLink
      >
      <RouterLink class="nav-item" :class="{ active: intentActive }" to="/purchase-intents"
        >购买意愿</RouterLink
      >
      <p class="sidebar-label">内容与系统</p>
      <RouterLink class="nav-item" :class="{ active: contentActive }" to="/content"
        >内容管理</RouterLink
      >
      <RouterLink class="nav-item" :class="{ active: userActive }" to="/users"
        >用户管理</RouterLink
      >
      <RouterLink class="nav-item" :class="{ active: aiActive }" to="/ai">AI 助手</RouterLink>
      <RouterLink class="nav-item" :class="{ active: route.path.startsWith('/media') }" to="/media">文件管理</RouterLink>
    </aside>
    <section class="admin-main">
      <header>
        <span><small>管理后台 / </small>{{ title }}</span>
        <span class="operator"
          ><strong>{{ auth.user?.nickname || auth.user?.username }}</strong
          ><button @click="signOut">退出后台</button></span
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
  min-height: 100vh;
  display: grid;
  grid-template-columns: 240px minmax(0, 1fr);
  background: var(--jiyu-color-bg);
  color: var(--jiyu-color-ink);
}
.sidebar {
  padding: var(--jiyu-space-lg);
  background: var(--jiyu-color-primary-deep);
  color: var(--jiyu-color-on-dark);
}
.brand {
  display: flex;
  align-items: center;
  gap: var(--jiyu-space-sm);
  margin-bottom: var(--jiyu-space-xl);
  color: inherit;
  text-decoration: none;
}
.brand-mark {
  display: grid;
  width: 38px;
  height: 38px;
  place-items: center;
  border: 1px solid var(--jiyu-color-cyan);
  border-radius: var(--jiyu-radius-sm);
  color: var(--jiyu-color-cyan);
  font-family: Georgia, serif;
  font-size: var(--jiyu-font-headline);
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
.sidebar-label {
  margin: var(--jiyu-space-lg) 0 var(--jiyu-space-xs);
  color: var(--jiyu-color-on-dark-muted);
  font-size: var(--jiyu-font-label);
  letter-spacing: var(--jiyu-letter-label);
}
.nav-item {
  display: block;
  width: 100%;
  padding: var(--jiyu-space-sm) var(--jiyu-space-md);
  border: 0;
  border-radius: var(--jiyu-radius-sm);
  color: var(--jiyu-color-on-dark-muted);
  background: transparent;
  cursor: pointer;
  font: inherit;
  text-align: left;
  text-decoration: none;
}
.nav-item.active {
  color: var(--jiyu-color-primary-deep);
  background: var(--jiyu-color-mint);
  font-weight: var(--jiyu-font-weight-title);
}
.nav-item-muted {
  cursor: not-allowed;
  opacity: 0.7;
}
.admin-main {
  min-width: 0;
}
.admin-main header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  min-height: 76px;
  padding: var(--jiyu-space-md) var(--jiyu-space-xl);
  border-bottom: 1px solid var(--jiyu-color-border);
  background: var(--jiyu-color-surface);
}
.admin-main header small {
  color: var(--jiyu-color-muted);
}
.operator {
  display: flex;
  align-items: center;
  gap: var(--jiyu-space-md);
}
.operator strong {
  color: var(--jiyu-color-primary-deep);
}
.operator button {
  border: 0;
  color: var(--jiyu-color-primary);
  background: transparent;
  cursor: pointer;
  font: inherit;
}
.admin-content {
  padding: var(--jiyu-space-section) var(--jiyu-space-xl);
}
@media (max-width: 760px) {
  .admin-shell {
    grid-template-columns: 1fr;
  }
  .sidebar {
    display: none;
  }
  .admin-main header,
  .admin-content {
    padding-inline: var(--jiyu-space-lg);
  }
}
</style>
