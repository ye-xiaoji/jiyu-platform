<script setup lang="ts">
import { computed, ref, watch } from "vue";
import { ElMessage, ElMessageBox } from "element-plus";
import { useAiStore } from "../stores/ai";

const input = ref("");
const ai = useAiStore();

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

function sourcePath(source: { type: "PRODUCT" | "ARTICLE"; id: number }) {
  return source.type === "PRODUCT" ? `/products/${source.id}` : `/articles/${source.id}`;
}

watch(
  () => ai.open,
  (isOpen) => {
    if (isOpen) void loadPanel();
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

function onSessionChange(event: Event) {
  const id = Number((event.target as HTMLSelectElement).value);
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
  <button class="ai-fab" type="button" aria-label="打开 AI 助手" @click="openPanel">AI 助手</button>
  <aside v-if="ai.open" class="ai-panel" aria-label="AI 助手">
    <header class="ai-panel-header">
      <div><span class="eyebrow">JIYU AI</span><strong>技术助手</strong></div>
      <button type="button" aria-label="关闭" @click="ai.closePanel">×</button>
    </header>
    <div v-if="ai.loading" class="ai-state">正在加载 AI 助手…</div>
    <template v-else>
      <div v-if="ai.status && !ai.status.configured" class="ai-state">
        <strong>AI 助手尚未配置</strong><span>请联系管理员配置模型密钥。</span>
      </div>
      <template v-else>
        <div class="ai-toolbar">
          <select :value="ai.current?.id ?? ''" aria-label="选择会话" @change="onSessionChange">
            <option v-if="!ai.sessions.length" value="">暂无会话</option>
            <option v-for="session in ai.sessions" :key="session.id" :value="session.id">
              {{ session.title }}
            </option></select
          ><button type="button" @click="newSession">新建</button
          ><button v-if="ai.current" type="button" @click="removeCurrent">删除</button>
        </div>
        <div v-if="!ai.current" class="ai-state">
          <strong>开始一次新对话</strong>
          <p v-if="ai.error" class="ai-error">{{ ai.error }}</p>
          <button type="button" @click="newSession">新建会话</button>
        </div>
        <div v-else class="ai-chat">
          <div class="ai-messages">
            <div
              v-for="message in ai.current.messages"
              :key="message.id"
              class="ai-message"
              :class="message.role.toLowerCase()"
            >
              <span>{{ message.role === "USER" ? "我" : "AI" }}</span>
              <div>
                <p>{{ message.content }}<span v-if="message.incomplete">（未完成）</span></p>
                <div v-if="message.sources.length" class="ai-sources">
                  <span>引用：</span
                  ><RouterLink
                    v-for="source in message.sources"
                    :key="`${source.type}-${source.id}`"
                    :to="sourcePath(source)"
                    >{{ source.title }}</RouterLink
                  >
                </div>
              </div>
            </div>
          </div>
          <p v-if="ai.error" class="ai-error">{{ ai.error }}</p>
          <p class="quota">
            今日剩余
            {{ ai.status?.dailyRemaining ?? 0 }}
            次（到达模型的调用，失败也计一次；未到达模型的不计）
          </p>
          <div class="ai-compose">
            <textarea
              v-model="input"
              :disabled="!canSend || ai.sending"
              maxlength="2000"
              placeholder="输入你的技术问题…"
              @keydown.enter.exact.prevent="send"
            /><button v-if="ai.sending" type="button" @click="ai.stopStreaming">停止</button
            ><button v-else type="button" :disabled="!canSend || !input.trim()" @click="send">
              发送
            </button>
          </div>
        </div>
      </template>
    </template>
  </aside>
</template>

<style scoped>
.ai-fab {
  position: fixed;
  right: 24px;
  bottom: 24px;
  z-index: 20;
  padding: 12px 18px;
  border: 0;
  border-radius: 999px;
  color: var(--jiyu-color-on-dark);
  background: var(--jiyu-color-primary);
  box-shadow: 0 8px 24px rgb(15 56 86 / 20%);
  cursor: pointer;
  font: inherit;
  font-weight: 700;
}
.ai-panel {
  position: fixed;
  right: 24px;
  bottom: 80px;
  z-index: 21;
  display: flex;
  width: min(390px, calc(100vw - 32px));
  height: min(580px, calc(100vh - 112px));
  flex-direction: column;
  overflow: hidden;
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-md);
  background: var(--jiyu-color-surface);
  box-shadow: 0 16px 48px rgb(15 56 86 / 18%);
}
.ai-panel-header,
.ai-toolbar,
.ai-compose {
  display: flex;
  align-items: center;
  gap: var(--jiyu-space-sm);
  padding: var(--jiyu-space-md);
  border-bottom: 1px solid var(--jiyu-color-border);
}
.ai-panel-header {
  justify-content: space-between;
}
.ai-panel-header div {
  display: grid;
  gap: 2px;
}
.ai-panel-header strong {
  color: var(--jiyu-color-primary-deep);
  font-size: var(--jiyu-font-title);
}
.eyebrow {
  color: var(--jiyu-color-primary);
  font-size: var(--jiyu-font-label);
  letter-spacing: var(--jiyu-letter-label);
}
.ai-panel-header > button {
  border: 0;
  color: var(--jiyu-color-muted);
  background: transparent;
  cursor: pointer;
  font-size: 24px;
}
.ai-toolbar {
  padding-block: var(--jiyu-space-sm);
}
.ai-toolbar select {
  min-width: 0;
  flex: 1;
  padding: 7px;
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-sm);
  color: var(--jiyu-color-ink);
  background: var(--jiyu-color-surface);
}
.ai-toolbar button,
.ai-state button,
.ai-compose button {
  padding: 7px 10px;
  border: 0;
  border-radius: var(--jiyu-radius-sm);
  color: var(--jiyu-color-on-dark);
  background: var(--jiyu-color-primary);
  cursor: pointer;
  font: inherit;
}
.ai-toolbar button:last-child {
  color: var(--jiyu-color-danger);
  background: transparent;
}
.ai-state {
  display: grid;
  flex: 1;
  place-items: center;
  gap: var(--jiyu-space-xs);
  padding: var(--jiyu-space-lg);
  color: var(--jiyu-color-muted);
  text-align: center;
}
.ai-state strong {
  color: var(--jiyu-color-primary-deep);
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
  gap: var(--jiyu-space-md);
  overflow: auto;
  padding: var(--jiyu-space-md);
}
.ai-message {
  display: grid;
  grid-template-columns: 24px minmax(0, 1fr);
  gap: var(--jiyu-space-xs);
  align-items: start;
}
.ai-message > span {
  display: grid;
  width: 24px;
  height: 24px;
  place-items: center;
  border-radius: 50%;
  color: var(--jiyu-color-on-dark);
  background: var(--jiyu-color-primary);
  font-size: 11px;
}
.ai-message.assistant > span {
  color: var(--jiyu-color-primary-deep);
  background: var(--jiyu-color-mint);
}
.ai-message p {
  margin: 0;
  padding: 8px 10px;
  border-radius: var(--jiyu-radius-sm);
  background: var(--jiyu-color-surface-soft);
  white-space: pre-wrap;
  overflow-wrap: anywhere;
}
.quota,
.ai-error {
  margin: 0;
  padding: 0 var(--jiyu-space-md);
  font-size: var(--jiyu-font-label);
}
.quota {
  color: var(--jiyu-color-muted);
}
.ai-error {
  color: var(--jiyu-color-danger);
}
.ai-compose {
  align-items: end;
  border-bottom: 0;
}
.ai-compose textarea {
  min-height: 48px;
  flex: 1;
  resize: none;
  padding: 8px;
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-sm);
  font: inherit;
}
.ai-compose button:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}
.ai-sources {
  display: flex;
  flex-wrap: wrap;
  gap: 4px;
  margin-top: 4px;
  color: var(--jiyu-color-muted);
  font-size: 11px;
}
.ai-sources a {
  color: var(--jiyu-color-primary);
}
@media (max-width: 600px) {
  .ai-fab {
    right: 16px;
    bottom: 16px;
  }
  .ai-panel {
    right: 16px;
    bottom: 68px;
  }
}
</style>
