<script setup lang="ts">
import { computed, ref } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import MediaSlot from '../components/MediaSlot.vue'
const route = useRoute(); const sent = ref(false)
const editing = computed(() => route.path.includes('/edit'))
</script>

<template><div class="prototype-page"><div class="page-intro content-width"><RouterLink class="back-link" to="/community">← 返回动态广场</RouterLink><p class="eyebrow">{{ editing ? 'EDIT POST' : 'SHARE AN UPDATE' }}</p><h1>{{ editing ? '编辑这条动态' : '发布一条动态' }}</h1><p>用清晰的文字描述你的进展，也可以添加最多 9 个媒体占位。</p></div><div class="content-width publish-layout"><section class="panel"><div class="field"><label for="post-text">正文</label><textarea id="post-text" class="textarea" :value="editing ? '让机械臂在真实工作台上稳定运行' : ''" placeholder="写下项目进展、遇到的问题或值得分享的经验"></textarea></div><div class="field media-field"><span class="field-label">媒体（可选）</span><div class="media-row"><MediaSlot slot="community-publish-media-1" ratio="4:3" label="动态媒体 1" /><MediaSlot slot="community-publish-media-2" ratio="4:3" label="动态媒体 2" /><MediaSlot slot="community-publish-media-3" ratio="4:3" label="动态媒体 3" /></div><small>原型占位：真实应用支持图片/视频 URL 或媒体选择。</small></div><div class="button-row publish-actions"><RouterLink class="btn" to="/community">取消</RouterLink><button class="btn btn--primary" @click="sent = true">{{ sent ? '已保存示意' : editing ? '保存修改' : '发布动态' }}</button></div></section><aside class="panel panel--soft publish-tips"><p class="eyebrow">WRITING GUIDE</p><h2>让内容更容易被回应</h2><ul><li>先说清楚项目背景和当前状态</li><li>把复现步骤写成可执行的顺序</li><li>问题帖可以选择“待解决”状态</li></ul></aside></div></div></template>

<style scoped>.back-link { display: inline-block; margin-bottom: 26px; color: var(--color-brand); font-size: 12px; }.publish-layout { display: grid; grid-template-columns: 1fr 280px; gap: 18px; }.media-field { margin-top: 24px; }.publish-actions { justify-content: end; margin-top: 28px; }.publish-tips h2 { margin: 8px 0 14px; color: var(--color-brand-dark); font-size: 19px; }.publish-tips ul { display: grid; gap: 13px; margin: 0; padding-left: 18px; color: var(--color-muted); font-size: 12px; line-height: 1.6; }
@media (max-width: 750px) { .publish-layout { grid-template-columns: 1fr; } }</style>
