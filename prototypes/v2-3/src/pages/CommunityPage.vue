<script setup lang="ts">
import { ref, computed } from 'vue'
import { RouterLink } from 'vue-router'
import IconSlot from '../components/IconSlot.vue'
import MediaSlot from '../components/MediaSlot.vue'
import { communityPostMedia, communityVideoPoster } from '../data/contentMedia'
import { communityFeed } from '../data/fullContent'
const sort = ref('最新')
const sorts = ['最新', '热门', '推荐']
const matrixPosts = [
  { id: 'text', shape: '纯文字', tag: '日常开发', body: '小机器人今天终于自己把积木夹起来了，过程其实比想的简单。', meta: '纯文字卡 · 6 行以内展开', media: [] },
  ...communityFeed,
  { id: 'many-five', shape: '5–9 图', tag: '现场记录', body: '这周的机械臂调试拆成五张现场图，从接线、装配到上电都留下了记录。', meta: '5 张图 · 18 个回应', media: ['post-card-1', 'post-card-2', 'post-card-3', 'post-card-1', 'post-card-2'] },
  { id: 'many', shape: '5–9 图', tag: '现场记录', body: '周末整理工作台，把散落的小零件和几台小机器人都拍了一遍。', meta: '9 张图 · 28 个回应', media: ['post-card-1', 'post-card-2', 'post-card-3', 'post-card-1', 'post-card-2', 'post-card-3', 'post-card-1', 'post-card-2', 'post-card-3'] },
  { id: 'video', shape: '1 视频', tag: '项目进展', body: '机器狗今天第一次过了小斜坡，录下来看看步态还需不需要改。', meta: '1 个视频占位 · 19 个回应', media: ['post-video-1'] },
]
const list = computed(() => sort.value === '热门' ? [...matrixPosts].reverse() : sort.value === '推荐' ? [matrixPosts[6], ...matrixPosts.slice(0, 6)] : matrixPosts)
</script>

<template><div class="prototype-page"><div class="page-intro content-width community-intro"><p class="eyebrow">COMMUNITY SQUARE</p><h1>大家都在这里，<br />随手记点机器人。</h1><p>看到进度就发进度，遇到问题就问问题。图片、视频和几句话，都能成为下一次排查的线索。</p><RouterLink class="btn btn--primary" to="/community/publish">发一条动态 <IconSlot name="arrow" :size="16" /></RouterLink></div><div class="content-width"><div class="community-context"><span>动态广场</span><RouterLink to="/forum">技术论坛</RouterLink></div><div class="toolbar community-toolbar"><div class="toolbar__tools"><button v-for="item in sorts" :key="item" class="tab" :class="{ 'tab--active': sort === item }" type="button" @click="sort = item">{{ item }}</button></div><span class="meta">{{ list.length }} 条动态 · 7 种卡片示例</span></div><div class="community-list"><article v-for="post in list" :key="post.id" class="community-card" :class="`community-card--${post.id}`"><div class="community-card__copy"><span class="tag">{{ post.shape }} · {{ post.tag }}</span><p class="community-card__body">{{ post.body }}</p><span class="meta">{{ post.meta }}</span><RouterLink class="card-link" :to="post.id === 'text' ? '/posts/1' : '/posts/1'">去看看，参与讨论 →</RouterLink></div><div v-if="post.media.length" class="community-card__media" :class="{ 'community-card__media--grid': post.media.length > 1 }"><MediaSlot v-for="(slot, index) in post.media" :key="`${post.id}-${index}`" :slot="slot" :src="post.id === 'video' ? undefined : communityPostMedia[post.id]?.[index]" :poster-src="post.id === 'video' ? communityVideoPoster : undefined" :ratio="post.id === 'video' ? '16:9' : post.media.length === 1 ? '4:3' : '1:1'" label="动态媒体" /></div></article></div></div></div></template>

<style scoped>.community-intro { position: relative; }.community-intro .btn { position: absolute; right: 32px; bottom: 30px; }.community-context { display: flex; gap: 22px; padding: 15px 0 3px; border-bottom: 1px solid var(--color-border); }.community-context span, .community-context a { padding-bottom: 12px; color: var(--color-brand-dark); font-size: 13px; font-weight: 800; }.community-context span { border-bottom: 2px solid var(--color-brand); }.community-context a { color: var(--color-muted); }.community-toolbar { margin-top: 15px; }.community-list { display: grid; gap: 15px; }.community-card { display: grid; grid-template-columns: minmax(0, 1fr) 260px; gap: 25px; padding: 18px; border: 1px solid var(--color-border); border-radius: var(--radius-card); background: var(--color-surface); box-shadow: var(--shadow-sm); }.community-card--text { grid-template-columns: 1fr; }.community-card__body { margin: 12px 0 10px; color: var(--color-brand-dark); font-size: 16px; font-weight: 700; line-height: 1.65; }.community-card__media { display: grid; gap: 8px; }.community-card__media--grid { grid-template-columns: repeat(2, 1fr); }.community-card--three .community-card__media, .community-card--many-five .community-card__media, .community-card--many .community-card__media { grid-template-columns: repeat(3, 1fr); }.community-card--three .community-card__media :deep(.media-slot), .community-card--many-five .community-card__media :deep(.media-slot), .community-card--many .community-card__media :deep(.media-slot) { min-height: 72px; }.community-card--video { grid-template-columns: 1fr; }.community-card--video .community-card__media { max-width: 520px; }.community-card--video .community-card__media :deep(.media-slot) { min-height: 220px; }.card-link { display: block; margin-top: 17px; color: var(--color-brand); font-size: 12px; }
@media (max-width: 650px) { .community-intro .btn { position: static; margin-top: 20px; }.community-card { grid-template-columns: 1fr; }.community-card :deep(.media-slot) { order: -1; } }</style>

<style scoped>
/* 2-2d 批次 1：媒体列的 1fr 轨道必须能被压缩到卡片给它的宽度——占位文案的 min-content 曾把轨道撑破，媒体位因此漫出卡片并互相压叠。 */
.community-card__media { min-width: 0; grid-template-columns: minmax(0, 1fr); }
.community-card__media--grid { grid-template-columns: repeat(2, minmax(0, 1fr)); }
.community-card--three .community-card__media,
.community-card--many-five .community-card__media,
.community-card--many .community-card__media { grid-template-columns: repeat(3, minmax(0, 1fr)); }
.community-card__media :deep(.media-slot) { min-width: 0; max-width: 100%; }
/* 网格媒体位只有 80–126px 宽/高，沿用 17px 的占位标题会把文案挤出槽外；这里改成小字号 + 两行截断，截断是设计内的，不是溢出裁切。 */
.community-card__media--grid :deep(.media-slot__label b) { font-size: 12px; }
.community-card__media--grid :deep(.media-slot__label small) { display: -webkit-box; overflow: hidden; font-size: 9px; -webkit-box-orient: vertical; -webkit-line-clamp: 2; }
</style>
