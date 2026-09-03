<script setup lang="ts">
defineProps<{
  kind: "empty" | "loading" | "error";
  title: string;
  description: string;
  action?: string;
}>();

defineEmits<{ action: [] }>();
</script>

<template>
  <div :class="['ui-state-panel', `ui-state-${kind}`]" role="status">
    <div class="ui-state-icon" aria-hidden="true">
      <span v-if="kind === 'loading'">···</span>
      <span v-else-if="kind === 'error'">!</span>
      <span v-else>⌁</span>
    </div>
    <strong>{{ title }}</strong>
    <p>{{ description }}</p>
    <button v-if="action" type="button" @click="$emit('action')">
      {{ action }}
    </button>
  </div>
</template>
