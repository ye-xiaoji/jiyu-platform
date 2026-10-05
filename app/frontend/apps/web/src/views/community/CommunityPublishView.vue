<script setup lang="ts">
import { computed, onMounted, ref } from "vue";
import { ElMessage } from "element-plus";
import { ApiError, createPost, getPost, updatePost, uploadMedia } from "@jiyu/api-client";
import { POST_TYPE_TEXT, type PostType } from "@jiyu/shared";
import SiteHeader from "../../components/SiteHeader.vue";
import { safeMediaUrl } from "../../utils/media";
import { useRoute, useRouter } from "vue-router";

const route = useRoute();
const router = useRouter();
const postId = computed(() => Number(route.params.id));
const isEdit = computed(() => Number.isInteger(postId.value) && postId.value > 0);
const backPath = computed(() => (isEdit.value ? `/posts/${postId.value}` : "/community"));
const pageTitle = computed(() => (isEdit.value ? "编辑动态" : "发布动态"));
const type = ref<PostType>("DEVLOG");
const text = ref("");
const images = ref<string[]>([]);
const videoUrl = ref("");
const imageFileInput = ref<HTMLInputElement>();
const videoFileInput = ref<HTMLInputElement>();
const uploading = ref(false);
const saving = ref(false);
const initialLoading = ref(isEdit.value);
const loadError = ref("");

async function uploadImages(event: Event) {
  const files = Array.from((event.target as HTMLInputElement).files ?? []);
  if (!files.length) return;
  if (files.length + images.value.length > 9 || videoUrl.value) {
    ElMessage.warning("最多上传 9 张图片，且不能同时上传视频");
    return;
  }
  uploading.value = true;
  try {
    for (const file of files) images.value.push((await uploadMedia(file)).data.url);
  } catch (cause) {
    ElMessage.error(cause instanceof ApiError ? cause.message : "图片上传失败，请重试");
  } finally {
    uploading.value = false;
    (event.target as HTMLInputElement).value = "";
  }
}

async function uploadVideo(event: Event) {
  const file = (event.target as HTMLInputElement).files?.[0];
  if (!file) return;
  if (images.value.length) {
    ElMessage.warning("图片和视频不能同时添加");
    return;
  }
  uploading.value = true;
  try {
    videoUrl.value = (await uploadMedia(file)).data.url;
  } catch (cause) {
    ElMessage.error(cause instanceof ApiError ? cause.message : "视频上传失败，请重试");
  } finally {
    uploading.value = false;
    (event.target as HTMLInputElement).value = "";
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
    const post = (
      isEdit.value ? await updatePost(postId.value, payload) : await createPost(payload)
    ).data;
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
        <div class="editor-layout">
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
              >图片 <span class="hint">最多 9 张，与视频二选一</span>
              <input
                ref="imageFileInput"
                hidden
                type="file"
                accept="image/*"
                multiple
                @change="uploadImages"
              />
              <el-button
                native-type="button"
                :loading="uploading"
                :disabled="Boolean(videoUrl)"
                @click="imageFileInput?.click()"
                >选择图片</el-button
              >
              <div class="url-chips">
                <span v-for="(image, index) in images" :key="image" class="media-chip">
                  <span class="media-thumb-fallback">图片预览不可用</span>
                  <img
                    v-if="safeMediaUrl(image)"
                    :src="safeMediaUrl(image) || undefined"
                    alt="图片预览"
                    loading="lazy"
                  />
                  <button type="button" @click="removeImage(index)">×</button>
                </span>
              </div></label
            ><label
              >视频 <span class="hint">最多 1 个，不能与图片同时添加</span
              ><input
                ref="videoFileInput"
                hidden
                type="file"
                accept="video/mp4,video/webm"
                @change="uploadVideo"
              /><el-button
                native-type="button"
                :loading="uploading"
                :disabled="images.length > 0"
                @click="videoFileInput?.click()"
                >选择视频</el-button
              ><video
                v-if="safeMediaUrl(videoUrl)"
                :src="safeMediaUrl(videoUrl) || undefined"
                controls
                preload="metadata"
                class="video-preview"
              /><button v-if="videoUrl" type="button" class="remove-media" @click="videoUrl = ''">
                移除视频
              </button></label
            >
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
          <aside class="publish-aside">
            <p class="kicker">VISIBILITY &amp; PERMISSION</p>
            <h2>发布边界</h2>
            <ul>
              <li>动态发布后进入公开社区列表。</li>
              <li>只有作者可以编辑、删除或切换求助状态。</li>
              <li>图片最多 9 张，视频最多 1 个，两者不可混用。</li>
              <li>媒体预览只使用后端上传接口返回的 URL。</li>
            </ul>
          </aside>
        </div>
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
.editor-layout {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 280px;
  gap: var(--jiyu-space-lg);
  align-items: start;
}
.editor-panel,
.publish-aside {
  padding: var(--jiyu-space-xl);
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-lg);
  background: var(--jiyu-color-surface);
  box-shadow: 0 18px 50px rgb(23 50 77 / 5%);
}
.editor-panel {
  display: grid;
  gap: var(--jiyu-space-lg);
}
.publish-aside {
  position: sticky;
  top: var(--jiyu-space-xl);
}
.publish-aside h2 {
  margin: var(--jiyu-space-xs) 0 var(--jiyu-space-md);
  color: var(--jiyu-color-primary-deep);
  font-size: var(--jiyu-font-headline);
}
.publish-aside ul {
  display: grid;
  gap: var(--jiyu-space-sm);
  margin: 0;
  padding-left: 1.2em;
  color: var(--jiyu-color-muted);
  line-height: var(--jiyu-line-body);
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
.media-chip {
  position: relative;
  display: inline-flex;
  align-items: center;
  gap: var(--jiyu-space-xs);
}
.media-chip img {
  width: 56px;
  height: 56px;
  object-fit: cover;
  border-radius: var(--jiyu-radius-sm);
}
.media-thumb-fallback {
  position: absolute;
  inset: 0;
  display: grid;
  width: 56px;
  height: 56px;
  place-items: center;
  color: var(--jiyu-color-muted);
  font-size: 9px;
  text-align: center;
}
.video-preview {
  display: block;
  width: min(100%, 420px);
  max-height: 240px;
  margin-top: var(--jiyu-space-sm);
  border-radius: var(--jiyu-radius-sm);
  background: #111;
}
.remove-media {
  width: fit-content;
  border: 0;
  color: var(--jiyu-color-danger);
  background: transparent;
  cursor: pointer;
}
.url-chips button {
  border: 0;
  background: transparent;
  cursor: pointer;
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
@media (max-width: 820px) {
  .editor-layout {
    grid-template-columns: 1fr;
  }
  .publish-aside {
    position: static;
  }
}
@media (max-width: 600px) {
  .editor-panel,
  .publish-aside {
    padding: var(--jiyu-space-lg);
  }
}
</style>
