<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, ref } from "vue";
import { ElMessage, ElMessageBox } from "element-plus";
import { ApiError, createArticle, getArticle, updateArticle, uploadMedia } from "@jiyu/api-client";
import { ARTICLE_CATEGORY_TEXT, type ArticleCategory } from "@jiyu/shared";
import "vditor/dist/index.css";
import SiteHeader from "../../components/SiteHeader.vue";
import { useRoute, useRouter } from "vue-router";
import { safeMediaUrl } from "../../utils/media";

const route = useRoute();
const router = useRouter();
const articleId = computed(() => Number(route.params.id));
const isEdit = computed(() => Number.isInteger(articleId.value) && articleId.value > 0);
const backPath = computed(() => (isEdit.value ? `/articles/${articleId.value}` : "/forum"));
const pageTitle = computed(() => (isEdit.value ? "编辑文章" : "写一篇文章"));
const category = ref<ArticleCategory>("HARDWARE");
const title = ref("");
const summary = ref("");
const coverUrl = ref("");
const coverInput = ref<HTMLInputElement>();
const inlineImageInput = ref<HTMLInputElement>();
const content = ref("");
const saving = ref(false);
const initialLoading = ref(isEdit.value);
const loadError = ref("");
const editorError = ref("");
const editorLoading = ref(false);
const plainTextMode = ref(false);
const uploadingCover = ref(false);
const editorHost = ref<HTMLElement>();
const editorLength = ref(0);
const vditor = ref<{
  getValue: () => string;
  insertMD: (markdown: string) => void;
  focus: () => void;
  destroy: () => void;
}>();
let overLimitNotified = false;
let editorMountAttempt = 0;
let editorMounted = false;
let editorMountNode: HTMLDivElement | undefined;
let disposed = false;

const editorToolbar = [
  "headings",
  "bold",
  "italic",
  "quote",
  "list",
  "ordered-list",
  "code",
  "inline-code",
  "link",
  {
    name: "insert-image",
    tip: "插入图片 URL",
    icon: '<svg><use xlink:href="#vditor-icon-upload"></use></svg>',
    click: () => {
      void uploadImageUrl();
    },
  },
  {
    name: "upload-image",
    tip: "上传图片",
    icon: '<svg viewBox="0 0 24 24" aria-hidden="true"><rect x="3" y="4" width="18" height="16" rx="2" fill="none" stroke="currentColor" stroke-width="2"/><circle cx="8.5" cy="9" r="1.5" fill="currentColor"/><path d="m5 17 4-4 3 3 2-2 5 5" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/></svg>',
    click: () => {
      inlineImageInput.value?.click();
    },
  },
  "table",
  "line",
  "undo",
  "redo",
  "fullscreen",
];

async function uploadImageUrl() {
  try {
    const { value } = await ElMessageBox.prompt(
      "请输入图片的 http(s) URL 或站内媒体地址",
      "插入图片",
      {
        confirmButtonText: "插入",
        cancelButtonText: "取消",
        inputPlaceholder: "https://example.com/image.png",
        inputPattern: /^(?:https?:\/\/.+|\/api\/media\/\d+)$/i,
        inputErrorMessage: "请输入有效的 http(s) 地址或站内媒体地址",
      },
    );
    const url = value.trim();
    if (url) vditor.value?.insertMD(`![图片](${url})`);
  } catch {
    // 取消插入时保持编辑器内容和焦点不变。
  }
}

async function insertUploadedImage(file: File) {
  try {
    const media = (await uploadMedia(file)).data;
    vditor.value?.insertMD(`![${file.name}](${media.url})`);
  } catch (cause) {
    ElMessage.error(cause instanceof ApiError ? cause.message : "图片上传失败，请重试");
  }
}

async function uploadInlineImage(event: Event) {
  const input = event.target as HTMLInputElement;
  const file = input.files?.[0];
  if (file) await insertUploadedImage(file);
  input.value = "";
}

async function uploadCover(event: Event) {
  const file = (event.target as HTMLInputElement).files?.[0];
  if (!file) return;
  uploadingCover.value = true;
  try {
    coverUrl.value = (await uploadMedia(file)).data.url;
  } catch (cause) {
    ElMessage.error(cause instanceof ApiError ? cause.message : "封面上传失败，请重试");
  } finally {
    uploadingCover.value = false;
    (event.target as HTMLInputElement).value = "";
  }
}

function clearEditorInstance() {
  try {
    vditor.value?.destroy();
  } catch (cause) {
    console.warn("[ArticlePublishView] 清理 Vditor 实例失败", cause);
  }
  editorMountNode?.remove();
  editorMountNode = undefined;
  editorMounted = false;
  vditor.value = undefined;
  editorHost.value?.replaceChildren();
}

function reportEditorFailure(cause: unknown, kind: "module" | "lute" | "other") {
  const luteScript = document.getElementById("vditorLuteScript") as HTMLScriptElement | null;
  const luteResources =
    typeof performance === "undefined"
      ? []
      : performance
          .getEntriesByType("resource")
          .filter((entry) => entry.name.includes("/lute.min.js"))
          .map((entry) => {
            const resource = entry as PerformanceResourceTiming & { responseStatus?: number };
            return {
              url: resource.name,
              duration: resource.duration,
              responseStatus: resource.responseStatus,
            };
          });
  const diagnostics = {
    luteType: typeof (window as Window & { Lute?: unknown }).Lute,
    hostClassName: editorHost.value?.className,
    luteScriptPresent: Boolean(luteScript),
    luteScriptSrc: luteScript?.src,
    luteResources,
  };
  const causeDetails =
    typeof Event !== "undefined" && cause instanceof Event
      ? {
          type: cause.type,
          scriptSrc: (cause.target as HTMLScriptElement | null)?.src,
        }
      : cause;
  console.error(cause);
  console.error("[ArticlePublishView] Vditor 原始异常详情", causeDetails);
  console.error("[ArticlePublishView] Vditor 加载诊断", diagnostics);
  editorLoading.value = false;
  const reason = cause instanceof Error ? cause.message : String(cause);
  editorError.value =
    kind === "module"
      ? "编辑器模块加载失败，请刷新页面重试"
      : kind === "lute"
        ? "解析引擎加载失败"
        : `编辑器加载失败：${reason}`;
  ElMessage.error(editorError.value);
}

function waitForEditorMount(isReady: () => boolean) {
  return new Promise<boolean>((resolve) => {
    const startedAt = Date.now();
    const check = () => {
      if (isReady()) {
        resolve(true);
        return;
      }
      if (Date.now() - startedAt >= 5000) {
        resolve(false);
        return;
      }
      window.setTimeout(check, 200);
    };
    check();
  });
}

async function mountEditor(): Promise<void> {
  if (!editorHost.value || editorMounted || vditor.value || disposed) return;
  const attempt = ++editorMountAttempt;
  editorHost.value.replaceChildren();
  editorError.value = "";
  editorLoading.value = true;
  let Vditor: typeof import("vditor").default;
  try {
    ({ default: Vditor } = await import("vditor"));
  } catch (cause) {
    reportEditorFailure(cause, "module");
    clearEditorInstance();
    return;
  }
  try {
    if (!editorHost.value || disposed || attempt !== editorMountAttempt) return;
    const mountNode = document.createElement("div");
    editorHost.value.appendChild(mountNode);
    editorMountNode = mountNode;
    let instanceReady = false;
    const instance = new Vditor(mountNode, {
      mode: "wysiwyg",
      height: "auto",
      minHeight: 560,
      cdn: "/vditor",
      cache: { enable: false },
      placeholder:
        "支持 Markdown：## 标题、``` 代码块、*说明*。选中文字后再点工具栏按钮可加粗/斜体",
      value: content.value,
      lang: "zh_CN",
      toolbar: editorToolbar,
      toolbarConfig: { pin: true },
      after: () => {
        instanceReady = true;
      },
      counter: {
        enable: true,
        max: 20000,
        type: "markdown",
        after: (length) => {
          editorLength.value = length;
          if (length > 20000 && !overLimitNotified) {
            overLimitNotified = true;
            ElMessage.warning("正文不能超过 20000 个字符");
          }
          if (length <= 20000) overLimitNotified = false;
        },
      },
      input: (value) => {
        content.value = value;
        editorLength.value = value.length;
      },
      upload: {
        accept: "image/*",
        multiple: false,
        handler: async (files) => {
          const file = files[0];
          if (!file) return null;
          await insertUploadedImage(file);
          return null;
        },
      },
    });
    vditor.value = instance;
    const mounted = await waitForEditorMount(
      () =>
        instanceReady &&
        instance.vditor?.element === mountNode &&
        Boolean(instance.vditor?.element?.isConnected),
    );
    if (disposed || attempt !== editorMountAttempt) return;
    if (!mounted) {
      const luteLoaded = typeof (window as Window & { Lute?: unknown }).Lute !== "undefined";
      const cause = luteLoaded
        ? new Error("Vditor 实例挂载超时（5000ms）")
        : new Error("Lute 解析引擎未加载（5000ms 超时）");
      reportEditorFailure(cause, luteLoaded ? "other" : "lute");
      clearEditorInstance();
      return;
    }
    editorMounted = true;
    editorLength.value = instance.getValue().length;
    editorLoading.value = false;
  } catch (cause) {
    reportEditorFailure(cause, "other");
    clearEditorInstance();
  }
}

async function retryEditor() {
  plainTextMode.value = false;
  editorError.value = "";
  await nextTick();
  await mountEditor();
}

async function usePlainTextEditor() {
  clearEditorInstance();
  editorLoading.value = false;
  editorError.value = "";
  plainTextMode.value = true;
  editorLength.value = content.value.length;
  await nextTick();
}

function getContentForSubmit() {
  if (editorMounted && vditor.value) {
    try {
      return vditor.value.getValue();
    } catch (cause) {
      console.warn("[ArticlePublishView] Vditor 尚未完成取值，回退到纯文本内容", cause);
    }
  }
  return content.value;
}

function syncPlainText(value: string | number) {
  content.value = String(value);
  editorLength.value = content.value.length;
}

async function load() {
  if (isEdit.value) {
    try {
      const article = (await getArticle(articleId.value)).data;
      if (!article.isOwner) {
        ElMessage.error("只能编辑本人发布的文章");
        await router.replace(`/articles/${article.id}`);
        return;
      }
      category.value = article.category;
      title.value = article.title;
      summary.value = article.summary || "";
      coverUrl.value = article.coverUrl || "";
      content.value = article.content;
    } catch (cause) {
      loadError.value = cause instanceof ApiError ? cause.message : "文章加载失败，请重试";
    } finally {
      initialLoading.value = false;
    }
  } else {
    initialLoading.value = false;
  }
  if (!loadError.value) {
    await nextTick();
    await mountEditor();
  }
}

async function submit() {
  const markdown = getContentForSubmit();
  if (!title.value.trim() || !markdown.trim() || markdown.length > 20000 || saving.value) {
    return;
  }
  saving.value = true;
  try {
    const payload = {
      category: category.value,
      title: title.value.trim(),
      summary: summary.value.trim() || undefined,
      coverUrl: coverUrl.value.trim() || undefined,
      content: markdown,
    };
    const article = (
      isEdit.value ? await updateArticle(articleId.value, payload) : await createArticle(payload)
    ).data;
    ElMessage.success(isEdit.value ? "文章已保存" : "文章已发布");
    await router.push(`/articles/${article.id}`);
  } catch (cause) {
    ElMessage.error(cause instanceof ApiError ? cause.message : "保存失败，请重试");
  } finally {
    saving.value = false;
  }
}

onMounted(load);
onBeforeUnmount(() => {
  disposed = true;
  clearEditorInstance();
});
</script>
<template>
  <main class="editor-page">
    <SiteHeader bordered />
    <section class="editor-shell">
      <RouterLink class="back" :to="backPath">← 返回技术论坛</RouterLink>
      <div v-if="initialLoading" class="state">正在加载文章…</div>
      <div v-else-if="loadError" class="state">
        <h2>{{ loadError }}</h2>
        <el-button type="primary" @click="load">重新加载</el-button>
      </div>
      <template v-else>
        <div class="heading">
          <p class="kicker">PUBLISH AN ARTICLE</p>
          <h1>{{ pageTitle }}</h1>
          <p>把一次完整的思考留在这里，正文支持 Markdown、代码块、表格和图片 URL。</p>
        </div>
        <form class="editor-panel" @submit.prevent="submit">
          <input
            ref="inlineImageInput"
            hidden
            type="file"
            accept="image/*"
            @change="uploadInlineImage"
          />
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
            >封面 <span class="hint">可选，上传后使用本地媒体地址</span
            ><input
              ref="coverInput"
              hidden
              type="file"
              accept="image/*"
              @change="uploadCover"
            /><el-button native-type="button" :loading="uploadingCover" @click="coverInput?.click()"
              >选择封面</el-button
            ><img
              v-if="safeMediaUrl(coverUrl)"
              class="cover-preview"
              :src="safeMediaUrl(coverUrl) || undefined"
              alt="文章封面预览"
              loading="lazy"
            /><span v-else-if="coverUrl" class="cover-preview-fallback">封面预览不可用</span></label
          >
          <div class="field">
            <span class="field-label"
              >正文
              <span class="hint"
                >{{
                  editorLength
                }}/20000。选中文字后再点格式按钮即可加粗/斜体；支持代码块、表格与图片链接。</span
              ></span
            >
            <div class="editor-stage">
              <div v-if="editorLoading" class="editor-loading" role="status">编辑器加载中…</div>
              <div v-else-if="editorError" class="editor-failure">
                <strong>{{ editorError }}</strong>
                <div class="editor-failure-actions">
                  <el-button type="primary" @click="retryEditor">刷新重试</el-button>
                  <el-button @click="usePlainTextEditor">改用纯文本编辑</el-button>
                </div>
              </div>
              <el-input
                v-else-if="plainTextMode"
                v-model="content"
                class="plain-editor"
                type="textarea"
                :rows="18"
                maxlength="20000"
                show-word-limit
                @input="syncPlainText"
                placeholder="从背景、过程到结论，写下可以复用的经验…"
              />
              <div
                ref="editorHost"
                class="vditor-host"
                :class="{ 'is-hidden': editorLoading || editorError || plainTextMode }"
              ></div>
            </div>
          </div>
          <p v-if="editorLength > 20000" class="error">正文不能超过 20000 个字符。</p>
          <div class="actions">
            <el-button @click="router.push(backPath)">取消</el-button
            ><el-button
              type="primary"
              native-type="submit"
              :loading="saving"
              :disabled="!title.trim() || !content.trim() || editorLength > 20000"
              >{{ isEdit ? "保存文章" : "发布文章" }}</el-button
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
  width: min(calc(100% - 2 * var(--jiyu-space-lg)), 900px);
  margin: 0 auto;
  padding: var(--jiyu-space-xl) 0 var(--jiyu-space-section);
  overflow: visible;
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
  min-height: 1040px;
  padding: var(--jiyu-space-xl);
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-md);
  background: var(--jiyu-color-surface);
  overflow: visible;
}
label {
  display: grid;
  gap: var(--jiyu-space-sm);
  color: var(--jiyu-color-primary-deep);
  font-weight: var(--jiyu-font-weight-title);
}
.field {
  display: grid;
  gap: var(--jiyu-space-sm);
  color: var(--jiyu-color-primary-deep);
  font-weight: var(--jiyu-font-weight-title);
}
.field-label {
  display: flex;
  flex-wrap: wrap;
  align-items: baseline;
  gap: var(--jiyu-space-xs) var(--jiyu-space-sm);
}
.hint {
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
  font-weight: var(--jiyu-font-weight-regular);
}
.cover-preview {
  display: block;
  width: min(100%, 360px);
  max-height: 200px;
  object-fit: cover;
  border-radius: var(--jiyu-radius-sm);
}
.vditor-host.is-hidden {
  opacity: 0;
  pointer-events: none;
}
.editor-stage {
  position: relative;
  min-height: 560px;
}
.editor-loading,
.editor-failure {
  position: absolute;
  z-index: 1;
  inset: 0;
  display: grid;
  place-content: center;
  gap: var(--jiyu-space-md);
  min-height: 560px;
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-sm);
  background: var(--jiyu-color-bg);
  color: var(--jiyu-color-muted);
  text-align: center;
}
.editor-loading::before {
  width: min(360px, 70vw);
  height: 10px;
  border-radius: var(--jiyu-radius-pill);
  background: linear-gradient(
    90deg,
    var(--jiyu-color-border) 25%,
    var(--jiyu-color-surface) 50%,
    var(--jiyu-color-border) 75%
  );
  background-size: 200% 100%;
  animation: editor-loading-shimmer 1.2s linear infinite;
  content: "";
}
.editor-failure strong {
  color: var(--jiyu-color-primary-deep);
  font-size: var(--jiyu-font-title);
}
.editor-failure-actions {
  display: flex;
  justify-content: center;
  gap: var(--jiyu-space-sm);
}
.plain-editor :deep(.el-textarea__inner) {
  min-height: 560px !important;
  padding: var(--jiyu-space-md);
  border-color: var(--jiyu-color-border);
  color: var(--jiyu-color-primary-deep);
  font-family: var(--jiyu-font-body);
  line-height: 1.7;
  resize: vertical;
}
@keyframes editor-loading-shimmer {
  to {
    background-position: -200% 0;
  }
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
@media (max-width: 640px) {
  .editor-panel {
    padding: var(--jiyu-space-lg);
  }
  .editor-failure-actions {
    flex-direction: column;
  }
}
@media (prefers-reduced-motion: reduce) {
  .editor-loading::before {
    animation: none;
  }
}
</style>
