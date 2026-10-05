<script setup lang="ts">
import { onMounted, ref } from "vue";
import { ElMessage, ElMessageBox } from "element-plus";
import {
  ApiError,
  deletePost,
  listComments,
  listPosts,
  updatePostHelpStatus,
} from "@jiyu/api-client";
import {
  HELP_STATUS_TEXT,
  POST_TYPE_TEXT,
  type PageResult,
  type PostSort,
  type PostView,
} from "@jiyu/shared";
import CommunityTabs from "../../components/CommunityTabs.vue";
import SiteHeader from "../../components/SiteHeader.vue";
import ToggleActions from "../../components/ToggleActions.vue";
import { useAuthStore } from "../../stores/auth";
import { useRouter } from "vue-router";
import { safeMediaUrl } from "../../utils/media";

const auth = useAuthStore();
const router = useRouter();
const posts = ref<PageResult<PostView>>({ items: [], page: 1, size: 12, total: 0 });
const initialLoading = ref(true);
const refreshing = ref(false);
const error = ref("");
const commentCounts = ref<Record<number, number>>({});
const sort = ref<PostSort>("latest");
let postRequestSeq = 0;
let hasLoadedPosts = false;
const sortOptions: Array<{ value: PostSort; label: string }> = [
  { value: "recommended", label: "推荐" },
  { value: "latest", label: "最新" },
  { value: "hot", label: "热门" },
];

function authorName(post: PostView) {
  return post.author.nickname || post.author.username;
}
function formatDate(value: string) {
  return new Date(value).toLocaleString("zh-CN", { dateStyle: "medium", timeStyle: "short" });
}
async function load(page = 1) {
  const requestSeq = ++postRequestSeq;
  const isInitialLoad = !hasLoadedPosts;
  if (isInitialLoad) initialLoading.value = true;
  else refreshing.value = true;
  error.value = "";
  try {
    const response = await listPosts(page, 12, sort.value);
    if (requestSeq !== postRequestSeq) return;
    posts.value = response.data;
    hasLoadedPosts = true;
    void loadCommentCounts(response.data.items);
  } catch (cause) {
    if (requestSeq !== postRequestSeq) return;
    if (isInitialLoad) {
      error.value = cause instanceof ApiError ? cause.message : "动态加载失败，请重试";
      ElMessage.error(error.value);
    } else {
      ElMessage.error(cause instanceof ApiError ? cause.message : "动态刷新失败，请重试");
    }
  } finally {
    if (requestSeq === postRequestSeq) {
      initialLoading.value = false;
      refreshing.value = false;
    }
  }
}
function selectSort(next: PostSort) {
  if (sort.value === next && posts.value.page === 1) return;
  sort.value = next;
  void load(1);
}
function hideImage(event: Event) {
  (event.currentTarget as HTMLImageElement).hidden = true;
}

function safeImages(post: PostView) {
  return post.images
    .map(safeMediaUrl)
    .filter((value): value is string => Boolean(value))
    .slice(0, 9);
}

function safeVideo(post: PostView) {
  return safeMediaUrl(post.videoUrl);
}

function mediaGridClass(post: PostView) {
  const count = safeImages(post).length;
  return count <= 1
    ? "image-grid--single"
    : count === 2
      ? "image-grid--double"
      : "image-grid--grid";
}

async function loadCommentCounts(items: PostView[]) {
  const entries = await Promise.all(
    items.map(async (post) => {
      try {
        return [post.id, (await listComments("POST", post.id, 1, 1)).data.total] as const;
      } catch {
        return [post.id, undefined] as const;
      }
    }),
  );
  commentCounts.value = Object.fromEntries(
    entries.filter((entry): entry is readonly [number, number] => entry[1] !== undefined),
  );
}
async function publish() {
  if (!auth.isAuthenticated) {
    ElMessage.info("登录后即可发布动态");
    await router.push({ path: "/login", query: { redirect: "/community/publish" } });
    return;
  }
  await router.push("/community/publish");
}
async function remove(post: PostView) {
  try {
    await ElMessageBox.confirm("删除后评论也会一并删除，确认继续吗？", "删除动态", {
      confirmButtonText: "确认删除",
      cancelButtonText: "取消",
      type: "warning",
    });
    await deletePost(post.id);
    ElMessage.success("动态已删除");
    await load();
  } catch (cause) {
    if (cause !== "cancel" && cause !== "close")
      ElMessage.error(cause instanceof ApiError ? cause.message : "删除失败，请重试");
  }
}
async function toggleHelpStatus(post: PostView) {
  if (post.type !== "HELP" || !post.isOwner || !post.helpStatus) return;
  try {
    const next = post.helpStatus === "OPEN" ? "RESOLVED" : "OPEN";
    const response = await updatePostHelpStatus(post.id, next);
    const index = posts.value.items.findIndex((item) => item.id === post.id);
    if (index >= 0) posts.value.items[index] = response.data;
    ElMessage.success(`求助已${next === "RESOLVED" ? "标记为已解决" : "恢复为待解决"}`);
  } catch (cause) {
    ElMessage.error(cause instanceof ApiError ? cause.message : "状态更新失败，请重试");
  }
}
onMounted(load);
</script>
<template>
  <main class="community-page">
    <SiteHeader bordered />
    <section class="community-shell">
      <div class="hero">
        <div>
          <p class="kicker">COMMUNITY SQUARE</p>
          <h1>把正在发生的事，分享给同路人。</h1>
          <p>记录一次调试、一个进展，或者一个值得认真回答的问题。</p>
        </div>
        <el-button type="primary" @click="publish">发布动态</el-button>
      </div>
      <CommunityTabs />
      <div class="post-toolbar">
        <span id="post-sort-label">动态排序</span>
        <div class="sort-options" role="group" aria-labelledby="post-sort-label">
          <button
            v-for="option in sortOptions"
            :key="option.value"
            type="button"
            :class="{ active: sort === option.value }"
            :aria-pressed="sort === option.value"
            @click="selectSort(option.value)"
          >
            {{ option.label }}
          </button>
        </div>
      </div>
      <div class="post-results" :class="{ 'is-refreshing': refreshing }" :aria-busy="refreshing">
        <div v-if="initialLoading" class="post-list post-skeleton-list" aria-label="动态加载中">
          <div v-for="index in 3" :key="index" class="post-skeleton-card">
            <div class="skeleton-line" />
            <div class="skeleton-line wide" />
            <div class="skeleton-media" />
            <div class="skeleton-line short" />
          </div>
        </div>
        <div v-else-if="error" class="state">
          <h2>{{ error }}</h2>
          <el-button type="primary" @click="load">重新加载</el-button>
        </div>
        <div v-else-if="!posts.items.length" class="state">
          <h2>广场还很安静</h2>
          <p>发布第一条动态，和机器人开发者认识一下。</p>
          <el-button type="primary" @click="publish">写下第一条</el-button>
        </div>
        <div v-else class="post-list">
          <article
            v-for="post in posts.items"
            :key="post.id"
            class="post-card"
            @click="router.push(`/posts/${post.id}`)"
          >
            <div class="post-meta">
              <span class="type-chip">{{ POST_TYPE_TEXT[post.type] }}</span
              ><span v-if="post.type === 'HELP' && post.helpStatus" class="help-chip">
                {{ HELP_STATUS_TEXT[post.helpStatus] }} </span
              ><span>{{ authorName(post) }} · {{ formatDate(post.createdAt) }}</span>
            </div>
            <p class="post-text">{{ post.text }}</p>
            <div v-if="safeImages(post).length" class="image-grid" :class="mediaGridClass(post)">
              <div
                v-for="(image, index) in safeImages(post)"
                :key="`${post.id}-${index}`"
                class="image-frame"
              >
                <span class="image-fallback">动态图片不可用</span>
                <img :src="image" alt="动态图片" loading="lazy" @error="hideImage" />
              </div>
            </div>
            <video
              v-if="safeVideo(post)"
              class="post-video"
              :src="safeVideo(post) || undefined"
              controls
              preload="metadata"
              @click.stop
            />
            <div class="post-footer">
              <span>{{ commentCounts[post.id] ?? "—" }} 条评论 · 进入详情参与讨论 →</span>
              <div class="post-footer-actions">
                <ToggleActions
                  target-type="POST"
                  :target-id="post.id"
                  :like="post.isLiked"
                  :like-count="post.likeCount"
                  :favorite="post.isFavorited"
                  :favorite-count="post.favoriteCount"
                  @click.stop
                />
                <RouterLink
                  v-if="post.isOwner"
                  class="edit-link"
                  :to="`/posts/${post.id}/edit`"
                  @click.stop
                  >编辑</RouterLink
                ><button
                  v-if="post.type === 'HELP' && post.isOwner && post.helpStatus"
                  type="button"
                  class="help-action"
                  @click.stop="toggleHelpStatus(post)"
                >
                  {{ post.helpStatus === "OPEN" ? "标记已解决" : "恢复待解决" }}
                </button>
                ><button v-if="post.isOwner" type="button" @click.stop="remove(post)">删除</button>
              </div>
            </div>
          </article>
        </div>
        <el-pagination
          v-if="posts.total > posts.size"
          class="pagination"
          background
          layout="prev, pager, next"
          :current-page="posts.page"
          :page-size="posts.size"
          :total="posts.total"
          @current-change="load"
        />
      </div>
    </section>
  </main>
</template>
<style scoped>
.community-page {
  min-height: 100vh;
  background: var(--jiyu-color-bg);
  color: var(--jiyu-color-ink);
}
.community-shell {
  width: min(calc(100% - 2 * var(--jiyu-space-lg)), 960px);
  margin: 0 auto;
  padding: var(--jiyu-space-section) 0;
}
.hero {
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
.hero h1 {
  max-width: 720px;
  margin: var(--jiyu-space-sm) 0;
  color: var(--jiyu-color-primary-deep);
  font-size: var(--jiyu-font-display);
  line-height: var(--jiyu-line-display);
  letter-spacing: var(--jiyu-letter-display);
  text-wrap: balance;
}
.hero p:last-child {
  margin: 0;
  color: var(--jiyu-color-muted);
}
.post-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--jiyu-space-md);
  margin-bottom: var(--jiyu-space-md);
  color: var(--jiyu-color-primary-deep);
  font-weight: var(--jiyu-font-weight-title);
}
.sort-options {
  display: inline-flex;
  gap: var(--jiyu-space-xs);
}
.sort-options button {
  padding: var(--jiyu-space-xs) var(--jiyu-space-md);
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-pill);
  color: var(--jiyu-color-primary-deep);
  background: var(--jiyu-color-surface);
  cursor: pointer;
  font: inherit;
}
.sort-options button.active {
  border-color: var(--jiyu-color-primary);
  color: var(--jiyu-color-surface);
  background: var(--jiyu-color-primary);
}
.sort-options button:focus-visible,
.post-footer button:focus-visible,
.edit-link:focus-visible {
  outline: 2px solid var(--jiyu-color-primary);
  outline-offset: 2px;
}
.post-list {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--jiyu-space-md);
  align-items: start;
}
.post-results {
  position: relative;
  min-height: 560px;
}
.post-results.is-refreshing::after {
  position: absolute;
  inset: 0;
  z-index: 1;
  background: color-mix(in srgb, var(--jiyu-color-surface) 58%, transparent);
  content: "";
  cursor: wait;
}
.post-results.is-refreshing > * {
  opacity: 0.58;
  pointer-events: none;
}
.post-skeleton-list {
  min-height: 560px;
}
.post-skeleton-card {
  min-height: 154px;
  padding: var(--jiyu-space-lg);
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-md);
  background: var(--jiyu-color-surface);
}
.skeleton-line {
  width: 38%;
  height: 14px;
  margin-bottom: var(--jiyu-space-md);
  border-radius: var(--jiyu-radius-xs);
  background: var(--jiyu-color-border);
}
.skeleton-line.wide {
  width: 72%;
}
.skeleton-line.short {
  width: 24%;
  margin-top: var(--jiyu-space-md);
  margin-bottom: 0;
}
.skeleton-media {
  width: 180px;
  aspect-ratio: 16 / 7;
  border-radius: var(--jiyu-radius-xs);
  background: var(--jiyu-color-surface-soft);
}
.post-card {
  padding: var(--jiyu-space-lg);
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-md);
  background: var(--jiyu-color-surface);
  cursor: pointer;
  transition:
    border-color 0.2s ease,
    transform 0.2s ease;
}
.post-card:hover {
  border-color: var(--jiyu-color-primary);
  transform: translateY(-1px);
}
.post-meta {
  display: flex;
  align-items: center;
  gap: var(--jiyu-space-sm);
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
}
.type-chip {
  padding: var(--jiyu-space-xs) var(--jiyu-space-sm);
  border-radius: var(--jiyu-radius-pill);
  color: var(--jiyu-color-primary-deep);
  background: var(--jiyu-color-surface-soft);
}
.help-chip {
  padding: var(--jiyu-space-xs) var(--jiyu-space-sm);
  border-radius: var(--jiyu-radius-pill);
  color: var(--jiyu-color-primary-deep);
  background: var(--jiyu-color-brand-soft);
}
.post-text {
  margin: var(--jiyu-space-md) 0;
  white-space: pre-wrap;
  overflow-wrap: anywhere;
  line-height: var(--jiyu-line-body);
}
.image-grid {
  display: grid;
  gap: var(--jiyu-space-xs);
}
.image-grid--single {
  grid-template-columns: 1fr;
}
.image-grid--double {
  grid-template-columns: repeat(2, minmax(0, 1fr));
}
.image-grid--grid {
  grid-template-columns: repeat(3, minmax(0, 1fr));
}
.image-grid img {
  width: 100%;
  object-fit: cover;
  border-radius: var(--jiyu-radius-xs);
}
.image-frame {
  position: relative;
  display: grid;
  aspect-ratio: 1;
  place-items: center;
  overflow: hidden;
  border-radius: var(--jiyu-radius-xs);
  background: var(--jiyu-color-surface-soft);
}
.image-grid--single .image-frame {
  aspect-ratio: 16 / 9;
}
.image-frame img {
  position: relative;
  z-index: 1;
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.image-fallback {
  position: absolute;
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
}
.video-link {
  display: inline-block;
  margin-top: var(--jiyu-space-sm);
  color: var(--jiyu-color-primary);
}
.post-video {
  display: block;
  width: min(100%, 640px);
  max-height: 360px;
  margin-top: var(--jiyu-space-sm);
  border-radius: var(--jiyu-radius-sm);
  background: #111;
}
.post-footer {
  display: flex;
  align-items: center;
  gap: var(--jiyu-space-md);
  justify-content: space-between;
  margin-top: var(--jiyu-space-lg);
  color: var(--jiyu-color-primary);
  font-size: var(--jiyu-font-label);
}
.post-footer-actions {
  display: inline-flex;
  align-items: center;
  gap: var(--jiyu-space-sm);
}
.post-footer button {
  padding: 0;
  border: 0;
  color: var(--jiyu-color-danger);
  background: transparent;
  cursor: pointer;
  font: inherit;
}
.help-action {
  color: var(--jiyu-color-primary) !important;
}
.pagination {
  justify-content: center;
  margin-top: var(--jiyu-space-lg);
}
.edit-link {
  color: var(--jiyu-color-primary);
  text-decoration: none;
}
.state {
  padding: var(--jiyu-space-section) var(--jiyu-space-lg);
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-md);
  background: var(--jiyu-color-surface);
  text-align: center;
}
.state h2 {
  color: var(--jiyu-color-primary-deep);
}
.state p {
  color: var(--jiyu-color-muted);
}
@media (max-width: 900px) {
  .post-list {
    grid-template-columns: 1fr;
  }
}
@media (max-width: 600px) {
  .community-shell {
    padding-top: var(--jiyu-space-xl);
  }
  .hero {
    align-items: start;
    flex-direction: column;
  }
  .hero h1 {
    font-size: 2.5rem;
  }
  .post-toolbar {
    align-items: flex-start;
    flex-direction: column;
  }
}
@media (prefers-reduced-motion: reduce) {
  .post-card {
    transition: none;
  }
}
</style>
