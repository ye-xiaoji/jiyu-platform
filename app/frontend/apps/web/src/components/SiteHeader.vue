<script setup lang="ts">
const props = defineProps<{ bordered?: boolean }>();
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
      <RouterLink to="/" active-class="active">首页</RouterLink>
      <RouterLink to="/mall" active-class="active">商城</RouterLink>
      <span>技术社区</span><span>AI 助手</span>
    </nav>
    <div class="site-actions"><slot name="actions" /></div>
  </header>
</template>

<style scoped>
.site-header {
  display: flex;
  align-items: center;
  gap: var(--jiyu-space-xl);
  max-width: 1200px;
  min-height: 76px;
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
  border-radius: var(--jiyu-radius-sm);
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
.site-nav a.active {
  color: var(--jiyu-color-primary-deep);
  font-weight: var(--jiyu-font-weight-title);
}
.site-actions {
  display: flex;
  align-items: center;
  gap: var(--jiyu-space-md);
  margin-left: auto;
  color: var(--jiyu-color-primary-deep);
}
@media (max-width: 780px) {
  .site-nav,
  .site-actions {
    display: none;
  }
}
</style>
