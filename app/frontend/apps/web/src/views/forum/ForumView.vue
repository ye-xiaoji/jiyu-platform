<script setup lang="ts">
import { onMounted, ref, watch } from "vue";
import { useRoute, useRouter } from "vue-router";
import { ElMessage } from "element-plus";
import { ApiError, listArticles } from "@jiyu/api-client";
import {
  ARTICLE_CATEGORY_TEXT,
  type ArticleCategory,
  type ArticleView,
  type PageResult,
} from "@jiyu/shared";
import CommunityTabs from "../../components/CommunityTabs.vue";
import SiteHeader from "../../components/SiteHeader.vue";
import { useAuthStore } from "../../stores/auth";
import ToggleActions from "../../components/ToggleActions.vue";
const route = useRoute();
const router = useRouter();
const auth = useAuthStore();
const category = ref<ArticleCategory>();
const articles = ref<PageResult<ArticleView>>({ items: [], page: 1, size: 12, total: 0 });
const initialLoading = ref(true);
const refreshing = ref(false);
const error = ref("");
let articleRequestSeq = 0;
let hasLoadedArticles = false;
const categories = Object.entries(ARTICLE_CATEGORY_TEXT) as [ArticleCategory, string][];
function author(a: ArticleView) {
  return a.author.nickname || a.author.username;
}
function date(v: string) {
  return new Date(v).toLocaleDateString("zh-CN", {
    year: "numeric",
    month: "short",
    day: "numeric",
  });
}
async function load() {
  const requestSeq = ++articleRequestSeq;
  const isInitialLoad = !hasLoadedArticles;
  if (isInitialLoad) initialLoading.value = true;
  else refreshing.value = true;
  error.value = "";
  try {
    const response = await listArticles(1, 12, category.value);
    if (requestSeq !== articleRequestSeq) return;
    articles.value = response.data;
    hasLoadedArticles = true;
  } catch (cause) {
    if (requestSeq !== articleRequestSeq) return;
    if (isInitialLoad) {
      error.value = cause instanceof ApiError ? cause.message : "文章加载失败，请重试";
      ElMessage.error(error.value);
    } else {
      ElMessage.error(cause instanceof ApiError ? cause.message : "文章刷新失败，请重试");
    }
  } finally {
    if (requestSeq === articleRequestSeq) {
      initialLoading.value = false;
      refreshing.value = false;
    }
  }
}
function choose(value?: ArticleCategory) {
  category.value = value;
  void router.replace({ query: value ? { category: value } : undefined });
}
async function publish() {
  if (!auth.isAuthenticated) {
    ElMessage.info("登录后即可写文章");
    await router.push({ path: "/login", query: { redirect: "/forum/publish" } });
    return;
  }
  await router.push("/forum/publish");
}
onMounted(() => {
  const value = String(route.query.category);
  if (categories.some(([key]) => key === value)) category.value = value as ArticleCategory;
  load();
});
watch(() => route.query.category, load);
</script>
<template>
  <main class="forum-page">
    <SiteHeader bordered />
    <section class="forum-shell">
      <div class="hero">
        <div>
          <p class="kicker">TECHNICAL FORUM</p>
          <h1>把经验写下来，给后来者一盏灯。</h1>
          <p>从硬件选型到算法调试，沉淀可以复用的机器人知识。</p>
        </div>
        <el-button type="primary" @click="publish">写一篇文章</el-button>
      </div>
      <CommunityTabs />
      <div class="filters">
        <button :class="{ active: !category }" @click="choose()">全部</button
        ><button
          v-for="[value, label] in categories"
          :key="value"
          :class="{ active: category === value }"
          @click="choose(value)"
        >
          {{ label }}
        </button>
      </div>
      <div class="article-results" :class="{ 'is-refreshing': refreshing }" :aria-busy="refreshing">
        <div
          v-if="initialLoading"
          class="article-list article-skeleton-list"
          aria-label="文章加载中"
        >
          <div v-for="index in 5" :key="index" class="article-skeleton-card">
            <div class="skeleton-line wide" />
            <div class="skeleton-line" />
            <div class="skeleton-line short" />
          </div>
        </div>
        <div v-else-if="error" class="state">
          <h2>{{ error }}</h2>
          <el-button type="primary" @click="load">重新加载</el-button>
        </div>
        <div v-else-if="!articles.items.length" class="state">
          <h2>还没有文章</h2>
          <p>写下你的第一个项目复盘或技术笔记。</p>
          <el-button type="primary" @click="publish">开始写作</el-button>
        </div>
        <div v-else class="article-list">
          <article
            v-for="article in articles.items"
            :key="article.id"
            class="article-card"
            @click="router.push(`/articles/${article.id}`)"
          >
            <div class="article-copy">
              <span class="category">{{ ARTICLE_CATEGORY_TEXT[article.category] }}</span>
              <h2>{{ article.title }}</h2>
              <p>{{ article.summary || "这篇文章还没有摘要，进入详情阅读全文。" }}</p>
              <div class="meta">
                {{ author(article) }} · {{ date(article.createdAt)
                }}<RouterLink
                  v-if="article.isOwner"
                  class="edit-link"
                  :to="`/articles/${article.id}/edit`"
                  @click.stop
                >
                  编辑
                </RouterLink>
              </div>
              <ToggleActions
                target-type="ARTICLE"
                :target-id="article.id"
                :like="article.isLiked"
                :like-count="article.likeCount"
                :favorite="article.isFavorited"
                :favorite-count="article.favoriteCount"
                @click.stop
              />
            </div>
            <img v-if="article.coverUrl" :src="article.coverUrl" :alt="article.title" loading="lazy" /><span
              class="arrow"
              >→</span
            >
          </article>
        </div>
      </div>
    </section>
  </main>
</template>
<style scoped>
.forum-page {
  min-height: 100vh;
  background: var(--jiyu-color-bg);
}
.forum-shell {
  width: min(calc(100% - 2 * var(--jiyu-space-lg)), 1000px);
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
h1 {
  max-width: 720px;
  margin: var(--jiyu-space-sm) 0;
  color: var(--jiyu-color-primary-deep);
  font-size: var(--jiyu-font-display);
  line-height: var(--jiyu-line-display);
  letter-spacing: var(--jiyu-letter-display);
}
.hero p:last-child {
  margin: 0;
  color: var(--jiyu-color-muted);
}
.filters {
  display: flex;
  flex-wrap: wrap;
  gap: var(--jiyu-space-xs);
  margin-bottom: var(--jiyu-space-xl);
}
.article-results {
  position: relative;
  min-height: 560px;
}
.article-results.is-refreshing::after {
  position: absolute;
  inset: 0;
  z-index: 1;
  background: color-mix(in srgb, var(--jiyu-color-surface) 58%, transparent);
  content: "";
  cursor: wait;
}
.article-results.is-refreshing > * {
  opacity: 0.58;
  pointer-events: none;
}
.article-skeleton-list {
  min-height: 560px;
}
.article-skeleton-card {
  min-height: 92px;
  padding: var(--jiyu-space-lg);
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-md);
  background: var(--jiyu-color-surface);
}
.article-skeleton-card .skeleton-line {
  width: 44%;
  height: 14px;
  margin-bottom: var(--jiyu-space-md);
  border-radius: var(--jiyu-radius-xs);
  background: var(--jiyu-color-border);
}
.article-skeleton-card .skeleton-line.wide {
  width: 68%;
}
.article-skeleton-card .skeleton-line.short {
  width: 26%;
  margin-bottom: 0;
}
.filters button {
  padding: var(--jiyu-space-xs) var(--jiyu-space-sm);
  border: 1px solid transparent;
  border-radius: var(--jiyu-radius-pill);
  color: var(--jiyu-color-muted);
  background: transparent;
  cursor: pointer;
  font: inherit;
}
.filters button.active,
.filters button:hover {
  border-color: var(--jiyu-color-primary);
  color: var(--jiyu-color-primary-deep);
  background: var(--jiyu-color-surface-soft);
}
.article-list {
  display: grid;
  gap: var(--jiyu-space-md);
}
.article-card {
  display: flex;
  align-items: center;
  gap: var(--jiyu-space-lg);
  padding: var(--jiyu-space-lg);
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-md);
  background: var(--jiyu-color-surface);
  cursor: pointer;
  transition:
    border-color 0.2s ease,
    transform 0.2s ease;
}
.article-card:hover {
  border-color: var(--jiyu-color-primary);
  transform: translateY(-1px);
}
.article-copy {
  min-width: 0;
  flex: 1;
}
.category {
  color: var(--jiyu-color-primary);
  font-size: var(--jiyu-font-label);
  font-weight: var(--jiyu-font-weight-title);
}
.article-card h2 {
  margin: var(--jiyu-space-sm) 0;
  color: var(--jiyu-color-primary-deep);
}
.article-card p {
  margin: 0;
  color: var(--jiyu-color-muted);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.meta {
  display: flex;
  gap: var(--jiyu-space-sm);
  margin-top: var(--jiyu-space-md);
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
}
.meta a {
  border: 0;
  color: var(--jiyu-color-primary);
  background: transparent;
  cursor: pointer;
  font: inherit;
  text-decoration: none;
}
.article-card img {
  width: 120px;
  height: 84px;
  object-fit: cover;
  border-radius: var(--jiyu-radius-sm);
}
.arrow {
  color: var(--jiyu-color-primary);
  font-size: var(--jiyu-font-headline);
}
.state {
  padding: var(--jiyu-space-section);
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
@media (max-width: 640px) {
  .forum-shell {
    padding-top: var(--jiyu-space-xl);
  }
  .hero {
    align-items: start;
    flex-direction: column;
  }
  .article-card img {
    display: none;
  }
}
</style>
