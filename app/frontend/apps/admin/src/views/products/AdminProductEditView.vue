<script setup lang="ts">
import { computed, onMounted, reactive, ref } from "vue";
import { useRoute, useRouter } from "vue-router";
import {
  ApiError,
  adminGetProduct,
  adminUpdateProduct,
  adminUpdateProductSku,
  getCategories,
  uploadMedia,
} from "@jiyu/api-client";
import {
  safeMediaUrl,
  safeServerMediaUrl,
  type AdminProductDetailView,
  type AdminProductSkuView,
  type CategoryView,
  type ProductStatus,
  type SkuStatus,
} from "@jiyu/shared";
import { ElMessage } from "element-plus";
import AdminShell from "../../components/AdminShell.vue";

const route = useRoute();
const router = useRouter();
const product = ref<AdminProductDetailView>();
const categories = ref<CategoryView[]>([]);
const loading = ref(true);
const error = ref("");
const saving = ref(false);
const savingSkuId = ref<number>();
const uploadingCover = ref(false);
const uploadingImages = ref(false);
const uploadingVideo = ref(false);
const coverFileInput = ref<HTMLInputElement>();
const imagesFileInput = ref<HTMLInputElement>();
const videoFileInput = ref<HTMLInputElement>();
const form = reactive({
  title: "",
  subtitle: "",
  brand: "",
  categoryId: 0,
  coverUrl: "",
  imagesText: "",
  videoUrl: "",
  description: "",
  paramsText: "{}",
  scenario: "",
  status: "ON_SALE" as ProductStatus,
  version: 0,
});
const skuForms = ref<
  Record<
    number,
    {
      specLabel: string;
      specText: string;
      priceCents: number;
      stock: number;
      status: SkuStatus;
      version: number;
    }
  >
>({});

const productId = computed(() => Number(route.params.id));
const coverPreview = computed(() => safeMediaUrl(form.coverUrl));
const imagePreviews = computed(() =>
  form.imagesText
    .split(/\r?\n/)
    .map((url) => safeMediaUrl(url.trim()))
    .filter((url): url is string => Boolean(url))
    .slice(0, 6),
);
const statusOptions: Array<{ value: ProductStatus; label: string }> = [
  { value: "ON_SALE", label: "上架中" },
  { value: "OFF_SHELF", label: "已下架" },
];
const skuStatusOptions: Array<{ value: SkuStatus; label: string }> = [
  { value: "ENABLED", label: "启用" },
  { value: "DISABLED", label: "停用" },
];

function fillForm(value: AdminProductDetailView) {
  form.title = value.title;
  form.subtitle = value.subtitle || "";
  form.brand = value.brand || "";
  form.categoryId = value.categoryId;
  form.coverUrl = value.coverUrl;
  form.imagesText = value.images.join("\n");
  form.videoUrl = value.videoUrl || "";
  form.description = value.description || "";
  form.paramsText = JSON.stringify(value.params, null, 2);
  form.scenario = value.scenario || "";
  form.status = value.status;
  form.version = value.version;
  skuForms.value = Object.fromEntries(value.skus.map((sku) => [sku.id, skuForm(sku)]));
}

function skuForm(sku: AdminProductSkuView) {
  return {
    specLabel: sku.specLabel,
    specText: JSON.stringify(sku.spec, null, 2),
    priceCents: sku.priceCents,
    stock: sku.stock,
    status: sku.status,
    version: sku.version,
  };
}

async function load() {
  loading.value = true;
  error.value = "";
  try {
    const [detail, categoryResult] = await Promise.all([
      adminGetProduct(productId.value),
      getCategories(),
    ]);
    product.value = detail.data;
    categories.value = categoryResult.data;
    fillForm(detail.data);
  } catch (cause) {
    error.value = cause instanceof ApiError ? cause.message : "商品详情加载失败，请重试";
  } finally {
    loading.value = false;
  }
}

async function uploadCover(event: Event) {
  const input = event.target as HTMLInputElement;
  const file = input.files?.[0];
  if (!file) return;
  uploadingCover.value = true;
  try {
    form.coverUrl = (await uploadMedia(file, "product")).data.url;
  } catch (cause) {
    ElMessage.error(cause instanceof ApiError ? cause.message : "封面上传失败，请重试");
  } finally {
    uploadingCover.value = false;
    input.value = "";
  }
}

async function uploadImages(event: Event) {
  const input = event.target as HTMLInputElement;
  const files = Array.from(input.files ?? []);
  if (!files.length) return;
  uploadingImages.value = true;
  let uploaded = 0;
  try {
    for (const file of files) {
      const url = (await uploadMedia(file, "product")).data.url;
      const existing = form.imagesText
        .split(/\r?\n/)
        .map((item) => item.trim())
        .filter(Boolean);
      form.imagesText = [...existing, url].join("\n");
      uploaded++;
    }
    if (uploaded) ElMessage.success(`已上传 ${uploaded} 张图片`);
  } catch (cause) {
    ElMessage.error(cause instanceof ApiError ? cause.message : "图片上传失败，请重试");
  } finally {
    uploadingImages.value = false;
    input.value = "";
  }
}

async function uploadVideo(event: Event) {
  const input = event.target as HTMLInputElement;
  const file = input.files?.[0];
  if (!file) return;
  uploadingVideo.value = true;
  try {
    form.videoUrl = (await uploadMedia(file, "product")).data.url;
  } catch (cause) {
    ElMessage.error(cause instanceof ApiError ? cause.message : "视频上传失败，请重试");
  } finally {
    uploadingVideo.value = false;
    input.value = "";
  }
}

function parseJson(text: string, label: string) {
  try {
    return JSON.parse(text) as Record<string, unknown>;
  } catch {
    ElMessage.error(`${label}必须是合法 JSON`);
    return undefined;
  }
}

async function saveProduct() {
  if (!product.value || saving.value) return;
  if (!form.title.trim()) {
    ElMessage.warning("请输入商品标题");
    return;
  }
  if (!form.categoryId) {
    ElMessage.warning("请选择商品分类");
    return;
  }
  const params = parseJson(form.paramsText, "技术参数");
  if (!params) return;
  const coverUrl = safeServerMediaUrl(form.coverUrl);
  if (!coverUrl) {
    ElMessage.error("封面必须使用站内媒体地址");
    return;
  }
  const imageUrls = form.imagesText
    .split(/\r?\n/)
    .map((url) => url.trim())
    .filter(Boolean)
    .map(safeServerMediaUrl);
  if (imageUrls.some((url) => !url)) {
    ElMessage.error("图集必须使用站内媒体地址");
    return;
  }
  const videoUrl = form.videoUrl.trim();
  const normalizedVideoUrl = videoUrl ? safeServerMediaUrl(videoUrl) : "";
  if (videoUrl && !normalizedVideoUrl) {
    ElMessage.error("视频必须使用站内媒体地址");
    return;
  }
  saving.value = true;
  try {
    const response = await adminUpdateProduct(product.value.id, {
      title: form.title,
      subtitle: form.subtitle,
      brand: form.brand,
      categoryId: form.categoryId,
      coverUrl,
      images: imageUrls.filter((url): url is string => Boolean(url)),
      videoUrl: normalizedVideoUrl || undefined,
      description: form.description,
      params,
      scenario: form.scenario,
      status: form.status,
      version: form.version,
    });
    product.value = response.data;
    fillForm(response.data);
    ElMessage.success("商品信息已保存");
  } catch (cause) {
    if (cause instanceof ApiError && cause.code === "VERSION_CONFLICT") {
      ElMessage.error("商品已被其他操作修改，页面已刷新，请重新编辑");
      await load();
      return;
    }
    ElMessage.error(cause instanceof ApiError ? cause.message : "商品保存失败，请重试");
  } finally {
    saving.value = false;
  }
}

async function saveSku(sku: AdminProductSkuView) {
  if (!product.value || savingSkuId.value) return;
  const value = skuForms.value[sku.id];
  const spec = parseJson(value.specText, "规格 JSON");
  if (!spec) return;
  if (value.stock < 0 || value.priceCents < 0) {
    ElMessage.error("价格和库存不能为负数");
    return;
  }
  savingSkuId.value = sku.id;
  try {
    const response = await adminUpdateProductSku(product.value.id, sku.id, {
      specLabel: value.specLabel,
      spec,
      priceCents: value.priceCents,
      stock: value.stock,
      status: value.status,
      version: value.version,
    });
    skuForms.value[sku.id] = skuForm(response.data);
    product.value.skus = product.value.skus.map((item) =>
      item.id === sku.id ? response.data : item,
    );
    ElMessage.success("SKU 已保存");
  } catch (cause) {
    if (cause instanceof ApiError && cause.code === "VERSION_CONFLICT") {
      ElMessage.error("SKU 已被其他操作修改，页面已刷新，请重新编辑");
      await load();
      return;
    }
    ElMessage.error(cause instanceof ApiError ? cause.message : "SKU 保存失败，请重试");
  } finally {
    savingSkuId.value = undefined;
  }
}

function goBack() {
  void router.push("/products");
}

onMounted(load);
</script>

<template>
  <AdminShell title="编辑商品" eyebrow="PRODUCT EDITOR">
    <div class="page-heading">
      <div>
        <button class="back-link" @click="goBack">← 返回商品列表</button>
        <h1>编辑商品</h1>
        <p v-if="product">
          SPU #{{ product.id }} · 版本 {{ product.version }} · 订单历史使用快照，不随当前商品改动。
        </p>
      </div>
    </div>
    <section v-if="loading" class="state-panel">正在加载商品…</section>
    <section v-else-if="error" class="state-panel">
      <p>{{ error }}</p>
      <el-button type="primary" @click="load">重新加载</el-button>
    </section>
    <template v-else-if="product">
      <section class="edit-panel">
        <div class="section-heading">
          <div>
            <p class="eyebrow">SPU INFORMATION</p>
            <h2>商品信息</h2>
          </div>
          <span class="version-note">版本 {{ form.version }}</span>
        </div>
        <el-form label-position="top" @submit.prevent="saveProduct">
          <div class="form-grid">
            <el-form-item label="商品标题" required
              ><el-input v-model="form.title" maxlength="64" show-word-limit
            /></el-form-item>
            <el-form-item label="副标题"
              ><el-input v-model="form.subtitle" maxlength="128" show-word-limit
            /></el-form-item>
            <el-form-item label="品牌"
              ><el-input v-model="form.brand" maxlength="32"
            /></el-form-item>
            <el-form-item label="分类" required
              ><el-select v-model="form.categoryId" class="full-width"
                ><el-option
                  v-for="category in categories"
                  :key="category.id"
                  :label="category.name"
                  :value="category.id" /></el-select
            ></el-form-item>
            <el-form-item label="封面 URL" required
              ><input
                ref="coverFileInput"
                hidden
                type="file"
                accept="image/*"
                @change="uploadCover"
              />
              <div class="media-input-row">
                <el-input v-model="form.coverUrl" placeholder="/api/media/{id} 或 /media/..." />
                <el-button
                  :loading="uploadingCover"
                  :disabled="saving"
                  @click="coverFileInput?.click()"
                  >上传封面</el-button
                >
              </div>
              <div class="cover-preview">
                <span class="cover-preview-fallback">封面不可用</span>
                <img
                  v-if="coverPreview"
                  :src="coverPreview"
                  :alt="form.title || '商品封面预览'"
                  loading="lazy"
                />
              </div>
            </el-form-item>
            <el-form-item label="视频 URL"
              ><input
                ref="videoFileInput"
                hidden
                type="file"
                accept="video/*"
                @change="uploadVideo"
              />
              <div class="media-input-row">
                <el-input v-model="form.videoUrl" placeholder="可选，/api/media/{id} 或 /media/..." />
                <el-button
                  :loading="uploadingVideo"
                  :disabled="saving"
                  @click="videoFileInput?.click()"
                  >上传视频</el-button
                >
              </div></el-form-item
            >
            <el-form-item label="销售状态" required
              ><el-select v-model="form.status" class="full-width"
                ><el-option
                  v-for="option in statusOptions"
                  :key="option.value"
                  :label="option.label"
                  :value="option.value" /></el-select
            ></el-form-item>
          </div>
          <el-form-item label="图集 URL"
            ><input
              ref="imagesFileInput"
              hidden
              type="file"
              accept="image/*"
              multiple
              @change="uploadImages"
            />
            <div class="gallery-toolbar">
              <el-button
                :loading="uploadingImages"
                :disabled="saving"
                @click="imagesFileInput?.click()"
                >上传图片</el-button
              >
              <span class="hint">支持多选，上传后自动追加到图集</span>
            </div>
            <el-input
              v-model="form.imagesText"
              type="textarea"
              :rows="4"
              placeholder="每行一个站内媒体地址：/api/media/{id} 或 /media/..."
            />
            <div v-if="imagePreviews.length" class="gallery-preview">
              <span v-for="(image, index) in imagePreviews" :key="`${image}-${index}`">
                <img :src="image" :alt="`图集预览 ${index + 1}`" loading="lazy" />
              </span>
            </div>
          </el-form-item>
          <el-form-item label="商品描述"
            ><el-input
              v-model="form.description"
              type="textarea"
              :rows="5"
              maxlength="20000"
              show-word-limit
          /></el-form-item>
          <div class="two-columns">
            <el-form-item label="技术参数 JSON"
              ><el-input v-model="form.paramsText" type="textarea" :rows="8" /></el-form-item
            ><el-form-item label="使用场景"
              ><el-input
                v-model="form.scenario"
                type="textarea"
                :rows="8"
                maxlength="20000"
                show-word-limit
            /></el-form-item>
          </div>
          <div class="form-actions">
            <el-button
              type="primary"
              :loading="saving"
              :disabled="uploadingCover || uploadingImages || uploadingVideo"
              @click="saveProduct"
              >保存商品</el-button
            ><el-button @click="goBack">返回列表</el-button>
          </div>
        </el-form>
      </section>

      <section class="edit-panel sku-panel">
        <div class="section-heading">
          <div>
            <p class="eyebrow">SKU INVENTORY</p>
            <h2>规格与库存</h2>
          </div>
          <span class="hint">价格单位：分 · 库存仅管理端可见</span>
        </div>
        <div v-if="product.skus.length === 0" class="empty-inline">暂无 SKU</div>
        <div v-for="sku in product.skus" :key="sku.id" class="sku-row">
          <div class="sku-title">
            <strong>#{{ sku.id }} {{ sku.specLabel }}</strong
            ><span>版本 {{ sku.version }}</span>
          </div>
          <div class="sku-fields">
            <el-input v-model="skuForms[sku.id].specLabel" placeholder="规格摘要" /><el-input
              v-model="skuForms[sku.id].specText"
              type="textarea"
              :rows="3"
              placeholder="规格 JSON"
            /><el-input-number
              v-model="skuForms[sku.id].priceCents"
              :min="0"
              controls-position="right"
            /><el-input-number
              v-model="skuForms[sku.id].stock"
              :min="0"
              controls-position="right"
            /><el-select v-model="skuForms[sku.id].status"
              ><el-option
                v-for="option in skuStatusOptions"
                :key="option.value"
                :label="option.label"
                :value="option.value" /></el-select
            ><el-button type="primary" :loading="savingSkuId === sku.id" @click="saveSku(sku)"
              >保存 SKU</el-button
            >
          </div>
        </div>
      </section>
    </template>
  </AdminShell>
</template>

<style scoped>
.page-heading {
  margin-bottom: var(--jiyu-space-xl);
}
.back-link {
  padding: 0;
  border: 0;
  color: var(--jiyu-color-primary);
  background: transparent;
  cursor: pointer;
  font: inherit;
}
h1 {
  margin: var(--jiyu-space-md) 0 var(--jiyu-space-sm);
  color: var(--jiyu-color-primary-deep);
  font-size: var(--jiyu-font-headline);
}
.page-heading p {
  margin: 0;
  color: var(--jiyu-color-muted);
}
.edit-panel,
.state-panel {
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-md);
  background: var(--jiyu-color-surface);
}
.edit-panel {
  padding: var(--jiyu-space-xl);
}
.sku-panel {
  margin-top: var(--jiyu-space-xl);
}
.state-panel {
  display: grid;
  min-height: 280px;
  place-items: center;
  gap: var(--jiyu-space-md);
  padding: var(--jiyu-space-xl);
  text-align: center;
}
.section-heading {
  display: flex;
  align-items: start;
  justify-content: space-between;
  gap: var(--jiyu-space-lg);
  margin-bottom: var(--jiyu-space-lg);
}
h2 {
  margin: var(--jiyu-space-xs) 0 0;
  color: var(--jiyu-color-primary-deep);
  font-size: var(--jiyu-font-title);
}
.version-note,
.hint {
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
}
.form-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 0 var(--jiyu-space-lg);
}
.media-input-row {
  display: flex;
  width: 100%;
  gap: var(--jiyu-space-sm);
}
.media-input-row :deep(.el-input) {
  flex: 1;
}
.gallery-toolbar {
  display: flex;
  width: 100%;
  align-items: center;
  gap: var(--jiyu-space-sm);
  margin-bottom: var(--jiyu-space-sm);
}
.cover-preview {
  position: relative;
  display: grid;
  width: min(100%, 320px);
  aspect-ratio: 4 / 3;
  margin-top: var(--jiyu-space-sm);
  place-items: center;
  overflow: hidden;
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-sm);
  color: var(--jiyu-color-muted);
  background: var(--jiyu-color-surface-soft);
}
.cover-preview img {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.cover-preview-fallback {
  padding: var(--jiyu-space-sm);
  text-align: center;
}
.gallery-preview {
  display: grid;
  width: 100%;
  grid-template-columns: repeat(6, minmax(0, 1fr));
  gap: var(--jiyu-space-sm);
  margin-top: var(--jiyu-space-sm);
}
.gallery-preview span {
  display: block;
  aspect-ratio: 1;
  overflow: hidden;
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-xs);
  background: var(--jiyu-color-surface-soft);
}
.gallery-preview img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.full-width {
  width: 100%;
}
.two-columns {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--jiyu-space-lg);
}
.form-actions {
  display: flex;
  gap: var(--jiyu-space-sm);
  margin-top: var(--jiyu-space-md);
}
.sku-row {
  padding-top: var(--jiyu-space-lg);
  border-top: 1px solid var(--jiyu-color-border);
}
.sku-row + .sku-row {
  margin-top: var(--jiyu-space-lg);
}
.sku-title {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: var(--jiyu-space-md);
  margin-bottom: var(--jiyu-space-sm);
  color: var(--jiyu-color-primary-deep);
}
.sku-title span {
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
}
.sku-fields {
  display: grid;
  grid-template-columns: 1.1fr 1.5fr 130px 120px 120px auto;
  align-items: start;
  gap: var(--jiyu-space-sm);
}
.empty-inline {
  padding: var(--jiyu-space-lg) 0;
  color: var(--jiyu-color-muted);
  text-align: center;
}
:deep(.el-form-item__label) {
  color: var(--jiyu-color-ink);
  font-weight: var(--jiyu-font-weight-title);
}
@media (max-width: 900px) {
  .sku-fields {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
@media (max-width: 680px) {
  .edit-panel {
    padding: var(--jiyu-space-lg);
  }
  .form-grid,
  .two-columns {
    grid-template-columns: 1fr;
  }
  .section-heading {
    align-items: start;
    flex-direction: column;
  }
  .sku-fields {
    grid-template-columns: 1fr;
  }
  .gallery-preview {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
}
</style>
