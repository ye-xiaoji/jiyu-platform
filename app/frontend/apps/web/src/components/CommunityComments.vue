<script setup lang="ts">
import { computed, onMounted, ref } from "vue";
import { useRoute, useRouter } from "vue-router";
import { ElMessage, ElMessageBox } from "element-plus";
import { ApiError, createComment, deleteComment, listComments } from "@jiyu/api-client";
import type { CommentTargetType, CommentView, PageResult } from "@jiyu/shared";
import { useAuthStore } from "../stores/auth";

const props = defineProps<{ targetType: CommentTargetType; targetId: number }>();
const auth = useAuthStore();
const router = useRouter();
const route = useRoute();
const comments = ref<PageResult<CommentView>>({ items: [], page: 1, size: 20, total: 0 });
const content = ref("");
const replyTo = ref<CommentView>();
const loading = ref(true);
const loadingMore = ref(false);
const sending = ref(false);
const error = ref("");
const loadMoreError = ref("");
const hasMore = computed(() => comments.value.items.length < comments.value.total);

const topComments = computed(() => comments.value.items.filter((comment) => !comment.parentId));
const replies = (id: number) => comments.value.items.filter((comment) => comment.parentId === id);

function authorName(comment: CommentView) {
  return comment.author.nickname || comment.author.username;
}

function formatDate(value: string) {
  return new Date(value).toLocaleString("zh-CN", { dateStyle: "medium", timeStyle: "short" });
}

async function loadComments(reset = true) {
  if (reset) {
    loading.value = true;
    error.value = "";
  } else {
    loadingMore.value = true;
    loadMoreError.value = "";
  }
  try {
    const page = reset ? 1 : comments.value.page + 1;
    const response = await listComments(
      props.targetType,
      props.targetId,
      page,
      comments.value.size,
    );
    comments.value = reset
      ? response.data
      : { ...response.data, items: [...comments.value.items, ...response.data.items] };
  } catch (cause) {
    const message = cause instanceof ApiError ? cause.message : "评论加载失败，请重试";
    if (reset) {
      error.value = message;
      ElMessage.error(message);
    } else {
      loadMoreError.value = message;
    }
  } finally {
    loading.value = false;
    loadingMore.value = false;
  }
}

async function loadMore() {
  if (!loadingMore.value && hasMore.value) await loadComments(false);
}

async function requireLogin() {
  if (auth.isAuthenticated) return true;
  ElMessage.info("请先登录后发表评论");
  await router.push({ path: "/login", query: { redirect: route.fullPath } });
  return false;
}

function startReply(comment: CommentView) {
  replyTo.value = comment;
  content.value = `@${authorName(comment)} `;
}

async function send() {
  if (!(await requireLogin()) || !content.value.trim() || sending.value) return;
  sending.value = true;
  try {
    await createComment({
      targetType: props.targetType,
      targetId: props.targetId,
      parentId: replyTo.value?.id,
      content: content.value.trim(),
    });
    content.value = "";
    replyTo.value = undefined;
    await loadComments();
  } catch (cause) {
    const message = cause instanceof ApiError ? cause.message : "评论发布失败，请重试";
    error.value = message;
    ElMessage.error(message);
  } finally {
    sending.value = false;
  }
}

async function remove(comment: CommentView) {
  try {
    await ElMessageBox.confirm("删除后不可恢复，确认删除这条评论吗？", "删除评论", {
      confirmButtonText: "确认删除",
      cancelButtonText: "取消",
      type: "warning",
    });
    await deleteComment(comment.id);
    await loadComments();
  } catch (cause) {
    if (cause !== "cancel" && cause !== "close") {
      ElMessage.error(cause instanceof ApiError ? cause.message : "评论删除失败，请重试");
    }
  }
}

onMounted(loadComments);
</script>

<template>
  <section class="comments-section" aria-label="评论区">
    <div class="section-heading">
      <h2>评论</h2>
      <span>{{ comments.total }} 条交流</span>
    </div>
    <div class="comment-composer">
      <p v-if="replyTo" class="replying">
        正在回复 {{ replyTo.author.nickname || replyTo.author.username }}
        <button
          @click="
            replyTo = undefined;
            content = '';
          "
        >
          取消回复
        </button>
      </p>
      <el-input
        v-model="content"
        type="textarea"
        :rows="3"
        maxlength="500"
        show-word-limit
        :placeholder="auth.isAuthenticated ? '分享你的看法，或回答一个技术问题…' : '登录后参与评论'"
        @focus="requireLogin"
      />
      <div class="composer-footer">
        <span>保持友善，认真交流</span
        ><el-button
          type="primary"
          :loading="sending"
          :disabled="!auth.isAuthenticated || !content.trim()"
          @click="send"
          >发表评论</el-button
        >
      </div>
    </div>
    <div v-if="loading" class="comment-state">正在加载评论…</div>
    <div v-else-if="error && !comments.items.length" class="comment-state comment-state--error">
      <p>{{ error }}</p>
      <el-button size="small" @click="loadComments()">重新加载</el-button>
    </div>
    <div v-else-if="!comments.items.length" class="comment-state">
      还没有评论，来留下第一条交流吧。
    </div>
    <div v-else class="comment-list">
      <article v-for="comment in topComments" :key="comment.id" class="comment-item">
        <div class="comment-meta">
          <strong>{{ authorName(comment) }}</strong
          ><time>{{ formatDate(comment.createdAt) }}</time>
        </div>
        <p>{{ comment.content }}</p>
        <div class="comment-actions">
          <button @click="startReply(comment)">回复</button
          ><button v-if="comment.isOwner" @click="remove(comment)">删除</button>
        </div>
        <div v-for="reply in replies(comment.id)" :key="reply.id" class="reply-item">
          <div class="comment-meta">
            <strong>{{ authorName(reply) }}</strong
            ><time>{{ formatDate(reply.createdAt) }}</time>
          </div>
          <p>{{ reply.content }}</p>
          <div class="comment-actions">
            <button @click="startReply(comment)">回复</button
            ><button v-if="reply.isOwner" @click="remove(reply)">删除</button>
          </div>
        </div>
      </article>
    </div>
    <div v-if="hasMore && !loading" class="load-more">
      <div v-if="loadMoreError" class="load-more-error" role="alert">
        <span>{{ loadMoreError }}</span>
        <el-button size="small" :loading="loadingMore" @click="loadMore">重试加载</el-button>
      </div>
      <el-button v-else :loading="loadingMore" @click="loadMore">加载更多评论</el-button>
    </div>
  </section>
</template>

<style scoped>
.comments-section {
  margin-top: var(--jiyu-space-section);
}
.section-heading,
.composer-footer,
.comment-meta,
.comment-actions {
  display: flex;
  align-items: center;
}
.section-heading {
  justify-content: space-between;
  margin-bottom: var(--jiyu-space-lg);
}
.section-heading h2 {
  margin: 0;
  color: var(--jiyu-color-primary-deep);
  font-size: var(--jiyu-font-headline);
}
.section-heading span,
.composer-footer span,
.comment-meta time {
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
}
.comment-composer {
  padding: var(--jiyu-space-lg);
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-md);
  background: var(--jiyu-color-surface);
}
.composer-footer {
  justify-content: space-between;
  margin-top: var(--jiyu-space-sm);
}
.replying {
  margin: 0 0 var(--jiyu-space-sm);
  color: var(--jiyu-color-primary);
}
.replying button,
.comment-actions button {
  padding: 0;
  border: 0;
  color: var(--jiyu-color-primary);
  background: transparent;
  cursor: pointer;
  font: inherit;
}
.comment-list {
  display: grid;
  gap: var(--jiyu-space-lg);
  margin-top: var(--jiyu-space-xl);
}
.comment-item {
  padding-bottom: var(--jiyu-space-lg);
  border-bottom: 1px solid var(--jiyu-color-border);
}
.comment-meta {
  gap: var(--jiyu-space-sm);
}
.comment-meta strong {
  color: var(--jiyu-color-primary-deep);
}
.comment-item p,
.reply-item p {
  margin: var(--jiyu-space-sm) 0;
  white-space: pre-wrap;
  overflow-wrap: anywhere;
}
.comment-actions {
  gap: var(--jiyu-space-md);
}
.comment-actions button:last-child {
  color: var(--jiyu-color-danger);
}
.reply-item {
  margin-top: var(--jiyu-space-md);
  padding: var(--jiyu-space-md);
  background: var(--jiyu-color-surface-soft);
}
.comment-state {
  padding: var(--jiyu-space-xl);
  color: var(--jiyu-color-muted);
  text-align: center;
}
.comment-state--error,
.comment-state p {
  color: var(--jiyu-color-danger);
}
.load-more {
  display: flex;
  justify-content: center;
  margin-top: var(--jiyu-space-lg);
}
.load-more-error {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: center;
  gap: var(--jiyu-space-sm);
  width: 100%;
  color: var(--jiyu-color-danger);
  font-size: var(--jiyu-font-label);
}
</style>
