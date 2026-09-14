<script setup lang="ts">
import { onMounted, ref } from "vue";
import { useRoute, useRouter } from "vue-router";
import { ElMessage, ElMessageBox } from "element-plus";
import { ApiError, deleteArticle, getArticle } from "@jiyu/api-client";
import { ARTICLE_CATEGORY_TEXT, type ArticleDetailView as Article } from "@jiyu/shared";
import SiteHeader from "../../components/SiteHeader.vue";
import CommunityComments from "../../components/CommunityComments.vue";
import ToggleActions from "../../components/ToggleActions.vue";
import { renderMarkdown } from "../../utils/markdown";
const route = useRoute();
const router = useRouter();
const article = ref<Article>();
const loading = ref(true);
const error = ref("");
function author() {
  return article.value?.author.nickname || article.value?.author.username || "";
}
function date(v: string) {
  return new Date(v).toLocaleDateString("zh-CN", {
    year: "numeric",
    month: "long",
    day: "numeric",
  });
}
async function load() {
  try {
    article.value = (await getArticle(Number(route.params.id))).data;
  } catch (cause) {
    error.value = cause instanceof ApiError ? cause.message : "文章加载失败，请重试";
  } finally {
    loading.value = false;
  }
}
async function remove() {
  if (!article.value) return;
  try {
    await ElMessageBox.confirm("删除后评论也会一并删除，确认继续吗？", "删除文章", {
      confirmButtonText: "确认删除",
      cancelButtonText: "取消",
      type: "warning",
    });
    await deleteArticle(article.value.id);
    ElMessage.success("文章已删除");
    await router.push("/forum");
  } catch (cause) {
    if (cause !== "cancel" && cause !== "close")
      ElMessage.error(cause instanceof ApiError ? cause.message : "删除失败，请重试");
  }
}
onMounted(load);
</script>
<template>
  <main class="detail-page">
    <SiteHeader bordered />
    <section class="detail-shell">
      <RouterLink class="back" to="/forum">← 返回技术论坛</RouterLink>
      <div v-if="loading" class="state">正在加载文章…</div>
      <div v-else-if="error" class="state">
        <h2>{{ error }}</h2>
        <el-button type="primary" @click="load">重新加载</el-button>
      </div>
      <template v-else-if="article"
        ><article class="article-detail">
          <span class="category">{{ ARTICLE_CATEGORY_TEXT[article.category] }}</span>
          <h1>{{ article.title }}</h1>
          <p v-if="article.summary" class="summary">{{ article.summary }}</p>
          <ToggleActions
            target-type="ARTICLE"
            :target-id="article.id"
            :like="article.isLiked"
            :like-count="article.likeCount"
            :favorite="article.isFavorited"
            :favorite-count="article.favoriteCount"
          />
          <div class="meta">
            {{ author() }} · {{ date(article.createdAt)
            }}<RouterLink v-if="article.isOwner" :to="`/articles/${article.id}/edit`"
              >编辑文章</RouterLink
            ><button v-if="article.isOwner" @click="remove">删除文章</button>
          </div>
          <img v-if="article.coverUrl" class="cover" :src="article.coverUrl" :alt="article.title" loading="lazy" />
          <div class="content markdown-body" v-html="renderMarkdown(article.content)" />
        </article>
        <CommunityComments target-type="ARTICLE" :target-id="article.id"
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
  width: min(calc(100% - 2 * var(--jiyu-space-lg)), 760px);
  margin: 0 auto;
  padding: var(--jiyu-space-xl) 0 var(--jiyu-space-section);
}
.back {
  color: var(--jiyu-color-primary);
  text-decoration: none;
}
.meta a {
  margin-left: auto;
  color: var(--jiyu-color-primary);
  text-decoration: none;
}
.meta a + button {
  margin-left: 0;
}
.article-detail {
  margin-top: var(--jiyu-space-xl);
  padding: var(--jiyu-space-xl);
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-md);
  background: var(--jiyu-color-surface);
}
.category {
  color: var(--jiyu-color-primary);
  font-size: var(--jiyu-font-label);
  font-weight: var(--jiyu-font-weight-title);
}
h1 {
  margin: var(--jiyu-space-md) 0;
  color: var(--jiyu-color-primary-deep);
  font-size: clamp(2rem, 5vw, 3rem);
  line-height: var(--jiyu-line-headline);
  text-wrap: balance;
}
.summary {
  margin: 0;
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-title);
}
.meta {
  display: flex;
  gap: var(--jiyu-space-sm);
  margin-top: var(--jiyu-space-lg);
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
.cover {
  width: 100%;
  max-height: 400px;
  margin-top: var(--jiyu-space-xl);
  object-fit: cover;
  border-radius: var(--jiyu-radius-sm);
}
.content {
  margin: var(--jiyu-space-xl) 0 0;
  overflow-wrap: anywhere;
  line-height: 1.9;
}
.markdown-body :deep(h1),
.markdown-body :deep(h2),
.markdown-body :deep(h3) {
  margin: var(--jiyu-space-lg) 0 var(--jiyu-space-sm);
  color: var(--jiyu-color-primary-deep);
}
.markdown-body :deep(p) {
  margin: var(--jiyu-space-sm) 0;
  line-height: var(--jiyu-line-body);
}
.markdown-body :deep(pre) {
  overflow-x: auto;
  padding: var(--jiyu-space-md);
  border-radius: var(--jiyu-radius-sm);
  background: var(--jiyu-color-surface-soft);
}
.markdown-body :deep(code) {
  font-family: ui-monospace, SFMono-Regular, Consolas, monospace;
}
.markdown-body :deep(a) {
  color: var(--jiyu-color-primary);
}
.markdown-body :deep(img) {
  display: block;
  max-width: 100%;
  height: auto;
  margin: var(--jiyu-space-md) 0;
  border-radius: var(--jiyu-radius-sm);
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
