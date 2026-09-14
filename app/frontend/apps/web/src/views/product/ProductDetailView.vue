<script setup lang="ts">
import { computed, onMounted, reactive, ref } from "vue";
import { useRoute, useRouter } from "vue-router";
import { ElMessage, ElMessageBox } from "element-plus";
import { addCartItem, ApiError, createPurchaseIntent, getProductDetail } from "@jiyu/api-client";
import {
  formatPriceCents,
  STOCK_LEVEL_TEXT,
  type PurchaseIntentType,
  type ProductDetailView as ProductDetail,
  type ProductSkuView,
} from "@jiyu/shared";
import SiteHeader from "../../components/SiteHeader.vue";
import ToggleActions from "../../components/ToggleActions.vue";
import { useAuthStore } from "../../stores/auth";
import { useAiStore } from "../../stores/ai";
import { useCartStore } from "../../stores/cart";

const route = useRoute();
const router = useRouter();
const auth = useAuthStore();
const ai = useAiStore();
const cart = useCartStore();
const product = ref<ProductDetail>();
const selectedSku = ref<ProductSkuView>();
const selectedImage = ref("");
const quantity = ref(1);
const loading = ref(true);
const notFound = ref(false);
const error = ref(false);
const adding = ref(false);
const intentDialog = ref(false);
const intentSubmitting = ref(false);
const intentSkuId = ref<number | "">("");
const intentForm = reactive({ type: "CONSULT" as PurchaseIntentType, message: "", contact: "" });

const stockText = computed(() =>
  selectedSku.value ? STOCK_LEVEL_TEXT[selectedSku.value.stockLevel] : "",
);
const isOutOfStock = computed(() => selectedSku.value?.stockLevel === "OUT_OF_STOCK");
const maxBuyQty = computed(() => selectedSku.value?.maxBuyQty ?? 1);
const price = computed(() =>
  selectedSku.value ? formatPriceCents(selectedSku.value.priceCents) : "—",
);

function selectSku(sku?: ProductSkuView) {
  selectedSku.value = sku;
  quantity.value = sku && sku.maxBuyQty > 0 ? Math.min(quantity.value, sku.maxBuyQty) : 1;
}

async function loadProduct() {
  loading.value = true;
  error.value = false;
  notFound.value = false;
  try {
    const response = await getProductDetail(Number(route.params.id));
    product.value = response.data;
    selectedImage.value = product.value.images[0] ?? product.value.coverUrl;
    selectSku(product.value.skus[0]);
  } catch (cause) {
    if (cause instanceof ApiError && cause.code === "PRODUCT_NOT_FOUND") {
      notFound.value = true;
    } else {
      error.value = true;
      ElMessage.error(cause instanceof ApiError ? cause.message : "商品加载失败，请重试");
    }
  } finally {
    loading.value = false;
  }
}

function handleImageError(event: Event) {
  (event.target as HTMLImageElement).style.display = "none";
}

async function addToCart() {
  if (!auth.isAuthenticated) {
    ElMessage.info("请先登录后加入购物车");
    await router.push({ path: "/login", query: { redirect: route.fullPath } });
    return;
  }
  if (!selectedSku.value || isOutOfStock.value || maxBuyQty.value < 1) return;
  adding.value = true;
  try {
    const response = await addCartItem(selectedSku.value.id, quantity.value);
    cart.setCount(response.data.count);
    ElMessage.success("已加入购物车");
  } catch (cause) {
    ElMessage.error(cause instanceof ApiError ? cause.message : "加入购物车失败，请重试");
  } finally {
    adding.value = false;
  }
}

async function buyNow() {
  if (!auth.isAuthenticated) {
    ElMessage.info("请先登录后购买");
    await router.push({ path: "/login", query: { redirect: route.fullPath } });
    return;
  }
  if (!selectedSku.value || isOutOfStock.value || maxBuyQty.value < 1) return;
  await router.push({
    path: "/checkout",
    query: {
      productId: String(product.value?.id),
      skuId: String(selectedSku.value.id),
      qty: String(quantity.value),
    },
  });
}

async function openIntentDialog() {
  if (!auth.isAuthenticated) {
    ElMessage.info("请先登录后提交购买意愿");
    await router.push({ path: "/login", query: { redirect: route.fullPath } });
    return;
  }
  intentForm.type = "CONSULT";
  intentForm.message = "";
  intentForm.contact = "";
  intentSkuId.value = "";
  intentDialog.value = true;
}

async function openAiConsult() {
  if (!auth.isAuthenticated) {
    ElMessage.info("请先登录后使用 AI 快捷咨询");
    await router.push({ path: "/login", query: { redirect: route.fullPath } });
    return;
  }
  try {
    await ai.createSession(product.value!.id);
    ai.openPanel();
  } catch (cause) {
    ElMessage.error(cause instanceof ApiError ? cause.message : "AI 会话创建失败，请重试");
  }
}

async function submitIntent() {
  const message = intentForm.message.trim();
  if (!message) {
    ElMessage.warning("请填写意向说明");
    return;
  }
  if (message.length > 500) {
    ElMessage.warning("意向说明最多 500 个字符");
    return;
  }
  intentSubmitting.value = true;
  try {
    await createPurchaseIntent({
      productId: product.value!.id,
      skuId: intentSkuId.value || undefined,
      type: intentForm.type,
      message,
      contact: intentForm.contact.trim() || undefined,
    });
    intentDialog.value = false;
    ElMessage.success("购买意愿已提交，后台会尽快联系你");
  } catch (cause) {
    if (cause instanceof ApiError && cause.code === "PURCHASE_INTENT_DUPLICATED") {
      try {
        await ElMessageBox.confirm(cause.message, "购买意愿处理中", {
          confirmButtonText: "去我的购买意愿",
          cancelButtonText: "留在当前页",
          type: "warning",
        });
        await router.push({ path: "/me", query: { tab: "intents" } });
      } catch {
        // 用户选择留在当前页时保留弹窗和原输入。
      }
      return;
    }
    ElMessage.error(cause instanceof ApiError ? cause.message : "提交失败，请重试");
  } finally {
    intentSubmitting.value = false;
  }
}

onMounted(loadProduct);
</script>

<template>
  <main class="detail-page">
    <SiteHeader bordered />
    <section v-if="loading" class="detail-shell loading-state">
      <div class="detail-skeleton" />
    </section>
    <section v-else-if="notFound" class="detail-shell empty-state">
      <p class="kicker">PRODUCT UNAVAILABLE</p>
      <h1>商品不存在或已下架</h1>
      <p>这件商品暂时无法查看，请返回商城继续浏览。</p>
      <el-button type="primary" @click="router.push('/mall')">返回商城</el-button>
    </section>
    <section v-else-if="error" class="detail-shell empty-state">
      <h1>商品暂时无法加载</h1>
      <el-button type="primary" @click="loadProduct">重新加载</el-button>
    </section>
    <section v-else-if="product" class="detail-shell">
      <nav class="breadcrumb">
        <RouterLink to="/mall">商城</RouterLink><span>/</span
        ><span>{{ product.categoryName }}</span>
      </nav>
      <div class="detail-main">
        <div class="gallery">
          <div class="main-image">
            <img
              v-if="selectedImage"
              :src="selectedImage"
              :alt="product.title"
              @error="handleImageError"
            />
            <span v-else>机域 / ROBOTICS</span>
          </div>
          <div v-if="product.images.length" class="thumbnail-row">
            <button
              v-for="image in product.images"
              :key="image"
              :class="{ active: selectedImage === image }"
              @click="selectedImage = image"
            >
              <img :src="image" :alt="product.title" @error="handleImageError" />
            </button>
          </div>
        </div>
        <div class="product-info">
          <div class="detail-tags">
            <span v-if="product.recommended" class="recommended-tag">推荐</span>
            <span v-if="product.brand" class="brand-chip">{{ product.brand }}</span>
          </div>
          <h1>{{ product.title }}</h1>
          <p v-if="product.subtitle" class="subtitle">{{ product.subtitle }}</p>
          <div class="price">{{ price }}</div>
          <ToggleActions
            target-type="PRODUCT"
            :target-id="product.id"
            :favorite="product.isFavorited"
            :favorite-count="product.favoriteCount"
            :show-like="false"
          />
          <el-button class="intent-button" @click="openIntentDialog">咨询 / 采购意向</el-button>
          <el-button class="ai-consult-button" @click="openAiConsult">AI 快捷咨询</el-button>
          <div class="spec-section">
            <span class="field-label">选择规格</span>
            <div class="sku-options">
              <button
                v-for="sku in product.skus"
                :key="sku.id"
                class="sku-chip"
                :class="{ active: selectedSku?.id === sku.id }"
                @click="selectSku(sku)"
              >
                {{ sku.specLabel }}
              </button>
            </div>
          </div>
          <div
            v-if="selectedSku"
            class="stock-row"
            :class="`stock-${selectedSku.stockLevel.toLowerCase()}`"
          >
            <span class="status-dot" />{{ stockText }}
          </div>
          <div class="purchase-row">
            <span class="field-label">数量</span
            ><el-input-number
              v-model="quantity"
              :min="1"
              :max="maxBuyQty"
              :disabled="isOutOfStock || maxBuyQty < 1"
              controls-position="right"
            />
          </div>
          <div class="action-row">
            <el-button
              type="primary"
              :disabled="isOutOfStock || maxBuyQty < 1 || adding"
              @click="addToCart"
              >{{ adding ? "加入中…" : "加入购物车" }}</el-button
            ><el-button :disabled="isOutOfStock || maxBuyQty < 1 || adding" @click="buyNow"
              >立即购买</el-button
            >
          </div>
        </div>
      </div>
      <div class="detail-copy">
        <section v-if="product.description">
          <h2>商品说明</h2>
          <p>{{ product.description }}</p>
        </section>
        <section v-if="Object.keys(product.params).length">
          <h2>技术参数</h2>
          <dl>
            <template v-for="(value, key) in product.params" :key="key"
              ><dt>{{ key }}</dt>
              <dd>{{ value }}</dd></template
            >
          </dl>
        </section>
        <section v-if="product.scenario">
          <h2>使用场景</h2>
          <p>{{ product.scenario }}</p>
        </section>
      </div>
    </section>
    <el-dialog v-model="intentDialog" title="咨询 / 采购意向" width="520px">
      <p class="dialog-note">提交后会保留在个人中心，工作人员将根据你的说明联系。</p>
      <el-form label-position="top">
        <el-form-item label="意向类型" required>
          <el-radio-group v-model="intentForm.type">
            <el-radio value="CONSULT">咨询</el-radio>
            <el-radio value="PURCHASE">采购</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="意向说明" required>
          <el-input
            v-model="intentForm.message"
            type="textarea"
            :rows="5"
            maxlength="500"
            show-word-limit
            placeholder="请说明想了解的功能、数量或使用场景"
          />
        </el-form-item>
        <el-form-item label="目标规格（可选）">
          <el-select v-model="intentSkuId" clearable placeholder="不指定规格" style="width: 100%">
            <el-option
              v-for="sku in product?.skus"
              :key="sku.id"
              :label="sku.specLabel"
              :value="sku.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="联系方式（可选）">
          <el-input v-model="intentForm.contact" maxlength="128" placeholder="手机号、微信或其他联系方式" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="intentDialog = false">取消</el-button>
        <el-button type="primary" :loading="intentSubmitting" @click="submitIntent">提交意向</el-button>
      </template>
    </el-dialog>
  </main>
</template>

<style scoped>
.detail-page {
  min-height: 100vh;
  background: var(--jiyu-color-bg);
  color: var(--jiyu-color-ink);
}
.detail-shell {
  width: min(calc(100% - 2 * var(--jiyu-space-lg)), 1120px);
  margin: 0 auto;
  padding: var(--jiyu-space-xl) 0 var(--jiyu-space-section);
}
.breadcrumb {
  display: flex;
  gap: var(--jiyu-space-sm);
  margin-bottom: var(--jiyu-space-xl);
  color: var(--jiyu-color-muted);
}
.breadcrumb a {
  color: var(--jiyu-color-primary);
  text-decoration: none;
}
.detail-main {
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(360px, 0.9fr);
  gap: var(--jiyu-space-xl);
}
.main-image {
  display: grid;
  aspect-ratio: 4 / 3;
  place-items: center;
  overflow: hidden;
  border-radius: var(--jiyu-radius-md);
  background: var(--jiyu-color-surface-soft);
  color: var(--jiyu-color-primary);
}
.main-image img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.thumbnail-row {
  display: flex;
  gap: var(--jiyu-space-sm);
  margin-top: var(--jiyu-space-md);
}
.thumbnail-row button {
  width: 68px;
  height: 52px;
  padding: 0;
  overflow: hidden;
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-xs);
  background: var(--jiyu-color-surface);
  cursor: pointer;
}
.thumbnail-row button.active {
  border-color: var(--jiyu-color-primary);
}
.thumbnail-row img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.product-info {
  padding: var(--jiyu-space-lg) 0;
}
.brand-chip,
.sku-chip,
.recommended-tag {
  border-radius: var(--jiyu-radius-pill);
}
.brand-chip {
  padding: var(--jiyu-space-xs) var(--jiyu-space-sm);
  color: var(--jiyu-color-primary);
  background: var(--jiyu-color-surface-soft);
  font-size: var(--jiyu-font-label);
}
.detail-tags {
  display: flex;
  align-items: center;
  gap: var(--jiyu-space-sm);
}
.recommended-tag {
  padding: var(--jiyu-space-xs) var(--jiyu-space-sm);
  color: var(--jiyu-color-primary-deep);
  background: var(--jiyu-color-mint);
  font-size: var(--jiyu-font-label);
  font-weight: var(--jiyu-font-weight-title);
}
h1 {
  margin: var(--jiyu-space-md) 0 var(--jiyu-space-sm);
  color: var(--jiyu-color-primary-deep);
  font-size: 36px;
  line-height: var(--jiyu-line-headline);
}
.subtitle {
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-title);
}
.price {
  margin: var(--jiyu-space-xl) 0;
  color: var(--jiyu-color-primary);
  font-size: 32px;
  font-weight: var(--jiyu-font-weight-headline);
}
.field-label {
  display: block;
  margin-bottom: var(--jiyu-space-sm);
  color: var(--jiyu-color-ink);
  font-weight: var(--jiyu-font-weight-title);
}
.sku-options {
  display: flex;
  flex-wrap: wrap;
  gap: var(--jiyu-space-sm);
}
.sku-chip {
  padding: var(--jiyu-space-sm) var(--jiyu-space-md);
  border: 1px solid var(--jiyu-color-border-strong);
  color: var(--jiyu-color-ink);
  background: var(--jiyu-color-surface);
  cursor: pointer;
  font: inherit;
}
.sku-chip.active {
  border-color: var(--jiyu-color-primary);
  color: var(--jiyu-color-primary-deep);
  background: var(--jiyu-color-surface-soft);
}
.stock-row {
  margin: var(--jiyu-space-lg) 0;
  font-weight: var(--jiyu-font-weight-title);
}
.stock-sufficient {
  color: var(--jiyu-color-success);
}
.stock-low {
  color: var(--jiyu-color-warning);
}
.stock-out_of_stock {
  color: var(--jiyu-color-muted);
}
.status-dot {
  display: inline-block;
  width: 8px;
  height: 8px;
  margin-right: var(--jiyu-space-xs);
  border-radius: 50%;
  background: currentcolor;
}
.purchase-row {
  display: flex;
  align-items: center;
  gap: var(--jiyu-space-lg);
}
.purchase-row .field-label {
  margin: 0;
}
.action-row {
  display: flex;
  gap: var(--jiyu-space-sm);
  margin-top: var(--jiyu-space-xl);
}
.action-row .el-button {
  min-width: 140px;
}
.intent-button {
  margin-top: var(--jiyu-space-md);
}
.dialog-note {
  margin: 0 0 var(--jiyu-space-lg);
  color: var(--jiyu-color-muted);
  line-height: var(--jiyu-line-body);
}
.detail-copy {
  display: grid;
  gap: var(--jiyu-space-xl);
  margin-top: var(--jiyu-space-section);
  padding-top: var(--jiyu-space-xl);
  border-top: 1px solid var(--jiyu-color-border);
}
.detail-copy h2 {
  color: var(--jiyu-color-primary-deep);
  font-size: var(--jiyu-font-headline);
}
.detail-copy p {
  color: var(--jiyu-color-muted);
  line-height: var(--jiyu-line-body);
}
dl {
  display: grid;
  grid-template-columns: 140px 1fr;
  margin: 0;
}
dt,
dd {
  padding: var(--jiyu-space-sm) 0;
  border-bottom: 1px solid var(--jiyu-color-border);
}
dt {
  color: var(--jiyu-color-muted);
}
dd {
  margin: 0;
}
.empty-state {
  padding-top: 120px;
  text-align: center;
}
.empty-state h1 {
  font-size: 32px;
}
.kicker {
  color: var(--jiyu-color-primary);
  font-size: var(--jiyu-font-label);
  letter-spacing: var(--jiyu-letter-label);
}
.detail-skeleton {
  height: 560px;
  border-radius: var(--jiyu-radius-md);
  background: var(--jiyu-color-surface-soft);
}
@media (max-width: 760px) {
  .detail-main {
    grid-template-columns: 1fr;
    gap: var(--jiyu-space-lg);
  }
  .product-info {
    padding-top: 0;
  }
  h1 {
    font-size: 30px;
  }
  .detail-shell {
    padding-top: var(--jiyu-space-lg);
  }
}
</style>
