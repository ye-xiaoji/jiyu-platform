<script setup lang="ts">
import { onMounted, reactive, ref } from "vue";
import { ElMessage, ElMessageBox } from "element-plus";
import { ApiError, adminCleanupMedia, adminDeleteMedia, adminListMedia, adminPreviewMediaCleanup } from "@jiyu/api-client";
import type { AdminMediaView as MediaView, MediaType, PageResult } from "@jiyu/shared";
import AdminShell from "../../components/AdminShell.vue";

const media = ref<PageResult<MediaView>>({ items: [], page: 1, size: 12, total: 0 });
const loading = ref(false);
const refreshing = ref(false);
const error = ref("");
const cleanupLoading = ref(false);
const filters = reactive<{ type: MediaType | ""; orphan: "" | "true" | "false"; sort: "created_asc" | "created_desc" }>({ type: "", orphan: "", sort: "created_desc" });

function formatSize(size: number) {
  return size < 1024 * 1024 ? `${Math.round(size / 1024)} KB` : `${(size / 1024 / 1024).toFixed(1)} MB`;
}
function formatDate(value?: string) { return value ? new Date(value).toLocaleString("zh-CN") : "—"; }
async function load(page = 1) {
  if (media.value.items.length) refreshing.value = true; else loading.value = true;
  error.value = "";
  try {
    media.value = (await adminListMedia({ page, size: 12, type: filters.type || undefined, orphan: filters.orphan === "" ? undefined : filters.orphan === "true", sort: filters.sort })).data;
  } catch (cause) { error.value = cause instanceof ApiError ? cause.message : "媒体列表加载失败，请重试"; }
  finally { loading.value = false; refreshing.value = false; }
}
async function remove(row: MediaView) {
  try {
    await ElMessageBox.confirm("未被引用的媒体才可删除，确认删除吗？", "删除媒体", { type: "warning", confirmButtonText: "确认删除", cancelButtonText: "取消" });
    await adminDeleteMedia(row.media.id);
    ElMessage.success("媒体已删除");
    await load(media.value.page);
  } catch (cause) { if (cause !== "cancel" && cause !== "close") ElMessage.error(cause instanceof ApiError ? cause.message : "删除失败，请重试"); }
}
async function cleanup() {
  try {
    const preview = (await adminPreviewMediaCleanup()).data.count;
    await ElMessageBox.confirm(`当前有 ${preview} 个媒体文件符合孤立清理条件，确认执行吗？`, "清理孤立文件", { type: "warning", confirmButtonText: "确认清理", cancelButtonText: "取消" });
    cleanupLoading.value = true;
    const result = (await adminCleanupMedia()).data.count;
    ElMessage.success(`已清理 ${result} 个媒体文件`);
    await load(media.value.page);
  } catch (cause) { if (cause !== "cancel" && cause !== "close") ElMessage.error(cause instanceof ApiError ? cause.message : "清理失败，请重试"); }
  finally { cleanupLoading.value = false; }
}
onMounted(() => load());
</script>
<template>
  <AdminShell title="文件管理" eyebrow="MEDIA LIBRARY">
    <div class="heading"><div><p class="eyebrow">媒体资产</p><h1>文件管理</h1><p>查看公开媒体、关联状态与孤立文件；被内容引用的文件不能删除。</p></div><el-button type="warning" :loading="cleanupLoading" @click="cleanup">清理孤立文件</el-button></div>
    <div class="toolbar"><el-select v-model="filters.type" aria-label="媒体类型" @change="load(1)"><el-option label="全部类型" value="" /><el-option label="图片" value="IMAGE" /><el-option label="视频" value="VIDEO" /></el-select><el-select v-model="filters.orphan" aria-label="关联状态" @change="load(1)"><el-option label="全部关联状态" value="" /><el-option label="已关联" value="false" /><el-option label="孤立" value="true" /></el-select><el-select v-model="filters.sort" aria-label="时间排序" @change="load(1)"><el-option label="最新上传" value="created_desc" /><el-option label="最早上传" value="created_asc" /></el-select><el-button :loading="refreshing" @click="load(media.page)">刷新</el-button></div>
    <el-alert v-if="error" :title="error" type="error" :closable="false" show-icon />
    <section v-if="loading" class="state">正在加载媒体…</section>
    <section v-else-if="!media.items.length" class="state"><h2>暂无媒体文件</h2><p>用户上传图片、视频或头像后会显示在这里。</p></section>
    <section v-else class="table-panel"><el-table :data="media.items" row-key="media.id"><el-table-column label="预览" width="110"><template #default="{ row }"><img v-if="row.media.mediaType === 'IMAGE'" class="thumb" :src="row.media.url" loading="lazy" alt="媒体缩略图" /><span v-else class="video-icon">VIDEO</span></template></el-table-column><el-table-column label="文件" min-width="210"><template #default="{ row }"><strong>{{ row.media.originalName || `媒体 #${row.media.id}` }}</strong><small>{{ row.media.mimeType }} · {{ formatSize(row.media.sizeBytes) }}</small></template></el-table-column><el-table-column label="关联内容" min-width="230"><template #default="{ row }"><span :class="{ orphan: row.orphan }">{{ row.association }}<template v-if="row.referenceCount">（{{ row.referenceCount }} 条）</template></span><div v-for="reference in row.references" :key="`${reference.type}-${reference.targetId}`" class="reference"><a :href="reference.url" target="_blank" rel="noreferrer">{{ reference.type === 'POST' ? '动态' : reference.type === 'ARTICLE' ? '文章' : '用户' }} #{{ reference.targetId }}{{ reference.title ? ` · ${reference.title}` : '' }}</a></div></template></el-table-column><el-table-column label="上传者" width="140"><template #default="{ row }">{{ row.ownerUsername ?? "已注销" }}</template></el-table-column><el-table-column label="上传时间" min-width="170"><template #default="{ row }">{{ formatDate(row.media.createdAt) }}</template></el-table-column><el-table-column label="操作" width="90"><template #default="{ row }"><el-button link type="danger" :disabled="!row.orphan" @click="remove(row)">删除</el-button></template></el-table-column></el-table><div class="pagination"><span>共 {{ media.total }} 个</span><el-pagination :current-page="media.page" :page-size="media.size" :total="media.total" background layout="prev, pager, next" @current-change="load" /></div></section>
  </AdminShell>
</template>
<style scoped>
.heading{display:flex;align-items:end;justify-content:space-between;gap:var(--jiyu-space-lg);margin-bottom:var(--jiyu-space-xl)}.eyebrow{margin:0;color:var(--jiyu-color-primary);font-size:var(--jiyu-font-label);font-weight:var(--jiyu-font-weight-title);letter-spacing:var(--jiyu-letter-label)}h1{margin:var(--jiyu-space-sm) 0;color:var(--jiyu-color-primary-deep);font-size:var(--jiyu-font-headline)}.heading p:last-child{margin:0;color:var(--jiyu-color-muted)}.toolbar{display:flex;flex-wrap:wrap;gap:var(--jiyu-space-sm);margin-bottom:var(--jiyu-space-md)}.toolbar .el-select{width:180px}.table-panel,.state{border:1px solid var(--jiyu-color-border);border-radius:var(--jiyu-radius-md);background:var(--jiyu-color-surface)}.table-panel{overflow:hidden}.state{display:grid;min-height:280px;place-items:center;padding:var(--jiyu-space-xl);text-align:center}.state h2{color:var(--jiyu-color-primary-deep)}.state p{color:var(--jiyu-color-muted)}.thumb{width:72px;height:54px;object-fit:cover;border-radius:var(--jiyu-radius-sm)}.video-icon{display:grid;width:72px;height:54px;place-items:center;border-radius:var(--jiyu-radius-sm);color:var(--jiyu-color-primary);background:var(--jiyu-color-surface-soft);font-size:var(--jiyu-font-label)}td strong,td small{display:block}td small{margin-top:4px;color:var(--jiyu-color-muted)}.reference a{display:block;margin-top:4px;overflow:hidden;color:var(--jiyu-color-primary);text-overflow:ellipsis;white-space:nowrap}.orphan{color:var(--jiyu-color-warning)}.pagination{display:flex;justify-content:space-between;align-items:center;padding:var(--jiyu-space-md) var(--jiyu-space-lg);color:var(--jiyu-color-muted);font-size:var(--jiyu-font-label)}@media(max-width:760px){.heading{align-items:start;flex-direction:column}.table-panel{overflow-x:auto}.pagination{align-items:start;flex-direction:column;gap:var(--jiyu-space-sm)}}
</style>
