<script setup lang="ts">
import { computed, onMounted, reactive, ref } from "vue";
import { useRoute, useRouter } from "vue-router";
import { ElMessage, type FormInstance, type FormRules } from "element-plus";
import { ApiError, createOrder, getCart, getProductDetail } from "@jiyu/api-client";
import {
  formatPriceCents,
  type CartSummary,
  type OrderCreateRequest,
  type ProductDetailView,
} from "@jiyu/shared";
import SiteHeader from "../../components/SiteHeader.vue";
import { useAuthStore } from "../../stores/auth";
import { useCartStore } from "../../stores/cart";
import { safeMediaUrl } from "../../utils/media";

type CheckoutLine = {
  skuId: number;
  productId: number;
  title: string;
  coverUrl: string;
  specLabel: string;
  spec: Record<string, string>;
  priceCents: number;
  quantity: number;
};

const route = useRoute();
const router = useRouter();
const auth = useAuthStore();
const cart = useCartStore();
const formRef = ref<FormInstance>();
const loading = ref(true);
const submitting = ref(false);
const error = ref("");
const submitError = ref("");
const lines = ref<CheckoutLine[]>([]);
const cartSummary = ref<CartSummary>();
const idempotencyKey = ref(createIdempotencyKey());
const form = reactive({
  contactName: auth.user?.nickname || auth.user?.username || "",
  contactEmail: auth.user?.email || "",
  remark: "",
});

const isBuyNow = computed(() => Boolean(route.query.skuId));
const totalPriceCents = computed(() =>
  lines.value.reduce((total, line) => total + line.priceCents * line.quantity, 0),
);
const hasInvalidCartItem = computed(() =>
  Boolean(cartSummary.value?.items.some((item) => item.state !== "AVAILABLE")),
);
const payModeText = computed(() => (isBuyNow.value ? "立即购买" : "购物车结算"));
const rules: FormRules = {
  contactName: [
    { required: true, message: "请输入联系人姓名", trigger: "blur" },
    { max: 32, message: "姓名不能超过 32 位", trigger: "blur" },
  ],
  contactEmail: [
    { required: true, message: "请输入联系邮箱", trigger: "blur" },
    { type: "email", message: "请输入合法邮箱地址", trigger: ["blur", "change"] },
    { max: 128, message: "邮箱不能超过 128 位", trigger: "blur" },
  ],
  remark: [{ max: 255, message: "备注不能超过 255 位", trigger: "blur" }],
};

function createIdempotencyKey() {
  const uuid = globalThis.crypto?.randomUUID?.();
  return (uuid ?? `${Date.now()}${Math.random()}`).replaceAll("-", "").slice(0, 32);
}

function toBuyNowLine(product: ProductDetailView): CheckoutLine | null {
  const skuId = Number(route.query.skuId);
  const quantity = Number(route.query.qty ?? 1);
  const sku = product.skus.find((item) => item.id === skuId);
  if (!sku || !Number.isInteger(quantity) || quantity < 1 || quantity > sku.maxBuyQty) return null;
  return {
    skuId: sku.id,
    productId: product.id,
    title: product.title,
    coverUrl: product.coverUrl,
    specLabel: sku.specLabel,
    spec: sku.spec,
    priceCents: sku.priceCents,
    quantity,
  };
}

async function loadCheckout() {
  loading.value = true;
  error.value = "";
  submitError.value = "";
  try {
    if (isBuyNow.value) {
      const productId = Number(route.query.productId);
      if (!Number.isInteger(productId) || productId < 1) {
        error.value = "立即购买信息已失效，请从商品详情重新发起";
        return;
      }
      const response = await getProductDetail(productId);
      const line = toBuyNowLine(response.data);
      if (!line) {
        error.value = "商品规格暂不可购买，请返回商品详情重新选择";
        return;
      }
      lines.value = [line];
    } else {
      const response = await getCart();
      cartSummary.value = response.data;
      lines.value = response.data.items
        .filter((item) => item.state === "AVAILABLE")
        .map((item) => ({
          skuId: item.skuId,
          productId: item.productId,
          title: item.title,
          coverUrl: item.coverUrl,
          specLabel: item.specLabel,
          spec: item.spec,
          priceCents: item.unitPriceCents,
          quantity: item.quantity,
        }));
      if (response.data.items.length === 0) error.value = "购物车没有可结算的商品";
    }
  } catch (cause) {
    error.value = cause instanceof ApiError ? cause.message : "结算信息加载失败，请重试";
  } finally {
    loading.value = false;
  }
}

function specText(spec: Record<string, string>) {
  return Object.entries(spec)
    .map(([key, value]) => `${key}：${value}`)
    .join(" / ");
}

function imageError(event: Event) {
  (event.target as HTMLImageElement).style.display = "none";
}

async function submit() {
  if (submitting.value || hasInvalidCartItem.value || lines.value.length === 0) return;
  const valid = await formRef.value?.validate().catch(() => false);
  if (!valid) return;
  submitting.value = true;
  submitError.value = "";
  const line = lines.value[0];
  const payload: OrderCreateRequest = {
    source: isBuyNow.value ? "BUY_NOW" : "CART",
    skuId: isBuyNow.value ? line.skuId : undefined,
    quantity: isBuyNow.value ? line.quantity : undefined,
    idempotencyKey: idempotencyKey.value,
    contactName: form.contactName,
    contactEmail: form.contactEmail,
    remark: form.remark || undefined,
  };
  try {
    const response = await createOrder(payload);
    await cart.refreshCount();
    await router.push(`/orders/${response.data.id}`);
  } catch (cause) {
    submitError.value = cause instanceof ApiError ? cause.message : "订单创建失败，请重试";
    ElMessage.error(submitError.value);
  } finally {
    submitting.value = false;
  }
}

onMounted(loadCheckout);
</script>

<template>
  <main class="checkout-page">
    <SiteHeader bordered />
    <section class="checkout-shell">
      <header class="page-heading">
        <div>
          <p class="kicker">ORDER CHECKOUT</p>
          <h1>确认订单</h1>
          <p>当前仅整理订单快照；最终金额、库存、订单号和状态由服务端计算。</p>
        </div>
        <RouterLink to="/cart">返回购物车</RouterLink>
      </header>

      <div v-if="loading" class="loading-card" aria-label="结算信息加载中">
        <div v-for="index in 3" :key="index" />
      </div>
      <div v-else-if="error" class="empty-card">
        <p class="empty-kicker">CHECKOUT UNAVAILABLE</p>
        <h2>{{ error }}</h2>
        <p>请返回购物车或商品详情重新选择。</p>
        <el-button type="primary" @click="router.push(isBuyNow ? '/mall' : '/cart')"
          >返回</el-button
        >
      </div>

      <div v-else class="checkout-layout">
        <div class="checkout-main">
          <section class="panel step-panel">
            <div class="step-head">
              <span>01</span>
              <div>
                <p class="kicker">DELIVERY CONTACT</p>
                <h2>配送与联系人</h2>
                <p>联系人信息将随订单快照保留，用于后续项目对接。</p>
              </div>
            </div>
            <el-form
              ref="formRef"
              :model="form"
              :rules="rules"
              label-position="top"
              @submit.prevent="submit"
            >
              <div class="form-grid">
                <el-form-item label="联系人姓名" prop="contactName">
                  <el-input v-model="form.contactName" maxlength="32" placeholder="项目联系人" />
                </el-form-item>
                <el-form-item label="联系邮箱" prop="contactEmail">
                  <el-input
                    v-model="form.contactEmail"
                    maxlength="128"
                    placeholder="name@example.com"
                  />
                </el-form-item>
              </div>
              <el-form-item label="订单备注（可选）" prop="remark">
                <el-input
                  v-model="form.remark"
                  type="textarea"
                  :rows="4"
                  maxlength="255"
                  show-word-limit
                  placeholder="可填写项目用途、交付沟通事项或其他说明"
                />
              </el-form-item>
            </el-form>
          </section>

          <section class="panel step-panel">
            <div class="step-head">
              <span>02</span>
              <div>
                <p class="kicker">PRODUCT SNAPSHOT</p>
                <h2>商品快照</h2>
                <p>{{ lines.length }} 个 SKU；展示金额来自商品或购物车服务返回。</p>
              </div>
            </div>
            <div class="checkout-items">
              <article v-for="line in lines" :key="line.skuId" class="checkout-item">
                <div class="item-image">
                  <img
                    v-if="safeMediaUrl(line.coverUrl)"
                    :src="safeMediaUrl(line.coverUrl) || undefined"
                    :alt="line.title"
                    loading="lazy"
                    @error="imageError"
                  />
                  <span>机域 / ROBOTICS</span>
                </div>
                <div class="item-info">
                  <strong>{{ line.title }}</strong>
                  <span>
                    {{ line.specLabel }}
                    <template v-if="specText(line.spec)"> · {{ specText(line.spec) }}</template>
                  </span>
                </div>
                <span class="quantity">× {{ line.quantity }}</span>
                <strong class="line-total">
                  {{ formatPriceCents(line.priceCents * line.quantity) }}
                </strong>
              </article>
            </div>
            <p v-if="hasInvalidCartItem" class="warning-text">
              购物车含不可结算条目，请返回购物车处理后再提交。
            </p>
            <div class="total-row">
              <span>服务端复核前展示合计</span>
              <strong>{{ formatPriceCents(totalPriceCents) }}</strong>
            </div>
          </section>
        </div>

        <aside class="panel payment-panel">
          <div class="step-head step-head--compact">
            <span>03</span>
            <div>
              <p class="kicker">PAYMENT &amp; SUBMIT</p>
              <h2>支付与提交</h2>
            </div>
          </div>
          <dl>
            <div>
              <dt>结算来源</dt>
              <dd>{{ payModeText }}</dd>
            </div>
            <div>
              <dt>支付状态</dt>
              <dd>创建后待支付</dd>
            </div>
            <div>
              <dt>支付方式</dt>
              <dd>订单详情沙箱支付</dd>
            </div>
          </dl>
          <div class="payment-notice">
            <strong>模拟支付说明</strong>
            <p>提交订单不会产生真实扣款。订单创建后在订单详情使用“模拟支付成功/失败”联调状态机。</p>
          </div>
          <p v-if="submitError" class="submit-error" role="alert">{{ submitError }}</p>
          <el-button
            class="submit-button"
            type="primary"
            native-type="button"
            :loading="submitting"
            :disabled="submitting || hasInvalidCartItem || lines.length === 0"
            @click="submit"
          >
            {{ submitting ? "正在提交订单…" : "提交订单" }}
          </el-button>
          <RouterLink class="back-link" :to="isBuyNow ? '/mall' : '/cart'">返回上一步</RouterLink>
        </aside>
      </div>
    </section>
  </main>
</template>

<style scoped>
.checkout-page {
  min-height: 100vh;
  color: var(--jiyu-color-ink);
  background:
    radial-gradient(
      circle at 8% 0%,
      color-mix(in srgb, var(--jiyu-color-mint) 38%, transparent),
      transparent 28rem
    ),
    var(--jiyu-color-bg);
}
.checkout-shell {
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
.page-heading a,
.back-link {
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
.checkout-layout {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 340px;
  gap: var(--jiyu-space-lg);
  align-items: start;
}
.checkout-main {
  display: grid;
  gap: var(--jiyu-space-lg);
}
.panel,
.loading-card,
.empty-card {
  padding: var(--jiyu-space-lg);
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-lg);
  background: var(--jiyu-color-surface);
  box-shadow: 0 18px 50px rgb(23 50 77 / 5%);
}
.step-head {
  display: grid;
  grid-template-columns: 42px minmax(0, 1fr);
  gap: var(--jiyu-space-md);
  margin-bottom: var(--jiyu-space-lg);
}
.step-head > span {
  display: grid;
  width: 42px;
  height: 42px;
  place-items: center;
  border: 1px solid var(--jiyu-color-primary);
  border-radius: 50%;
  color: var(--jiyu-color-primary);
  font-weight: var(--jiyu-font-weight-title);
}
.step-head h2 {
  margin: var(--jiyu-space-xs) 0;
  color: var(--jiyu-color-primary-deep);
  font-size: var(--jiyu-font-headline);
}
.step-head p:not(.kicker) {
  margin: 0;
  color: var(--jiyu-color-muted);
  line-height: var(--jiyu-line-body);
}
.form-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--jiyu-space-md);
}
.checkout-items {
  display: grid;
}
.checkout-item {
  display: grid;
  min-width: 0;
  grid-template-columns: 76px minmax(0, 1fr) auto auto;
  gap: var(--jiyu-space-md);
  align-items: center;
  padding: var(--jiyu-space-md) 0;
  border-bottom: 1px solid var(--jiyu-color-border);
}
.checkout-item:last-child {
  border-bottom: 0;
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
  display: grid;
  min-width: 0;
  gap: var(--jiyu-space-xs);
}
.item-info strong {
  overflow: hidden;
  color: var(--jiyu-color-primary-deep);
  text-overflow: ellipsis;
  white-space: nowrap;
}
.item-info span,
.quantity {
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
}
.line-total {
  color: var(--jiyu-color-primary-deep);
  font-variant-numeric: tabular-nums;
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
.warning-text,
.submit-error {
  color: var(--jiyu-color-danger);
}
.payment-panel {
  position: sticky;
  top: var(--jiyu-space-xl);
}
.step-head--compact {
  margin-bottom: var(--jiyu-space-md);
}
.payment-panel dl {
  display: grid;
  gap: var(--jiyu-space-sm);
  margin: 0;
}
.payment-panel dl > div {
  display: flex;
  justify-content: space-between;
  gap: var(--jiyu-space-md);
  padding: var(--jiyu-space-sm) 0;
  border-bottom: 1px solid var(--jiyu-color-border);
}
.payment-panel dt {
  color: var(--jiyu-color-muted);
}
.payment-panel dd {
  margin: 0;
  color: var(--jiyu-color-primary-deep);
  font-weight: var(--jiyu-font-weight-title);
}
.payment-notice {
  margin-top: var(--jiyu-space-lg);
  padding: var(--jiyu-space-md);
  border-radius: var(--jiyu-radius-card);
  color: var(--jiyu-color-muted);
  background: color-mix(in srgb, var(--jiyu-color-ai) 8%, var(--jiyu-color-surface));
}
.payment-notice strong {
  color: var(--jiyu-color-primary-deep);
}
.payment-notice p {
  margin: var(--jiyu-space-xs) 0 0;
  line-height: var(--jiyu-line-body);
}
.submit-button {
  width: 100%;
  margin-top: var(--jiyu-space-lg);
}
.back-link {
  display: block;
  margin-top: var(--jiyu-space-md);
  font-size: var(--jiyu-font-label);
  text-align: center;
}
.loading-card {
  display: grid;
  gap: var(--jiyu-space-sm);
}
.loading-card > div {
  min-height: 110px;
  border-radius: var(--jiyu-radius-card);
  background: linear-gradient(
    90deg,
    var(--jiyu-color-surface-soft),
    var(--jiyu-color-bg),
    var(--jiyu-color-surface-soft)
  );
  background-size: 200% 100%;
}
.empty-card {
  text-align: center;
}
.empty-card h2 {
  margin: var(--jiyu-space-sm) 0;
  color: var(--jiyu-color-primary-deep);
}
.empty-card p:not(.empty-kicker) {
  color: var(--jiyu-color-muted);
}
@media (max-width: 980px) {
  .checkout-layout {
    grid-template-columns: 1fr;
  }
  .payment-panel {
    position: static;
  }
}
@media (max-width: 700px) {
  .checkout-shell {
    width: min(calc(100% - 2 * var(--jiyu-space-md)), 1180px);
    padding-top: var(--jiyu-space-xl);
  }
  .page-heading {
    align-items: start;
    flex-direction: column;
  }
  .form-grid {
    grid-template-columns: 1fr;
  }
  .checkout-item {
    grid-template-columns: 64px minmax(0, 1fr) auto;
  }
  .item-image {
    width: 64px;
  }
  .line-total {
    grid-column: 2 / -1;
    justify-self: end;
  }
}
</style>
