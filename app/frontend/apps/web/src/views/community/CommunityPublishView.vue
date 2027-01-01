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
const typeNotes: Record<PostType, string> = {
  DEVLOG: "记录调试与发现",
  PROJECT: "分享阶段成果",
  TECH_DEMO: "展示技术实践",
  HELP: "一起解决问题",
};
const canSubmit = computed(
  () =>
    Boolean(text.value.trim()) &&
    !uploading.value &&
    !saving.value &&
    !(images.value.length && videoUrl.value.trim()),
);

async function uploadImages(event: Event) {
  if (uploading.value || saving.value) return;
  const files = Array.from((event.target as HTMLInputElement).files ?? []);
  if (!files.length) return;
  if (files.length + images.value.length > 9 || videoUrl.value) {
    ElMessage.warning("最多上传 9 张图片，且不能同时上传视频");
    return;
  }
  uploading.value = true;
  try {
    for (const file of files) images.value.push((await uploadMedia(file, "post")).data.url);
  } catch (cause) {
    ElMessage.error(cause instanceof ApiError ? cause.message : "图片上传失败，请重试");
  } finally {
    uploading.value = false;
    (event.target as HTMLInputElement).value = "";
  }
}

async function uploadVideo(event: Event) {
  if (uploading.value || saving.value) return;
  const file = (event.target as HTMLInputElement).files?.[0];
  if (!file) return;
  if (images.value.length) {
    ElMessage.warning("图片和视频不能同时添加");
    return;
  }
  uploading.value = true;
  try {
    videoUrl.value = (await uploadMedia(file, "post")).data.url;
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
  initialLoading.value = true;
  loadError.value = "";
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
  if (!canSubmit.value) return;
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
      <RouterLink class="back" :to="backPath">
        <svg viewBox="0 0 24 24" aria-hidden="true"><path d="m10 5-7 7 7 7M3 12h18" /></svg>
        {{ isEdit ? "返回动态详情" : "返回动态广场" }}
      </RouterLink>
      <div v-if="initialLoading" class="state" role="status">正在加载动态…</div>
      <div v-else-if="loadError" class="state" role="alert">
        <h2>{{ loadError }}</h2>
        <el-button type="primary" @click="load">重新加载</el-button>
      </div>
      <template v-else>
        <header class="heading">
          <div>
            <h1>{{ pageTitle }}<span class="title-dot" aria-hidden="true" /></h1>
            <p>把调试现场、项目进展或一个值得讨论的问题写下来。</p>
          </div>
          <span class="visibility">
            <svg viewBox="0 0 24 24" aria-hidden="true">
              <circle cx="12" cy="12" r="9" />
              <path d="M3 12h18M12 3c5 5 5 13 0 18-5-5-5-13 0-18Z" />
            </svg>
            公开社区
          </span>
        </header>
        <div class="editor-layout">
          <form class="editor-panel" @submit.prevent="submit">
            <fieldset class="type-field">
              <legend>动态类型</legend>
              <div class="type-options">
                <button
                  v-for="(label, value) in POST_TYPE_TEXT"
                  :key="value"
                  type="button"
                  :class="{ active: type === value }"
                  :aria-pressed="type === value"
                  :disabled="saving"
                  @click="type = value as PostType"
                >
                  <svg viewBox="0 0 24 24" aria-hidden="true">
                    <template v-if="value === 'DEVLOG'">
                      <path d="M7 4h12v16H5V6a2 2 0 0 1 2-2ZM9 8h6M9 12h6M9 16h4" />
                    </template>
                    <template v-else-if="value === 'PROJECT'">
                      <path d="m12 3 9 5-9 5-9-5 9-5ZM3 12l9 5 9-5M3 16l9 5 9-5" />
                    </template>
                    <template v-else-if="value === 'TECH_DEMO'">
                      <rect x="3" y="4" width="18" height="13" rx="2" />
                      <path d="M8 21h8M12 17v4m-2-13 5 3-5 3V8Z" />
                    </template>
                    <template v-else>
                      <path d="M8 9a4 4 0 1 1 6 3.5c-1.5.7-2 1.5-2 3M12 19h.01" />
                      <circle cx="12" cy="12" r="10" />
                    </template>
                  </svg>
                  <span
                    ><strong>{{ label }}</strong
                    ><small>{{ typeNotes[value as PostType] }}</small></span
                  >
                  <span v-if="type === value" class="selected-mark" aria-hidden="true"
                    ><svg viewBox="0 0 24 24"><path d="m5 12 4 4L19 6" /></svg
                  ></span>
                </button>
              </div>
            </fieldset>
            <div class="text-field">
              <div class="field-heading">
                <label for="post-text">正文</label><span>写下你的新发现</span>
              </div>
              <el-input
                id="post-text"
                v-model="text"
                type="textarea"
                :rows="8"
                maxlength="500"
                show-word-limit
                :disabled="saving"
                placeholder="今天在机器人开发中有什么新发现？"
              />
            </div>
            <section class="media-field" aria-labelledby="media-heading">
              <div class="field-heading">
                <h2 id="media-heading">添加图片或视频</h2>
                <span>选填 · 两者不可混用</span>
              </div>
              <input
                ref="imageFileInput"
                hidden
                type="file"
                accept="image/*"
                multiple
                @change="uploadImages"
              />
              <input
                ref="videoFileInput"
                hidden
                type="file"
                accept="video/mp4,video/webm"
                @change="uploadVideo"
              />
              <div class="upload-options">
                <button
                  type="button"
                  class="upload-tile"
                  :disabled="Boolean(videoUrl) || images.length >= 9 || uploading || saving"
                  @click="imageFileInput?.click()"
                >
                  <span class="upload-icon"
                    ><svg viewBox="0 0 24 24" aria-hidden="true">
                      <rect x="3" y="3" width="18" height="18" rx="3" />
                      <circle cx="8" cy="8" r="1.5" />
                      <path d="m3 17 5-5 4 4 4-6 5 7" /></svg
                  ></span>
                  <span
                    ><strong>{{ images.length ? "继续添加图片" : "选择图片" }}</strong
                    ><small>{{ images.length }} / 9 张</small></span
                  >
                  <svg class="upload-plus" viewBox="0 0 24 24" aria-hidden="true">
                    <path d="M12 5v14M5 12h14" />
                  </svg>
                </button>
                <button
                  type="button"
                  class="upload-tile video-tile"
                  :disabled="images.length > 0 || uploading || saving"
                  @click="videoFileInput?.click()"
                >
                  <span class="upload-icon"
                    ><svg viewBox="0 0 24 24" aria-hidden="true">
                      <rect x="3" y="5" width="12" height="14" rx="3" />
                      <path d="m15 10 6-4v12l-6-4" /></svg
                  ></span>
                  <span
                    ><strong>{{ videoUrl ? "替换视频" : "选择视频" }}</strong
                    ><small>最多 1 个 · MP4 / WebM</small></span
                  >
                  <svg class="upload-plus" viewBox="0 0 24 24" aria-hidden="true">
                    <path d="M12 5v14M5 12h14" />
                  </svg>
                </button>
              </div>
              <p v-if="uploading" class="upload-status" role="status">
                <span class="upload-spinner" aria-hidden="true" />正在上传，请稍候…
              </p>
              <div v-if="images.length" class="image-grid">
                <div v-for="(image, index) in images" :key="image + index" class="media-thumb">
                  <span class="media-thumb-fallback">图片预览不可用</span>
                  <img
                    v-if="safeMediaUrl(image)"
                    :src="safeMediaUrl(image) || undefined"
                    :alt="`第 ${index + 1} 张图片预览`"
                    loading="lazy"
                    @error="($event.target as HTMLImageElement).hidden = true"
                  />
                  <button
                    type="button"
                    :aria-label="`移除第 ${index + 1} 张图片`"
                    :disabled="uploading || saving"
                    @click="removeImage(index)"
                  >
                    <svg viewBox="0 0 24 24" aria-hidden="true">
                      <path d="m6 6 12 12M6 18 18 6" />
                    </svg>
                  </button>
                </div>
              </div>
              <div v-if="videoUrl" class="video-container">
                <video
                  v-if="safeMediaUrl(videoUrl)"
                  :src="safeMediaUrl(videoUrl) || undefined"
                  controls
                  preload="metadata"
                  class="video-preview"
                />
                <button
                  type="button"
                  class="remove-media"
                  :disabled="uploading || saving"
                  @click="videoUrl = ''"
                >
                  移除视频
                </button>
              </div>
            </section>
            <footer class="actions">
              <span class="publish-note">{{
                uploading ? "上传完成后即可发布" : "发布后将在动态广场展示"
              }}</span>
              <div class="action-buttons">
                <el-button native-type="button" :disabled="saving" @click="router.push(backPath)"
                  >取消</el-button
                >
                <el-button
                  type="primary"
                  native-type="submit"
                  :loading="saving"
                  :disabled="!canSubmit"
                >
                  {{ isEdit ? "保存动态" : "发布动态" }}
                  <svg v-if="!saving" viewBox="0 0 24 24" aria-hidden="true">
                    <path d="M4 12h16m-6-6 6 6-6 6" />
                  </svg>
                </el-button>
              </div>
            </footer>
          </form>
          <aside class="publish-aside">
            <div class="writing-guide">
              <svg class="guide-symbol" viewBox="0 0 32 32" aria-hidden="true">
                <path d="M16 3c1 8 5 12 13 13-8 1-12 5-13 13C15 21 11 17 3 16c8-1 12-5 13-13Z" />
                <path d="m27 2 1.2 3.8L32 7l-3.8 1.2L27 12l-1.2-3.8L22 7l3.8-1.2L27 2Z" />
              </svg>
              <h2>让交流<br />更有价值。</h2>
              <p>一点进展，一个发现，<br />都值得被看见。</p>
              <ul class="writing-tips">
                <li><strong>说清楚背景</strong><span>让大家了解你的项目与场景。</span></li>
                <li><strong>分享关键细节</strong><span>图片、现象与尝试，都能帮助交流。</span></li>
                <li><strong>留下讨论空间</strong><span>写下疑问，或下一步的计划。</span></li>
              </ul>
            </div>
            <div class="publish-info">
              <h3>
                <svg viewBox="0 0 24 24" aria-hidden="true">
                  <path d="m12 3 8 3v6c0 5-8 9-8 9s-8-4-8-9V6l8-3Z" />
                  <path d="m8 12 3 3 5-6" /></svg
                >发布说明
              </h3>
              <p>动态面向社区公开。发布后，只有你可以编辑、删除或切换求助状态。</p>
            </div>
          </aside>
        </div>
      </template>
    </section>
  </main>
</template>
<style scoped>
.editor-page {
  min-height: 100vh;
  background: var(--jiyu-background-page);
}
.editor-shell {
  width: min(calc(100% - 2 * var(--jiyu-space-md)), 1120px);
  margin: 0 auto;
  padding: var(--jiyu-space-lg) 0 var(--jiyu-space-section);
}
svg {
  width: 20px;
  height: 20px;
  flex: 0 0 auto;
  fill: none;
  stroke: currentColor;
  stroke-linecap: round;
  stroke-linejoin: round;
  stroke-width: 1.7;
}
.back {
  display: inline-flex;
  align-items: center;
  gap: var(--jiyu-space-sm);
  min-height: 44px;
  color: var(--jiyu-color-muted);
  text-decoration: none;
  transition: color var(--jiyu-motion-duration-fast);
}
.back:hover {
  color: var(--jiyu-color-primary);
}
.heading {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: var(--jiyu-space-md);
  margin: var(--jiyu-space-lg) 0;
}
h1 {
  display: flex;
  align-items: center;
  gap: 14px;
  margin: 0 0 var(--jiyu-space-sm);
  color: var(--jiyu-color-primary-deep);
  font-size: clamp(2rem, 4vw, 2.75rem);
  line-height: var(--jiyu-line-headline);
  letter-spacing: -0.03em;
}
.title-dot {
  width: 10px;
  height: 10px;
  border-radius: 50%;
  background: var(--jiyu-color-cyan);
  box-shadow: 0 0 0 5px color-mix(in srgb, var(--jiyu-color-cyan) 24%, transparent);
}
.heading p {
  margin: 0;
  color: var(--jiyu-color-muted);
}
.visibility {
  display: inline-flex;
  align-items: center;
  gap: var(--jiyu-space-xs);
  color: var(--jiyu-color-primary);
  font-size: var(--jiyu-font-label);
}
.editor-layout {
  display: grid;
  gap: var(--jiyu-space-lg);
  align-items: start;
}
.editor-panel {
  min-width: 0;
  overflow: hidden;
  border: 1px solid var(--jiyu-color-border-strong);
  border-radius: var(--jiyu-radius-lg);
  background: var(--jiyu-color-surface);
}
.type-field,
.text-field,
.media-field {
  margin: 0;
  padding: var(--jiyu-space-lg);
}
.type-field {
  min-width: 0;
  border: 0;
  padding-bottom: 0;
}
.type-field legend {
  float: left;
  padding: 0;
  margin-bottom: var(--jiyu-space-sm);
}
.type-options {
  clear: both;
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--jiyu-space-sm);
}
.type-field legend,
.field-heading label,
.field-heading h2 {
  color: var(--jiyu-color-primary-deep);
  font-size: 1rem;
  font-weight: 700;
}
.type-options button {
  position: relative;
  display: flex;
  align-items: center;
  gap: var(--jiyu-space-sm);
  min-width: 0;
  min-height: 76px;
  padding: 12px;
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-sm);
  color: var(--jiyu-color-muted);
  background: var(--jiyu-color-surface);
  cursor: pointer;
  text-align: left;
  transition:
    background var(--jiyu-motion-duration-fast),
    border-color var(--jiyu-motion-duration-fast);
}
.type-options button:hover {
  border-color: var(--jiyu-color-primary);
}
.type-options button.active {
  border-color: var(--jiyu-color-primary);
  color: var(--jiyu-color-primary-deep);
  background: var(--jiyu-color-surface-soft);
}
.type-options strong,
.upload-tile strong {
  display: block;
  font-size: var(--jiyu-font-label);
}
.type-options small,
.upload-tile small {
  display: block;
  margin-top: 3px;
  color: var(--jiyu-color-muted);
  font-size: 0.75rem;
  font-weight: 400;
}
.selected-mark {
  position: absolute;
  right: 5px;
  top: 3px;
  color: var(--jiyu-color-primary);
}
.selected-mark svg {
  width: 13px;
  height: 13px;
}
.field-heading {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 6px;
  margin-bottom: var(--jiyu-space-sm);
}
.field-heading h2 {
  margin: 0;
}
.field-heading > span {
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
}
.text-field {
  padding-bottom: 0;
}
.text-field :deep(.el-textarea__inner) {
  min-height: 264px;
  padding: 18px 18px 38px;
  border-radius: var(--jiyu-radius-md);
  color: var(--jiyu-color-ink);
  background: color-mix(in srgb, var(--jiyu-color-bg) 60%, var(--jiyu-color-surface));
  box-shadow: 0 0 0 1px var(--jiyu-color-border) inset;
  font-weight: 400;
  line-height: 1.8;
  caret-color: var(--jiyu-color-primary);
  resize: vertical;
}
.text-field :deep(.el-textarea__inner:focus) {
  background: var(--jiyu-color-surface);
  box-shadow:
    0 0 0 1px var(--jiyu-color-primary) inset,
    var(--jiyu-focus-ring);
}
.text-field :deep(.el-input__count) {
  right: 14px;
  bottom: 12px;
  padding: 0 5px;
  color: var(--jiyu-color-muted);
  background: transparent;
  font-variant-numeric: tabular-nums;
}
.upload-options {
  display: grid;
  gap: var(--jiyu-space-sm);
}
.upload-tile {
  display: flex;
  align-items: center;
  gap: var(--jiyu-space-sm);
  min-height: 82px;
  padding: 14px;
  border: 1px dashed var(--jiyu-color-border-strong);
  border-radius: var(--jiyu-radius-md);
  color: var(--jiyu-color-primary-deep);
  background: var(--jiyu-color-surface);
  text-align: left;
  cursor: pointer;
  transition:
    border-color var(--jiyu-motion-duration-fast),
    background var(--jiyu-motion-duration-fast);
}
.upload-tile:hover:not(:disabled) {
  border-color: var(--jiyu-color-primary);
  background: var(--jiyu-color-surface-soft);
}
.upload-icon {
  display: grid;
  width: 42px;
  height: 42px;
  flex: 0 0 auto;
  place-items: center;
  border-radius: var(--jiyu-radius-sm);
  color: var(--jiyu-color-primary);
  background: var(--jiyu-color-mint);
}
.video-tile .upload-icon {
  color: var(--jiyu-color-ai);
  background: color-mix(in srgb, var(--jiyu-color-ai) 10%, var(--jiyu-color-surface));
}
.upload-plus {
  width: 16px;
  height: 16px;
  margin-left: auto;
  color: var(--jiyu-color-muted);
}
button:disabled {
  cursor: not-allowed;
}
.upload-tile:disabled {
  opacity: 0.5;
  background: var(--jiyu-color-bg);
}
.upload-status {
  display: flex;
  align-items: center;
  gap: 8px;
  margin: 12px 0 0;
  color: var(--jiyu-color-primary);
  font-size: var(--jiyu-font-label);
}
.upload-spinner {
  width: 16px;
  height: 16px;
  border: 2px solid var(--jiyu-color-border);
  border-top-color: var(--jiyu-color-primary);
  border-radius: 50%;
  animation: uploading 900ms linear infinite;
}
@keyframes uploading {
  to {
    transform: rotate(360deg);
  }
}
.image-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: var(--jiyu-space-sm);
  margin-top: var(--jiyu-space-md);
}
.media-thumb {
  position: relative;
  aspect-ratio: 1;
  overflow: hidden;
  border-radius: var(--jiyu-radius-sm);
  background: var(--jiyu-color-surface-soft);
}
.media-thumb-fallback {
  position: absolute;
  inset: 0;
  display: grid;
  place-items: center;
  padding: 8px;
  color: var(--jiyu-color-muted);
  font-size: 0.75rem;
  text-align: center;
}
.media-thumb img {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.media-thumb button {
  position: absolute;
  right: 0;
  top: 0;
  display: grid;
  width: 44px;
  height: 44px;
  place-items: center;
  border: 0;
  border-radius: 0 0 0 var(--jiyu-radius-md);
  color: var(--jiyu-color-on-dark);
  background: var(--jiyu-color-primary-deep);
  cursor: pointer;
}
.media-thumb button:hover {
  background: var(--jiyu-color-danger);
}
.video-container {
  margin-top: var(--jiyu-space-md);
}
.video-preview {
  display: block;
  width: 100%;
  max-height: 360px;
  border-radius: var(--jiyu-radius-sm);
  background: var(--jiyu-color-primary-deep);
}
.remove-media {
  min-height: 44px;
  padding: 0;
  border: 0;
  color: var(--jiyu-color-danger);
  background: transparent;
  cursor: pointer;
}
.actions {
  display: flex;
  flex-direction: column;
  gap: var(--jiyu-space-md);
  padding: var(--jiyu-space-lg);
  border-top: 1px solid var(--jiyu-color-border);
  background: color-mix(in srgb, var(--jiyu-color-surface-soft) 40%, var(--jiyu-color-surface));
}
.publish-note {
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
}
.action-buttons {
  display: flex;
  gap: var(--jiyu-space-sm);
}
.action-buttons :deep(.el-button) {
  flex: 1;
  margin-left: 0;
}
.action-buttons :deep(.el-button--primary) {
  flex: 1.5;
}
.action-buttons svg {
  width: 18px;
  height: 18px;
  margin-left: 9px;
}
.publish-aside {
  min-width: 0;
}
.writing-guide {
  padding: 28px;
  border-radius: var(--jiyu-radius-lg);
  color: var(--jiyu-color-on-dark);
  background: var(--jiyu-background-dark-panel);
}
.guide-symbol {
  width: 32px;
  height: 32px;
  margin-bottom: var(--jiyu-space-md);
  color: var(--jiyu-color-cyan);
  fill: currentColor;
  stroke: none;
}
.writing-guide h2 {
  margin: 0 0 12px;
  font-size: 1.8rem;
  letter-spacing: -0.02em;
  line-height: 1.25;
}
.writing-guide > p {
  margin: 0;
  color: var(--jiyu-color-on-dark-muted);
  font-size: var(--jiyu-font-label);
}
.writing-tips {
  display: grid;
  gap: 18px;
  margin: 26px 0 0;
  padding: 22px 0 0;
  border-top: 1px solid color-mix(in srgb, var(--jiyu-color-cyan) 22%, transparent);
  list-style: none;
}
.writing-tips strong {
  display: block;
  color: var(--jiyu-color-cyan);
  font-size: var(--jiyu-font-label);
}
.writing-tips span {
  display: block;
  margin-top: 4px;
  color: var(--jiyu-color-on-dark-muted);
  font-size: var(--jiyu-font-label);
}
.publish-info {
  padding: var(--jiyu-space-lg) 4px;
}
.publish-info h3 {
  display: flex;
  align-items: center;
  gap: 8px;
  margin: 0 0 8px;
  color: var(--jiyu-color-primary-deep);
  font-size: var(--jiyu-font-label);
}
.publish-info p {
  margin: 0;
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
}
.state {
  margin-top: var(--jiyu-space-xl);
  padding: var(--jiyu-space-xl);
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-md);
  color: var(--jiyu-color-primary-deep);
  background: var(--jiyu-color-surface);
  text-align: center;
}
@media (min-width: 600px) {
  .editor-shell {
    width: min(calc(100% - 2 * var(--jiyu-space-lg)), 1120px);
    padding-top: var(--jiyu-space-xl);
  }
  .heading {
    margin-bottom: 32px;
  }
  .type-field,
  .text-field,
  .media-field {
    padding-left: 32px;
    padding-right: 32px;
  }
  .type-field {
    padding-top: 32px;
  }
  .type-options {
    grid-template-columns: repeat(4, minmax(0, 1fr));
  }
  .type-options button {
    flex-direction: column;
    align-items: flex-start;
    gap: 8px;
    padding: 14px;
  }
  .type-options small {
    font-size: 0.75rem;
  }
  .upload-options {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .actions {
    flex-direction: row;
    align-items: center;
    justify-content: space-between;
    padding-left: 32px;
    padding-right: 32px;
  }
  .action-buttons :deep(.el-button) {
    min-width: 76px;
  }
  .action-buttons :deep(.el-button--primary) {
    min-width: 136px;
  }
  .image-grid {
    grid-template-columns: repeat(4, minmax(0, 1fr));
  }
}
@media (min-width: 1024px) {
  .editor-layout {
    grid-template-columns: minmax(0, 1fr) 264px;
  }
  .publish-aside {
    position: sticky;
    top: calc(var(--jiyu-header-height) + var(--jiyu-space-lg));
  }
}
@media (prefers-reduced-motion: reduce) {
  .upload-spinner {
    animation: none;
  }
}
</style>
