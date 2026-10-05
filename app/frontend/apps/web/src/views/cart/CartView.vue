<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from "vue";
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
import { safeMediaUrl } from "../../utils/media";

const cart = useCartStore();
const router = useRouter();
const summary = ref<CartSummary>({ items: [], totalPriceCents: 0 });
const loading = ref(true);
const error = ref(false);
const selectedIds = ref<number[]>([]);
const selectionReady = ref(false);
const updateTimers = new Map<number, ReturnType<typeof setTimeout>>();
let updateSeq = 0;

const itemStateText: Record<CartItemState, string> = {
  AVAILABLE: "可购买",
  PRODUCT_OFF_SHELF: "商品已下架",
  SKU_DISABLED: "规格暂不可用",
  OUT_OF_STOCK: "暂时无货",
};

const availableItems = computed(() => summary.value.items.filter((item) => isAvailable(item)));
const selectedSet = computed(() => new Set(selectedIds.value));
const selectedCount = computed(() => selectedIds.value.length);
const selectedSubtotalCents = computed(() =>
  summary.value.items
    .filter((item) => selectedSet.value.has(item.id) && isAvailable(item))
    .reduce((total, item) => total + item.subtotalCents, 0),
);
const allSelected = computed({
  get: () => availableItems.value.length > 0 && selectedCount.value === availableItems.value.length,
  set: (value: boolean) => {
    selectedIds.value = value ? availableItems.value.map((item) => item.id) : [];
  },
});
const selectionDiffers = computed(() => selectedCount.value !== availableItems.value.length);
const canCheckout = computed(
  () =>
    summary.value.items.length > 0 &&
    summary.value.items.every((item) => isAvailable(item)) &&
    allSelected.value,
);

function isAvailable(item: CartItemView) {
  return item.state === "AVAILABLE";
}

function isSelected(item: CartItemView) {
  return selectedSet.value.has(item.id);
}

function setItemSelected(item: CartItemView, value: boolean | string | number) {
  if (Boolean(value) && isAvailable(item) && !selectedSet.value.has(item.id)) {
    selectedIds.value = [...selectedIds.value, item.id];
    return;
  }
  if (!Boolean(value)) {
    selectedIds.value = selectedIds.value.filter((id) => id !== item.id);
  }
}

function syncSelection() {
  const previous = new Set(selectedIds.value);
  const nextIds = availableItems.value.map((item) => item.id);
  selectedIds.value = selectionReady.value ? nextIds.filter((id) => previous.has(id)) : nextIds;
  selectionReady.value = true;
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
    syncSelection();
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
    selectedIds.value = selectedIds.value.filter((id) => id !== item.id);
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
    ElMessage.warning("请先处理不可购买条目，并全选购物车中的可购买商品");
    return;
  }
  await router.push("/checkout");
}

onMounted(loadCart);

onBeforeUnmount(() => {
  updateTimers.forEach((timer) => clearTimeout(timer));
});
</script>

<template>
  <main class="cart-page">
    <SiteHeader bordered />
    <section class="cart-shell">
      <header class="cart-heading">
        <div>
          <p class="kicker">YOUR ROBOTICS CART</p>
          <h1>购物车</h1>
          <p>服务端实时价格、库存与商品状态在这里汇总；选择仅用于本页预览。</p>
        </div>
        <span v-if="!loading && !error" class="item-count">{{ summary.items.length }} 个条目</span>
      </header>

      <div v-if="loading" class="cart-skeleton" aria-label="购物车加载中">
        <div v-for="index in 3" :key="index" class="skeleton-row" />
      </div>
      <div v-else-if="error" class="empty-state">
        <p class="empty-kicker">CART UNAVAILABLE</p>
        <h2>购物车暂时无法加载</h2>
        <p>请检查服务状态后重试，已加载数据不会在本地伪造。</p>
        <el-button type="primary" @click="loadCart">重新加载</el-button>
      </div>
      <div v-else-if="summary.items.length === 0" class="empty-state">
        <p class="empty-kicker">EMPTY CART</p>
        <h2>购物车还是空的</h2>
        <p>去商城挑选一些适合你项目的机器人装备吧。</p>
        <el-button type="primary" @click="router.push('/mall')">去逛逛</el-button>
      </div>

      <div v-else class="cart-layout">
        <section class="cart-panel">
          <div class="cart-list-head">
            <el-checkbox
              :model-value="allSelected"
              :indeterminate="selectedCount > 0 && !allSelected"
              :disabled="availableItems.length === 0"
              @change="allSelected = Boolean($event)"
            >
              全选可购买商品
            </el-checkbox>
            <span>已选 {{ selectedCount }} / {{ availableItems.length }} 件</span>
          </div>
          <div class="cart-list" aria-label="购物车商品">
            <article
              v-for="item in summary.items"
              :key="item.id"
              class="cart-item"
              :class="{ invalid: !isAvailable(item) }"
            >
              <el-checkbox
                class="item-check"
                :model-value="isSelected(item)"
                :disabled="!isAvailable(item)"
                :aria-label="`选择 ${item.title}`"
                @change="setItemSelected(item, $event)"
              />
              <div class="item-image">
                <img
                  v-if="safeMediaUrl(item.coverUrl)"
                  :src="safeMediaUrl(item.coverUrl) || undefined"
                  :alt="item.title"
                  loading="lazy"
                  @error="handleImageError"
                />
                <span>机域 / ROBOTICS</span>
              </div>
              <div class="item-info">
                <span v-if="item.brand" class="brand">{{ item.brand }}</span>
                <h2>{{ item.title }}</h2>
                <p>{{ item.specLabel }}</p>
                <span class="state" :class="`state-${item.state.toLowerCase()}`">
                  {{ itemStateText[item.state] }}
                </span>
                <p v-if="!isAvailable(item)" class="invalid-reason">
                  该条目暂不可购买，请移除后再结算。
                </p>
              </div>
              <div class="item-price">
                <span>单价</span>
                <strong>{{ formatPriceCents(item.unitPriceCents) }}</strong>
              </div>
              <div class="quantity-field">
                <span>数量</span>
                <el-input-number
                  :model-value="item.quantity"
                  :min="1"
                  :max="Math.max(item.maxBuyQty, 1)"
                  :disabled="!isAvailable(item)"
                  controls-position="right"
                  @change="handleQuantityChangeEvent(item, $event)"
                />
              </div>
              <div class="item-subtotal">
                <span>服务端小计</span>
                <strong>{{ formatPriceCents(item.subtotalCents) }}</strong>
              </div>
              <button class="remove-button" type="button" @click="removeItem(item)">移除</button>
            </article>
          </div>
        </section>

        <aside class="cart-summary">
          <p class="kicker">ORDER PREVIEW</p>
          <h2>结算预览</h2>
          <dl>
            <div>
              <dt>已选商品</dt>
              <dd>{{ selectedCount }} 件</dd>
            </div>
            <div>
              <dt>已选服务端小计</dt>
              <dd>{{ formatPriceCents(selectedSubtotalCents) }}</dd>
            </div>
            <div>
              <dt>全部可购合计</dt>
              <dd>{{ formatPriceCents(summary.totalPriceCents) }}</dd>
            </div>
          </dl>
          <div class="summary-total">
            <span>当前预览合计</span>
            <strong>{{ formatPriceCents(selectedSubtotalCents) }}</strong>
          </div>
          <p v-if="selectionDiffers" class="summary-note">
            部分选择仅用于本页预览。正式订单由服务端按购物车全部可购买条目重新计算，请全选或先移除其他商品。
          </p>
          <p v-if="!canCheckout" class="summary-warning">存在不可购买条目或未全选。</p>
          <div class="summary-actions">
            <el-button @click="router.push('/mall')">继续购物</el-button>
            <el-button type="primary" :disabled="!canCheckout" @click="goCheckout">
              去结算
            </el-button>
          </div>
        </aside>
      </div>
    </section>
  </main>
</template>

<style scoped>
.cart-page {
  min-height: 100vh;
  color: var(--jiyu-color-ink);
  background:
    radial-gradient(
      circle at 92% 0%,
      color-mix(in srgb, var(--jiyu-color-mint) 36%, transparent),
      transparent 28rem
    ),
    var(--jiyu-color-bg);
}
.cart-shell {
  width: min(calc(100% - 2 * var(--jiyu-space-lg)), 1180px);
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
.kicker,
.empty-kicker {
  margin: 0;
  color: var(--jiyu-color-primary);
  font-size: var(--jiyu-font-label);
  font-weight: var(--jiyu-font-weight-headline);
  letter-spacing: var(--jiyu-letter-label);
}
h1 {
  margin: var(--jiyu-space-sm) 0;
  color: var(--jiyu-color-primary-deep);
  font-size: clamp(38px, 5vw, 62px);
  line-height: var(--jiyu-line-display);
  letter-spacing: var(--jiyu-letter-display);
}
.cart-heading p:not(.kicker) {
  margin: 0;
  color: var(--jiyu-color-muted);
}
.item-count {
  color: var(--jiyu-color-muted);
}
.cart-layout {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 330px;
  gap: var(--jiyu-space-lg);
  align-items: start;
}
.cart-panel,
.cart-summary,
.empty-state {
  overflow: hidden;
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-lg);
  background: var(--jiyu-color-surface);
  box-shadow: 0 18px 50px rgb(23 50 77 / 5%);
}
.cart-list-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--jiyu-space-md);
  padding: var(--jiyu-space-md) var(--jiyu-space-lg);
  border-bottom: 1px solid var(--jiyu-color-border);
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
}
.cart-list {
  display: grid;
}
.cart-item {
  display: grid;
  min-width: 0;
  grid-template-columns: 24px 94px minmax(150px, 1fr) 100px 126px 110px 54px;
  gap: var(--jiyu-space-md);
  align-items: center;
  padding: var(--jiyu-space-md);
  border-bottom: 1px solid var(--jiyu-color-border);
}
.cart-item:last-child {
  border-bottom: 0;
}
.cart-item.invalid {
  color: var(--jiyu-color-muted);
  background: var(--jiyu-color-surface-soft);
}
.item-check {
  align-self: center;
}
.item-image {
  position: relative;
  display: grid;
  width: 94px;
  aspect-ratio: 4 / 3;
  place-items: center;
  overflow: hidden;
  border-radius: var(--jiyu-radius-sm);
  color: var(--jiyu-color-primary);
  background: linear-gradient(145deg, var(--jiyu-color-surface-soft), var(--jiyu-color-bg));
  font-size: 10px;
  letter-spacing: 0.06em;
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
.item-info {
  min-width: 0;
}
.item-info h2 {
  margin: 0 0 var(--jiyu-space-xs);
  overflow: hidden;
  color: var(--jiyu-color-primary-deep);
  font-size: var(--jiyu-font-title);
  text-overflow: ellipsis;
  white-space: nowrap;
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
  color: var(--jiyu-color-danger);
}
.invalid-reason {
  font-size: var(--jiyu-font-label);
}
.item-price,
.item-subtotal,
.quantity-field {
  display: grid;
  gap: var(--jiyu-space-xs);
}
.item-price > span,
.item-subtotal > span,
.quantity-field > span {
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
}
.item-price strong,
.item-subtotal strong {
  color: var(--jiyu-color-primary-deep);
  font-variant-numeric: tabular-nums;
}
.item-subtotal strong {
  color: var(--jiyu-color-primary);
}
.remove-button {
  padding: 0;
  border: 0;
  color: var(--jiyu-color-muted);
  background: transparent;
  cursor: pointer;
  font: inherit;
}
.remove-button:hover {
  color: var(--jiyu-color-danger);
}
.cart-summary {
  position: sticky;
  top: var(--jiyu-space-xl);
  padding: var(--jiyu-space-lg);
}
.cart-summary h2 {
  margin: var(--jiyu-space-xs) 0 var(--jiyu-space-lg);
  color: var(--jiyu-color-primary-deep);
  font-size: var(--jiyu-font-headline);
}
.cart-summary dl {
  display: grid;
  gap: var(--jiyu-space-sm);
  margin: 0;
}
.cart-summary dl > div,
.summary-total {
  display: flex;
  justify-content: space-between;
  gap: var(--jiyu-space-md);
}
.cart-summary dt,
.cart-summary dd {
  margin: 0;
}
.cart-summary dt {
  color: var(--jiyu-color-muted);
}
.cart-summary dd {
  color: var(--jiyu-color-primary-deep);
  font-weight: var(--jiyu-font-weight-title);
}
.summary-total {
  margin-top: var(--jiyu-space-lg);
  padding-top: var(--jiyu-space-lg);
  border-top: 1px solid var(--jiyu-color-border);
  color: var(--jiyu-color-muted);
}
.summary-total strong {
  color: var(--jiyu-color-primary);
  font-size: var(--jiyu-font-headline);
}
.summary-note,
.summary-warning {
  margin: var(--jiyu-space-md) 0 0;
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
  line-height: var(--jiyu-line-body);
}
.summary-warning {
  color: var(--jiyu-color-danger);
}
.summary-actions {
  display: grid;
  gap: var(--jiyu-space-sm);
  margin-top: var(--jiyu-space-lg);
}
.summary-actions .el-button {
  width: 100%;
  margin-left: 0;
}
.cart-skeleton {
  display: grid;
  gap: var(--jiyu-space-sm);
}
.skeleton-row {
  min-height: 116px;
  border-radius: var(--jiyu-radius-lg);
  background: linear-gradient(
    90deg,
    var(--jiyu-color-surface-soft),
    var(--jiyu-color-bg),
    var(--jiyu-color-surface-soft)
  );
  background-size: 200% 100%;
}
.empty-state {
  min-height: 360px;
  padding: var(--jiyu-space-section) var(--jiyu-space-lg);
  text-align: center;
}
.empty-state h2 {
  margin: var(--jiyu-space-sm) 0;
  color: var(--jiyu-color-primary-deep);
}
.empty-state p:not(.empty-kicker) {
  margin-bottom: var(--jiyu-space-lg);
  color: var(--jiyu-color-muted);
}
@media (max-width: 1080px) {
  .cart-layout {
    grid-template-columns: 1fr;
  }
  .cart-summary {
    position: static;
  }
}
@media (max-width: 760px) {
  .cart-shell {
    width: min(calc(100% - 2 * var(--jiyu-space-md)), 1180px);
    padding-top: var(--jiyu-space-xl);
  }
  .cart-heading {
    align-items: start;
    flex-direction: column;
  }
  .cart-item {
    grid-template-columns: 24px 80px minmax(0, 1fr);
    align-items: start;
  }
  .item-image {
    width: 80px;
  }
  .item-price,
  .quantity-field,
  .item-subtotal,
  .remove-button {
    grid-column: 3;
  }
  .remove-button {
    justify-self: start;
  }
}
</style>
