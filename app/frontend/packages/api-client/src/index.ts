import type {
  ApiResponse,
  AdminOrderDetailView,
  AdminOrderSummary,
  AdminProductDetailView,
  AdminProductListView,
  AdminProductSkuView,
  AdminContentArticleView,
  AdminContentCommentView,
  AdminContentPostView,
  AdminOverviewView,
  AdminAiStatsView,
  AdminUserView,
  AdminMediaView,
  MediaScene,
  MediaView,
  ArticleCategory,
  ArticleCreateRequest,
  ArticleDetailView,
  ArticleView,
  AiSendMessageView,
  AiCreateSessionRequest,
  AiSessionDetail,
  AiSessionSummary,
  AiStatusView,
  CategoryView,
  CartSummary,
  ChangePasswordRequest,
  ChangeEmailRequest,
  CommentCreateRequest,
  CommentTargetType,
  CommentView,
  MyCommentView,
  ContentVisibilityStatus,
  FavoriteItemView,
  FavoriteTargetType,
  HelpStatus,
  FavoriteToggleView,
  LikeTargetType,
  LikeToggleView,
  OrderCreateRequest,
  OrderDetailView,
  OrderSummary,
  OrderStatus,
  PageResult,
  ProductDetailView,
  ProductListView,
  ProductSort,
  ProductStatus,
  PurchaseIntentStatus,
  PurchaseIntentType,
  PurchaseIntentView,
  ServiceTicketStatus,
  ServiceTicketView,
  AdminPurchaseIntentView,
  SkuStatus,
  PostCreateRequest,
  PostDetailView,
  PostView,
  PostSort,
  ProfileView,
  StatsView,
  StockLevel,
  TokenResponse,
  UpdateMyProfileRequest,
  UserView,
  UserStatus,
} from "@jiyu/shared";
import { API_BASE_URL, ApiError, getAccessToken, http, refreshSession } from "./http";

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

export function sendPasswordResetCode(email: string) {
  return http
    .post<ApiResponse<void>>("/auth/password-reset/send-code", { email })
    .then(responseData);
}

export function confirmPasswordReset(email: string, code: string, newPassword: string) {
  return http
    .post<ApiResponse<void>>("/auth/password-reset/confirm", { email, code, newPassword })
    .then(responseData);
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

export function uploadMedia(file: File, scene: MediaScene = "common") {
  const form = new FormData();
  form.append("file", file);
  form.append("scene", scene);
  return http
    .post<ApiResponse<MediaView>>("/media", form, {
      headers: { "Content-Type": "multipart/form-data" },
    })
    .then(responseData);
}

export function adminListMedia(
  query: {
    page?: number;
    size?: number;
    type?: "IMAGE" | "VIDEO";
    orphan?: boolean;
    sort?: "created_asc" | "created_desc";
  } = {},
) {
  return http
    .get<ApiResponse<import("@jiyu/shared").PageResult<AdminMediaView>>>("/admin/media", {
      params: query,
    })
    .then(responseData);
}

export function adminDeleteMedia(id: number) {
  return http.delete<ApiResponse<void>>(`/admin/media/${id}`).then(responseData);
}

export function adminPreviewMediaCleanup() {
  return http
    .get<ApiResponse<{ count: number }>>("/admin/media/orphans/preview")
    .then(responseData);
}

export function adminCleanupMedia() {
  return http
    .post<ApiResponse<{ count: number }>>("/admin/media/orphans/cleanup")
    .then(responseData);
}

export function getCategories() {
  return http.get<ApiResponse<CategoryView[]>>("/categories").then(responseData);
}

export type ProductListQuery = {
  page?: number;
  size?: number;
  categoryId?: number;
  /** 汇总大类下的多个真实分类，服务端统一排序和分页。 */
  categoryIds?: number[];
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
    Object.entries(query)
      .filter(([, value]) => value !== undefined)
      .map(([key, value]) => [key, key === "categoryIds" ? (value as number[]).join(",") : value]),
  );
  return http
    .get<ApiResponse<PageResult<ProductListView>>>("/products", { params })
    .then(responseData);
}

export function getProductDetail(id: number) {
  return http.get<ApiResponse<ProductDetailView>>(`/products/${id}`).then(responseData);
}

export type AdminProductListQuery = {
  page?: number;
  size?: number;
  categoryId?: number;
  status?: ProductStatus;
  recommended?: boolean;
};

export type AdminProductUpdateRequest = {
  title: string;
  subtitle?: string;
  brand?: string;
  categoryId: number;
  coverUrl: string;
  images?: string[];
  videoUrl?: string;
  description?: string;
  params?: Record<string, unknown>;
  scenario?: string;
  status: ProductStatus;
  version: number;
};

export type AdminSkuUpdateRequest = {
  specLabel: string;
  spec: Record<string, unknown>;
  /** 金额单位：分。 */
  priceCents: number;
  stock: number;
  status: SkuStatus;
  version: number;
};

function adminProductParams(query: AdminProductListQuery = {}) {
  return Object.fromEntries(Object.entries(query).filter(([, value]) => value !== undefined));
}

export function adminListProducts(query: AdminProductListQuery = {}) {
  return http
    .get<ApiResponse<PageResult<AdminProductListView>>>("/admin/products", {
      params: adminProductParams(query),
    })
    .then(responseData);
}

export function adminGetProduct(id: number) {
  return http.get<ApiResponse<AdminProductDetailView>>(`/admin/products/${id}`).then(responseData);
}

export function adminUpdateProduct(id: number, payload: AdminProductUpdateRequest) {
  return http
    .put<ApiResponse<AdminProductDetailView>>(`/admin/products/${id}`, payload)
    .then(responseData);
}

export function adminSetProductRecommendation(id: number, recommended: boolean, version: number) {
  return http
    .patch<ApiResponse<AdminProductDetailView>>(`/admin/products/${id}/recommendation`, {
      recommended,
      version,
    })
    .then(responseData);
}

export function adminListProductSkus(id: number) {
  return http
    .get<ApiResponse<AdminProductSkuView[]>>(`/admin/products/${id}/skus`)
    .then(responseData);
}

export function adminUpdateProductSku(
  productId: number,
  skuId: number,
  payload: AdminSkuUpdateRequest,
) {
  return http
    .put<ApiResponse<AdminProductSkuView>>(`/admin/products/${productId}/skus/${skuId}`, payload)
    .then(responseData);
}

export type AdminUserListQuery = {
  page?: number;
  size?: number;
  status?: UserStatus;
  keyword?: string;
  sort?: "created_desc" | "created_asc" | "username_asc" | "email_asc" | "status";
};

export function adminListUsers(query: AdminUserListQuery = {}) {
  const params = Object.fromEntries(
    Object.entries(query).filter(([, value]) => value !== undefined && value !== ""),
  );
  return http
    .get<ApiResponse<PageResult<AdminUserView>>>("/admin/users", { params })
    .then(responseData);
}

export function adminUpdateUserStatus(id: number, status: UserStatus) {
  return http
    .patch<ApiResponse<AdminUserView>>(`/admin/users/${id}/status`, { status })
    .then(responseData);
}

export function adminGetOverview() {
  return http.get<ApiResponse<AdminOverviewView>>("/admin/overview").then(responseData);
}

export function getAiStatus() {
  return http.get<ApiResponse<AiStatusView>>("/ai/status").then(responseData);
}

export function createAiSession(payload: AiCreateSessionRequest = {}) {
  return http.post<ApiResponse<AiSessionDetail>>("/ai/sessions", payload).then(responseData);
}

export function listAiSessions(page = 1, size = 12) {
  return http
    .get<ApiResponse<PageResult<AiSessionSummary>>>("/ai/sessions", { params: { page, size } })
    .then(responseData);
}

export function getAiSession(id: number) {
  return http.get<ApiResponse<AiSessionDetail>>(`/ai/sessions/${id}`).then(responseData);
}

export function sendAiMessage(id: number, content: string) {
  return http
    .post<ApiResponse<AiSendMessageView>>(`/ai/sessions/${id}/messages`, { content })
    .then(responseData);
}

export async function streamAiMessage(
  id: number,
  content: string,
  signal?: AbortSignal,
): Promise<Response> {
  const request = () =>
    fetch(`${API_BASE_URL}/ai/sessions/${id}/messages/stream`, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        ...(getAccessToken() ? { Authorization: `Bearer ${getAccessToken()}` } : {}),
      },
      body: JSON.stringify({ content }),
      signal,
    });
  let response = await request();
  if (response.status === 401 && (await refreshSession())) response = await request();
  if (!response.ok) {
    const payload = (await response.json().catch(() => undefined)) as
      Partial<ApiResponse<unknown>> | undefined;
    throw new ApiError(
      payload?.message ?? `请求失败：${response.status}`,
      response.status,
      payload?.code,
    );
  }
  return response;
}

export function deleteAiSession(id: number) {
  return http.delete<ApiResponse<void>>(`/ai/sessions/${id}`).then(responseData);
}

export function adminGetAiStats() {
  return http.get<ApiResponse<AdminAiStatsView>>("/admin/ai/stats").then(responseData);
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

export type AdminContentListQuery = {
  page?: number;
  size?: number;
  status?: ContentVisibilityStatus;
};

function adminContentParams(query: AdminContentListQuery = {}) {
  return Object.fromEntries(Object.entries(query).filter(([, value]) => value !== undefined));
}

export function adminListContentPosts(query: AdminContentListQuery = {}) {
  return http
    .get<ApiResponse<PageResult<AdminContentPostView>>>("/admin/content/posts", {
      params: adminContentParams(query),
    })
    .then(responseData);
}

export function adminListContentArticles(query: AdminContentListQuery = {}) {
  return http
    .get<ApiResponse<PageResult<AdminContentArticleView>>>("/admin/content/articles", {
      params: adminContentParams(query),
    })
    .then(responseData);
}

export function adminListContentComments(query: AdminContentListQuery = {}) {
  return http
    .get<ApiResponse<PageResult<AdminContentCommentView>>>("/admin/content/comments", {
      params: adminContentParams(query),
    })
    .then(responseData);
}

export function adminSetPostVisibility(id: number, hidden: boolean) {
  return http
    .patch<ApiResponse<AdminContentPostView>>(`/admin/content/posts/${id}/visibility`, { hidden })
    .then(responseData);
}

export function adminSetArticleVisibility(id: number, hidden: boolean) {
  return http
    .patch<ApiResponse<AdminContentArticleView>>(`/admin/content/articles/${id}/visibility`, {
      hidden,
    })
    .then(responseData);
}

export function adminSetCommentVisibility(id: number, hidden: boolean) {
  return http
    .patch<ApiResponse<AdminContentCommentView>>(`/admin/content/comments/${id}/visibility`, {
      hidden,
    })
    .then(responseData);
}

export function adminDeletePost(id: number) {
  return http.delete<ApiResponse<void>>(`/admin/content/posts/${id}`).then(responseData);
}

export function adminDeleteArticle(id: number) {
  return http.delete<ApiResponse<void>>(`/admin/content/articles/${id}`).then(responseData);
}

export function adminDeleteComment(id: number) {
  return http.delete<ApiResponse<void>>(`/admin/content/comments/${id}`).then(responseData);
}

export function listPosts(page = 1, size = 12, sort: PostSort = "latest") {
  return http
    .get<ApiResponse<PageResult<PostView>>>("/posts", { params: { page, size, sort } })
    .then(responseData);
}

export function getPost(id: number) {
  return http.get<ApiResponse<PostDetailView>>(`/posts/${id}`).then(responseData);
}

export function createPost(payload: PostCreateRequest) {
  return http.post<ApiResponse<PostDetailView>>("/posts", payload).then(responseData);
}

export function updatePost(id: number, payload: PostCreateRequest) {
  return http.put<ApiResponse<PostDetailView>>(`/posts/${id}`, payload).then(responseData);
}

export function deletePost(id: number) {
  return http.delete<ApiResponse<void>>(`/posts/${id}`).then(responseData);
}

export function updatePostHelpStatus(id: number, status: HelpStatus) {
  return http
    .patch<ApiResponse<PostDetailView>>(`/posts/${id}/help-status`, { status })
    .then(responseData);
}

export function listArticles(page = 1, size = 12, category?: ArticleCategory) {
  return http
    .get<ApiResponse<PageResult<ArticleView>>>("/articles", {
      params: { page, size, category },
    })
    .then(responseData);
}

export function getArticle(id: number) {
  return http.get<ApiResponse<ArticleDetailView>>(`/articles/${id}`).then(responseData);
}

export function createArticle(payload: ArticleCreateRequest) {
  return http.post<ApiResponse<ArticleDetailView>>("/articles", payload).then(responseData);
}

export function updateArticle(id: number, payload: ArticleCreateRequest) {
  return http.put<ApiResponse<ArticleDetailView>>(`/articles/${id}`, payload).then(responseData);
}

export function deleteArticle(id: number) {
  return http.delete<ApiResponse<void>>(`/articles/${id}`).then(responseData);
}

export function listComments(targetType: CommentTargetType, targetId: number, page = 1, size = 50) {
  return http
    .get<ApiResponse<PageResult<CommentView>>>("/comments", {
      params: { targetType, targetId, page, size },
    })
    .then(responseData);
}

export function createComment(payload: CommentCreateRequest) {
  return http.post<ApiResponse<CommentView>>("/comments", payload).then(responseData);
}

export function deleteComment(id: number) {
  return http.delete<ApiResponse<void>>(`/comments/${id}`).then(responseData);
}

export function toggleLike(targetType: LikeTargetType, targetId: number) {
  return http
    .post<ApiResponse<LikeToggleView>>("/likes/toggle", { targetType, targetId })
    .then(responseData);
}

export function toggleFavorite(targetType: FavoriteTargetType, targetId: number) {
  return http
    .post<ApiResponse<FavoriteToggleView>>("/favorites/toggle", { targetType, targetId })
    .then(responseData);
}

export function getMyProfile() {
  return http.get<ApiResponse<ProfileView>>("/me/profile").then(responseData);
}

export function updateMyProfile(payload: UpdateMyProfileRequest) {
  return http.patch<ApiResponse<ProfileView>>("/me/profile", payload).then(responseData);
}

export function changePassword(payload: ChangePasswordRequest) {
  return http.post<ApiResponse<void>>("/me/password", payload).then(responseData);
}

export function sendChangeEmailCode(newEmail: string, password: string) {
  return http
    .post<ApiResponse<void>>("/me/email/send-code", { newEmail, password })
    .then(responseData);
}

export function changeMyEmail(payload: ChangeEmailRequest) {
  return http.patch<ApiResponse<UserView>>("/me/email", payload).then(responseData);
}

export function getMyPosts(page = 1, size = 12) {
  return http
    .get<ApiResponse<PageResult<PostView>>>("/me/posts", { params: { page, size } })
    .then(responseData);
}

export function getMyArticles(page = 1, size = 12) {
  return http
    .get<ApiResponse<PageResult<ArticleView>>>("/me/articles", { params: { page, size } })
    .then(responseData);
}

export function getMyFavorites(targetType: FavoriteTargetType, page = 1, size = 12) {
  return http
    .get<ApiResponse<PageResult<FavoriteItemView>>>("/me/favorites", {
      params: { targetType, page, size },
    })
    .then(responseData);
}

export function getMyStats() {
  return http.get<ApiResponse<StatsView>>("/me/stats").then(responseData);
}

export function getMyComments(
  page = 1,
  size = 12,
  sort: "created_desc" | "created_asc" = "created_desc",
) {
  return http
    .get<ApiResponse<PageResult<MyCommentView>>>("/me/comments", {
      params: { page, size, sort },
    })
    .then(responseData);
}

export type CreatePurchaseIntentRequest = {
  productId: number;
  skuId?: number;
  type: PurchaseIntentType;
  message: string;
  contact?: string;
};

export function createPurchaseIntent(payload: CreatePurchaseIntentRequest) {
  return http
    .post<ApiResponse<PurchaseIntentView>>("/purchase-intents", payload)
    .then(responseData);
}

export type CreateServiceTicketRequest = {
  productId: number;
  summary: string;
  symptom?: string;
  errorCode?: string;
  sources?: unknown[];
};

export function createServiceTicket(payload: CreateServiceTicketRequest) {
  return http
    .post<ApiResponse<{ id: number; status: string }>>("/service-tickets", payload)
    .then(responseData);
}

export function getMyServiceTickets() {
  return http
    .get<ApiResponse<ServiceTicketView[]>>("/service-tickets")
    .then(responseData);
}

export function getMyPurchaseIntents(page = 1, size = 12) {
  return http
    .get<ApiResponse<PageResult<PurchaseIntentView>>>("/me/purchase-intents", {
      params: { page, size },
    })
    .then(responseData);
}

export function cancelPurchaseIntent(id: number) {
  return http
    .post<ApiResponse<PurchaseIntentView>>(`/purchase-intents/${id}/cancel`)
    .then(responseData);
}

export function getAdminServiceTickets(status?: ServiceTicketStatus) {
  return http
    .get<ApiResponse<ServiceTicketView[]>>("/admin/service-tickets", {
      params: status ? { status } : {},
    })
    .then(responseData);
}

export function updateAdminServiceTicket(
  id: number,
  payload: { status: ServiceTicketStatus; adminNote?: string },
) {
  return http
    .patch<ApiResponse<ServiceTicketView>>(`/admin/service-tickets/${id}`, payload)
    .then(responseData);
}

export type AdminPurchaseIntentListQuery = {
  page?: number;
  size?: number;
  status?: PurchaseIntentStatus;
  type?: PurchaseIntentType;
  productId?: number;
};

export function adminListPurchaseIntents(query: AdminPurchaseIntentListQuery = {}) {
  const params = Object.fromEntries(
    Object.entries(query).filter(([, value]) => value !== undefined),
  );
  return http
    .get<ApiResponse<PageResult<AdminPurchaseIntentView>>>("/admin/purchase-intents", { params })
    .then(responseData);
}

export function adminUpdatePurchaseIntentStatus(id: number, status: PurchaseIntentStatus) {
  return http
    .patch<ApiResponse<AdminPurchaseIntentView>>(`/admin/purchase-intents/${id}/status`, { status })
    .then(responseData);
}
