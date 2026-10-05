<script setup lang="ts">
import { computed, onMounted, ref } from "vue";
import {
  ApiError,
  adminDeleteArticle,
  adminDeleteComment,
  adminDeletePost,
  adminListContentArticles,
  adminListContentComments,
  adminListContentPosts,
  adminSetArticleVisibility,
  adminSetCommentVisibility,
  adminSetPostVisibility,
} from "@jiyu/api-client";
import {
  ARTICLE_CATEGORY_TEXT,
  POST_TYPE_TEXT,
  type AdminContentArticleView,
  type AdminContentCommentView,
  type AdminContentPostView,
  type ContentVisibilityStatus,
  type PageResult,
} from "@jiyu/shared";
import { ElMessage, ElMessageBox } from "element-plus";
import AdminShell from "../../components/AdminShell.vue";

type ContentKind = "posts" | "articles" | "comments";

const activeKind = ref<ContentKind>("posts");
const status = ref<ContentVisibilityStatus | "">("");
const loading = ref(false);
const error = ref("");
const actionKey = ref("");
const posts = ref<PageResult<AdminContentPostView>>({ items: [], page: 1, size: 20, total: 0 });
const articles = ref<PageResult<AdminContentArticleView>>({ items: [], page: 1, size: 20, total: 0 });
const comments = ref<PageResult<AdminContentCommentView>>({
  items: [],
  page: 1,
  size: 20,
  total: 0,
});

const activeTotal = computed(() => {
  if (activeKind.value === "posts") return posts.value.total;
  if (activeKind.value === "articles") return articles.value.total;
  return comments.value.total;
});

function formatDate(value: string) {
  return new Date(value).toLocaleString("zh-CN", { dateStyle: "medium", timeStyle: "short" });
}

function statusText(value: ContentVisibilityStatus) {
  return value === "HIDDEN" ? "已隐藏" : "公开中";
}

function postTypeText(value: AdminContentPostView["type"]) {
  return POST_TYPE_TEXT[value];
}

function articleCategoryText(value: AdminContentArticleView["category"]) {
  return ARTICLE_CATEGORY_TEXT[value];
}

function loadError(cause: unknown) {
  return cause instanceof ApiError ? cause.message : "内容加载失败，请重试";
}

async function load(page = 1) {
  loading.value = true;
  error.value = "";
  try {
    const query = { page, size: 20, status: status.value || undefined };
    if (activeKind.value === "posts") posts.value = (await adminListContentPosts(query)).data;
    if (activeKind.value === "articles") {
      articles.value = (await adminListContentArticles(query)).data;
    }
    if (activeKind.value === "comments") comments.value = (await adminListContentComments(query)).data;
  } catch (cause) {
    error.value = loadError(cause);
  } finally {
    loading.value = false;
  }
}

function switchKind(kind: ContentKind) {
  activeKind.value = kind;
  void load(1);
}

function currentPage() {
  if (activeKind.value === "posts") return posts.value.page;
  if (activeKind.value === "articles") return articles.value.page;
  return comments.value.page;
}

async function toggle(kind: ContentKind, id: number, hidden: boolean) {
  const key = `${kind}-${id}-visibility`;
  if (actionKey.value) return;
  actionKey.value = key;
  try {
    if (kind === "posts") await adminSetPostVisibility(id, hidden);
    if (kind === "articles") await adminSetArticleVisibility(id, hidden);
    if (kind === "comments") await adminSetCommentVisibility(id, hidden);
    ElMessage.success(hidden ? "内容已隐藏" : "内容已恢复公开");
    await load(activeKind.value === kind ? currentPage() : 1);
  } catch (cause) {
    ElMessage.error(cause instanceof ApiError ? cause.message : "状态更新失败，请重试");
  } finally {
    actionKey.value = "";
  }
}

async function remove(kind: ContentKind, id: number) {
  if (actionKey.value) return;
  try {
    await ElMessageBox.confirm(
      kind === "comments"
        ? "删除后评论及直接回复不可恢复，确认删除吗？"
        : "删除后内容及其评论、互动关系不可恢复，确认删除吗？",
      "确认物理删除",
      { confirmButtonText: "删除", cancelButtonText: "取消", type: "warning" },
    );
  } catch {
    return;
  }
  actionKey.value = `${kind}-${id}-delete`;
  try {
    if (kind === "posts") await adminDeletePost(id);
    if (kind === "articles") await adminDeleteArticle(id);
    if (kind === "comments") await adminDeleteComment(id);
    ElMessage.success("内容已删除");
    await load(currentPage());
  } catch (cause) {
    ElMessage.error(cause instanceof ApiError ? cause.message : "删除失败，请重试");
  } finally {
    actionKey.value = "";
  }
}

onMounted(() => load());
</script>

<template>
  <AdminShell title="内容管理" eyebrow="CONTENT MODERATION">
    <div class="page-heading">
      <div>
        <p class="eyebrow">内容与社区</p>
        <h1>内容管理</h1>
        <p>隐藏可恢复，删除会清理评论与互动关系；用户端权限仍由后端决定。</p>
      </div>
      <div class="heading-meta">
        <strong>{{ activeTotal }}</strong><span>条记录</span>
      </div>
    </div>

    <section class="toolbar" aria-label="内容筛选">
      <div class="tabs" role="tablist" aria-label="内容类型">
        <button :class="{ active: activeKind === 'posts' }" @click="switchKind('posts')">
          动态
        </button>
        <button :class="{ active: activeKind === 'articles' }" @click="switchKind('articles')">
          文章
        </button>
        <button :class="{ active: activeKind === 'comments' }" @click="switchKind('comments')">
          评论
        </button>
      </div>
      <el-select
        v-model="status"
        aria-label="可见状态"
        placeholder="全部状态"
        @change="load(1)"
      >
        <el-option label="全部状态" value="" />
        <el-option label="公开中" value="VISIBLE" />
        <el-option label="已隐藏" value="HIDDEN" />
      </el-select>
      <el-button :loading="loading" @click="load(currentPage())">刷新</el-button>
      <p class="filter-note">筛选和分页均由正式接口处理；隐藏不等于物理删除。</p>
    </section>

    <section v-if="loading" class="state-panel" aria-live="polite">
      <el-skeleton :rows="4" animated />
    </section>
    <section v-else-if="error" class="state-panel">
      <p>{{ error }}</p>
      <el-button type="primary" @click="load(currentPage())">重新加载</el-button>
    </section>
    <section v-else-if="activeTotal === 0" class="state-panel">
      <el-empty description="暂无符合当前筛选条件的内容" />
    </section>

    <section v-else-if="activeKind === 'posts'" class="table-panel">
      <el-table :data="posts.items" row-key="id">
        <el-table-column label="动态" min-width="320">
          <template #default="{ row }">
            <div class="content-cell">
              <span class="type-tag">{{ postTypeText(row.type) }}</span>
              <strong>{{ row.text }}</strong>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="作者" width="150">
          <template #default="{ row }">{{ row.author.nickname || row.author.username }}</template>
        </el-table-column>
        <el-table-column label="互动" width="120">
          <template #default="{ row }">赞 {{ row.likeCount }} · 藏 {{ row.favoriteCount }}</template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <span :class="['status-badge', row.visibilityStatus.toLowerCase()]">{{
              statusText(row.visibilityStatus)
            }}</span>
          </template>
        </el-table-column>
        <el-table-column label="创建时间" width="170">
          <template #default="{ row }">{{ formatDate(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="180" align="right">
          <template #default="{ row }">
            <el-button
              link
              type="primary"
              :loading="actionKey === `posts-${row.id}-visibility`"
              @click="toggle('posts', row.id, row.visibilityStatus === 'VISIBLE')"
            >
              {{ row.visibilityStatus === "VISIBLE" ? "隐藏" : "恢复" }}
            </el-button>
            <el-button
              link
              type="danger"
              :loading="actionKey === `posts-${row.id}-delete`"
              @click="remove('posts', row.id)"
            >
              删除
            </el-button>
          </template>
        </el-table-column>
      </el-table>
      <div class="pagination-row">
        <span>共 {{ posts.total }} 条</span>
        <el-pagination
          v-model:current-page="posts.page"
          background
          layout="prev, pager, next"
          :total="posts.total"
          :page-size="posts.size"
          @current-change="load"
        />
      </div>
    </section>

    <section v-else-if="activeKind === 'articles'" class="table-panel">
      <el-table :data="articles.items" row-key="id">
        <el-table-column label="文章" min-width="320">
          <template #default="{ row }">
            <div class="content-cell">
              <span class="type-tag">{{ articleCategoryText(row.category) }}</span>
              <strong>{{ row.title }}</strong>
              <small>{{ row.summary || "无摘要" }}</small>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="作者" width="150">
          <template #default="{ row }">{{ row.author.nickname || row.author.username }}</template>
        </el-table-column>
        <el-table-column label="互动" width="120">
          <template #default="{ row }">赞 {{ row.likeCount }} · 藏 {{ row.favoriteCount }}</template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <span :class="['status-badge', row.visibilityStatus.toLowerCase()]">{{
              statusText(row.visibilityStatus)
            }}</span>
          </template>
        </el-table-column>
        <el-table-column label="创建时间" width="170">
          <template #default="{ row }">{{ formatDate(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="180" align="right">
          <template #default="{ row }">
            <el-button
              link
              type="primary"
              :loading="actionKey === `articles-${row.id}-visibility`"
              @click="toggle('articles', row.id, row.visibilityStatus === 'VISIBLE')"
            >
              {{ row.visibilityStatus === "VISIBLE" ? "隐藏" : "恢复" }}
            </el-button>
            <el-button
              link
              type="danger"
              :loading="actionKey === `articles-${row.id}-delete`"
              @click="remove('articles', row.id)"
            >
              删除
            </el-button>
          </template>
        </el-table-column>
      </el-table>
      <div class="pagination-row">
        <span>共 {{ articles.total }} 条</span>
        <el-pagination
          v-model:current-page="articles.page"
          background
          layout="prev, pager, next"
          :total="articles.total"
          :page-size="articles.size"
          @current-change="load"
        />
      </div>
    </section>

    <section v-else class="table-panel">
      <el-table :data="comments.items" row-key="id">
        <el-table-column label="评论" min-width="360">
          <template #default="{ row }">
            <div class="content-cell">
              <span class="type-tag">{{ row.targetType === "POST" ? "动态评论" : "文章评论" }}</span>
              <strong>{{ `#${row.targetId}${row.parentId ? " · 回复" : ""}` }}</strong>
              <small>{{ row.content }}</small>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="作者" width="150">
          <template #default="{ row }">{{ row.author.nickname || row.author.username }}</template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <span :class="['status-badge', row.visibilityStatus.toLowerCase()]">{{
              statusText(row.visibilityStatus)
            }}</span>
          </template>
        </el-table-column>
        <el-table-column label="创建时间" width="170">
          <template #default="{ row }">{{ formatDate(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="180" align="right">
          <template #default="{ row }">
            <el-button
              link
              type="primary"
              :loading="actionKey === `comments-${row.id}-visibility`"
              @click="toggle('comments', row.id, row.visibilityStatus === 'VISIBLE')"
            >
              {{ row.visibilityStatus === "VISIBLE" ? "隐藏" : "恢复" }}
            </el-button>
            <el-button
              link
              type="danger"
              :loading="actionKey === `comments-${row.id}-delete`"
              @click="remove('comments', row.id)"
            >
              删除
            </el-button>
          </template>
        </el-table-column>
      </el-table>
      <div class="pagination-row">
        <span>共 {{ comments.total }} 条</span>
        <el-pagination
          v-model:current-page="comments.page"
          background
          layout="prev, pager, next"
          :total="comments.total"
          :page-size="comments.size"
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
.tabs {
  display: flex;
  gap: var(--jiyu-space-xs);
  margin-right: auto;
}
.tabs button {
  border: 0;
  border-radius: var(--jiyu-radius-control);
  padding: var(--jiyu-space-sm) var(--jiyu-space-md);
  color: var(--jiyu-color-muted);
  background: transparent;
  cursor: pointer;
  font: inherit;
}
.tabs button.active {
  color: var(--jiyu-color-primary-deep);
  background: var(--jiyu-color-mint);
  font-weight: var(--jiyu-font-weight-title);
}
.toolbar .el-select {
  width: 150px;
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
  overflow: hidden;
}
.state-panel {
  display: grid;
  min-height: 260px;
  place-items: center;
  gap: var(--jiyu-space-md);
  padding: var(--jiyu-space-xl);
  text-align: center;
}
.state-panel p {
  margin: 0;
  color: var(--jiyu-color-muted);
}
.content-cell {
  display: grid;
  gap: var(--jiyu-space-xs);
  min-width: 0;
}
.content-cell strong {
  overflow: hidden;
  color: var(--jiyu-color-primary-deep);
  text-overflow: ellipsis;
  white-space: nowrap;
}
.content-cell small {
  overflow: hidden;
  color: var(--jiyu-color-muted);
  text-overflow: ellipsis;
  white-space: nowrap;
}
.type-tag {
  width: max-content;
  padding: 2px 8px;
  border-radius: var(--jiyu-radius-pill);
  color: var(--jiyu-color-primary);
  background: var(--jiyu-color-surface-soft);
  font-size: var(--jiyu-font-label);
}
.status-badge {
  font-weight: var(--jiyu-font-weight-title);
}
.status-badge.visible {
  color: var(--jiyu-color-success);
}
.status-badge.hidden {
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
    align-items: start;
    flex-direction: column;
  }
  .toolbar .el-select {
    flex: 1;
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
