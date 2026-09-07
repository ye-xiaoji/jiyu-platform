<script setup lang="ts">
import { computed, onMounted, ref } from "vue";
import { useRoute, useRouter } from "vue-router";
import { ElMessage, ElMessageBox } from "element-plus";
import { ApiError, cancelOrder, getOrderDetail, payOrder } from "@jiyu/api-client";
import { formatPriceCents, ORDER_STATUS_TEXT, type OrderDetailView as OrderDetail } from "@jiyu/shared";
import SiteHeader from "../../components/SiteHeader.vue";

const route = useRoute();
const router = useRouter();
const order = ref<OrderDetail>();
const loading = ref(true);
const error = ref("");
const paying = ref<"SUCCESS" | "FAILURE">();
const cancelling = ref(false);
const isPending = computed(() => order.value?.status === "PENDING_PAYMENT");

function formatDate(value: string) {
  return new Date(value).toLocaleString("zh-CN", { dateStyle: "medium", timeStyle: "short" });
}

function specText(spec: Record<string, string>) {
  return Object.entries(spec).map(([key, value]) => `${key}：${value}`).join(" / ");
}

async function loadOrder() {
  loading.value = true;
  error.value = "";
  const id = Number(route.params.id);
  try {
    order.value = (await getOrderDetail(id)).data;
  } catch (cause) {
    error.value = cause instanceof ApiError ? cause.message : "订单加载失败，请重试";
  } finally {
    loading.value = false;
  }
}

async function simulate(result: "SUCCESS" | "FAILURE") {
  if (!order.value || paying.value) return;
  paying.value = result;
  try {
    order.value = (await payOrder(order.value.id, result)).data;
    if (result === "SUCCESS") ElMessage.success("模拟支付成功");
  } catch (cause) {
    ElMessage.error(cause instanceof ApiError ? cause.message : "支付请求失败，请重试");
  } finally {
    paying.value = undefined;
  }
}

async function cancelCurrent() {
  if (!order.value || cancelling.value) return;
  try {
    await ElMessageBox.confirm("取消后库存会回补，确认取消该订单吗？", "取消订单", {
      confirmButtonText: "确认取消",
      cancelButtonText: "暂不取消",
      type: "warning",
    });
  } catch {
    return;
  }
  cancelling.value = true;
  try {
    await cancelOrder(order.value.id);
    ElMessage.success("订单已取消，库存已回补");
    await router.push("/orders");
  } catch (cause) {
    ElMessage.error(cause instanceof ApiError ? cause.message : "取消失败，请重试");
  } finally {
    cancelling.value = false;
  }
}

onMounted(loadOrder);
</script>

<template>
  <main class="order-detail-page">
    <SiteHeader bordered />
    <section class="detail-shell">
      <div v-if="loading" class="state-card">正在加载订单…</div>
      <div v-else-if="error" class="state-card"><h2>{{ error }}</h2><el-button type="primary" @click="loadOrder">重新加载</el-button></div>
      <template v-else-if="order">
        <div class="page-heading"><div><p class="kicker">ORDER DETAIL</p><h1>订单详情</h1><p>订单号 {{ order.orderNo }} · {{ formatDate(order.createdAt) }}</p></div><RouterLink to="/orders">返回订单列表</RouterLink></div>
        <section class="status-card" :class="`status-${order.status.toLowerCase()}`"><span>当前状态</span><strong>{{ ORDER_STATUS_TEXT[order.status] }}</strong><p v-if="order.status === 'PENDING_PAYMENT'">请完成沙箱支付，或取消订单释放库存。</p><p v-else-if="order.status === 'PAID'">订单已支付，发货跟踪将在后台订单管理轮接入。</p><p v-else>订单已取消，相关库存已回补。</p></section>
        <section class="panel">
          <div class="panel-heading"><h2>商品快照</h2><span>{{ order.items.length }} 个 SKU</span></div>
          <div v-for="item in order.items" :key="item.skuId" class="detail-item"><div class="item-image"><img :src="item.coverUrl" :alt="item.title" /></div><div class="item-info"><strong>{{ item.title }}</strong><span>{{ item.specLabel }}<template v-if="specText(item.spec)"> · {{ specText(item.spec) }}</template></span><span>单价 {{ formatPriceCents(item.priceCents) }} × {{ item.quantity }}</span></div><strong>{{ formatPriceCents(item.subtotalCents) }}</strong></div>
          <div class="total-row"><span>订单合计</span><strong>{{ formatPriceCents(order.totalPriceCents) }}</strong></div>
        </section>
        <section class="bottom-grid"><div class="panel"><div class="panel-heading"><h2>联系信息</h2></div><dl><dt>联系人</dt><dd>{{ order.contactName }}</dd><dt>联系邮箱</dt><dd>{{ order.contactEmail }}</dd><dt v-if="order.remark">备注</dt><dd v-if="order.remark">{{ order.remark }}</dd><dt v-if="order.paidAt">支付时间</dt><dd v-if="order.paidAt">{{ formatDate(order.paidAt) }}</dd></dl></div><div v-if="isPending" class="panel action-panel"><h2>沙箱支付</h2><p>仅用于联调状态机，不会产生真实扣款。</p><div class="action-buttons"><el-button type="primary" :loading="paying === 'SUCCESS'" :disabled="Boolean(paying)" @click="simulate('SUCCESS')">模拟支付成功</el-button><el-button :loading="paying === 'FAILURE'" :disabled="Boolean(paying)" @click="simulate('FAILURE')">模拟支付失败</el-button><el-button text type="danger" :loading="cancelling" :disabled="Boolean(paying)" @click="cancelCurrent">取消订单</el-button></div></div></section>
      </template>
    </section>
  </main>
</template>

<style scoped>
.order-detail-page { min-height: 100vh; background: var(--jiyu-color-bg); color: var(--jiyu-color-ink); }
.detail-shell { width: min(calc(100% - 2 * var(--jiyu-space-lg)), 960px); margin: 0 auto; padding: var(--jiyu-space-section) 0; }
.page-heading { display: flex; align-items: end; justify-content: space-between; gap: var(--jiyu-space-lg); margin-bottom: var(--jiyu-space-lg); }
.page-heading h1 { margin: var(--jiyu-space-sm) 0; color: var(--jiyu-color-primary-deep); font-size: var(--jiyu-font-display); }
.page-heading p:not(.kicker) { margin: 0; color: var(--jiyu-color-muted); }
.page-heading a { color: var(--jiyu-color-primary); text-decoration: none; }
.kicker { margin: 0; color: var(--jiyu-color-primary); font-size: var(--jiyu-font-label); font-weight: var(--jiyu-font-weight-headline); letter-spacing: var(--jiyu-letter-label); }
.status-card, .panel, .state-card { padding: var(--jiyu-space-lg); border: 1px solid var(--jiyu-color-border); border-radius: var(--jiyu-radius-md); background: var(--jiyu-color-surface); }
.status-card { margin-bottom: var(--jiyu-space-lg); }
.status-card > span { display: block; color: var(--jiyu-color-muted); font-size: var(--jiyu-font-label); }
.status-card strong { display: block; margin-top: var(--jiyu-space-xs); font-size: var(--jiyu-font-headline); }
.status-card p, .action-panel p { color: var(--jiyu-color-muted); }
.status-pending_payment strong { color: var(--jiyu-color-warning); }
.status-paid strong { color: var(--jiyu-color-success); }
.status-cancelled strong { color: var(--jiyu-color-muted); }
.panel-heading { display: flex; align-items: center; justify-content: space-between; margin-bottom: var(--jiyu-space-lg); }
.panel-heading h2, .action-panel h2 { margin: 0; color: var(--jiyu-color-primary-deep); font-size: var(--jiyu-font-headline); }
.panel-heading span { color: var(--jiyu-color-muted); font-size: var(--jiyu-font-label); }
.detail-item { display: grid; grid-template-columns: 72px minmax(0, 1fr) auto; align-items: center; gap: var(--jiyu-space-md); padding: var(--jiyu-space-md) 0; border-bottom: 1px solid var(--jiyu-color-border); }
.item-image { width: 72px; height: 56px; overflow: hidden; border-radius: var(--jiyu-radius-sm); background: var(--jiyu-color-surface-soft); }
.item-image img { width: 100%; height: 100%; object-fit: cover; }
.item-info { display: grid; gap: var(--jiyu-space-xs); }
.item-info strong { color: var(--jiyu-color-primary-deep); }
.item-info span { color: var(--jiyu-color-muted); font-size: var(--jiyu-font-label); }
.total-row { display: flex; justify-content: space-between; margin-top: var(--jiyu-space-lg); color: var(--jiyu-color-muted); }
.total-row strong { color: var(--jiyu-color-primary); font-size: var(--jiyu-font-headline); }
.bottom-grid { display: grid; grid-template-columns: 1fr 1fr; gap: var(--jiyu-space-lg); margin-top: var(--jiyu-space-lg); }
dl { display: grid; grid-template-columns: 96px 1fr; gap: var(--jiyu-space-sm); margin: 0; }
dt { color: var(--jiyu-color-muted); } dd { margin: 0; }
.action-buttons { display: flex; flex-wrap: wrap; gap: var(--jiyu-space-sm); }
.state-card { text-align: center; }
.state-card h2 { color: var(--jiyu-color-primary-deep); }
@media (max-width: 680px) { .page-heading { align-items: start; flex-direction: column; } .bottom-grid { grid-template-columns: 1fr; } .detail-item { grid-template-columns: 56px minmax(0, 1fr); } .detail-item > strong { grid-column: 2; } .item-image { width: 56px; height: 48px; } }
</style>
