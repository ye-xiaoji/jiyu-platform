<script setup lang="ts">
import { ref, computed } from 'vue'
import { RouterLink } from 'vue-router'
import IconSlot from '../components/IconSlot.vue'
import MediaSlot from '../components/MediaSlot.vue'
import { communityPosts } from '../data/fullContent'
const sort = ref('最新')
const sorts = ['最新', '热门', '推荐']
const list = computed(() => sort.value === '热门' ? [...communityPosts].reverse() : communityPosts)
</script>

<template><div class="prototype-page"><div class="page-intro content-width community-intro"><p class="eyebrow">COMMUNITY SQUARE</p><h1>把正在发生的事，<br />分享给同路人。</h1><p>记录一次调试、一个进展，或者一个值得认真回答的问题。</p><RouterLink class="btn btn--primary" to="/community/publish">发布动态 <IconSlot name="arrow" :size="16" /></RouterLink></div><div class="content-width"><div class="community-context"><span>动态广场</span><RouterLink to="/forum">技术论坛</RouterLink></div><div class="toolbar community-toolbar"><div class="toolbar__tools"><button v-for="item in sorts" :key="item" class="tab" :class="{ 'tab--active': sort === item }" @click="sort = item">{{ item }}</button></div><span class="meta">{{ list.length }} 条动态</span></div><div class="community-list"><article v-for="post in list" :key="post.id" class="community-card"><div class="community-card__copy"><span class="tag">{{ post.tag }}</span><h2>{{ post.title }}</h2><p>{{ post.excerpt }}</p><span class="meta">{{ post.meta }}</span><RouterLink class="card-link" :to="`/posts/${post.id}`">进入详情，参与讨论 →</RouterLink></div><MediaSlot :slot="post.media" ratio="4:3" label="动态卡片" /></article></div></div></div></template>

<style scoped>.community-intro { position: relative; }.community-intro .btn { position: absolute; right: 32px; bottom: 30px; }.community-context { display: flex; gap: 22px; padding: 15px 0 3px; border-bottom: 1px solid var(--color-border); }.community-context span, .community-context a { padding-bottom: 12px; color: var(--color-brand-dark); font-size: 13px; font-weight: 800; }.community-context span { border-bottom: 2px solid var(--color-brand); }.community-context a { color: var(--color-muted); }.community-toolbar { margin-top: 15px; }.community-list { display: grid; gap: 15px; }.community-card { display: grid; grid-template-columns: 1fr 210px; gap: 25px; padding: 18px; border: 1px solid var(--color-border); border-radius: var(--radius-card); background: var(--color-surface); box-shadow: var(--shadow-sm); }.community-card h2 { margin: 12px 0 8px; color: var(--color-brand-dark); font-size: 19px; }.community-card p { margin: 0 0 10px; color: var(--color-muted); font-size: 13px; line-height: 1.7; }.community-card :deep(.media-slot) { min-height: 150px; }.card-link { display: block; margin-top: 17px; color: var(--color-brand); font-size: 12px; }
@media (max-width: 650px) { .community-intro .btn { position: static; margin-top: 20px; }.community-card { grid-template-columns: 1fr; }.community-card :deep(.media-slot) { order: -1; } }</style>
