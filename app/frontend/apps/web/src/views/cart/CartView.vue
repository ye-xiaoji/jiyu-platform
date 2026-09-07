<script setup lang="ts">
import { computed, onMounted, ref } from "vue";
import { useRouter } from "vue-router";
import { ElMessage, ElMessageBox } from "element-plus";
import { ApiError, getCart, removeCartItem, updateCartItem } from "@jiyu/api-client";
import {
  formatPriceCents,
  type CartItemState,
  type CartItemView,
  type CartSummary,
} from "@jiyu/shared";
import SiteHeader from "../../components/SiteHeader.vue";
import { useCartStore } from "../../stores/cart";

const cart = useCartStore();
const router = useRouter();
const summary = ref<CartSummary>({ items: [], totalPriceCents: 0 });
const loading = ref(true);
const error = ref(false);
const updateTimers = new Map<number, ReturnType<typeof setTimeout>>();
let updateSeq = 0;

const canCheckout = computed(
  () =>
    summary.value.items.length > 0 && summary.value.items.every((item) => isAvailable(item)),
);

const stateText: Record<CartItemState, string> = {
  AVAILABLE: "可购买",
  PRODUCT_OFF_SHELF: "商品已下架",
  SKU_DISABLED: "规格暂不可用",
  OUT_OF_STOCK: "暂时无货",
};

function isAvailable(item: CartItemView) {
  return item.state === "AVAILABLE";
}

function syncCount() {
  cart.setCount(summary.value.items.reduce((sum, item) => sum + item.quantity, 0));
}

async function loadCart() {
  loading.value = true;
  error.value = false;
  try {
    const response = await getCart();
    summary.value = response.data;
    syncCount();
  } catch (cause) {
    error.value = true;
    ElMessage.error(cause instanceof ApiError ? cause.message : "购物车加载失败，请重试");
  } finally {
    loading.value = false;
  }
}

function handleQuantityChange(item: CartItemView, value: number | undefined) {
  if (value === undefined || !isAvailable(item)) return;
  const timer = updateTimers.get(item.id);
  if (timer) clearTimeout(timer);
  item.quantity = value;
  const seq = ++updateSeq;
  updateTimers.set(
    item.id,
    setTimeout(async () => {
      try {
        await updateCartItem(item.id, value);
        if (seq === updateSeq) await loadCart();
      } catch (cause) {
        if (seq !== updateSeq) return;
        ElMessage.error(cause instanceof ApiError ? cause.message : "数量更新失败，请重试");
        await loadCart();
      }
    }, 300),
  );
}

function handleQuantityChangeEvent(item: CartItemView, value: number | null | undefined) {
  handleQuantityChange(item, value ?? undefined);
}

async function removeItem(item: CartItemView) {
  try {
    await ElMessageBox.confirm(`确认移除“${item.title}”吗？`, "移除购物车条目", {
      confirmButtonText: "移除",
      cancelButtonText: "取消",
      type: "warning",
    });
    await removeCartItem(item.id);
    await loadCart();
  } catch (cause) {
    if (cause !== "cancel" && cause !== "close") {
      ElMessage.error(cause instanceof ApiError ? cause.message : "移除失败，请重试");
    }
  }
}

function handleImageError(event: Event) {
  (event.target as HTMLImageElement).style.display = "none";
}

async function goCheckout() {
  if (!canCheckout.value) {
    ElMessage.warning("购物车中有暂不可购买的商品，请先移除后再结算");
    return;
  }
  await router.push("/checkout");
}

onMounted(loadCart);
</script>

<template>
  <main class="cart-page">
    <SiteHeader bordered />
    <section class="cart-shell">
      <div class="cart-heading">
        <div>
          <p class="kicker">YOUR ROBOTICS CART</p>
          <h1>购物车</h1>
          <p>确认你的机器人装备，实时价格与可用状态将在这里更新。</p>
        </div>
        <span v-if="!loading && !error" class="item-count">{{ summary.items.length }} 个条目</span>
      </div>

      <div v-if="loading" class="cart-skeleton" aria-label="购物车加载中">
        <div v-for="index in 3" :key="index" class="skeleton-row" />
      </div>
      <div v-else-if="error" class="empty-state">
        <h2>购物车暂时无法加载</h2>
        <p>请检查服务状态后重试。</p>
        <el-button type="primary" @click="loadCart">重新加载</el-button>
      </div>
      <div v-else-if="summary.items.length === 0" class="empty-state">
        <h2>购物车还是空的</h2>
        <p>去商城挑选一些适合你项目的机器人装备吧。</p>
        <el-button type="primary" @click="$router.push('/mall')">去逛逛</el-button>
      </div>
      <template v-else>
        <section class="cart-list" aria-label="购物车商品">
          <article
            v-for="item in summary.items"
            :key="item.id"
            class="cart-item"
            :class="{ invalid: !isAvailable(item) }"
          >
            <div class="item-image">
              <img :src="item.coverUrl" :alt="item.title" @error="handleImageError" /><span
                >机域 / ROBOTICS</span
              >
            </div>
            <div class="item-info">
              <span v-if="item.brand" class="brand">{{ item.brand }}</span>
              <h2>{{ item.title }}</h2>
              <p>{{ item.specLabel }}</p>
              <span class="state" :class="`state-${item.state.toLowerCase()}`">{{
                stateText[item.state]
              }}</span>
              <p v-if="!isAvailable(item)" class="invalid-reason">该条目暂不可购买，可直接移除。</p>
            </div>
            <div class="item-price">{{ formatPriceCents(item.unitPriceCents) }}</div>
            <el-input-number
              :model-value="item.quantity"
              :min="1"
              :max="Math.max(item.maxBuyQty, 1)"
              :disabled="!isAvailable(item)"
              controls-position="right"
              @change="handleQuantityChangeEvent(item, $event)"
            />
            <div class="item-subtotal">{{ formatPriceCents(item.subtotalCents) }}</div>
            <button class="remove-button" type="button" @click="removeItem(item)">移除</button>
          </article>
        </section>
        <section class="cart-summary">
          <div>
            <span>可购买商品合计</span>
            <strong>{{ formatPriceCents(summary.totalPriceCents) }}</strong>
            <small v-if="!canCheckout">请先处理下架、禁用或无货条目</small>
          </div>
          <div class="summary-actions">
            <el-button @click="$router.push('/mall')">继续购物</el-button>
            <el-button type="primary" :disabled="!canCheckout" @click="goCheckout">去结算</el-button>
          </div>
        </section>
      </template>
    </section>
  </main>
</template>

<style scoped>
.cart-page {
  min-height: 100vh;
  background: var(--jiyu-color-bg);
  color: var(--jiyu-color-ink);
}
.cart-shell {
  width: min(calc(100% - 2 * var(--jiyu-space-lg)), 1120px);
  margin: 0 auto;
  padding: var(--jiyu-space-section) 0;
}
.cart-heading {
  display: flex;
  align-items: end;
  justify-content: space-between;
  gap: var(--jiyu-space-lg);
  margin-bottom: var(--jiyu-space-xl);
}
.kicker {
  margin: 0;
  color: var(--jiyu-color-primary);
  font-size: var(--jiyu-font-label);
  font-weight: var(--jiyu-font-weight-headline);
  letter-spacing: var(--jiyu-letter-label);
}
h1 {
  margin: var(--jiyu-space-sm) 0;
  color: var(--jiyu-color-primary-deep);
  font-size: var(--jiyu-font-display);
  line-height: var(--jiyu-line-headline);
}
.cart-heading p:not(.kicker) {
  margin: 0;
  color: var(--jiyu-color-muted);
}
.item-count {
  color: var(--jiyu-color-muted);
}
.cart-list {
  display: grid;
  gap: var(--jiyu-space-sm);
}
.cart-item {
  display: grid;
  grid-template-columns: 112px minmax(200px, 1fr) 120px 150px 120px 56px;
  align-items: center;
  gap: var(--jiyu-space-lg);
  padding: var(--jiyu-space-md);
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-md);
  background: var(--jiyu-color-surface);
}
.cart-item.invalid {
  color: var(--jiyu-color-muted);
  background: var(--jiyu-color-surface-soft);
}
.item-image {
  position: relative;
  display: grid;
  width: 112px;
  height: 84px;
  place-items: center;
  overflow: hidden;
  border-radius: var(--jiyu-radius-sm);
  background: var(--jiyu-color-surface-soft);
  color: var(--jiyu-color-primary);
  font-size: var(--jiyu-font-label);
  text-align: center;
}
.item-image img {
  position: absolute;
  inset: 0;
  z-index: 1;
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.item-info h2 {
  margin: 0 0 var(--jiyu-space-xs);
  color: var(--jiyu-color-primary-deep);
  font-size: var(--jiyu-font-title);
}
.invalid .item-info h2 {
  color: var(--jiyu-color-muted);
}
.item-info p {
  margin: 0 0 var(--jiyu-space-xs);
  color: var(--jiyu-color-muted);
}
.brand {
  color: var(--jiyu-color-primary);
  font-size: var(--jiyu-font-label);
}
.state {
  display: inline-block;
  font-size: var(--jiyu-font-label);
  font-weight: var(--jiyu-font-weight-title);
}
.state-available {
  color: var(--jiyu-color-success);
}
.state-product_off_shelf,
.state-sku_disabled,
.state-out_of_stock {
  color: var(--jiyu-color-muted);
}
.invalid-reason {
  font-size: var(--jiyu-font-label);
}
.item-price,
.item-subtotal {
  color: var(--jiyu-color-primary-deep);
  font-weight: var(--jiyu-font-weight-title);
}
.item-subtotal {
  text-align: right;
}
.remove-button {
  border: 0;
  color: var(--jiyu-color-muted);
  background: transparent;
  cursor: pointer;
  font: inherit;
}
.remove-button:hover {
  color: var(--jiyu-color-primary);
}
.cart-summary {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--jiyu-space-lg);
  margin-top: var(--jiyu-space-xl);
  padding: var(--jiyu-space-lg);
  border-top: 1px solid var(--jiyu-color-border);
}
.cart-summary > div:first-child {
  display: grid;
  gap: var(--jiyu-space-xs);
  color: var(--jiyu-color-muted);
}
.cart-summary strong {
  color: var(--jiyu-color-primary-deep);
  font-size: var(--jiyu-font-headline);
}
.cart-summary small {
  color: var(--jiyu-color-danger);
}
.summary-actions {
  display: flex;
  gap: var(--jiyu-space-sm);
}
.cart-skeleton {
  display: grid;
  min-height: 360px;
  gap: var(--jiyu-space-sm);
}
.skeleton-row {
  min-height: 116px;
  border-radius: var(--jiyu-radius-md);
  background: var(--jiyu-color-surface-soft);
}
.empty-state {
  min-height: 360px;
  padding: var(--jiyu-space-section) var(--jiyu-space-lg);
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-md);
  background: var(--jiyu-color-surface);
  text-align: center;
}
.empty-state h2 {
  color: var(--jiyu-color-primary-deep);
}
.empty-state p {
  margin-bottom: var(--jiyu-space-lg);
  color: var(--jiyu-color-muted);
}
@media (max-width: 880px) {
  .cart-item {
    grid-template-columns: 88px minmax(0, 1fr) auto;
    gap: var(--jiyu-space-md);
  }
  .item-image {
    width: 88px;
    height: 72px;
  }
  .item-price,
  .item-subtotal {
    text-align: left;
  }
  .cart-item .el-input-number {
    grid-column: 2;
  }
  .remove-button {
    grid-column: 3;
    grid-row: 1;
  }
}
@media (max-width: 560px) {
  .cart-shell {
    padding-top: var(--jiyu-space-xl);
  }
  .cart-heading,
  .cart-summary {
    align-items: stretch;
    flex-direction: column;
  }
  .summary-actions {
    justify-content: stretch;
  }
  .summary-actions .el-button {
    flex: 1;
  }
}
</style>
