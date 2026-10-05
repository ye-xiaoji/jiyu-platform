<script setup lang="ts">
import { onMounted, reactive, ref } from "vue";
import { ElMessage, ElMessageBox } from "element-plus";
import {
  ApiError,
  adminCleanupMedia,
  adminDeleteMedia,
  adminListMedia,
  adminPreviewMediaCleanup,
} from "@jiyu/api-client";
import { safeMediaUrl, type AdminMediaView as MediaView, type MediaType, type PageResult } from "@jiyu/shared";
import AdminShell from "../../components/AdminShell.vue";

const media = ref<PageResult<MediaView>>({ items: [], page: 1, size: 12, total: 0 });
const loading = ref(false);
const refreshing = ref(false);
const error = ref("");
const cleanupLoading = ref(false);
const deletingId = ref<number | null>(null);
const filters = reactive<{
  type: MediaType | "";
  orphan: "" | "true" | "false";
  sort: "created_asc" | "created_desc";
}>({ type: "", orphan: "", sort: "created_desc" });

function formatSize(size: number) {
  return size < 1024 * 1024 ? `${Math.round(size / 1024)} KB` : `${(size / 1024 / 1024).toFixed(1)} MB`;
}

function formatDate(value?: string) {
  return value ? new Date(value).toLocaleString("zh-CN", { dateStyle: "medium", timeStyle: "short" }) : "—";
}

function previewSrc(row: MediaView) {
  return row.media.mediaType === "IMAGE" ? safeMediaUrl(row.media.url) : null;
}

async function load(page = 1) {
  if (media.value.items.length) refreshing.value = true;
  else loading.value = true;
  error.value = "";
  try {
    media.value = (
      await adminListMedia({
        page,
        size: media.value.size,
        type: filters.type || undefined,
        orphan: filters.orphan === "" ? undefined : filters.orphan === "true",
        sort: filters.sort,
      })
    ).data;
  } catch (cause) {
    error.value = cause instanceof ApiError ? cause.message : "媒体列表加载失败，请重试";
  } finally {
    loading.value = false;
    refreshing.value = false;
  }
}

async function remove(row: MediaView) {
  if (deletingId.value !== null) return;
  try {
    await ElMessageBox.confirm("未被引用的媒体才可删除，确认删除吗？", "删除媒体", {
      type: "warning",
      confirmButtonText: "确认删除",
      cancelButtonText: "取消",
    });
  } catch (cause) {
    if (cause === "cancel" || cause === "close") return;
    ElMessage.error(cause instanceof ApiError ? cause.message : "删除失败，请重试");
    return;
  }

  deletingId.value = row.media.id;
  try {
    await adminDeleteMedia(row.media.id);
    ElMessage.success("媒体已删除");
    await load(media.value.page);
  } catch (cause) {
    ElMessage.error(cause instanceof ApiError ? cause.message : "删除失败，请重试");
  } finally {
    deletingId.value = null;
  }
}

async function cleanup() {
  if (cleanupLoading.value) return;
  cleanupLoading.value = true;
  try {
    const preview = (await adminPreviewMediaCleanup()).data.count;
    await ElMessageBox.confirm(
      `当前有 ${preview} 个媒体文件符合孤立清理条件，确认执行吗？`,
      "清理孤立文件",
      { type: "warning", confirmButtonText: "确认清理", cancelButtonText: "取消" },
    );
    const result = (await adminCleanupMedia()).data.count;
    ElMessage.success(`已清理 ${result} 个媒体文件`);
    await load(media.value.page);
  } catch (cause) {
    if (cause !== "cancel" && cause !== "close") {
      ElMessage.error(cause instanceof ApiError ? cause.message : "清理失败，请重试");
    }
  } finally {
    cleanupLoading.value = false;
  }
}

onMounted(() => load());
</script>

<template>
  <AdminShell title="文件管理" eyebrow="MEDIA LIBRARY">
    <div class="page-heading">
      <div>
        <p class="eyebrow">媒体资产</p>
        <h1>文件管理</h1>
        <p>查看公开媒体、关联状态与孤立文件；被内容引用的文件不能删除。</p>
      </div>
      <div class="heading-actions">
        <span>先预览数量，再确认清理</span>
        <el-button type="warning" :loading="cleanupLoading" @click="cleanup">清理孤立文件</el-button>
      </div>
    </div>

    <section class="toolbar" aria-label="媒体筛选">
      <el-select
        v-model="filters.type"
        aria-label="媒体类型"
        placeholder="全部类型"
        @change="load(1)"
      >
        <el-option label="全部类型" value="" />
        <el-option label="图片" value="IMAGE" />
        <el-option label="视频" value="VIDEO" />
      </el-select>
      <el-select
        v-model="filters.orphan"
        aria-label="关联状态"
        placeholder="全部关联状态"
        @change="load(1)"
      >
        <el-option label="全部关联状态" value="" />
        <el-option label="已关联" value="false" />
        <el-option label="孤立" value="true" />
      </el-select>
      <el-select
        v-model="filters.sort"
        aria-label="时间排序"
        placeholder="排序方式"
        @change="load(1)"
      >
        <el-option label="最新上传" value="created_desc" />
        <el-option label="最早上传" value="created_asc" />
      </el-select>
      <el-button :loading="refreshing" @click="load(media.page)">刷新</el-button>
      <p class="filter-note">仅保留类型、关联状态和排序筛选；文件名搜索不在正式接口范围内。</p>
    </section>

    <section v-if="loading" class="state-panel" aria-live="polite">正在加载媒体…</section>
    <section v-else-if="error" class="state-panel">
      <p>{{ error }}</p>
      <el-button type="primary" @click="load(media.page)">重新加载</el-button>
    </section>
    <section v-else-if="!media.items.length" class="state-panel">
      <el-empty description="暂无媒体文件" />
    </section>
    <section v-else class="table-panel" :class="{ 'is-refreshing': refreshing }">
      <el-table :data="media.items" row-key="media.id">
        <el-table-column label="预览" width="110">
          <template #default="{ row }">
            <div v-if="row.media.mediaType === 'IMAGE'" class="thumb-frame">
              <span class="thumb-fallback" aria-hidden="true">IMAGE</span>
              <img
                v-if="previewSrc(row)"
                :src="previewSrc(row) || undefined"
                :alt="row.media.originalName || `媒体 #${row.media.id}`"
                loading="lazy"
                @error="($event.target as HTMLImageElement).style.display = 'none'"
              />
            </div>
            <span v-else class="video-frame">VIDEO</span>
          </template>
        </el-table-column>
        <el-table-column label="文件" min-width="210">
          <template #default="{ row }">
            <div class="file-cell">
              <strong>{{ row.media.originalName || `媒体 #${row.media.id}` }}</strong>
              <small>{{ row.media.mimeType }} · {{ formatSize(row.media.sizeBytes) }}</small>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="关联内容" min-width="260">
          <template #default="{ row }">
            <span :class="{ orphan: row.orphan }">
              {{ row.association }}<template v-if="row.referenceCount">（{{ row.referenceCount }} 条）</template>
            </span>
            <div v-for="reference in row.references" :key="`${reference.type}-${reference.targetId}`" class="reference">
              <a :href="reference.url" target="_blank" rel="noreferrer">
                {{ reference.type === "POST" ? "动态" : reference.type === "ARTICLE" ? "文章" : "用户" }}
                #{{ reference.targetId }}{{ reference.title ? ` · ${reference.title}` : "" }}
              </a>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="上传者" width="140">
          <template #default="{ row }">{{ row.ownerUsername ?? "已注销" }}</template>
        </el-table-column>
        <el-table-column label="上传时间" min-width="175">
          <template #default="{ row }">{{ formatDate(row.media.createdAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="90" align="right">
          <template #default="{ row }">
            <el-button
              link
              type="danger"
              :disabled="!row.orphan"
              :loading="deletingId === row.media.id"
              @click="remove(row)"
            >
              删除
            </el-button>
          </template>
        </el-table-column>
      </el-table>
      <div class="pagination-row">
        <span>共 {{ media.total }} 个</span>
        <el-pagination
          v-model:current-page="media.page"
          :page-size="media.size"
          :total="media.total"
          background
          layout="prev, pager, next"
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
.heading-actions {
  display: flex;
  align-items: center;
  gap: var(--jiyu-space-sm);
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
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
.filter-note {
  width: 100%;
  margin: 0;
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
}
.table-panel,
.state-panel {
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-card);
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
  gap: var(--jiyu-space-md);
  padding: var(--jiyu-space-xl);
  text-align: center;
}
.state-panel p {
  margin: 0;
  color: var(--jiyu-color-muted);
}
.thumb-frame,
.video-frame {
  position: relative;
  display: grid;
  width: 72px;
  height: 54px;
  place-items: center;
  overflow: hidden;
  border-radius: var(--jiyu-radius-sm);
  color: var(--jiyu-color-primary);
  background: var(--jiyu-color-surface-soft);
  font-size: var(--jiyu-font-label);
}
.thumb-frame img {
  position: absolute;
  z-index: 1;
  inset: 0;
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.file-cell {
  display: grid;
  gap: var(--jiyu-space-xs);
}
.file-cell strong {
  color: var(--jiyu-color-primary-deep);
}
.file-cell small {
  color: var(--jiyu-color-muted);
}
.reference a {
  display: block;
  margin-top: var(--jiyu-space-xs);
  overflow: hidden;
  color: var(--jiyu-color-primary);
  text-overflow: ellipsis;
  white-space: nowrap;
}
.orphan {
  color: var(--jiyu-color-warning);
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
@media (max-width: 760px) {
  .page-heading {
    align-items: flex-start;
    flex-direction: column;
  }
  .heading-actions {
    align-items: flex-start;
    flex-direction: column;
  }
  .toolbar .el-select {
    width: calc(50% - var(--jiyu-space-xs));
  }
  .table-panel {
    overflow-x: auto;
  }
  .pagination-row {
    align-items: flex-start;
    flex-direction: column;
  }
}
</style>
