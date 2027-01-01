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
const uploadingInline = ref(false);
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
const canSubmit = computed(
  () =>
    Boolean(title.value.trim() && content.value.trim()) &&
    editorLength.value <= 20000 &&
    !saving.value &&
    !uploadingCover.value &&
    !uploadingInline.value &&
    !editorLoading.value &&
    !editorError.value,
);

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
  if (uploadingInline.value || saving.value) return;
  uploadingInline.value = true;
  try {
    const media = (await uploadMedia(file, "article")).data;
    vditor.value?.insertMD(`![${file.name}](${media.url})`);
  } catch (cause) {
    ElMessage.error(cause instanceof ApiError ? cause.message : "图片上传失败，请重试");
  } finally {
    uploadingInline.value = false;
  }
}

async function uploadInlineImage(event: Event) {
  const input = event.target as HTMLInputElement;
  const file = input.files?.[0];
  if (file) await insertUploadedImage(file);
  input.value = "";
}

async function uploadCover(event: Event) {
  if (uploadingCover.value || saving.value) return;
  const file = (event.target as HTMLInputElement).files?.[0];
  if (!file) return;
  uploadingCover.value = true;
  try {
    coverUrl.value = (await uploadMedia(file, "article")).data.url;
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
      placeholder: "从背景、过程到结论，写下可以复用的经验…",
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
    const editable = mountNode.querySelector('[contenteditable="true"]');
    editable?.setAttribute("aria-label", "文章正文");
    editable?.setAttribute("role", "textbox");
    editable?.setAttribute("aria-multiline", "true");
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
  loadError.value = "";
  if (isEdit.value) {
    initialLoading.value = true;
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
  if (!canSubmit.value || !markdown.trim() || markdown.length > 20000) {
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
      <RouterLink class="back" :to="backPath">
        <svg viewBox="0 0 24 24" aria-hidden="true"><path d="m10 5-7 7 7 7M3 12h18" /></svg>
        {{ isEdit ? "返回文章详情" : "返回技术论坛" }}
      </RouterLink>
      <div v-if="initialLoading" class="state" role="status">正在加载文章…</div>
      <div v-else-if="loadError" class="state" role="alert">
        <h2>{{ loadError }}</h2>
        <el-button type="primary" @click="load">重新加载</el-button>
      </div>
      <template v-else>
        <header class="heading">
          <div>
            <h1>{{ pageTitle }}<span class="title-dot" aria-hidden="true" /></h1>
            <p>把一次完整的思考，留给下一个探索的人。</p>
          </div>
          <div class="heading-actions">
            <el-button native-type="button" :disabled="saving" @click="router.push(backPath)"
              >取消</el-button
            >
            <el-button
              type="primary"
              native-type="submit"
              form="article-form"
              :loading="saving"
              :disabled="!canSubmit"
            >
              {{ isEdit ? "保存文章" : "发布文章"
              }}<svg v-if="!saving" viewBox="0 0 24 24" aria-hidden="true">
                <path d="M4 12h16m-6-6 6 6-6 6" />
              </svg>
            </el-button>
          </div>
        </header>
        <form id="article-form" class="editor-layout" @submit.prevent="submit">
          <input
            ref="inlineImageInput"
            hidden
            type="file"
            accept="image/*"
            @change="uploadInlineImage"
          />
          <div class="editor-panel">
            <div class="title-field">
              <div class="field-heading">
                <label for="article-title">文章标题</label><span>{{ title.length }} / 64</span>
              </div>
              <el-input
                id="article-title"
                v-model="title"
                class="title-input"
                maxlength="64"
                type="textarea"
                :autosize="{ minRows: 1, maxRows: 3 }"
                :disabled="saving"
                placeholder="为这次思考，起一个好标题"
              />
            </div>
            <section class="body-field" aria-labelledby="body-label">
              <div class="field-heading body-heading">
                <h2 id="body-label">正文</h2>
                <span class="format-note">Markdown · 代码 · 表格 · 图片</span>
              </div>
              <div class="editor-stage">
                <div v-if="editorLoading" class="editor-loading" role="status">编辑器加载中…</div>
                <div v-else-if="editorError" class="editor-failure" role="alert">
                  <strong>{{ editorError }}</strong>
                  <p>可以重试加载，或继续使用纯文本编辑。</p>
                  <div class="editor-failure-actions">
                    <el-button type="primary" native-type="button" @click="retryEditor"
                      >重新加载</el-button
                    >
                    <el-button native-type="button" @click="usePlainTextEditor"
                      >改用纯文本编辑</el-button
                    >
                  </div>
                </div>
                <el-input
                  v-else-if="plainTextMode"
                  v-model="content"
                  class="plain-editor"
                  type="textarea"
                  :rows="18"
                  maxlength="20000"
                  :disabled="saving"
                  aria-label="文章正文"
                  @input="syncPlainText"
                  placeholder="从背景、过程到结论，写下可以复用的经验…"
                />
                <div
                  ref="editorHost"
                  class="vditor-host"
                  :class="{ 'is-hidden': editorLoading || editorError || plainTextMode }"
                ></div>
              </div>
              <div class="editor-status" role="status">
                <span>{{
                  uploadingInline
                    ? "图片上传中，请稍候…"
                    : plainTextMode
                      ? "纯文本编辑模式"
                      : "选中文字，使用工具栏设置格式"
                }}</span>
                <span :class="{ error: editorLength > 20000 }"
                  >{{ editorLength.toLocaleString() }} / 20,000</span
                >
              </div>
              <p v-if="editorLength > 20000" class="error" role="alert">
                正文不能超过 20000 个字符。
              </p>
            </section>
            <footer class="actions">
              <span>发布后将在技术论坛展示</span>
              <el-button
                type="primary"
                native-type="submit"
                :loading="saving"
                :disabled="!canSubmit"
                >{{ isEdit ? "保存文章" : "发布文章" }}</el-button
              >
            </footer>
          </div>
          <aside class="publish-aside">
            <section class="publish-settings" aria-labelledby="settings-heading">
              <header class="settings-heading">
                <svg viewBox="0 0 24 24" aria-hidden="true">
                  <path d="M4 7h16M4 17h16" />
                  <circle cx="9" cy="7" r="3" />
                  <circle cx="15" cy="17" r="3" />
                </svg>
                <h2 id="settings-heading">发布设置</h2>
              </header>
              <div class="setting-field">
                <label id="category-label" for="article-category">文章分类</label>
                <el-select
                  id="article-category"
                  v-model="category"
                  aria-labelledby="category-label"
                  :disabled="saving"
                  popper-class="article-category-menu"
                >
                  <el-option
                    v-for="(label, value) in ARTICLE_CATEGORY_TEXT"
                    :key="value"
                    :label="label"
                    :value="value"
                  />
                </el-select>
              </div>
              <section class="setting-field" aria-labelledby="cover-heading">
                <div class="field-heading">
                  <h3 id="cover-heading">文章封面</h3>
                  <span>选填</span>
                </div>
                <input ref="coverInput" hidden type="file" accept="image/*" @change="uploadCover" />
                <button
                  type="button"
                  class="cover-upload"
                  :class="{ 'has-cover': Boolean(coverUrl) }"
                  :disabled="uploadingCover || saving"
                  @click="coverInput?.click()"
                >
                  <img
                    v-if="safeMediaUrl(coverUrl)"
                    :src="safeMediaUrl(coverUrl) || undefined"
                    alt="文章封面预览"
                    @error="($event.target as HTMLImageElement).hidden = true"
                  />
                  <template v-if="!coverUrl"
                    ><svg viewBox="0 0 24 24" aria-hidden="true">
                      <rect x="3" y="3" width="18" height="18" rx="3" />
                      <circle cx="8" cy="8" r="1.5" />
                      <path d="m3 17 5-5 4 4 4-6 5 7" /></svg
                    ><strong>{{ uploadingCover ? "正在上传…" : "选择封面" }}</strong
                    ><span>让文章更容易被看见</span></template
                  >
                  <span v-else class="cover-replace">{{
                    uploadingCover ? "正在上传…" : "更换封面"
                  }}</span>
                </button>
                <button
                  v-if="coverUrl"
                  type="button"
                  class="remove-cover"
                  :disabled="uploadingCover || saving"
                  @click="coverUrl = ''"
                >
                  移除封面
                </button>
              </section>
              <div class="setting-field">
                <div class="field-heading">
                  <label for="article-summary">文章摘要</label><span>选填</span>
                </div>
                <el-input
                  id="article-summary"
                  v-model="summary"
                  maxlength="200"
                  show-word-limit
                  type="textarea"
                  :rows="5"
                  :disabled="saving"
                  placeholder="用一两句话说明文章解决了什么问题。"
                />
              </div>
            </section>
            <section class="writing-guide">
              <svg viewBox="0 0 32 32" class="guide-symbol" aria-hidden="true">
                <path d="M16 3c1 8 5 12 13 13-8 1-12 5-13 13C15 21 11 17 3 16c8-1 12-5 13-13Z" />
              </svg>
              <h2>让经验，<br />成为下一次突破。</h2>
              <p>交代背景，记录过程，给出结论。清晰的技术笔记，总能帮到更多人。</p>
            </section>
          </aside>
        </form>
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
  width: min(calc(100% - 2 * var(--jiyu-space-md)), 1200px);
  margin: 0 auto;
  padding: var(--jiyu-space-lg) 0 var(--jiyu-space-section);
}
svg {
  width: 20px;
  height: 20px;
  flex: 0 0 auto;
  fill: none;
  stroke: currentColor;
  stroke-width: 1.7;
  stroke-linecap: round;
  stroke-linejoin: round;
}
.back {
  display: inline-flex;
  align-items: center;
  gap: var(--jiyu-space-sm);
  min-height: 44px;
  color: var(--jiyu-color-muted);
  text-decoration: none;
}
.back:hover {
  color: var(--jiyu-color-primary);
}
.heading {
  display: flex;
  flex-direction: column;
  align-items: stretch;
  gap: var(--jiyu-space-lg);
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
.heading-actions {
  display: flex;
  gap: var(--jiyu-space-sm);
}
.heading-actions :deep(.el-button) {
  flex: 1;
  margin-left: 0;
}
.heading-actions :deep(.el-button--primary) {
  flex: 1.5;
}
.heading-actions svg {
  width: 18px;
  height: 18px;
  margin-left: 9px;
}
.editor-layout {
  display: grid;
  gap: var(--jiyu-space-lg);
  align-items: start;
}
.editor-panel,
.publish-settings {
  min-width: 0;
  border: 1px solid var(--jiyu-color-border-strong);
  border-radius: var(--jiyu-radius-lg);
  background: var(--jiyu-color-surface);
}
.title-field {
  padding: var(--jiyu-space-lg);
}
.field-heading {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 6px;
  margin-bottom: var(--jiyu-space-sm);
}
.field-heading label,
.field-heading h2,
.field-heading h3,
.setting-field > label {
  margin: 0;
  color: var(--jiyu-color-primary-deep);
  font-size: 1rem;
  font-weight: 700;
}
.field-heading > span {
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
  font-variant-numeric: tabular-nums;
}
.title-input :deep(.el-textarea__inner) {
  padding: 4px 0;
  color: var(--jiyu-color-primary-deep);
  background: transparent;
  box-shadow: none;
  font-size: clamp(1.5rem, 3vw, 2rem);
  font-weight: 700;
  line-height: 1.5;
  resize: none;
  caret-color: var(--jiyu-color-primary);
}
.title-input :deep(.el-textarea__inner::placeholder) {
  color: var(--jiyu-color-muted);
  font-weight: 500;
}
.title-input :deep(.el-textarea__inner:focus-visible) {
  outline-offset: 5px;
}
.body-field {
  min-width: 0;
  padding: 0 var(--jiyu-space-md);
}
.body-heading {
  padding: var(--jiyu-space-md) 8px 0;
  border-top: 1px solid var(--jiyu-color-border);
}
.editor-stage {
  position: relative;
  min-height: 560px;
}
.vditor-host {
  min-width: 0;
}
.vditor-host.is-hidden {
  position: absolute;
  inset: 0;
  opacity: 0;
  pointer-events: none;
}
.vditor-host :deep(.vditor) {
  --border-color: var(--jiyu-color-border);
  --second-color: var(--jiyu-color-muted);
  --toolbar-background-color: var(--jiyu-color-surface-soft);
  --toolbar-icon-color: var(--jiyu-color-muted);
  --toolbar-icon-hover-color: var(--jiyu-color-primary);
  --textarea-background-color: var(--jiyu-color-surface);
  --textarea-text-color: var(--jiyu-color-ink);
  --panel-background-color: var(--jiyu-color-surface);
  --heading-border-color: var(--jiyu-color-border);
  --blockquote-color: var(--jiyu-color-muted);
  --toolbar-height: 44px;
  border-radius: var(--jiyu-radius-md);
  font-weight: 400;
}
.vditor-host :deep(.vditor-toolbar) {
  display: flex;
  flex-wrap: wrap;
  padding: 6px;
  border-radius: var(--jiyu-radius-md) var(--jiyu-radius-md) 0 0;
}
.vditor-host :deep(.vditor-toolbar__item) {
  min-width: 36px;
  min-height: 44px;
  padding: 0;
}
.vditor-host :deep(.vditor-toolbar__item button) {
  min-width: 36px;
  min-height: 44px;
  border-radius: var(--jiyu-radius-xs);
}
.vditor-host :deep(.vditor-toolbar__item button:hover) {
  background: var(--jiyu-color-surface);
}
.vditor-host :deep(.vditor-tooltipped:focus-visible) {
  outline: 2px solid var(--jiyu-color-primary);
  outline-offset: -2px;
}
.vditor-host :deep(.vditor-reset) {
  padding: 22px 18px !important;
  font-family: var(--jiyu-font-family);
  line-height: 1.85;
  font-size: 1rem;
  caret-color: var(--jiyu-color-primary);
}
.vditor-host :deep(.vditor-wysiwyg pre.vditor-reset:empty::before) {
  color: var(--jiyu-color-muted);
}
.vditor-host :deep(.vditor-counter) {
  display: none;
}
.vditor-host :deep(.vditor-reset pre) {
  border-radius: var(--jiyu-radius-sm);
}
.vditor-host :deep(.vditor-reset a) {
  color: var(--jiyu-color-primary);
}
.vditor-host :deep(.vditor-reset img) {
  max-width: 100%;
}
.vditor-host :deep(.vditor--fullscreen) {
  border-radius: 0;
}
.editor-status {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  padding: var(--jiyu-space-sm) 4px var(--jiyu-space-lg);
  color: var(--jiyu-color-muted);
  font-size: 0.75rem;
  font-variant-numeric: tabular-nums;
}
.editor-loading,
.editor-failure {
  position: absolute;
  z-index: 1;
  inset: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: var(--jiyu-space-md);
  padding: var(--jiyu-space-lg);
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-md);
  color: var(--jiyu-color-muted);
  background: var(--jiyu-color-bg);
  text-align: center;
}
.editor-loading::before {
  width: 26px;
  height: 26px;
  border: 2px solid var(--jiyu-color-border);
  border-top-color: var(--jiyu-color-primary);
  border-radius: 50%;
  animation: editor-loading 900ms linear infinite;
  content: "";
}
@keyframes editor-loading {
  to {
    transform: rotate(360deg);
  }
}
.editor-failure strong {
  color: var(--jiyu-color-primary-deep);
}
.editor-failure p {
  margin: 0;
  font-size: var(--jiyu-font-label);
}
.editor-failure-actions {
  display: flex;
  flex-direction: column;
  gap: var(--jiyu-space-sm);
}
.editor-failure-actions :deep(.el-button) {
  margin-left: 0;
}
.plain-editor :deep(.el-textarea__inner) {
  min-height: 560px !important;
  padding: 22px 18px;
  border-radius: var(--jiyu-radius-md);
  color: var(--jiyu-color-ink);
  font-family: var(--jiyu-font-family);
  font-weight: 400;
  line-height: 1.85;
  resize: vertical;
}
.error {
  margin: 0 0 12px;
  color: var(--jiyu-color-danger);
  font-size: var(--jiyu-font-label);
}
.actions {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: var(--jiyu-space-md);
  padding: var(--jiyu-space-lg);
  border-top: 1px solid var(--jiyu-color-border);
  border-radius: 0 0 var(--jiyu-radius-lg) var(--jiyu-radius-lg);
  background: color-mix(in srgb, var(--jiyu-color-surface-soft) 40%, var(--jiyu-color-surface));
}
.actions > span {
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
}
.actions :deep(.el-button) {
  min-width: 120px;
}
.publish-aside {
  display: grid;
  gap: var(--jiyu-space-lg);
  min-width: 0;
}
.publish-settings {
  padding: var(--jiyu-space-lg);
}
.settings-heading {
  display: flex;
  align-items: center;
  gap: var(--jiyu-space-sm);
  margin-bottom: var(--jiyu-space-lg);
  color: var(--jiyu-color-primary);
}
.settings-heading h2 {
  margin: 0;
  color: var(--jiyu-color-primary-deep);
  font-size: var(--jiyu-font-title);
}
.setting-field {
  display: grid;
  gap: var(--jiyu-space-sm);
  margin: var(--jiyu-space-lg) 0 0;
}
.setting-field .field-heading {
  margin: 0;
}
.setting-field :deep(.el-select__wrapper) {
  border-radius: var(--jiyu-radius-sm);
  background: var(--jiyu-color-bg);
}
.setting-field :deep(.el-textarea__inner) {
  padding: 12px 12px 30px;
  background: var(--jiyu-color-bg);
  font-weight: 400;
  line-height: 1.7;
}
.setting-field :deep(.el-input__count) {
  right: 12px;
  bottom: 9px;
  color: var(--jiyu-color-muted);
  background: transparent;
}
.cover-upload {
  position: relative;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 8px;
  width: 100%;
  aspect-ratio: 16 / 10;
  padding: var(--jiyu-space-md);
  overflow: hidden;
  border: 1px dashed var(--jiyu-color-border-strong);
  border-radius: var(--jiyu-radius-md);
  color: var(--jiyu-color-primary-deep);
  background: var(--jiyu-color-surface-soft);
  cursor: pointer;
}
.cover-upload svg {
  width: 26px;
  height: 26px;
  color: var(--jiyu-color-primary);
}
.cover-upload strong {
  font-size: var(--jiyu-font-label);
}
.cover-upload > span:not(.cover-replace) {
  color: var(--jiyu-color-muted);
  font-size: 0.75rem;
}
.cover-upload:hover:not(:disabled) {
  border-color: var(--jiyu-color-primary);
}
.cover-upload:disabled {
  opacity: 0.65;
  cursor: wait;
}
.cover-upload img {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.cover-replace {
  position: absolute;
  inset: auto 0 0;
  padding: 8px;
  color: var(--jiyu-color-on-dark);
  background: var(--jiyu-color-primary-deep);
  font-size: var(--jiyu-font-label);
}
.remove-cover {
  justify-self: start;
  min-height: 44px;
  padding: 0;
  border: 0;
  color: var(--jiyu-color-danger);
  background: transparent;
  cursor: pointer;
  font-size: var(--jiyu-font-label);
}
.writing-guide {
  padding: var(--jiyu-space-lg);
  border-radius: var(--jiyu-radius-lg);
  color: var(--jiyu-color-on-dark);
  background: var(--jiyu-background-dark-panel);
}
.guide-symbol {
  width: 28px;
  height: 28px;
  fill: var(--jiyu-color-cyan);
  stroke: none;
}
.writing-guide h2 {
  margin: 14px 0;
  font-size: 1.5rem;
  line-height: 1.3;
  letter-spacing: -0.02em;
}
.writing-guide p {
  margin: 0;
  color: var(--jiyu-color-on-dark-muted);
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
    width: min(calc(100% - 2 * var(--jiyu-space-lg)), 1200px);
    padding-top: var(--jiyu-space-xl);
  }
  .heading {
    flex-direction: row;
    align-items: center;
    justify-content: space-between;
    margin-bottom: 32px;
  }
  .heading-actions :deep(.el-button) {
    min-width: 76px;
  }
  .heading-actions :deep(.el-button--primary) {
    min-width: 136px;
  }
  .title-field {
    padding: 32px;
  }
  .body-field {
    padding: 0 24px;
  }
  .vditor-host :deep(.vditor-reset) {
    padding: 28px !important;
  }
  .actions {
    padding: 24px 32px;
  }
  .editor-failure-actions {
    flex-direction: row;
  }
}
@media (min-width: 1024px) {
  .editor-layout {
    grid-template-columns: minmax(0, 1fr) 280px;
  }
  .publish-aside {
    position: sticky;
    top: calc(var(--jiyu-header-height) + var(--jiyu-space-lg));
  }
}
@media (max-width: 599px) {
  .vditor-host :deep(.vditor-toolbar__item),
  .vditor-host :deep(.vditor-toolbar__item button) {
    min-width: 44px;
  }
}
@media (prefers-reduced-motion: reduce) {
  .editor-loading::before {
    animation: none;
  }
}
</style>
