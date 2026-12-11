import { computed, ref } from "vue";
import { defineStore } from "pinia";
import {
  ApiError,
  createAiSession,
  deleteAiSession,
  getAiSession,
  getAiStatus,
  listAiSessions,
  streamAiMessage,
} from "@jiyu/api-client";
import type { AiMessageView, AiSessionDetail, AiSessionSummary, AiStatusView } from "@jiyu/shared";

export const useAiStore = defineStore("web-ai", () => {
  const sessions = ref<AiSessionSummary[]>([]);
  const current = ref<AiSessionDetail | null>(null);
  const status = ref<AiStatusView | null>(null);
  const open = ref(false);
  const loading = ref(false);
  const sending = ref(false);
  const error = ref("");
  const abortController = ref<AbortController | null>(null);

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
    const sessionId = current.value.id;
    const controller = new AbortController();
    abortController.value = controller;
    const now = new Date().toISOString();
    const userMessage: AiMessageView = {
      id: -Date.now(),
      role: "USER",
      content,
      promptTokens: 0,
      completionTokens: 0,
      createdAt: now,
      sources: [],
      incomplete: false,
    };
    const assistantMessage: AiMessageView = {
      id: userMessage.id - 1,
      role: "ASSISTANT",
      content: "",
      promptTokens: 0,
      completionTokens: 0,
      createdAt: now,
      sources: [],
      incomplete: false,
    };
    current.value.messages.push(userMessage, assistantMessage);
    const streamed = current.value.messages[current.value.messages.length - 1];
    try {
      const response = await streamAiMessage(sessionId, content, controller.signal);
      if (!response.body) throw new Error("浏览器不支持流式响应");
      const reader = response.body.getReader();
      const decoder = new TextDecoder();
      let buffer = "";
      let finished = false;
      const consume = (raw: string) => {
        const lines = raw.split(/\r?\n/);
        let event = "message";
        let data = "";
        for (const line of lines) {
          if (line.startsWith("event:")) event = line.slice(6).trim();
          if (line.startsWith("data:")) data += line.slice(5).trim();
        }
        if (!data) return;
        const payload = JSON.parse(data) as {
          text?: string;
          messageId?: number;
          sources?: AiMessageView["sources"];
          proposedAction?: AiMessageView["proposedAction"];
          promptTokens?: number;
          completionTokens?: number;
          code?: string;
          message?: string;
        };
        if (event === "delta" && payload.text) streamed.content += payload.text;
        if (event === "done") {
          streamed.id = payload.messageId ?? streamed.id;
          streamed.sources = payload.sources ?? [];
          streamed.proposedAction = payload.proposedAction ?? null;
          streamed.promptTokens = payload.promptTokens ?? 0;
          streamed.completionTokens = payload.completionTokens ?? 0;
          finished = true;
        }
        if (event === "error") {
          throw new ApiError(payload.message ?? "AI 服务暂时不可用，请重试", 200, payload.code);
        }
      };
      while (!finished) {
        const chunk = await reader.read();
        if (chunk.done) break;
        buffer += decoder.decode(chunk.value, { stream: true });
        const frames = buffer.split(/\r?\n\r?\n/);
        buffer = frames.pop() ?? "";
        for (const frame of frames) consume(frame);
      }
      if (buffer.trim()) consume(buffer);
      if (!finished && !controller.signal.aborted) throw new Error("流式响应提前结束");
      if (finished) {
        const fresh = (await getAiSession(sessionId)).data;
        if (current.value?.id === sessionId) current.value = fresh;
      }
    } catch (cause) {
      await reloadSession(sessionId);
      if (controller.signal.aborted) {
        error.value = "回答已停止";
      } else if (isMissingSession(cause)) {
        current.value = null;
        await loadSessions();
        error.value = "该 AI 会话已不存在，会话列表已刷新";
      } else {
        error.value = cause instanceof ApiError ? cause.message : "AI 服务暂时不可用，请稍后重试";
      }
      throw cause;
    } finally {
      abortController.value = null;
      sending.value = false;
      try {
        status.value = (await getAiStatus()).data;
      } catch {
        // 保留原错误，状态刷新失败不覆盖用户可见提示。
      }
    }
  }

  async function reloadSession(id: number) {
    try {
      const fresh = (await getAiSession(id)).data;
      if (current.value?.id === id) current.value = fresh;
    } catch (cause) {
      if (isMissingSession(cause)) {
        current.value = null;
        await loadSessions();
      }
    }
  }

  function stopStreaming() {
    abortController.value?.abort();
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
    abortController,
    error,
    hasSessions,
    openPanel,
    closePanel,
    loadStatus,
    loadSessions,
    createSession,
    selectSession,
    sendMessage,
    stopStreaming,
    deleteSession,
  };
});
