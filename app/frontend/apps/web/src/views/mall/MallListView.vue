<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, reactive, ref, watch } from "vue";
import { ElMessage } from "element-plus";
import { ApiError, getCategories, listProducts } from "@jiyu/api-client";
import {
  STOCK_LEVEL_TEXT,
  type CategoryView,
  type PageResult,
  type ProductListView,
  type ProductSort,
  type StockLevel,
} from "@jiyu/shared";
import { useRoute, useRouter } from "vue-router";
import ProductCard from "../../components/ProductCard.vue";
import SiteHeader from "../../components/SiteHeader.vue";
const route = useRoute();
const router = useRouter();
const categories = ref<CategoryView[]>([]);
const products = ref<PageResult<ProductListView>>({ items: [], page: 1, size: 12, total: 0 });
const initialLoading = ref(true);
const refreshing = ref(false);
const error = ref(false);
const keywordTimer = ref<ReturnType<typeof setTimeout>>();
let productRequestSeq = 0;
const filters = reactive<{
  page: number;
  categoryId?: number;
  keyword: string;
  sort: ProductSort;
  stockLevel?: StockLevel;
  minPrice?: number;
  maxPrice?: number;
}>({ page: 1, keyword: "", sort: "default" });
const stockOptions: Array<{ value?: StockLevel; label: string }> = [
  { label: "全部库存" },
  { value: "SUFFICIENT", label: STOCK_LEVEL_TEXT.SUFFICIENT },
  { value: "LOW", label: STOCK_LEVEL_TEXT.LOW },
  { value: "OUT_OF_STOCK", label: STOCK_LEVEL_TEXT.OUT_OF_STOCK },
];
const hasFilters = computed(() =>
  Boolean(
    filters.categoryId ||
    filters.keyword ||
    filters.stockLevel ||
    filters.minPrice ||
    filters.maxPrice,
  ),
);
const scopeLabel = computed(() => {
  const category = categories.value.find((item) => item.id === filters.categoryId);
  if (filters.keyword) return filters.keyword;
  return category?.name || "全部商品";
});
const resultSummary = computed(() => {
  if (initialLoading.value) return "正在读取商品目录";
  if (error.value) return "目录暂时不可用";
  return `当前范围：${scopeLabel.value} · ${products.value.total} 件`;
});
function numberQuery(value: unknown) {
  const number = Number(value);
  return Number.isFinite(number) && number > 0 ? number : undefined;
}
function restoreFromUrl() {
  filters.page = numberQuery(route.query.page) ?? 1;
  filters.categoryId = numberQuery(route.query.categoryId);
  filters.keyword = typeof route.query.keyword === "string" ? route.query.keyword : "";
  const sort = route.query.sort;
  filters.sort = ["default", "recommended", "sales", "price_asc", "price_desc"].includes(
    String(sort),
  )
    ? (sort as ProductSort)
    : "default";
  const stock = route.query.stockLevel;
  filters.stockLevel = ["SUFFICIENT", "LOW", "OUT_OF_STOCK"].includes(String(stock))
    ? (stock as StockLevel)
    : undefined;
  filters.minPrice = numberQuery(route.query.minPrice);
  filters.maxPrice = numberQuery(route.query.maxPrice);
}
async function syncUrl() {
  const query: Record<string, string> = {};
  if (filters.page > 1) query.page = String(filters.page);
  if (filters.categoryId) query.categoryId = String(filters.categoryId);
  if (filters.keyword) query.keyword = filters.keyword;
  if (filters.sort !== "default") query.sort = filters.sort;
  if (filters.stockLevel) query.stockLevel = filters.stockLevel;
  if (filters.minPrice !== undefined) query.minPrice = String(filters.minPrice);
  if (filters.maxPrice !== undefined) query.maxPrice = String(filters.maxPrice);
  const queryValue = (value: unknown) => {
    if (Array.isArray(value)) return value.join(",");
    return value == null ? undefined : String(value);
  };
  const keys = new Set([...Object.keys(route.query), ...Object.keys(query)]);
  const unchanged = [...keys].every((key) => queryValue(route.query[key]) === query[key]);
  if (unchanged) return;
  await router.replace({ query });
}
async function loadProducts() {
  const requestSeq = ++productRequestSeq;
  if (
    filters.minPrice !== undefined &&
    filters.maxPrice !== undefined &&
    filters.minPrice > filters.maxPrice
  ) {
    ElMessage.warning("最低价格不能高于最高价格");
    initialLoading.value = false;
    refreshing.value = false;
    return;
  }
  const isInitialLoad = initialLoading.value;
  if (isInitialLoad) initialLoading.value = true;
  else refreshing.value = true;
  error.value = false;
  try {
    const response = await listProducts({
      page: filters.page,
      size: 12,
      categoryId: filters.categoryId,
      keyword: filters.keyword || undefined,
      minPriceCents:
        filters.minPrice === undefined ? undefined : Math.round(filters.minPrice * 100),
      maxPriceCents:
        filters.maxPrice === undefined ? undefined : Math.round(filters.maxPrice * 100),
      stockLevel: filters.stockLevel,
      sort: filters.sort,
    });
    if (requestSeq !== productRequestSeq) return;
    products.value = response.data;
  } catch (cause) {
    if (requestSeq !== productRequestSeq) return;
    error.value = true;
    ElMessage.error(cause instanceof ApiError ? cause.message : "商品加载失败，请重试");
  } finally {
    if (requestSeq === productRequestSeq) {
      initialLoading.value = false;
      refreshing.value = false;
    }
  }
}
function applyFilters() {
  filters.page = 1;
  void syncUrl();
}
function handleKeywordInput() {
  if (keywordTimer.value) clearTimeout(keywordTimer.value);
  keywordTimer.value = setTimeout(applyFilters, 300);
}
function selectCategory(categoryId?: number) {
  filters.categoryId = categoryId;
  applyFilters();
}
function clearFilters() {
  filters.categoryId = undefined;
  filters.keyword = "";
  filters.sort = "default";
  filters.stockLevel = undefined;
  filters.minPrice = undefined;
  filters.maxPrice = undefined;
  applyFilters();
}
function handlePageChange(page: number) {
  filters.page = page;
  void syncUrl();
}
onMounted(async () => {
  try {
    categories.value = (await getCategories()).data;
  } catch (cause) {
    ElMessage.error(cause instanceof ApiError ? cause.message : "分类加载失败，请重试");
  }
});
onBeforeUnmount(() => {
  if (keywordTimer.value) clearTimeout(keywordTimer.value);
});
watch(
  () => route.query,
  () => {
    restoreFromUrl();
    void loadProducts();
  },
  { deep: true, immediate: true },
);
</script>
<template>
  <main class="mall-page">
    <SiteHeader bordered />
    <section class="mall-shell">
      <header class="mall-heading">
        <div class="heading-copy">
          <p class="kicker">THE CATALOG / JIYU ROBOTICS</p>
          <h1>为下一次实验，<br />准备合适的工具。</h1>
          <p>从机器人本体到实验配件，按真实分类、库存与预算收窄范围。</p>
        </div>
        <div class="heading-summary">
          <span>CATALOG STATUS</span>
          <strong>{{ products.total }}</strong>
          <small>件可浏览商品</small>
        </div>
      </header>
      <section class="filters" aria-label="商品筛选工作区">
        <div class="filters-heading">
          <div>
            <p class="panel-kicker">FILTER WORKSPACE</p>
            <h2>筛选工作区</h2>
          </div>
          <button v-if="hasFilters" class="clear-button" type="button" @click="clearFilters">
            清空全部筛选
          </button>
        </div>
        <el-input
          v-model="filters.keyword"
          class="search-input"
          clearable
          aria-label="搜索商品"
          placeholder="搜索商品名称或副标题"
          @input="handleKeywordInput"
        />
        <div class="filter-row">
          <div class="filter-block">
            <span class="filter-label">商品分类</span>
            <div class="chip-group">
              <button
                type="button"
                class="chip"
                :class="{ active: !filters.categoryId }"
                @click="selectCategory()"
              >
                全部分类
              </button>
              <button
                v-for="category in categories"
                :key="category.id"
                type="button"
                class="chip"
                :class="{ active: filters.categoryId === category.id }"
                @click="selectCategory(category.id)"
              >
                {{ category.name }}
              </button>
            </div>
          </div>
          <label class="sort-field">
            <span class="filter-label">排序方式</span>
            <el-select
              v-model="filters.sort"
              class="sort-select"
              aria-label="排序"
              @change="applyFilters"
            >
              <el-option label="推荐优先" value="recommended" />
              <el-option label="综合排序" value="default" />
              <el-option label="销量优先" value="sales" />
              <el-option label="价格从低到高" value="price_asc" />
              <el-option label="价格从高到低" value="price_desc" />
            </el-select>
          </label>
        </div>
        <div class="filter-row filter-row--secondary">
          <div class="filter-block">
            <span class="filter-label">库存状态</span>
            <div class="chip-group">
              <button
                v-for="option in stockOptions"
                :key="option.label"
                type="button"
                class="chip"
                :class="{ active: filters.stockLevel === option.value }"
                @click="
                  filters.stockLevel = option.value;
                  applyFilters();
                "
              >
                {{ option.label }}
              </button>
            </div>
          </div>
          <div class="price-filter">
            <span class="filter-label">价格区间（元）</span>
            <div class="price-inputs">
              <el-input-number
                v-model="filters.minPrice"
                :min="0"
                :precision="2"
                controls-position="right"
                aria-label="最低价格"
                placeholder="最低"
                @change="applyFilters"
              />
              <span aria-hidden="true">—</span>
              <el-input-number
                v-model="filters.maxPrice"
                :min="0"
                :precision="2"
                controls-position="right"
                aria-label="最高价格"
                placeholder="最高"
                @change="applyFilters"
              />
            </div>
          </div>
        </div>
        <div class="catalog-scope" aria-live="polite">{{ resultSummary }}</div>
      </section>
      <div class="product-results" :class="{ 'is-refreshing': refreshing }" :aria-busy="refreshing">
        <div v-if="initialLoading" class="product-grid" aria-label="商品加载中">
          <div v-for="index in 8" :key="index" class="skeleton-card">
            <div class="skeleton-image" />
            <div class="skeleton-line" />
            <div class="skeleton-line short" />
          </div>
        </div>
        <div v-else-if="error" class="empty-state">
          <p class="empty-kicker">CATALOG UNAVAILABLE</p>
          <h2>商品暂时无法加载</h2>
          <p>请检查服务状态后重试，当前筛选条件仍会保留。</p>
          <el-button type="primary" @click="loadProducts">重新加载</el-button>
        </div>
        <div v-else-if="products.items.length === 0" class="empty-state">
          <p class="empty-kicker">NO MATCHING PRODUCTS</p>
          <h2>没有找到匹配商品</h2>
          <p>试试清空筛选条件，或换一个商品名称继续查找。</p>
          <el-button v-if="hasFilters" @click="clearFilters">清空筛选</el-button>
        </div>
        <div v-else class="product-grid">
          <ProductCard v-for="product in products.items" :key="product.id" :product="product" />
        </div>
      </div>
      <el-pagination
        v-if="!initialLoading && products.total > 0"
        v-model:current-page="filters.page"
        :disabled="refreshing"
        class="pagination"
        background
        layout="prev, pager, next"
        :page-size="products.size"
        :total="products.total"
        @current-change="handlePageChange"
      />
    </section>
  </main>
</template>
<style scoped>
.mall-page {
  min-height: 100vh;
  color: var(--jiyu-color-ink);
  background:
    radial-gradient(
      circle at 8% 0%,
      color-mix(in srgb, var(--jiyu-color-mint) 42%, transparent),
      transparent 26rem
    ),
    var(--jiyu-color-bg);
}
.mall-shell {
  width: min(calc(100% - 2 * var(--jiyu-space-lg)), var(--jiyu-layout-page-max));
  margin: 0 auto;
  padding: var(--jiyu-space-section) 0;
}
.mall-heading {
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(180px, 240px);
  align-items: end;
  gap: var(--jiyu-space-xl);
  margin-bottom: var(--jiyu-space-xl);
}
.kicker,
.panel-kicker,
.empty-kicker {
  margin: 0;
  color: var(--jiyu-color-primary);
  font-size: var(--jiyu-font-label);
  font-weight: var(--jiyu-font-weight-headline);
  letter-spacing: var(--jiyu-letter-label);
}
h1 {
  max-width: 760px;
  margin: var(--jiyu-space-sm) 0;
  color: var(--jiyu-color-primary-deep);
  font-size: clamp(36px, 5vw, 62px);
  line-height: var(--jiyu-line-display);
  letter-spacing: var(--jiyu-letter-display);
}
.heading-copy > p:last-child {
  max-width: 620px;
  margin: 0;
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-title);
  line-height: var(--jiyu-line-body);
}
.heading-summary {
  display: grid;
  justify-items: end;
  padding: var(--jiyu-space-md);
  border-left: 1px solid var(--jiyu-color-border-strong);
  color: var(--jiyu-color-muted);
}
.heading-summary span {
  font-size: var(--jiyu-font-label);
  letter-spacing: var(--jiyu-letter-label);
}
.heading-summary strong {
  color: var(--jiyu-color-primary-deep);
  font-size: clamp(44px, 6vw, 72px);
  line-height: 1;
}
.heading-summary small {
  font-size: var(--jiyu-font-label);
}
.filters {
  display: grid;
  gap: var(--jiyu-space-lg);
  margin-bottom: var(--jiyu-space-xl);
  padding: var(--jiyu-space-lg);
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-lg);
  background: color-mix(in srgb, var(--jiyu-color-surface) 94%, transparent);
  box-shadow: 0 18px 50px rgb(23 50 77 / 5%);
}
.filters-heading {
  display: flex;
  align-items: end;
  justify-content: space-between;
  gap: var(--jiyu-space-md);
}
.filters-heading h2 {
  margin: var(--jiyu-space-xs) 0 0;
  color: var(--jiyu-color-primary-deep);
  font-size: var(--jiyu-font-headline);
}
.clear-button {
  padding: 0;
  border: 0;
  color: var(--jiyu-color-primary);
  background: transparent;
  cursor: pointer;
  font: inherit;
  font-weight: var(--jiyu-font-weight-title);
}
.search-input {
  max-width: 560px;
}
.filter-row {
  display: flex;
  align-items: end;
  justify-content: space-between;
  gap: var(--jiyu-space-xl);
}
.filter-block,
.sort-field,
.price-filter {
  display: grid;
  min-width: 0;
  gap: var(--jiyu-space-sm);
}
.filter-label {
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
  font-weight: var(--jiyu-font-weight-title);
}
.chip-group {
  display: flex;
  flex-wrap: wrap;
  gap: var(--jiyu-space-xs);
}
.chip {
  min-height: 34px;
  padding: 0 var(--jiyu-space-md);
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-pill);
  color: var(--jiyu-color-muted);
  background: var(--jiyu-color-surface);
  cursor: pointer;
  font: inherit;
  transition:
    color var(--jiyu-motion-duration-fast) var(--jiyu-motion-ease-out),
    border-color var(--jiyu-motion-duration-fast) var(--jiyu-motion-ease-out),
    background var(--jiyu-motion-duration-fast) var(--jiyu-motion-ease-out);
}
.chip:hover,
.chip.active {
  border-color: var(--jiyu-color-primary);
  color: var(--jiyu-color-primary-deep);
  background: var(--jiyu-color-surface-soft);
}
.chip.active {
  font-weight: var(--jiyu-font-weight-title);
}
.sort-field {
  flex: 0 0 220px;
}
.sort-select {
  width: 100%;
}
.price-filter {
  flex: 0 0 auto;
}
.price-inputs {
  display: flex;
  align-items: center;
  gap: var(--jiyu-space-sm);
  color: var(--jiyu-color-muted);
}
.price-inputs :deep(.el-input-number) {
  width: 138px;
}
.catalog-scope {
  padding-top: var(--jiyu-space-md);
  border-top: 1px solid var(--jiyu-color-border);
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
}
.product-results {
  position: relative;
  min-height: 560px;
}
.product-results.is-refreshing::after {
  position: absolute;
  inset: 0;
  z-index: 1;
  border-radius: var(--jiyu-radius-card);
  background: color-mix(in srgb, var(--jiyu-color-surface) 58%, transparent);
  content: "";
  cursor: wait;
}
.product-results.is-refreshing > * {
  opacity: 0.58;
  pointer-events: none;
}
.product-grid {
  display: grid;
  min-height: 560px;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: var(--jiyu-space-lg);
}
.skeleton-card {
  overflow: hidden;
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-card);
  background: var(--jiyu-color-surface);
}
.skeleton-image {
  aspect-ratio: 4 / 3;
  background: linear-gradient(
    90deg,
    var(--jiyu-color-surface-soft),
    var(--jiyu-color-bg),
    var(--jiyu-color-surface-soft)
  );
  background-size: 200% 100%;
}
.skeleton-line {
  width: 70%;
  height: 14px;
  margin: var(--jiyu-space-md) var(--jiyu-space-md) var(--jiyu-space-sm);
  border-radius: var(--jiyu-radius-xs);
  background: var(--jiyu-color-border);
}
.skeleton-line.short {
  width: 42%;
  margin-top: 0;
  margin-bottom: var(--jiyu-space-lg);
}
.empty-state {
  padding: var(--jiyu-space-section) var(--jiyu-space-lg);
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-lg);
  background: var(--jiyu-color-surface);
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
.pagination {
  justify-content: center;
  margin-top: var(--jiyu-space-xl);
}
@media (max-width: 1040px) {
  .product-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .filter-row {
    align-items: stretch;
    flex-direction: column;
  }
  .sort-field {
    flex-basis: auto;
  }
}
@media (max-width: 700px) {
  .mall-shell {
    width: min(calc(100% - 2 * var(--jiyu-space-md)), var(--jiyu-layout-page-max));
    padding-top: var(--jiyu-space-xl);
  }
  .mall-heading {
    grid-template-columns: 1fr;
    gap: var(--jiyu-space-lg);
  }
  .heading-summary {
    justify-items: start;
    border-top: 1px solid var(--jiyu-color-border-strong);
    border-left: 0;
    padding: var(--jiyu-space-md) 0 0;
  }
  h1 {
    font-size: 36px;
  }
  .filters {
    padding: var(--jiyu-space-md);
  }
  .filters-heading {
    align-items: start;
    flex-direction: column;
  }
  .search-input {
    max-width: none;
  }
  .price-inputs {
    flex-wrap: wrap;
  }
  .price-inputs :deep(.el-input-number) {
    width: 100%;
  }
  .product-grid {
    grid-template-columns: 1fr;
  }
}
@media (prefers-reduced-motion: reduce) {
  .chip {
    transition: none;
  }
}
</style>
