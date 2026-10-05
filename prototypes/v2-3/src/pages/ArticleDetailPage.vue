<script setup lang="ts">
import { RouterLink } from 'vue-router'
import IconSlot from '../components/IconSlot.vue'
import MediaSlot from '../components/MediaSlot.vue'
import { articleContentMedia } from '../data/contentMedia'
import { ref } from 'vue'
const saved = ref(false)
</script>

<template><div class="prototype-page"><div class="content-width article-detail-intro"><RouterLink class="back-link" to="/forum">← 返回技术论坛</RouterLink><span class="tag">控制与运动</span><h1>从回差到重复定位：机械臂选型时的三个判断</h1><p>演示创作者 · 2026-09-16 · 6 分钟阅读</p></div><article class="content-width article-body"><MediaSlot slot="article-cover" :src="articleContentMedia['article-cover']" ratio="16:9" label="文章封面" /><p class="lead">一份面向项目早期的选型检查清单：先定义动作，再看精度，最后把维护成本放回决策里。</p><h2>01 / 不要只看重复定位精度</h2><p>参数只有放进真实动作里才有意义。我们把回差、负载和工作范围一起记录，避免单点数字替代整个判断过程。</p><MediaSlot slot="article-inline-1" :src="articleContentMedia['article-inline-1']" ratio="16:9" label="文章正文插图 1" /><h2>02 / 为维护留下空间</h2><p>工程系统的可靠感来自可观察、可替换和可复现。把这些约束写进早期选型，后续迭代会轻松很多。</p><MediaSlot slot="article-inline-2" :src="articleContentMedia['article-inline-2']" ratio="16:9" label="文章正文插图 2" /><div class="article-actions"><button class="btn" type="button" @click="saved = !saved"><IconSlot name="heart" :size="16" /> {{ saved ? '已收藏文章' : '收藏文章' }}</button><button class="btn" type="button" disabled><IconSlot name="comment" :size="16" /> 12 条评论（评论路由待接入）</button><RouterLink class="btn btn--quiet" to="/articles/1/edit">编辑文章</RouterLink></div></article></div></template>

<style scoped>.article-detail-intro { padding-top: 48px; }.back-link { display: inline-block; margin-bottom: 27px; color: var(--color-brand); font-size: 12px; }.article-detail-intro h1 { max-width: 850px; margin: 18px 0 12px; color: var(--color-brand-dark); font-size: clamp(32px, 5vw, 56px); line-height: 1.06; letter-spacing: -.06em; }.article-detail-intro > p { color: var(--color-muted); font-size: 12px; }.article-body { max-width: 900px; padding-top: 26px; padding-bottom: 80px; }.article-body :deep(.media-slot) { min-height: 330px; margin-bottom: 30px; }.article-body p { color: var(--color-muted); line-height: 1.9; }.article-body .lead { color: var(--color-brand-dark); font-size: 17px; }.article-body h2 { margin: 35px 0 12px; color: var(--color-brand-dark); font-size: 24px; }.article-body h2 + p { max-width: 760px; }.article-body .article-actions { display: flex; gap: 9px; margin-top: 35px; padding-top: 20px; border-top: 1px solid var(--color-border); }
</style>
