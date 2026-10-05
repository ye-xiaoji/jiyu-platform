<script setup lang="ts">
import { computed, onMounted, reactive, ref } from "vue";
import { useRoute, useRouter } from "vue-router";
import { ElMessage, ElMessageBox } from "element-plus";
import { addCartItem, ApiError, createPurchaseIntent, getProductDetail } from "@jiyu/api-client";
import {
  formatPriceCents,
  STOCK_LEVEL_TEXT,
  type ProductDetailView as ProductDetail,
  type ProductSkuView,
  type PurchaseIntentType,
} from "@jiyu/shared";
import SiteHeader from "../../components/SiteHeader.vue";
import ToggleActions from "../../components/ToggleActions.vue";
import { useAiStore } from "../../stores/ai";
import { useAuthStore } from "../../stores/auth";
import { useCartStore } from "../../stores/cart";
import { safeMediaUrl } from "../../utils/media";

type DetailTab = "detail" | "spec" | "after";

const route = useRoute();
const router = useRouter();
const auth = useAuthStore();
const ai = useAiStore();
const cart = useCartStore();
const product = ref<ProductDetail>();
const selectedSku = ref<ProductSkuView>();
const selectedImage = ref("");
const failedImages = ref<string[]>([]);
const videoFailed = ref(false);
const quantity = ref(1);
const loading = ref(true);
const notFound = ref(false);
const error = ref(false);
const adding = ref(false);
const activeTab = ref<DetailTab>("detail");
const intentDialog = ref(false);
const intentSubmitting = ref(false);
const intentSkuId = ref<number | "">("");
const intentForm = reactive({ type: "CONSULT" as PurchaseIntentType, message: "", contact: "" });

const mediaSources = computed(() => {
  if (!product.value) return [];
  const candidates = [product.value.coverUrl, ...product.value.images];
  const seen = new Set<string>();
  return candidates.flatMap((value) => {
    const src = safeMediaUrl(value);
    if (!src || seen.has(src)) return [];
    seen.add(src);
    return [src];
  });
});
const currentMedia = computed(() =>
  selectedImage.value && !failedImages.value.includes(selectedImage.value)
    ? selectedImage.value
    : "",
);
const videoSource = computed(() => safeMediaUrl(product.value?.videoUrl));
const videoPoster = computed(() => currentMedia.value || mediaSources.value[0] || "");
const stockText = computed(() =>
  selectedSku.value ? STOCK_LEVEL_TEXT[selectedSku.value.stockLevel] : "",
);
const isOutOfStock = computed(() => selectedSku.value?.stockLevel === "OUT_OF_STOCK");
const maxBuyQty = computed(() => selectedSku.value?.maxBuyQty ?? 1);
const price = computed(() =>
  selectedSku.value ? formatPriceCents(selectedSku.value.priceCents) : "—",
);
const selectedSpecEntries = computed(() =>
  selectedSku.value ? Object.entries(selectedSku.value.spec) : [],
);
const paramEntries = computed(() => (product.value ? Object.entries(product.value.params) : []));

function selectSku(sku?: ProductSkuView) {
  selectedSku.value = sku;
  quantity.value = sku && sku.maxBuyQty > 0 ? Math.min(quantity.value, sku.maxBuyQty) : 1;
}

function selectImage(src: string) {
  selectedImage.value = src;
}

function markImageFailed(src: string) {
  if (!failedImages.value.includes(src)) failedImages.value.push(src);
}

async function loadProduct() {
  loading.value = true;
  error.value = false;
  notFound.value = false;
  videoFailed.value = false;
  failedImages.value = [];
  try {
    const response = await getProductDetail(Number(route.params.id));
    product.value = response.data;
    selectedImage.value = mediaSources.value[0] ?? "";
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
    <section v-if="loading" class="detail-shell loading-state" aria-label="商品详情加载中">
      <div class="detail-skeleton">
        <div />
        <div />
      </div>
    </section>
    <section v-else-if="notFound" class="detail-shell empty-state">
      <p class="kicker">PRODUCT UNAVAILABLE</p>
      <h1>商品不存在或已下架</h1>
      <p>这件商品暂时无法查看，请返回商城继续浏览。</p>
      <el-button type="primary" @click="router.push('/mall')">返回商城</el-button>
    </section>
    <section v-else-if="error" class="detail-shell empty-state">
      <p class="kicker">PRODUCT UNAVAILABLE</p>
      <h1>商品暂时无法加载</h1>
      <p>网络或服务暂时不可用，请稍后重试。</p>
      <el-button type="primary" @click="loadProduct">重新加载</el-button>
    </section>

    <section v-else-if="product" class="detail-shell">
      <nav class="breadcrumb" aria-label="面包屑">
        <RouterLink to="/mall">商城</RouterLink>
        <span>/</span>
        <span>{{ product.categoryName }}</span>
        <span>/</span>
        <span>{{ product.title }}</span>
      </nav>

      <div class="detail-main">
        <section class="gallery" aria-label="商品图库">
          <div class="main-media">
            <div class="media-fallback" aria-hidden="true">
              <span>ROBOTICS / JIYU</span>
              <small>{{ product.categoryName }}</small>
            </div>
            <img
              v-if="currentMedia"
              :src="currentMedia"
              :alt="product.title"
              @error="markImageFailed(selectedImage)"
            />
            <span v-if="mediaSources.length > 1" class="media-count">
              {{ Math.max(1, mediaSources.indexOf(selectedImage) + 1) }} / {{ mediaSources.length }}
            </span>
          </div>

          <div v-if="mediaSources.length" class="thumbnail-row">
            <button
              v-for="(image, index) in mediaSources"
              :key="image"
              type="button"
              :class="{ active: selectedImage === image }"
              :aria-label="`查看商品图片 ${index + 1}`"
              @click="selectImage(image)"
            >
              <span v-if="failedImages.includes(image)" class="thumb-fallback">不可用</span>
              <img
                v-else
                :src="image"
                :alt="`${product.title} 图片 ${index + 1}`"
                @error="markImageFailed(image)"
              />
            </button>
          </div>

          <div v-if="videoSource" class="video-panel">
            <div class="panel-minihead"><span>PRODUCT VIDEO</span><small>真实商品视频</small></div>
            <video
              v-if="!videoFailed"
              controls
              preload="metadata"
              :src="videoSource"
              :poster="videoPoster || undefined"
              @error="videoFailed = true"
            >
              当前浏览器不支持视频播放。
            </video>
            <p v-else class="media-note">视频暂时无法加载，请查看商品图片。</p>
          </div>
        </section>

        <aside class="product-info">
          <div class="detail-tags">
            <span v-if="product.recommended" class="recommended-tag">推荐</span>
            <span v-if="product.brand" class="brand-chip">{{ product.brand }}</span>
            <span class="category-chip">{{ product.categoryName }}</span>
          </div>
          <h1>{{ product.title }}</h1>
          <p v-if="product.subtitle" class="subtitle">{{ product.subtitle }}</p>

          <div class="price-row">
            <div>
              <span class="field-label">当前规格价格</span>
              <strong class="price">{{ price }}</strong>
            </div>
            <ToggleActions
              target-type="PRODUCT"
              :target-id="product.id"
              :favorite="product.isFavorited"
              :favorite-count="product.favoriteCount"
              :show-like="false"
            />
          </div>

          <div class="stock-row" :class="`stock-${selectedSku?.stockLevel.toLowerCase()}`">
            <span class="status-dot" />
            <strong>{{ stockText || "请选择规格" }}</strong>
            <span v-if="selectedSku && maxBuyQty > 0">最多可购 {{ maxBuyQty }} 件</span>
          </div>

          <section class="purchase-panel" aria-label="规格与购买">
            <div class="field-group">
              <span class="field-label">选择规格</span>
              <div class="sku-options">
                <button
                  v-for="sku in product.skus"
                  :key="sku.id"
                  type="button"
                  class="sku-chip"
                  :class="{ active: selectedSku?.id === sku.id }"
                  @click="selectSku(sku)"
                >
                  <span>{{ sku.specLabel }}</span>
                  <small v-if="sku.stockLevel === 'OUT_OF_STOCK'">暂时无货</small>
                </button>
              </div>
            </div>

            <div class="quantity-row">
              <span class="field-label">购买数量</span>
              <el-input-number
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
              >
                {{ adding ? "加入中…" : "加入购物车" }}
              </el-button>
              <el-button :disabled="isOutOfStock || maxBuyQty < 1 || adding" @click="buyNow">
                立即购买
              </el-button>
              <el-button @click="openIntentDialog">咨询 / 采购意向</el-button>
            </div>
          </section>

          <section class="consult-card">
            <div>
              <span class="ai-label">JIYU AI / 技术咨询</span>
              <h2>不确定它是否适合你的项目？</h2>
              <p>把接口、尺寸或使用场景交给 AI 助手，先做一轮技术确认。</p>
            </div>
            <el-button class="ai-consult-button" @click="openAiConsult">开始咨询</el-button>
          </section>

          <dl class="quick-facts">
            <div>
              <dt>商品分类</dt>
              <dd>{{ product.categoryName }}</dd>
            </div>
            <div>
              <dt>历史销量</dt>
              <dd>{{ product.sales }}</dd>
            </div>
            <div>
              <dt>收藏</dt>
              <dd>{{ product.favoriteCount }}</dd>
            </div>
          </dl>
        </aside>
      </div>

      <section class="detail-tabs">
        <div class="detail-tabbar" role="tablist" aria-label="商品详情">
          <button
            type="button"
            role="tab"
            :aria-selected="activeTab === 'detail'"
            :class="{ active: activeTab === 'detail' }"
            @click="activeTab = 'detail'"
          >
            商品详情
          </button>
          <button
            type="button"
            role="tab"
            :aria-selected="activeTab === 'spec'"
            :class="{ active: activeTab === 'spec' }"
            @click="activeTab = 'spec'"
          >
            规格参数
          </button>
          <button
            type="button"
            role="tab"
            :aria-selected="activeTab === 'after'"
            :class="{ active: activeTab === 'after' }"
            @click="activeTab = 'after'"
          >
            售后说明
          </button>
        </div>

        <div v-if="activeTab === 'detail'" class="detail-panel">
          <template v-if="product.description || product.scenario">
            <section v-if="product.description">
              <h2>商品说明</h2>
              <p class="long-copy">{{ product.description }}</p>
            </section>
            <section v-if="product.scenario">
              <h2>使用场景</h2>
              <p class="long-copy">{{ product.scenario }}</p>
            </section>
          </template>
          <div v-else class="panel-empty">该商品暂未补充详情说明。</div>
        </div>

        <div v-else-if="activeTab === 'spec'" class="detail-panel">
          <section v-if="selectedSku">
            <h2>当前规格</h2>
            <dl class="spec-list">
              <div>
                <dt>规格</dt>
                <dd>{{ selectedSku.specLabel }}</dd>
              </div>
              <div v-for="[key, value] in selectedSpecEntries" :key="key">
                <dt>{{ key }}</dt>
                <dd>{{ value }}</dd>
              </div>
              <div>
                <dt>价格</dt>
                <dd>{{ price }}</dd>
              </div>
              <div>
                <dt>库存</dt>
                <dd>{{ stockText }}</dd>
              </div>
            </dl>
          </section>
          <section>
            <h2>技术参数</h2>
            <dl v-if="paramEntries.length" class="spec-list">
              <div v-for="[key, value] in paramEntries" :key="key">
                <dt>{{ key }}</dt>
                <dd>{{ value }}</dd>
              </div>
            </dl>
            <div v-else class="panel-empty">该商品暂未登记技术参数，请联系项目对接确认。</div>
          </section>
        </div>

        <div v-else class="detail-panel after-sales">
          <section>
            <h2>售后说明</h2>
            <p>商品交付、退换与保修范围以订单页面、商品说明及平台规则为准。</p>
            <p>
              接口、选型或使用问题可先通过“咨询 / 采购意向”或 AI
              技术咨询联系，不要以页面展示替代正式服务承诺。
            </p>
          </section>
        </div>
      </section>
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
          <el-input
            v-model="intentForm.contact"
            maxlength="128"
            placeholder="手机号、微信或其他联系方式"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="intentDialog = false">取消</el-button>
        <el-button type="primary" :loading="intentSubmitting" @click="submitIntent"
          >提交意向</el-button
        >
      </template>
    </el-dialog>
  </main>
</template>

<style scoped>
.detail-page {
  min-height: 100vh;
  color: var(--jiyu-color-ink);
  background:
    radial-gradient(
      circle at 86% 0%,
      color-mix(in srgb, var(--jiyu-color-mint) 38%, transparent),
      transparent 28rem
    ),
    var(--jiyu-color-bg);
}
.detail-shell {
  width: min(calc(100% - 2 * var(--jiyu-space-lg)), 1180px);
  margin: 0 auto;
  padding: var(--jiyu-space-xl) 0 var(--jiyu-space-section);
}
.breadcrumb {
  display: flex;
  flex-wrap: wrap;
  gap: var(--jiyu-space-xs);
  margin-bottom: var(--jiyu-space-xl);
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
}
.breadcrumb a {
  color: var(--jiyu-color-primary);
  text-decoration: none;
}
.detail-main {
  display: grid;
  grid-template-columns: minmax(0, 1.08fr) minmax(380px, 0.92fr);
  gap: clamp(var(--jiyu-space-xl), 5vw, 72px);
  align-items: start;
}
.gallery {
  min-width: 0;
}
.main-media {
  position: relative;
  display: grid;
  aspect-ratio: 4 / 3;
  place-items: center;
  overflow: hidden;
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-lg);
  background: linear-gradient(145deg, var(--jiyu-color-surface-soft), var(--jiyu-color-bg));
}
.main-media > img {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.media-fallback {
  display: grid;
  gap: var(--jiyu-space-xs);
  color: var(--jiyu-color-primary);
  text-align: center;
}
.media-fallback span {
  font-size: var(--jiyu-font-label);
  letter-spacing: var(--jiyu-letter-label);
}
.media-fallback small {
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
}
.media-count {
  position: absolute;
  right: var(--jiyu-space-md);
  bottom: var(--jiyu-space-md);
  padding: 3px var(--jiyu-space-sm);
  border-radius: var(--jiyu-radius-pill);
  color: var(--jiyu-color-on-dark);
  background: rgb(10 30 45 / 62%);
  font-size: var(--jiyu-font-label);
}
.thumbnail-row {
  display: grid;
  grid-template-columns: repeat(5, minmax(0, 1fr));
  gap: var(--jiyu-space-sm);
  margin-top: var(--jiyu-space-md);
}
.thumbnail-row button {
  position: relative;
  aspect-ratio: 1;
  padding: 0;
  overflow: hidden;
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-sm);
  background: var(--jiyu-color-surface-soft);
  cursor: pointer;
}
.thumbnail-row button.active {
  border-color: var(--jiyu-color-primary);
  box-shadow: 0 0 0 2px color-mix(in srgb, var(--jiyu-color-primary) 18%, transparent);
}
.thumbnail-row img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.thumb-fallback {
  display: grid;
  height: 100%;
  place-items: center;
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
}
.video-panel {
  margin-top: var(--jiyu-space-lg);
  padding: var(--jiyu-space-md);
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-card);
  background: var(--jiyu-color-surface);
}
.panel-minihead {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--jiyu-space-sm);
  margin-bottom: var(--jiyu-space-sm);
  color: var(--jiyu-color-primary);
  font-size: var(--jiyu-font-label);
  letter-spacing: var(--jiyu-letter-label);
}
.panel-minihead small {
  color: var(--jiyu-color-muted);
  letter-spacing: 0;
}
.video-panel video {
  display: block;
  width: 100%;
  border-radius: var(--jiyu-radius-sm);
  background: var(--jiyu-color-primary-deep);
}
.media-note {
  margin: 0;
  color: var(--jiyu-color-muted);
}
.product-info {
  position: sticky;
  top: var(--jiyu-space-xl);
  display: grid;
  min-width: 0;
  gap: var(--jiyu-space-lg);
  padding: var(--jiyu-space-lg);
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-lg);
  background: color-mix(in srgb, var(--jiyu-color-surface) 96%, transparent);
  box-shadow: 0 20px 60px rgb(23 50 77 / 6%);
}
.detail-tags {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: var(--jiyu-space-sm);
}
.brand-chip,
.category-chip,
.recommended-tag,
.sku-chip {
  border-radius: var(--jiyu-radius-pill);
}
.brand-chip,
.category-chip {
  padding: var(--jiyu-space-xs) var(--jiyu-space-sm);
  color: var(--jiyu-color-primary);
  background: var(--jiyu-color-surface-soft);
  font-size: var(--jiyu-font-label);
}
.recommended-tag {
  padding: var(--jiyu-space-xs) var(--jiyu-space-sm);
  color: var(--jiyu-color-primary-deep);
  background: var(--jiyu-color-mint);
  font-size: var(--jiyu-font-label);
  font-weight: var(--jiyu-font-weight-title);
}
h1 {
  margin: 0;
  color: var(--jiyu-color-primary-deep);
  font-size: clamp(30px, 4vw, 44px);
  line-height: var(--jiyu-line-headline);
  letter-spacing: var(--jiyu-letter-headline);
}
.subtitle {
  margin: 0;
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-title);
}
.price-row {
  display: flex;
  align-items: end;
  justify-content: space-between;
  gap: var(--jiyu-space-md);
  padding: var(--jiyu-space-lg) 0;
  border-top: 1px solid var(--jiyu-color-border);
  border-bottom: 1px solid var(--jiyu-color-border);
}
.price-row > div {
  display: grid;
  gap: var(--jiyu-space-xs);
}
.price {
  color: var(--jiyu-color-primary);
  font-size: 34px;
  font-weight: var(--jiyu-font-weight-headline);
}
.stock-row {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: var(--jiyu-space-sm);
  font-size: var(--jiyu-font-label);
}
.stock-row > span:last-child {
  color: var(--jiyu-color-muted);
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
  border-radius: 50%;
  background: currentcolor;
}
.purchase-panel {
  display: grid;
  gap: var(--jiyu-space-lg);
}
.field-group,
.quantity-row {
  display: grid;
  gap: var(--jiyu-space-sm);
}
.field-label {
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
  font-weight: var(--jiyu-font-weight-title);
}
.sku-options {
  display: flex;
  flex-wrap: wrap;
  gap: var(--jiyu-space-sm);
}
.sku-chip {
  display: grid;
  gap: 2px;
  padding: var(--jiyu-space-sm) var(--jiyu-space-md);
  border: 1px solid var(--jiyu-color-border-strong);
  color: var(--jiyu-color-ink);
  background: var(--jiyu-color-surface);
  cursor: pointer;
  font: inherit;
  text-align: left;
}
.sku-chip small {
  color: var(--jiyu-color-danger);
  font-size: var(--jiyu-font-label);
}
.sku-chip.active {
  border-color: var(--jiyu-color-primary);
  color: var(--jiyu-color-primary-deep);
  background: var(--jiyu-color-surface-soft);
}
.quantity-row :deep(.el-input-number) {
  width: 150px;
}
.action-row {
  display: flex;
  flex-wrap: wrap;
  gap: var(--jiyu-space-sm);
}
.action-row .el-button {
  min-width: 128px;
  margin-left: 0;
}
.consult-card {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--jiyu-space-lg);
  padding: var(--jiyu-space-md);
  border: 1px solid color-mix(in srgb, var(--jiyu-color-ai) 22%, transparent);
  border-radius: var(--jiyu-radius-card);
  background: color-mix(in srgb, var(--jiyu-color-ai) 8%, var(--jiyu-color-surface));
}
.ai-label {
  color: var(--jiyu-color-ai);
  font-size: var(--jiyu-font-label);
  font-weight: var(--jiyu-font-weight-title);
  letter-spacing: var(--jiyu-letter-label);
}
.consult-card h2 {
  margin: var(--jiyu-space-xs) 0;
  color: var(--jiyu-color-primary-deep);
  font-size: var(--jiyu-font-title);
}
.consult-card p {
  margin: 0;
  color: var(--jiyu-color-muted);
  line-height: var(--jiyu-line-body);
}
.ai-consult-button {
  flex: 0 0 auto;
}
.quick-facts {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  margin: 0;
  padding-top: var(--jiyu-space-md);
  border-top: 1px solid var(--jiyu-color-border);
}
.quick-facts > div {
  padding: 0 var(--jiyu-space-sm);
  border-left: 1px solid var(--jiyu-color-border);
}
.quick-facts > div:first-child {
  padding-left: 0;
  border-left: 0;
}
.quick-facts dt {
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
}
.quick-facts dd {
  margin: var(--jiyu-space-xs) 0 0;
  color: var(--jiyu-color-primary-deep);
  font-weight: var(--jiyu-font-weight-title);
}
.detail-tabs {
  margin-top: var(--jiyu-space-section);
}
.detail-tabbar {
  display: flex;
  gap: var(--jiyu-space-xl);
  border-bottom: 1px solid var(--jiyu-color-border);
}
.detail-tabbar button {
  padding: 0 0 var(--jiyu-space-md);
  border: 0;
  border-bottom: 2px solid transparent;
  color: var(--jiyu-color-muted);
  background: transparent;
  cursor: pointer;
  font: inherit;
  font-weight: var(--jiyu-font-weight-title);
}
.detail-tabbar button.active {
  border-color: var(--jiyu-color-primary);
  color: var(--jiyu-color-primary-deep);
}
.detail-panel {
  display: grid;
  max-width: 900px;
  gap: var(--jiyu-space-xl);
  padding-top: var(--jiyu-space-xl);
}
.detail-panel h2 {
  margin: 0 0 var(--jiyu-space-sm);
  color: var(--jiyu-color-primary-deep);
  font-size: var(--jiyu-font-headline);
}
.detail-panel p {
  margin: 0;
  color: var(--jiyu-color-muted);
  line-height: var(--jiyu-line-body);
}
.long-copy {
  white-space: pre-line;
}
.spec-list {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  margin: 0;
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-card);
  overflow: hidden;
}
.spec-list > div {
  display: grid;
  grid-template-columns: 110px minmax(0, 1fr);
  border-bottom: 1px solid var(--jiyu-color-border);
}
.spec-list > div:nth-last-child(-n + 2) {
  border-bottom: 0;
}
.spec-list dt,
.spec-list dd {
  padding: var(--jiyu-space-sm) var(--jiyu-space-md);
}
.spec-list dt {
  color: var(--jiyu-color-muted);
  background: var(--jiyu-color-surface-soft);
}
.spec-list dd {
  margin: 0;
  overflow-wrap: anywhere;
}
.panel-empty {
  padding: var(--jiyu-space-xl);
  border: 1px dashed var(--jiyu-color-border-strong);
  border-radius: var(--jiyu-radius-card);
  color: var(--jiyu-color-muted);
  background: var(--jiyu-color-surface);
}
.after-sales {
  max-width: 760px;
}
.dialog-note {
  margin: 0 0 var(--jiyu-space-lg);
  color: var(--jiyu-color-muted);
  line-height: var(--jiyu-line-body);
}
.empty-state {
  padding-top: 120px;
  text-align: center;
}
.empty-state h1 {
  margin: var(--jiyu-space-sm) 0;
  font-size: 32px;
}
.empty-state p:not(.kicker) {
  color: var(--jiyu-color-muted);
}
.kicker {
  color: var(--jiyu-color-primary);
  font-size: var(--jiyu-font-label);
  letter-spacing: var(--jiyu-letter-label);
}
.detail-skeleton {
  display: grid;
  grid-template-columns: minmax(0, 1.1fr) minmax(360px, 0.9fr);
  gap: var(--jiyu-space-xl);
}
.detail-skeleton > div {
  min-height: 480px;
  border-radius: var(--jiyu-radius-lg);
  background: linear-gradient(
    90deg,
    var(--jiyu-color-surface-soft),
    var(--jiyu-color-bg),
    var(--jiyu-color-surface-soft)
  );
  background-size: 200% 100%;
}
@media (max-width: 960px) {
  .detail-main,
  .detail-skeleton {
    grid-template-columns: 1fr;
  }
  .product-info {
    position: static;
  }
  .gallery {
    max-width: 760px;
  }
}
@media (max-width: 620px) {
  .detail-shell {
    width: min(calc(100% - 2 * var(--jiyu-space-md)), 1180px);
    padding-top: var(--jiyu-space-lg);
  }
  .product-info {
    padding: var(--jiyu-space-md);
  }
  h1 {
    font-size: 30px;
  }
  .price-row,
  .consult-card {
    align-items: stretch;
    flex-direction: column;
  }
  .action-row .el-button {
    width: 100%;
  }
  .quick-facts {
    grid-template-columns: 1fr;
  }
  .quick-facts > div {
    padding: var(--jiyu-space-sm) 0;
    border-top: 1px solid var(--jiyu-color-border);
    border-left: 0;
  }
  .quick-facts > div:first-child {
    border-top: 0;
  }
  .detail-tabbar {
    gap: var(--jiyu-space-lg);
    overflow-x: auto;
  }
  .detail-tabbar button {
    white-space: nowrap;
  }
  .spec-list {
    grid-template-columns: 1fr;
  }
  .spec-list > div:nth-last-child(-n + 2) {
    border-bottom: 1px solid var(--jiyu-color-border);
  }
  .spec-list > div:last-child {
    border-bottom: 0;
  }
}
</style>
