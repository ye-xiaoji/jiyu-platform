<script setup lang="ts">
import { onMounted, ref } from "vue";
import { ApiError, adminGetOverview } from "@jiyu/api-client";
import type { AdminOverviewView } from "@jiyu/shared";
import { useAuthStore } from "../../stores/auth";
import AdminShell from "../../components/AdminShell.vue";

const auth = useAuthStore();
const overview = ref<AdminOverviewView | null>(null);
const loading = ref(true);
const error = ref("");

async function loadOverview() {
  loading.value = true;
  error.value = "";
  try {
    overview.value = (await adminGetOverview()).data;
  } catch (cause) {
    error.value = cause instanceof ApiError ? cause.message : "概览数据加载失败，请重试";
  } finally {
    loading.value = false;
  }
}

onMounted(() => void auth.loadMe().catch(() => undefined));
onMounted(() => void loadOverview());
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
      <section v-if="loading" class="overview-state" aria-live="polite">正在加载概览数据…</section>
      <section v-else-if="error" class="overview-state overview-error">
        <p>{{ error }}</p>
        <el-button type="primary" @click="loadOverview">重新加载</el-button>
      </section>
      <div v-else-if="overview" class="metrics">
        <article>
          <span>用户总数</span>
          <strong>{{ overview.users.total }}</strong>
          <small>正常 {{ overview.users.normal }} · 禁用 {{ overview.users.disabled }}</small>
        </article>
        <article>
          <span>待处理订单</span>
          <strong>{{ overview.orders.pendingProcessing }}</strong>
          <small>待支付 / 已支付 / 已发货</small>
        </article>
        <article>
          <span>动态总数</span>
          <strong>{{ overview.content.postTotal }}</strong>
          <small>可见 {{ overview.content.postVisible }} · 已隐藏 {{ overview.content.postHidden }}</small>
        </article>
        <article>
          <span>AI 今日调用</span>
          <strong>{{ overview.ai.callToday }}</strong>
          <small>累计 {{ overview.ai.callTotal }} · 失败 {{ overview.ai.failedTotal }}</small>
        </article>
      </div>
      <section class="empty-panel">
        <p class="label">NEXT STEP</p>
        <h2>未交付模块</h2>
        <p>AI 助手与文件管理仍未交付；商品、订单、内容、购买意愿和用户管理已接入。</p>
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
.overview-state {
  display: grid;
  min-height: 160px;
  place-items: center;
  margin-top: var(--jiyu-space-xl);
  padding: var(--jiyu-space-xl);
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-md);
  color: var(--jiyu-color-muted);
  background: var(--jiyu-color-surface);
  text-align: center;
}
.overview-error {
  gap: var(--jiyu-space-md);
}
.overview-error p {
  margin: 0;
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
