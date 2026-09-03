export type UserRole = "USER" | "ADMIN";

export type ApiResponse<T> = {
  code: string;
  message: string;
  data: T;
  traceId?: string;
};

export const APP_NAME = "机域";
export const API_BASE_URL = "/api";
