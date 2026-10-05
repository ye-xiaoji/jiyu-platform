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
  grid-template-columns: 170px minmax(0, 1fr);
  gap: var(--jiyu-space-md);
  align-items: center;
  padding: var(--jiyu-space-md);
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-card);
  color: inherit;
  background: var(--jiyu-color-surface);
  text-decoration: none;
  transition:
    border-color var(--jiyu-motion-duration-ease) var(--jiyu-motion-ease-out),
    transform var(--jiyu-motion-duration-ease) var(--jiyu-motion-ease-out);
}
.article-card:hover {
  border-color: var(--jiyu-color-primary);
  transform: translateY(-2px);
}
.article-cover {
  position: relative;
  display: grid;
  min-height: 106px;
  place-items: center;
  overflow: hidden;
  border-radius: var(--jiyu-radius-sm);
  background: var(--jiyu-color-surface-soft);
}
.article-cover img {
  position: relative;
  z-index: 1;
  width: 100%;
  height: 100%;
  min-height: 106px;
  object-fit: cover;
}
.media-fallback {
  position: absolute;
  inset: 0;
  display: grid;
  place-items: center;
  color: var(--jiyu-color-primary);
  font-size: var(--jiyu-font-label);
  letter-spacing: var(--jiyu-letter-label);
}
.article-copy {
  display: grid;
  min-width: 0;
  gap: var(--jiyu-space-xs);
}
.category {
  color: var(--jiyu-color-primary);
  font-size: var(--jiyu-font-label);
  font-weight: var(--jiyu-font-weight-title);
}
.article-copy h3 {
  display: -webkit-box;
  overflow: hidden;
  margin: 0;
  color: var(--jiyu-color-primary-deep);
  font-size: var(--jiyu-font-title);
  line-height: var(--jiyu-line-title);
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
}
.article-copy p {
  display: -webkit-box;
  overflow: hidden;
  margin: 0;
  color: var(--jiyu-color-muted);
  line-height: var(--jiyu-line-body);
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
}
.article-meta {
  display: flex;
  flex-wrap: wrap;
  gap: var(--jiyu-space-sm);
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
}
@media (max-width: 560px) {
  .article-card {
    grid-template-columns: 1fr;
  }
  .article-cover {
    min-height: 180px;
  }
  .article-cover img {
    min-height: 180px;
  }
}
</style>
