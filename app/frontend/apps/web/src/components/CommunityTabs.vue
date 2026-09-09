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
  border-bottom: 1px solid var(--jiyu-color-border);
}
.community-tabs a {
  padding-bottom: var(--jiyu-space-sm);
  border-bottom: 2px solid transparent;
  color: var(--jiyu-color-muted);
  text-decoration: none;
}
.community-tabs a:hover,
.community-tabs a.active {
  border-bottom-color: var(--jiyu-color-primary);
  color: var(--jiyu-color-primary-deep);
  font-weight: var(--jiyu-font-weight-title);
}
</style>
