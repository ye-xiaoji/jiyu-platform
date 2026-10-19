<script setup lang="ts">
import { computed, onMounted, ref, watch } from "vue";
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
import { safeMediaUrl } from "../../utils/media";
const route = useRoute();
const router = useRouter();
const auth = useAuthStore();
const category = ref<ArticleCategory>();
const search = ref("");
const articles = ref<PageResult<ArticleView>>({ items: [], page: 1, size: 12, total: 0 });
const initialLoading = ref(true);
const refreshing = ref(false);
const error = ref("");
let articleRequestSeq = 0;
let hasLoadedArticles = false;
const categories = Object.entries(ARTICLE_CATEGORY_TEXT) as [ArticleCategory, string][];
const filteredArticles = computed(() => {
  const keyword = search.value.trim().toLowerCase();
  if (!keyword) return articles.value.items;
  return articles.value.items.filter((article) =>
    `${article.title} ${article.summary || ""} ${ARTICLE_CATEGORY_TEXT[article.category]}`
      .toLowerCase()
      .includes(keyword),
  );
});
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
async function load(page = 1) {
  const requestSeq = ++articleRequestSeq;
  const isInitialLoad = !hasLoadedArticles;
  if (isInitialLoad) initialLoading.value = true;
  else refreshing.value = true;
  error.value = "";
  try {
    const response = await listArticles(page, 12, category.value);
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

function handlePageChange(page: number) {
  void load(page);
}

function safeCover(article: ArticleView) {
  return safeMediaUrl(article.coverUrl);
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
watch(
  () => route.query.category,
  () => load(1),
);
</script>
<template>
  <main class="forum-page">
    <SiteHeader bordered />
    <section class="forum-shell">
      <div class="hero">
        <div>
          <p class="kicker"><span class="signal-dot" aria-hidden="true" />TECHNICAL FORUM</p>
          <h1>把经验写下来，给后来者一盏灯。</h1>
          <p>从硬件选型到算法调试，沉淀可以复用的机器人知识。</p>
        </div>
        <div class="hero-action">
          <span class="hero-note">READ · BUILD · SHARE</span>
          <el-button type="primary" @click="publish"
            >写一篇文章 <span aria-hidden="true">→</span></el-button
          >
        </div>
      </div>
      <CommunityTabs />
      <div class="forum-heading">
        <div>
          <p class="section-kicker">KNOWLEDGE INDEX</p>
          <h2>技术文章</h2>
        </div>
        <span class="result-count">{{ articles.total }} 篇文章</span>
      </div>
      <div class="forum-tools">
        <el-input
          v-model="search"
          class="forum-search"
          clearable
          placeholder="搜索本页标题、摘要或领域"
        >
          <template #prefix>
            <svg viewBox="0 0 24 24" aria-hidden="true">
              <circle cx="10.8" cy="10.8" r="6.8" />
              <path d="m16 16 4.5 4.5" />
            </svg>
          </template>
        </el-input>
        <span class="forum-search-note">搜索仅作用于本页已加载文章</span>
      </div>
      <div class="filters">
        <button type="button" :class="{ active: !category }" @click="choose()">全部</button
        ><button
          v-for="[value, label] in categories"
          :key="value"
          type="button"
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
        <div v-else-if="!filteredArticles.length" class="state">
          <h2>当前页没有匹配文章</h2>
          <p>清除搜索或切换领域，也可以进入下一页继续查找。</p>
          <el-button @click="search = ''">清除搜索</el-button>
        </div>
        <div v-else class="article-list">
          <article
            v-for="article in filteredArticles"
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
            <div class="article-cover">
              <span class="cover-fallback">文章封面不可用</span>
              <img
                v-if="safeCover(article)"
                :src="safeCover(article) || undefined"
                :alt="article.title"
                loading="lazy"
                @error="($event.target as HTMLImageElement).hidden = true"
              />
            </div>
            <span class="arrow">→</span>
          </article>
        </div>
        <el-pagination
          v-if="!initialLoading && articles.total > articles.size"
          class="pagination"
          background
          layout="prev, pager, next"
          :current-page="articles.page"
          :page-size="articles.size"
          :total="articles.total"
          @current-change="handlePageChange"
        />
      </div>
    </section>
  </main>
</template>
<style scoped>
.forum-page {
  min-height: 100vh;
  background: var(--jiyu-background-page);
}
.forum-shell {
  width: min(calc(100% - 2 * var(--jiyu-space-lg)), 1120px);
  margin: 0 auto;
  padding: 56px 0 80px;
}
.hero {
  position: relative;
  isolation: isolate;
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: var(--jiyu-space-lg);
  min-height: 276px;
  margin-bottom: 24px;
  padding: 40px 44px;
  overflow: hidden;
  border: 1px solid color-mix(in srgb, var(--jiyu-color-primary) 25%, transparent);
  border-radius: var(--jiyu-radius-lg);
  color: var(--jiyu-color-on-dark);
  background:
    radial-gradient(
      circle at 86% 22%,
      color-mix(in srgb, var(--jiyu-color-cyan) 30%, transparent),
      transparent 28%
    ),
    var(--jiyu-background-dark-panel);
  box-shadow: 0 18px 42px color-mix(in srgb, var(--jiyu-color-primary-deep) 22%, transparent);
}
.hero::before,
.hero::after {
  position: absolute;
  z-index: -1;
  border: 1px solid color-mix(in srgb, var(--jiyu-color-cyan) 25%, transparent);
  border-radius: 50%;
  content: "";
  pointer-events: none;
}
.hero::before {
  width: 360px;
  height: 360px;
  right: -110px;
  top: -190px;
  box-shadow:
    0 0 0 30px color-mix(in srgb, var(--jiyu-color-cyan) 7%, transparent),
    0 0 0 62px color-mix(in srgb, var(--jiyu-color-cyan) 5%, transparent);
}
.hero::after {
  width: 18px;
  height: 18px;
  right: 34%;
  bottom: 26px;
  border-color: var(--jiyu-color-cyan);
  box-shadow: 0 0 22px color-mix(in srgb, var(--jiyu-color-cyan) 80%, transparent);
}
.kicker {
  display: flex;
  align-items: center;
  gap: 10px;
  margin: 0;
  color: var(--jiyu-color-cyan);
  font-size: var(--jiyu-font-label);
  font-weight: var(--jiyu-font-weight-headline);
  letter-spacing: var(--jiyu-letter-label);
}
.signal-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: var(--jiyu-color-cyan);
  box-shadow:
    0 0 0 5px color-mix(in srgb, var(--jiyu-color-cyan) 14%, transparent),
    0 0 16px var(--jiyu-color-cyan);
}
h1 {
  max-width: 720px;
  margin: var(--jiyu-space-sm) 0;
  color: var(--jiyu-color-on-dark);
  font-size: clamp(2.2rem, 5vw, 4rem);
  line-height: 1.08;
  letter-spacing: -0.045em;
}
.hero p:last-child {
  margin: 0;
  color: var(--jiyu-color-on-dark-muted);
  font-size: 1rem;
}
.hero-action {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 14px;
  flex: 0 0 auto;
}
.hero-note {
  color: color-mix(in srgb, var(--jiyu-color-on-dark-muted) 75%, var(--jiyu-color-cyan));
  font-size: 0.72rem;
  font-weight: 700;
  letter-spacing: 0.14em;
}
.hero :deep(.el-button) {
  min-height: 48px;
  padding: 0 20px;
  border: 0;
  border-radius: var(--jiyu-radius-pill);
  color: var(--jiyu-color-primary-deep);
  background: var(--jiyu-color-cyan);
  box-shadow: 0 10px 24px color-mix(in srgb, var(--jiyu-color-cyan) 24%, transparent);
  font-weight: 700;
}
.hero :deep(.el-button:hover) {
  color: var(--jiyu-color-primary-deep);
  background: color-mix(in srgb, var(--jiyu-color-cyan) 82%, white);
  transform: translateY(-1px);
}
.forum-heading {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: var(--jiyu-space-md);
  margin: 30px 0 16px;
}
.section-kicker {
  margin: 0 0 4px;
  color: var(--jiyu-color-primary);
  font-size: 0.7rem;
  font-weight: 800;
  letter-spacing: 0.13em;
}
.forum-heading h2 {
  margin: 0;
  color: var(--jiyu-color-primary-deep);
  font-size: clamp(1.55rem, 3vw, 2.1rem);
  letter-spacing: -0.03em;
}
.result-count {
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
}
.forum-tools {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--jiyu-space-md);
  margin-bottom: 10px;
  padding: 8px 12px;
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-md);
  background: color-mix(in srgb, var(--jiyu-color-surface) 75%, transparent);
}
.forum-search {
  max-width: 560px;
}
.forum-search :deep(.el-input__wrapper) {
  min-height: 44px;
  padding-left: 12px;
  border-radius: var(--jiyu-radius-sm);
  background: var(--jiyu-color-surface);
  box-shadow: 0 0 0 1px var(--jiyu-color-border) inset;
}
.forum-search :deep(.el-input__wrapper.is-focus) {
  box-shadow:
    0 0 0 1px var(--jiyu-color-primary) inset,
    0 0 0 4px color-mix(in srgb, var(--jiyu-color-primary) 12%, transparent);
}
.forum-search :deep(svg) {
  width: 18px;
  height: 18px;
  fill: none;
  stroke: var(--jiyu-color-primary);
  stroke-linecap: round;
  stroke-width: 1.8;
}
.forum-search-note {
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
  white-space: nowrap;
}
.filters {
  display: flex;
  flex-wrap: wrap;
  gap: 3px;
  width: fit-content;
  max-width: 100%;
  margin-bottom: 24px;
  padding: 4px;
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-pill);
  background: var(--jiyu-color-surface-soft);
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
  min-height: 150px;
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
  min-height: 38px;
  padding: 6px 13px;
  border: 1px solid transparent;
  border-radius: var(--jiyu-radius-pill);
  color: var(--jiyu-color-muted);
  background: transparent;
  cursor: pointer;
  font: inherit;
}
.filters button.active,
.filters button:hover {
  border-color: transparent;
  color: var(--jiyu-color-primary-deep);
  background: var(--jiyu-color-surface);
  box-shadow: 0 2px 8px color-mix(in srgb, var(--jiyu-color-primary-deep) 10%, transparent);
}
.article-list {
  display: grid;
  gap: var(--jiyu-space-md);
}
.article-card {
  position: relative;
  isolation: isolate;
  display: flex;
  align-items: center;
  gap: var(--jiyu-space-lg);
  min-height: 190px;
  padding: var(--jiyu-space-lg);
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-md);
  background: linear-gradient(
    120deg,
    var(--jiyu-color-surface) 0%,
    color-mix(in srgb, var(--jiyu-color-surface-soft) 40%, var(--jiyu-color-surface)) 100%
  );
  cursor: pointer;
  transition:
    border-color 0.2s ease,
    transform 0.2s ease,
    box-shadow 0.2s ease;
}
.article-card::before {
  position: absolute;
  inset: 0 18% auto 0;
  z-index: -1;
  height: 2px;
  border-radius: var(--jiyu-radius-pill);
  background: linear-gradient(
    90deg,
    var(--jiyu-color-cyan),
    var(--jiyu-color-primary),
    transparent
  );
  content: "";
  opacity: 0.65;
}
.article-card:hover {
  border-color: var(--jiyu-color-primary);
  box-shadow: 0 14px 28px color-mix(in srgb, var(--jiyu-color-primary-deep) 10%, transparent);
  transform: translateY(-3px);
}
.article-copy {
  min-width: 0;
  flex: 1;
}
.category {
  display: inline-flex;
  padding: 4px 9px;
  border: 1px solid color-mix(in srgb, var(--jiyu-color-primary) 22%, transparent);
  border-radius: var(--jiyu-radius-pill);
  color: var(--jiyu-color-primary-deep);
  background: color-mix(in srgb, var(--jiyu-color-primary) 8%, transparent);
  font-size: var(--jiyu-font-label);
  font-weight: var(--jiyu-font-weight-title);
}
.article-card h2 {
  margin: 12px 0 8px;
  color: var(--jiyu-color-primary-deep);
  font-size: clamp(1.15rem, 2.1vw, 1.45rem);
}
.article-card p {
  margin: 0;
  color: var(--jiyu-color-muted);
  display: -webkit-box;
  overflow: hidden;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
  text-overflow: ellipsis;
  line-height: 1.65;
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
.article-cover {
  position: relative;
  display: grid;
  width: 190px;
  aspect-ratio: 16 / 10;
  flex: 0 0 auto;
  place-items: center;
  overflow: hidden;
  border: 1px solid color-mix(in srgb, var(--jiyu-color-primary) 20%, var(--jiyu-color-border));
  border-radius: var(--jiyu-radius-md);
  color: var(--jiyu-color-muted);
  background:
    radial-gradient(
      circle at 20% 20%,
      color-mix(in srgb, var(--jiyu-color-cyan) 34%, transparent),
      transparent 32%
    ),
    linear-gradient(
      145deg,
      color-mix(in srgb, var(--jiyu-color-primary) 13%, var(--jiyu-color-surface-soft)),
      var(--jiyu-color-surface-soft)
    );
  font-size: var(--jiyu-font-label);
}
.article-cover img {
  position: absolute;
  inset: 0;
  z-index: 1;
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.cover-fallback {
  padding: var(--jiyu-space-sm);
  color: color-mix(in srgb, var(--jiyu-color-primary-deep) 68%, var(--jiyu-color-muted));
  font-weight: 600;
  text-align: center;
}
.pagination {
  justify-content: center;
  margin-top: var(--jiyu-space-xl);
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
@media (max-width: 700px) {
  .forum-shell {
    width: min(calc(100% - 2 * var(--jiyu-space-md)), 1000px);
    padding-top: var(--jiyu-space-lg);
    padding-bottom: 48px;
  }
  .hero {
    min-height: 0;
    padding: 28px 24px;
  }
  .hero,
  .forum-tools {
    align-items: stretch;
    flex-direction: column;
  }
  .hero-action {
    align-items: stretch;
  }
  .hero-note {
    display: none;
  }
  .hero :deep(.el-button) {
    width: 100%;
  }
  .forum-heading {
    align-items: flex-start;
    flex-direction: column;
    margin-top: 24px;
  }
  .forum-tools {
    align-items: stretch;
  }
  .forum-search {
    max-width: none;
  }
  .forum-search-note {
    padding: 0 3px 3px;
    white-space: normal;
  }
  .filters {
    width: 100%;
    border-radius: var(--jiyu-radius-md);
  }
  .filters button {
    flex: 1 1 auto;
  }
  .article-card {
    align-items: stretch;
    flex-direction: column;
    gap: 16px;
    min-height: 0;
  }
  .article-cover {
    width: 100%;
    aspect-ratio: 16 / 7;
  }
}
@media (prefers-reduced-motion: reduce) {
  .article-card,
  .hero :deep(.el-button) {
    transition: none;
  }
}
</style>
