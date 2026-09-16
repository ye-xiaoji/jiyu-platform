<script setup lang="ts">
defineProps<{ eyebrow: string; title: string; intro?: string }>()
</script>

<template><header class="page-header"><p class="eyebrow">{{ eyebrow }}</p><h1>{{ title }}</h1><p v-if="intro" class="page-header__intro">{{ intro }}</p><slot /></header></template>

<style scoped>.page-header { padding: 52px clamp(20px, 7vw, 96px) 28px; }.eyebrow { margin: 0 0 12px; color: var(--color-brand); font-size: 12px; font-weight: 800; letter-spacing: .16em; }.page-header h1 { max-width: 720px; margin: 0; color: var(--color-brand-dark); font-size: clamp(32px, 5vw, 58px); line-height: 1.05; letter-spacing: -.04em; }.page-header__intro { max-width: 620px; margin: 18px 0 0; color: var(--color-muted); line-height: 1.7; }</style>
