<script setup lang="ts">
import { computed, nextTick, onMounted, ref, watch } from "vue";
import { ElMessage, ElMessageBox } from "element-plus";
import { useRouter } from "vue-router";
import { useAiStore } from "../../stores/ai";
import { renderMarkdown } from "../../utils/markdown";

const router = useRouter();
const ai = useAiStore();
const input = ref("");
const initializing = ref(true);
const loadError = ref("");
const sidebarOpen = ref(false);
const sidebarCollapsed = ref(false);
const messagesElement = ref<HTMLElement>();
const examples = [
  "如何选择桌面机械臂的负载与重复定位精度？",
  "ROS2 节点启动不稳定，应该从哪些方向排查？",
  "视觉标定时如何降低光照变化对结果的影响？",
];

const canAsk = computed(() => Boolean(ai.status?.configured && ai.status.dailyRemaining > 0));
const canSend = computed(() => Boolean(ai.current && canAsk.value));
const statusText = computed(() => {
  if (!ai.status) return "状态读取中";
  if (!ai.status.configured) return "模型未配置";
  return `今日剩余 ${ai.status.dailyRemaining} 次`;
});
const messages = computed(() => ai.current?.messages ?? []);

async function initialize() {
  initializing.value = true;
  loadError.value = "";
  try {
    await ai.loadStatus();
    await ai.loadSessions();
    if (!ai.current && ai.sessions[0]) await ai.selectSession(ai.sessions[0]);
  } catch (cause) {
    loadError.value = ai.error || "AI 服务初始化失败，请重试";
  } finally {
    initializing.value = false;
  }
}

function toggleSidebar() {
  if (window.matchMedia("(max-width: 900px)").matches) sidebarOpen.value = !sidebarOpen.value;
  else sidebarCollapsed.value = !sidebarCollapsed.value;
}

async function newSession() {
  if (ai.loading) return;
  try {
    await ai.createSession();
    sidebarOpen.value = false;
    input.value = "";
    await scrollToBottom();
  } catch {
    ElMessage.error(ai.error);
  }
}

async function selectSession(id: number) {
  const session = ai.sessions.find((item) => item.id === id);
  if (!session || session.id === ai.current?.id) return;
  try {
    await ai.selectSession(session);
    sidebarOpen.value = false;
    await scrollToBottom();
  } catch {
    ElMessage.error(ai.error);
  }
}

async function removeSession(id: number) {
  try {
    await ElMessageBox.confirm("删除后会话与消息将永久移除，确定继续吗？", "删除 AI 会话", {
      type: "warning",
      confirmButtonText: "删除",
      cancelButtonText: "取消",
    });
    await ai.deleteSession(id);
    ElMessage.success("AI 会话已删除");
    await scrollToBottom();
  } catch (cause) {
    if (cause !== "cancel" && cause !== "close") ElMessage.error(ai.error);
  }
}

async function sendText(content = input.value) {
  const message = content.trim();
  if (!message || ai.sending || !canAsk.value) return;
  try {
    if (!ai.current) await ai.createSession();
    await ai.sendMessage(message);
    input.value = "";
    await scrollToBottom();
  } catch {
    // store 已保留真实错误和未完成消息，输入保留以便重试。
  }
}

function sourcePath(source: { type: "PRODUCT" | "ARTICLE"; id: number }) {
  return source.type === "PRODUCT" ? `/products/${source.id}` : `/articles/${source.id}`;
}

function formatDate(value: string) {
  return new Date(value).toLocaleString("zh-CN", { dateStyle: "medium", timeStyle: "short" });
}

async function scrollToBottom() {
  await nextTick();
  if (messagesElement.value) messagesElement.value.scrollTop = messagesElement.value.scrollHeight;
}

watch(
  () => [messages.value.length, messages.value.at(-1)?.content, ai.sending],
  () => void scrollToBottom(),
  { flush: "post" },
);

onMounted(initialize);
</script>

<template>
  <main class="ai-page">
    <header class="ai-topbar">
      <RouterLink class="ai-brand" to="/">
        <span class="brand-mark">R</span>
        <span>
          <strong>机域 AI</strong>
          <small>JIYU TECHNICAL ASSISTANT</small>
        </span>
      </RouterLink>
      <div class="topbar-actions">
        <span class="status-pill" :class="{ offline: ai.status && !ai.status.configured }">
          <i />
          {{ statusText }}
        </span>
        <button class="sidebar-toggle" type="button" @click="toggleSidebar">会话</button>
        <RouterLink class="home-link" to="/">返回首页</RouterLink>
      </div>
    </header>

    <div class="ai-body" :class="{ 'sidebar-collapsed': sidebarCollapsed }">
      <button
        v-if="sidebarOpen"
        class="sidebar-overlay"
        type="button"
        aria-label="关闭会话列表"
        @click="sidebarOpen = false"
      />
      <aside class="ai-sidebar" :class="{ open: sidebarOpen }" aria-label="AI 会话列表">
        <div class="sidebar-heading">
          <div>
            <p>CONVERSATIONS</p>
            <h1>技术会话</h1>
          </div>
          <button type="button" :disabled="ai.loading || !canAsk" @click="newSession">新建</button>
        </div>
        <div class="session-list">
          <div
            v-for="session in ai.sessions"
            :key="session.id"
            class="session-row"
            :class="{ active: ai.current?.id === session.id }"
          >
            <button type="button" class="session-open" @click="selectSession(session.id)">
              <strong>{{ session.title }}</strong>
              <small>{{ formatDate(session.updatedAt) }}</small>
            </button>
            <button
              type="button"
              class="session-delete"
              :aria-label="`删除会话 ${session.title}`"
              @click.stop="removeSession(session.id)"
            >
              ×
            </button>
          </div>
          <div v-if="!ai.loading && !ai.sessions.length" class="sidebar-empty">
            <strong>还没有会话</strong>
            <span>创建一个会话开始技术问答。</span>
          </div>
        </div>
        <button class="mobile-close" type="button" @click="sidebarOpen = false">
          收起会话列表
        </button>
      </aside>

      <section class="ai-main">
        <div ref="messagesElement" class="ai-scroll">
          <div v-if="initializing" class="ai-state">正在连接 AI 服务…</div>
          <div v-else-if="loadError" class="ai-state">
            <h2>{{ loadError }}</h2>
            <el-button type="primary" @click="initialize">重新连接</el-button>
          </div>
          <div v-else-if="ai.status && !ai.status.configured" class="ai-state">
            <span class="ai-badge">AI UNCONFIGURED</span>
            <h2>AI 助手尚未配置</h2>
            <p>当前配额和会话状态来自正式 AI 服务，请先完成模型配置。</p>
          </div>
          <div v-else-if="!ai.current" class="ai-welcome">
            <span class="ai-badge">JIYU AI</span>
            <h2>把技术问题交给机域 AI。</h2>
            <p>会话、流式回答、停止生成、引用和配额均复用正式 AI 服务。</p>
            <button type="button" :disabled="ai.loading || !canAsk" @click="newSession">
              新建会话
            </button>
          </div>
          <div v-else class="message-list">
            <RouterLink
              v-if="ai.current.contextProductId"
              class="context-link"
              :to="`/products/${ai.current.contextProductId}`"
            >
              商品上下文 · 打开关联商品
            </RouterLink>
            <article
              v-for="message in messages"
              :key="message.id"
              class="ai-message"
              :class="message.role.toLowerCase()"
            >
              <div class="message-role">{{ message.role === "USER" ? "我" : "AI" }}</div>
              <div class="message-body">
                <div class="message-content" v-html="renderMarkdown(message.content)" />
                <span v-if="message.incomplete" class="incomplete">未完成回答</span>
                <div v-if="message.sources.length" class="source-list">
                  <span>引用来源</span>
                  <RouterLink
                    v-for="source in message.sources"
                    :key="`${source.type}-${source.id}`"
                    :to="sourcePath(source)"
                  >
                    {{ source.title }}
                  </RouterLink>
                </div>
              </div>
            </article>
            <div v-if="!messages.length" class="example-list">
              <p>可以这样开始：</p>
              <button
                v-for="example in examples"
                :key="example"
                type="button"
                :disabled="ai.sending || !canAsk"
                @click="sendText(example)"
              >
                {{ example }}
              </button>
            </div>
          </div>
          <p v-if="ai.error" class="ai-error">{{ ai.error }}</p>
        </div>

        <footer class="composer">
          <textarea
            v-model="input"
            maxlength="2000"
            :disabled="!canSend || ai.sending"
            placeholder="输入你的技术问题…"
            @keydown.enter.exact.prevent="sendText()"
          />
          <div class="composer-actions">
            <span>{{
              ai.status?.configured === false
                ? "模型未配置"
                : `剩余 ${ai.status?.dailyRemaining ?? 0} 次`
            }}</span>
            <button v-if="ai.sending" type="button" @click="ai.stopStreaming">停止生成</button>
            <button v-else type="button" :disabled="!canSend || !input.trim()" @click="sendText()">
              发送
            </button>
          </div>
        </footer>
      </section>
    </div>
  </main>
</template>

<style scoped>
.ai-page {
  display: grid;
  height: 100vh;
  grid-template-rows: 56px minmax(0, 1fr);
  overflow: hidden;
  color: var(--jiyu-color-ink);
  background: var(--jiyu-color-bg);
}
.ai-topbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--jiyu-space-md);
  padding: 0 var(--jiyu-space-md);
  border-bottom: 1px solid var(--jiyu-color-border);
  background: var(--jiyu-color-surface);
}
.ai-brand {
  display: inline-flex;
  align-items: center;
  gap: var(--jiyu-space-sm);
  color: var(--jiyu-color-primary-deep);
  text-decoration: none;
}
.brand-mark {
  display: grid;
  width: 34px;
  height: 34px;
  place-items: center;
  border: 1px solid var(--jiyu-color-ai);
  border-radius: var(--jiyu-radius-sm);
  color: var(--jiyu-color-ai);
  font-family: Georgia, serif;
  font-weight: 700;
  transform: rotate(-7deg);
}
.ai-brand > span:last-child {
  display: grid;
}
.ai-brand strong {
  font-size: var(--jiyu-font-title);
}
.ai-brand small {
  color: var(--jiyu-color-muted);
  font-size: 9px;
  letter-spacing: 0.08em;
}
.topbar-actions {
  display: flex;
  align-items: center;
  gap: var(--jiyu-space-sm);
}
.status-pill,
.ai-badge {
  display: inline-flex;
  align-items: center;
  gap: var(--jiyu-space-xs);
  padding: 4px var(--jiyu-space-sm);
  border-radius: var(--jiyu-radius-pill);
  color: var(--jiyu-color-ai);
  background: color-mix(in srgb, var(--jiyu-color-ai) 9%, var(--jiyu-color-surface));
  font-size: var(--jiyu-font-label);
}
.status-pill i {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: currentcolor;
}
.status-pill.offline {
  color: var(--jiyu-color-danger);
}
.sidebar-toggle,
.home-link {
  min-height: 34px;
  padding: 0 var(--jiyu-space-sm);
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-control);
  color: var(--jiyu-color-primary-deep);
  background: var(--jiyu-color-surface);
  text-decoration: none;
}
.sidebar-toggle {
  display: inline-flex;
  align-items: center;
  cursor: pointer;
}
.ai-body {
  position: relative;
  display: grid;
  min-height: 0;
  grid-template-columns: 280px minmax(0, 1fr);
}
.ai-sidebar {
  display: grid;
  min-height: 0;
  grid-template-rows: auto minmax(0, 1fr) auto;
  border-right: 1px solid var(--jiyu-color-border);
  background: var(--jiyu-color-surface);
}
.sidebar-heading {
  display: flex;
  align-items: end;
  justify-content: space-between;
  gap: var(--jiyu-space-sm);
  padding: var(--jiyu-space-md);
  border-bottom: 1px solid var(--jiyu-color-border);
}
.sidebar-heading p {
  margin: 0;
  color: var(--jiyu-color-ai);
  font-size: 10px;
  letter-spacing: 0.1em;
}
.sidebar-heading h1 {
  margin: 4px 0 0;
  color: var(--jiyu-color-primary-deep);
  font-size: 20px;
}
.sidebar-heading button,
.mobile-close {
  min-height: 32px;
  padding: 0 var(--jiyu-space-sm);
  border: 1px solid var(--jiyu-color-ai);
  border-radius: var(--jiyu-radius-control);
  color: var(--jiyu-color-ai);
  background: transparent;
  cursor: pointer;
}
.session-list {
  min-height: 0;
  overflow-y: auto;
  padding: var(--jiyu-space-sm);
}
.session-row {
  display: flex;
  width: 100%;
  align-items: center;
  justify-content: space-between;
  gap: var(--jiyu-space-sm);
  padding: var(--jiyu-space-sm);
  border: 1px solid transparent;
  border-radius: var(--jiyu-radius-sm);
  color: inherit;
  background: transparent;
}
.session-open {
  display: grid;
  min-width: 0;
  flex: 1;
  gap: 3px;
  padding: 0;
  border: 0;
  color: inherit;
  background: transparent;
  cursor: pointer;
  text-align: left;
}
.session-row:hover,
.session-row.active {
  border-color: color-mix(in srgb, var(--jiyu-color-ai) 35%, var(--jiyu-color-border));
  background: color-mix(in srgb, var(--jiyu-color-ai) 7%, var(--jiyu-color-surface));
}
.session-row strong {
  overflow: hidden;
  color: var(--jiyu-color-primary-deep);
  text-overflow: ellipsis;
  white-space: nowrap;
}
.session-row small {
  color: var(--jiyu-color-muted);
  font-size: 10px;
}
.session-delete {
  padding: 0 var(--jiyu-space-xs);
  border: 0;
  color: var(--jiyu-color-muted);
  background: transparent;
  cursor: pointer;
  font-size: 18px;
}
.session-delete:hover {
  color: var(--jiyu-color-danger);
}
.sidebar-empty {
  display: grid;
  gap: var(--jiyu-space-xs);
  padding: var(--jiyu-space-xl) var(--jiyu-space-md);
  color: var(--jiyu-color-muted);
  text-align: center;
}
.sidebar-empty strong {
  color: var(--jiyu-color-primary-deep);
}
.mobile-close {
  display: none;
  margin: var(--jiyu-space-sm);
}
.ai-main {
  display: grid;
  min-width: 0;
  min-height: 0;
  grid-template-rows: minmax(0, 1fr) auto;
  background: var(--jiyu-color-bg);
}
.ai-scroll {
  min-height: 0;
  overflow-y: auto;
  padding: var(--jiyu-space-xl) clamp(var(--jiyu-space-md), 5vw, 72px);
  scroll-behavior: smooth;
}
.ai-state,
.ai-welcome {
  display: grid;
  min-height: 100%;
  place-content: center;
  justify-items: center;
  gap: var(--jiyu-space-sm);
  color: var(--jiyu-color-muted);
  text-align: center;
}
.ai-state h2,
.ai-welcome h2 {
  margin: 0;
  color: var(--jiyu-color-primary-deep);
  font-size: clamp(26px, 4vw, 44px);
}
.ai-state p,
.ai-welcome p {
  max-width: 620px;
  margin: 0;
  line-height: var(--jiyu-line-body);
}
.ai-welcome button {
  min-height: 40px;
  margin-top: var(--jiyu-space-sm);
  padding: 0 var(--jiyu-space-lg);
  border: 0;
  border-radius: var(--jiyu-radius-control);
  color: var(--jiyu-color-on-dark);
  background: var(--jiyu-color-ai);
  cursor: pointer;
}
.message-list {
  display: grid;
  max-width: 920px;
  margin: 0 auto;
  gap: var(--jiyu-space-xl);
}
.context-link {
  justify-self: start;
  padding: var(--jiyu-space-xs) var(--jiyu-space-sm);
  border: 1px solid color-mix(in srgb, var(--jiyu-color-ai) 30%, var(--jiyu-color-border));
  border-radius: var(--jiyu-radius-pill);
  color: var(--jiyu-color-ai);
  background: color-mix(in srgb, var(--jiyu-color-ai) 8%, var(--jiyu-color-surface));
  font-size: var(--jiyu-font-label);
  text-decoration: none;
}
.ai-message {
  display: grid;
  grid-template-columns: 38px minmax(0, 1fr);
  gap: var(--jiyu-space-md);
  align-items: start;
}
.message-role {
  display: grid;
  width: 38px;
  height: 38px;
  place-items: center;
  border-radius: 50%;
  color: var(--jiyu-color-on-dark);
  background: var(--jiyu-color-ai);
  font-size: var(--jiyu-font-label);
  font-weight: var(--jiyu-font-weight-title);
}
.ai-message.assistant .message-role {
  color: var(--jiyu-color-ai);
  background: color-mix(in srgb, var(--jiyu-color-ai) 12%, var(--jiyu-color-surface));
}
.message-body {
  min-width: 0;
  padding: var(--jiyu-space-md);
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-card);
  background: var(--jiyu-color-surface);
}
.ai-message.user .message-body {
  background: color-mix(in srgb, var(--jiyu-color-ai) 6%, var(--jiyu-color-surface));
}
.message-content {
  overflow-wrap: anywhere;
  line-height: 1.85;
}
.message-content :deep(p) {
  margin: 0 0 var(--jiyu-space-sm);
}
.message-content :deep(p:last-child) {
  margin-bottom: 0;
}
.message-content :deep(pre) {
  overflow-x: auto;
  padding: var(--jiyu-space-md);
  border-radius: var(--jiyu-radius-sm);
  background: var(--jiyu-color-surface-soft);
}
.message-content :deep(a) {
  color: var(--jiyu-color-ai);
}
.message-content :deep(img) {
  max-width: 100%;
  border-radius: var(--jiyu-radius-sm);
}
.incomplete {
  display: inline-block;
  margin-top: var(--jiyu-space-sm);
  color: var(--jiyu-color-warning);
  font-size: var(--jiyu-font-label);
}
.source-list {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: var(--jiyu-space-xs);
  margin-top: var(--jiyu-space-md);
  padding-top: var(--jiyu-space-sm);
  border-top: 1px solid var(--jiyu-color-border);
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
}
.source-list a {
  padding: 3px var(--jiyu-space-sm);
  border-radius: var(--jiyu-radius-pill);
  color: var(--jiyu-color-ai);
  background: color-mix(in srgb, var(--jiyu-color-ai) 8%, var(--jiyu-color-surface));
  text-decoration: none;
}
.example-list {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: var(--jiyu-space-sm);
  padding-top: var(--jiyu-space-xl);
  border-top: 1px solid var(--jiyu-color-border);
}
.example-list p {
  grid-column: 1 / -1;
  margin: 0;
  color: var(--jiyu-color-muted);
}
.example-list button {
  padding: var(--jiyu-space-md);
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-card);
  color: var(--jiyu-color-primary-deep);
  background: var(--jiyu-color-surface);
  cursor: pointer;
  text-align: left;
}
.ai-error {
  max-width: 920px;
  margin: var(--jiyu-space-lg) auto 0;
  color: var(--jiyu-color-danger);
  text-align: center;
}
.composer {
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto;
  gap: var(--jiyu-space-sm);
  padding: var(--jiyu-space-md) clamp(var(--jiyu-space-md), 5vw, 72px);
  border-top: 1px solid var(--jiyu-color-border);
  background: var(--jiyu-color-surface);
}
.composer textarea {
  min-height: 48px;
  max-height: 140px;
  padding: var(--jiyu-space-sm) var(--jiyu-space-md);
  border: 1px solid var(--jiyu-color-border-strong);
  border-radius: var(--jiyu-radius-control);
  color: var(--jiyu-color-ink);
  background: var(--jiyu-color-bg);
  font: inherit;
  resize: vertical;
}
.composer-actions {
  display: grid;
  align-content: center;
  justify-items: end;
  gap: var(--jiyu-space-xs);
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
}
.composer-actions button {
  min-width: 84px;
  min-height: 34px;
  border: 0;
  border-radius: var(--jiyu-radius-control);
  color: var(--jiyu-color-on-dark);
  background: var(--jiyu-color-ai);
  cursor: pointer;
}
.composer-actions button:disabled {
  cursor: not-allowed;
  opacity: 0.5;
}
.sidebar-overlay {
  display: none;
}
@media (min-width: 901px) {
  .ai-body.sidebar-collapsed {
    grid-template-columns: 0 minmax(0, 1fr);
  }
  .ai-body.sidebar-collapsed .ai-sidebar {
    display: none;
  }
}
@media (max-width: 900px) {
  .sidebar-toggle {
    display: inline-flex;
    align-items: center;
  }
  .ai-body {
    grid-template-columns: 1fr;
  }
  .ai-sidebar {
    position: fixed;
    z-index: 40;
    top: 56px;
    bottom: 0;
    left: 0;
    width: min(86vw, 320px);
    transform: translateX(-105%);
    box-shadow: 18px 0 50px rgb(23 50 77 / 18%);
    transition: transform var(--jiyu-motion-duration-ease) var(--jiyu-motion-ease-out);
  }
  .ai-sidebar.open {
    transform: translateX(0);
  }
  .sidebar-overlay {
    position: fixed;
    z-index: 30;
    inset: 56px 0 0;
    display: block;
    border: 0;
    background: rgb(10 30 45 / 32%);
  }
  .mobile-close {
    display: block;
  }
}
@media (max-width: 640px) {
  .ai-topbar {
    padding: 0 var(--jiyu-space-sm);
  }
  .ai-brand small,
  .status-pill {
    display: none;
  }
  .home-link {
    min-width: 64px;
    padding: 0 var(--jiyu-space-xs);
  }
  .ai-scroll {
    padding: var(--jiyu-space-lg) var(--jiyu-space-sm);
  }
  .message-list {
    gap: var(--jiyu-space-lg);
  }
  .ai-message {
    grid-template-columns: 30px minmax(0, 1fr);
    gap: var(--jiyu-space-sm);
  }
  .message-role {
    width: 30px;
    height: 30px;
  }
  .example-list {
    grid-template-columns: 1fr;
  }
  .composer {
    grid-template-columns: 1fr;
    padding: var(--jiyu-space-sm);
  }
  .composer-actions {
    grid-template-columns: 1fr auto;
    align-items: center;
    justify-items: start;
  }
}
@media (prefers-reduced-motion: reduce) {
  .ai-sidebar,
  .ai-scroll {
    transition: none;
    scroll-behavior: auto;
  }
}
</style>
