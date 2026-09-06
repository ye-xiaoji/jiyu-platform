import { computed, ref } from "vue";
import { defineStore } from "pinia";
import { ApiError, login, logout, me, refreshSession } from "@jiyu/api-client";
import type { TokenResponse, UserView } from "@jiyu/shared";

const STORAGE_KEY = "jiyu.admin.auth";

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

export const useAuthStore = defineStore("admin-auth", () => {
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
    if (response.data.user.role !== "ADMIN") {
      clear();
      throw new ApiError("该账号没有管理端权限", 403, "FORBIDDEN");
    }
    save(response.data);
  }

  async function loadMe() {
    if (!session.value) return;
    try {
      const response = await me();
      if (response.data.role !== "ADMIN") {
        clear();
        throw new ApiError("该账号没有管理端权限", 403, "FORBIDDEN");
      }
      user.value = response.data;
    } catch (error) {
      if (
        error instanceof ApiError &&
        (error.status === 401 ||
          error.status === 403 ||
          error.code === "ACCOUNT_DISABLED" ||
          error.code === "AUTH_REQUIRED")
      )
        clear();
      throw error;
    }
  }

  async function renew() {
    if (!session.value) return false;
    return refreshSession();
  }

  async function signOut() {
    if (session.value) await logout(session.value.refreshToken).catch(() => undefined);
    clear();
  }

  function clear() {
    session.value = null;
    user.value = null;
    localStorage.removeItem(STORAGE_KEY);
  }

  return { session, user, isAuthenticated, save, signIn, loadMe, renew, signOut, clear };
});
