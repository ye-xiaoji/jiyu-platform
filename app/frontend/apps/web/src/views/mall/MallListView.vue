<script setup lang="ts">
import { computed, onMounted, reactive, ref, watch } from "vue";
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
import SiteHeader from "../../components/SiteHeader.vue";
import ProductCard from "../../components/ProductCard.vue";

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

onMounted(async () => {
  try {
    categories.value = (await getCategories()).data;
  } catch (cause) {
    ElMessage.error(cause instanceof ApiError ? cause.message : "分类加载失败，请重试");
  }
});

watch(
  () => route.query,
  () => {
    restoreFromUrl();
    void loadProducts();
  },
  { deep: true, immediate: true },
);

function handlePageChange(page: number) {
  filters.page = page;
  void syncUrl();
}
</script>

<template>
  <main class="mall-page">
    <SiteHeader bordered />
    <section class="mall-shell">
      <div class="mall-heading">
        <div>
          <p class="kicker">ROBOTICS MARKETPLACE</p>
          <h1>找到适合你的机器人。</h1>
          <p>浏览机器人本体、开发套件与智能配件，按你的项目需求筛选。</p>
        </div>
        <span class="result-count">{{ products.total }} 件商品</span>
      </div>
      <section class="filters" aria-label="商品筛选">
        <el-input
          v-model="filters.keyword"
          class="search-input"
          clearable
          placeholder="搜索机器人或技术内容"
          @input="handleKeywordInput"
        />
        <div class="filter-row">
          <div class="chip-group">
            <button class="chip" :class="{ active: !filters.categoryId }" @click="selectCategory()">
              全部分类
            </button>
            <button
              v-for="category in categories"
              :key="category.id"
              class="chip"
              :class="{ active: filters.categoryId === category.id }"
              @click="selectCategory(category.id)"
            >
              {{ category.name }}
            </button>
          </div>
          <el-select
            v-model="filters.sort"
            class="sort-select"
            aria-label="排序"
            @change="applyFilters"
          >
            <el-option label="推荐优先" value="recommended" /><el-option
              label="综合排序"
              value="default"
            /><el-option label="销量优先" value="sales" />
            <el-option label="价格从低到高" value="price_asc" /><el-option
              label="价格从高到低"
              value="price_desc"
            />
          </el-select>
        </div>
        <div class="filter-row secondary-filters">
          <div class="chip-group">
            <button
              v-for="option in stockOptions"
              :key="option.label"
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
          <div class="price-filter">
            <span>价格（元）</span>
            <el-input-number
              v-model="filters.minPrice"
              :min="0"
              :precision="2"
              controls-position="right"
              placeholder="最低"
              @change="applyFilters"
            />
            <span>—</span>
            <el-input-number
              v-model="filters.maxPrice"
              :min="0"
              :precision="2"
              controls-position="right"
              placeholder="最高"
              @change="applyFilters"
            />
          </div>
        </div>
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
          <h2>商品暂时无法加载</h2>
          <p>请检查服务状态后重试。</p>
          <el-button type="primary" @click="loadProducts">重新加载</el-button>
        </div>
        <div v-else-if="products.items.length === 0" class="empty-state">
          <h2>没有找到匹配商品</h2>
          <p>试试清空筛选条件，或换一个关键词。</p>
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
  background: var(--jiyu-color-bg);
  color: var(--jiyu-color-ink);
}
.mall-shell {
  width: min(calc(100% - 2 * var(--jiyu-space-lg)), 1200px);
  margin: 0 auto;
  padding: var(--jiyu-space-section) 0;
}
.mall-heading {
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
  font-size: 36px;
  line-height: var(--jiyu-line-headline);
  letter-spacing: var(--jiyu-letter-headline);
}
.mall-heading p:not(.kicker) {
  margin: 0;
  color: var(--jiyu-color-muted);
}
.result-count {
  color: var(--jiyu-color-muted);
}
.filters {
  display: grid;
  gap: var(--jiyu-space-md);
  margin-bottom: var(--jiyu-space-xl);
  padding: var(--jiyu-space-lg);
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-md);
  background: var(--jiyu-color-surface);
}
.search-input {
  max-width: 480px;
}
.filter-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--jiyu-space-md);
}
.chip-group {
  display: flex;
  flex-wrap: wrap;
  gap: var(--jiyu-space-xs);
}
.chip {
  padding: var(--jiyu-space-xs) var(--jiyu-space-sm);
  border: 1px solid transparent;
  border-radius: var(--jiyu-radius-pill);
  color: var(--jiyu-color-muted);
  background: transparent;
  cursor: pointer;
  font: inherit;
}
.chip:hover,
.chip.active {
  border-color: var(--jiyu-color-primary);
  color: var(--jiyu-color-primary-deep);
  background: var(--jiyu-color-surface-soft);
}
.sort-select {
  width: 160px;
}
.price-filter {
  display: flex;
  align-items: center;
  gap: var(--jiyu-space-sm);
  color: var(--jiyu-color-muted);
  white-space: nowrap;
}
.price-filter :deep(.el-input-number) {
  width: 130px;
}
.product-results {
  position: relative;
  min-height: 560px;
}
.product-results.is-refreshing::after {
  position: absolute;
  inset: 0;
  z-index: 1;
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
  grid-template-columns: repeat(auto-fill, minmax(220px, 1fr));
  gap: var(--jiyu-space-lg);
}
.skeleton-card {
  overflow: hidden;
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-md);
  background: var(--jiyu-color-surface);
}
.skeleton-image {
  aspect-ratio: 4 / 3;
  background: var(--jiyu-color-surface-soft);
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
.pagination {
  justify-content: center;
  margin-top: var(--jiyu-space-xl);
}
@media (max-width: 680px) {
  .mall-shell {
    padding-top: var(--jiyu-space-xl);
  }
  .mall-heading,
  .filter-row {
    align-items: stretch;
    flex-direction: column;
  }
  h1 {
    font-size: 30px;
  }
  .sort-select {
    width: 100%;
  }
  .price-filter {
    flex-wrap: wrap;
  }
}
</style>
