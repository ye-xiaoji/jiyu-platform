<script setup lang="ts">
import { computed, onMounted, ref } from "vue";
import { ApiError, getOrderDetail, getOrderList } from "@jiyu/api-client";
import {
  formatPriceCents,
  ORDER_STATUS_TEXT,
  type OrderStatus,
  type OrderSummary,
  type PageResult,
} from "@jiyu/shared";
import SiteHeader from "../../components/SiteHeader.vue";
import { safeMediaUrl } from "../../utils/media";

type OrderPreview = {
  productId: number;
  title: string;
  coverUrl: string;
  specLabel: string;
};

type OrderRow = OrderSummary & { preview?: OrderPreview };
type StatusFilter = "ALL" | OrderStatus;

const loading = ref(true);
const error = ref("");
const activeStatus = ref<StatusFilter>("ALL");
const page = ref(1);
const pageSize = 12;
const orders = ref<PageResult<OrderRow>>({ items: [], page: 1, size: pageSize, total: 0 });

const statusFilters: Array<{ value: StatusFilter; label: string }> = [
  { value: "ALL", label: "全部" },
  { value: "PENDING_PAYMENT", label: ORDER_STATUS_TEXT.PENDING_PAYMENT },
  { value: "PAID", label: ORDER_STATUS_TEXT.PAID },
  { value: "SHIPPED", label: ORDER_STATUS_TEXT.SHIPPED },
  { value: "COMPLETED", label: ORDER_STATUS_TEXT.COMPLETED },
  { value: "CANCELLED", label: ORDER_STATUS_TEXT.CANCELLED },
];
const filteredOrders = computed(() =>
  activeStatus.value === "ALL"
    ? orders.value.items
    : orders.value.items.filter((order) => order.status === activeStatus.value),
);

function formatDate(value: string) {
  return new Date(value).toLocaleString("zh-CN", { dateStyle: "medium", timeStyle: "short" });
}

function statusClass(status: OrderStatus) {
  return `status-${status.toLowerCase()}`;
}

function orderPreviewTitle(order: OrderRow) {
  return order.preview?.title || `${order.itemCount} 件商品`;
}

function orderPreviewSpec(order: OrderRow) {
  if (!order.preview) return `${order.itemCount} 件商品`;
  return `${order.preview.specLabel} · ${order.itemCount} 件商品`;
}

async function hydratePreview(order: OrderSummary): Promise<OrderRow> {
  try {
    const detail = (await getOrderDetail(order.id)).data;
    const first = detail.items[0];
    if (!first) return order;
    return {
      ...order,
      preview: {
        productId: first.productId,
        title: first.title,
        coverUrl: first.coverUrl,
        specLabel: first.specLabel,
      },
    };
  } catch {
    return order;
  }
}

async function loadOrders() {
  loading.value = true;
  error.value = "";
  try {
    const response = await getOrderList(page.value, pageSize);
    const items = await Promise.all(response.data.items.map(hydratePreview));
    orders.value = { ...response.data, items };
  } catch (cause) {
    error.value = cause instanceof ApiError ? cause.message : "订单加载失败，请重试";
  } finally {
    loading.value = false;
  }
}

function handlePageChange(nextPage: number) {
  page.value = nextPage;
  void loadOrders();
}

onMounted(loadOrders);
</script>

<template>
  <main class="orders-page">
    <SiteHeader bordered />
    <section class="orders-shell">
      <header class="page-heading">
        <div>
          <p class="kicker">YOUR ORDERS</p>
          <h1>订单</h1>
          <p>查看订单进度、商品快照和沙箱支付状态。</p>
        </div>
        <RouterLink to="/mall">继续逛商城</RouterLink>
      </header>

      <section class="status-tabs" aria-label="订单状态筛选">
        <button
          v-for="item in statusFilters"
          :key="item.value"
          type="button"
          :class="{ active: activeStatus === item.value }"
          @click="activeStatus = item.value"
        >
          {{ item.label }}
        </button>
      </section>
      <p class="filter-note">当前筛选仅作用于本页已加载订单。</p>

      <div v-if="loading" class="order-skeleton" aria-label="订单加载中">
        <div v-for="index in 4" :key="index" />
      </div>
      <div v-else-if="error" class="state-card">
        <p class="empty-kicker">ORDERS UNAVAILABLE</p>
        <h2>{{ error }}</h2>
        <p>当前订单状态未被本地替换或伪造。</p>
        <el-button type="primary" @click="loadOrders">重新加载</el-button>
      </div>
      <div v-else-if="orders.items.length === 0" class="state-card">
        <p class="empty-kicker">NO ORDERS</p>
        <h2>还没有订单</h2>
        <p>去商城挑选你的第一件机器人装备吧。</p>
        <el-button type="primary" @click="$router.push('/mall')">去逛逛</el-button>
      </div>
      <div v-else-if="filteredOrders.length === 0" class="state-card">
        <p class="empty-kicker">NO MATCHING ORDERS</p>
        <h2>当前状态暂无订单</h2>
        <p>切换其他状态，或返回“全部”查看完整订单记录。</p>
        <el-button @click="activeStatus = 'ALL'">查看全部订单</el-button>
      </div>

      <section v-else class="order-list" aria-label="订单列表">
        <article v-for="order in filteredOrders" :key="order.id" class="order-card">
          <header class="order-card__head">
            <div>
              <span class="order-no">{{ order.orderNo }}</span>
              <span class="order-date">{{ formatDate(order.createdAt) }}</span>
            </div>
            <strong class="status-chip" :class="statusClass(order.status)">
              {{ ORDER_STATUS_TEXT[order.status] }}
            </strong>
          </header>
          <div class="order-card__body">
            <div class="order-preview">
              <div class="preview-media">
                <img
                  v-if="order.preview && safeMediaUrl(order.preview.coverUrl)"
                  :src="safeMediaUrl(order.preview.coverUrl) || undefined"
                  :alt="order.preview.title"
                  loading="lazy"
                  @error="($event.target as HTMLImageElement).style.display = 'none'"
                />
                <span>机域 / ORDER</span>
              </div>
              <div class="preview-copy">
                <h2>{{ orderPreviewTitle(order) }}</h2>
                <p>{{ orderPreviewSpec(order) }}</p>
              </div>
            </div>
            <div class="order-total">
              <span>订单金额</span>
              <strong>{{ formatPriceCents(order.totalPriceCents) }}</strong>
            </div>
          </div>
          <footer class="order-card__actions">
            <RouterLink class="action-link" :to="`/orders/${order.id}`">查看详情</RouterLink>
            <RouterLink
              v-if="order.status === 'PENDING_PAYMENT'"
              class="action-link action-link--primary"
              :to="`/orders/${order.id}`"
            >
              去支付
            </RouterLink>
            <RouterLink
              v-else-if="order.status === 'COMPLETED'"
              class="action-link"
              :to="order.preview ? `/products/${order.preview.productId}` : '/mall'"
            >
              再次购买
            </RouterLink>
          </footer>
        </article>
      </section>

      <div v-if="!loading && !error && orders.total > pageSize" class="pagination-wrap">
        <span>第 {{ orders.page }} 页 · 共 {{ orders.total }} 个订单</span>
        <el-pagination
          :current-page="page"
          :page-size="pageSize"
          :total="orders.total"
          background
          layout="prev, pager, next"
          @current-change="handlePageChange"
        />
      </div>
    </section>
  </main>
</template>

<style scoped>
.orders-page {
  min-height: 100vh;
  color: var(--jiyu-color-ink);
  background:
    radial-gradient(
      circle at 86% 0%,
      color-mix(in srgb, var(--jiyu-color-mint) 34%, transparent),
      transparent 26rem
    ),
    var(--jiyu-color-bg);
}
.orders-shell {
  width: min(calc(100% - 2 * var(--jiyu-space-lg)), 1080px);
  margin: 0 auto;
  padding: var(--jiyu-space-section) 0;
}
.page-heading {
  display: flex;
  align-items: end;
  justify-content: space-between;
  gap: var(--jiyu-space-lg);
  margin-bottom: var(--jiyu-space-xl);
}
.page-heading h1 {
  margin: var(--jiyu-space-sm) 0;
  color: var(--jiyu-color-primary-deep);
  font-size: clamp(38px, 5vw, 62px);
  line-height: var(--jiyu-line-display);
  letter-spacing: var(--jiyu-letter-display);
}
.page-heading p:not(.kicker) {
  margin: 0;
  color: var(--jiyu-color-muted);
}
.page-heading a {
  color: var(--jiyu-color-primary);
  text-decoration: none;
}
.kicker,
.empty-kicker {
  margin: 0;
  color: var(--jiyu-color-primary);
  font-size: var(--jiyu-font-label);
  font-weight: var(--jiyu-font-weight-headline);
  letter-spacing: var(--jiyu-letter-label);
}
.status-tabs {
  display: flex;
  gap: var(--jiyu-space-xs);
  margin-bottom: var(--jiyu-space-lg);
  overflow-x: auto;
  padding-bottom: var(--jiyu-space-xs);
}
.status-tabs button {
  flex: 0 0 auto;
  min-height: 36px;
  padding: 0 var(--jiyu-space-md);
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-pill);
  color: var(--jiyu-color-muted);
  background: var(--jiyu-color-surface);
  cursor: pointer;
  font: inherit;
}
.status-tabs button.active {
  border-color: var(--jiyu-color-primary);
  color: var(--jiyu-color-primary-deep);
  background: var(--jiyu-color-surface-soft);
  font-weight: var(--jiyu-font-weight-title);
}
.filter-note {
  margin: calc(-1 * var(--jiyu-space-sm)) 0 var(--jiyu-space-lg);
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
}
.order-list {
  display: grid;
  gap: var(--jiyu-space-md);
}
.order-card,
.state-card {
  overflow: hidden;
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-lg);
  background: var(--jiyu-color-surface);
  box-shadow: 0 18px 50px rgb(23 50 77 / 5%);
}
.order-card__head,
.order-card__body,
.order-card__actions {
  display: flex;
  align-items: center;
  gap: var(--jiyu-space-md);
}
.order-card__head {
  justify-content: space-between;
  padding: var(--jiyu-space-md) var(--jiyu-space-lg);
  border-bottom: 1px solid var(--jiyu-color-border);
}
.order-card__head > div {
  display: flex;
  flex-wrap: wrap;
  gap: var(--jiyu-space-sm);
}
.order-no {
  color: var(--jiyu-color-primary-deep);
  font-weight: var(--jiyu-font-weight-title);
}
.order-date,
.preview-copy p {
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
}
.status-chip {
  padding: 4px var(--jiyu-space-sm);
  border-radius: var(--jiyu-radius-pill);
  color: var(--jiyu-color-primary);
  background: var(--jiyu-color-surface-soft);
  font-size: var(--jiyu-font-label);
}
.status-pending_payment {
  color: var(--jiyu-color-warning);
}
.status-paid,
.status-shipped,
.status-completed {
  color: var(--jiyu-color-success);
}
.status-cancelled {
  color: var(--jiyu-color-muted);
}
.order-card__body {
  justify-content: space-between;
  padding: var(--jiyu-space-lg);
}
.order-preview {
  display: grid;
  min-width: 0;
  grid-template-columns: 76px minmax(0, 1fr);
  gap: var(--jiyu-space-md);
  align-items: center;
}
.preview-media {
  position: relative;
  display: grid;
  width: 76px;
  aspect-ratio: 1;
  place-items: center;
  overflow: hidden;
  border-radius: var(--jiyu-radius-sm);
  color: var(--jiyu-color-primary);
  background: var(--jiyu-color-surface-soft);
  font-size: 9px;
}
.preview-media img {
  position: absolute;
  inset: 0;
  z-index: 1;
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.preview-copy {
  min-width: 0;
}
.preview-copy h2 {
  margin: 0 0 var(--jiyu-space-xs);
  overflow: hidden;
  color: var(--jiyu-color-primary-deep);
  font-size: var(--jiyu-font-title);
  text-overflow: ellipsis;
  white-space: nowrap;
}
.preview-copy p {
  margin: 0;
}
.order-total {
  display: grid;
  justify-items: end;
  gap: var(--jiyu-space-xs);
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
}
.order-total strong {
  color: var(--jiyu-color-primary);
  font-size: var(--jiyu-font-headline);
  font-variant-numeric: tabular-nums;
}
.order-card__actions {
  justify-content: end;
  padding: var(--jiyu-space-md) var(--jiyu-space-lg);
  border-top: 1px solid var(--jiyu-color-border);
}
.action-link {
  display: inline-flex;
  align-items: center;
  min-height: 34px;
  padding: 0 var(--jiyu-space-md);
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-control);
  color: var(--jiyu-color-primary-deep);
  text-decoration: none;
}
.action-link--primary {
  border-color: var(--jiyu-color-primary);
  color: var(--on-primary, var(--jiyu-color-surface));
  background: var(--jiyu-color-primary);
}
.state-card {
  padding: var(--jiyu-space-section) var(--jiyu-space-lg);
  text-align: center;
}
.state-card h2 {
  margin: var(--jiyu-space-sm) 0;
  color: var(--jiyu-color-primary-deep);
}
.state-card p:not(.empty-kicker) {
  color: var(--jiyu-color-muted);
}
.order-skeleton {
  display: grid;
  gap: var(--jiyu-space-md);
}
.order-skeleton > div {
  min-height: 180px;
  border-radius: var(--jiyu-radius-lg);
  background: linear-gradient(
    90deg,
    var(--jiyu-color-surface-soft),
    var(--jiyu-color-bg),
    var(--jiyu-color-surface-soft)
  );
  background-size: 200% 100%;
}
.pagination-wrap {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--jiyu-space-md);
  margin-top: var(--jiyu-space-xl);
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
}
@media (max-width: 700px) {
  .orders-shell {
    width: min(calc(100% - 2 * var(--jiyu-space-md)), 1080px);
    padding-top: var(--jiyu-space-xl);
  }
  .page-heading,
  .order-card__body,
  .pagination-wrap {
    align-items: stretch;
    flex-direction: column;
  }
  .order-card__body {
    gap: var(--jiyu-space-lg);
  }
  .order-total {
    justify-items: start;
  }
  .order-card__actions {
    justify-content: stretch;
  }
  .action-link {
    flex: 1;
    justify-content: center;
  }
}
</style>
