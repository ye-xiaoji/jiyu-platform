<script setup lang="ts">
import { computed, onMounted, ref } from "vue";
import { ApiError, adminGetAiStats } from "@jiyu/api-client";
import type { AdminAiStatsView } from "@jiyu/shared";
import AdminShell from "../../components/AdminShell.vue";

const stats = ref<AdminAiStatsView | null>(null);
const loading = ref(true);
const error = ref("");

const maxTrendValue = computed(() => {
  const values = stats.value?.trend.flatMap((item) => [
    item.calls,
    item.successes,
    item.failures,
  ]) ?? [0];
  return Math.max(1, ...values);
});

function formatNumber(value: number) {
  return value.toLocaleString("zh-CN");
}

function trendWidth(value: number) {
  return `${Math.max(0, Math.round((value / maxTrendValue.value) * 100))}%`;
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
    <div class="page-heading">
      <div>
        <p class="eyebrow">调用统计</p>
        <h1>AI 管理</h1>
        <p>仅展示调用元数据与趋势，不展示任何聊天正文。</p>
      </div>
    </div>

    <section v-if="loading" class="state-panel" aria-live="polite">正在加载 AI 统计…</section>
    <section v-else-if="error" class="state-panel">
      <p>{{ error }}</p>
      <el-button type="primary" @click="load">重新加载</el-button>
    </section>
    <template v-else-if="stats">
      <section class="stat-grid">
        <article>
          <span>累计调用</span>
          <strong>{{ formatNumber(stats.callTotal) }}</strong>
          <small>历史累计，不随会话删除减少</small>
        </article>
        <article>
          <span>现存会话</span>
          <strong>{{ formatNumber(stats.sessionTotal) }}</strong>
          <small>当前仍保留的会话</small>
        </article>
        <article>
          <span>成功 / 失败</span>
          <strong
            >{{ formatNumber(stats.successTotal) }} / {{ formatNumber(stats.failedTotal) }}</strong
          >
          <small>按调用结果统计</small>
        </article>
        <article>
          <span>平均 / P95 耗时</span>
          <strong>{{ stats.averageLatencyMs }} / {{ stats.p95LatencyMs }} ms</strong>
          <small>服务端元数据统计</small>
        </article>
      </section>

      <section class="notice">
        <strong>统计口径</strong>
        <span>累计调用为历史累计，不随会话删除减少；会话数为当前现存会话。</span>
        <span>额度口径：真正到达模型的调用，成功或失败都计一次；未到达模型的不计。</span>
      </section>

      <section class="panels">
        <article class="panel">
          <div class="panel-heading">
            <h2>用量</h2>
            <span>Token 元数据</span>
          </div>
          <dl>
            <div>
              <dt>输入 token</dt>
              <dd>{{ formatNumber(stats.promptTokens) }}</dd>
            </div>
            <div>
              <dt>输出 token</dt>
              <dd>{{ formatNumber(stats.completionTokens) }}</dd>
            </div>
            <div>
              <dt>推理 token</dt>
              <dd>{{ formatNumber(stats.reasoningTokens) }}</dd>
            </div>
          </dl>
        </article>

        <article class="panel">
          <div class="panel-heading">
            <h2>失败码分布</h2>
            <span>{{ stats.errorCounts.length }} 类</span>
          </div>
          <p v-if="!stats.errorCounts.length" class="muted">暂无失败记录</p>
          <div v-for="item in stats.errorCounts" :key="item.errorCode" class="row">
            <span>{{ item.errorCode }}</span>
            <strong>{{ item.count }}</strong>
          </div>
        </article>
      </section>

      <section class="panel trend-panel">
        <div class="panel-heading">
          <div>
            <h2>近 7 日趋势</h2>
            <p>使用正式 trend 数组渲染，不引入图表库或外部图片。</p>
          </div>
          <span class="tag">元数据视图</span>
        </div>
        <p v-if="!stats.trend.length" class="muted">暂无调用记录</p>
        <div v-for="item in stats.trend" :key="item.day" class="trend-row">
          <div class="trend-label">
            <strong>{{ item.day }}</strong>
            <span>调用 {{ item.calls }}</span>
          </div>
          <div class="trend-bars">
            <div class="bar-line">
              <span class="bar success-bar" :style="{ width: trendWidth(item.successes) }" />
            </div>
            <div class="bar-line">
              <span class="bar failure-bar" :style="{ width: trendWidth(item.failures) }" />
            </div>
          </div>
          <div class="trend-counts">
            <span class="success">成功 {{ item.successes }}</span>
            <span class="failure">失败 {{ item.failures }}</span>
          </div>
        </div>
      </section>
    </template>
  </AdminShell>
</template>

<style scoped>
.page-heading {
  margin-bottom: var(--jiyu-space-xl);
}
.page-heading h1 {
  margin: var(--jiyu-space-sm) 0;
  color: var(--jiyu-color-primary-deep);
  font-size: var(--jiyu-font-headline);
  line-height: var(--jiyu-line-headline);
}
.page-heading p:last-child {
  margin: 0;
  color: var(--jiyu-color-muted);
}
.stat-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: var(--jiyu-space-md);
}
.stat-grid article,
.panel,
.state-panel {
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-card);
  background: var(--jiyu-color-surface);
}
.stat-grid article {
  display: grid;
  gap: var(--jiyu-space-xs);
  padding: var(--jiyu-space-lg);
}
.stat-grid span,
.stat-grid small,
.panel p,
.muted {
  color: var(--jiyu-color-muted);
}
.stat-grid span,
.stat-grid small {
  font-size: var(--jiyu-font-label);
}
.stat-grid strong {
  color: var(--jiyu-color-primary-deep);
  font-size: var(--jiyu-font-headline);
  line-height: 1.1;
}
.notice {
  display: grid;
  gap: var(--jiyu-space-xs);
  margin-top: var(--jiyu-space-md);
  padding: var(--jiyu-space-md) var(--jiyu-space-lg);
  border: 1px solid var(--jiyu-color-border-strong);
  border-radius: var(--jiyu-radius-control);
  color: var(--jiyu-color-primary-deep);
  background: var(--jiyu-color-surface-soft);
}
.notice span {
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
}
.panels {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--jiyu-space-md);
  margin-top: var(--jiyu-space-md);
}
.panel {
  min-width: 0;
  padding: var(--jiyu-space-lg);
}
.panel-heading {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: var(--jiyu-space-md);
  margin-bottom: var(--jiyu-space-md);
}
.panel-heading h2 {
  margin: 0;
  color: var(--jiyu-color-primary-deep);
  font-size: var(--jiyu-font-title);
}
.panel-heading p {
  margin: var(--jiyu-space-xs) 0 0;
  font-size: var(--jiyu-font-label);
}
.panel-heading > span,
.tag {
  flex: 0 0 auto;
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
}
.tag {
  padding: 2px 8px;
  border-radius: var(--jiyu-radius-pill);
  background: var(--jiyu-color-surface-soft);
}
dl {
  display: grid;
  gap: var(--jiyu-space-sm);
  margin: 0;
}
dl div,
.row,
.trend-counts {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--jiyu-space-md);
}
dt {
  color: var(--jiyu-color-muted);
}
dd {
  margin: 0;
  color: var(--jiyu-color-primary-deep);
  font-weight: var(--jiyu-font-weight-title);
}
.row {
  padding: var(--jiyu-space-sm) 0;
  border-bottom: 1px solid var(--jiyu-color-border);
}
.row:last-child {
  border-bottom: 0;
}
.row strong {
  color: var(--jiyu-color-primary-deep);
}
.trend-panel {
  margin-top: var(--jiyu-space-md);
}
.trend-row {
  display: grid;
  grid-template-columns: 130px minmax(120px, 1fr) 210px;
  align-items: center;
  gap: var(--jiyu-space-lg);
  padding: var(--jiyu-space-sm) 0;
  border-bottom: 1px solid var(--jiyu-color-border);
}
.trend-row:last-child {
  border-bottom: 0;
}
.trend-label,
.trend-counts {
  display: grid;
  gap: var(--jiyu-space-xs);
}
.trend-label strong {
  color: var(--jiyu-color-primary-deep);
}
.trend-label span,
.trend-counts {
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
}
.trend-bars {
  display: grid;
  gap: 5px;
  min-width: 0;
}
.bar-line {
  height: 7px;
  overflow: hidden;
  border-radius: var(--jiyu-radius-pill);
  background: var(--jiyu-color-surface-soft);
}
.bar {
  display: block;
  height: 100%;
  min-width: 0;
  border-radius: var(--jiyu-radius-pill);
}
.success-bar {
  background: var(--jiyu-color-success);
}
.failure-bar {
  background: var(--jiyu-color-danger);
}
.success {
  color: var(--jiyu-color-success);
}
.failure {
  color: var(--jiyu-color-danger);
}
.state-panel {
  display: grid;
  min-height: 280px;
  place-items: center;
  gap: var(--jiyu-space-md);
  padding: var(--jiyu-space-xl);
  text-align: center;
}
.state-panel p {
  margin: 0;
  color: var(--jiyu-color-muted);
}
@media (max-width: 900px) {
  .stat-grid,
  .panels {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .trend-row {
    grid-template-columns: 110px minmax(100px, 1fr);
  }
  .trend-counts {
    grid-column: 2;
    grid-template-columns: repeat(2, max-content);
  }
}
@media (max-width: 560px) {
  .stat-grid,
  .panels {
    grid-template-columns: 1fr;
  }
  .trend-row {
    grid-template-columns: 1fr;
  }
  .trend-counts {
    grid-column: 1;
  }
}
</style>
