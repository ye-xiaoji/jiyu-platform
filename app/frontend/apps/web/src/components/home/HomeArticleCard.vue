<script setup lang="ts">
import { computed } from "vue";
import { ARTICLE_CATEGORY_TEXT, type ArticleView } from "@jiyu/shared";
import { safeMediaUrl } from "../../utils/media";

const props = defineProps<{ article: ArticleView }>();
const coverSrc = computed(() => safeMediaUrl(props.article.coverUrl));

function authorName(article: ArticleView) {
  return article.author.nickname || article.author.username;
}
</script>

<template>
  <RouterLink class="article-card" :to="`/articles/${article.id}`">
    <div class="article-cover">
      <span class="media-fallback" aria-hidden="true">FORUM</span
      ><img
        v-if="coverSrc"
        :src="coverSrc"
        :alt="article.title"
        loading="lazy"
        @error="($event.target as HTMLImageElement).style.display = 'none'"
      />
    </div>
    <div class="article-copy">
      <span class="category">{{ ARTICLE_CATEGORY_TEXT[article.category] }}</span>
      <h3>{{ article.title }}</h3>
      <p>{{ article.summary || "进入文章阅读完整内容。" }}</p>
      <div class="article-meta">
        <span>{{ authorName(article) }}</span
        ><span>{{ article.likeCount }} 赞</span>
      </div>
    </div>
  </RouterLink>
</template>

<style scoped>
.article-card {
  display: grid;
  min-width: 0;
  grid-template-columns: 5rem minmax(0, 1fr);
  gap: 1rem;
  align-items: center;
  padding: 1.5rem 0;
  border-bottom: 1px solid var(--jiyu-color-border-strong);
  color: inherit;
  text-decoration: none;
  transition: background 0.2s;
}
.article-card:hover {
  background: var(--jiyu-color-surface-soft);
}
.article-cover {
  position: relative;
  display: grid;
  aspect-ratio: 1;
  place-items: center;
  overflow: hidden;
  border-radius: var(--jiyu-radius-sm);
  background: var(--jiyu-color-surface-soft);
}
.article-cover img {
  position: relative;
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.media-fallback {
  position: absolute;
  color: var(--jiyu-color-primary);
  font-size: 0.75rem;
}
.article-copy {
  display: grid;
  min-width: 0;
  gap: 0.4rem;
}
.category {
  color: var(--jiyu-color-primary);
  font-size: 0.875rem;
  font-weight: 600;
}
.article-copy h3 {
  display: -webkit-box;
  overflow: hidden;
  margin: 0;
  color: var(--jiyu-color-primary-deep);
  font-size: 1.125rem;
  line-height: 1.5;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
}
.article-copy p {
  display: -webkit-box;
  overflow: hidden;
  margin: 0;
  color: var(--jiyu-color-muted);
  font-size: 0.9375rem;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
}
.article-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 0.75rem;
  color: var(--jiyu-color-muted);
  font-size: 0.875rem;
}
@media (min-width: 640px) {
  .article-card {
    grid-template-columns: 11rem minmax(0, 1fr);
    gap: 1.75rem;
    padding: 1.75rem 0;
  }
  .article-cover {
    aspect-ratio: 16 / 10;
  }
  .article-copy h3 {
    font-size: 1.25rem;
  }
}
</style>
