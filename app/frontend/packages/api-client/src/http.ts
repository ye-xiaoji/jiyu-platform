import axios, { type AxiosError, type AxiosInstance, type InternalAxiosRequestConfig } from "axios";
import type { ApiResponse, TokenResponse } from "@jiyu/shared";

declare module "axios" {
  interface AxiosRequestConfig {
    _authRetry?: boolean;
    _skipAuthRefresh?: boolean;
  }
}

export const API_BASE_URL = import.meta.env.VITE_API_BASE_URL ?? "/api";

export type AuthContext = {
  getAccessToken: () => string | null;
  getRefreshToken: () => string | null;
  onTokensRefreshed: (tokens: TokenResponse) => void | Promise<void>;
  onUnauthorized: () => void;
};

type RetryableRequestConfig = InternalAxiosRequestConfig & {
  _authRetry?: boolean;
  _skipAuthRefresh?: boolean;
};

let authContext: AuthContext | undefined;
let refreshPromise: Promise<boolean> | undefined;

export function getAccessToken(): string | null {
  return authContext?.getAccessToken() ?? null;
}

export class ApiError extends Error {
  constructor(
    message: string,
    readonly status: number,
    readonly code?: string,
  ) {
    super(message);
    this.name = "ApiError";
    Object.setPrototypeOf(this, new.target.prototype);
  }
}

export const http: AxiosInstance = axios.create({
  baseURL: API_BASE_URL,
  headers: { "Content-Type": "application/json" },
});

export function configureAuth(ctx: AuthContext): void {
  authContext = ctx;
}

function isAxiosError(error: unknown): error is AxiosError {
  return axios.isAxiosError(error);
}

function toApiError(error: unknown): ApiError {
  if (error instanceof ApiError) return error;
  if (isAxiosError(error)) {
    const payload = error.response?.data as Partial<ApiResponse<unknown>> | undefined;
    return new ApiError(
      payload?.message ?? (error.response ? `请求失败：${error.response.status}` : "网络连接失败"),
      error.response?.status ?? 0,
      payload?.code,
    );
  }
  return new ApiError("请求失败，请稍后重试", 0);
}

function getConfig(error: AxiosError): RetryableRequestConfig | undefined {
  return error.config as RetryableRequestConfig | undefined;
}

async function refreshWithCurrentSession(): Promise<boolean> {
  const ctx = authContext;
  const refreshToken = ctx?.getRefreshToken();
  if (!ctx || !refreshToken) {
    ctx?.onUnauthorized();
    return false;
  }
  if (!refreshPromise) {
    refreshPromise = http
      .post<ApiResponse<TokenResponse>>(
        "/auth/refresh",
        { refreshToken },
        { _skipAuthRefresh: true },
      )
      .then(async (response) => {
        await ctx.onTokensRefreshed(response.data.data);
        return true;
      })
      .catch(() => {
        // 刷新失败意味着当前会话无法可信地续期，故主动清理并回到登录页。
        ctx.onUnauthorized();
        return false;
      })
      .finally(() => {
        refreshPromise = undefined;
      });
  }
  return refreshPromise ?? Promise.resolve(false);
}

export function refreshSession(): Promise<boolean> {
  return refreshWithCurrentSession();
}

http.interceptors.request.use((config) => {
  const accessToken = authContext?.getAccessToken();
  if (accessToken && !config._skipAuthRefresh) {
    config.headers.Authorization = `Bearer ${accessToken}`;
  }
  return config;
});

http.interceptors.response.use(
  (response) => {
    const payload = response.data as ApiResponse<unknown>;
    if (!payload || typeof payload !== "object" || !payload.code) {
      throw new ApiError("响应格式错误", response.status);
    }
    if (payload?.code && payload.code !== "OK") {
      throw new ApiError(payload.message, response.status, payload.code);
    }
    return response;
  },
  async (error: AxiosError) => {
    const config = getConfig(error);
    if (
      error.response?.status === 401 &&
      config &&
      !config._authRetry &&
      !config._skipAuthRefresh
    ) {
      const refreshed = await refreshWithCurrentSession();
      if (refreshed) {
        config._authRetry = true;
        config.headers.Authorization = `Bearer ${authContext?.getAccessToken() ?? ""}`;
        return http.request(config);
      }
    }
    return Promise.reject(toApiError(error));
  },
);
