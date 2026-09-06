import type {
  ApiResponse,
  CategoryView,
  PageResult,
  ProductDetailView,
  ProductListView,
  ProductSort,
  StockLevel,
  TokenResponse,
  UserView,
} from "@jiyu/shared";
import { http } from "./http";

export { ApiError, configureAuth, refreshSession } from "./http";
export type { AuthContext } from "./http";

function responseData<T>(response: { data: ApiResponse<T> }): ApiResponse<T> {
  return response.data;
}

export type RegisterRequest = {
  email: string;
  username: string;
  password: string;
  nickname?: string;
};

export function register(payload: RegisterRequest) {
  return http.post<ApiResponse<void>>("/auth/register", payload).then(responseData);
}

export function sendVerificationCode(email: string) {
  return http.post<ApiResponse<void>>("/auth/send-verification-code", { email }).then(responseData);
}

export function verifyEmail(email: string, code: string) {
  return http.post<ApiResponse<void>>("/auth/verify-email", { email, code }).then(responseData);
}

export function login(identifier: string, password: string) {
  return http
    .post<ApiResponse<TokenResponse>>("/auth/login", { identifier, password })
    .then(responseData);
}

export function refresh(refreshToken: string) {
  return http
    .post<ApiResponse<TokenResponse>>("/auth/refresh", { refreshToken }, { _skipAuthRefresh: true })
    .then(responseData);
}

export function me() {
  return http.get<ApiResponse<UserView>>("/auth/me").then(responseData);
}

export function logout(refreshToken: string) {
  return http.post<ApiResponse<void>>("/auth/logout", { refreshToken }).then(responseData);
}

export function getCategories() {
  return http.get<ApiResponse<CategoryView[]>>("/categories").then(responseData);
}

export type ProductListQuery = {
  page?: number;
  size?: number;
  categoryId?: number;
  brand?: string;
  keyword?: string;
  /** 金额单位：分。 */
  minPriceCents?: number;
  /** 金额单位：分。 */
  maxPriceCents?: number;
  stockLevel?: StockLevel;
  sort?: ProductSort;
};

export function listProducts(query: ProductListQuery = {}) {
  const params = Object.fromEntries(
    Object.entries(query).filter(([, value]) => value !== undefined && value !== ""),
  );
  return http
    .get<ApiResponse<PageResult<ProductListView>>>("/products", { params })
    .then(responseData);
}

export function getProductDetail(id: number) {
  return http.get<ApiResponse<ProductDetailView>>(`/products/${id}`).then(responseData);
}
