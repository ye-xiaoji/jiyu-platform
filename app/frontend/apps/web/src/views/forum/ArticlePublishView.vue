<script setup lang="ts">
import { ref } from "vue";
import { ElMessage } from "element-plus";
import { ApiError, createArticle } from "@jiyu/api-client";
import { ARTICLE_CATEGORY_TEXT, type ArticleCategory } from "@jiyu/shared";
import SiteHeader from "../../components/SiteHeader.vue";
import { useRouter } from "vue-router";
const router = useRouter();
const category = ref<ArticleCategory>("HARDWARE");
const title = ref("");
const summary = ref("");
const coverUrl = ref("");
const content = ref("");
const saving = ref(false);
async function submit() {
  if (!title.value.trim() || !content.value.trim() || saving.value) return;
  saving.value = true;
  try {
    const article = (
      await createArticle({
        category: category.value,
        title: title.value.trim(),
        summary: summary.value.trim() || undefined,
        coverUrl: coverUrl.value.trim() || undefined,
        content: content.value.trim(),
      })
    ).data;
    ElMessage.success("文章已发布");
    await router.push(`/articles/${article.id}`);
  } catch (cause) {
    ElMessage.error(cause instanceof ApiError ? cause.message : "发布失败，请重试");
  } finally {
    saving.value = false;
  }
}
</script>
<template>
  <main class="editor-page">
    <SiteHeader bordered />
    <section class="editor-shell">
      <RouterLink class="back" to="/forum">← 返回技术论坛</RouterLink>
      <div class="heading">
        <p class="kicker">PUBLISH AN ARTICLE</p>
        <h1>写一篇文章</h1>
        <p>把一次完整的思考留在这里，正文支持纯文本多行。</p>
      </div>
      <form class="editor-panel" @submit.prevent="submit">
        <label
          >文章分类<el-select v-model="category"
            ><el-option
              v-for="(label, value) in ARTICLE_CATEGORY_TEXT"
              :key="value"
              :label="label"
              :value="value" /></el-select></label
        ><label
          >标题<el-input
            v-model="title"
            maxlength="64"
            show-word-limit
            placeholder="例如：让 ROS2 节点稳定运行的三个实践" /></label
        ><label
          >摘要 <span class="hint">可选</span
          ><el-input
            v-model="summary"
            maxlength="200"
            show-word-limit
            type="textarea"
            :rows="3"
            placeholder="用一两句话说明文章解决了什么问题。" /></label
        ><label
          >封面 URL <span class="hint">可选，不提供上传</span
          ><el-input v-model="coverUrl" placeholder="https://…" /></label
        ><label
          >正文<el-input
            v-model="content"
            type="textarea"
            :rows="16"
            placeholder="从背景、过程到结论，写下可以复用的经验…"
        /></label>
        <div class="actions">
          <el-button @click="router.push('/forum')">取消</el-button
          ><el-button
            type="primary"
            native-type="submit"
            :loading="saving"
            :disabled="!title.trim() || !content.trim()"
            >发布文章</el-button
          >
        </div>
      </form>
    </section>
  </main>
</template>
<style scoped>
.editor-page {
  min-height: 100vh;
  background: var(--jiyu-color-bg);
}
.editor-shell {
  width: min(calc(100% - 2 * var(--jiyu-space-lg)), 760px);
  margin: 0 auto;
  padding: var(--jiyu-space-xl) 0 var(--jiyu-space-section);
}
.back {
  color: var(--jiyu-color-primary);
  text-decoration: none;
}
.heading {
  margin: var(--jiyu-space-xl) 0;
}
.kicker {
  margin: 0;
  color: var(--jiyu-color-primary);
  font-size: var(--jiyu-font-label);
  font-weight: var(--jiyu-font-weight-headline);
  letter-spacing: var(--jiyu-letter-label);
}
h1 {
  margin: var(--jiyu-space-sm) 0;
  color: var(--jiyu-color-primary-deep);
  font-size: var(--jiyu-font-display);
}
.heading p:last-child {
  margin: 0;
  color: var(--jiyu-color-muted);
}
.editor-panel {
  display: grid;
  gap: var(--jiyu-space-lg);
  padding: var(--jiyu-space-xl);
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-md);
  background: var(--jiyu-color-surface);
}
label {
  display: grid;
  gap: var(--jiyu-space-sm);
  color: var(--jiyu-color-primary-deep);
  font-weight: var(--jiyu-font-weight-title);
}
.hint {
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
  font-weight: var(--jiyu-font-weight-regular);
}
.actions {
  display: flex;
  justify-content: flex-end;
  gap: var(--jiyu-space-sm);
}
</style>
