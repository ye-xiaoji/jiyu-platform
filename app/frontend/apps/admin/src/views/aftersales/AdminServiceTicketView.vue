<script setup lang="ts">
import { onMounted, ref } from "vue";
import { ElMessage, ElMessageBox } from "element-plus";
import { ApiError, getAdminServiceTickets, updateAdminServiceTicket } from "@jiyu/api-client";
import type { ServiceTicketStatus, ServiceTicketView } from "@jiyu/shared";
import AdminShell from "../../components/AdminShell.vue";

const tickets = ref<ServiceTicketView[]>([]);
const loading = ref(false);
const error = ref("");
const status = ref<ServiceTicketStatus | "">("");
const updating = ref<number | null>(null);

const statusOptions: Array<{ value: ServiceTicketStatus | ""; label: string }> = [
  { value: "", label: "全部状态" },
  { value: "OPEN", label: "待处理" },
  { value: "PROCESSING", label: "处理中" },
  { value: "RESOLVED", label: "已解决" },
  { value: "CLOSED", label: "已关闭" },
];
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
    const response = await getAdminServiceTickets(status.value || undefined);
    tickets.value = response.data;
  } catch (cause) {
    error.value = cause instanceof ApiError ? cause.message : "工单加载失败";
  } finally {
    loading.value = false;
  }
}

async function setStatus(ticket: ServiceTicketView, next: ServiceTicketStatus) {
  let adminNote = ticket.adminNote;
  if (next === "RESOLVED" || next === "CLOSED") {
    try {
      const result = await ElMessageBox.prompt("处理备注（可选）", "更新工单", {
        inputValue: ticket.adminNote,
        inputType: "textarea",
        confirmButtonText: "提交",
        cancelButtonText: "取消",
      });
      adminNote = result.value ?? "";
    } catch {
      return;
    }
  }
  updating.value = ticket.id;
  try {
    const updated = await updateAdminServiceTicket(ticket.id, { status: next, adminNote });
    Object.assign(ticket, updated);
    ElMessage.success(`工单 #${ticket.id} 已更新为${statusText[next]}`);
  } catch (cause) {
    ElMessage.error(cause instanceof ApiError ? cause.message : "工单更新失败");
  } finally {
    updating.value = null;
  }
}

function sourceTitles(ticket: ServiceTicketView) {
  return ticket.sources.map((source) => source.title).join("；");
}

function statusLabel(value: ServiceTicketStatus) {
  return statusText[value];
}

function formatDate(value: string) {
  return new Date(value).toLocaleString("zh-CN", { dateStyle: "medium", timeStyle: "short" });
}

onMounted(load);
</script>

<template>
  <AdminShell title="售后工单" eyebrow="AFTER-SALES">
    <section class="ticket-toolbar">
      <div>
        <h2>诊断转工单</h2>
        <p>查看用户确认后的 AI 诊断摘要与手册引用，推进处理状态。</p>
      </div>
      <div class="ticket-actions">
        <el-select v-model="status" aria-label="状态筛选" style="width: 140px" @change="load">
          <el-option
            v-for="item in statusOptions"
            :key="item.value"
            :label="item.label"
            :value="item.value"
          />
        </el-select>
        <el-button :loading="loading" @click="load">刷新</el-button>
      </div>
    </section>

    <div v-if="error" class="ticket-error" role="alert">
      {{ error }}
      <el-button type="primary" @click="load">重试</el-button>
    </div>

    <el-table v-else v-loading="loading" :data="tickets" row-key="id" class="ticket-table">
      <el-table-column prop="id" label="ID" width="70" />
      <el-table-column prop="productTitle" label="商品" min-width="150" show-overflow-tooltip />
      <el-table-column label="现象/错误码" min-width="150">
        <template #default="{ row }">
          <span>{{ row.symptom || "未填写" }}</span>
          <span v-if="row.errorCode" class="error-code">{{ row.errorCode }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="summary" label="诊断摘要" min-width="220" show-overflow-tooltip />
      <el-table-column label="引用" min-width="160">
        <template #default="{ row }">
          <span v-if="row.sources?.length">{{ sourceTitles(row) }}</span>
          <span v-else>—</span>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="100">
        <template #default="{ row }">
          <span class="status-pill" :class="`is-${row.status.toLowerCase()}`">{{ statusLabel(row.status) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="创建时间" width="170">
        <template #default="{ row }">{{ formatDate(row.createdAt) }}</template>
      </el-table-column>
      <el-table-column label="操作" width="190" fixed="right">
        <template #default="{ row }">
          <el-button
            v-if="row.status === 'OPEN'"
            size="small"
            type="primary"
            :loading="updating === row.id"
            @click="setStatus(row, 'PROCESSING')"
            >开始处理</el-button
          >
          <el-button
            v-if="row.status === 'PROCESSING'"
            size="small"
            type="success"
            :loading="updating === row.id"
            @click="setStatus(row, 'RESOLVED')"
            >标记解决</el-button
          >
          <el-button
            v-if="row.status !== 'CLOSED'"
            size="small"
            :loading="updating === row.id"
            @click="setStatus(row, 'CLOSED')"
            >关闭</el-button
          >
        </template>
      </el-table-column>
    </el-table>
  </AdminShell>
</template>

<style scoped>
.ticket-toolbar {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 16px;
  margin-bottom: 16px;
}
.ticket-toolbar h2 {
  margin: 0 0 6px;
}
.ticket-toolbar p {
  margin: 0;
  color: var(--jiyu-color-muted);
}
.ticket-actions {
  display: flex;
  gap: 8px;
  align-items: center;
}
.ticket-table {
  background: var(--jiyu-color-surface);
}
.ticket-error {
  padding: 24px;
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-md);
  color: var(--jiyu-color-danger);
}
.error-code {
  margin-left: 6px;
  color: var(--jiyu-color-primary-deep);
  font-family: var(--jiyu-font-mono, monospace);
}
.status-pill {
  padding: 2px 8px;
  border-radius: 999px;
  background: var(--jiyu-color-surface-soft);
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
}
.status-pill.is-processing,
.status-pill.is-resolved {
  color: var(--jiyu-color-primary-deep);
}
@media (max-width: 760px) {
  .ticket-toolbar {
    flex-direction: column;
  }
}
</style>
