<script setup lang="ts">
defineProps<{ label: string }>();
</script>

<template>
  <div class="media-placeholder" aria-hidden="true">
    <svg viewBox="0 0 48 48" fill="none" stroke="currentColor" stroke-width="1.4">
      <rect x="8" y="8" width="32" height="32" rx="6" />
      <circle cx="19" cy="19" r="3" />
      <path d="m9 33 10-9 8 7 6-5 7 7" />
    </svg>
    <strong>{{ label }}</strong>
    <span>商品图片待补充</span>
  </div>
</template>

<style scoped>
.media-placeholder {
  display: grid;
  justify-items: center;
  gap: 0.5rem;
  padding: 1.5rem;
  color: var(--jiyu-color-muted);
  text-align: center;
}
.media-placeholder svg {
  width: 3rem;
  height: 3rem;
  margin-bottom: 0.25rem;
  color: var(--jiyu-color-primary);
}
.media-placeholder strong {
  color: var(--jiyu-color-primary-deep);
  font-size: 1.125rem;
  font-weight: 600;
}
.media-placeholder span {
  font-size: 0.875rem;
}
</style>
