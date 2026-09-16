<script setup lang="ts">
import { computed } from 'vue'
import manifest from '../assets/placeholders/manifest.json'

const props = withDefaults(defineProps<{ slot: string; ratio: string; label: string; src?: string; rounded?: boolean }>(), { rounded: true })
const slotsOn = new URLSearchParams(window.location.search).get('slots') === '1'
const slotMeta = computed(() => manifest.find((item) => item.slot === props.slot))
const resolvedLabel = computed(() => slotMeta.value?.label ?? props.label)
const style = computed(() => ({ aspectRatio: props.ratio.replace(':', ' / ') }))
</script>

<template>
  <div class="media-slot" :class="{ 'media-slot--rounded': rounded, 'media-slot--real': src }" :style="style">
    <img v-if="src" class="media-slot__image" :src="src" :alt="resolvedLabel" />
    <div v-else class="media-slot__placeholder" aria-label="图片占位">
      <span class="media-slot__orbit media-slot__orbit--one"></span><span class="media-slot__orbit media-slot__orbit--two"></span>
      <span class="media-slot__label"><b>{{ resolvedLabel }}</b><small>{{ slot }} · {{ ratio }}</small></span>
    </div>
    <span v-if="slotsOn || !src" class="media-slot__badge">{{ slot }}</span>
  </div>
</template>

<style scoped>
.media-slot { position: relative; overflow: hidden; min-height: 140px; background: var(--color-brand-soft); border: 1px solid var(--color-border); }
.media-slot--rounded { border-radius: var(--radius-block); }
.media-slot__placeholder { position: absolute; inset: 0; display: grid; place-items: center; overflow: hidden; background: linear-gradient(135deg, var(--color-brand-soft), #edf2f3 54%, #dceaf0); }
.media-slot__placeholder::before { content: ''; position: absolute; width: 68%; height: 160%; border: 1px solid rgb(48 113 145 / 22%); border-radius: 50%; transform: rotate(-24deg); }
.media-slot__orbit { position: absolute; display: block; border: 1px solid rgb(48 113 145 / 24%); border-radius: 50%; }
.media-slot__orbit--one { width: 44%; aspect-ratio: 1; transform: translate(-22%, 8%); }.media-slot__orbit--two { width: 25%; aspect-ratio: 1; transform: translate(90%, -50%); border-color: rgb(115 82 173 / 30%); }
.media-slot__label { position: relative; z-index: 1; display: grid; gap: 7px; text-align: center; color: var(--color-brand-dark); }.media-slot__label b { font-size: 17px; }.media-slot__label small { color: var(--color-brand); font-size: 11px; letter-spacing: .05em; }
.media-slot__image { display: block; width: 100%; height: 100%; object-fit: cover; }.media-slot__badge { position: absolute; left: 12px; bottom: 12px; padding: 5px 8px; color: var(--color-brand-dark); background: rgb(255 255 255 / 86%); border: 1px solid rgb(48 113 145 / 18%); border-radius: 999px; font-size: 10px; letter-spacing: .04em; }
</style>
