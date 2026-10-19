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
import { catalogCategoryIds, catalogTaxonomy, findCatalogSelection } from "./catalogTaxonomy";
const route = useRoute();
const router = useRouter();
const categories = ref<CategoryView[]>([]);
const categoriesLoading = ref(true);
const categoriesError = ref(false);
const products = ref<PageResult<ProductListView>>({ items: [], page: 1, size: 12, total: 0 });
const initialLoading = ref(true);
const refreshing = ref(false);
const error = ref(false);
const keywordTimer = ref<ReturnType<typeof setTimeout>>();
let productRequestSeq = 0;
const filters = reactive<{
  page: number;
  categoryId?: number;
  primary?: string;
  secondary?: string;
  keyword: string;
  sort: ProductSort;
  stockLevel?: StockLevel;
  minPrice?: number;
  maxPrice?: number;
}>({ page: 1, keyword: "", sort: "default" });
const legacySelection = computed(() => findCatalogSelection(categories.value, filters.categoryId));
const selectedPrimary = computed(() => filters.primary ?? legacySelection.value?.primary);
const selectedSecondary = computed(() => filters.secondary ?? legacySelection.value?.secondary);
const primaryCategory = computed(() =>
  catalogTaxonomy.find((item) => item.name === selectedPrimary.value),
);
const stockOptions: Array<{ value?: StockLevel; label: string }> = [
  { label: "全部库存" },
  { value: "SUFFICIENT", label: STOCK_LEVEL_TEXT.SUFFICIENT },
  { value: "LOW", label: STOCK_LEVEL_TEXT.LOW },
  { value: "OUT_OF_STOCK", label: STOCK_LEVEL_TEXT.OUT_OF_STOCK },
];
const hasFilters = computed(() =>
  Boolean(
    filters.categoryId ||
    filters.primary ||
    filters.keyword ||
    filters.stockLevel ||
    filters.minPrice ||
    filters.maxPrice,
  ),
);
const hasAdvancedFilters = computed(() =>
  Boolean(filters.stockLevel || filters.minPrice !== undefined || filters.maxPrice !== undefined),
);
const scopeLabel = computed(() => {
  const category = categories.value.find((item) => item.id === filters.categoryId);
  const selection = [selectedPrimary.value, selectedSecondary.value].filter(Boolean).join(" / ");
  const scope = selection || category?.name || "全部商品";
  return filters.keyword ? `${scope} · “${filters.keyword}”` : scope;
});
const resultSummary = computed(() => {
  if (initialLoading.value) return "正在读取商品目录";
  if (error.value) return "目录暂时不可用";
  if (refreshing.value) return `当前范围：${scopeLabel.value} · 正在更新`;
  return `当前范围：${scopeLabel.value} · ${products.value.total} 件`;
});
function numberQuery(value: unknown) {
  const number = Number(value);
  return Number.isFinite(number) && number > 0 ? number : undefined;
}
function restoreFromUrl() {
  filters.page = numberQuery(route.query.page) ?? 1;
  filters.categoryId = numberQuery(route.query.categoryId);
  const primary = catalogTaxonomy.find((item) => item.name === route.query.primary);
  filters.primary = primary?.name;
  filters.secondary = primary?.children.find((item) => item.name === route.query.secondary)?.name;
  if (filters.primary) filters.categoryId = undefined;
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
  if (filters.primary) query.primary = filters.primary;
  if (filters.secondary) query.secondary = filters.secondary;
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
  // 分类加载完成后再解析大类，避免首屏或刷新时短暂显示全部商品。
  if (categoriesLoading.value || categoriesError.value) return;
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
    const categoryIds = filters.primary
      ? catalogCategoryIds(categories.value, filters.primary, filters.secondary)
      : undefined;
    if (categoryIds?.length === 0) {
      products.value = { items: [], page: filters.page, size: 12, total: 0 };
      initialLoading.value = false;
      refreshing.value = false;
      error.value = false;
      return;
    }
    const response = await listProducts({
      page: filters.page,
      size: 12,
      categoryId: filters.categoryId,
      categoryIds,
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
function selectPrimary(primary?: string) {
  filters.primary = primary;
  filters.secondary = undefined;
  filters.categoryId = undefined;
  applyFilters();
}
function selectSecondary(secondary?: string) {
  filters.primary = selectedPrimary.value;
  filters.secondary = secondary;
  filters.categoryId = undefined;
  applyFilters();
}
function clearFilters() {
  filters.categoryId = undefined;
  filters.primary = undefined;
  filters.secondary = undefined;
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
async function loadCategories() {
  categoriesLoading.value = true;
  categoriesError.value = false;
  error.value = false;
  try {
    categories.value = (await getCategories()).data;
  } catch (cause) {
    categoriesError.value = true;
    error.value = true;
    initialLoading.value = false;
    ElMessage.error(cause instanceof ApiError ? cause.message : "分类加载失败，请重试");
  } finally {
    categoriesLoading.value = false;
  }
  if (!categoriesError.value) await loadProducts();
}
function retryCatalog() {
  if (categoriesError.value) void loadCategories();
  else void loadProducts();
}
onMounted(loadCategories);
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
        <div class="heading-orbit" aria-hidden="true"><span /><span /></div>
        <div class="heading-copy">
          <p class="kicker">
            <span class="kicker-dot" aria-hidden="true" />THE CATALOG / JIYU ROBOTICS
          </p>
          <h1>为下一次实验，<br />准备合适的工具。</h1>
          <p>从机器人本体到实验配件，按真实分类、库存与预算收窄范围。</p>
        </div>
        <div class="heading-summary">
          <span class="summary-label">机器人装备目录 <i aria-hidden="true">/ 01</i></span>
          <strong>{{ products.total.toString().padStart(2, "0") }}</strong>
          <small>件可浏览商品 <span aria-hidden="true">↗</span></small>
        </div>
      </header>
      <section class="filters" aria-label="商品筛选工作区">
        <div class="filters-topline">
          <div class="filters-heading">
            <div>
              <p class="panel-kicker">REFINE / 01</p>
              <h2>筛选商品</h2>
            </div>
            <button v-if="hasFilters" class="clear-button" type="button" @click="clearFilters">
              清空筛选
            </button>
          </div>
          <el-input
            v-model="filters.keyword"
            class="search-input"
            clearable
            aria-label="搜索商品"
            placeholder="搜索商品名称或副标题"
            @input="handleKeywordInput"
            ><template #prefix
              ><svg viewBox="0 0 24 24" aria-hidden="true">
                <circle cx="11" cy="11" r="6.5" />
                <path d="m16 16 4.5 4.5" /></svg></template
          ></el-input>
        </div>
        <div class="catalog-filters">
          <div class="filter-block">
            <span class="filter-label">商品分类</span>
            <div class="catalog-primary" role="group" aria-label="商品一级分类">
              <button
                type="button"
                class="category-tab category-tab--all"
                :class="{ active: !selectedPrimary && !filters.categoryId }"
                :aria-pressed="!selectedPrimary && !filters.categoryId"
                @click="selectPrimary()"
              >
                全部
              </button>
              <button
                v-for="category in catalogTaxonomy"
                :key="category.name"
                type="button"
                class="category-tab"
                :class="{ active: selectedPrimary === category.name }"
                :aria-pressed="selectedPrimary === category.name"
                @click="selectPrimary(category.name)"
              >
                {{ category.name }}
              </button>
            </div>
          </div>
          <div v-if="primaryCategory?.children.length" class="catalog-subfilter">
            <nav class="catalog-breadcrumb" aria-label="商品分类路径">
              <button type="button" @click="selectPrimary()">全部</button>
              <span aria-hidden="true">/</span>
              <span>{{ selectedPrimary }}</span>
            </nav>
            <div class="catalog-secondary" role="group" :aria-label="`${selectedPrimary}二级分类`">
              <button
                type="button"
                class="subcategory-tab subcategory-tab--all"
                :class="{ active: !selectedSecondary }"
                :aria-pressed="!selectedSecondary"
                @click="selectSecondary()"
              >
                全部
              </button>
              <button
                v-for="category in primaryCategory.children"
                :key="category.name"
                type="button"
                class="subcategory-tab"
                :class="{ active: selectedSecondary === category.name }"
                :aria-pressed="selectedSecondary === category.name"
                @click="selectSecondary(category.name)"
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
        <details class="advanced-filters" :open="hasAdvancedFilters">
          <summary>
            <span>更多筛选</span>
            <span class="advanced-summary-note">库存状态 · 价格区间</span>
          </summary>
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
        </details>
        <div class="catalog-scope" aria-live="polite">{{ resultSummary }}</div>
      </section>
      <div class="results-header">
        <div>
          <p class="results-kicker">CATALOG RESULTS</p>
          <h2>探索机器人装备</h2>
        </div>
        <span class="results-count">{{ products.total }} <small>ITEMS</small></span>
      </div>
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
          <el-button type="primary" @click="retryCatalog">重新加载</el-button>
        </div>
        <div v-else-if="products.items.length === 0" class="empty-state">
          <p class="empty-kicker">NO MATCHING PRODUCTS</p>
          <h2>没有找到匹配商品</h2>
          <p>当前范围「{{ scopeLabel }}」暂无匹配商品，可以切换分类或调整筛选条件。</p>
          <div class="empty-actions">
            <el-button v-if="selectedSecondary" @click="selectSecondary()"
              >查看该类全部商品</el-button
            >
            <el-button v-if="hasFilters" @click="clearFilters">查看全部商品</el-button>
          </div>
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
  background: var(--jiyu-background-page);
}
.mall-shell {
  position: relative;
  width: min(calc(100% - 2 * var(--jiyu-space-lg)), var(--jiyu-layout-page-max));
  margin: 0 auto;
  padding: 56px 0 76px;
}
.mall-heading {
  position: relative;
  overflow: hidden;
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(180px, 240px);
  align-items: end;
  gap: var(--jiyu-space-xl);
  min-height: 260px;
  margin-bottom: 32px;
  padding: 28px 0 24px;
  isolation: isolate;
}
.heading-orbit {
  position: absolute;
  z-index: -1;
  top: -32px;
  right: 8%;
  width: 280px;
  height: 280px;
  border: 1px solid rgb(42 111 151 / 13%);
  border-radius: 50%;
  box-shadow:
    0 0 0 24px rgb(141 225 227 / 8%),
    0 0 0 56px rgb(128 89 168 / 5%);
}
.heading-orbit::before,
.heading-orbit::after {
  position: absolute;
  border-radius: 50%;
  content: "";
}
.heading-orbit::before {
  inset: 72px;
  background: radial-gradient(
    circle at 30% 25%,
    rgb(141 225 227 / 62%),
    rgb(128 89 168 / 10%) 55%,
    transparent 72%
  );
  filter: blur(1px);
}
.heading-orbit::after {
  top: 36px;
  left: 44px;
  width: 6px;
  height: 6px;
  background: var(--jiyu-color-cyan);
  box-shadow: 0 0 0 5px rgb(141 225 227 / 20%);
}
.kicker,
.panel-kicker,
.empty-kicker,
.results-kicker {
  margin: 0;
  color: var(--jiyu-color-primary);
  font-size: var(--jiyu-font-label);
  font-weight: var(--jiyu-font-weight-headline);
  letter-spacing: var(--jiyu-letter-label);
}
.kicker {
  display: inline-flex;
  align-items: center;
  gap: 9px;
}
.kicker-dot {
  display: inline-block;
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: var(--jiyu-color-cyan);
  box-shadow: 0 0 0 4px rgb(141 225 227 / 20%);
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
  padding: 18px 0 18px 24px;
  border-left: 1px solid var(--jiyu-color-border-strong);
  color: var(--jiyu-color-muted);
}
.heading-summary span {
  font-size: var(--jiyu-font-label);
  letter-spacing: var(--jiyu-letter-label);
}
.heading-summary .summary-label {
  display: flex;
  width: 100%;
  justify-content: space-between;
  gap: 10px;
}
.heading-summary i {
  color: var(--jiyu-color-primary);
  font-style: normal;
  letter-spacing: 0;
}
.heading-summary strong {
  color: var(--jiyu-color-primary-deep);
  font-size: 2.5rem;
  margin-block: 0.5rem;
  font-variant-numeric: tabular-nums;
  line-height: 1;
}
.heading-summary small {
  font-size: var(--jiyu-font-label);
}
.heading-summary small span {
  color: var(--jiyu-color-primary);
}
.filters {
  position: relative;
  display: grid;
  gap: 16px;
  margin-bottom: 24px;
  padding: 20px 24px;
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-lg);
  background: color-mix(in srgb, var(--jiyu-color-surface) 96%, transparent);
  box-shadow: var(--jiyu-shadow-panel);
}
.filters::before {
  position: absolute;
  top: 0;
  right: 15%;
  left: 15%;
  height: 2px;
  border-radius: 0 0 var(--jiyu-radius-pill) var(--jiyu-radius-pill);
  background: linear-gradient(
    90deg,
    var(--jiyu-color-cyan),
    var(--jiyu-color-primary),
    var(--jiyu-color-ai)
  );
  content: "";
}
.filters-heading {
  display: flex;
  align-items: end;
  justify-content: space-between;
  gap: var(--jiyu-space-md);
}
.filters-topline {
  display: grid;
  grid-template-columns: minmax(180px, 0.45fr) minmax(280px, 1fr);
  align-items: center;
  gap: 28px;
}
.filters-heading h2 {
  margin: 2px 0 0;
  color: var(--jiyu-color-primary-deep);
  font-size: 1.25rem;
  line-height: 1.3;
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
  width: 100%;
  max-width: none;
}
.search-input :deep(.el-input__wrapper) {
  min-height: 48px;
  border-radius: var(--jiyu-radius-control);
  background: var(--jiyu-color-bg);
  box-shadow: 0 0 0 1px var(--jiyu-color-border-strong) inset;
}
.search-input :deep(.el-input__prefix) {
  color: var(--jiyu-color-primary);
}
.search-input :deep(.el-input__prefix svg) {
  width: 18px;
  height: 18px;
  fill: none;
  stroke: currentColor;
  stroke-linecap: round;
  stroke-width: 1.8;
}
.filter-row {
  display: flex;
  align-items: end;
  justify-content: space-between;
  gap: var(--jiyu-space-xl);
}
.advanced-filters {
  border-top: 1px solid var(--jiyu-color-border);
}
.advanced-filters summary {
  display: flex;
  min-height: 40px;
  align-items: center;
  justify-content: space-between;
  gap: var(--jiyu-space-md);
  color: var(--jiyu-color-primary);
  cursor: pointer;
  font-size: var(--jiyu-font-label);
  font-weight: var(--jiyu-font-weight-title);
  list-style: none;
}
.advanced-filters summary::-webkit-details-marker {
  display: none;
}
.advanced-filters summary::after {
  width: 7px;
  height: 7px;
  margin-left: auto;
  border-right: 1.5px solid currentcolor;
  border-bottom: 1.5px solid currentcolor;
  content: "";
  transform: rotate(45deg) translateY(-2px);
  transition: transform var(--jiyu-motion-duration-fast) ease;
}
.advanced-filters[open] summary::after {
  transform: rotate(225deg) translate(-1px, -1px);
}
.advanced-summary-note {
  color: var(--jiyu-color-muted);
  font-weight: var(--jiyu-font-weight-regular);
}
.advanced-filters .filter-row {
  padding-top: 12px;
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
.catalog-primary,
.catalog-secondary {
  display: flex;
  min-width: 0;
  align-items: center;
  flex-wrap: wrap;
  gap: 0.5rem;
}
.catalog-filters {
  display: grid;
  grid-template-columns: minmax(0, 1fr);
  align-items: end;
  gap: var(--jiyu-space-lg);
}
@media (min-width: 1024px) {
  .catalog-filters {
    grid-template-columns: minmax(0, 1fr) 220px;
    column-gap: var(--jiyu-space-xl);
  }
  .catalog-filters > .sort-field {
    grid-row: 1;
    grid-column: 2;
  }
  .catalog-filters > .catalog-subfilter {
    grid-row: 2;
    grid-column: 1 / -1;
  }
}
.category-tab,
.subcategory-tab {
  min-height: 2.75rem;
  padding: 0.5rem 0.75rem;
  border: 1px solid transparent;
  color: var(--jiyu-color-muted);
  background: transparent;
  cursor: pointer;
  font: inherit;
  white-space: nowrap;
  transition:
    color var(--jiyu-motion-duration-fast) var(--jiyu-motion-ease-out),
    border-color var(--jiyu-motion-duration-fast) var(--jiyu-motion-ease-out),
    background var(--jiyu-motion-duration-fast) var(--jiyu-motion-ease-out);
}
.category-tab {
  border-bottom-width: 2px;
  font-size: var(--jiyu-font-title);
}
.category-tab:hover,
.subcategory-tab:hover {
  color: var(--jiyu-color-primary-deep);
  background: var(--jiyu-color-surface-soft);
}
.category-tab.active {
  border-bottom-color: var(--jiyu-color-primary);
  color: var(--jiyu-color-primary-deep);
  font-weight: var(--jiyu-font-weight-headline);
}
.category-tab--all {
  padding-inline: 1.25rem;
  border: 1px solid var(--jiyu-color-border-strong);
  border-radius: var(--jiyu-radius-pill);
}
.category-tab--all.active {
  border-color: var(--jiyu-color-primary);
  background: var(--jiyu-color-surface-soft);
}
.catalog-subfilter {
  display: flex;
  min-width: 0;
  align-items: flex-start;
  flex-direction: column;
  gap: 0.5rem;
  padding: 0.75rem 1rem;
  border-radius: var(--jiyu-radius-control);
  background: var(--jiyu-color-surface-soft);
}
.catalog-breadcrumb {
  display: flex;
  flex-shrink: 0;
  align-items: center;
  gap: 0.375rem;
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
}
.catalog-breadcrumb button {
  min-height: 2.75rem;
  padding: 0;
  border: 0;
  color: inherit;
  background: transparent;
  cursor: pointer;
  font: inherit;
}
.catalog-breadcrumb button:hover {
  color: var(--jiyu-color-primary-deep);
  text-decoration: underline;
}
.subcategory-tab {
  border-radius: var(--jiyu-radius-control);
  font-size: var(--jiyu-font-label);
}
.subcategory-tab:hover {
  border-color: var(--jiyu-color-border-strong);
}
.subcategory-tab.active {
  border-color: var(--jiyu-color-primary);
  color: var(--jiyu-color-primary-deep);
  background: var(--jiyu-color-surface);
  font-weight: var(--jiyu-font-weight-title);
}
.subcategory-tab--all {
  padding-inline: 1rem;
  border-color: var(--jiyu-color-border-strong);
  color: var(--jiyu-color-primary-deep);
  background: var(--jiyu-color-surface);
}
@media (min-width: 768px) {
  .catalog-subfilter {
    align-items: center;
    flex-direction: row;
    flex-wrap: wrap;
    gap: 1rem;
  }
}
.chip-group {
  display: flex;
  flex-wrap: wrap;
  gap: var(--jiyu-space-xs);
}
.chip {
  min-height: 44px;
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
  padding-top: 12px;
  border-top: 1px solid var(--jiyu-color-border);
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
}
.results-header {
  display: flex;
  align-items: end;
  justify-content: space-between;
  gap: var(--jiyu-space-lg);
  margin: 40px 0 18px;
}
.results-kicker {
  margin-bottom: 6px;
}
.results-header h2 {
  margin: 0;
  color: var(--jiyu-color-primary-deep);
  font-size: 1.5rem;
  line-height: 1.3;
}
.results-count {
  color: var(--jiyu-color-primary-deep);
  font-size: 1.5rem;
  font-variant-numeric: tabular-nums;
  font-weight: var(--jiyu-font-weight-headline);
}
.results-count small {
  color: var(--jiyu-color-muted);
  font-size: 0.7rem;
  font-weight: var(--jiyu-font-weight-title);
  letter-spacing: var(--jiyu-letter-label);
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
.empty-actions {
  display: flex;
  justify-content: center;
  flex-wrap: wrap;
  gap: var(--jiyu-space-sm);
}
.empty-actions :deep(.el-button + .el-button) {
  margin-left: 0;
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
  .filters-topline {
    grid-template-columns: 1fr;
    gap: 12px;
  }
  .sort-field {
    flex-basis: auto;
  }
}
@media (max-width: 700px) {
  .mall-shell {
    width: min(calc(100% - 2 * var(--jiyu-space-md)), var(--jiyu-layout-page-max));
    padding-top: 32px;
  }
  .mall-heading {
    grid-template-columns: 1fr;
    min-height: 0;
    gap: var(--jiyu-space-lg);
    padding-top: 12px;
  }
  .heading-orbit {
    top: -8px;
    right: -80px;
    width: 220px;
    height: 220px;
  }
  .heading-summary {
    justify-items: start;
    border-top: 1px solid var(--jiyu-color-border-strong);
    border-left: 0;
    padding: var(--jiyu-space-md) 0 0;
  }
  .heading-summary .summary-label {
    justify-content: flex-start;
    gap: 14px;
  }
  h1 {
    font-size: 36px;
  }
  .filters {
    gap: 14px;
    padding: 18px;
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
  .results-header {
    align-items: start;
    margin-top: 32px;
  }
  .results-count {
    font-size: 1.25rem;
  }
}
@media (prefers-reduced-motion: reduce) {
  .chip,
  .category-tab,
  .subcategory-tab {
    transition: none;
  }
}
</style>
