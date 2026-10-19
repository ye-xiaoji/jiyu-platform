<script setup lang="ts">
import { ref, watch } from "vue";
import { ElMessage } from "element-plus";
import { ApiError, toggleFavorite, toggleLike } from "@jiyu/api-client";
import type { FavoriteTargetType, LikeTargetType } from "@jiyu/shared";
import { useRoute, useRouter } from "vue-router";
import { useAuthStore } from "../stores/auth";

const props = withDefaults(
  defineProps<{
    targetType: LikeTargetType | FavoriteTargetType;
    targetId: number;
    like?: boolean;
    likeCount?: number;
    favorite?: boolean;
    favoriteCount?: number;
    showLike?: boolean;
    showFavorite?: boolean;
  }>(),
  {
    like: false,
    likeCount: 0,
    favorite: false,
    favoriteCount: 0,
    showLike: true,
    showFavorite: true,
  },
);
const emit = defineEmits<{ (event: "favorite-change", favorited: boolean): void }>();

const router = useRouter();
const route = useRoute();
const auth = useAuthStore();
const liked = ref(props.like);
const likeCount = ref(props.likeCount);
const favorited = ref(props.favorite);
const favoriteCount = ref(props.favoriteCount);
const busy = ref(false);

watch(
  () => [props.like, props.likeCount, props.favorite, props.favoriteCount],
  ([nextLike, nextLikeCount, nextFavorite, nextFavoriteCount]) => {
    if (busy.value) return;
    liked.value = Boolean(nextLike);
    likeCount.value = Number(nextLikeCount);
    favorited.value = Boolean(nextFavorite);
    favoriteCount.value = Number(nextFavoriteCount);
  },
);

async function requireLogin() {
  if (auth.isAuthenticated) return true;
  ElMessage.info("请先登录后进行互动");
  await router.push({ path: "/login", query: { redirect: route.fullPath } });
  return false;
}

async function handleLike() {
  if (!(await requireLogin()) || busy.value) return;
  busy.value = true;
  try {
    const response = await toggleLike(props.targetType as LikeTargetType, props.targetId);
    liked.value = response.data.liked;
    likeCount.value = response.data.likeCount;
  } catch (cause) {
    ElMessage.error(cause instanceof ApiError ? cause.message : "点赞失败，请重试");
  } finally {
    busy.value = false;
  }
}

async function handleFavorite() {
  if (!(await requireLogin()) || busy.value) return;
  busy.value = true;
  try {
    const response = await toggleFavorite(props.targetType as FavoriteTargetType, props.targetId);
    favorited.value = response.data.favorited;
    favoriteCount.value = response.data.favoriteCount;
    emit("favorite-change", favorited.value);
  } catch (cause) {
    ElMessage.error(cause instanceof ApiError ? cause.message : "收藏失败，请重试");
  } finally {
    busy.value = false;
  }
}
</script>

<template>
  <div v-if="showLike || showFavorite" class="toggle-actions" :aria-busy="busy">
    <button
      v-if="showLike"
      class="toggle-button"
      :class="{ active: liked }"
      type="button"
      :disabled="busy"
      :aria-pressed="liked"
      :aria-label="liked ? '取消点赞' : '点赞'"
      @click="handleLike"
    >
      <span aria-hidden="true">♥</span><span v-if="likeCount > 0">{{ likeCount }}</span>
    </button>
    <button
      v-if="showFavorite"
      class="toggle-button"
      :class="{ active: favorited }"
      type="button"
      :disabled="busy"
      :aria-pressed="favorited"
      :aria-label="favorited ? '取消收藏' : '收藏'"
      @click="handleFavorite"
    >
      <span aria-hidden="true">☆</span><span v-if="favoriteCount > 0">{{ favoriteCount }}</span>
    </button>
  </div>
</template>

<style scoped>
.toggle-actions {
  display: inline-flex;
  align-items: center;
  gap: var(--jiyu-space-xs);
}
.toggle-button {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  min-width: var(--jiyu-control-height);
  min-height: var(--jiyu-control-height);
  justify-content: center;
  padding: 6px 10px;
  border: 1px solid transparent;
  border-radius: var(--jiyu-radius-pill);
  color: var(--jiyu-color-muted);
  background: transparent;
  cursor: pointer;
  font: inherit;
  font-size: var(--jiyu-font-body);
  line-height: 1;
  transition:
    color 160ms ease,
    background 160ms ease,
    border-color 160ms ease;
}
.toggle-button:hover:not(:disabled) {
  border-color: var(--jiyu-color-border-strong);
  color: var(--jiyu-color-primary);
  background: var(--jiyu-color-surface-soft);
}
.toggle-button.active {
  color: var(--jiyu-color-primary);
  background: var(--jiyu-color-surface-soft);
}
.toggle-button:disabled {
  cursor: wait;
  opacity: 0.55;
}
@media (prefers-reduced-motion: reduce) {
  .toggle-button {
    transition: none;
  }
}
</style>
