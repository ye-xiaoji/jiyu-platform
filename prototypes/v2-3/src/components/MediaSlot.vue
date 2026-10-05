<script setup lang="ts">
import { computed, ref } from 'vue'
import manifest from '../assets/placeholders/manifest.json'

const props = withDefaults(defineProps<{ slot: string; ratio?: string; label?: string; src?: string; posterSrc?: string; rounded?: boolean; mediaType?: 'image' | 'video'; duration?: string }>(), { rounded: true })
const slotsOn = new URLSearchParams(window.location.search).get('slots') === '1'
const slotMeta = computed(() => manifest.find((item) => item.slot === props.slot))
const resolvedLabel = computed(() => slotMeta.value?.label ?? props.label ?? '媒体占位')
const resolvedRatio = computed(() => slotMeta.value?.ratio ?? props.ratio ?? '16:9')
const resolvedRecommended = computed(() => slotMeta.value?.recommended ?? '建议尺寸待定')
const resolvedType = computed(() => slotMeta.value?.mediaType ?? props.mediaType ?? 'image')
const resolvedKindLabel = computed(() => {
  if (resolvedType.value === 'video') return props.src ? '视频' : props.posterSrc ? '视频海报' : '视频占位'
  return props.src ? '图片' : '图片占位'
})
const resolvedDuration = computed(() => slotMeta.value?.duration ?? props.duration)
const style = computed(() => ({ aspectRatio: resolvedRatio.value.replace(':', ' / ') }))
const imageLoaded = ref(false)

function markLoaded() {
  imageLoaded.value = true
}
</script>

<template>
  <div class="media-slot" :class="{ 'media-slot--rounded': rounded, 'media-slot--real': src || posterSrc, 'media-slot--loaded': imageLoaded }" :style="style">
    <video v-if="src && resolvedType === 'video'" class="media-slot__image" :src="src" :poster="posterSrc" :aria-label="resolvedLabel" controls @loadeddata="markLoaded" />
    <img v-else-if="posterSrc && resolvedType === 'video'" class="media-slot__image" :src="posterSrc" :alt="`${resolvedLabel}海报`" loading="lazy" @load="markLoaded" />
    <img v-else-if="src" class="media-slot__image" :src="src" :alt="resolvedLabel" loading="lazy" @load="markLoaded" />
    <div v-else class="media-slot__placeholder" :aria-label="`${resolvedType === 'video' ? '视频' : '图片'}占位`">
      <span class="media-slot__orbit media-slot__orbit--one"></span><span class="media-slot__orbit media-slot__orbit--two"></span>
      <span v-if="resolvedType === 'video'" class="media-slot__play" aria-hidden="true">▶</span>
      <span v-if="resolvedType === 'video' && resolvedDuration" class="media-slot__duration">{{ resolvedDuration }}</span>
    </div>
    <span v-if="slotsOn" class="media-slot__label media-slot__label--overlay"><b>{{ resolvedKindLabel }} · {{ resolvedLabel }}</b><small>{{ slot }} · {{ resolvedRatio }} · 建议 {{ resolvedRecommended }}<template v-if="resolvedType === 'video' && resolvedDuration"> · 时长 {{ resolvedDuration }}</template></small></span>
    <span v-if="slotsOn || !src" class="media-slot__badge">{{ slot }}</span>
  </div>
</template>

<style scoped>
.media-slot { position: relative; overflow: hidden; min-height: 140px; background: var(--color-brand-soft); border: 1px solid var(--color-border); }
.media-slot--rounded { border-radius: var(--radius-block); }
.media-slot__placeholder { position: absolute; inset: 0; display: grid; place-items: center; overflow: hidden; background: var(--color-brand-soft); }
.media-slot__placeholder::before { content: ''; position: absolute; width: 68%; height: 160%; border: 1px solid color-mix(in srgb, var(--color-brand) 22%, transparent); border-radius: 50%; transform: rotate(-24deg); }
.media-slot__orbit { position: absolute; display: block; border: 1px solid color-mix(in srgb, var(--color-brand) 24%, transparent); border-radius: 50%; }
.media-slot__orbit--one { width: 44%; aspect-ratio: 1; transform: translate(-22%, 8%); }.media-slot__orbit--two { width: 25%; aspect-ratio: 1; transform: translate(90%, -50%); border-color: color-mix(in srgb, var(--color-brand) 30%, transparent); }
.media-slot__label { position: relative; z-index: 1; display: grid; gap: 7px; text-align: center; color: var(--color-brand-dark); }.media-slot__label b { font-size: 17px; }.media-slot__label small { color: var(--color-brand); font-size: 11px; letter-spacing: .05em; }.media-slot__label--overlay { position: absolute; inset: 0; z-index: 2; place-content: center; padding: 18px; color: #fff; background: rgb(7 31 53 / 72%); pointer-events: none; }.media-slot__label--overlay b { color: #fff; }.media-slot__label--overlay small { color: #d9eef8; }
.media-slot__image { display: block; width: 100%; height: 100%; object-fit: cover; opacity: 0; transition: opacity var(--motion-duration-ease) var(--motion-ease-out); }.media-slot--loaded .media-slot__image { opacity: 1; }.media-slot__play { position: relative; z-index: 1; display: grid; place-items: center; width: 42px; height: 42px; padding-left: 3px; border: 1px solid var(--color-brand); border-radius: 50%; color: #fff; background: var(--color-brand); }.media-slot__duration { position: absolute; right: 10px; bottom: 10px; z-index: 1; padding: 4px 6px; border-radius: 4px; color: #fff; background: var(--color-brand-dark); font-size: 10px; font-variant-numeric: tabular-nums; }.media-slot__badge { position: absolute; z-index: 3; left: 12px; bottom: 12px; padding: 5px 8px; color: var(--color-brand-dark); background: rgb(255 255 255 / 86%); border: 1px solid color-mix(in srgb, var(--color-brand) 18%, transparent); border-radius: 999px; font-size: 10px; letter-spacing: .04em; }
@media (prefers-reduced-motion: reduce) { .media-slot__image { transition: none; opacity: 1; } }
</style>

<style scoped>
/* 2-2d 批次 1：媒体位作为网格/弹性子项时不得把容器的轨道撑破；占位文案改为在槽内换行，而不是把槽撑大。 */
.media-slot { min-width: 0; max-width: 100%; }
.media-slot__label { min-width: 0; max-width: 100%; overflow-wrap: anywhere; }
</style>
