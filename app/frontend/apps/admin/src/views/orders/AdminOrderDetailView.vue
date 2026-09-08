<script setup lang="ts">
import { computed, onMounted, ref } from "vue";
import { useRoute, useRouter } from "vue-router";
import { ApiError, completeOrder, getAdminOrderDetail, shipOrder } from "@jiyu/api-client";
import { ElMessage } from "element-plus";
import { formatPriceCents, ORDER_STATUS_TEXT, type AdminOrderDetailView } from "@jiyu/shared";
import AdminShell from "../../components/AdminShell.vue";

const route = useRoute();
const router = useRouter();
const order = ref<AdminOrderDetailView | null>(null);
const loading = ref(true);
const error = ref("");
const action = ref<"ship" | "complete">();
const canShip = computed(() => order.value?.status === "PAID");
const canComplete = computed(() => order.value?.status === "SHIPPED");

function formatDate(value: string | null) {
  return value
    ? new Date(value).toLocaleString("zh-CN", { dateStyle: "medium", timeStyle: "short" })
    : "—";
}

function specText(spec: Record<string, string>) {
  return Object.entries(spec)
    .map(([key, value]) => `${key}：${value}`)
    .join(" / ");
}

async function loadOrder() {
  loading.value = true;
  error.value = "";
  const id = Number(route.params.id);
  try {
    order.value = (await getAdminOrderDetail(id)).data;
  } catch (cause) {
    error.value = cause instanceof ApiError ? cause.message : "订单加载失败，请重试";
  } finally {
    loading.value = false;
  }
}

async function advance(nextAction: "ship" | "complete") {
  if (!order.value || action.value) return;
  action.value = nextAction;
  try {
    order.value = (
      await (nextAction === "ship" ? shipOrder(order.value.id) : completeOrder(order.value.id))
    ).data;
    ElMessage.success(nextAction === "ship" ? "订单已标记为已发货" : "订单已标记为已完成");
  } catch (cause) {
    ElMessage.error(cause instanceof ApiError ? cause.message : "状态更新失败，请重试");
    await loadOrder();
  } finally {
    action.value = undefined;
  }
}

onMounted(loadOrder);
</script>

<template>
  <AdminShell title="订单详情" eyebrow="ORDER DETAIL">
    <div class="page-heading">
      <div>
        <RouterLink class="back-link" to="/orders">← 返回订单列表</RouterLink>
        <h1>订单详情</h1>
        <p v-if="order">订单号 {{ order.orderNo }} · 创建于 {{ formatDate(order.createdAt) }}</p>
      </div>
      <div v-if="order" class="action-buttons">
        <el-button
          v-if="canShip"
          type="primary"
          :loading="action === 'ship'"
          :disabled="Boolean(action)"
          @click="advance('ship')"
          >发货</el-button
        >
        <el-button
          v-if="canComplete"
          type="primary"
          :loading="action === 'complete'"
          :disabled="Boolean(action)"
          @click="advance('complete')"
          >完成订单</el-button
        >
      </div>
    </div>

    <section v-if="loading" class="state-panel">正在加载订单…</section>
    <section v-else-if="error" class="state-panel">
      <h2>{{ error }}</h2>
      <el-button type="primary" @click="loadOrder">重新加载</el-button>
    </section>
    <template v-else-if="order">
      <section class="status-strip">
        <div>
          <span>当前状态</span
          ><strong :class="`status-${order.status.toLowerCase()}`">{{
            ORDER_STATUS_TEXT[order.status]
          }}</strong>
        </div>
        <div>
          <span>下单用户</span><strong>ID {{ order.userId }}</strong>
        </div>
        <div>
          <span>支付时间</span><strong>{{ formatDate(order.paidAt) }}</strong>
        </div>
      </section>

      <div class="detail-grid">
        <section class="panel items-panel">
          <div class="panel-heading">
            <h2>商品快照</h2>
            <span>{{ order.items.length }} 个 SKU</span>
          </div>
          <el-table :data="order.items" row-key="skuId">
            <el-table-column label="商品" min-width="250">
              <template #default="{ row }">
                <div class="item-cell">
                  <strong>{{ row.title }}</strong
                  ><span
                    >{{ row.specLabel
                    }}<template v-if="specText(row.spec)">
                      · {{ specText(row.spec) }}</template
                    ></span
                  >
                </div>
              </template>
            </el-table-column>
            <el-table-column label="单价" width="120" align="right">
              <template #default="{ row }">{{ formatPriceCents(row.priceCents) }}</template>
            </el-table-column>
            <el-table-column label="数量" width="80" prop="quantity" align="right" />
            <el-table-column label="小计" width="130" align="right">
              <template #default="{ row }">{{ formatPriceCents(row.subtotalCents) }}</template>
            </el-table-column>
          </el-table>
          <div class="total-row">
            <span>订单合计</span><strong>{{ formatPriceCents(order.totalPriceCents) }}</strong>
          </div>
        </section>

        <section class="panel contact-panel">
          <div class="panel-heading"><h2>订单信息</h2></div>
          <dl>
            <dt>订单号</dt>
            <dd>{{ order.orderNo }}</dd>
            <dt>用户 ID</dt>
            <dd>{{ order.userId }}</dd>
            <dt>联系人</dt>
            <dd>{{ order.contactName }}</dd>
            <dt>联系邮箱</dt>
            <dd>{{ order.contactEmail }}</dd>
            <template v-if="order.remark"
              ><dt>备注</dt>
              <dd>{{ order.remark }}</dd></template
            >
          </dl>
        </section>
      </div>
    </template>
  </AdminShell>
</template>

<style scoped>
.page-heading {
  display: flex;
  align-items: end;
  justify-content: space-between;
  gap: var(--jiyu-space-lg);
  margin-bottom: var(--jiyu-space-lg);
}
.back-link {
  color: var(--jiyu-color-primary);
  text-decoration: none;
}
h1 {
  margin: var(--jiyu-space-md) 0 var(--jiyu-space-xs);
  color: var(--jiyu-color-primary-deep);
  font-size: var(--jiyu-font-headline);
  line-height: var(--jiyu-line-headline);
}
.page-heading p {
  margin: 0;
  color: var(--jiyu-color-muted);
}
.action-buttons {
  display: flex;
  gap: var(--jiyu-space-sm);
}
.status-strip,
.panel,
.state-panel {
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-md);
  background: var(--jiyu-color-surface);
}
.status-strip {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: var(--jiyu-space-lg);
  margin-bottom: var(--jiyu-space-lg);
  padding: var(--jiyu-space-lg);
}
.status-strip div {
  display: grid;
  gap: var(--jiyu-space-xs);
}
.status-strip span,
dt {
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
}
.status-strip strong {
  color: var(--jiyu-color-primary-deep);
}
.status-pending_payment {
  color: var(--jiyu-color-warning) !important;
}
.status-paid {
  color: var(--jiyu-color-success) !important;
}
.status-shipped {
  color: var(--jiyu-color-primary) !important;
}
.status-completed {
  color: var(--jiyu-color-success) !important;
}
.status-cancelled {
  color: var(--jiyu-color-muted) !important;
}
.detail-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.6fr) minmax(280px, 0.8fr);
  gap: var(--jiyu-space-lg);
}
.panel {
  min-width: 0;
  padding: var(--jiyu-space-lg);
}
.panel-heading {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: var(--jiyu-space-md);
}
.panel-heading h2 {
  margin: 0;
  color: var(--jiyu-color-primary-deep);
  font-size: var(--jiyu-font-title);
}
.panel-heading span {
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
}
.item-cell {
  display: grid;
  gap: var(--jiyu-space-xs);
}
.item-cell strong {
  color: var(--jiyu-color-primary-deep);
}
.item-cell span {
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
}
.total-row {
  display: flex;
  justify-content: space-between;
  align-items: baseline;
  margin-top: var(--jiyu-space-lg);
  color: var(--jiyu-color-muted);
}
.total-row strong {
  color: var(--jiyu-color-primary);
  font-size: var(--jiyu-font-headline);
}
dl {
  display: grid;
  grid-template-columns: 80px minmax(0, 1fr);
  gap: var(--jiyu-space-sm);
  margin: 0;
}
dd {
  margin: 0;
  overflow-wrap: anywhere;
}
.state-panel {
  padding: var(--jiyu-space-xl);
  text-align: center;
}
.state-panel h2 {
  margin: 0 0 var(--jiyu-space-lg);
  color: var(--jiyu-color-primary-deep);
  font-size: var(--jiyu-font-title);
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
@media (max-width: 820px) {
  .page-heading {
    align-items: start;
    flex-direction: column;
  }
  .status-strip,
  .detail-grid {
    grid-template-columns: 1fr;
  }
}
</style>
