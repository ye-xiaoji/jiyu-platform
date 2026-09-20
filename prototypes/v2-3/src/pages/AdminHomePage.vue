<script setup lang="ts">
import { RouterLink } from 'vue-router'
import AdminShell from '../components/AdminShell.vue'
import { useCountUp } from '../composables/motion'
const metrics = [{ label: '用户总数', value: '1,284', note: '正常 1,240' }, { label: '待处理订单', value: '18', note: '待付款 / 待发货' }, { label: '内容总数', value: '486', note: '可见 472 · 隐藏 14' }, { label: '购买意愿', value: '32', note: '待跟进 12' }]
const metricValues = metrics.map((metric) => useCountUp(Number(metric.value.replace(',', ''))))
</script>

<template><AdminShell eyebrow="OVERVIEW" title="工作台"><template #actions><span class="meta">最后更新：刚刚</span></template><div class="stat-grid"><div v-for="(metric, index) in metrics" :key="metric.label" class="stat-card"><span>{{ metric.label }}</span><strong>{{ metricValues[index].value.toLocaleString() }}</strong><small>{{ metric.note }}</small></div></div><div class="admin-home-grid"><section class="panel"><div class="section-title"><div><h2>最近订单</h2><p>需要关注的履约动作</p></div><RouterLink class="card-link" to="/admin/orders">查看全部 →</RouterLink></div><div class="list"><div class="list-row" v-for="row in ['JY20260916001 · 待付款','JY20260915007 · 待发货','JY20260914012 · 已完成']" :key="row"><div class="list-row__main"><h3>{{ row }}</h3><p>RoboArm M2 协作机械臂 · 演示数据</p></div><span class="status">查看</span></div></div></section><section class="panel panel--soft"><p class="eyebrow">QUICK ACCESS</p><h2 class="quick-title">把高频动作放在手边</h2><div class="quick-links"><RouterLink to="/admin/products">管理商品 <span>→</span></RouterLink><RouterLink to="/admin/content">处理内容 <span>→</span></RouterLink><RouterLink to="/admin/purchase-intents">跟进意愿 <span>→</span></RouterLink><RouterLink to="/admin/media">清理媒体 <span>→</span></RouterLink></div></section></div></AdminShell></template>

<style scoped>.admin-home-grid { display: grid; grid-template-columns: 1.35fr .65fr; gap: 18px; }.quick-title { margin: 7px 0 20px; color: var(--color-brand-dark); font-size: 20px; }.quick-links { display: grid; gap: 1px; background: var(--color-border); }.quick-links a { display: flex; justify-content: space-between; padding: 14px; color: var(--color-brand-dark); background: var(--color-surface); font-size: 12px; }.quick-links a span { color: var(--color-brand); }
@media (max-width: 760px) { .admin-home-grid { grid-template-columns: 1fr; } }</style>
