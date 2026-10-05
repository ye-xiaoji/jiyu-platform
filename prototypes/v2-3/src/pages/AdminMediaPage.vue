<script setup lang="ts">
import { ref } from 'vue'
import AdminShell from '../components/AdminShell.vue'
import MediaSlot from '../components/MediaSlot.vue'
import { adminMediaThumbnails } from '../data/adminMedia'

const type = ref('全部类型')
type AdminMediaRow = {
  slot: string
  name: string
  type: '图片' | '视频'
  mediaType: 'image' | 'video'
  owner: string
  refs: string
  state: string
}
const rows: AdminMediaRow[] = [
  { slot: 'admin-media-thumb-1', name: 'project-hero.png', type: '图片', mediaType: 'image', owner: '演示用户一', refs: '2 个引用', state: '已关联' },
  { slot: 'admin-media-thumb-2', name: 'calibration-demo.mp4', type: '视频', mediaType: 'video', owner: '演示用户二', refs: '1 个引用', state: '已关联' },
  { slot: 'admin-media-thumb-3', name: 'unused-cover.jpg', type: '图片', mediaType: 'image', owner: '演示用户一', refs: '0 个引用', state: '孤立' },
]

function rowSrc(row: AdminMediaRow) {
  return row.mediaType === 'image' ? adminMediaThumbnails[row.slot] : undefined
}

function rowPosterSrc(row: AdminMediaRow) {
  return row.mediaType === 'video' ? adminMediaThumbnails[row.slot] : undefined
}
</script>

<template>
  <AdminShell eyebrow="STORAGE / MEDIA" title="文件管理">
    <template #actions><button class="btn btn--dark" type="button" disabled>清理孤立文件（接口待接入）</button></template>
    <div class="toolbar"><div class="toolbar__tools"><select v-model="type" class="select media-type-select" aria-label="按类型筛选"><option>全部类型</option><option>图片</option><option>视频</option></select><input class="input media-search" placeholder="搜索文件名" aria-label="搜索文件名" /><button class="btn btn--primary" type="button" disabled>筛选（输入即时过滤待接入）</button></div><span class="meta">先预览数量，再执行清理</span></div>
    <div class="media-admin-list">
      <article v-for="row in rows" :key="row.name" class="media-admin-row">
        <MediaSlot :slot="row.slot" :src="rowSrc(row)" :poster-src="rowPosterSrc(row)" ratio="1:1" :label="row.type === '视频' ? '视频 poster' : '后台媒体缩略图'" />
        <div class="media-admin-main"><h2>{{ row.name }}</h2><p>{{ row.type }} · 上传者 {{ row.owner }}</p><span class="meta">{{ row.refs }}</span></div>
        <span class="status" :class="{ 'status--warning': row.state === '孤立', 'status--muted': row.state === '孤立' }">{{ row.state }}</span>
        <div class="button-row"><button class="btn" type="button" disabled>预览（接口待接入）</button><button v-if="row.state === '孤立'" class="btn btn--danger" type="button" disabled>删除（接口待接入）</button><button v-else class="btn btn--quiet" type="button" disabled>查看引用（接口待接入）</button></div>
      </article>
    </div>
  </AdminShell>
</template>

<style scoped>
.media-type-select { width: 130px; min-height: 36px; }.media-search { width: 200px; min-height: 36px; }.media-admin-list { display: grid; gap: 1px; overflow: hidden; border: 1px solid var(--color-border); border-radius: var(--radius-card); background: var(--color-border); }.media-admin-row { display: grid; grid-template-columns: 92px 1fr auto auto; gap: 18px; align-items: center; padding: 14px; background: var(--color-surface); }.media-admin-row :deep(.media-slot) { min-height: 78px; border-radius: 7px; }.media-admin-row :deep(.media-slot__badge) { display: none; }.media-admin-main h2 { margin: 0 0 6px; color: var(--color-brand-dark); font-size: 14px; }.media-admin-main p { margin: 0 0 8px; color: var(--color-muted); font-size: 12px; }.media-admin-row .btn { min-height: 32px; padding: 0 10px; font-size: 11px; }
@media (max-width: 760px) { .media-admin-row { grid-template-columns: 76px 1fr; }.media-admin-row > .status, .media-admin-row > .button-row { grid-column: 2; justify-self: start; } }
</style>
