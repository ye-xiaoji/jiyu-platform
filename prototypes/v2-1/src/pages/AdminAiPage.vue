<script setup lang="ts">
import AdminShell from '../components/AdminShell.vue'
import MediaSlot from '../components/MediaSlot.vue'
</script>

<template>
  <AdminShell eyebrow="AI / OBSERVABILITY" title="AI 助手">
    <template #actions><span class="meta">仅展示调用元数据与趋势，不展示聊天正文</span></template>
    <div class="stat-grid">
      <div class="stat-card"><span>累计调用</span><strong>1,284</strong><small>历史累计，不随会话删除减少</small></div>
      <div class="stat-card"><span>现存会话</span><strong>326</strong><small>当前仍保留的会话</small></div>
      <div class="stat-card"><span>成功率</span><strong>96.8%</strong><small>按调用结果统计</small></div>
      <div class="stat-card"><span>Token 总量</span><strong>2.4M</strong><small>输入与输出合计</small></div>
    </div>
    <div class="notice"><strong>统计口径</strong><span>累计调用为历史累计，不随会话删除减少；会话数为当前现存会话。</span></div>
    <section class="panel ai-chart-panel">
      <div class="section-title"><div><h2>调用趋势</h2><p>近 7 日调用次数与成功状态，原型使用静态示意。</p></div><span class="tag">元数据视图</span></div>
      <div class="chart-placeholder"><MediaSlot slot="admin-ai-chart" ratio="16:9" label="AI 统计图表" /><div class="chart-lines"><i style="height: 42%"></i><i style="height: 56%"></i><i style="height: 48%"></i><i style="height: 78%"></i><i style="height: 64%"></i><i style="height: 88%"></i><i style="height: 72%"></i></div><p>周一至周日 · 不含任何 prompt、回答正文或个人隐私字段</p></div>
    </section>
  </AdminShell>
</template>

<style scoped>
.ai-chart-panel { margin-top: 18px; }.ai-chart-panel :deep(.media-slot) { display: none; }.ai-chart-panel .chart-placeholder { min-height: 290px; }
</style>
