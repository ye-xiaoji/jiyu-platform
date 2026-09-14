<script setup lang="ts">
import { onMounted, ref } from "vue";
import { ElMessage, ElMessageBox } from "element-plus";
import { ApiError, deletePost, listPosts } from "@jiyu/api-client";
import { POST_TYPE_TEXT, type PageResult, type PostView } from "@jiyu/shared";
import CommunityTabs from "../../components/CommunityTabs.vue";
import SiteHeader from "../../components/SiteHeader.vue";
import ToggleActions from "../../components/ToggleActions.vue";
import { useAuthStore } from "../../stores/auth";
import { useRouter } from "vue-router";

const auth = useAuthStore();
const router = useRouter();
const posts = ref<PageResult<PostView>>({ items: [], page: 1, size: 12, total: 0 });
const initialLoading = ref(true);
const refreshing = ref(false);
const error = ref("");
let postRequestSeq = 0;
let hasLoadedPosts = false;

function authorName(post: PostView) {
  return post.author.nickname || post.author.username;
}
function formatDate(value: string) {
  return new Date(value).toLocaleString("zh-CN", { dateStyle: "medium", timeStyle: "short" });
}
async function load() {
  const requestSeq = ++postRequestSeq;
  const isInitialLoad = !hasLoadedPosts;
  if (isInitialLoad) initialLoading.value = true;
  else refreshing.value = true;
  error.value = "";
  try {
    const response = await listPosts();
    if (requestSeq !== postRequestSeq) return;
    posts.value = response.data;
    hasLoadedPosts = true;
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
function hideImage(event: Event) {
  (event.currentTarget as HTMLImageElement).hidden = true;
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
              ><span>{{ authorName(post) }} · {{ formatDate(post.createdAt) }}</span>
            </div>
            <p class="post-text">{{ post.text }}</p>
            <div v-if="post.images.length" class="image-grid">
              <div v-for="image in post.images" :key="image" class="image-frame">
                <img :src="image" alt="动态图片" loading="lazy" @error="hideImage" />
              </div>
            </div>
              <video v-if="post.videoUrl" class="post-video" :src="post.videoUrl" controls preload="metadata" @click.stop />
            <div class="post-footer">
              <span>进入详情，参与讨论 →</span>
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
                ><button v-if="post.isOwner" @click.stop="remove(post)">删除</button>
              </div>
            </div>
          </article>
        </div>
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
.post-list {
  display: grid;
  gap: var(--jiyu-space-md);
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
.post-text {
  margin: var(--jiyu-space-md) 0;
  white-space: pre-wrap;
  overflow-wrap: anywhere;
  line-height: var(--jiyu-line-body);
}
.image-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: var(--jiyu-space-xs);
}
.image-grid img {
  width: 100%;
  object-fit: cover;
  border-radius: var(--jiyu-radius-xs);
}
.image-frame {
  aspect-ratio: 1;
  overflow: hidden;
  border-radius: var(--jiyu-radius-xs);
  background: var(--jiyu-color-surface-soft);
}
.image-frame img {
  height: 100%;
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
}
</style>
