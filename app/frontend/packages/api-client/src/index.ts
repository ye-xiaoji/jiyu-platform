import type { ApiResponse, TokenResponse, UserView } from "@jiyu/shared";

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL ?? "/api";

export class ApiError extends Error {
  constructor(
    message: string,
    readonly status: number,
    readonly code?: string,
  ) {
    super(message);
  }
}

export async function request<T>(input: string, init?: RequestInit): Promise<ApiResponse<T>> {
  const response = await fetch(`${API_BASE_URL}${input}`, {
    ...init,
    headers: { "Content-Type": "application/json", ...init?.headers },
  });

  let payload: ApiResponse<T>;
  try {
    payload = (await response.json()) as ApiResponse<T>;
  } catch {
    throw new ApiError(
      response.ok ? "响应格式错误" : `请求失败：${response.status}`,
      response.status,
    );
  }
  if (!response.ok || payload.code !== "OK") {
    throw new ApiError(payload.message, response.status, payload.code);
  }
  return payload;
}

export type RegisterRequest = {
  email: string;
  username: string;
  password: string;
  nickname?: string;
};

export function register(payload: RegisterRequest) {
  return request<void>("/auth/register", { method: "POST", body: JSON.stringify(payload) });
}

export function sendVerificationCode(email: string) {
  return request<void>("/auth/send-verification-code", {
    method: "POST",
    body: JSON.stringify({ email }),
  });
}

export function verifyEmail(email: string, code: string) {
  return request<void>("/auth/verify-email", {
    method: "POST",
    body: JSON.stringify({ email, code }),
  });
}

export function login(identifier: string, password: string) {
  return request<TokenResponse>("/auth/login", {
    method: "POST",
    body: JSON.stringify({ identifier, password }),
  });
}

export function refresh(refreshToken: string) {
  return request<TokenResponse>("/auth/refresh", {
    method: "POST",
    body: JSON.stringify({ refreshToken }),
  });
}

export function me(accessToken: string) {
  return request<UserView>("/auth/me", {
    headers: { Authorization: `Bearer ${accessToken}` },
  });
}

export function logout(accessToken: string, refreshToken: string) {
  return request<void>("/auth/logout", {
    method: "POST",
    headers: { Authorization: `Bearer ${accessToken}` },
    body: JSON.stringify({ refreshToken }),
  });
}
