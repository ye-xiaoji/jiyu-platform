<script setup lang="ts">
import { computed } from "vue";
import { useRoute } from "vue-router";

const route = useRoute();
const dynamicActive = computed(
  () =>
    route.path === "/community" ||
    route.path.startsWith("/community/") ||
    route.path.startsWith("/posts/"),
);
const forumActive = computed(
  () =>
    route.path === "/forum" ||
    route.path.startsWith("/forum/") ||
    route.path.startsWith("/articles/"),
);
</script>

<template>
  <nav class="community-tabs" aria-label="社区内容导航">
    <RouterLink
      to="/community"
      :class="{ active: dynamicActive }"
      :aria-current="dynamicActive ? 'page' : undefined"
      >动态广场</RouterLink
    >
    <RouterLink
      to="/forum"
      :class="{ active: forumActive }"
      :aria-current="forumActive ? 'page' : undefined"
      >技术论坛</RouterLink
    >
  </nav>
</template>

<style scoped>
.community-tabs {
  display: flex;
  gap: var(--jiyu-space-lg);
  margin-bottom: var(--jiyu-space-xl);
  width: max-content;
  padding: 4px;
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-pill);
  background: color-mix(in srgb, var(--jiyu-color-surface) 88%, transparent);
}
.community-tabs a {
  display: inline-flex;
  align-items: center;
  min-height: 40px;
  padding: 0.5rem 1rem;
  border: 0;
  border-radius: var(--jiyu-radius-pill);
  color: var(--jiyu-color-muted);
  text-decoration: none;
}
.community-tabs a:hover,
.community-tabs a.active {
  color: var(--jiyu-color-primary-deep);
  font-weight: var(--jiyu-font-weight-title);
  background: var(--jiyu-color-surface-soft);
}
@media (max-width: 600px) {
  .community-tabs {
    width: 100%;
    gap: 4px;
  }
  .community-tabs a {
    flex: 1;
    justify-content: center;
    padding-inline: 0.75rem;
  }
}
</style>
