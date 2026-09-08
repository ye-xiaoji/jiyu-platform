import type {
  ApiResponse,
  AdminOrderDetailView,
  AdminOrderSummary,
  CategoryView,
  CartSummary,
  OrderCreateRequest,
  OrderDetailView,
  OrderSummary,
  OrderStatus,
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
    Object.entries(query).filter(([, value]) => value !== undefined),
  );
  return http
    .get<ApiResponse<PageResult<ProductListView>>>("/products", { params })
    .then(responseData);
}

export function getProductDetail(id: number) {
  return http.get<ApiResponse<ProductDetailView>>(`/products/${id}`).then(responseData);
}

export function getCart() {
  return http.get<ApiResponse<CartSummary>>("/cart").then(responseData);
}

export function addCartItem(skuId: number, quantity: number) {
  return http
    .post<ApiResponse<{ count: number }>>("/cart/items", { skuId, quantity })
    .then(responseData);
}

export function updateCartItem(id: number, quantity: number) {
  return http.patch<ApiResponse<void>>(`/cart/items/${id}`, { quantity }).then(responseData);
}

export function removeCartItem(id: number) {
  return http.delete<ApiResponse<void>>(`/cart/items/${id}`).then(responseData);
}

export function createOrder(payload: OrderCreateRequest) {
  return http.post<ApiResponse<OrderDetailView>>("/orders", payload).then(responseData);
}

export function getOrderList(page = 1, size = 20) {
  return http
    .get<ApiResponse<PageResult<OrderSummary>>>("/orders", { params: { page, size } })
    .then(responseData);
}

export function getOrderDetail(id: number) {
  return http.get<ApiResponse<OrderDetailView>>(`/orders/${id}`).then(responseData);
}

export function payOrder(id: number, mockResult: "SUCCESS" | "FAILURE") {
  return http
    .post<ApiResponse<OrderDetailView>>(`/orders/${id}/pay`, { mockResult })
    .then(responseData);
}

export function cancelOrder(id: number) {
  return http.post<ApiResponse<OrderDetailView>>(`/orders/${id}/cancel`).then(responseData);
}

export type AdminOrderListQuery = {
  page?: number;
  size?: number;
  status?: OrderStatus;
};

export function adminListOrders(query: AdminOrderListQuery = {}) {
  const params = Object.fromEntries(
    Object.entries(query).filter(([, value]) => value !== undefined),
  );
  return http
    .get<ApiResponse<PageResult<AdminOrderSummary>>>("/admin/orders", { params })
    .then(responseData);
}

export function getAdminOrderDetail(id: number) {
  return http.get<ApiResponse<AdminOrderDetailView>>(`/admin/orders/${id}`).then(responseData);
}

export function shipOrder(id: number) {
  return http
    .post<ApiResponse<AdminOrderDetailView>>(`/admin/orders/${id}/ship`)
    .then(responseData);
}

export function completeOrder(id: number) {
  return http
    .post<ApiResponse<AdminOrderDetailView>>(`/admin/orders/${id}/complete`)
    .then(responseData);
}
