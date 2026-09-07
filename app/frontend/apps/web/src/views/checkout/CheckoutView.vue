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
const hasInvalidCartItem = computed(
  () => Boolean(cartSummary.value?.items.some((item) => item.state !== "AVAILABLE")),
);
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

async function submit() {
  if (hasInvalidCartItem.value) {
    ElMessage.warning("购物车中有暂不可购买的商品，请返回购物车处理");
    return;
  }
  if (lines.value.length === 0) return;
  const valid = await formRef.value?.validate().catch(() => false);
  if (!valid) return;
  submitting.value = true;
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
    ElMessage.error(cause instanceof ApiError ? cause.message : "订单创建失败，请重试");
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
      <div class="page-heading">
        <div>
          <p class="kicker">ORDER CHECKOUT</p>
          <h1>确认订单</h1>
          <p>价格、库存与商品状态将在提交订单时再次校验。</p>
        </div>
        <RouterLink to="/cart">返回购物车</RouterLink>
      </div>

      <div v-if="loading" class="loading-card">正在整理结算清单…</div>
      <div v-else-if="error" class="empty-card">
        <h2>{{ error }}</h2>
        <p>请返回购物车或商品详情重新选择。</p>
        <el-button type="primary" @click="router.push(isBuyNow ? '/mall' : '/cart')">返回</el-button>
      </div>
      <div v-else class="checkout-grid">
        <section class="panel item-panel">
          <div class="panel-heading"><h2>商品清单</h2><span>{{ lines.length }} 件商品</span></div>
          <div v-for="line in lines" :key="line.skuId" class="checkout-item">
            <div class="item-image"><img :src="line.coverUrl" :alt="line.title" /></div>
            <div class="item-info">
              <strong>{{ line.title }}</strong>
              <span>{{ line.specLabel }}<template v-if="specText(line.spec)"> · {{ specText(line.spec) }}</template></span>
            </div>
            <span>× {{ line.quantity }}</span>
            <strong>{{ formatPriceCents(line.priceCents * line.quantity) }}</strong>
          </div>
          <p v-if="hasInvalidCartItem" class="warning-text">购物车含不可结算条目，请返回购物车处理后再提交。</p>
          <div class="total-row"><span>订单合计</span><strong>{{ formatPriceCents(totalPriceCents) }}</strong></div>
        </section>

        <section class="panel contact-panel">
          <div class="panel-heading"><h2>联系信息</h2><span>订单快照</span></div>
          <el-form ref="formRef" :model="form" :rules="rules" label-position="top" @submit.prevent="submit">
            <el-form-item label="联系人姓名" prop="contactName"><el-input v-model="form.contactName" /></el-form-item>
            <el-form-item label="联系邮箱" prop="contactEmail"><el-input v-model="form.contactEmail" type="email" /></el-form-item>
            <el-form-item label="备注（可选）" prop="remark"><el-input v-model="form.remark" type="textarea" :rows="4" maxlength="255" show-word-limit /></el-form-item>
            <el-button class="submit-button" type="primary" native-type="submit" :loading="submitting">提交订单</el-button>
          </el-form>
        </section>
      </div>
    </section>
  </main>
</template>

<style scoped>
.checkout-page { min-height: 100vh; background: var(--jiyu-color-bg); color: var(--jiyu-color-ink); }
.checkout-shell { width: min(calc(100% - 2 * var(--jiyu-space-lg)), 1120px); margin: 0 auto; padding: var(--jiyu-space-section) 0; }
.page-heading { display: flex; align-items: end; justify-content: space-between; gap: var(--jiyu-space-lg); margin-bottom: var(--jiyu-space-xl); }
.page-heading h1 { margin: var(--jiyu-space-sm) 0; color: var(--jiyu-color-primary-deep); font-size: var(--jiyu-font-display); }
.page-heading p:not(.kicker) { margin: 0; color: var(--jiyu-color-muted); }
.page-heading a { color: var(--jiyu-color-primary); text-decoration: none; }
.kicker { margin: 0; color: var(--jiyu-color-primary); font-size: var(--jiyu-font-label); font-weight: var(--jiyu-font-weight-headline); letter-spacing: var(--jiyu-letter-label); }
.checkout-grid { display: grid; grid-template-columns: minmax(0, 1.2fr) minmax(320px, .8fr); gap: var(--jiyu-space-lg); }
.panel, .loading-card, .empty-card { padding: var(--jiyu-space-lg); border: 1px solid var(--jiyu-color-border); border-radius: var(--jiyu-radius-md); background: var(--jiyu-color-surface); }
.panel-heading { display: flex; align-items: center; justify-content: space-between; margin-bottom: var(--jiyu-space-lg); }
.panel-heading h2 { margin: 0; color: var(--jiyu-color-primary-deep); font-size: var(--jiyu-font-headline); }
.panel-heading span { color: var(--jiyu-color-muted); font-size: var(--jiyu-font-label); }
.checkout-item { display: grid; grid-template-columns: 72px minmax(0, 1fr) auto auto; align-items: center; gap: var(--jiyu-space-md); padding: var(--jiyu-space-md) 0; border-bottom: 1px solid var(--jiyu-color-border); }
.item-image { width: 72px; height: 56px; overflow: hidden; border-radius: var(--jiyu-radius-sm); background: var(--jiyu-color-surface-soft); }
.item-image img { width: 100%; height: 100%; object-fit: cover; }
.item-info { display: grid; gap: var(--jiyu-space-xs); min-width: 0; }
.item-info strong { color: var(--jiyu-color-primary-deep); }
.item-info span { overflow: hidden; color: var(--jiyu-color-muted); font-size: var(--jiyu-font-label); text-overflow: ellipsis; white-space: nowrap; }
.checkout-item > span { color: var(--jiyu-color-muted); }
.total-row { display: flex; justify-content: space-between; margin-top: var(--jiyu-space-lg); color: var(--jiyu-color-muted); }
.total-row strong { color: var(--jiyu-color-primary); font-size: var(--jiyu-font-headline); }
.warning-text { color: var(--jiyu-color-danger); }
.submit-button { width: 100%; margin-top: var(--jiyu-space-md); }
.empty-card { text-align: center; }
.empty-card h2 { color: var(--jiyu-color-primary-deep); }
.empty-card p, .loading-card { color: var(--jiyu-color-muted); }
@media (max-width: 760px) { .page-heading { align-items: start; flex-direction: column; } .checkout-grid { grid-template-columns: 1fr; } }
</style>
