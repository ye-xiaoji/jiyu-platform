<script setup lang="ts">
import { ref, computed } from 'vue'
import { RouterLink } from 'vue-router'
import IconSlot from '../components/IconSlot.vue'
import MediaSlot from '../components/MediaSlot.vue'
const sort = ref('最新')
const sorts = ['最新', '热门', '推荐']
const matrixPosts = [
  { id: 'text', shape: '纯文字', tag: '项目复盘', title: '一次把日志、参数与复现步骤整理清楚的实践', excerpt: '没有配图也可以把工程过程写完整：先描述现象，再固定实验条件，最后记录验证结论。', meta: '纯文字卡 · 6 行以内展开', media: [] },
  { id: 'one', shape: '1 图', tag: '日常开发', title: '工作台上的第一次稳定抓取', excerpt: '用一张关键现场图交代环境，让读者快速进入问题上下文。', meta: '1 张图 · 12 个回应', media: ['post-card-1'] },
  { id: 'two', shape: '2 图', tag: '硬件调试', title: '同一机构在两个负载下的差异', excerpt: '两列对照图适合呈现调试前后的变化与观察点。', meta: '2 张图 · 8 个回应', media: ['post-card-1', 'post-card-2'] },
  { id: 'three', shape: '3 图', tag: '视觉标定', title: '从采集到验证的三张关键记录', excerpt: '三列媒体并排，依次展示采集、标定和最终检测结果。', meta: '3 张图 · 15 个回应', media: ['post-card-1', 'post-card-2', 'post-card-3'] },
  { id: 'four', shape: '4 图', tag: '项目复盘', title: '一套装配流程的四个检查点', excerpt: '2×2 布局让复杂流程有节奏地展开，文字仍然保持在卡片主线。', meta: '4 张图 · 21 个回应', media: ['post-card-1', 'post-card-2', 'post-card-3', 'post-card-1'] },
  { id: 'many', shape: '5–9 图', tag: '现场记录', title: '九宫格：一次完整的机器人工作站巡检', excerpt: '多图采用九宫格，末项保留数量角标，适合连续记录现场细节。', meta: '9 张图 · 28 个回应', media: ['post-card-1', 'post-card-2', 'post-card-3', 'post-card-1', 'post-card-2', 'post-card-3', 'post-card-1', 'post-card-2', 'post-card-3'] },
  { id: 'video', shape: '1 视频', tag: '技术演示', title: '看机械臂完成一次低速避障', excerpt: '视频卡展示封面、播放按钮和时长，图片与视频只选一种媒体形态。', meta: '1 个视频 · 00:38 · 19 个回应', media: ['post-video-1'] },
]
const list = computed(() => sort.value === '热门' ? [...matrixPosts].reverse() : sort.value === '推荐' ? [matrixPosts[6], ...matrixPosts.slice(0, 6)] : matrixPosts)
</script>

<template><div class="prototype-page"><div class="page-intro content-width community-intro"><p class="eyebrow">COMMUNITY SQUARE</p><h1>把工程现场，<br />变成可复用的经验。</h1><p>动态广场收集调试记录、进展分享与问题求助；不同媒体数量有不同的阅读节奏。</p><RouterLink class="btn btn--primary" to="/community/publish">发布动态 <IconSlot name="arrow" :size="16" /></RouterLink></div><div class="content-width"><div class="community-context"><span>动态广场</span><RouterLink to="/forum">技术论坛</RouterLink></div><div class="toolbar community-toolbar"><div class="toolbar__tools"><button v-for="item in sorts" :key="item" class="tab" :class="{ 'tab--active': sort === item }" type="button" @click="sort = item">{{ item }}</button></div><span class="meta">{{ list.length }} 条动态 · 7 种卡片示例</span></div><div class="community-list"><article v-for="post in list" :key="post.id" class="community-card" :class="`community-card--${post.id}`"><div class="community-card__copy"><span class="tag">{{ post.shape }} · {{ post.tag }}</span><h2>{{ post.title }}</h2><p>{{ post.excerpt }}</p><span class="meta">{{ post.meta }}</span><RouterLink class="card-link" :to="post.id === 'text' ? '/posts/1' : '/posts/1'">进入详情，参与讨论 →</RouterLink></div><div v-if="post.media.length" class="community-card__media" :class="{ 'community-card__media--grid': post.media.length > 1 }"><MediaSlot v-for="(slot, index) in post.media" :key="`${post.id}-${index}`" :slot="slot" :ratio="post.id === 'video' ? '16:9' : post.media.length === 1 ? '4:3' : '1:1'" label="动态媒体" /></div></article></div></div></div></template>

<style scoped>.community-intro { position: relative; }.community-intro .btn { position: absolute; right: 32px; bottom: 30px; }.community-context { display: flex; gap: 22px; padding: 15px 0 3px; border-bottom: 1px solid var(--color-border); }.community-context span, .community-context a { padding-bottom: 12px; color: var(--color-brand-dark); font-size: 13px; font-weight: 800; }.community-context span { border-bottom: 2px solid var(--color-brand); }.community-context a { color: var(--color-muted); }.community-toolbar { margin-top: 15px; }.community-list { display: grid; gap: 15px; }.community-card { display: grid; grid-template-columns: minmax(0, 1fr) 260px; gap: 25px; padding: 18px; border: 1px solid var(--color-border); border-radius: var(--radius-card); background: var(--color-surface); box-shadow: var(--shadow-sm); }.community-card--text { grid-template-columns: 1fr; }.community-card h2 { margin: 12px 0 8px; color: var(--color-brand-dark); font-size: 19px; }.community-card p { margin: 0 0 10px; color: var(--color-muted); font-size: 13px; line-height: 1.7; }.community-card__media { display: grid; gap: 8px; }.community-card__media--grid { grid-template-columns: repeat(2, 1fr); }.community-card--three .community-card__media, .community-card--many .community-card__media { grid-template-columns: repeat(3, 1fr); }.community-card--three .community-card__media :deep(.media-slot), .community-card--many .community-card__media :deep(.media-slot) { min-height: 72px; }.community-card--video { grid-template-columns: 1fr; }.community-card--video .community-card__media { max-width: 520px; }.community-card--video .community-card__media :deep(.media-slot) { min-height: 220px; }.card-link { display: block; margin-top: 17px; color: var(--color-brand); font-size: 12px; }
@media (max-width: 650px) { .community-intro .btn { position: static; margin-top: 20px; }.community-card { grid-template-columns: 1fr; }.community-card :deep(.media-slot) { order: -1; } }</style>

<style scoped>
/* 2-2d 批次 1：媒体列的 1fr 轨道必须能被压缩到卡片给它的宽度——占位文案的 min-content 曾把轨道撑破，媒体位因此漫出卡片并互相压叠。 */
.community-card__media { min-width: 0; grid-template-columns: minmax(0, 1fr); }
.community-card__media--grid { grid-template-columns: repeat(2, minmax(0, 1fr)); }
.community-card--three .community-card__media,
.community-card--many .community-card__media { grid-template-columns: repeat(3, minmax(0, 1fr)); }
.community-card__media :deep(.media-slot) { min-width: 0; max-width: 100%; }
/* 网格媒体位只有 80–126px 宽/高，沿用 17px 的占位标题会把文案挤出槽外；这里改成小字号 + 两行截断，截断是设计内的，不是溢出裁切。 */
.community-card__media--grid :deep(.media-slot__label b) { font-size: 12px; }
.community-card__media--grid :deep(.media-slot__label small) { display: -webkit-box; overflow: hidden; font-size: 9px; -webkit-box-orient: vertical; -webkit-line-clamp: 2; }
</style>
