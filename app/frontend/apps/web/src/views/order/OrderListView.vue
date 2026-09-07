<script setup lang="ts">
import { onMounted, ref } from "vue";
import { ApiError, getOrderList } from "@jiyu/api-client";
import { formatPriceCents, ORDER_STATUS_TEXT, type OrderSummary, type PageResult } from "@jiyu/shared";
import SiteHeader from "../../components/SiteHeader.vue";

const loading = ref(true);
const error = ref("");
const orders = ref<PageResult<OrderSummary>>({ items: [], page: 1, size: 20, total: 0 });

function formatDate(value: string) {
  return new Date(value).toLocaleString("zh-CN", { dateStyle: "medium", timeStyle: "short" });
}

async function loadOrders() {
  loading.value = true;
  error.value = "";
  try {
    orders.value = (await getOrderList()).data;
  } catch (cause) {
    error.value = cause instanceof ApiError ? cause.message : "订单加载失败，请重试";
  } finally {
    loading.value = false;
  }
}

onMounted(loadOrders);
</script>

<template>
  <main class="orders-page">
    <SiteHeader bordered />
    <section class="orders-shell">
      <div class="page-heading">
        <div><p class="kicker">YOUR ORDERS</p><h1>我的订单</h1><p>查看订单快照与沙箱支付状态。</p></div>
        <RouterLink to="/mall">继续逛商城</RouterLink>
      </div>
      <div v-if="loading" class="state-card">正在加载订单…</div>
      <div v-else-if="error" class="state-card"><h2>{{ error }}</h2><el-button type="primary" @click="loadOrders">重新加载</el-button></div>
      <div v-else-if="orders.items.length === 0" class="state-card"><h2>还没有订单</h2><p>去商城挑选你的第一件机器人装备吧。</p><el-button type="primary" @click="$router.push('/mall')">去逛逛</el-button></div>
      <section v-else class="order-list" aria-label="订单列表">
        <RouterLink v-for="order in orders.items" :key="order.id" class="order-card" :to="`/orders/${order.id}`">
          <div class="order-card-head"><span>订单号 {{ order.orderNo }}</span><strong :class="`status-${order.status.toLowerCase()}`">{{ ORDER_STATUS_TEXT[order.status] }}</strong></div>
          <div class="order-card-body"><span>{{ order.itemCount }} 件商品 · {{ formatDate(order.createdAt) }}</span><strong>{{ formatPriceCents(order.totalPriceCents) }}</strong><span class="arrow">查看详情 →</span></div>
        </RouterLink>
      </section>
    </section>
  </main>
</template>

<style scoped>
.orders-page { min-height: 100vh; background: var(--jiyu-color-bg); color: var(--jiyu-color-ink); }
.orders-shell { width: min(calc(100% - 2 * var(--jiyu-space-lg)), 960px); margin: 0 auto; padding: var(--jiyu-space-section) 0; }
.page-heading { display: flex; align-items: end; justify-content: space-between; gap: var(--jiyu-space-lg); margin-bottom: var(--jiyu-space-xl); }
.page-heading h1 { margin: var(--jiyu-space-sm) 0; color: var(--jiyu-color-primary-deep); font-size: var(--jiyu-font-display); }
.page-heading p:not(.kicker) { margin: 0; color: var(--jiyu-color-muted); }
.page-heading a { color: var(--jiyu-color-primary); text-decoration: none; }
.kicker { margin: 0; color: var(--jiyu-color-primary); font-size: var(--jiyu-font-label); font-weight: var(--jiyu-font-weight-headline); letter-spacing: var(--jiyu-letter-label); }
.order-list { display: grid; gap: var(--jiyu-space-sm); }
.order-card, .state-card { padding: var(--jiyu-space-lg); border: 1px solid var(--jiyu-color-border); border-radius: var(--jiyu-radius-md); background: var(--jiyu-color-surface); }
.order-card { color: inherit; text-decoration: none; transition: border-color .2s ease, transform .2s ease; }
.order-card:hover { border-color: var(--jiyu-color-primary); transform: translateY(-1px); }
.order-card-head, .order-card-body { display: flex; align-items: center; gap: var(--jiyu-space-md); }
.order-card-head { justify-content: space-between; color: var(--jiyu-color-muted); font-size: var(--jiyu-font-label); }
.order-card-body { margin-top: var(--jiyu-space-lg); color: var(--jiyu-color-muted); }
.order-card-body strong { color: var(--jiyu-color-primary-deep); font-size: var(--jiyu-font-headline); }
.arrow { margin-left: auto; color: var(--jiyu-color-primary); }
.status-pending_payment { color: var(--jiyu-color-warning); }
.status-paid { color: var(--jiyu-color-success); }
.status-cancelled { color: var(--jiyu-color-muted); }
.state-card { text-align: center; }
.state-card h2 { color: var(--jiyu-color-primary-deep); }
.state-card p { color: var(--jiyu-color-muted); }
@media (max-width: 600px) { .page-heading { align-items: start; flex-direction: column; } .order-card-body { align-items: start; flex-wrap: wrap; } .arrow { width: 100%; margin-left: 0; } }
</style>
