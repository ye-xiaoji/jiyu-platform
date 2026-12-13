<script setup lang="ts">
import AiProposalCard from "../../components/AiProposalCard.vue";
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from "vue";
import { ElMessage, ElMessageBox } from "element-plus";
import { useAiStore } from "../../stores/ai";
import { renderMarkdown } from "../../utils/markdown";

const ai = useAiStore();
const input = ref("");
const initializing = ref(true);
const loadError = ref("");
const sidebarOpen = ref(false);
const sidebarCollapsed = ref(false);
const sidebarToggle = ref<HTMLButtonElement>();
const sidebarElement = ref<HTMLElement>();
const mobileQuery = window.matchMedia("(max-width: 900px)");
const narrowViewport = ref(mobileQuery.matches);
const messagesElement = ref<HTMLElement>();
const examples = [
  { label: "产品选型", text: "如何选择桌面机械臂的负载与重复定位精度？" },
  { label: "开发排查", text: "ROS2 节点启动不稳定，应该从哪些方向排查？" },
  { label: "视觉标定", text: "视觉标定时如何降低光照变化对结果的影响？" },
];

const canAsk = computed(() => Boolean(ai.status?.configured && ai.status.dailyRemaining > 0));
const canSend = computed(
  () => canAsk.value && !initializing.value && !loadError.value && !ai.loading,
);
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
  if (narrowViewport.value) {
    if (sidebarOpen.value) closeSidebar();
    else {
      sidebarOpen.value = true;
      void nextTick(() =>
        sidebarElement.value?.querySelector<HTMLButtonElement>("button:not(:disabled)")?.focus(),
      );
    }
  } else sidebarCollapsed.value = !sidebarCollapsed.value;
}
function closeSidebar() {
  sidebarOpen.value = false;
  sidebarToggle.value?.focus();
}
function onViewportChange(event: MediaQueryListEvent) {
  narrowViewport.value = event.matches;
  sidebarOpen.value = false;
}
function trapSidebarFocus(event: KeyboardEvent) {
  if (!narrowViewport.value || !sidebarOpen.value || event.key !== "Tab") return;
  const buttons =
    sidebarElement.value?.querySelectorAll<HTMLButtonElement>("button:not(:disabled)");
  if (!buttons?.length) return;
  const first = buttons[0],
    last = buttons[buttons.length - 1];
  if (event.shiftKey && document.activeElement === first) {
    event.preventDefault();
    last?.focus();
  } else if (!event.shiftKey && document.activeElement === last) {
    event.preventDefault();
    first?.focus();
  }
}
function onComposerKeydown(event: KeyboardEvent) {
  if (
    event.key === "Enter" &&
    !event.shiftKey &&
    !event.ctrlKey &&
    !event.altKey &&
    !event.metaKey &&
    !event.isComposing
  ) {
    event.preventDefault();
    void sendText();
  }
}

async function newSession() {
  if (ai.loading || ai.sending || !canAsk.value) return;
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
  if (ai.loading || ai.sending) return;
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
  if (ai.loading || ai.sending) return;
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
  if (!message || ai.sending || !canSend.value) return;
  try {
    if (!ai.current) await ai.createSession();
    await ai.sendMessage(message);
    input.value = "";
    await scrollToBottom();
  } catch {
    // store 已保留真实错误和未完成消息，输入保留以便重试。
  }
}

function sourcePath(source: { type: "PRODUCT" | "ARTICLE" | "MANUAL"; id: number }) {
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

onMounted(() => {
  mobileQuery.addEventListener("change", onViewportChange);
  void initialize();
});
onBeforeUnmount(() => mobileQuery.removeEventListener("change", onViewportChange));
</script>

<template>
  <main class="ai-page" @keydown.esc="sidebarOpen && closeSidebar()" @keydown="trapSidebarFocus">
    <header class="ai-topbar">
      <RouterLink class="ai-brand" to="/" aria-label="机域首页">
        <span class="brand-mark" aria-hidden="true">R<span /></span>
        <span
          ><strong
            >机域 AI<span class="brand-divider">/</span
            ><span class="brand-description">技术助手</span></strong
          ><small>ROBOTICS &amp; AI</small></span
        >
      </RouterLink>
      <div class="topbar-actions">
        <span
          class="status-pill"
          :class="{
            offline: ai.status && (!ai.status.configured || ai.status.dailyRemaining === 0),
          }"
          role="status"
          ><i aria-hidden="true" />{{ statusText }}</span
        >
        <button
          ref="sidebarToggle"
          class="mobile-sidebar-toggle"
          type="button"
          aria-label="打开会话列表"
          aria-controls="ai-session-sidebar"
          :aria-expanded="sidebarOpen"
          @click="toggleSidebar"
        >
          <svg viewBox="0 0 24 24" aria-hidden="true">
            <rect x="3" y="4" width="18" height="16" rx="3" />
            <path d="M9 4v16M5.5 8h1M5.5 12h1" />
          </svg>
        </button>
        <RouterLink class="home-link" to="/" aria-label="返回首页"
          ><svg viewBox="0 0 24 24" aria-hidden="true">
            <path d="m3 11 9-8 9 8M5 9v12h14V9M9 21v-7h6v7" /></svg
          ><span>返回首页</span></RouterLink
        >
      </div>
    </header>
    <div class="ai-body" :class="{ 'sidebar-collapsed': sidebarCollapsed }">
      <button
        v-if="sidebarOpen"
        class="sidebar-overlay"
        type="button"
        aria-label="关闭会话列表"
        tabindex="-1"
        @click="closeSidebar"
      />
      <aside
        id="ai-session-sidebar"
        ref="sidebarElement"
        class="ai-sidebar"
        :class="{ open: sidebarOpen }"
        aria-label="AI 会话列表"
        :role="narrowViewport && sidebarOpen ? 'dialog' : undefined"
        :aria-modal="narrowViewport && sidebarOpen ? true : undefined"
        :inert="narrowViewport && !sidebarOpen"
      >
        <div class="sidebar-heading">
          <div class="sidebar-title-row">
            <div class="sidebar-title">
              <h2>你的会话</h2>
              <span>{{ ai.sessions.length }}</span>
            </div>
            <button
              class="sidebar-collapse"
              type="button"
              :aria-label="sidebarCollapsed ? '展开会话列表' : '收起会话列表'"
              aria-controls="ai-session-sidebar"
              :aria-expanded="narrowViewport ? sidebarOpen : !sidebarCollapsed"
              @click="toggleSidebar"
            >
              <svg viewBox="0 0 24 24" aria-hidden="true">
                <path d="M9 4v16M5 7l4-3 4 3M5 17l4 3 4-3" />
              </svg>
            </button>
          </div>
          <button
            class="new-session"
            type="button"
            :disabled="ai.loading || ai.sending || !canAsk || initializing"
            @click="newSession"
          >
            <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M12 5v14M5 12h14" /></svg>新建会话
          </button>
        </div>
        <div class="session-list" :aria-busy="ai.loading">
          <div
            v-for="session in ai.sessions"
            :key="session.id"
            class="session-row"
            :class="{ active: ai.current?.id === session.id }"
          >
            <button
              type="button"
              class="session-open"
              :disabled="ai.loading || ai.sending"
              :aria-current="ai.current?.id === session.id ? 'true' : undefined"
              @click="selectSession(session.id)"
            >
              <svg viewBox="0 0 24 24" aria-hidden="true">
                <path d="M5 4h14a2 2 0 0 1 2 2v10a2 2 0 0 1-2 2H9l-6 3V6a2 2 0 0 1 2-2Z" />
                <path d="M7 9h10M7 13h6" />
              </svg>
              <span
                ><strong>{{ session.title }}</strong
                ><small>{{ formatDate(session.updatedAt) }}</small></span
              >
            </button>
            <button
              type="button"
              class="session-delete"
              :disabled="ai.loading || ai.sending"
              :aria-label="`删除会话 ${session.title}`"
              @click.stop="removeSession(session.id)"
            >
              <svg viewBox="0 0 24 24" aria-hidden="true">
                <path d="M3 6h18M9 6V3h6v3M5 6l1 15h12l1-15M10 10v7M14 10v7" />
              </svg>
            </button>
          </div>
          <div v-if="!ai.loading && !ai.sessions.length" class="sidebar-empty">
            <strong>还没有会话</strong><span>从一个技术问题开始，<br />让想法慢慢成形。</span>
          </div>
        </div>
        <div class="sidebar-footer">
          <span class="sidebar-spark" aria-hidden="true"
            ><svg viewBox="0 0 24 24">
              <path
                d="m10 3 2.4 6.6L19 12l-6.6 2.4L10 21l-2.4-6.6L1 12l6.6-2.4L10 3Zm9-3 1.3 3.7L24 5l-3.7 1.3L19 10l-1.3-3.7L14 5l3.7-1.3L19 0Z"
              /></svg
          ></span>
          <div><strong>陪你探索，助你创造</strong><span>从产品选型，到技术实践</span></div>
        </div>
        <button class="mobile-close" type="button" @click="closeSidebar">收起会话列表</button>
      </aside>
      <section class="ai-main" aria-labelledby="chat-title">
        <header class="chat-heading">
          <div>
            <h1 id="chat-title">{{ ai.current?.title || "技术助手" }}</h1>
            <span>{{ ai.sending ? "正在生成回答…" : "机域 AI" }}</span>
          </div>
          <RouterLink
            v-if="ai.current?.contextProductId"
            class="context-link"
            :to="`/products/${ai.current.contextProductId}`"
            ><svg viewBox="0 0 24 24" aria-hidden="true">
              <path d="m12 3 9 5-9 5-9-5 9-5ZM3 8v9l9 5 9-5V8M12 13v9" /></svg
            >关联商品<svg viewBox="0 0 24 24" aria-hidden="true">
              <path d="M6 18 18 6M6 6h12v12" /></svg
          ></RouterLink>
        </header>
        <div ref="messagesElement" class="ai-scroll">
          <div v-if="initializing" class="ai-state" role="status">
            <span class="connecting-spinner" aria-hidden="true" />
            <h2>正在连接 AI 服务…</h2>
          </div>
          <div v-else-if="loadError" class="ai-state" role="alert">
            <h2>{{ loadError }}</h2>
            <p>连接暂时中断，可以重新尝试。</p>
            <el-button type="primary" @click="initialize">重新连接</el-button>
          </div>
          <div v-else-if="ai.status && !ai.status.configured" class="ai-state">
            <h2>AI 助手尚未配置</h2>
            <p>请联系管理员完成模型配置后，再开始技术问答。</p>
          </div>
          <div v-else-if="!messages.length" class="ai-welcome">
            <span class="welcome-spark" aria-hidden="true"
              ><svg viewBox="0 0 24 24">
                <path
                  d="m10 3 2.4 6.6L19 12l-6.6 2.4L10 21l-2.4-6.6L1 12l6.6-2.4L10 3Zm9-3 1.3 3.7L24 5l-3.7 1.3L19 10l-1.3-3.7L14 5l3.7-1.3L19 0Z"
                /></svg
            ></span>
            <h2>你好，今天想探索什么？</h2>
            <p>聊聊产品选型、开发实践，<br class="mobile-break" />或一起梳理一个技术问题。</p>
            <div class="example-list">
              <button
                v-for="example in examples"
                :key="example.text"
                type="button"
                :disabled="ai.sending || !canSend"
                @click="sendText(example.text)"
              >
                <span class="example-label">{{ example.label }}</span
                ><span class="example-question">{{ example.text }}</span
                ><svg viewBox="0 0 24 24" aria-hidden="true">
                  <path d="M4 12h16m-6-6 6 6-6 6" />
                </svg>
              </button>
            </div>
          </div>
          <div v-else class="message-list">
            <article
              v-for="message in messages"
              :key="message.id"
              class="ai-message"
              :class="message.role.toLowerCase()"
            >
              <div class="message-role" aria-hidden="true">
                <svg v-if="message.role === 'ASSISTANT'" viewBox="0 0 24 24">
                  <path
                    d="m10 3 2.4 6.6L19 12l-6.6 2.4L10 21l-2.4-6.6L1 12l6.6-2.4L10 3Zm9-3 1.3 3.7L24 5l-3.7 1.3L19 10l-1.3-3.7L14 5l3.7-1.3L19 0Z"
                  /></svg
                ><svg v-else viewBox="0 0 24 24">
                  <circle cx="12" cy="8" r="4" />
                  <path d="M4 21v-2a8 8 0 0 1 16 0v2" />
                </svg>
              </div>
              <div class="message-body">
                <span class="message-label">{{ message.role === "USER" ? "你" : "机域 AI" }}</span>
                <div
                  v-if="ai.sending && message.role === 'ASSISTANT' && !message.content"
                  class="thinking"
                  role="status"
                >
                  <span /><span /><span /><span class="thinking-label">正在思考…</span>
                </div>
                <div class="message-content" v-html="renderMarkdown(message.content)" />
                <span v-if="message.incomplete" class="incomplete">未完成回答</span>
                <AiProposalCard
                  v-if="message.role === 'ASSISTANT' && message.proposedAction"
                  :key="message.id"
                  :proposed-action="message.proposedAction"
                />
                <div v-if="message.sources.length" class="source-list">
                  <span>参考来源</span>
                  <template v-for="source in message.sources" :key="`${source.type}-${source.id}`">
                    <RouterLink v-if="source.type !== 'MANUAL'" :to="sourcePath(source)"
                      ><svg viewBox="0 0 24 24" aria-hidden="true">
                        <path d="M14 3H5v18h14V8l-5-5ZM14 3v5h5M8 12h8M8 16h6" /></svg
                      >{{ source.title
                      }}<svg viewBox="0 0 24 24" aria-hidden="true">
                        <path d="M6 18 18 6M6 6h12v12" /></svg
                    ></RouterLink>
                    <span v-else class="source-manual" :title="`厂商手册：${source.title}`"
                      ><svg viewBox="0 0 24 24" aria-hidden="true">
                        <path d="M14 3H5v18h14V8l-5-5ZM14 3v5h5M8 12h8M8 16h6" /></svg
                      >{{ source.title }} · 手册</span
                    >
                  </template>
                </div>
              </div>
            </article>
          </div>
          <p v-if="ai.error && !loadError" class="ai-error" role="alert">{{ ai.error }}</p>
        </div>
        <footer class="composer">
          <div class="composer-box">
            <textarea
              v-model="input"
              rows="2"
              maxlength="2000"
              aria-label="你的技术问题"
              :disabled="!canSend || ai.sending"
              placeholder="输入你的技术问题，和机域 AI 一起探索…"
              @keydown="onComposerKeydown"
            />
            <div class="composer-actions">
              <span class="composer-quota">{{
                ai.status?.configured === false
                  ? "模型未配置"
                  : `今日剩余 ${ai.status?.dailyRemaining ?? 0} 次`
              }}</span
              ><span class="input-count">{{ input.length }} / 2,000</span>
              <button v-if="ai.sending" class="stop-button" type="button" @click="ai.stopStreaming">
                <svg viewBox="0 0 24 24" aria-hidden="true">
                  <rect x="6" y="6" width="12" height="12" rx="2" /></svg
                >停止生成
              </button>
              <button
                v-else
                class="send-button"
                type="button"
                :disabled="!canSend || !input.trim()"
                @click="sendText()"
              >
                <span>发送</span
                ><svg viewBox="0 0 24 24" aria-hidden="true">
                  <path d="M12 20V4m-6 6 6-6 6 6" />
                </svg>
              </button>
            </div>
          </div>
          <div class="composer-hint">
            <span>Enter 发送 · Shift + Enter 换行</span
            ><span
              v-if="ai.status?.configured && ai.status.dailyRemaining === 0"
              class="quota-empty"
              >今日次数已用完</span
            >
          </div>
        </footer>
      </section>
    </div>
  </main>
</template>
<style scoped>
.ai-page {
  --ai-bar-height: 64px;
  display: grid;
  height: 100vh;
  height: 100dvh;
  grid-template-rows: var(--ai-bar-height) minmax(0, 1fr);
  overflow: hidden;
  color: var(--jiyu-color-ink);
  background: var(--jiyu-color-bg);
}
svg {
  width: 20px;
  height: 20px;
  flex: 0 0 auto;
  fill: none;
  stroke: currentColor;
  stroke-width: 1.6;
  stroke-linecap: round;
  stroke-linejoin: round;
}
button {
  cursor: pointer;
}
button:disabled {
  cursor: not-allowed;
  opacity: 0.5;
}
.ai-topbar {
  position: relative;
  z-index: 45;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--jiyu-space-sm);
  padding: 0 var(--jiyu-space-md);
  border-bottom: 1px solid var(--jiyu-color-border);
  background: var(--jiyu-color-surface);
}
.ai-brand {
  display: flex;
  align-items: center;
  gap: 10px;
  min-width: 0;
  color: var(--jiyu-color-primary-deep);
  text-decoration: none;
}
.brand-mark {
  position: relative;
  display: grid;
  width: 38px;
  height: 38px;
  flex: 0 0 auto;
  place-items: center;
  border-radius: 9px;
  color: var(--jiyu-color-on-dark);
  background: var(--jiyu-color-primary-deep);
  font-family: Georgia, serif;
  font-size: 1.7rem;
  line-height: 1;
}
.brand-mark > span {
  position: absolute;
  width: 5px;
  height: 5px;
  right: 4px;
  bottom: 4px;
  border-radius: 50%;
  background: var(--jiyu-color-cyan);
}
.ai-brand > span:last-child {
  display: grid;
  gap: 2px;
}
.ai-brand strong {
  font-size: 1.05rem;
  white-space: nowrap;
}
.brand-divider,
.brand-description {
  display: none;
}
.ai-brand small {
  color: var(--jiyu-color-muted);
  font-size: 0.6rem;
  letter-spacing: 0.12em;
}
.topbar-actions {
  display: flex;
  align-items: center;
  gap: 6px;
}
.status-pill {
  display: none;
  align-items: center;
  gap: 8px;
  padding: 7px 12px;
  border-radius: var(--jiyu-radius-pill);
  color: var(--jiyu-color-success);
  background: var(--jiyu-color-success-soft);
  font-size: var(--jiyu-font-label);
  font-variant-numeric: tabular-nums;
}
.status-pill i {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: currentColor;
}
.status-pill.offline {
  color: var(--jiyu-color-warning);
  background: var(--jiyu-color-warning-soft);
}
.home-link {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  min-width: 44px;
  min-height: 44px;
  padding: 0 10px;
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-control);
  color: var(--jiyu-color-primary-deep);
  background: var(--jiyu-color-surface);
  text-decoration: none;
  font-size: var(--jiyu-font-label);
}
.mobile-sidebar-toggle {
  display: inline-grid;
  width: 44px;
  height: 44px;
  place-items: center;
  padding: 0;
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-control);
  color: var(--jiyu-color-primary-deep);
  background: var(--jiyu-color-surface);
}
.mobile-sidebar-toggle:hover {
  background: var(--jiyu-color-surface-soft);
}
.home-link span {
  display: none;
}
.home-link:hover {
  background: var(--jiyu-color-surface-soft);
}
.ai-body {
  position: relative;
  display: grid;
  min-height: 0;
  grid-template-columns: minmax(0, 1fr);
}
.ai-sidebar {
  position: fixed;
  z-index: 40;
  top: var(--ai-bar-height);
  bottom: 0;
  left: 0;
  display: grid;
  width: min(86vw, 320px);
  min-height: 0;
  grid-template-rows: auto minmax(0, 1fr) auto auto;
  border-right: 1px solid var(--jiyu-color-border);
  background: var(--jiyu-color-bg);
  transform: translateX(-105%);
  transition: transform var(--jiyu-motion-duration-ease) var(--jiyu-motion-ease-out);
}
.ai-sidebar.open {
  transform: translateX(0);
}
.sidebar-heading {
  padding: 24px 16px 16px;
}
.sidebar-title-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  margin-bottom: 16px;
}
.sidebar-title {
  display: flex;
  align-items: center;
  gap: 8px;
}
.sidebar-collapse {
  display: grid;
  width: 44px;
  height: 44px;
  place-items: center;
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-sm);
  color: var(--jiyu-color-muted);
  background: var(--jiyu-color-surface);
}
.sidebar-collapse:hover {
  color: var(--jiyu-color-primary);
  background: var(--jiyu-color-surface-soft);
}
.sidebar-collapse svg {
  width: 19px;
  height: 19px;
  transition: transform var(--jiyu-motion-duration-fast);
}
.sidebar-title h2 {
  margin: 0;
  color: var(--jiyu-color-primary-deep);
  font-size: 1rem;
}
.sidebar-title > span {
  display: grid;
  min-width: 22px;
  height: 22px;
  padding: 0 4px;
  place-items: center;
  border-radius: var(--jiyu-radius-xs);
  color: var(--jiyu-color-muted);
  background: var(--jiyu-color-border);
  font-size: 0.75rem;
}
.new-session {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 9px;
  width: 100%;
  min-height: 46px;
  border: 0;
  border-radius: var(--jiyu-radius-sm);
  color: var(--jiyu-color-on-dark);
  background: var(--jiyu-color-primary-deep);
  font-weight: 600;
  font-size: var(--jiyu-font-label);
}
.new-session:hover:not(:disabled) {
  background: var(--jiyu-color-primary);
}
.session-list {
  min-height: 0;
  overflow-y: auto;
  padding: 0 10px;
  scrollbar-width: thin;
  scrollbar-color: var(--jiyu-color-border-strong) transparent;
}
.session-row {
  display: flex;
  width: 100%;
  align-items: center;
  gap: 2px;
  margin: 4px 0;
  padding: 8px 4px 8px 10px;
  border: 1px solid transparent;
  border-radius: var(--jiyu-radius-sm);
}
.session-row:hover {
  background: var(--jiyu-color-surface);
}
.session-row.active {
  border-color: var(--jiyu-color-border-strong);
  background: var(--jiyu-color-surface);
}
.session-open {
  display: flex;
  align-items: flex-start;
  gap: 9px;
  min-width: 0;
  min-height: 48px;
  flex: 1;
  padding: 4px 0;
  border: 0;
  color: var(--jiyu-color-muted);
  background: transparent;
  text-align: left;
}
.session-open > svg {
  width: 17px;
  height: 17px;
  margin-top: 3px;
}
.session-row.active .session-open > svg {
  color: var(--jiyu-color-primary);
}
.session-open > span {
  display: grid;
  min-width: 0;
  gap: 4px;
}
.session-open strong {
  overflow: hidden;
  color: var(--jiyu-color-primary-deep);
  font-size: var(--jiyu-font-label);
  font-weight: 600;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.session-open small {
  color: var(--jiyu-color-muted);
  font-size: 0.7rem;
}
.session-delete {
  display: grid;
  width: 44px;
  min-height: 44px;
  place-items: center;
  flex: 0 0 auto;
  padding: 0;
  border: 0;
  border-radius: var(--jiyu-radius-xs);
  color: var(--jiyu-color-muted);
  background: transparent;
}
.session-delete svg {
  width: 16px;
  height: 16px;
}
.session-delete:hover:not(:disabled) {
  color: var(--jiyu-color-danger);
  background: var(--jiyu-color-danger-soft);
}
.sidebar-empty {
  display: grid;
  gap: 8px;
  padding: 32px 12px;
  color: var(--jiyu-color-muted);
  text-align: center;
  font-size: var(--jiyu-font-label);
}
.sidebar-empty strong {
  color: var(--jiyu-color-primary-deep);
}
.sidebar-footer {
  display: flex;
  align-items: center;
  gap: 10px;
  margin: 12px 16px;
  padding: 16px 0 4px;
  border-top: 1px solid var(--jiyu-color-border);
}
.sidebar-spark {
  display: grid;
  width: 32px;
  height: 32px;
  place-items: center;
  border-radius: 50%;
  color: var(--jiyu-color-primary);
  background: var(--jiyu-color-mint);
}
.sidebar-spark svg {
  fill: currentColor;
  stroke: none;
}
.sidebar-footer > div {
  display: grid;
  gap: 3px;
}
.sidebar-footer strong {
  color: var(--jiyu-color-primary-deep);
  font-size: 0.75rem;
}
.sidebar-footer > div > span {
  color: var(--jiyu-color-muted);
  font-size: 0.7rem;
}
.mobile-close {
  min-height: 44px;
  margin: 0 16px 16px;
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-sm);
  color: var(--jiyu-color-primary-deep);
  background: var(--jiyu-color-surface);
}
.sidebar-overlay {
  position: fixed;
  z-index: 30;
  inset: var(--ai-bar-height) 0 0;
  border: 0;
  background: rgb(23 50 77 / 32%);
}
.ai-main {
  display: grid;
  min-width: 0;
  min-height: 0;
  grid-template-rows: auto minmax(0, 1fr) auto;
  background:
    radial-gradient(
      ellipse at 85% 0%,
      color-mix(in srgb, var(--jiyu-color-ai) 7%, transparent),
      transparent 50%
    ),
    radial-gradient(
      ellipse at 0% 100%,
      color-mix(in srgb, var(--jiyu-color-cyan) 13%, transparent),
      transparent 50%
    ),
    var(--jiyu-color-surface);
}
.chat-heading {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  min-height: 64px;
  padding: 10px 16px;
  border-bottom: 1px solid color-mix(in srgb, var(--jiyu-color-border) 65%, transparent);
}
.chat-heading > div {
  min-width: 0;
}
.chat-heading h1 {
  margin: 0;
  overflow: hidden;
  color: var(--jiyu-color-primary-deep);
  font-size: var(--jiyu-font-label);
  font-weight: 600;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.chat-heading > div > span {
  color: var(--jiyu-color-muted);
  font-size: 0.7rem;
}
.context-link {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  flex: 0 0 auto;
  min-height: 44px;
  padding: 0 9px;
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-pill);
  color: var(--jiyu-color-primary);
  background: var(--jiyu-color-surface);
  text-decoration: none;
  font-size: 0.75rem;
}
.context-link svg {
  width: 14px;
  height: 14px;
}
.ai-scroll {
  min-height: 0;
  overflow-y: auto;
  overflow-x: hidden;
  padding: 24px 16px;
  scroll-behavior: smooth;
  scrollbar-width: thin;
  scrollbar-color: var(--jiyu-color-border-strong) transparent;
}
.ai-state {
  display: flex;
  min-height: 100%;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 16px;
  color: var(--jiyu-color-muted);
  text-align: center;
}
.ai-state h2 {
  margin: 0;
  color: var(--jiyu-color-primary-deep);
  font-size: clamp(1.35rem, 3vw, 2rem);
}
.ai-state p {
  margin: 0;
  max-width: 40ch;
}
.connecting-spinner {
  width: 26px;
  height: 26px;
  border: 2px solid var(--jiyu-color-border);
  border-top-color: var(--jiyu-color-primary);
  border-radius: 50%;
  animation: spin 900ms linear infinite;
}
@keyframes spin {
  to {
    transform: rotate(360deg);
  }
}
.ai-welcome {
  display: flex;
  width: min(100%, 740px);
  min-height: 100%;
  margin: 0 auto;
  flex-direction: column;
  justify-content: center;
  align-items: center;
  text-align: center;
}
.welcome-spark {
  display: grid;
  width: 68px;
  height: 68px;
  margin-bottom: 24px;
  place-items: center;
  border-radius: var(--jiyu-radius-lg);
  color: var(--jiyu-color-cyan);
  background: var(--jiyu-background-dark-panel);
  box-shadow: 0 10px 24px rgb(23 50 77 / 14%);
}
.welcome-spark svg {
  width: 38px;
  height: 38px;
  fill: currentColor;
  stroke: none;
}
.ai-welcome h2 {
  margin: 0;
  color: var(--jiyu-color-primary-deep);
  font-size: clamp(1.65rem, 3vw, 2.7rem);
  line-height: 1.25;
  letter-spacing: -0.03em;
}
.ai-welcome > p {
  margin: 14px 0 28px;
  color: var(--jiyu-color-muted);
  line-height: 1.7;
}
.example-list {
  display: grid;
  width: 100%;
  max-width: 660px;
  gap: 9px;
}
.example-list button {
  display: flex;
  align-items: center;
  gap: 14px;
  min-height: 62px;
  padding: 12px 14px;
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-md);
  color: var(--jiyu-color-primary-deep);
  background: var(--jiyu-color-surface);
  text-align: left;
  transition:
    border-color var(--jiyu-motion-duration-fast),
    background var(--jiyu-motion-duration-fast);
}
.example-list button:hover:not(:disabled) {
  border-color: var(--jiyu-color-primary);
  background: var(--jiyu-color-surface-soft);
}
.example-label {
  flex: 0 0 auto;
  color: var(--jiyu-color-primary);
  font-size: 0.75rem;
  font-weight: 700;
}
.example-question {
  min-width: 0;
  flex: 1;
  font-size: var(--jiyu-font-label);
}
.example-list svg {
  width: 16px;
  height: 16px;
  color: var(--jiyu-color-muted);
}
.message-list {
  display: grid;
  max-width: 820px;
  margin: 0 auto;
  gap: 28px;
}
.ai-message {
  display: grid;
  grid-template-columns: 32px minmax(0, 1fr);
  align-items: start;
  gap: 10px;
}
.message-role {
  display: grid;
  width: 32px;
  height: 32px;
  place-items: center;
  border-radius: 10px;
  color: var(--jiyu-color-on-dark);
  background: var(--jiyu-background-dark-panel);
}
.message-role svg {
  width: 20px;
  height: 20px;
}
.assistant .message-role {
  color: var(--jiyu-color-cyan);
}
.assistant .message-role svg {
  fill: currentColor;
  stroke: none;
}
.user .message-role {
  color: var(--jiyu-color-primary);
  background: var(--jiyu-color-surface-soft);
}
.message-body {
  min-width: 0;
  padding: 0 0 8px;
}
.message-label {
  display: block;
  margin: 4px 0 10px;
  color: var(--jiyu-color-muted);
  font-size: 0.75rem;
  font-weight: 600;
}
.user .message-content {
  padding: 14px 16px;
  border-radius: 0 var(--jiyu-radius-md) var(--jiyu-radius-md);
  background: var(--jiyu-color-surface-soft);
}
.message-content {
  min-width: 0;
  overflow-wrap: anywhere;
  line-height: 1.85;
  font-size: 1rem;
}
.message-content :deep(p) {
  margin: 0 0 14px;
}
.message-content :deep(p:last-child) {
  margin-bottom: 0;
}
.message-content :deep(h1),
.message-content :deep(h2),
.message-content :deep(h3) {
  margin: 24px 0 12px;
  color: var(--jiyu-color-primary-deep);
  font-size: 1.15rem;
}
.message-content :deep(ul),
.message-content :deep(ol) {
  padding-left: 1.5em;
}
.message-content :deep(li) {
  margin: 6px 0;
}
.message-content :deep(pre) {
  max-width: 100%;
  overflow-x: auto;
  padding: 18px;
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-md);
  background: var(--jiyu-color-bg);
  font-size: 0.85rem;
  scrollbar-width: thin;
  scrollbar-color: var(--jiyu-color-border-strong) transparent;
}
.message-content :deep(code) {
  font-family: Consolas, monospace;
}
.message-content :deep(:not(pre) > code) {
  padding: 2px 5px;
  border-radius: 4px;
  color: var(--jiyu-color-primary-deep);
  background: var(--jiyu-color-surface-soft);
  font-size: 0.9em;
}
.message-content :deep(a) {
  color: var(--jiyu-color-primary);
  text-underline-offset: 3px;
}
.message-content :deep(img) {
  max-width: 100%;
  border-radius: var(--jiyu-radius-sm);
}
.message-content :deep(table) {
  display: block;
  max-width: 100%;
  overflow-x: auto;
  border-collapse: collapse;
  font-size: 0.875rem;
}
.message-content :deep(th),
.message-content :deep(td) {
  padding: 8px 12px;
  border: 1px solid var(--jiyu-color-border);
}
.message-content :deep(th) {
  background: var(--jiyu-color-surface-soft);
}
.message-content :deep(blockquote) {
  margin: 16px 0;
  padding: 12px 16px;
  border-left: 1px solid var(--jiyu-color-primary);
  color: var(--jiyu-color-muted);
  background: var(--jiyu-color-bg);
}
.incomplete {
  display: inline-block;
  margin-top: 12px;
  padding: 3px 8px;
  border-radius: var(--jiyu-radius-xs);
  color: var(--jiyu-color-warning);
  background: var(--jiyu-color-warning-soft);
  font-size: 0.75rem;
}
.source-list {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
  margin-top: 20px;
  padding-top: 14px;
  border-top: 1px solid var(--jiyu-color-border);
  font-size: 0.75rem;
}
.source-list > span {
  width: 100%;
  color: var(--jiyu-color-muted);
}
.source-list a,
.source-list .source-manual {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  max-width: 100%;
  min-height: 44px;
  padding: 6px 9px;
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-sm);
  color: var(--jiyu-color-primary);
  background: var(--jiyu-color-surface);
  text-decoration: none;
  overflow-wrap: anywhere;
}
.source-list a:hover {
  background: var(--jiyu-color-surface-soft);
}
.source-list svg {
  width: 14px;
  height: 14px;
}
.thinking {
  display: flex;
  align-items: center;
  gap: 4px;
  min-height: 28px;
  color: var(--jiyu-color-muted);
}
.thinking > span:not(.thinking-label) {
  width: 5px;
  height: 5px;
  border-radius: 50%;
  background: var(--jiyu-color-primary);
  animation: thinking 1200ms ease-in-out infinite alternate;
}
.thinking > span:nth-child(2) {
  animation-delay: 200ms;
}
.thinking > span:nth-child(3) {
  animation-delay: 400ms;
}
.thinking-label {
  margin-left: 8px;
  font-size: var(--jiyu-font-label);
}
@keyframes thinking {
  to {
    opacity: 0.25;
  }
}
.ai-error {
  max-width: 820px;
  margin: 20px auto 0;
  padding: 12px 16px;
  border-radius: var(--jiyu-radius-sm);
  color: var(--jiyu-color-danger);
  background: var(--jiyu-color-danger-soft);
  font-size: var(--jiyu-font-label);
}
.composer {
  width: 100%;
  max-width: 884px;
  justify-self: center;
  padding: 12px 16px max(12px, env(safe-area-inset-bottom));
}
.composer-box {
  overflow: hidden;
  border: 1px solid var(--jiyu-color-border-strong);
  border-radius: var(--jiyu-radius-lg);
  background: var(--jiyu-color-surface);
  transition:
    border-color var(--jiyu-motion-duration-fast),
    box-shadow var(--jiyu-motion-duration-fast);
}
.composer-box:focus-within {
  border-color: var(--jiyu-color-primary);
  box-shadow: var(--jiyu-focus-ring);
}
.composer textarea {
  display: block;
  width: 100%;
  min-height: 72px;
  max-height: 160px;
  padding: 16px 16px 4px;
  border: 0;
  outline: none;
  color: var(--jiyu-color-ink);
  background: transparent;
  font: inherit;
  line-height: 1.65;
  resize: vertical;
  caret-color: var(--jiyu-color-primary);
}
.composer textarea::placeholder {
  color: var(--jiyu-color-muted);
}
.composer textarea:disabled {
  cursor: not-allowed;
}
.composer-actions {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 6px 12px 12px 16px;
}
.composer-quota {
  flex: 1;
  color: var(--jiyu-color-muted);
  font-size: 0.75rem;
  font-variant-numeric: tabular-nums;
}
.input-count {
  display: none;
  color: var(--jiyu-color-muted);
  font-size: 0.75rem;
  font-variant-numeric: tabular-nums;
}
.composer-actions button {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  min-width: 44px;
  min-height: 44px;
  padding: 0 14px;
  border: 0;
  border-radius: var(--jiyu-radius-control);
  color: var(--jiyu-color-on-dark);
  background: var(--jiyu-color-primary-deep);
  font-size: var(--jiyu-font-label);
  font-weight: 600;
}
.composer-actions button:hover:not(:disabled) {
  background: var(--jiyu-color-primary);
}
.send-button:disabled {
  color: var(--jiyu-color-muted);
  background: var(--jiyu-color-surface-soft);
  opacity: 1;
}
.composer-actions .stop-button {
  border: 1px solid var(--jiyu-color-border-strong);
  color: var(--jiyu-color-primary-deep);
  background: var(--jiyu-color-surface);
}
.composer-actions .stop-button:hover {
  color: var(--jiyu-color-on-dark);
}
.stop-button svg {
  width: 14px;
  height: 14px;
  fill: currentColor;
  stroke: none;
}
.composer-hint {
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  gap: 8px;
  margin-top: 10px;
  color: var(--jiyu-color-muted);
  font-size: 0.7rem;
}
.quota-empty {
  color: var(--jiyu-color-warning);
}
@media (min-width: 640px) {
  .ai-page {
    --ai-bar-height: 72px;
  }
  .ai-topbar {
    padding: 0 24px;
  }
  .status-pill {
    display: inline-flex;
  }
  .home-link span {
    display: inline;
  }
  .brand-divider {
    display: inline;
    margin: 0 10px;
    color: var(--jiyu-color-border-strong);
    font-weight: 400;
  }
  .brand-description {
    display: inline;
    font-size: 0.875rem;
    font-weight: 500;
  }
  .topbar-actions {
    gap: 10px;
  }
  .chat-heading {
    padding: 12px 28px;
  }
  .chat-heading h1 {
    font-size: 1rem;
  }
  .chat-heading > div > span {
    font-size: 0.75rem;
  }
  .ai-scroll {
    padding: 36px 32px;
  }
  .ai-message {
    grid-template-columns: 36px minmax(0, 1fr);
    gap: 16px;
  }
  .message-role {
    width: 36px;
    height: 36px;
  }
  .composer {
    padding: 14px 32px 18px;
  }
  .input-count {
    display: inline;
  }
  .mobile-break {
    display: none;
  }
  .example-list button {
    padding: 16px 18px;
  }
}
@media (min-width: 901px) {
  .ai-body {
    grid-template-columns: 276px minmax(0, 1fr);
  }
  .ai-sidebar {
    position: static;
    width: auto;
    transform: none;
    grid-template-rows: auto minmax(0, 1fr) auto;
  }
  .mobile-close,
  .sidebar-overlay {
    display: none;
  }
  .mobile-sidebar-toggle {
    display: none;
  }
  .ai-body.sidebar-collapsed {
    grid-template-columns: 64px minmax(0, 1fr);
  }
  .ai-body.sidebar-collapsed .ai-sidebar {
    display: grid;
    width: 64px;
    overflow: hidden;
    background: var(--jiyu-color-surface);
  }
  .ai-body.sidebar-collapsed .sidebar-heading {
    padding: 16px 10px;
  }
  .ai-body.sidebar-collapsed .sidebar-title,
  .ai-body.sidebar-collapsed .new-session,
  .ai-body.sidebar-collapsed .session-list,
  .ai-body.sidebar-collapsed .sidebar-footer {
    display: none;
  }
  .ai-body.sidebar-collapsed .sidebar-title-row {
    justify-content: center;
    margin: 0;
  }
  .ai-body.sidebar-collapsed .sidebar-collapse svg {
    transform: rotate(180deg);
  }
}
@media (prefers-reduced-motion: reduce) {
  .ai-sidebar {
    transition: none;
  }
  .ai-scroll {
    scroll-behavior: auto;
  }
  .thinking > span,
  .connecting-spinner {
    animation: none;
  }
}
</style>
