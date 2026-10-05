<script setup lang="ts">
import { onMounted, reactive, ref } from "vue";
import { ElMessage } from "element-plus";
import {
  ApiError,
  adminListPurchaseIntents,
  adminUpdatePurchaseIntentStatus,
} from "@jiyu/api-client";
import {
  PURCHASE_INTENT_STATUS_TEXT,
  PURCHASE_INTENT_TYPE_TEXT,
  type AdminPurchaseIntentView as IntentView,
  type PageResult,
  type PurchaseIntentStatus,
  type PurchaseIntentType,
} from "@jiyu/shared";
import AdminShell from "../../components/AdminShell.vue";

const intents = ref<PageResult<IntentView>>({ items: [], page: 1, size: 12, total: 0 });
const initialLoading = ref(true);
const refreshing = ref(false);
const error = ref("");
const actionId = ref<number | null>(null);
let requestSeq = 0;
const filters = reactive<{
  status: PurchaseIntentStatus | "";
  type: PurchaseIntentType | "";
  productId: number | undefined;
}>({ status: "", type: "", productId: undefined });

const statusOptions: Array<{ value: PurchaseIntentStatus | ""; label: string }> = [
  { value: "", label: "全部状态" },
  { value: "PENDING", label: PURCHASE_INTENT_STATUS_TEXT.PENDING },
  { value: "CONTACTED", label: PURCHASE_INTENT_STATUS_TEXT.CONTACTED },
  { value: "CLOSED", label: PURCHASE_INTENT_STATUS_TEXT.CLOSED },
  { value: "CANCELED", label: PURCHASE_INTENT_STATUS_TEXT.CANCELED },
];
const typeOptions: Array<{ value: PurchaseIntentType | ""; label: string }> = [
  { value: "", label: "全部类型" },
  { value: "CONSULT", label: PURCHASE_INTENT_TYPE_TEXT.CONSULT },
  { value: "PURCHASE", label: PURCHASE_INTENT_TYPE_TEXT.PURCHASE },
];

function formatDate(value: string) {
  return new Date(value).toLocaleString("zh-CN", { dateStyle: "medium", timeStyle: "short" });
}

function contactText(row: IntentView) {
  return row.contact || `${row.nickname || row.username} · ${row.email}`;
}

function typeText(value: PurchaseIntentType) {
  return PURCHASE_INTENT_TYPE_TEXT[value];
}

function statusText(value: PurchaseIntentStatus) {
  return PURCHASE_INTENT_STATUS_TEXT[value];
}

async function load(page = 1) {
  const sequence = ++requestSeq;
  if (initialLoading.value) initialLoading.value = true;
  else refreshing.value = true;
  error.value = "";
  try {
    const response = await adminListPurchaseIntents({
      page,
      size: intents.value.size,
      status: filters.status || undefined,
      type: filters.type || undefined,
      productId: filters.productId,
    });
    if (sequence === requestSeq) intents.value = response.data;
  } catch (cause) {
    if (sequence === requestSeq) {
      error.value = cause instanceof ApiError ? cause.message : "购买意愿加载失败，请重试";
    }
  } finally {
    if (sequence === requestSeq) {
      initialLoading.value = false;
      refreshing.value = false;
    }
  }
}

function nextStatus(status: PurchaseIntentStatus): PurchaseIntentStatus | null {
  if (status === "PENDING") return "CONTACTED";
  if (status === "CONTACTED") return "CLOSED";
  return null;
}

async function advance(row: IntentView) {
  const status = nextStatus(row.status);
  if (!status || actionId.value !== null) return;
  actionId.value = row.id;
  try {
    const response = await adminUpdatePurchaseIntentStatus(row.id, status);
    Object.assign(row, response.data);
    ElMessage.success(`意向已更新为${PURCHASE_INTENT_STATUS_TEXT[status]}`);
  } catch (cause) {
    ElMessage.error(cause instanceof ApiError ? cause.message : "状态更新失败，请重试");
  } finally {
    actionId.value = null;
  }
}

onMounted(() => load());
</script>

<template>
  <AdminShell title="购买意愿" eyebrow="PURCHASE INTENTS">
    <div class="page-heading">
      <div>
        <p class="eyebrow">线索跟进</p>
        <h1>购买意愿</h1>
        <p>查看用户咨询与采购需求，按状态推进跟进；线索不会被物理删除。</p>
      </div>
      <div class="heading-meta">
        <strong>{{ intents.total }}</strong><span>条意向</span>
      </div>
    </div>

    <section class="toolbar" aria-label="购买意愿筛选">
      <el-select
        v-model="filters.status"
        aria-label="意向状态"
        placeholder="全部状态"
        @change="load(1)"
      >
        <el-option
          v-for="item in statusOptions"
          :key="item.value"
          :label="item.label"
          :value="item.value"
        />
      </el-select>
      <el-select
        v-model="filters.type"
        aria-label="意向类型"
        placeholder="全部类型"
        @change="load(1)"
      >
        <el-option
          v-for="item in typeOptions"
          :key="item.value"
          :label="item.label"
          :value="item.value"
        />
      </el-select>
      <el-input-number
        v-model="filters.productId"
        class="product-filter"
        :min="1"
        :controls="false"
        placeholder="商品 ID"
        aria-label="商品 ID"
        @change="load(1)"
      />
      <el-button :loading="refreshing" @click="load(intents.page)">刷新</el-button>
      <p class="filter-note">筛选与分页由正式接口执行，仅支持状态、类型和商品 ID。</p>
    </section>

    <section v-if="initialLoading" class="state-panel" aria-live="polite">
      正在加载购买意愿…
    </section>
    <section v-else-if="error" class="state-panel">
      <p>{{ error }}</p>
      <el-button type="primary" @click="load(intents.page)">重新加载</el-button>
    </section>
    <section v-else-if="intents.items.length === 0" class="state-panel">
      <el-empty description="暂无符合条件的购买意愿" />
    </section>
    <section v-else class="table-panel" :class="{ 'is-refreshing': refreshing }">
      <el-table :data="intents.items" row-key="id">
        <el-table-column label="意向内容" min-width="330">
          <template #default="{ row }">
            <div class="intent-cell">
              <strong>{{ row.productTitle }} · {{ typeText(row.type) }}</strong>
              <span>{{ row.message }}</span>
              <small>{{ formatDate(row.createdAt) }}</small>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="用户" min-width="190">
          <template #default="{ row }">
            <div class="user-cell">
              <strong>{{ row.nickname || row.username }}</strong>
              <span>{{ contactText(row) }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="120">
          <template #default="{ row }">
            <span class="status-badge" :class="row.status.toLowerCase()">{{ statusText(row.status) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="130" align="right">
          <template #default="{ row }">
            <el-button
              v-if="nextStatus(row.status)"
              link
              type="primary"
              :loading="actionId === row.id"
              @click="advance(row)"
            >
              {{ nextStatus(row.status) === "CONTACTED" ? "标记已联系" : "关闭意向" }}
            </el-button>
          </template>
        </el-table-column>
      </el-table>
      <div class="pagination-row">
        <span>共 {{ intents.total }} 条</span>
        <el-pagination
          v-model:current-page="intents.page"
          background
          layout="prev, pager, next"
          :total="intents.total"
          :page-size="intents.size"
          @current-change="load"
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
.toolbar .el-select {
  width: 160px;
}
.product-filter {
  width: 140px;
}
.filter-note {
  width: 100%;
  margin: 0;
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
}
.table-panel,
.state-panel {
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-card);
  background: var(--jiyu-color-surface);
}
.table-panel {
  position: relative;
  overflow: hidden;
}
.table-panel.is-refreshing::after {
  position: absolute;
  inset: 0;
  z-index: 1;
  pointer-events: none;
  background: color-mix(in srgb, var(--jiyu-color-surface) 60%, transparent);
  content: "";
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
.intent-cell,
.user-cell {
  display: grid;
  gap: var(--jiyu-space-xs);
  min-width: 0;
}
.intent-cell strong,
.user-cell strong {
  color: var(--jiyu-color-primary-deep);
}
.intent-cell span,
.user-cell span,
.intent-cell small {
  overflow: hidden;
  color: var(--jiyu-color-muted);
  text-overflow: ellipsis;
  white-space: nowrap;
}
.status-badge {
  display: inline-flex;
  width: max-content;
  padding: 2px 8px;
  border-radius: var(--jiyu-radius-pill);
  background: var(--jiyu-color-surface-soft);
  font-weight: var(--jiyu-font-weight-title);
}
.status-badge.pending {
  color: var(--jiyu-color-warning);
  background: var(--jiyu-color-warning-soft);
}
.status-badge.contacted {
  color: var(--jiyu-color-primary);
}
.status-badge.closed,
.status-badge.canceled {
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
:deep(.el-table th.el-table__cell) {
  color: var(--jiyu-color-muted);
  font-weight: var(--jiyu-font-weight-title);
  background: var(--jiyu-color-surface-soft);
}
:deep(.el-table td.el-table__cell),
:deep(.el-table th.el-table__cell) {
  border-bottom-color: var(--jiyu-color-border);
}
@media (max-width: 760px) {
  .page-heading {
    align-items: start;
    flex-direction: column;
  }
  .toolbar .el-select {
    width: calc(50% - var(--jiyu-space-xs));
  }
  .product-filter {
    width: calc(50% - var(--jiyu-space-xs));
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