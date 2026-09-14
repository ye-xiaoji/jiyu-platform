<script setup lang="ts">
import { onMounted, ref } from "vue";
import { ApiError, adminGetAiStats } from "@jiyu/api-client";
import type { AdminAiStatsView } from "@jiyu/shared";
import AdminShell from "../../components/AdminShell.vue";

const stats = ref<AdminAiStatsView | null>(null);
const loading = ref(true);
const error = ref("");

function formatNumber(value: number) {
  return value.toLocaleString("zh-CN");
}

async function load() {
  loading.value = true;
  error.value = "";
  try {
    stats.value = (await adminGetAiStats()).data;
  } catch (cause) {
    error.value = cause instanceof ApiError ? cause.message : "AI 统计加载失败，请重试";
  } finally {
    loading.value = false;
  }
}

onMounted(() => void load());
</script>

<template>
  <AdminShell title="AI 管理" eyebrow="AI ASSISTANT">
    <div class="page-heading"><div><p class="eyebrow">调用统计</p><h1>AI 管理</h1><p>仅展示调用元数据与趋势，不展示任何聊天正文。</p><p>累计调用为历史累计，不随会话删除减少；会话数为当前现存会话。</p><p>额度口径：真正到达模型的调用，成功或失败都计一次；未到达模型的不计。</p></div></div>
    <section v-if="loading" class="state-panel">正在加载 AI 统计…</section>
    <section v-else-if="error" class="state-panel"><p>{{ error }}</p><el-button type="primary" @click="load">重新加载</el-button></section>
    <template v-else-if="stats">
      <section class="metrics">
        <article><span>累计调用</span><strong>{{ formatNumber(stats.callTotal) }}</strong></article>
        <article><span>成功 / 失败</span><strong>{{ stats.successTotal }} / {{ stats.failedTotal }}</strong></article>
        <article><span>会话数</span><strong>{{ formatNumber(stats.sessionTotal) }}</strong></article>
        <article><span>平均耗时</span><strong>{{ stats.averageLatencyMs }} ms</strong></article>
      </section>
      <section class="panels">
        <article class="panel"><h2>用量</h2><p>输入 token：{{ formatNumber(stats.promptTokens) }}</p><p>输出 token：{{ formatNumber(stats.completionTokens) }}</p><p>推理 token：{{ formatNumber(stats.reasoningTokens) }}</p></article>
        <article class="panel"><h2>失败码分布</h2><p v-if="!stats.errorCounts.length" class="muted">暂无失败记录</p><div v-for="item in stats.errorCounts" :key="item.errorCode" class="row"><span>{{ item.errorCode }}</span><strong>{{ item.count }}</strong></div></article>
      </section>
      <section class="panel trend-panel"><h2>近 7 日趋势</h2><div v-if="!stats.trend.length" class="muted">暂无调用记录</div><div v-for="item in stats.trend" :key="item.day" class="trend-row"><span>{{ item.day }}</span><span>调用 {{ item.calls }}</span><span class="success">成功 {{ item.successes }}</span><span class="failure">失败 {{ item.failures }}</span></div></section>
    </template>
  </AdminShell>
</template>

<style scoped>
.page-heading { margin-bottom: var(--jiyu-space-xl); }.eyebrow { margin: 0; color: var(--jiyu-color-primary); font-size: var(--jiyu-font-label); letter-spacing: var(--jiyu-letter-label); }.page-heading h1 { margin: var(--jiyu-space-sm) 0; color: var(--jiyu-color-primary-deep); font-size: var(--jiyu-font-headline); }.page-heading p:last-child { margin: 0; color: var(--jiyu-color-muted); }.metrics, .panels { display: grid; grid-template-columns: repeat(4, 1fr); gap: var(--jiyu-space-md); }.metrics article, .panel { padding: var(--jiyu-space-lg); border: 1px solid var(--jiyu-color-border); border-radius: var(--jiyu-radius-md); background: var(--jiyu-color-surface); }.metrics span, .panel p, .muted { color: var(--jiyu-color-muted); }.metrics strong { display: block; margin-top: var(--jiyu-space-sm); color: var(--jiyu-color-primary-deep); font-size: var(--jiyu-font-title); }.panels { grid-template-columns: repeat(2, 1fr); margin-top: var(--jiyu-space-md); }.panel h2 { margin: 0 0 var(--jiyu-space-md); color: var(--jiyu-color-primary-deep); font-size: var(--jiyu-font-title); }.panel p { margin: var(--jiyu-space-sm) 0; }.row, .trend-row { display: flex; justify-content: space-between; gap: var(--jiyu-space-md); padding: var(--jiyu-space-sm) 0; border-bottom: 1px solid var(--jiyu-color-border); }.trend-panel { margin-top: var(--jiyu-space-md); }.success { color: var(--jiyu-color-success); }.failure { color: var(--jiyu-color-danger); }.state-panel { display: grid; min-height: 280px; place-items: center; gap: var(--jiyu-space-sm); padding: var(--jiyu-space-xl); border: 1px solid var(--jiyu-color-border); border-radius: var(--jiyu-radius-md); background: var(--jiyu-color-surface); text-align: center; }.state-panel p { margin: 0; color: var(--jiyu-color-muted); }
@media (max-width: 800px) { .metrics, .panels { grid-template-columns: 1fr 1fr; } }
</style>
