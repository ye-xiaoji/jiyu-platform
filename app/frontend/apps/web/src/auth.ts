import { computed, ref } from "vue";
import { defineStore } from "pinia";
import {
  ApiError,
  login,
  logout,
  me,
  refresh,
  register,
  sendVerificationCode,
  verifyEmail,
} from "@jiyu/api-client";
import type { TokenResponse, UserView } from "@jiyu/shared";

const STORAGE_KEY = "jiyu.web.auth";

function readSession(): TokenResponse | null {
  const saved = localStorage.getItem(STORAGE_KEY);
  if (!saved) return null;
  try {
    return JSON.parse(saved) as TokenResponse;
  } catch {
    localStorage.removeItem(STORAGE_KEY);
    return null;
  }
}

export const useAuthStore = defineStore("web-auth", () => {
  const session = ref<TokenResponse | null>(readSession());
  const user = ref<UserView | null>(session.value?.user ?? null);
  const isAuthenticated = computed(() => Boolean(session.value?.accessToken));

  function save(next: TokenResponse) {
    session.value = next;
    user.value = next.user;
    localStorage.setItem(STORAGE_KEY, JSON.stringify(next));
  }

  async function signIn(identifier: string, password: string) {
    const response = await login(identifier, password);
    if (response.data.user.role !== "USER") {
      clear();
      throw new ApiError("该账号没有用户端权限", 403, "FORBIDDEN");
    }
    save(response.data);
  }

  async function signUp(payload: Parameters<typeof register>[0]) {
    await register(payload);
  }

  async function verify(email: string, code: string) {
    await verifyEmail(email, code);
  }

  async function resend(email: string) {
    await sendVerificationCode(email);
  }

  async function loadMe() {
    if (!session.value) return;
    try {
      const response = await me(session.value.accessToken);
      if (response.data.role !== "USER") {
        clear();
        throw new ApiError("该账号没有用户端权限", 403, "FORBIDDEN");
      }
      user.value = response.data;
      session.value.user = response.data;
      localStorage.setItem(STORAGE_KEY, JSON.stringify(session.value));
    } catch (error) {
      if (error instanceof ApiError && (error.status === 401 || error.status === 403)) clear();
      throw error;
    }
  }

  async function renew() {
    if (!session.value) return false;
    try {
      const response = await refresh(session.value.refreshToken);
      save(response.data);
      return true;
    } catch {
      clear();
      return false;
    }
  }

  async function signOut() {
    if (session.value) {
      await logout(session.value.accessToken, session.value.refreshToken).catch(() => undefined);
    }
    clear();
  }

  function clear() {
    session.value = null;
    user.value = null;
    localStorage.removeItem(STORAGE_KEY);
  }

  return {
    session,
    user,
    isAuthenticated,
    signIn,
    signUp,
    verify,
    resend,
    loadMe,
    renew,
    signOut,
    clear,
  };
});
