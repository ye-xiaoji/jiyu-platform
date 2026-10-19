<script setup lang="ts">
defineProps<{ label: string; compact?: boolean }>();
</script>

<template>
  <div class="loading-region" role="status" aria-live="polite">
    <span class="loading-label">{{ label }}…</span>
    <div class="loading-grid" :class="{ compact }" aria-hidden="true">
      <div v-for="index in 3" :key="index" class="loading-item">
        <div class="loading-media"></div>
        <div class="loading-line"></div>
        <div class="loading-line short"></div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.loading-label {
  display: block;
  margin-bottom: 1rem;
  color: var(--jiyu-color-muted);
  font-size: 0.875rem;
}
.loading-grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr);
  gap: 1.5rem;
}
.loading-item {
  overflow: hidden;
  border-radius: var(--jiyu-radius-card);
  background: var(--jiyu-color-surface);
}
.loading-media {
  aspect-ratio: 4 / 3;
  background: var(--jiyu-color-surface-soft);
}
.loading-line {
  width: 70%;
  height: 0.875rem;
  margin: 1.25rem;
  border-radius: 0.25rem;
  background: var(--jiyu-color-border);
}
.loading-line.short {
  width: 40%;
}
.compact .loading-media {
  aspect-ratio: 3 / 1;
}
@media (min-width: 640px) {
  .loading-grid {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
}
</style>
