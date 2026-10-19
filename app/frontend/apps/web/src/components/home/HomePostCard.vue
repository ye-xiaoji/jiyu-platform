<script setup lang="ts">
import { computed } from "vue";
import { HELP_STATUS_TEXT, POST_TYPE_TEXT, type PostView } from "@jiyu/shared";
import { safeMediaUrl } from "../../utils/media";

const props = defineProps<{ post: PostView }>();
const imageSources = computed(() =>
  props.post.images
    .map(safeMediaUrl)
    .filter((value): value is string => Boolean(value))
    .slice(0, 3),
);

function authorName(post: PostView) {
  return post.author.nickname || post.author.username;
}

function formatDate(value: string) {
  return new Date(value).toLocaleDateString("zh-CN", { month: "short", day: "numeric" });
}
</script>

<template>
  <RouterLink class="post-card" :to="`/posts/${post.id}`">
    <div v-if="imageSources.length" class="post-media">
      <span class="media-fallback" aria-hidden="true">COMMUNITY</span>
      <img
        v-for="image in imageSources"
        :key="image"
        :src="image"
        :alt="post.text"
        loading="lazy"
        @error="($event.target as HTMLImageElement).style.display = 'none'"
      />
    </div>
    <div class="post-copy">
      <div class="chip-row">
        <span class="type-chip">{{ POST_TYPE_TEXT[post.type] }}</span
        ><span v-if="post.helpStatus" class="help-chip">{{
          HELP_STATUS_TEXT[post.helpStatus]
        }}</span>
      </div>
      <p>{{ post.text }}</p>
      <div class="post-meta">
        <span>{{ authorName(post) }}</span
        ><span>{{ formatDate(post.createdAt) }}</span
        ><span>{{ post.likeCount }} 赞</span>
      </div>
    </div>
  </RouterLink>
</template>

<style scoped>
.post-card {
  display: flex;
  flex-direction: column;
  min-height: 15rem;
  min-width: 0;
  gap: var(--jiyu-space-md);
  overflow: hidden;
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-card);
  color: inherit;
  background: var(--jiyu-color-surface);
  text-decoration: none;
  transition:
    border-color var(--jiyu-motion-duration-ease) var(--jiyu-motion-ease-out),
    transform var(--jiyu-motion-duration-ease) var(--jiyu-motion-ease-out);
}
.post-card:hover {
  border-color: var(--jiyu-color-primary);
  transform: translateY(-2px);
}
.post-media {
  position: relative;
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(0, 1fr));
  gap: 2px;
  height: 12rem;
  overflow: hidden;
  background: var(--jiyu-color-surface-soft);
}
.post-media img {
  position: relative;
  z-index: 1;
  width: 100%;
  height: 100%;
  min-height: 0;
  object-fit: cover;
  background: transparent;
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
.post-copy {
  display: grid;
  gap: var(--jiyu-space-sm);
  flex: 1;
  align-content: start;
  padding: 1.5rem;
}
.chip-row {
  display: flex;
  align-items: center;
  gap: var(--jiyu-space-xs);
}
.type-chip,
.help-chip {
  padding: 3px var(--jiyu-space-xs);
  border-radius: var(--jiyu-radius-pill);
  font-size: var(--jiyu-font-label);
}
.type-chip {
  color: var(--jiyu-color-primary);
  background: var(--jiyu-color-surface-soft);
}
.help-chip {
  color: var(--jiyu-color-primary-deep);
  background: var(--jiyu-color-mint);
}
.post-media + .post-copy {
  padding-top: 0.5rem;
}
.post-copy p {
  min-height: 3.3rem;
  display: -webkit-box;
  overflow: hidden;
  margin: 0;
  color: var(--jiyu-color-primary-deep);
  font-weight: var(--jiyu-font-weight-title);
  line-height: var(--jiyu-line-body);
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 3;
}
.post-meta {
  display: flex;
  flex-wrap: wrap;
  gap: var(--jiyu-space-xs) var(--jiyu-space-sm);
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
  margin-top: 0.75rem;
  padding-top: 1rem;
  border-top: 1px solid var(--jiyu-color-border);
}
</style>
