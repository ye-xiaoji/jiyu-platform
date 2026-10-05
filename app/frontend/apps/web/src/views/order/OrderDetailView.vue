<script setup lang="ts">
import { computed, onMounted, ref } from "vue";
import { useRoute, useRouter } from "vue-router";
import { ElMessage, ElMessageBox } from "element-plus";
import { ApiError, cancelOrder, getOrderDetail, payOrder } from "@jiyu/api-client";
import {
  formatPriceCents,
  ORDER_STATUS_TEXT,
  type OrderDetailView as OrderDetail,
} from "@jiyu/shared";
import SiteHeader from "../../components/SiteHeader.vue";
import { safeMediaUrl } from "../../utils/media";

type TimelineEvent = {
  title: string;
  note: string;
  time?: string;
};

const route = useRoute();
const router = useRouter();
const order = ref<OrderDetail>();
const loading = ref(true);
const notFound = ref(false);
const error = ref("");
const paying = ref<"SUCCESS" | "FAILURE">();
const cancelling = ref(false);
const isPending = computed(() => order.value?.status === "PENDING_PAYMENT");

const timeline = computed<TimelineEvent[]>(() => {
  if (!order.value) return [];
  const events: TimelineEvent[] = [
    {
      title: "订单已创建",
      note: "商品快照已由服务端锁定",
      time: formatDate(order.value.createdAt),
    },
  ];
  if (order.value.paidAt) {
    events.push({
      title: "支付已完成",
      note: "沙箱支付结果已记录",
      time: formatDate(order.value.paidAt),
    });
  }
  switch (order.value.status) {
    case "PENDING_PAYMENT":
      events.push({ title: "等待支付", note: "可在本页执行沙箱支付或取消订单" });
      break;
    case "PAID":
      events.push({ title: "已支付", note: "等待后台履约处理" });
      break;
    case "SHIPPED":
      events.push({ title: "已发货", note: "履约状态由服务端返回" });
      break;
    case "COMPLETED":
      events.push({ title: "已完成", note: "订单服务端状态已完结" });
      break;
    case "CANCELLED":
      events.push({ title: "已取消", note: "相关库存由服务端回补" });
      break;
  }
  return events;
});

function formatDate(value: string) {
  return new Date(value).toLocaleString("zh-CN", { dateStyle: "medium", timeStyle: "short" });
}

function specText(spec: Record<string, string>) {
  return Object.entries(spec)
    .map(([key, value]) => `${key}：${value}`)
    .join(" / ");
}

function imageError(event: Event) {
  (event.target as HTMLImageElement).style.display = "none";
}

function statusDescription(status: OrderDetail["status"]) {
  switch (status) {
    case "PENDING_PAYMENT":
      return "请完成沙箱支付，或取消订单释放库存。";
    case "PAID":
      return "订单已支付，等待后台履约处理。";
    case "SHIPPED":
      return "订单已发货，当前页面仅展示服务端返回的履约状态。";
    case "COMPLETED":
      return "订单已完成。";
    case "CANCELLED":
      return "订单已取消，相关库存已回补。";
  }
}

async function loadOrder() {
  loading.value = true;
  error.value = "";
  notFound.value = false;
  const id = Number(route.params.id);
  try {
    order.value = (await getOrderDetail(id)).data;
  } catch (cause) {
    if (
      cause instanceof ApiError &&
      (cause.status === 403 || cause.status === 404 || cause.code === "ORDER_NOT_FOUND")
    ) {
      notFound.value = true;
    } else {
      error.value = cause instanceof ApiError ? cause.message : "订单加载失败，请重试";
    }
  } finally {
    loading.value = false;
  }
}

async function simulate(result: "SUCCESS" | "FAILURE") {
  if (!order.value || paying.value || cancelling.value) return;
  paying.value = result;
  try {
    order.value = (await payOrder(order.value.id, result)).data;
    if (result === "SUCCESS") ElMessage.success("模拟支付成功");
    else ElMessage.warning("模拟支付失败，订单状态以服务端返回为准");
  } catch (cause) {
    ElMessage.error(cause instanceof ApiError ? cause.message : "支付请求失败，请重试");
  } finally {
    paying.value = undefined;
  }
}

async function cancelCurrent() {
  if (!order.value || cancelling.value || paying.value) return;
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
      <div v-if="loading" class="detail-skeleton" aria-label="订单详情加载中">
        <div v-for="index in 4" :key="index" />
      </div>
      <div v-else-if="notFound" class="state-card">
        <p class="empty-kicker">ORDER UNAVAILABLE</p>
        <h1>订单不存在或无权查看</h1>
        <p>该订单不属于当前账号，或已被服务端移除。</p>
        <el-button type="primary" @click="router.push('/orders')">返回订单列表</el-button>
      </div>
      <div v-else-if="error" class="state-card">
        <p class="empty-kicker">ORDER UNAVAILABLE</p>
        <h1>{{ error }}</h1>
        <p>当前页面不会用本地状态替代服务端订单状态。</p>
        <el-button type="primary" @click="loadOrder">重新加载</el-button>
      </div>

      <template v-else-if="order">
        <header class="page-heading">
          <div>
            <p class="kicker">ORDER DETAIL</p>
            <h1>订单详情</h1>
            <p>订单号 {{ order.orderNo }} · {{ formatDate(order.createdAt) }}</p>
          </div>
          <RouterLink to="/orders">返回订单列表</RouterLink>
        </header>

        <div class="order-layout">
          <div class="order-main">
            <section class="status-card" :class="`status-${order.status.toLowerCase()}`">
              <span>当前状态</span>
              <strong>{{ ORDER_STATUS_TEXT[order.status] }}</strong>
              <p>{{ statusDescription(order.status) }}</p>
            </section>

            <section class="panel">
              <div class="panel-heading">
                <div>
                  <p class="kicker">ORDER TIMELINE</p>
                  <h2>状态时间线</h2>
                </div>
                <span>{{ timeline.length }} 个节点</span>
              </div>
              <ol class="timeline">
                <li v-for="(event, index) in timeline" :key="`${event.title}-${index}`">
                  <span class="timeline-dot" />
                  <div>
                    <strong>{{ event.title }}</strong>
                    <p>{{ event.note }}</p>
                    <small v-if="event.time">{{ event.time }}</small>
                  </div>
                </li>
              </ol>
            </section>

            <section class="panel">
              <div class="panel-heading">
                <div>
                  <p class="kicker">PRODUCT SNAPSHOT</p>
                  <h2>商品快照</h2>
                </div>
                <span>{{ order.items.length }} 个 SKU</span>
              </div>
              <article v-for="item in order.items" :key="item.skuId" class="detail-item">
                <div class="item-image">
                  <img
                    v-if="safeMediaUrl(item.coverUrl)"
                    :src="safeMediaUrl(item.coverUrl) || undefined"
                    :alt="item.title"
                    loading="lazy"
                    @error="imageError"
                  />
                  <span>机域 / ORDER</span>
                </div>
                <div class="item-info">
                  <strong>{{ item.title }}</strong>
                  <span>
                    {{ item.specLabel }}
                    <template v-if="specText(item.spec)"> · {{ specText(item.spec) }}</template>
                  </span>
                  <span>单价 {{ formatPriceCents(item.priceCents) }} × {{ item.quantity }}</span>
                </div>
                <strong>{{ formatPriceCents(item.subtotalCents) }}</strong>
              </article>
              <div class="total-row">
                <span>服务端订单合计</span>
                <strong>{{ formatPriceCents(order.totalPriceCents) }}</strong>
              </div>
            </section>
          </div>

          <aside class="order-side">
            <section class="panel">
              <div class="panel-heading">
                <div>
                  <p class="kicker">FULFILLMENT</p>
                  <h2>履约信息</h2>
                </div>
              </div>
              <dl>
                <div>
                  <dt>联系人</dt>
                  <dd>{{ order.contactName }}</dd>
                </div>
                <div>
                  <dt>联系邮箱</dt>
                  <dd>{{ order.contactEmail }}</dd>
                </div>
                <div v-if="order.remark">
                  <dt>备注</dt>
                  <dd>{{ order.remark }}</dd>
                </div>
                <div>
                  <dt>创建时间</dt>
                  <dd>{{ formatDate(order.createdAt) }}</dd>
                </div>
                <div v-if="order.paidAt">
                  <dt>支付时间</dt>
                  <dd>{{ formatDate(order.paidAt) }}</dd>
                </div>
              </dl>
            </section>

            <section v-if="isPending" class="panel action-panel">
              <p class="kicker">SANDBOX PAYMENT</p>
              <h2>模拟支付</h2>
              <p>仅用于联调订单状态机，不会产生真实扣款。</p>
              <div class="action-buttons">
                <el-button
                  type="primary"
                  :loading="paying === 'SUCCESS'"
                  :disabled="Boolean(paying) || cancelling"
                  @click="simulate('SUCCESS')"
                >
                  模拟支付成功
                </el-button>
                <el-button
                  :loading="paying === 'FAILURE'"
                  :disabled="Boolean(paying) || cancelling"
                  @click="simulate('FAILURE')"
                >
                  模拟支付失败
                </el-button>
                <el-button
                  text
                  type="danger"
                  :loading="cancelling"
                  :disabled="Boolean(paying) || cancelling"
                  @click="cancelCurrent"
                >
                  取消订单
                </el-button>
              </div>
            </section>

            <section v-else class="panel state-note">
              <p class="kicker">ORDER STATE</p>
              <h2>当前无待支付操作</h2>
              <p>订单状态由服务端返回，页面不提供伪造的发货或完成按钮。</p>
            </section>
          </aside>
        </div>
      </template>
    </section>
  </main>
</template>

<style scoped>
.order-detail-page {
  min-height: 100vh;
  color: var(--jiyu-color-ink);
  background:
    radial-gradient(
      circle at 92% 0%,
      color-mix(in srgb, var(--jiyu-color-mint) 34%, transparent),
      transparent 28rem
    ),
    var(--jiyu-color-bg);
}
.detail-shell {
  width: min(calc(100% - 2 * var(--jiyu-space-lg)), 1180px);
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
.order-layout {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 340px;
  gap: var(--jiyu-space-lg);
  align-items: start;
}
.order-main,
.order-side {
  display: grid;
  gap: var(--jiyu-space-lg);
}
.status-card,
.panel,
.state-card {
  padding: var(--jiyu-space-lg);
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-lg);
  background: var(--jiyu-color-surface);
  box-shadow: 0 18px 50px rgb(23 50 77 / 5%);
}
.status-card > span {
  display: block;
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
}
.status-card strong {
  display: block;
  margin-top: var(--jiyu-space-xs);
  font-size: var(--jiyu-font-headline);
}
.status-card p,
.action-panel p,
.state-note p {
  color: var(--jiyu-color-muted);
  line-height: var(--jiyu-line-body);
}
.status-pending_payment strong {
  color: var(--jiyu-color-warning);
}
.status-paid strong,
.status-shipped strong,
.status-completed strong {
  color: var(--jiyu-color-success);
}
.status-cancelled strong {
  color: var(--jiyu-color-muted);
}
.panel-heading {
  display: flex;
  align-items: end;
  justify-content: space-between;
  gap: var(--jiyu-space-md);
  margin-bottom: var(--jiyu-space-lg);
}
.panel-heading h2,
.action-panel h2,
.state-note h2 {
  margin: var(--jiyu-space-xs) 0 0;
  color: var(--jiyu-color-primary-deep);
  font-size: var(--jiyu-font-headline);
}
.panel-heading > span {
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
}
.timeline {
  display: grid;
  gap: 0;
  margin: 0;
  padding: 0;
  list-style: none;
}
.timeline li {
  position: relative;
  display: grid;
  grid-template-columns: 18px minmax(0, 1fr);
  gap: var(--jiyu-space-sm);
  padding-bottom: var(--jiyu-space-lg);
}
.timeline li:not(:last-child)::before {
  position: absolute;
  top: 10px;
  bottom: 0;
  left: 5px;
  width: 1px;
  background: var(--jiyu-color-border-strong);
  content: "";
}
.timeline-dot {
  position: relative;
  z-index: 1;
  width: 11px;
  height: 11px;
  margin-top: 3px;
  border: 2px solid var(--jiyu-color-surface);
  border-radius: 50%;
  background: var(--jiyu-color-primary);
  box-shadow: 0 0 0 1px var(--jiyu-color-primary);
}
.timeline strong {
  color: var(--jiyu-color-primary-deep);
}
.timeline p {
  margin: var(--jiyu-space-xs) 0 0;
  color: var(--jiyu-color-muted);
}
.timeline small {
  display: block;
  margin-top: var(--jiyu-space-xs);
  color: var(--jiyu-color-muted);
}
.detail-item {
  display: grid;
  min-width: 0;
  grid-template-columns: 76px minmax(0, 1fr) auto;
  gap: var(--jiyu-space-md);
  align-items: center;
  padding: var(--jiyu-space-md) 0;
  border-bottom: 1px solid var(--jiyu-color-border);
}
.item-image {
  position: relative;
  display: grid;
  width: 76px;
  aspect-ratio: 4 / 3;
  place-items: center;
  overflow: hidden;
  border-radius: var(--jiyu-radius-sm);
  color: var(--jiyu-color-primary);
  background: var(--jiyu-color-surface-soft);
  font-size: 9px;
}
.item-image img {
  position: absolute;
  inset: 0;
  z-index: 1;
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.item-info {
  display: grid;
  min-width: 0;
  gap: var(--jiyu-space-xs);
}
.item-info strong {
  color: var(--jiyu-color-primary-deep);
}
.item-info span {
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
}
.total-row {
  display: flex;
  justify-content: space-between;
  gap: var(--jiyu-space-md);
  margin-top: var(--jiyu-space-lg);
  padding-top: var(--jiyu-space-lg);
  border-top: 1px solid var(--jiyu-color-border);
  color: var(--jiyu-color-muted);
}
.total-row strong {
  color: var(--jiyu-color-primary);
  font-size: var(--jiyu-font-headline);
}
.order-side dl {
  display: grid;
  gap: var(--jiyu-space-sm);
  margin: 0;
}
.order-side dl > div {
  display: grid;
  gap: var(--jiyu-space-xs);
  padding-bottom: var(--jiyu-space-sm);
  border-bottom: 1px solid var(--jiyu-color-border);
}
.order-side dt {
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
}
.order-side dd {
  margin: 0;
  overflow-wrap: anywhere;
}
.action-buttons {
  display: grid;
  gap: var(--jiyu-space-sm);
  margin-top: var(--jiyu-space-md);
}
.action-buttons .el-button {
  width: 100%;
  margin-left: 0;
}
.state-card {
  text-align: center;
}
.state-card h1 {
  margin: var(--jiyu-space-sm) 0;
  color: var(--jiyu-color-primary-deep);
  font-size: clamp(30px, 5vw, 46px);
}
.state-card p:not(.empty-kicker) {
  color: var(--jiyu-color-muted);
}
.detail-skeleton {
  display: grid;
  gap: var(--jiyu-space-lg);
}
.detail-skeleton > div {
  min-height: 150px;
  border-radius: var(--jiyu-radius-lg);
  background: linear-gradient(
    90deg,
    var(--jiyu-color-surface-soft),
    var(--jiyu-color-bg),
    var(--jiyu-color-surface-soft)
  );
  background-size: 200% 100%;
}
@media (max-width: 980px) {
  .order-layout {
    grid-template-columns: 1fr;
  }
}
@media (max-width: 680px) {
  .detail-shell {
    width: min(calc(100% - 2 * var(--jiyu-space-md)), 1180px);
    padding-top: var(--jiyu-space-xl);
  }
  .page-heading {
    align-items: start;
    flex-direction: column;
  }
  .detail-item {
    grid-template-columns: 64px minmax(0, 1fr);
  }
  .item-image {
    width: 64px;
  }
  .detail-item > strong {
    grid-column: 2;
    justify-self: end;
  }
}
</style>
