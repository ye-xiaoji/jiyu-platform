<script setup lang="ts">
import { computed, onMounted, ref, watch } from "vue";
import { useRoute } from "vue-router";
import { useAuthStore } from "../stores/auth";
import { useCartStore } from "../stores/cart";

const props = defineProps<{ bordered?: boolean }>();
const route = useRoute();
const auth = useAuthStore();
const cart = useCartStore();
const menuOpen = ref(false);
const menuButton = ref<HTMLButtonElement | null>(null);
const links = [
  { to: "/", label: "首页", group: "home" },
  { to: "/mall", label: "商城", group: "mall" },
  { to: "/community", label: "技术社区", group: "community" },
  { to: "/forum", label: "技术论坛", group: "forum" },
  { to: "/ai", label: "AI 助手", group: "ai" },
];
const activeGroup = computed(() => {
  const path = route.path;
  if (path === "/") return "home";
  if (path === "/mall" || path.startsWith("/products/")) return "mall";
  if (path === "/community" || path.startsWith("/community/") || path.startsWith("/posts/"))
    return "community";
  if (path === "/forum" || path.startsWith("/forum/") || path.startsWith("/articles/"))
    return "forum";
  if (path === "/ai") return "ai";
  return "";
});
function closeMenu() {
  menuOpen.value = false;
  menuButton.value?.focus();
}
watch(
  () => route.fullPath,
  () => {
    menuOpen.value = false;
  },
);
onMounted(() => {
  void cart.ensureCount();
});
</script>

<template>
  <header
    class="site-header"
    :class="{ bordered: props.bordered, 'menu-open': menuOpen }"
    @keydown.esc="closeMenu"
  >
    <div class="header-inner">
      <RouterLink class="brand" to="/" aria-label="机域首页">
        <span class="brand-mark" aria-hidden="true">R<span></span></span>
        <span class="brand-copy"
          ><strong>机域 <span>JIYU</span></strong
          ><small>ROBOTICS &amp; AI</small></span
        >
      </RouterLink>
      <nav class="site-nav" aria-label="主导航">
        <RouterLink
          v-for="link in links"
          :key="link.to"
          :to="link.to"
          :class="{ active: activeGroup === link.group }"
          :aria-current="activeGroup === link.group ? 'page' : undefined"
          >{{ link.label }}</RouterLink
        >
      </nav>
      <div class="site-actions">
        <RouterLink class="cart-link" to="/cart" aria-label="购物车">
          <svg
            viewBox="0 0 24 24"
            fill="none"
            stroke="currentColor"
            stroke-width="1.6"
            aria-hidden="true"
          >
            <path d="M3 3h2l2.5 12h11L21 7H6" />
            <circle cx="9" cy="20" r="1" />
            <circle cx="18" cy="20" r="1" />
          </svg>
          <span class="cart-label">购物车</span
          ><sup v-if="auth.isAuthenticated" class="cart-badge">{{ cart.count }}</sup>
        </RouterLink>
        <RouterLink v-if="auth.isAuthenticated" class="orders-link" to="/orders">订单</RouterLink>
        <RouterLink
          v-if="auth.isAuthenticated"
          class="me-link"
          to="/me"
          :title="auth.user?.nickname || auth.user?.username"
          >我的</RouterLink
        >
        <RouterLink v-else class="login-link" to="/login"
          >登录 <span aria-hidden="true">↗</span></RouterLink
        >
        <slot name="actions" />
        <button
          ref="menuButton"
          class="menu-toggle"
          type="button"
          :aria-expanded="menuOpen"
          aria-controls="mobile-navigation"
          :aria-label="menuOpen ? '收起导航菜单' : '打开导航菜单'"
          @click="menuOpen = !menuOpen"
        >
          <span></span><span></span>
        </button>
      </div>
    </div>
    <nav v-if="menuOpen" id="mobile-navigation" class="mobile-nav" aria-label="移动端导航">
      <RouterLink
        v-for="link in links"
        :key="link.to"
        :to="link.to"
        :class="{ active: activeGroup === link.group }"
        :aria-current="activeGroup === link.group ? 'page' : undefined"
        >{{ link.label }}<span aria-hidden="true">↗</span></RouterLink
      >
      <RouterLink v-if="auth.isAuthenticated" to="/orders"
        >我的订单<span aria-hidden="true">↗</span></RouterLink
      >
      <RouterLink v-if="auth.isAuthenticated" to="/me"
        >个人中心<span aria-hidden="true">↗</span></RouterLink
      >
    </nav>
  </header>
</template>

<style scoped>
.site-header {
  background: var(--jiyu-color-surface);
  position: relative;
}
.site-header.bordered {
  border-bottom: 1px solid var(--jiyu-color-border);
}
.header-inner {
  width: min(100% - 2rem, var(--jiyu-layout-page-max));
  align-items: center;
  gap: 1rem;
  min-height: 4.75rem;
  margin: 0 auto;
  display: flex;
}
.brand {
  color: var(--jiyu-color-primary-deep);
  flex: none;
  align-items: center;
  gap: 0.7rem;
  text-decoration: none;
  display: inline-flex;
}
.brand-mark {
  color: #fff;
  background: var(--jiyu-color-primary-deep);
  border-radius: 0.6rem;
  place-items: center;
  width: 2.6rem;
  height: 2.6rem;
  font-family: Georgia, serif;
  font-size: 1.8rem;
  line-height: 1;
  display: grid;
  position: relative;
}
.brand-mark > span {
  background: var(--jiyu-color-cyan);
  border-radius: 50%;
  width: 0.35rem;
  height: 0.35rem;
  position: absolute;
  bottom: 0.3rem;
  right: 0.3rem;
}
.brand-copy {
  gap: 0.1rem;
  display: grid;
}
.brand-copy strong {
  letter-spacing: 0.06em;
  font-size: 1.2rem;
}
.brand-copy strong > span {
  letter-spacing: 0.05em;
  margin-left: 0.2rem;
  font-size: 0.75rem;
  font-weight: 500;
}
.brand-copy small {
  color: var(--jiyu-color-muted);
  letter-spacing: 0.1em;
  font-size: 0.65rem;
}
.site-nav {
  display: none;
}
.site-actions {
  align-items: center;
  gap: 0.65rem;
  margin-left: auto;
  display: flex;
}
.site-actions a {
  min-height: 2.75rem;
  color: var(--jiyu-color-primary-deep);
  white-space: nowrap;
  align-items: center;
  gap: 0.4rem;
  font-size: 0.875rem;
  text-decoration: none;
  display: inline-flex;
}
.site-actions a:hover {
  color: var(--jiyu-color-primary);
}
.cart-link {
  justify-content: center;
  min-width: 2.75rem;
}
.cart-link svg {
  width: 1.25rem;
  height: 1.25rem;
}
.cart-label,
.orders-link,
.me-link {
  display: none !important;
}
.site-actions .login-link {
  border-radius: var(--jiyu-radius-control);
  color: var(--jiyu-color-on-dark);
  background: var(--jiyu-color-primary-deep);
  padding: 0 0.8rem;
}
.site-actions .login-link:hover {
  color: #fff;
  background: var(--jiyu-color-primary);
}
.cart-badge {
  border-radius: var(--jiyu-radius-pill);
  color: #fff;
  background: var(--jiyu-color-primary);
  place-items: center;
  min-width: 1.2rem;
  height: 1.2rem;
  padding: 0 0.2rem;
  font-size: 0.75rem;
  display: grid;
}
.menu-toggle {
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-control);
  width: 2.75rem;
  height: 2.75rem;
  color: var(--jiyu-color-primary-deep);
  background: var(--jiyu-color-surface);
  cursor: pointer;
  align-content: center;
  gap: 5px;
  padding: 0.8rem;
  display: grid;
}
.menu-toggle span {
  width: 100%;
  height: 2px;
  transition: transform var(--jiyu-motion-duration-ease);
  background: currentColor;
}
.menu-open .menu-toggle span:first-child {
  transform: translateY(3.5px) rotate(45deg);
}
.menu-open .menu-toggle span:last-child {
  transform: translateY(-3.5px) rotate(-45deg);
}
.mobile-nav {
  border-top: 1px solid var(--jiyu-color-border);
  gap: 0.4rem;
  padding: 0.5rem 1rem 1rem;
  display: grid;
}
.mobile-nav a {
  border-radius: var(--jiyu-radius-control);
  min-height: 2.75rem;
  color: var(--jiyu-color-muted);
  justify-content: space-between;
  align-items: center;
  padding: 0.5rem 0.8rem;
  text-decoration: none;
  display: flex;
}
.mobile-nav a.active,
.mobile-nav a:hover {
  color: var(--jiyu-color-primary-deep);
  background: var(--jiyu-color-surface-soft);
}
@media (width>=640px) {
  .cart-label {
    display: inline !important;
  }
  .site-actions {
    gap: 1rem;
  }
}
@media (width>=1024px) {
  .header-inner {
    width: min(100% - 3rem, var(--jiyu-layout-page-max));
    gap: 2rem;
  }
  .site-nav {
    align-items: center;
    gap: 0.4rem;
    margin-inline: auto;
    display: flex;
  }
  .site-nav a {
    border-radius: var(--jiyu-radius-control);
    min-height: 2.75rem;
    color: var(--jiyu-color-muted);
    transition:
      background var(--jiyu-motion-duration-fast),
      color var(--jiyu-motion-duration-fast);
    justify-content: center;
    align-items: center;
    padding: 0.5rem 0.85rem;
    font-size: 0.9375rem;
    text-decoration: none;
    display: inline-flex;
  }
  .site-nav a:hover {
    color: var(--jiyu-color-primary-deep);
    background: var(--jiyu-color-bg);
  }
  .site-nav a.active {
    color: var(--jiyu-color-primary-deep);
    background: var(--jiyu-color-surface-soft);
    font-weight: 600;
  }
  .orders-link,
  .me-link {
    display: inline-flex !important;
  }
  .menu-toggle,
  .mobile-nav {
    display: none;
  }
}
</style>
