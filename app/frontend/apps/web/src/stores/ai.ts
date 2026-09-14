import { computed, ref } from "vue";
import { defineStore } from "pinia";
import {
  ApiError,
  createAiSession,
  deleteAiSession,
  getAiSession,
  getAiStatus,
  listAiSessions,
  sendAiMessage,
} from "@jiyu/api-client";
import type { AiSessionDetail, AiSessionSummary, AiStatusView } from "@jiyu/shared";

export const useAiStore = defineStore("web-ai", () => {
  const sessions = ref<AiSessionSummary[]>([]);
  const current = ref<AiSessionDetail | null>(null);
  const status = ref<AiStatusView | null>(null);
  const open = ref(false);
  const loading = ref(false);
  const sending = ref(false);
  const error = ref("");

  const hasSessions = computed(() => sessions.value.length > 0);

  function isMissingSession(cause: unknown) {
    return cause instanceof ApiError && cause.code === "AI_SESSION_NOT_FOUND";
  }

  async function loadStatus() {
    error.value = "";
    try {
      const response = await getAiStatus();
      status.value = response.data;
      return response.data;
    } catch (cause) {
      error.value = cause instanceof ApiError ? cause.message : "AI 状态加载失败，请重试";
      throw cause;
    }
  }

  async function loadSessions() {
    loading.value = true;
    error.value = "";
    try {
      sessions.value = (await listAiSessions()).data.items;
      return sessions.value;
    } catch (cause) {
      error.value = cause instanceof ApiError ? cause.message : "AI 会话加载失败，请重试";
      throw cause;
    } finally {
      loading.value = false;
    }
  }

  function openPanel() {
    open.value = true;
  }

  function closePanel() {
    open.value = false;
  }

  async function createSession(productId?: number) {
    loading.value = true;
    error.value = "";
    try {
      const response = await createAiSession(productId ? { productId } : {});
      current.value = response.data;
      sessions.value = [
        {
          id: response.data.id,
          title: response.data.title,
          createdAt: response.data.createdAt,
          updatedAt: response.data.updatedAt,
        },
        ...sessions.value.filter((session) => session.id !== response.data.id),
      ];
      return response.data;
    } catch (cause) {
      error.value = cause instanceof ApiError ? cause.message : "AI 会话创建失败，请重试";
      throw cause;
    } finally {
      loading.value = false;
    }
  }

  async function selectSession(session: AiSessionSummary) {
    loading.value = true;
    error.value = "";
    try {
      current.value = (await getAiSession(session.id)).data;
      return current.value;
    } catch (cause) {
      if (isMissingSession(cause)) {
        current.value = null;
        await loadSessions();
        error.value = "该 AI 会话已不存在，会话列表已刷新";
      } else {
        error.value = cause instanceof ApiError ? cause.message : "会话打开失败，请重试";
      }
      throw cause;
    } finally {
      loading.value = false;
    }
  }

  async function sendMessage(content: string) {
    if (!current.value) return;
    sending.value = true;
    error.value = "";
    try {
      const response = await sendAiMessage(current.value.id, content);
      current.value.messages.push(response.data.userMessage, response.data.assistantMessage);
      if (status.value) {
        status.value = {
          ...status.value,
          dailyUsed: status.value.dailyUsed + 1,
          dailyRemaining: Math.max(0, status.value.dailyRemaining - 1),
        };
      }
      return response.data;
    } catch (cause) {
      if (isMissingSession(cause)) {
        current.value = null;
        await loadSessions();
        error.value = "该 AI 会话已不存在，会话列表已刷新";
      } else {
        error.value = cause instanceof ApiError ? cause.message : "AI 服务暂时不可用，请稍后重试";
      }
      throw cause;
    } finally {
      sending.value = false;
    }
  }

  async function deleteSession(id: number) {
    loading.value = true;
    error.value = "";
    try {
      await deleteAiSession(id);
      sessions.value = sessions.value.filter((session) => session.id !== id);
      if (current.value?.id === id) {
        current.value = null;
        const next = sessions.value[0];
        if (next) await selectSession(next);
      }
    } catch (cause) {
      if (isMissingSession(cause)) {
        current.value = null;
        await loadSessions();
        error.value = "该 AI 会话已不存在，会话列表已刷新";
      } else {
        error.value = cause instanceof ApiError ? cause.message : "会话删除失败，请重试";
      }
      throw cause;
    } finally {
      loading.value = false;
    }
  }

  return {
    sessions,
    current,
    status,
    open,
    loading,
    sending,
    error,
    hasSessions,
    openPanel,
    closePanel,
    loadStatus,
    loadSessions,
    createSession,
    selectSession,
    sendMessage,
    deleteSession,
  };
});
