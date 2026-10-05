<script setup lang="ts">
import { onMounted, ref } from "vue";
import { useRouter } from "vue-router";
import { ApiError, adminListOrders } from "@jiyu/api-client";
import {
  formatPriceCents,
  ORDER_STATUS_TEXT,
  type AdminOrderSummary,
  type OrderStatus,
  type PageResult,
} from "@jiyu/shared";
import AdminShell from "../../components/AdminShell.vue";

const router = useRouter();
const loading = ref(true);
const error = ref("");
const errorCode = ref("");
const status = ref<OrderStatus | "">("");
const orders = ref<PageResult<AdminOrderSummary>>({ items: [], page: 1, size: 20, total: 0 });
let requestSeq = 0;
const statusOptions: Array<{ value: OrderStatus | ""; label: string }> = [
  { value: "", label: "全部状态" },
  { value: "PENDING_PAYMENT", label: ORDER_STATUS_TEXT.PENDING_PAYMENT },
  { value: "PAID", label: ORDER_STATUS_TEXT.PAID },
  { value: "SHIPPED", label: ORDER_STATUS_TEXT.SHIPPED },
  { value: "COMPLETED", label: ORDER_STATUS_TEXT.COMPLETED },
  { value: "CANCELLED", label: ORDER_STATUS_TEXT.CANCELLED },
];

function formatDate(value: string) {
  return new Date(value).toLocaleString("zh-CN", { dateStyle: "medium", timeStyle: "short" });
}

function statusText(value: OrderStatus) {
  return ORDER_STATUS_TEXT[value];
}

async function loadOrders(page = 1) {
  const sequence = ++requestSeq;
  loading.value = true;
  error.value = "";
  errorCode.value = "";
  try {
    const response = (
      await adminListOrders({
        page,
        size: orders.value.size,
        status: status.value || undefined,
      })
    ).data;
    if (sequence === requestSeq) orders.value = response;
  } catch (cause) {
    if (sequence === requestSeq) {
      error.value = cause instanceof ApiError ? cause.message : "订单加载失败，请重试";
      errorCode.value = cause instanceof ApiError ? (cause.code ?? "") : "";
    }
  } finally {
    if (sequence === requestSeq) loading.value = false;
  }
}

function goToDetail(id: number) {
  void router.push(`/orders/${id}`);
}

onMounted(() => loadOrders());
</script>

<template>
  <AdminShell title="订单管理" eyebrow="ORDERS">
    <div class="page-heading">
      <div>
        <p class="eyebrow">订单履约</p>
        <h1>订单管理</h1>
        <p>查看全量订单，按状态推进发货与完成。</p>
      </div>
      <div class="heading-meta">
        <strong>{{ orders.total }}</strong>
        <span>条订单</span>
      </div>
    </div>

    <section class="toolbar" aria-label="订单筛选">
      <div class="filter-label">状态筛选</div>
      <el-select
        v-model="status"
        aria-label="订单状态"
        placeholder="全部状态"
        @change="loadOrders(1)"
      >
        <el-option
          v-for="item in statusOptions"
          :key="item.value"
          :label="item.label"
          :value="item.value"
        />
      </el-select>
      <el-button :loading="loading" @click="loadOrders(orders.page)">刷新</el-button>
      <p class="filter-note">状态筛选通过正式分页接口查询，作用于全部订单。</p>
    </section>

    <section v-if="loading" class="state-panel" aria-live="polite">正在加载订单…</section>
    <section v-else-if="error" class="state-panel">
      <p>{{ errorCode === "FORBIDDEN" ? "当前账号没有管理员订单权限" : error }}</p>
      <el-button type="primary" @click="loadOrders(orders.page)">重新加载</el-button>
    </section>
    <section v-else-if="orders.items.length === 0" class="state-panel">
      <el-empty description="暂无符合条件的订单" />
    </section>
    <section v-else class="table-panel">
      <el-table
        :data="orders.items"
        row-key="id"
        @row-click="(row: AdminOrderSummary) => goToDetail(row.id)"
      >
        <el-table-column label="订单信息" min-width="270">
          <template #default="{ row }">
            <div class="order-cell">
              <strong>{{ row.orderNo }}</strong>
              <span>用户 ID {{ row.userId }} · {{ formatDate(row.createdAt) }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="120">
          <template #default="{ row }">
            <span class="status-badge" :class="`status-${row.status.toLowerCase()}`">{{
              statusText(row.status)
            }}</span>
          </template>
        </el-table-column>
        <el-table-column label="商品数" width="100" prop="itemCount" />
        <el-table-column label="订单金额" width="150" align="right">
          <template #default="{ row }">{{ formatPriceCents(row.totalPriceCents) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="100" align="right">
          <template #default="{ row }"
            ><el-button link type="primary" @click.stop="goToDetail(row.id)"
              >查看</el-button
            ></template
          >
        </el-table-column>
      </el-table>
      <div class="pagination-row">
        <span>共 {{ orders.total }} 条</span>
        <el-pagination
          v-model:current-page="orders.page"
          v-model:page-size="orders.size"
          background
          layout="prev, pager, next"
          :total="orders.total"
          @current-change="loadOrders"
        />
      </div>
    </section>
  </AdminShell>
</template>

<style scoped>
.page-heading {
  display: flex;
  align-items: end;
  justify-content: space-between;
  gap: var(--jiyu-space-lg);
  margin-bottom: var(--jiyu-space-xl);
}
.eyebrow {
  margin: 0;
  color: var(--jiyu-color-primary);
  font-size: var(--jiyu-font-label);
  font-weight: var(--jiyu-font-weight-title);
  letter-spacing: var(--jiyu-letter-label);
}
h1 {
  margin: var(--jiyu-space-sm) 0;
  color: var(--jiyu-color-primary-deep);
  font-size: var(--jiyu-font-headline);
  line-height: var(--jiyu-line-headline);
}
.page-heading p:last-child {
  margin: 0;
  color: var(--jiyu-color-muted);
}
.heading-meta {
  display: flex;
  align-items: baseline;
  gap: var(--jiyu-space-xs);
  color: var(--jiyu-color-muted);
}
.heading-meta strong {
  color: var(--jiyu-color-primary-deep);
  font-size: var(--jiyu-font-headline);
}
.toolbar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: var(--jiyu-space-sm);
  margin-bottom: var(--jiyu-space-md);
}
.filter-note {
  width: 100%;
  margin: 0;
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
}
.filter-label {
  color: var(--jiyu-color-muted);
}
.toolbar .el-select {
  width: 180px;
}
.table-panel,
.state-panel {
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-md);
  background: var(--jiyu-color-surface);
}
.table-panel {
  overflow: hidden;
}
.state-panel {
  padding: var(--jiyu-space-xl);
  text-align: center;
}
.state-panel .el-empty {
  padding: 0;
}
.state-panel p {
  margin: 0;
  color: var(--jiyu-color-muted);
}
.order-cell {
  display: grid;
  gap: var(--jiyu-space-xs);
}
.order-cell strong {
  color: var(--jiyu-color-primary-deep);
}
.order-cell span {
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
}
.status-badge {
  font-weight: var(--jiyu-font-weight-title);
}
.status-pending_payment {
  color: var(--jiyu-color-warning);
}
.status-paid {
  color: var(--jiyu-color-success);
}
.status-shipped {
  color: var(--jiyu-color-primary);
}
.status-completed {
  color: var(--jiyu-color-success);
}
.status-cancelled {
  color: var(--jiyu-color-muted);
}
.pagination-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--jiyu-space-md);
  padding: var(--jiyu-space-md) var(--jiyu-space-lg);
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
}
:deep(.el-table__row) {
  cursor: pointer;
}
:deep(.el-table th.el-table__cell) {
  color: var(--jiyu-color-muted);
  font-weight: var(--jiyu-font-weight-title);
  background: var(--jiyu-color-surface-soft);
}
:deep(.el-table td.el-table__cell),
:deep(.el-table th.el-table__cell) {
  border-bottom-color: var(--jiyu-color-border);
}
@media (max-width: 700px) {
  .page-heading {
    align-items: start;
    flex-direction: column;
  }
  .toolbar {
    align-items: stretch;
    flex-wrap: wrap;
  }
  .toolbar .el-select {
    width: 100%;
  }
  .table-panel {
    overflow-x: auto;
  }
  .pagination-row {
    align-items: start;
    flex-direction: column;
  }
}
</style>
