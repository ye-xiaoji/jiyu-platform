<script setup lang="ts">
import { onMounted, ref } from "vue";
import { ElMessage, ElMessageBox } from "element-plus";
import type { AiSessionSummary } from "@jiyu/shared";
import { useAiStore } from "../stores/ai";

const ai = useAiStore();
const actionId = ref<number | null>(null);

function sourcePath(source: { type: "PRODUCT" | "ARTICLE" | "MANUAL"; id: number }) {
  return source.type === "PRODUCT" ? `/products/${source.id}` : `/articles/${source.id}`;
}

function formatDate(value: string) {
  return new Date(value).toLocaleString("zh-CN", { dateStyle: "medium", timeStyle: "short" });
}

async function load() {
  await ai.loadSessions().catch(() => undefined);
}

async function openSession(session: AiSessionSummary) {
  await ai.selectSession(session).catch(() => ElMessage.error(ai.error));
}

async function removeSession(session: AiSessionSummary) {
  if (actionId.value !== null) return;
  try {
    await ElMessageBox.confirm("删除后会话与消息将永久移除，确定继续吗？", "删除 AI 会话", {
      type: "warning",
      confirmButtonText: "删除",
      cancelButtonText: "取消",
    });
  } catch {
    return;
  }
  actionId.value = session.id;
  try {
    await ai.deleteSession(session.id);
    ElMessage.success("AI 会话已删除");
  } catch {
    ElMessage.error(ai.error);
  } finally {
    actionId.value = null;
  }
}

onMounted(() => void load());
</script>

<template>
  <div class="ai-sessions">
    <div class="ai-session-list">
      <div v-if="ai.loading" class="ai-state">正在加载 AI 会话…</div>
      <div v-else-if="ai.error" class="ai-state">
        <p>{{ ai.error }}</p>
        <el-button @click="load">重新加载</el-button>
      </div>
      <div v-else-if="!ai.sessions.length" class="ai-state">
        <h2>还没有 AI 会话</h2>
        <p>打开右下角 AI 助手，开始一次技术对话。</p>
      </div>
      <template v-else>
        <article v-for="session in ai.sessions" :key="session.id" class="ai-session-row">
          <button type="button" class="session-open" @click="openSession(session)">
            <strong>{{ session.title }}</strong
            ><span>{{ formatDate(session.updatedAt) }}</span>
          </button>
          <el-button
            link
            type="danger"
            :loading="actionId === session.id"
            @click="removeSession(session)"
            >删除</el-button
          >
        </article>
      </template>
    </div>
    <div v-if="ai.current" class="ai-session-detail">
      <div class="detail-heading">
        <strong>{{ ai.current.title }}</strong
        ><span v-if="ai.loading">加载中…</span>
      </div>
      <div class="detail-messages">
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
              <span>引用：</span>
              <template v-for="source in message.sources" :key="`${source.type}-${source.id}`">
                <RouterLink v-if="source.type !== 'MANUAL'" :to="sourcePath(source)">{{
                  source.title
                }}</RouterLink>
                <span v-else class="ai-source-manual" :title="`厂商手册：${source.title}`"
                  >{{ source.title }} · 手册</span
                >
              </template>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.ai-sessions {
  display: grid;
  grid-template-columns: minmax(240px, 0.8fr) minmax(0, 1.2fr);
  min-height: 360px;
}
.ai-session-list {
  border-right: 1px solid var(--jiyu-color-border);
}
.ai-session-row {
  display: flex;
  align-items: center;
  gap: var(--jiyu-space-sm);
  padding: var(--jiyu-space-md);
  border-bottom: 1px solid var(--jiyu-color-border);
}
.session-open {
  display: grid;
  flex: 1;
  gap: var(--jiyu-space-xs);
  padding: 0;
  border: 0;
  color: var(--jiyu-color-ink);
  background: transparent;
  cursor: pointer;
  text-align: left;
}
.session-open strong {
  overflow: hidden;
  color: var(--jiyu-color-primary-deep);
  text-overflow: ellipsis;
  white-space: nowrap;
}
.session-open span,
.detail-heading span {
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
}
.ai-state {
  display: grid;
  min-height: 280px;
  place-items: center;
  padding: var(--jiyu-space-xl);
  color: var(--jiyu-color-muted);
  text-align: center;
}
.ai-state h2,
.ai-state p {
  margin: 0;
}
.ai-state h2 {
  color: var(--jiyu-color-primary-deep);
  font-size: var(--jiyu-font-title);
}
.ai-session-detail {
  min-width: 0;
  padding: var(--jiyu-space-lg);
}
.detail-heading {
  display: flex;
  justify-content: space-between;
  padding-bottom: var(--jiyu-space-md);
  border-bottom: 1px solid var(--jiyu-color-border);
  color: var(--jiyu-color-primary-deep);
}
.detail-messages {
  display: grid;
  gap: var(--jiyu-space-md);
  padding-top: var(--jiyu-space-lg);
}
.ai-message {
  display: grid;
  grid-template-columns: 30px minmax(0, 1fr);
  gap: var(--jiyu-space-sm);
  align-items: start;
}
.ai-message > span {
  display: grid;
  width: 30px;
  height: 30px;
  place-items: center;
  border-radius: 50%;
  color: var(--jiyu-color-on-dark);
  background: var(--jiyu-color-primary);
  font-size: var(--jiyu-font-label);
}
.ai-message.assistant > span {
  color: var(--jiyu-color-primary-deep);
  background: var(--jiyu-color-mint);
}
.ai-message p {
  margin: 0;
  padding: var(--jiyu-space-sm) var(--jiyu-space-md);
  border-radius: var(--jiyu-radius-sm);
  background: var(--jiyu-color-surface-soft);
  white-space: pre-wrap;
  overflow-wrap: anywhere;
}
.ai-sources {
  display: flex;
  flex-wrap: wrap;
  gap: var(--jiyu-space-xs);
  margin-top: var(--jiyu-space-xs);
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
}
.ai-sources a,
.ai-sources .ai-source-manual {
  color: var(--jiyu-color-primary);
  overflow-wrap: anywhere;
}
@media (max-width: 760px) {
  .ai-sessions {
    grid-template-columns: 1fr;
  }
  .ai-session-list {
    border-right: 0;
    border-bottom: 1px solid var(--jiyu-color-border);
  }
}
</style>
