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
  (value) => {
    category.value = categories.some(([key]) => key === value)
      ? (value as ArticleCategory)
      : undefined;
    void load(1);
  },
);
</script>
<template>
  <main class="forum-page">
    <SiteHeader bordered />
    <section class="forum-shell">
      <div class="forum-hero">
        <div class="hero-copy">
          <span class="forum-label">技术论坛</span>
          <h1>把经验写下来，<em>给后来者一盏灯。</em></h1>
          <p>从硬件选型到算法调试，沉淀可以复用的机器人知识。</p>
        </div>
      </div>
      <CommunityTabs />
      <div class="forum-toolbar">
        <div class="forum-heading">
          <h2>
            {{ category ? ARTICLE_CATEGORY_TEXT[category] : "全部文章"
            }}<span class="result-count">{{ articles.total }} 篇</span>
          </h2>
          <p>项目笔记、开发经验与技术讨论，在这里持续汇集。</p>
        </div>
        <div class="toolbar-actions">
          <el-input
            v-model="search"
            class="forum-search"
            clearable
            placeholder="搜索本页文章"
            aria-label="搜索本页文章的标题、摘要或领域"
          >
            <template #prefix>
              <svg viewBox="0 0 24 24" aria-hidden="true">
                <circle cx="10.8" cy="10.8" r="6.8" />
                <path d="m16 16 4.5 4.5" />
              </svg>
            </template>
          </el-input>
          <el-button class="publish-button" type="primary" @click="publish"
            >写一篇文章
            <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M12 5v14M5 12h14" /></svg
          ></el-button>
        </div>
      </div>
      <div class="category-tabs" role="tablist" aria-label="文章分类">
        <button
          type="button"
          role="tab"
          :aria-selected="!category"
          :class="{ active: !category }"
          @click="choose()"
        >
          <span>全部</span></button
        ><button
          v-for="[value, label] in categories"
          :key="value"
          type="button"
          role="tab"
          :aria-selected="category === value"
          :class="{ active: category === value }"
          @click="choose(value)"
        >
          <span>{{ label }}</span>
        </button>
      </div>
      <p class="search-scope">
        搜索仅作用于本页已加载文章<span v-if="search.trim()">
          · 找到 {{ filteredArticles.length }} 篇</span
        >
      </p>
      <div class="article-results" :class="{ 'is-refreshing': refreshing }" :aria-busy="refreshing">
        <div
          v-if="initialLoading"
          class="article-list article-skeleton-list"
          aria-label="文章加载中"
        >
          <div v-for="index in 6" :key="index" class="article-skeleton-card">
            <div class="skeleton-cover" />
            <div class="skeleton-line wide" />
            <div class="skeleton-line" />
            <div class="skeleton-line short" />
          </div>
        </div>
        <div v-else-if="error" class="state">
          <h2>{{ error }}</h2>
          <el-button type="primary" @click="load()">重新加载</el-button>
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
            :data-category="article.category"
          >
            <div class="article-cover">
              <div class="cover-fallback" aria-hidden="true">
                <svg viewBox="0 0 48 48">
                  <path
                    d="M10 8h21l7 7v25H10zM30 8v9h8M17 25l-4 4 4 4m14-8 4 4-4 4m-5-10-4 12"
                  /></svg
                ><strong>{{ ARTICLE_CATEGORY_TEXT[article.category] }}</strong
                ><span>机域 · 技术笔记</span>
              </div>
              <img
                v-if="safeCover(article)"
                :src="safeCover(article) || undefined"
                alt=""
                loading="lazy"
                @error="($event.target as HTMLImageElement).hidden = true"
              />
              <span class="category">{{ ARTICLE_CATEGORY_TEXT[article.category] }}</span>
            </div>
            <div class="article-copy">
              <div class="card-meta-top">
                <span>{{ author(article) }}</span
                ><span>{{ date(article.createdAt) }}</span>
              </div>
              <h3>
                <RouterLink class="article-link" :to="`/articles/${article.id}`">{{
                  article.title
                }}</RouterLink>
              </h3>
              <p>{{ article.summary || "这篇文章还没有摘要，进入详情阅读全文。" }}</p>
              <div class="card-footer">
                <RouterLink
                  v-if="article.isOwner"
                  class="edit-link"
                  :to="`/articles/${article.id}/edit`"
                  @click.stop
                >
                  编辑文章
                </RouterLink>
                <span v-else class="read-link"
                  >阅读全文
                  <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M6 18 18 6M6 6h12v12" /></svg
                ></span>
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
            </div>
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
  background: var(--jiyu-color-surface-soft);
  color: var(--jiyu-color-primary-deep);
}
.forum-shell {
  width: min(calc(100% - 48px), 1280px);
  margin: 0 auto;
  padding: 48px 0 80px;
}
.forum-hero {
  padding: 8px 0 36px;
}
.forum-label {
  color: var(--jiyu-color-primary);
  font-size: 1rem;
  font-weight: 700;
}
h1 {
  margin: 12px 0 16px;
  font-size: clamp(1.8rem, 3.1vw, 2.7rem);
  line-height: 1.4;
  letter-spacing: -0.025em;
  text-wrap: balance;
}
h1 em {
  color: var(--jiyu-color-primary);
  font-style: normal;
}
.hero-copy > p,
.forum-heading > p {
  margin: 0;
  color: var(--jiyu-color-muted);
  line-height: 1.7;
}
.forum-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
  margin: 36px 0 22px;
}
.forum-heading h2 {
  display: flex;
  align-items: center;
  gap: 12px;
  margin: 0 0 6px;
  font-size: 1.6rem;
  letter-spacing: -0.02em;
}
.result-count {
  color: var(--jiyu-color-muted);
  font-size: 0.8rem;
  font-weight: 400;
  white-space: nowrap;
  font-variant-numeric: tabular-nums;
}
.forum-heading > p {
  font-size: 0.875rem;
}
.toolbar-actions {
  display: flex;
  align-items: center;
  gap: 12px;
}
.forum-search {
  width: 260px;
}
.forum-search :deep(.el-input__wrapper) {
  min-height: 44px;
  padding-inline: 14px;
  border-radius: 10px;
  background: var(--jiyu-color-surface);
}
.forum-search svg,
.publish-button svg,
.read-link svg {
  width: 18px;
  height: 18px;
  fill: none;
  stroke: currentColor;
  stroke-width: 1.7;
  stroke-linecap: round;
  stroke-linejoin: round;
}
.publish-button {
  min-height: 44px;
  padding-inline: 18px;
  border-radius: 10px;
}
.publish-button svg {
  margin-left: 8px;
}
.category-tabs {
  display: flex;
  gap: 4px;
  flex-wrap: wrap;
  width: fit-content;
  max-width: 100%;
  padding: 5px;
  border-radius: 12px;
  background: color-mix(in srgb, var(--jiyu-color-border) 55%, var(--jiyu-color-surface-soft));
}
.category-tabs button {
  min-height: 44px;
  padding: 8px 20px;
  border: 0;
  border-radius: 8px;
  color: var(--jiyu-color-muted);
  background: transparent;
  cursor: pointer;
  font: inherit;
  font-size: 0.9rem;
  transition:
    color 160ms ease,
    background 160ms ease;
}
.category-tabs button:hover {
  color: var(--jiyu-color-primary);
}
.category-tabs button.active {
  color: var(--jiyu-color-primary-deep);
  background: var(--jiyu-color-surface);
  font-weight: 700;
  box-shadow: 0 2px 5px rgb(23 50 77 / 6%);
}
.search-scope {
  margin: 12px 0 24px;
  color: var(--jiyu-color-muted);
  font-size: 0.75rem;
}
.article-results {
  position: relative;
  min-height: 400px;
}
.article-results.is-refreshing {
  opacity: 0.6;
  cursor: wait;
}
.article-results.is-refreshing > * {
  pointer-events: none;
}
.article-list {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 26px 22px;
}
.article-card {
  position: relative;
  display: flex;
  flex-direction: column;
  min-width: 0;
  overflow: hidden;
  border: 1px solid var(--jiyu-color-border);
  border-radius: 14px;
  background: var(--jiyu-color-surface);
  transition: border-color 180ms ease;
}
.article-card:hover {
  border-color: var(--jiyu-color-primary);
}
.article-cover {
  position: relative;
  aspect-ratio: 16 / 9;
  overflow: hidden;
  color: var(--jiyu-color-primary-deep);
  background: color-mix(in srgb, var(--jiyu-color-cyan) 20%, var(--jiyu-color-surface-soft));
}
.article-card:is(
    [data-category="ROS_ROS2"],
    [data-category="SOFTWARE"],
    [data-category="CONTROL_MOTION"]
  )
  .article-cover {
  background: color-mix(in srgb, var(--jiyu-color-primary) 13%, var(--jiyu-color-surface-soft));
}
.article-card:is(
    [data-category="COMPUTER_VISION"],
    [data-category="ALGORITHM"],
    [data-category="PROJECT_SHOWCASE"]
  )
  .article-cover {
  background: #eae8f4;
}
.article-cover img {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.cover-fallback {
  display: flex;
  height: 100%;
  align-items: center;
  justify-content: center;
  flex-direction: column;
  gap: 8px;
}
.cover-fallback svg {
  width: 44px;
  height: 44px;
  fill: none;
  stroke: currentColor;
  stroke-width: 1.3;
  stroke-linecap: round;
  stroke-linejoin: round;
  opacity: 0.7;
}
.cover-fallback strong {
  font-size: 1.3rem;
  letter-spacing: 0.06em;
}
.cover-fallback > span {
  color: var(--jiyu-color-muted);
  font-size: 0.75rem;
}
.category {
  position: absolute;
  top: 14px;
  left: 14px;
  z-index: 1;
  padding: 5px 10px;
  border-radius: 5px;
  color: var(--jiyu-color-primary-deep);
  background: var(--jiyu-color-surface);
  font-size: 0.75rem;
  font-weight: 700;
}
.article-copy {
  display: flex;
  flex-direction: column;
  flex: 1;
  padding: 22px 22px 12px;
}
.card-meta-top {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  color: var(--jiyu-color-muted);
  font-size: 0.75rem;
}
.card-meta-top > span {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.card-meta-top > span:last-child {
  flex-shrink: 0;
}
.article-card h3 {
  margin: 12px 0 10px;
  font-size: 1.125rem;
  line-height: 1.55;
  overflow-wrap: anywhere;
}
.article-link {
  display: -webkit-box;
  overflow: hidden;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
  color: inherit;
  text-decoration: none;
}
.article-link::after {
  position: absolute;
  inset: 0;
  content: "";
}
.article-link:focus-visible {
  outline: none;
}
.article-card:has(.article-link:focus-visible) {
  outline: 2px solid var(--jiyu-color-primary);
  outline-offset: 3px;
}
.article-card h3:hover {
  color: var(--jiyu-color-primary);
}
.article-copy > p {
  display: -webkit-box;
  overflow: hidden;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
  margin: 0 0 20px;
  color: var(--jiyu-color-muted);
  font-size: 0.875rem;
  line-height: 1.8;
}
.card-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  margin-top: auto;
  padding-top: 8px;
  border-top: 1px solid var(--jiyu-color-border);
}
.read-link,
.edit-link {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  color: var(--jiyu-color-primary);
  font-size: 0.8rem;
  text-decoration: none;
  white-space: nowrap;
}
.edit-link,
.card-footer :deep(.toggle-actions) {
  position: relative;
  z-index: 2;
}
.edit-link {
  min-height: 44px;
}
.card-footer :deep(.toggle-button) {
  min-width: 36px;
  padding-inline: 6px;
  font-size: 0.875rem;
}
.pagination {
  justify-content: center;
  margin-top: 40px;
}
.state {
  padding: 64px 24px;
  text-align: center;
  background: var(--jiyu-color-surface);
  border-radius: 14px;
}
.state p {
  color: var(--jiyu-color-muted);
}
.article-skeleton-card {
  min-height: 370px;
  border-radius: 14px;
  background: var(--jiyu-color-surface);
  overflow: hidden;
}
.skeleton-cover {
  aspect-ratio: 16/9;
  background: var(--jiyu-color-border);
}
.skeleton-line {
  width: 70%;
  height: 14px;
  margin: 22px;
  border-radius: 4px;
  background: var(--jiyu-color-surface-soft);
}
.skeleton-line.wide {
  width: 85%;
}
.skeleton-line.short {
  width: 45%;
}
.forum-page :is(button, a, input):focus-visible {
  outline: 2px solid var(--jiyu-color-primary);
  outline-offset: 3px;
}
@media (max-width: 1100px) {
  .forum-toolbar {
    align-items: flex-start;
    flex-direction: column;
    gap: 18px;
  }
  .toolbar-actions {
    width: 100%;
  }
  .forum-search {
    width: auto;
    flex: 1;
  }
  .article-list {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
@media (max-width: 600px) {
  .forum-shell {
    width: calc(100% - 32px);
    padding-top: 28px;
    padding-bottom: 48px;
  }
  .forum-hero {
    padding-bottom: 24px;
  }
  h1 em {
    display: block;
  }
  .forum-toolbar {
    margin-top: 28px;
  }
  .toolbar-actions {
    flex-wrap: wrap;
    gap: 10px;
  }
  .forum-search {
    min-width: 0;
  }
  .publish-button {
    padding-inline: 12px;
  }
  .category-tabs {
    flex-wrap: nowrap;
    width: 100%;
    overflow-x: auto;
  }
  .category-tabs button {
    flex-shrink: 0;
    padding-inline: 16px;
  }
  .article-list {
    grid-template-columns: 1fr;
    gap: 22px;
  }
  .article-copy {
    padding: 20px 20px 10px;
  }
  .article-card h3 {
    font-size: 1.15rem;
  }
}
@media (prefers-reduced-motion: reduce) {
  .article-card,
  .category-tabs button {
    transition: none;
  }
}
</style>
