<script setup lang="ts">
import AiProposalCard from "./AiProposalCard.vue";
import { computed, nextTick, ref, watch } from "vue";
import { ElMessage, ElMessageBox } from "element-plus";
import { useAiStore } from "../stores/ai";

const input = ref("");
const ai = useAiStore();
const messagesEl = ref<HTMLDivElement>();
const launcherEl = ref<HTMLButtonElement>();

const canSend = computed(() =>
  Boolean(ai.current && ai.status?.configured && ai.status.dailyRemaining > 0),
);

async function loadPanel() {
  if (ai.status) return;
  try {
    await ai.loadStatus();
    await ai.loadSessions();
    if (ai.sessions[0]) await ai.selectSession(ai.sessions[0]);
  } catch {
    // 错误已由 store 保留，面板直接展示以便个人中心同步状态。
  }
}

function openPanel() {
  ai.openPanel();
}

function closePanel() {
  ai.closePanel();
  void nextTick(() => launcherEl.value?.focus({ preventScroll: true }));
}

function onComposerEnter(event: KeyboardEvent) {
  if (event.isComposing || event.keyCode === 229) return;
  event.preventDefault();
  void send();
}

function sourcePath(source: { type: "PRODUCT" | "ARTICLE" | "MANUAL"; id: number }) {
  return source.type === "PRODUCT" ? `/products/${source.id}` : `/articles/${source.id}`;
}

watch(
  () => ai.open,
  (isOpen) => {
    if (isOpen) void loadPanel();
  },
);

watch(
  () =>
    [
      ai.open,
      ai.current?.id,
      ai.current?.messages.length,
      ai.current?.messages.at(-1)?.content,
    ] as const,
  async (current, previous) => {
    const element = messagesEl.value;
    const followLatest =
      current[0] !== previous[0] ||
      current[1] !== previous[1] ||
      !element ||
      element.scrollHeight - element.scrollTop - element.clientHeight < 80;
    await nextTick();
    if (followLatest && messagesEl.value) {
      messagesEl.value.scrollTop = messagesEl.value.scrollHeight;
    }
  },
);

async function newSession() {
  if (!ai.status?.configured || ai.loading) return;
  try {
    await ai.createSession();
  } catch {
    /* store 已保留错误 */
  }
}

function onSessionChange(id: number) {
  const session = ai.sessions.find((item) => item.id === id);
  if (session) void ai.selectSession(session).catch(() => undefined);
}

async function send() {
  const content = input.value.trim();
  if (!canSend.value || !content || ai.sending) return;
  try {
    await ai.sendMessage(content);
    input.value = "";
  } catch {
    /* store 已保留错误，输入保留以便重试 */
  }
}

async function removeCurrent() {
  const id = ai.current?.id;
  if (!id) return;
  try {
    await ElMessageBox.confirm("删除后会话与消息将永久移除，确定继续吗？", "删除 AI 会话", {
      type: "warning",
      confirmButtonText: "删除",
      cancelButtonText: "取消",
    });
    await ai.deleteSession(id);
    ElMessage.success("AI 会话已删除");
  } catch (cause) {
    if (cause !== "cancel" && cause !== "close") ElMessage.error(ai.error);
  }
}
</script>

<template>
  <button
    ref="launcherEl"
    class="ai-fab"
    :class="{ 'is-open': ai.open }"
    type="button"
    aria-label="打开 AI 助手"
    aria-controls="ai-assistant-panel"
    :aria-expanded="ai.open"
    @click="openPanel"
  >
    <span class="ai-spark" aria-hidden="true">
      <svg viewBox="0 0 24 24" fill="currentColor">
        <path
          d="m10 3 2.4 6.6L19 12l-6.6 2.4L10 21l-2.4-6.6L1 12l6.6-2.4L10 3Zm9-3 1.3 3.7L24 5l-3.7 1.3L19 10l-1.3-3.7L14 5l3.7-1.3L19 0Z"
        />
      </svg>
    </span>
    <span>AI 助手</span>
  </button>
  <Transition name="assistant-panel">
    <aside
      v-if="ai.open"
      id="ai-assistant-panel"
      class="ai-panel"
      aria-labelledby="ai-assistant-title"
      @keydown.esc.stop.prevent="closePanel"
    >
      <header class="ai-panel-header">
        <span class="ai-spark ai-panel-mark" aria-hidden="true">
          <svg viewBox="0 0 24 24" fill="currentColor">
            <path
              d="m10 3 2.4 6.6L19 12l-6.6 2.4L10 21l-2.4-6.6L1 12l6.6-2.4L10 3Zm9-3 1.3 3.7L24 5l-3.7 1.3L19 10l-1.3-3.7L14 5l3.7-1.3L19 0Z"
            />
          </svg>
        </span>
        <div class="ai-panel-title">
          <span class="eyebrow">JIYU AI</span><strong id="ai-assistant-title">技术助手</strong>
        </div>
        <button class="ai-close" type="button" aria-label="关闭 AI 助手" @click="closePanel">
          <svg viewBox="0 0 24 24" aria-hidden="true"><path d="m6 6 12 12M6 18 18 6" /></svg>
        </button>
      </header>
      <div v-if="ai.loading" class="ai-state ai-state--loading" role="status">
        <span class="ai-state-symbol" aria-hidden="true">AI</span>
        <strong>正在加载对话…</strong>
        <div class="ai-skeleton" aria-hidden="true"><span /><span /><span /></div>
      </div>
      <template v-else>
        <div v-if="ai.status && !ai.status.configured" class="ai-state">
          <span class="ai-state-symbol" aria-hidden="true">AI</span>
          <strong>AI 助手尚未配置</strong>
          <p>请联系管理员配置模型密钥。</p>
        </div>
        <template v-else>
          <div class="ai-toolbar">
            <el-select
              class="ai-session-select"
              :model-value="ai.current?.id"
              :disabled="ai.sending"
              aria-label="选择会话"
              :placeholder="ai.sessions.length ? '选择会话' : '暂无会话'"
              popper-class="ai-session-popper"
              :fit-input-width="true"
              :teleported="true"
              @change="onSessionChange"
            >
              <template #prefix>
                <svg viewBox="0 0 24 24" aria-hidden="true">
                  <path d="M5 4h14a2 2 0 0 1 2 2v10a2 2 0 0 1-2 2H9l-6 3V6a2 2 0 0 1 2-2Z" />
                  <path d="M7 9h10M7 13h6" />
                </svg>
              </template>
              <template #header>
                <div class="ai-session-menu-heading">
                  <span>历史会话</span><span>{{ ai.sessions.length }} 个对话</span>
                </div>
              </template>
              <el-option
                v-for="session in ai.sessions"
                :key="session.id"
                :label="session.title"
                :value="session.id"
              >
                <span class="ai-session-option" :title="session.title">
                  <svg class="ai-session-option-icon" viewBox="0 0 24 24" aria-hidden="true">
                    <path d="M5 4h14a2 2 0 0 1 2 2v10a2 2 0 0 1-2 2H9l-6 3V6a2 2 0 0 1 2-2Z" />
                    <path d="M7 9h10M7 13h6" />
                  </svg>
                  <span class="ai-session-option-title">{{ session.title }}</span>
                  <svg
                    v-if="session.id === ai.current?.id"
                    class="ai-session-option-check"
                    viewBox="0 0 24 24"
                    aria-hidden="true"
                  >
                    <path d="m5 12 4 4L19 6" />
                  </svg>
                </span>
              </el-option>
              <template #empty
                ><p class="ai-session-menu-empty">暂无历史会话，点击「新建」开始。</p></template
              >
            </el-select>
            <button
              class="ai-new"
              type="button"
              :disabled="!ai.status?.configured || ai.sending"
              @click="newSession"
            >
              <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M12 5v14M5 12h14" /></svg>新建
            </button>
            <button
              v-if="ai.current"
              class="ai-delete"
              type="button"
              :disabled="ai.sending"
              aria-label="删除当前会话"
              title="删除当前会话"
              @click="removeCurrent"
            >
              <svg viewBox="0 0 24 24" aria-hidden="true">
                <path d="M4 7h16M9 7V4h6v3M6 7l1 13h10l1-13M10 11v5M14 11v5" />
              </svg>
            </button>
          </div>
          <div v-if="!ai.current" class="ai-state">
            <span class="ai-state-symbol" aria-hidden="true">AI</span>
            <strong>聊聊你的技术问题</strong>
            <p>产品选型、参数对比或工程实践，<br />从一个问题开始。</p>
            <p v-if="ai.error" class="ai-error" role="alert">{{ ai.error }}</p>
            <button type="button" :disabled="!ai.status?.configured" @click="newSession">
              新建会话 <span aria-hidden="true">→</span>
            </button>
          </div>
          <div v-else class="ai-chat">
            <div
              ref="messagesEl"
              class="ai-messages"
              role="log"
              aria-label="对话消息"
              aria-live="polite"
              aria-relevant="additions"
              :aria-busy="ai.sending"
              tabindex="0"
            >
              <div v-if="!ai.current.messages.length" class="ai-conversation-empty">
                <strong>你好，有什么技术问题？</strong>
                <p>说说你在做什么，或需要解决的问题。</p>
                <span>产品选型 · 参数对比 · 问题排查</span>
              </div>
              <div
                v-for="message in ai.current.messages"
                :key="message.id"
                class="ai-message"
                :class="message.role.toLowerCase()"
              >
                <span class="ai-avatar" :aria-label="message.role === 'USER' ? '你' : 'AI 助手'">{{
                  message.role === "USER" ? "我" : "AI"
                }}</span>
                <div class="ai-message-body">
                  <p>
                    {{ message.content
                    }}<span
                      v-if="ai.sending && message.role === 'ASSISTANT' && !message.content"
                      class="ai-thinking"
                      >正在组织回答…</span
                    ><span v-if="message.incomplete" class="ai-incomplete">（未完成）</span>
                  </p>
                  <AiProposalCard
                    v-if="message.role === 'ASSISTANT' && message.proposedAction"
                    :key="message.id"
                    :proposed-action="message.proposedAction"
                  />
                  <div v-if="message.sources.length" class="ai-sources">
                    <span>参考来源</span>
                    <template v-for="source in message.sources" :key="`${source.type}-${source.id}`">
                      <RouterLink v-if="source.type !== 'MANUAL'" :to="sourcePath(source)"
                        >{{ source.title }} <span aria-hidden="true">↗</span></RouterLink
                      >
                      <span v-else class="ai-source-manual" :title="`厂商手册：${source.title}`"
                        >{{ source.title }} <span aria-hidden="true">· 手册</span></span
                      >
                    </template>
                  </div>
                </div>
              </div>
            </div>
            <p v-if="ai.error" class="ai-error ai-chat-error" role="alert">{{ ai.error }}</p>
            <div class="ai-compose">
              <div class="ai-compose-box">
                <textarea
                  v-model="input"
                  :disabled="!canSend || ai.sending"
                  maxlength="2000"
                  rows="2"
                  aria-label="输入技术问题"
                  :placeholder="!canSend ? '今日额度已用完' : '描述问题，一起找到答案…'"
                  @keydown.enter.exact="onComposerEnter"
                />
                <div class="ai-compose-actions">
                  <span class="ai-compose-hint"
                    ><span class="ai-keyboard-hint">Enter 发送 · Shift + Enter 换行</span
                    ><span class="ai-touch-hint">最多 2000 字</span></span
                  >
                  <button
                    v-if="ai.sending"
                    class="ai-send ai-send--stop"
                    type="button"
                    @click="ai.stopStreaming"
                  >
                    <svg viewBox="0 0 24 24" aria-hidden="true">
                      <rect x="7" y="7" width="10" height="10" rx="1" /></svg
                    >停止
                  </button>
                  <button
                    v-else
                    class="ai-send"
                    type="button"
                    :disabled="!canSend || !input.trim()"
                    @click="send"
                  >
                    <svg viewBox="0 0 24 24" aria-hidden="true">
                      <path d="M12 19V5m-6 6 6-6 6 6" /></svg
                    >发送
                  </button>
                </div>
              </div>
            </div>
            <div class="ai-quota">
              <p>
                今日剩余 <strong>{{ ai.status?.dailyRemaining ?? 0 }}</strong> 次
              </p>
              <details>
                <summary>次数说明</summary>
                <p>到达模型的调用，失败也计一次；未到达模型的不计。</p>
              </details>
            </div>
          </div>
        </template>
      </template>
    </aside>
  </Transition>
</template>

<style scoped>
.ai-fab {
  position: fixed;
  right: max(24px, env(safe-area-inset-right));
  bottom: max(24px, env(safe-area-inset-bottom));
  z-index: 20;
  display: inline-flex;
  align-items: center;
  gap: 10px;
  min-height: 56px;
  padding: 8px 20px 8px 10px;
  border: 0;
  border-radius: var(--jiyu-radius-pill);
  color: var(--jiyu-color-on-dark);
  background: var(--jiyu-color-primary-deep);
  box-shadow: 0 6px 8px rgb(15 56 86 / 18%);
  cursor: pointer;
  font: inherit;
  font-size: var(--jiyu-font-body);
  font-weight: 600;
  transition:
    transform 180ms var(--jiyu-motion-ease-out),
    background 180ms ease;
}
.ai-fab:hover {
  background: var(--jiyu-color-primary-hover);
  transform: translateY(-2px);
}
.ai-fab:active {
  transform: translateY(0);
}
.ai-fab.is-open {
  background: var(--jiyu-color-primary);
}
.ai-spark {
  display: grid;
  width: 36px;
  height: 36px;
  flex-shrink: 0;
  place-items: center;
  border-radius: 50%;
  color: var(--jiyu-color-cyan);
  background: rgb(141 225 227 / 12%);
}
.ai-spark svg {
  width: 22px;
  height: 22px;
}
.ai-panel {
  position: fixed;
  right: max(24px, env(safe-area-inset-right));
  bottom: calc(max(24px, env(safe-area-inset-bottom)) + 68px);
  z-index: 21;
  display: flex;
  width: min(430px, calc(100% - 48px));
  height: min(660px, calc(100vh - 120px));
  height: min(660px, calc(100dvh - max(24px, env(safe-area-inset-bottom)) - 96px));
  flex-direction: column;
  overflow: hidden;
  border-radius: var(--jiyu-radius-hero);
  color: var(--jiyu-color-ink);
  background: var(--jiyu-color-surface);
  box-shadow:
    0 8px 12px rgb(15 56 86 / 20%),
    0 0 0 1px rgb(23 50 77 / 8%);
  transform-origin: bottom right;
}
.ai-panel svg:not(.ai-spark svg) {
  width: 20px;
  height: 20px;
  fill: none;
  stroke: currentColor;
  stroke-width: 1.7;
  stroke-linecap: round;
  stroke-linejoin: round;
  flex-shrink: 0;
}
.ai-panel-header {
  position: relative;
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 18px 16px 18px 20px;
  flex-shrink: 0;
  color: var(--jiyu-color-on-dark);
  background: var(--jiyu-background-dark-panel);
}
.ai-panel-header::before {
  position: absolute;
  top: 0;
  right: 20%;
  left: 20%;
  height: 2px;
  background: linear-gradient(90deg, var(--jiyu-color-cyan), var(--jiyu-color-ai));
  content: "";
}
.ai-panel-mark {
  width: 44px;
  height: 44px;
  border-radius: var(--jiyu-radius-md);
}
.ai-panel-mark svg {
  width: 26px;
  height: 26px;
}
.ai-panel-title {
  display: grid;
  gap: 1px;
  min-width: 0;
}
.ai-panel-title strong {
  font-size: var(--jiyu-font-title);
  line-height: 1.5;
}
.eyebrow {
  color: var(--jiyu-color-on-dark-accent);
  font-size: var(--jiyu-font-label);
  letter-spacing: var(--jiyu-letter-label);
}
.ai-close {
  display: grid;
  width: 44px;
  height: 44px;
  margin-left: auto;
  place-items: center;
  border: 0;
  border-radius: var(--jiyu-radius-sm);
  color: var(--jiyu-color-on-dark-muted);
  background: transparent;
  cursor: pointer;
}
.ai-close:hover {
  background: rgb(255 255 255 / 10%);
  color: var(--jiyu-color-on-dark);
}
.ai-close:focus-visible {
  outline-color: var(--jiyu-color-cyan);
  outline-offset: -2px;
}
.ai-toolbar {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-shrink: 0;
  padding: 12px 16px;
  border-bottom: 1px solid var(--jiyu-color-border);
  background: var(--jiyu-color-surface);
}
.ai-session-select {
  min-width: 0;
  flex: 1;
}
.ai-session-select :deep(.el-select__wrapper) {
  min-height: 44px;
  padding: 8px 10px;
  border-radius: var(--jiyu-radius-control);
  background: var(--jiyu-color-bg);
  box-shadow: 0 0 0 1px var(--jiyu-color-border-strong) inset;
  font-size: var(--jiyu-font-label);
  transition:
    background 150ms ease,
    box-shadow 150ms ease;
}
.ai-session-select :deep(.el-select__wrapper.is-hovering:not(.is-disabled)) {
  background: var(--jiyu-color-surface);
  box-shadow: 0 0 0 1px var(--jiyu-color-primary) inset;
}
.ai-session-select :deep(.el-select__wrapper.is-focused) {
  background: var(--jiyu-color-surface);
  box-shadow:
    0 0 0 1px var(--jiyu-color-primary) inset,
    var(--jiyu-focus-ring);
}
.ai-session-select :deep(.el-select__prefix) {
  color: var(--jiyu-color-primary);
}
.ai-session-select :deep(.el-select__selected-item) {
  color: var(--jiyu-color-ink);
}
.ai-session-select :deep(.el-select__placeholder.is-transparent) {
  color: var(--jiyu-color-muted);
}
.ai-session-select :deep(.el-select__caret svg) {
  width: 16px;
  height: 16px;
  fill: currentColor;
  stroke: none;
}
.ai-toolbar button {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 4px;
  min-height: 44px;
  border: 0;
  border-radius: var(--jiyu-radius-control);
  cursor: pointer;
  font: inherit;
  font-size: var(--jiyu-font-label);
  font-weight: 600;
}
.ai-new {
  padding: 0 10px;
  color: var(--jiyu-color-primary);
  background: var(--jiyu-color-surface-soft);
}
.ai-new:hover:not(:disabled) {
  background: var(--jiyu-color-mint);
}
.ai-delete {
  width: 44px;
  padding: 0;
  color: var(--jiyu-color-muted);
  background: transparent;
}
.ai-delete:hover:not(:disabled) {
  color: var(--jiyu-color-danger);
  background: var(--jiyu-color-danger-soft);
}
.ai-state {
  display: flex;
  min-height: 0;
  flex: 1;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 12px;
  overflow: auto;
  padding: 24px;
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
  text-align: center;
}
.ai-state-symbol {
  display: grid;
  width: 48px;
  height: 48px;
  margin-bottom: 4px;
  place-items: center;
  border-radius: var(--jiyu-radius-md);
  color: var(--jiyu-color-primary);
  background: var(--jiyu-color-mint);
  font-weight: 600;
  font-size: var(--jiyu-font-title);
}
.ai-state strong {
  color: var(--jiyu-color-primary-deep);
  font-size: var(--jiyu-font-title);
}
.ai-state p {
  margin: 0;
  line-height: 1.75;
}
.ai-state button {
  min-height: 44px;
  margin-top: 8px;
  padding: 0 18px;
  border: 0;
  border-radius: var(--jiyu-radius-control);
  color: var(--jiyu-color-on-dark);
  background: var(--jiyu-color-primary);
  cursor: pointer;
  font: inherit;
  font-weight: 600;
}
.ai-state button:hover:not(:disabled) {
  background: var(--jiyu-color-primary-hover);
}
.ai-state button span {
  margin-left: 8px;
}
.ai-skeleton {
  display: grid;
  width: min(100%, 260px);
  gap: 12px;
  margin-top: 12px;
}
.ai-skeleton span {
  height: 12px;
  border-radius: 4px;
  background: var(--jiyu-color-surface-soft);
}
.ai-skeleton span:nth-child(2) {
  width: 88%;
}
.ai-skeleton span:last-child {
  width: 62%;
}
.ai-chat {
  display: flex;
  min-height: 0;
  flex: 1;
  flex-direction: column;
}
.ai-messages {
  display: grid;
  min-height: 0;
  flex: 1;
  align-content: start;
  gap: 20px;
  overflow: auto;
  overscroll-behavior: contain;
  padding: 20px 16px;
  background: #f5f8fb;
}
.ai-messages:focus-visible {
  outline-offset: -3px;
}
.ai-conversation-empty {
  padding: 32px 8px;
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
}
.ai-conversation-empty strong {
  color: var(--jiyu-color-primary-deep);
  font-size: var(--jiyu-font-title);
}
.ai-conversation-empty p {
  margin: 10px 0 20px;
}
.ai-conversation-empty > span {
  color: var(--jiyu-color-primary);
}
.ai-message {
  display: grid;
  grid-template-columns: 28px minmax(0, 1fr);
  gap: 8px;
  align-items: start;
}
.ai-avatar {
  display: grid;
  width: 28px;
  height: 28px;
  place-items: center;
  border-radius: var(--jiyu-radius-sm);
  color: var(--jiyu-color-on-dark);
  background: var(--jiyu-color-primary);
  font-size: var(--jiyu-font-label);
  font-weight: 600;
  line-height: 1;
}
.ai-message.assistant .ai-avatar {
  color: var(--jiyu-color-primary-deep);
  background: var(--jiyu-color-mint);
}
.ai-message-body {
  min-width: 0;
}
.ai-message p {
  margin: 0;
  padding: 12px 14px;
  border-radius: 4px 12px 12px;
  color: var(--jiyu-color-ink);
  background: var(--jiyu-color-surface);
  font-size: var(--jiyu-font-label);
  line-height: 1.8;
  white-space: pre-wrap;
  overflow-wrap: anywhere;
  text-wrap: pretty;
}
.ai-message.user {
  grid-template-columns: minmax(0, 1fr) 28px;
}
.ai-message.user .ai-avatar {
  grid-row: 1;
  grid-column: 2;
}
.ai-message.user .ai-message-body {
  grid-row: 1;
  grid-column: 1;
  max-width: 95%;
  justify-self: end;
}
.ai-message.user p {
  border-radius: 12px 4px 12px 12px;
  color: var(--jiyu-color-on-dark);
  background: var(--jiyu-color-primary);
}
.ai-thinking,
.ai-incomplete {
  color: var(--jiyu-color-muted);
}
.ai-sources {
  display: flex;
  flex-wrap: wrap;
  align-items: baseline;
  gap: 6px 10px;
  margin-top: 8px;
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
  line-height: 1.6;
}
.ai-sources > span {
  width: 100%;
}
.ai-sources a,
.ai-sources .ai-source-manual {
  color: var(--jiyu-color-primary);
  text-decoration-color: var(--jiyu-color-border-strong);
  text-underline-offset: 3px;
  overflow-wrap: anywhere;
}
.ai-sources a:hover {
  color: var(--jiyu-color-primary-deep);
  text-decoration-color: currentColor;
}
.ai-error {
  padding: 10px 12px;
  border-radius: var(--jiyu-radius-sm);
  color: var(--jiyu-color-danger);
  background: var(--jiyu-color-danger-soft);
  font-size: var(--jiyu-font-label);
  line-height: 1.65;
  overflow-wrap: anywhere;
}
.ai-chat-error {
  max-height: 88px;
  flex-shrink: 0;
  overflow: auto;
  margin: 10px 16px 0;
}
.ai-compose {
  padding: 12px 16px;
  border-top: 1px solid var(--jiyu-color-border);
  flex-shrink: 0;
  background: var(--jiyu-color-surface);
}
.ai-compose-box {
  padding: 12px;
  border: 1px solid var(--jiyu-color-border-strong);
  border-radius: var(--jiyu-radius-md);
  background: var(--jiyu-color-bg);
  transition:
    border-color 150ms ease,
    box-shadow 150ms ease;
}
.ai-compose-box:focus-within {
  border-color: var(--jiyu-color-primary);
  box-shadow: var(--jiyu-focus-ring);
}
.ai-compose textarea {
  display: block;
  width: 100%;
  min-width: 0;
  height: 56px;
  resize: none;
  padding: 0;
  border: 0;
  outline: none;
  color: var(--jiyu-color-ink);
  background: transparent;
  font: inherit;
  font-size: var(--jiyu-font-body);
  line-height: 1.65;
}
.ai-compose textarea::placeholder {
  color: var(--jiyu-color-muted);
  opacity: 1;
}
.ai-compose textarea:disabled {
  color: var(--jiyu-color-muted);
  cursor: not-allowed;
}
.ai-compose-actions {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  margin-top: 8px;
}
.ai-compose-hint {
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
  line-height: 1.5;
}
.ai-touch-hint {
  display: none;
}
.ai-send {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  gap: 4px;
  min-height: 44px;
  padding: 0 12px;
  border: 0;
  border-radius: var(--jiyu-radius-control);
  color: var(--jiyu-color-on-dark);
  background: var(--jiyu-color-primary);
  cursor: pointer;
  font: inherit;
  font-size: var(--jiyu-font-label);
  font-weight: 600;
}
.ai-send:hover:not(:disabled) {
  background: var(--jiyu-color-primary-hover);
}
.ai-send--stop {
  color: var(--jiyu-color-primary-deep);
  background: var(--jiyu-color-mint);
}
.ai-send--stop:hover {
  color: var(--jiyu-color-on-dark);
}
.ai-panel button:disabled,
.ai-panel select:disabled {
  opacity: 0.55;
  cursor: not-allowed;
}
.ai-quota {
  display: grid;
  grid-template-columns: 1fr auto;
  align-items: start;
  gap: 8px;
  flex-shrink: 0;
  padding: 0 20px 14px;
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
  line-height: 1.65;
}
.ai-quota > p {
  margin: 0;
}
.ai-quota strong {
  color: var(--jiyu-color-primary-deep);
  font-variant-numeric: tabular-nums;
}
.ai-quota details {
  display: contents;
}
.ai-quota details::details-content {
  grid-column: 1 / -1;
}
.ai-quota summary {
  color: var(--jiyu-color-primary);
  cursor: pointer;
  text-align: right;
}
.ai-quota details p {
  grid-column: 1 / -1;
  margin: 0;
  padding-top: 8px;
  border-top: 1px solid var(--jiyu-color-border);
}
.assistant-panel-enter-active {
  transition:
    opacity 180ms ease,
    transform 180ms var(--jiyu-motion-ease-out);
}
.assistant-panel-leave-active {
  transition:
    opacity 120ms ease,
    transform 120ms ease;
}
.assistant-panel-enter-from,
.assistant-panel-leave-to {
  opacity: 0;
  transform: translateY(12px) scale(0.985);
}
@media (max-width: 600px) {
  .ai-fab {
    right: max(16px, env(safe-area-inset-right));
    bottom: max(16px, env(safe-area-inset-bottom));
  }
  .ai-panel {
    right: max(12px, env(safe-area-inset-right));
    bottom: calc(max(16px, env(safe-area-inset-bottom)) + 68px);
    width: calc(
      100% - max(12px, env(safe-area-inset-right)) - max(12px, env(safe-area-inset-left))
    );
    height: min(660px, calc(100vh - 108px));
    height: min(660px, calc(100dvh - max(16px, env(safe-area-inset-bottom)) - 92px));
  }
  .ai-panel-header {
    padding: 12px;
    gap: 10px;
  }
  .ai-toolbar,
  .ai-compose {
    padding: 10px 12px;
  }
  .ai-messages {
    padding: 16px 12px;
  }
  .ai-quota {
    padding-right: 16px;
    padding-left: 16px;
  }
  .ai-keyboard-hint {
    display: none;
  }
  .ai-touch-hint {
    display: inline;
  }
}
@media (pointer: coarse) {
  .ai-keyboard-hint {
    display: none;
  }
  .ai-touch-hint {
    display: inline;
  }
}
@media (max-height: 500px) {
  .ai-fab.is-open {
    visibility: hidden;
  }
  .ai-panel {
    bottom: max(12px, env(safe-area-inset-bottom));
    height: calc(100vh - 24px);
    height: calc(
      100dvh - max(12px, env(safe-area-inset-top)) - max(12px, env(safe-area-inset-bottom))
    );
  }
  .ai-panel-header {
    padding-block: 8px;
  }
  .ai-panel-mark {
    width: 36px;
    height: 36px;
  }
  .ai-toolbar {
    padding-block: 6px;
  }
  .ai-messages {
    padding-block: 8px;
  }
  .ai-compose {
    padding-block: 8px;
  }
  .ai-compose textarea {
    height: 32px;
  }
  .ai-compose-actions {
    margin-top: 4px;
  }
  .ai-quota {
    padding-bottom: 8px;
  }
  .ai-quota details p {
    max-height: 56px;
    overflow: auto;
  }
}
@media (prefers-reduced-motion: reduce) {
  .ai-fab,
  .ai-compose-box,
  .assistant-panel-enter-active,
  .assistant-panel-leave-active {
    transition: none;
  }
  .assistant-panel-enter-from,
  .assistant-panel-leave-to {
    transform: none;
  }
}
</style>

<style>
/* The menu is teleported to the page so the floating panel cannot clip it. */
.ai-session-popper.el-popper {
  min-width: min(260px, calc(100vw - 32px));
  max-width: calc(100vw - 32px);
  overflow: hidden;
  border: 1px solid var(--jiyu-color-border-strong);
  border-radius: var(--jiyu-radius-md);
  background: var(--jiyu-color-surface);
  box-shadow: 0 6px 8px rgb(23 50 77 / 16%);
}
.ai-session-popper .el-select-dropdown__header {
  padding: 12px 16px;
  border-bottom: 1px solid var(--jiyu-color-border);
}
.ai-session-popper .el-select-dropdown {
  min-width: min(260px, calc(100vw - 32px));
}
.ai-session-menu-heading {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
  line-height: 1.5;
}
.ai-session-menu-heading > span:first-child {
  color: var(--jiyu-color-primary-deep);
  font-weight: 600;
}
.ai-session-popper .el-select-dropdown__wrap {
  max-height: min(260px, calc(100vh - 210px));
  max-height: min(260px, calc(100dvh - 210px));
  overscroll-behavior: contain;
}
.ai-session-popper .el-select-dropdown__list {
  padding: 6px 0;
}
.ai-session-popper .el-select-dropdown__item {
  height: auto;
  min-height: 44px;
  margin: 4px 8px;
  padding: 10px 12px;
  border-radius: var(--jiyu-radius-control);
  color: var(--jiyu-color-ink);
  font-size: var(--jiyu-font-label);
  line-height: 1.6;
}
.ai-session-popper .el-select-dropdown__item.is-hovering {
  background: var(--jiyu-color-surface-soft);
}
.ai-session-popper .el-select-dropdown__item.is-selected {
  color: var(--jiyu-color-primary-deep);
  background: var(--jiyu-color-mint);
  font-weight: 600;
}
.ai-session-option {
  display: flex;
  align-items: center;
  gap: 10px;
  min-width: 0;
}
.ai-session-option svg {
  width: 18px;
  height: 18px;
  flex-shrink: 0;
  fill: none;
  stroke: currentColor;
  stroke-width: 1.6;
  stroke-linecap: round;
  stroke-linejoin: round;
}
.ai-session-option-icon {
  color: var(--jiyu-color-muted);
}
.ai-session-option-check {
  margin-left: auto;
  color: var(--jiyu-color-primary);
}
.ai-session-option-title {
  display: -webkit-box;
  min-width: 0;
  flex: 1;
  overflow: hidden;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
  white-space: normal;
  overflow-wrap: anywhere;
}
.ai-session-menu-empty {
  margin: 0;
  padding: 24px 16px;
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
  line-height: 1.65;
  text-align: center;
}
</style>
