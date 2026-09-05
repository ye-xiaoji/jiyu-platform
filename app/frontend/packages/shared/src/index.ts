export type UserRole = "USER" | "ADMIN";
export type UserStatus = "UNVERIFIED" | "NORMAL" | "DISABLED" | "DELETED";

export type UserView = {
  id: number;
  username: string;
  nickname: string;
  email: string;
  role: UserRole;
  status: UserStatus;
  emailVerified: boolean;
  createdAt: string;
};

export type TokenResponse = {
  accessToken: string;
  refreshToken: string;
  tokenType: "Bearer";
  expiresIn: number;
  user: UserView;
};

export type ApiResponse<T> = {
  code: string;
  message: string;
  data: T;
  timestamp: string;
};

export const APP_NAME = "机域";
export const API_BASE_URL = "/api";
