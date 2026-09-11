<script setup lang="ts">
import { computed, onMounted, ref } from "vue";
import { ElMessage } from "element-plus";
import { ApiError, createPost, getPost, updatePost } from "@jiyu/api-client";
import { POST_TYPE_TEXT, type PostType } from "@jiyu/shared";
import SiteHeader from "../../components/SiteHeader.vue";
import { useRoute, useRouter } from "vue-router";

const route = useRoute();
const router = useRouter();
const postId = computed(() => Number(route.params.id));
const isEdit = computed(() => Number.isInteger(postId.value) && postId.value > 0);
const backPath = computed(() => (isEdit.value ? `/posts/${postId.value}` : "/community"));
const pageTitle = computed(() => (isEdit.value ? "编辑动态" : "发布动态"));
const type = ref<PostType>("DEVLOG");
const text = ref("");
const imageInput = ref("");
const images = ref<string[]>([]);
const videoUrl = ref("");
const saving = ref(false);
const initialLoading = ref(isEdit.value);
const loadError = ref("");

function addImage() {
  const value = imageInput.value.trim();
  if (value && images.value.length < 9) {
    images.value.push(value);
    imageInput.value = "";
  }
}

function removeImage(index: number) {
  images.value.splice(index, 1);
}

async function load() {
  if (!isEdit.value) return;
  try {
    const post = (await getPost(postId.value)).data;
    if (!post.isOwner) {
      ElMessage.error("只能编辑本人发布的动态");
      await router.replace(`/posts/${post.id}`);
      return;
    }
    type.value = post.type;
    text.value = post.text;
    images.value = [...post.images];
    videoUrl.value = post.videoUrl || "";
  } catch (cause) {
    loadError.value = cause instanceof ApiError ? cause.message : "动态加载失败，请重试";
  } finally {
    initialLoading.value = false;
  }
}

async function submit() {
  if (!text.value.trim() || saving.value || (images.value.length && videoUrl.value.trim())) return;
  saving.value = true;
  try {
    const payload = {
      type: type.value,
      text: text.value.trim(),
      images: images.value,
      videoUrl: videoUrl.value.trim() || undefined,
    };
    const post = (isEdit.value ? await updatePost(postId.value, payload) : await createPost(payload))
      .data;
    ElMessage.success(isEdit.value ? "动态已保存" : "动态已发布");
    await router.push(`/posts/${post.id}`);
  } catch (cause) {
    ElMessage.error(cause instanceof ApiError ? cause.message : "保存失败，请重试");
  } finally {
    saving.value = false;
  }
}

onMounted(load);
</script>
<template>
  <main class="editor-page">
    <SiteHeader bordered />
    <section class="editor-shell">
      <RouterLink class="back" :to="backPath">← 返回动态广场</RouterLink>
      <div v-if="initialLoading" class="state">正在加载动态…</div>
      <div v-else-if="loadError" class="state">
        <h2>{{ loadError }}</h2>
        <el-button type="primary" @click="load">重新加载</el-button>
      </div>
      <template v-else>
        <div class="heading">
          <p class="kicker">SHARE A MOMENT</p>
          <h1>{{ pageTitle }}</h1>
          <p>把调试现场、项目进展或一个值得讨论的问题写下来。</p>
        </div>
        <form class="editor-panel" @submit.prevent="submit">
          <label
            >动态类型
            <div class="type-options">
              <button
                v-for="(label, value) in POST_TYPE_TEXT"
                :key="value"
                type="button"
                :class="{ active: type === value }"
                @click="type = value as PostType"
              >
                {{ label }}
              </button>
            </div></label
          ><label
            >正文<el-input
              v-model="text"
              type="textarea"
              :rows="8"
              maxlength="500"
              show-word-limit
              placeholder="今天在机器人开发中有什么新发现？" /></label
          ><label
            >图片 URL <span class="hint">可添加最多 9 张，与视频二选一</span>
            <div class="input-line">
              <el-input
                v-model="imageInput"
                placeholder="https://…"
                @keyup.enter.prevent="addImage"
              /><el-button type="button" @click="addImage">添加</el-button>
            </div>
            <div class="url-chips">
              <span v-for="(image, index) in images" :key="image"
                >{{ image }} <button type="button" @click="removeImage(index)">×</button></span
              >
            </div></label
          ><label
            >视频 URL <span class="hint">填写视频后不能添加图片</span
            ><el-input v-model="videoUrl" placeholder="https://…" :disabled="images.length > 0"
          /></label>
          <p v-if="images.length && videoUrl.trim()" class="error">图片和视频不能同时添加。</p>
          <div class="actions">
            <el-button @click="router.push(backPath)">取消</el-button
            ><el-button
              type="primary"
              native-type="submit"
              :loading="saving"
              :disabled="!text.trim() || Boolean(images.length && videoUrl.trim())"
              >{{ isEdit ? "保存动态" : "发布动态" }}</el-button
            >
          </div>
        </form>
      </template>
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
.type-options {
  display: flex;
  flex-wrap: wrap;
  gap: var(--jiyu-space-sm);
}
.type-options button,
.url-chips span {
  padding: var(--jiyu-space-sm) var(--jiyu-space-md);
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-pill);
  background: var(--jiyu-color-surface);
  cursor: pointer;
  font: inherit;
}
.type-options button.active {
  border-color: var(--jiyu-color-primary);
  color: var(--jiyu-color-primary-deep);
  background: var(--jiyu-color-surface-soft);
}
.hint {
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
  font-weight: var(--jiyu-font-weight-regular);
}
.input-line {
  display: flex;
  gap: var(--jiyu-space-sm);
}
.input-line .el-input {
  flex: 1;
}
.url-chips {
  display: flex;
  flex-wrap: wrap;
  gap: var(--jiyu-space-xs);
}
.url-chips span {
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
  font-weight: var(--jiyu-font-weight-regular);
}
.url-chips button {
  border: 0;
  background: transparent;
  cursor: pointer;
}
.error {
  margin: 0;
  color: var(--jiyu-color-danger);
}
.actions {
  display: flex;
  justify-content: flex-end;
  gap: var(--jiyu-space-sm);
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
@media (max-width: 600px) {
  .editor-panel {
    padding: var(--jiyu-space-lg);
  }
  .input-line {
    align-items: stretch;
    flex-direction: column;
  }
}
</style>
