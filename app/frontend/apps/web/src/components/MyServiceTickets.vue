<script setup lang="ts">
import { onMounted, ref } from "vue";
import { ApiError, getMyServiceTickets } from "@jiyu/api-client";
import type { ServiceTicketStatus, ServiceTicketView } from "@jiyu/shared";

const tickets = ref<ServiceTicketView[]>([]);
const loading = ref(true);
const error = ref("");

const statusText: Record<ServiceTicketStatus, string> = {
  OPEN: "待处理",
  PROCESSING: "处理中",
  RESOLVED: "已解决",
  CLOSED: "已关闭",
};

async function load() {
  loading.value = true;
  error.value = "";
  try {
    const response = await getMyServiceTickets();
    tickets.value = response.data;
  } catch (cause) {
    error.value = cause instanceof ApiError ? cause.message : "工单加载失败";
  } finally {
    loading.value = false;
  }
}

function formatDate(value: string) {
  return new Date(value).toLocaleString("zh-CN", { dateStyle: "medium", timeStyle: "short" });
}

onMounted(load);
</script>

<template>
  <section class="ticket-panel" aria-label="我的售后工单">
    <div v-if="loading" class="ticket-state">工单加载中…</div>
    <div v-else-if="error" class="ticket-state">
      <p>{{ error }}</p>
      <el-button type="primary" @click="load">重新加载</el-button>
    </div>
    <div v-else-if="!tickets.length" class="ticket-state">
      <p>还没有售后工单。可以在 AI 助手里描述故障并提交报修。</p>
    </div>
    <div v-else class="ticket-list">
      <article v-for="ticket in tickets" :key="ticket.id" class="ticket-card">
        <header>
          <strong>#{{ ticket.id }} · {{ ticket.productTitle || "机器人售后" }}</strong>
          <span class="ticket-status" :class="`is-${ticket.status.toLowerCase()}`">{{
            statusText[ticket.status]
          }}</span>
        </header>
        <p v-if="ticket.symptom"><b>现象：</b>{{ ticket.symptom }}</p>
        <p v-if="ticket.errorCode"><b>错误码：</b>{{ ticket.errorCode }}</p>
        <p><b>诊断摘要：</b>{{ ticket.summary }}</p>
        <p v-if="ticket.adminNote"><b>处理备注：</b>{{ ticket.adminNote }}</p>
        <p v-if="ticket.sources.length" class="ticket-sources">
          <b>引用：</b>{{ ticket.sources.map((item) => item.title).join("；") }}
        </p>
        <time>{{ formatDate(ticket.createdAt) }}</time>
      </article>
    </div>
  </section>
</template>

<style scoped>
.ticket-panel {
  margin-top: 8px;
}
.ticket-state {
  padding: 32px 20px;
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-md);
  color: var(--jiyu-color-muted);
  text-align: center;
}
.ticket-list {
  display: grid;
  gap: 12px;
}
.ticket-card {
  padding: 16px;
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-md);
  background: var(--jiyu-color-surface);
}
.ticket-card header {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 8px;
}
.ticket-card p {
  margin: 6px 0;
  color: var(--jiyu-color-text-soft);
  overflow-wrap: anywhere;
}
.ticket-card time {
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
}
.ticket-status {
  flex: none;
  padding: 2px 8px;
  border-radius: 999px;
  background: var(--jiyu-color-surface-soft);
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
}
.ticket-status.is-processing,
.ticket-status.is-resolved {
  color: var(--jiyu-color-primary-deep);
}
.ticket-sources {
  font-size: var(--jiyu-font-label);
}
</style>
