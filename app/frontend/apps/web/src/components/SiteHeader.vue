<script setup lang="ts">
import { computed, onMounted } from "vue";
import { useRoute, useRouter } from "vue-router";
import { useAuthStore } from "../stores/auth";
import { useAiStore } from "../stores/ai";
import { useCartStore } from "../stores/cart";

const props = defineProps<{ bordered?: boolean }>();
const route = useRoute();
const router = useRouter();
const auth = useAuthStore();
const ai = useAiStore();
const cart = useCartStore();
const activeGroup = computed(() => {
  const path = route.path;
  if (path === "/") return "home";
  if (path === "/mall" || path.startsWith("/products/")) return "mall";
  if (path === "/community" || path.startsWith("/community/") || path.startsWith("/posts/")) {
    return "community";
  }
  if (path === "/forum" || path.startsWith("/forum/") || path.startsWith("/articles/")) {
    return "forum";
  }
  return "";
});

function openAi() {
  if (auth.isAuthenticated) ai.openPanel();
  else void router.push("/login");
}

onMounted(() => {
  void cart.ensureCount();
});
</script>

<template>
  <header class="site-header" :class="{ bordered: props.bordered }">
    <RouterLink class="brand" to="/">
      <span class="brand-mark">R</span>
      <span class="brand-copy"
        ><strong>机域</strong><small>ROBOTICS &amp; AI COMMUNITY</small></span
      >
    </RouterLink>
    <nav class="site-nav" aria-label="主导航">
      <RouterLink to="/" :class="{ active: activeGroup === 'home' }">首页</RouterLink>
      <RouterLink to="/mall" :class="{ active: activeGroup === 'mall' }">商城</RouterLink>
      <RouterLink to="/community" :class="{ active: activeGroup === 'community' }"
        >技术社区</RouterLink
      ><RouterLink to="/forum" :class="{ active: activeGroup === 'forum' }">技术论坛</RouterLink><button type="button" @click="openAi">AI 助手</button>
    </nav>
    <div class="site-actions">
      <RouterLink class="cart-link" to="/cart">
        购物车
        <sup v-if="auth.isAuthenticated" class="cart-badge">{{ cart.count }}</sup>
      </RouterLink>
      <RouterLink v-if="auth.isAuthenticated" class="orders-link" to="/orders">订单</RouterLink>
      <span v-if="auth.isAuthenticated" class="site-user" :title="auth.user?.nickname || auth.user?.username">{{ auth.user?.nickname || auth.user?.username }}</span>
      <RouterLink v-if="auth.isAuthenticated" class="me-link" to="/me">我的</RouterLink>
      <slot name="actions" />
    </div>
  </header>
</template>

<style scoped>
.site-header {
  display: flex;
  align-items: center;
  gap: var(--jiyu-space-xl);
  max-width: var(--jiyu-layout-page-max);
  min-height: var(--jiyu-header-height);
  margin: 0 auto;
  padding: var(--jiyu-space-md) var(--jiyu-space-lg);
}
.site-header.bordered {
  border-bottom: 1px solid var(--jiyu-color-border);
  background: var(--jiyu-color-bg);
}
.brand {
  display: inline-flex;
  align-items: center;
  gap: var(--jiyu-space-sm);
  border: 0;
  color: var(--jiyu-color-primary-deep);
  background: transparent;
  cursor: pointer;
  text-align: left;
  text-decoration: none;
}
.brand-mark {
  display: flex;
  width: 42px;
  height: 42px;
  align-items: center;
  justify-content: center;
  border: 1px solid var(--jiyu-color-primary);
  border-radius: var(--jiyu-radius-control);
  color: var(--jiyu-color-primary-deep);
  font-family: Georgia, serif;
  font-size: var(--jiyu-font-headline);
  font-weight: var(--jiyu-font-weight-title);
  transform: rotate(-7deg);
}
.brand-copy {
  display: grid;
  gap: 2px;
}
.brand-copy strong {
  font-size: var(--jiyu-font-title);
  font-weight: var(--jiyu-font-weight-title);
}
.brand-copy small {
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
  letter-spacing: var(--jiyu-letter-label);
}
.site-nav {
  display: flex;
  gap: var(--jiyu-space-lg);
  margin-left: var(--jiyu-space-xl);
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-title);
}
.site-nav a {
  color: inherit;
  text-decoration: none;
}
.site-nav button {
  padding: 0;
  border: 0;
  color: inherit;
  background: transparent;
  cursor: pointer;
  font: inherit;
}
.site-nav a.active {
  color: var(--jiyu-color-primary-deep);
  font-weight: var(--jiyu-font-weight-title);
}
.site-header a:focus-visible,
.site-header button:focus-visible {
  border-radius: var(--jiyu-radius-control);
  box-shadow: var(--jiyu-focus-ring);
}
.site-actions {
  display: flex;
  align-items: center;
  gap: var(--jiyu-space-md);
  margin-left: auto;
  color: var(--jiyu-color-primary-deep);
}
.cart-link {
  position: relative;
  color: var(--jiyu-color-primary-deep);
  text-decoration: none;
}
.cart-badge {
  display: inline-grid;
  min-width: 18px;
  height: 18px;
  margin-left: var(--jiyu-space-xs);
  padding: 0 4px;
  place-items: center;
  border-radius: var(--jiyu-radius-pill);
  color: var(--jiyu-color-surface);
  background: var(--jiyu-color-primary);
  font-size: var(--jiyu-font-label);
  font-weight: var(--jiyu-font-weight-title);
  line-height: 1;
}
@media (max-width: 780px) {
  .site-nav,
  .site-actions {
    display: none;
  }
}
.site-user { max-width: 120px; overflow: hidden; color: var(--jiyu-color-primary-deep); font-size: var(--jiyu-font-label); text-overflow: ellipsis; white-space: nowrap; }
</style>
