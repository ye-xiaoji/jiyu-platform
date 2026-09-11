<script setup lang="ts">
import { onMounted } from "vue";
import { useAuthStore } from "../../stores/auth";
import AdminShell from "../../components/AdminShell.vue";

const auth = useAuthStore();
onMounted(() => void auth.loadMe().catch(() => undefined));
</script>

<template>
  <AdminShell title="工作台" eyebrow="OVERVIEW">
    <div class="dashboard">
      <div class="heading">
        <div>
          <p class="label">OVERVIEW</p>
          <h1>今天的机域工作台</h1>
          <p>欢迎回来，{{ auth.user?.nickname || auth.user?.username }}。这里是你的运营总览。</p>
        </div>
        <span class="date-chip">系统服务在线</span>
      </div>
      <div class="metrics">
        <p class="metrics-note">概览指标未接入：以下卡片暂为占位，不代表实时业务数据。</p>
        <article><span>用户总数</span><strong>—</strong><small>占位，待概览数据接口接入</small></article>
        <article><span>待处理订单</span><strong>—</strong><small>占位，待概览数据接口接入</small></article>
        <article><span>内容动态</span><strong>—</strong><small>占位，待概览数据接口接入</small></article>
      </div>
      <section class="empty-panel">
        <p class="label">NEXT STEP</p>
        <h2>未交付模块</h2>
        <p>用户管理与 AI 助手仍在规划中；商品、订单、内容和购买意愿已接入。</p>
      </section>
    </div>
  </AdminShell>
</template>

<style scoped>
.dashboard {
  max-width: 1440px;
  margin: 0 auto;
}
.heading {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: var(--jiyu-space-lg);
}
.heading > div > p:last-child {
  color: var(--jiyu-color-muted);
}
.date-chip {
  padding: var(--jiyu-space-xs) var(--jiyu-space-sm);
  border-radius: var(--jiyu-radius-pill);
  color: var(--jiyu-color-success);
  background: var(--jiyu-color-success-soft);
  font-size: var(--jiyu-font-label);
}
.label {
  margin: 0;
  color: var(--jiyu-color-primary);
  font-size: var(--jiyu-font-label);
  letter-spacing: var(--jiyu-letter-label);
}
h1 {
  margin: var(--jiyu-space-md) 0 var(--jiyu-space-sm);
  color: var(--jiyu-color-primary-deep);
  font-size: var(--jiyu-font-headline);
  letter-spacing: var(--jiyu-letter-headline);
  line-height: var(--jiyu-line-headline);
}
.metrics {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: var(--jiyu-space-md);
  margin-top: var(--jiyu-space-xl);
}
.metrics-note {
  grid-column: 1 / -1;
  margin: 0;
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
}
.metrics article {
  display: grid;
  gap: var(--jiyu-space-xs);
  padding: var(--jiyu-space-lg);
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-md);
  background: var(--jiyu-color-surface);
}
.metrics span,
.metrics small {
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
}
.metrics strong {
  color: var(--jiyu-color-primary-deep);
  font-size: var(--jiyu-font-headline);
}
.empty-panel {
  margin-top: var(--jiyu-space-lg);
  padding: var(--jiyu-space-xl);
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-md);
  background: var(--jiyu-color-surface);
}
.empty-panel h2 {
  margin: var(--jiyu-space-sm) 0;
  color: var(--jiyu-color-primary-deep);
  font-size: var(--jiyu-font-title);
}
.empty-panel p:last-child {
  color: var(--jiyu-color-muted);
}
@media (max-width: 760px) {
  .metrics {
    grid-template-columns: 1fr;
  }
}
</style>
