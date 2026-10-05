<script setup lang="ts">
import { computed, onMounted, reactive, ref } from "vue";
import { useRouter } from "vue-router";
import {
  ApiError,
  adminGetProduct,
  adminListProducts,
  adminSetProductRecommendation,
  adminUpdateProduct,
  getCategories,
} from "@jiyu/api-client";
import {
  formatPriceCents,
  safeMediaUrl,
  type AdminProductListView,
  type CategoryView,
  type PageResult,
  type ProductStatus,
} from "@jiyu/shared";
import { ElMessage } from "element-plus";
import AdminShell from "../../components/AdminShell.vue";

const router = useRouter();
const products = ref<PageResult<AdminProductListView>>({ items: [], page: 1, size: 12, total: 0 });
const categories = ref<CategoryView[]>([]);
const initialLoading = ref(true);
const refreshing = ref(false);
const error = ref("");
const actionKey = ref("");
let requestSeq = 0;
const filters = reactive<{
  page: number;
  categoryId: number | "";
  status: ProductStatus | "";
  recommended: "" | "true" | "false";
}>({ page: 1, categoryId: "", status: "", recommended: "" });

const statusOptions: Array<{ value: ProductStatus | ""; label: string }> = [
  { value: "", label: "全部状态" },
  { value: "ON_SALE", label: "上架中" },
  { value: "OFF_SHELF", label: "已下架" },
];

const recommendationOptions = [
  { value: "", label: "全部推荐状态" },
  { value: "true", label: "已推荐" },
  { value: "false", label: "未推荐" },
] as const;

const totalLabel = computed(() => `${products.value.total} 件商品`);

function formatDate(value: string) {
  return new Date(value).toLocaleString("zh-CN", { dateStyle: "medium", timeStyle: "short" });
}

function statusText(status: ProductStatus) {
  return status === "ON_SALE" ? "上架中" : "已下架";
}

function priceText(product: AdminProductListView) {
  const min = formatPriceCents(product.priceMinCents);
  const max = formatPriceCents(product.priceMaxCents);
  return min === max ? min : `${min} – ${max}`;
}

function coverSrc(product: AdminProductListView) {
  return safeMediaUrl(product.coverUrl);
}

async function load(page = 1) {
  const sequence = ++requestSeq;
  filters.page = page;
  const first = initialLoading.value;
  if (first) initialLoading.value = true;
  else refreshing.value = true;
  error.value = "";
  try {
    const response = await adminListProducts({
      page,
      size: products.value.size,
      categoryId: filters.categoryId || undefined,
      status: filters.status || undefined,
      recommended: filters.recommended === "" ? undefined : filters.recommended === "true",
    });
    if (sequence === requestSeq) products.value = response.data;
  } catch (cause) {
    if (sequence === requestSeq) {
      error.value = cause instanceof ApiError ? cause.message : "商品加载失败，请重试";
    }
  } finally {
    if (sequence === requestSeq) {
      initialLoading.value = false;
      refreshing.value = false;
    }
  }
}

async function toggleRecommendation(row: AdminProductListView, value: boolean) {
  if (actionKey.value) return;
  const key = `recommend-${row.id}`;
  actionKey.value = key;
  try {
    const response = await adminSetProductRecommendation(row.id, value, row.version);
    Object.assign(row, response.data);
    ElMessage.success(value ? "已加入推荐" : "已取消推荐");
  } catch (cause) {
    ElMessage.error(cause instanceof ApiError ? cause.message : "推荐状态更新失败，请重试");
  } finally {
    actionKey.value = "";
  }
}

async function toggleStatus(row: AdminProductListView) {
  if (actionKey.value) return;
  const key = `status-${row.id}`;
  actionKey.value = key;
  try {
    const detail = (await adminGetProduct(row.id)).data;
    const response = await adminUpdateProduct(row.id, {
      title: detail.title,
      subtitle: detail.subtitle ?? undefined,
      brand: detail.brand ?? undefined,
      categoryId: detail.categoryId,
      coverUrl: detail.coverUrl,
      images: detail.images,
      videoUrl: detail.videoUrl ?? undefined,
      description: detail.description ?? undefined,
      params: detail.params,
      scenario: detail.scenario ?? undefined,
      status: detail.status === "ON_SALE" ? "OFF_SHELF" : "ON_SALE",
      version: detail.version,
    });
    Object.assign(row, response.data);
    ElMessage.success(response.data.status === "ON_SALE" ? "商品已上架" : "商品已下架");
  } catch (cause) {
    ElMessage.error(cause instanceof ApiError ? cause.message : "商品状态更新失败，请重试");
  } finally {
    actionKey.value = "";
  }
}

function openEdit(id: number) {
  void router.push(`/products/${id}`);
}

onMounted(async () => {
  try {
    categories.value = (await getCategories()).data;
  } catch {
    categories.value = [];
  }
  await load();
});
</script>

<template>
  <AdminShell title="商品管理" eyebrow="PRODUCT CATALOG">
    <div class="page-heading">
      <div>
        <p class="eyebrow">商品与库存</p>
        <h1>商品管理</h1>
        <p>维护 SPU 文案、推荐标记与 SKU；价格和库存修改均受版本保护。</p>
      </div>
      <div class="heading-meta">
        <strong>{{ products.total }}</strong
        ><span>件商品</span>
      </div>
    </div>

    <section class="toolbar" aria-label="商品筛选">
      <el-select
        v-model="filters.categoryId"
        aria-label="商品分类"
        placeholder="全部分类"
        @change="load(1)"
      >
        <el-option label="全部分类" value="" />
        <el-option
          v-for="category in categories"
          :key="category.id"
          :label="category.name"
          :value="category.id"
        />
      </el-select>
      <el-select
        v-model="filters.status"
        aria-label="商品状态"
        placeholder="全部状态"
        @change="load(1)"
      >
        <el-option
          v-for="option in statusOptions"
          :key="option.value"
          :label="option.label"
          :value="option.value"
        />
      </el-select>
      <el-select
        v-model="filters.recommended"
        aria-label="推荐状态"
        placeholder="全部推荐状态"
        @change="load(1)"
      >
        <el-option
          v-for="option in recommendationOptions"
          :key="option.value"
          :label="option.label"
          :value="option.value"
        />
      </el-select>
      <el-button :loading="refreshing" @click="load(products.page)">刷新</el-button>
      <span class="toolbar-note">筛选与分页由服务端执行</span>
    </section>

    <el-alert v-if="error" :title="error" type="error" show-icon :closable="false" />
    <section v-if="initialLoading" class="state-panel" aria-live="polite">正在加载商品…</section>
    <section v-else-if="error" class="state-panel">
      <el-button @click="load(products.page)">重新加载</el-button>
    </section>
    <section v-else-if="products.items.length === 0" class="state-panel">
      <h2>暂无符合条件的商品</h2>
      <p>调整分类、上下架或推荐筛选后重新查看。</p>
    </section>
    <section v-else class="table-panel" :class="{ 'is-refreshing': refreshing }">
      <el-table :data="products.items" row-key="id">
        <el-table-column label="商品" min-width="310">
          <template #default="{ row }">
            <div class="product-cell">
              <span class="product-cover-fallback" aria-hidden="true">商品</span>
              <img
                v-if="coverSrc(row)"
                :src="coverSrc(row) || undefined"
                :alt="row.title"
                loading="lazy"
                @error="($event.target as HTMLImageElement).style.display = 'none'"
              />
              <div>
                <strong>{{ row.title }}</strong
                ><span>{{ row.brand || "未填写品牌" }} · {{ row.categoryName || "未分类" }}</span>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="价格" width="150"
          ><template #default="{ row }">{{ priceText(row) }}</template></el-table-column
        >
        <el-table-column label="库存" width="100" prop="totalStock" />
        <el-table-column label="状态" width="100"
          ><template #default="{ row }"
            ><span :class="['status-badge', row.status.toLowerCase()]">{{
              statusText(row.status)
            }}</span></template
          ></el-table-column
        >
        <el-table-column label="推荐" width="100">
          <template #default="{ row }"
            ><el-switch
              :model-value="row.recommended"
              :loading="actionKey === `recommend-${row.id}`"
              aria-label="推荐状态"
              @click.stop
              @change="toggleRecommendation(row, Boolean($event))"
          /></template>
        </el-table-column>
        <el-table-column label="创建时间" width="170"
          ><template #default="{ row }">{{ formatDate(row.createdAt) }}</template></el-table-column
        >
        <el-table-column label="操作" width="150" align="right"
          ><template #default="{ row }"
            ><el-button
              link
              type="primary"
              :loading="actionKey === `status-${row.id}`"
              @click.stop="toggleStatus(row)"
              >{{ row.status === "ON_SALE" ? "下架" : "上架" }}</el-button
            ><el-button link type="primary" @click="openEdit(row.id)">编辑</el-button></template
          ></el-table-column
        >
      </el-table>
      <div class="pagination-row">
        <span>{{ totalLabel }}</span
        ><el-pagination
          v-model:current-page="products.page"
          background
          layout="prev, pager, next"
          :total="products.total"
          :page-size="products.size"
          @current-change="load"
        />
      </div>
    </section>
  </AdminShell>
</template>

<style scoped>
.page-heading {
  display: flex;
  align-items: end;
  justify-content: space-between;
  gap: var(--jiyu-space-lg);
  margin-bottom: var(--jiyu-space-xl);
}
.eyebrow {
  margin: 0;
  color: var(--jiyu-color-primary);
  font-size: var(--jiyu-font-label);
  font-weight: var(--jiyu-font-weight-title);
  letter-spacing: var(--jiyu-letter-label);
}
h1 {
  margin: var(--jiyu-space-sm) 0;
  color: var(--jiyu-color-primary-deep);
  font-size: var(--jiyu-font-headline);
  line-height: var(--jiyu-line-headline);
}
.page-heading p:last-child {
  margin: 0;
  color: var(--jiyu-color-muted);
}
.heading-meta {
  display: flex;
  align-items: baseline;
  gap: var(--jiyu-space-xs);
  color: var(--jiyu-color-muted);
}
.heading-meta strong {
  color: var(--jiyu-color-primary-deep);
  font-size: var(--jiyu-font-headline);
}
.toolbar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: var(--jiyu-space-sm);
  margin-bottom: var(--jiyu-space-md);
}
.toolbar .el-select {
  width: 180px;
}
.toolbar-note {
  margin-left: auto;
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
}
.table-panel,
.state-panel {
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-md);
  background: var(--jiyu-color-surface);
}
.table-panel {
  position: relative;
  overflow: hidden;
}
.table-panel.is-refreshing::after {
  position: absolute;
  inset: 0;
  z-index: 1;
  pointer-events: none;
  background: color-mix(in srgb, var(--jiyu-color-surface) 60%, transparent);
  content: "";
}
.state-panel {
  display: grid;
  min-height: 280px;
  place-items: center;
  padding: var(--jiyu-space-xl);
  text-align: center;
}
.state-panel h2 {
  margin: 0 0 var(--jiyu-space-sm);
  color: var(--jiyu-color-primary-deep);
  font-size: var(--jiyu-font-title);
}
.state-panel p {
  margin: 0;
  color: var(--jiyu-color-muted);
}
.product-cell {
  display: flex;
  align-items: center;
  gap: var(--jiyu-space-sm);
  min-width: 0;
}
.product-cell {
  position: relative;
}
.product-cell img {
  position: absolute;
  z-index: 1;
  top: 0;
  left: 0;
  width: 52px;
  height: 40px;
  flex: 0 0 auto;
  border-radius: var(--jiyu-radius-xs);
  object-fit: cover;
  background: var(--jiyu-color-surface-soft);
}
.product-cover-fallback {
  display: grid;
  width: 52px;
  height: 40px;
  flex: 0 0 auto;
  place-items: center;
  border-radius: var(--jiyu-radius-xs);
  color: var(--jiyu-color-primary);
  background: var(--jiyu-color-surface-soft);
  font-size: 9px;
}
.product-cell div {
  display: grid;
  gap: var(--jiyu-space-xs);
  min-width: 0;
}
.product-cell strong,
.product-cell span {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.product-cell strong {
  color: var(--jiyu-color-primary-deep);
}
.product-cell span {
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
}
.status-badge {
  font-weight: var(--jiyu-font-weight-title);
}
.status-badge.on_sale {
  color: var(--jiyu-color-success);
}
.status-badge.off_shelf {
  color: var(--jiyu-color-muted);
}
.pagination-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--jiyu-space-md);
  padding: var(--jiyu-space-md) var(--jiyu-space-lg);
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
}
:deep(.el-table th.el-table__cell) {
  color: var(--jiyu-color-muted);
  font-weight: var(--jiyu-font-weight-title);
  background: var(--jiyu-color-surface-soft);
}
:deep(.el-table td.el-table__cell),
:deep(.el-table th.el-table__cell) {
  border-bottom-color: var(--jiyu-color-border);
}
:deep(.el-alert) {
  margin-bottom: var(--jiyu-space-md);
}
@media (max-width: 760px) {
  .page-heading {
    align-items: start;
    flex-direction: column;
  }
  .toolbar .el-select {
    width: calc(50% - var(--jiyu-space-xs));
  }
  .toolbar-note {
    width: 100%;
    margin-left: 0;
  }
  .table-panel {
    overflow-x: auto;
  }
  .pagination-row {
    align-items: start;
    flex-direction: column;
  }
}
</style>
