import type { ApiResponse } from "@jiyu/shared";

export async function request<T>(
  input: string,
  init?: RequestInit,
): Promise<ApiResponse<T>> {
  const response = await fetch(`/api${input}`, {
    ...init,
    headers: { "Content-Type": "application/json", ...init?.headers },
  });

  if (!response.ok) {
    throw new Error(`请求失败：${response.status}`);
  }

  return response.json() as Promise<ApiResponse<T>>;
}
