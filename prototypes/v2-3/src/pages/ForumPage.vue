<script setup lang="ts">
import { ref, computed } from 'vue'
import { RouterLink } from 'vue-router'
import IconSlot from '../components/IconSlot.vue'
import MediaSlot from '../components/MediaSlot.vue'
import { articles } from '../data/fullContent'
import { forumCategories, forumDomains, forumEmptyState } from '../data/forumCopy'
import { useListFade } from '../composables/motion'
const category = ref('全部领域')
const search = ref('')
// 领域清单与空态文案集中在 data/forumCopy.ts，空态按情境取词、便于用运行时探针校验。
const categories = forumCategories
const categoryMap: Record<string, string> = { '控制与运动': '运动控制与标定', '计算机视觉': '视觉与感知', 'ROS / ROS2': 'ROS 与工具链' }
const forumCoverMedia: Record<string, string> = {
  'forum-article-cover-1': '/media/forum-article-cover-1.webp',
  'forum-article-cover-2': '/media/forum-article-cover-2.webp',
  'forum-article-cover-3': '/media/forum-article-cover-3.webp',
}
const { phase, tick, switchList } = useListFade()
const list = computed(() => articles.filter((article) => {
  const domain = categoryMap[article.category] ?? article.category
  const inCategory = category.value === '全部领域' || (category.value === '其他' ? !forumDomains.includes(domain) : domain === category.value)
  const keyword = search.value.trim().toLowerCase()
  return inCategory && (!keyword || `${article.title} ${article.excerpt} ${article.category}`.toLowerCase().includes(keyword))
}))
const emptyState = computed(() => forumEmptyState({ search: search.value, category: category.value }))

function changeCategory(value: string) {
  void switchList(() => {
    category.value = value
  })
}

function refreshSearch() {
  void switchList(() => undefined)
}

function clearSearch() {
  void switchList(() => {
    search.value = ''
    category.value = '全部领域'
  })
}
</script>

<template><div class="prototype-page"><div class="page-intro content-width forum-intro"><p class="eyebrow">TECHNICAL FORUM</p><h1>把问题写深，<br />把经验留下。</h1><p>围绕机器人硬件、软件、算法和项目实践的长期讨论，按领域沉淀可复用的方法。</p><RouterLink class="btn btn--primary" to="/forum/publish">写文章 <IconSlot name="edit" :size="16" /></RouterLink></div><div class="content-width"><div class="community-context"><RouterLink to="/community">动态广场</RouterLink><span>技术论坛</span></div><div class="forum-search"><label for="article-search">搜索文章</label><input id="article-search" v-model="search" class="input" placeholder="搜索标题、摘要或领域标签" @input="refreshSearch" /><button v-if="search" class="btn btn--quiet" type="button" @click="clearSearch">清除筛选</button></div><div class="toolbar"><div class="toolbar__tools"><button v-for="item in categories" :key="item" class="tab" :class="{ 'tab--active': category === item, 'tab--all': item === '全部领域' }" type="button" @click="changeCategory(item)">{{ item }}</button></div><span class="meta">{{ list.length }} 篇文章 · 演示内容</span></div><div v-if="!list.length" class="empty-state"><strong>{{ emptyState.title }}</strong><p>{{ emptyState.body }}</p><div class="button-row"><button class="btn btn--quiet" type="button" @click="clearSearch">清除筛选</button><RouterLink class="btn btn--primary" to="/forum/publish">{{ emptyState.action }} <IconSlot name="edit" :size="15" /></RouterLink></div></div><div v-else :key="tick" :class="{ 'motion-list--out': phase === 'out', 'motion-list--enter': phase === 'idle' }" class="article-list"><article v-for="article in list" :key="article.id" class="article-row"><MediaSlot :slot="article.cover" :src="forumCoverMedia[article.cover]" ratio="16:9" label="文章封面" /><div><span class="tag">{{ categoryMap[article.category] ?? article.category }}</span><h2>{{ article.title }}</h2><p>{{ article.excerpt }}</p><span class="meta">{{ article.meta }} · 标签：{{ categoryMap[article.category] ?? article.category }}</span><RouterLink class="card-link" :to="`/articles/${article.id}`">阅读全文 <IconSlot name="arrow" :size="15" /></RouterLink></div></article></div></div></div></template>

<style scoped>.forum-intro { position: relative; }.forum-intro .btn { position: absolute; right: 32px; bottom: 30px; }.community-context { display: flex; gap: 22px; padding: 15px 0 3px; border-bottom: 1px solid var(--color-border); }.community-context span, .community-context a { padding-bottom: 12px; color: var(--color-brand-dark); font-size: 13px; font-weight: 800; }.community-context span { border-bottom: 2px solid var(--color-brand); }.forum-search { display: flex; align-items: end; gap: 10px; max-width: 620px; margin: 20px 0 2px; }.forum-search label { color: var(--color-brand-dark); font-size: 12px; font-weight: 700; }.forum-search .input { min-width: 0; }.article-list { display: grid; gap: 15px; }.article-row { display: grid; grid-template-columns: 250px 1fr; gap: 23px; align-items: center; padding: 16px; border: 1px solid var(--color-border); border-radius: var(--radius-card); background: var(--color-surface); box-shadow: var(--shadow-sm); }.article-row :deep(.media-slot) { min-height: 145px; }.article-row h2 { margin: 12px 0 7px; color: var(--color-brand-dark); font-size: 19px; }.article-row p { margin: 0 0 9px; color: var(--color-muted); font-size: 13px; line-height: 1.6; }.card-link { display: inline-flex; align-items: center; gap: 5px; margin-top: 14px; color: var(--color-brand); font-size: 12px; }
@media (max-width: 650px) { .forum-intro .btn { position: static; margin-top: 20px; }.article-row { grid-template-columns: 1fr; }.article-row :deep(.media-slot) { order: -1; } }</style>
