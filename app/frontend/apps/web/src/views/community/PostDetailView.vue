<script setup lang="ts">
import { onMounted, ref } from "vue";
import { useRoute, useRouter } from "vue-router";
import { ElMessage, ElMessageBox } from "element-plus";
import { ApiError, deletePost, getPost, updatePostHelpStatus } from "@jiyu/api-client";
import { HELP_STATUS_TEXT, POST_TYPE_TEXT, type PostDetailView as Post } from "@jiyu/shared";
import SiteHeader from "../../components/SiteHeader.vue";
import CommunityComments from "../../components/CommunityComments.vue";
import ToggleActions from "../../components/ToggleActions.vue";
import { safeMediaUrl } from "../../utils/media";
const route = useRoute();
const router = useRouter();
const post = ref<Post>();
const loading = ref(true);
const error = ref("");
function authorName() {
  return post.value?.author.nickname || post.value?.author.username || "";
}
function date(v: string) {
  return new Date(v).toLocaleString("zh-CN", { dateStyle: "medium", timeStyle: "short" });
}
function safeImages() {
  return (post.value?.images ?? [])
    .map(safeMediaUrl)
    .filter((value): value is string => Boolean(value))
    .slice(0, 9);
}
function safeVideo() {
  return safeMediaUrl(post.value?.videoUrl);
}
function hideImage(event: Event) {
  (event.currentTarget as HTMLImageElement).hidden = true;
}
async function load() {
  try {
    post.value = (await getPost(Number(route.params.id))).data;
  } catch (cause) {
    error.value = cause instanceof ApiError ? cause.message : "动态加载失败，请重试";
  } finally {
    loading.value = false;
  }
}
async function remove() {
  if (!post.value) return;
  try {
    await ElMessageBox.confirm("删除后评论也会一并删除，确认继续吗？", "删除动态", {
      confirmButtonText: "确认删除",
      cancelButtonText: "取消",
      type: "warning",
    });
    await deletePost(post.value.id);
    ElMessage.success("动态已删除");
    await router.push("/community");
  } catch (cause) {
    if (cause !== "cancel" && cause !== "close")
      ElMessage.error(cause instanceof ApiError ? cause.message : "删除失败，请重试");
  }
}
async function toggleHelpStatus() {
  if (!post.value?.isOwner || post.value.type !== "HELP" || !post.value.helpStatus) return;
  try {
    const next = post.value.helpStatus === "OPEN" ? "RESOLVED" : "OPEN";
    post.value = (await updatePostHelpStatus(post.value.id, next)).data;
    ElMessage.success(`求助已${next === "RESOLVED" ? "标记为已解决" : "恢复为待解决"}`);
  } catch (cause) {
    ElMessage.error(cause instanceof ApiError ? cause.message : "状态更新失败，请重试");
  }
}
onMounted(load);
</script>
<template>
  <main class="detail-page">
    <SiteHeader bordered />
    <section class="detail-shell">
      <RouterLink class="back" to="/community">← 返回动态广场</RouterLink>
      <div v-if="loading" class="state">正在加载动态…</div>
      <div v-else-if="error" class="state">
        <h2>{{ error }}</h2>
        <el-button type="primary" @click="load">重新加载</el-button>
      </div>
      <template v-else-if="post"
        ><article class="post-detail">
          <div class="meta">
            <span class="type-chip">{{ POST_TYPE_TEXT[post.type] }}</span
            ><span v-if="post.type === 'HELP' && post.helpStatus" class="help-chip">
              {{ HELP_STATUS_TEXT[post.helpStatus] }} </span
            ><span>{{ authorName() }} · {{ date(post.createdAt) }}</span
            ><RouterLink v-if="post.isOwner" :to="`/posts/${post.id}/edit`">编辑</RouterLink
            ><button
              v-if="post.type === 'HELP' && post.isOwner && post.helpStatus"
              type="button"
              class="help-action"
              @click="toggleHelpStatus"
            >
              {{ post.helpStatus === "OPEN" ? "标记已解决" : "恢复待解决" }}
            </button>
            ><button v-if="post.isOwner" type="button" @click="remove">删除</button>
          </div>
          <p class="post-text">{{ post.text }}</p>
          <ToggleActions
            target-type="POST"
            :target-id="post.id"
            :like="post.isLiked"
            :like-count="post.likeCount"
            :favorite="post.isFavorited"
            :favorite-count="post.favoriteCount"
          />
          <div v-if="safeImages().length" class="image-grid">
            <div
              v-for="(image, index) in safeImages()"
              :key="`${post.id}-${index}`"
              class="image-frame"
            >
              <span class="image-fallback">动态图片不可用</span>
              <img :src="image" alt="动态图片" loading="lazy" @error="hideImage" />
            </div>
          </div>
          <video
            v-if="safeVideo()"
            class="post-video"
            :src="safeVideo() || undefined"
            controls
            preload="metadata"
          />
        </article>
        <CommunityComments target-type="POST" :target-id="post.id"
      /></template>
    </section>
  </main>
</template>
<style scoped>
.detail-page {
  min-height: 100vh;
  background: var(--jiyu-color-bg);
}
.detail-shell {
  width: min(calc(100% - 2 * var(--jiyu-space-lg)), 960px);
  margin: 0 auto;
  padding: var(--jiyu-space-xl) 0 var(--jiyu-space-section);
}
.back,
.post-detail a {
  color: var(--jiyu-color-primary);
  text-decoration: none;
}
.post-detail {
  margin-top: var(--jiyu-space-xl);
  padding: var(--jiyu-space-xl);
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-lg);
  background: var(--jiyu-color-surface);
  box-shadow: 0 18px 50px rgb(23 50 77 / 5%);
}
.meta {
  display: flex;
  align-items: center;
  gap: var(--jiyu-space-sm);
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
}
.meta button {
  margin-left: auto;
  border: 0;
  color: var(--jiyu-color-danger);
  background: transparent;
  cursor: pointer;
  font: inherit;
}
.meta a {
  margin-left: auto;
  color: var(--jiyu-color-primary);
  text-decoration: none;
}
.meta a + button {
  margin-left: 0;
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
.help-action {
  border: 0;
  color: var(--jiyu-color-primary);
  background: transparent;
  cursor: pointer;
  font: inherit;
}
.help-action:focus-visible,
.meta button:focus-visible,
.meta a:focus-visible {
  outline: 2px solid var(--jiyu-color-primary);
  outline-offset: 2px;
}
.post-text {
  margin: var(--jiyu-space-xl) 0;
  white-space: pre-wrap;
  overflow-wrap: anywhere;
  line-height: var(--jiyu-line-body);
}
.image-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: var(--jiyu-space-xs);
  margin-bottom: var(--jiyu-space-md);
}
.image-grid img {
  width: 100%;
  aspect-ratio: 1;
  object-fit: cover;
  border-radius: var(--jiyu-radius-xs);
}
.post-video {
  display: block;
  width: 100%;
  max-height: 420px;
  margin-top: var(--jiyu-space-md);
  border-radius: var(--jiyu-radius-sm);
  background: #111;
}
.state {
  margin-top: var(--jiyu-space-xl);
  padding: var(--jiyu-space-section);
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-md);
  background: var(--jiyu-color-surface);
  text-align: center;
}
.state h2 {
  color: var(--jiyu-color-primary-deep);
}
</style>
