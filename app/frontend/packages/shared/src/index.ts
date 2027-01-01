export { safeMediaUrl, safeServerMediaUrl } from "./media";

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
  mustChangePassword: boolean;
  createdAt: string;
};

export type AdminUserView = UserView;

export type AdminOverviewView = {
  users: {
    total: number;
    normal: number;
    disabled: number;
    unverified: number;
  };
  products: {
    onSale: number;
    offShelf: number;
    recommended: number;
    skuTotal: number;
  };
  orders: {
    total: number;
    pendingPayment: number;
    paid: number;
    shipped: number;
    completed: number;
    cancelled: number;
    pendingProcessing: number;
    pendingStatuses: OrderStatus[];
  };
  purchaseIntents: {
    total: number;
    pending: number;
    contacted: number;
    closed: number;
    canceled: number;
  };
  content: {
    postTotal: number;
    postVisible: number;
    postHidden: number;
    articleTotal: number;
    articleVisible: number;
    articleHidden: number;
    commentTotal: number;
    commentVisible: number;
    commentHidden: number;
  };
  ai: {
    callToday: number;
    callTotal: number;
    sessionTotal: number;
    failedTotal: number;
  };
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

export type StockLevel = "OUT_OF_STOCK" | "LOW" | "SUFFICIENT";
export type ProductSort = "default" | "recommended" | "sales" | "price_asc" | "price_desc";
export type ProductStatus = "ON_SALE" | "OFF_SHELF";
export type SkuStatus = "ENABLED" | "DISABLED";
export type PurchaseIntentType = "CONSULT" | "PURCHASE";
export type PurchaseIntentStatus = "PENDING" | "CONTACTED" | "CLOSED" | "CANCELED";

export type CategoryView = {
  id: number;
  name: string;
  sort: number;
};

export type ProductListView = {
  id: number;
  title: string;
  subtitle: string | null;
  brand: string | null;
  categoryId: number;
  categoryName: string;
  coverUrl: string;
  /** 金额单位：分。 */
  priceMinCents: number;
  /** 金额单位：分。 */
  priceMaxCents: number;
  stockLevel: StockLevel;
  sales: number;
  createdAt: string;
  recommended: boolean;
  favoriteCount: number;
  isFavorited: boolean;
};

export type ProductSkuView = {
  id: number;
  specLabel: string;
  spec: Record<string, string>;
  /** 金额单位：分。 */
  priceCents: number;
  stockLevel: StockLevel;
  maxBuyQty: number;
};

export type ProductDetailView = {
  id: number;
  title: string;
  subtitle: string | null;
  brand: string | null;
  categoryId: number;
  categoryName: string;
  coverUrl: string;
  images: string[];
  videoUrl: string | null;
  description: string | null;
  params: Record<string, string>;
  scenario: string | null;
  sales: number;
  skus: ProductSkuView[];
  recommended: boolean;
  favoriteCount: number;
  isFavorited: boolean;
};

export type AdminProductListView = {
  id: number;
  title: string;
  brand: string | null;
  categoryId: number;
  categoryName: string | null;
  coverUrl: string;
  /** 金额单位：分。 */
  priceMinCents: number;
  /** 金额单位：分。 */
  priceMaxCents: number;
  totalStock: number;
  skuCount: number;
  sales: number;
  favoriteCount: number;
  recommended: boolean;
  status: ProductStatus;
  version: number;
  createdAt: string;
};

export type AdminProductSkuView = {
  id: number;
  specLabel: string;
  spec: Record<string, unknown>;
  /** 金额单位：分。 */
  priceCents: number;
  stock: number;
  status: SkuStatus;
  version: number;
};

export type AdminProductDetailView = {
  id: number;
  title: string;
  subtitle: string | null;
  brand: string | null;
  categoryId: number;
  categoryName: string | null;
  coverUrl: string;
  images: string[];
  videoUrl: string | null;
  description: string | null;
  params: Record<string, unknown>;
  scenario: string | null;
  sales: number;
  favoriteCount: number;
  recommended: boolean;
  status: ProductStatus;
  version: number;
  skus: AdminProductSkuView[];
};

export type PageResult<T> = {
  items: T[];
  page: number;
  size: number;
  total: number;
};

/** 将后端分为单位的金额格式化为用户可读的元金额。 */
export function formatPriceCents(cents: number): string {
  return `¥${(cents / 100).toLocaleString("zh-CN", {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  })}`;
}

export const STOCK_LEVEL_TEXT: Record<StockLevel, string> = {
  SUFFICIENT: "库存充足",
  LOW: "库存紧张",
  OUT_OF_STOCK: "暂时无货",
};

export const PURCHASE_INTENT_TYPE_TEXT: Record<PurchaseIntentType, string> = {
  CONSULT: "咨询",
  PURCHASE: "采购",
};

export const PURCHASE_INTENT_STATUS_TEXT: Record<PurchaseIntentStatus, string> = {
  PENDING: "待处理",
  CONTACTED: "已联系",
  CLOSED: "已关闭",
  CANCELED: "已撤回",
};

export type CartItemState = "AVAILABLE" | "PRODUCT_OFF_SHELF" | "SKU_DISABLED" | "OUT_OF_STOCK";

export type CartItemView = {
  id: number;
  skuId: number;
  productId: number;
  title: string;
  coverUrl: string;
  brand: string | null;
  specLabel: string;
  spec: Record<string, string>;
  /** 金额单位：分。 */
  unitPriceCents: number;
  quantity: number;
  state: CartItemState;
  maxBuyQty: number;
  /** 金额单位：分。 */
  subtotalCents: number;
};

export type CartSummary = {
  items: CartItemView[];
  /** 金额单位：分，仅统计 AVAILABLE 条目。 */
  totalPriceCents: number;
};

export type OrderStatus = "PENDING_PAYMENT" | "PAID" | "SHIPPED" | "COMPLETED" | "CANCELLED";
export type OrderSource = "CART" | "BUY_NOW";
export type MockPaymentResult = "SUCCESS" | "FAILURE";

export type OrderSummary = {
  id: number;
  orderNo: string;
  status: OrderStatus;
  /** 金额单位：分。 */
  totalPriceCents: number;
  itemCount: number;
  createdAt: string;
};

export type OrderItemView = {
  skuId: number;
  productId: number;
  title: string;
  coverUrl: string;
  specLabel: string;
  spec: Record<string, string>;
  /** 金额单位：分。 */
  priceCents: number;
  quantity: number;
  /** 金额单位：分。 */
  subtotalCents: number;
};

export type OrderDetailView = {
  id: number;
  orderNo: string;
  status: OrderStatus;
  /** 金额单位：分。 */
  totalPriceCents: number;
  contactName: string;
  contactEmail: string;
  remark: string | null;
  paidAt: string | null;
  createdAt: string;
  items: OrderItemView[];
};

export type AdminOrderSummary = OrderSummary & {
  userId: number;
};

export type AdminOrderDetailView = OrderDetailView & {
  userId: number;
};

export type OrderCreateRequest = {
  source: OrderSource;
  skuId?: number;
  quantity?: number;
  idempotencyKey: string;
  contactName: string;
  contactEmail: string;
  remark?: string;
};

export const ORDER_STATUS_TEXT: Record<OrderStatus, string> = {
  PENDING_PAYMENT: "待支付",
  PAID: "已支付",
  SHIPPED: "已发货",
  COMPLETED: "已完成",
  CANCELLED: "已取消",
};

export const APP_NAME = "机域";
export const API_BASE_URL = "/api";

export type PostType = "DEVLOG" | "PROJECT" | "TECH_DEMO" | "HELP";
export type HelpStatus = "OPEN" | "RESOLVED";
export type PostSort = "latest" | "hot" | "recommended";
export type ArticleCategory =
  | "HARDWARE"
  | "SOFTWARE"
  | "ALGORITHM"
  | "ROS_ROS2"
  | "CONTROL_MOTION"
  | "COMPUTER_VISION"
  | "EMBEDDED"
  | "MECHANICAL_STRUCTURE"
  | "PROJECT_SHOWCASE";
export type CommentTargetType = "POST" | "ARTICLE";
export type ContentVisibilityStatus = "VISIBLE" | "HIDDEN";
export type LikeTargetType = "POST" | "ARTICLE";
export type FavoriteTargetType = "POST" | "ARTICLE" | "PRODUCT";
export type LikeToggleView = { liked: boolean; likeCount: number };
export type FavoriteToggleView = { favorited: boolean; favoriteCount: number };

export const POST_TYPE_TEXT: Record<PostType, string> = {
  DEVLOG: "日常开发",
  PROJECT: "项目进展",
  TECH_DEMO: "技术展示",
  HELP: "技术求助",
};

export const HELP_STATUS_TEXT: Record<HelpStatus, string> = {
  OPEN: "待解决",
  RESOLVED: "已解决",
};

export const ARTICLE_CATEGORY_TEXT: Record<ArticleCategory, string> = {
  HARDWARE: "硬件",
  SOFTWARE: "软件",
  ALGORITHM: "算法",
  ROS_ROS2: "ROS / ROS2",
  CONTROL_MOTION: "控制与运动",
  COMPUTER_VISION: "计算机视觉",
  EMBEDDED: "嵌入式",
  MECHANICAL_STRUCTURE: "机械结构",
  PROJECT_SHOWCASE: "项目展示",
};

export type CommunityAuthor = { id: number; username: string; nickname: string | null };
export type PostView = {
  id: number;
  type: PostType;
  helpStatus: HelpStatus | null;
  text: string;
  images: string[];
  videoUrl: string | null;
  author: CommunityAuthor;
  createdAt: string;
  isOwner: boolean;
  likeCount: number;
  favoriteCount: number;
  isLiked: boolean;
  isFavorited: boolean;
};
export type PostDetailView = PostView;
export type ArticleView = {
  id: number;
  category: ArticleCategory;
  title: string;
  coverUrl: string | null;
  summary: string | null;
  author: CommunityAuthor;
  createdAt: string;
  isOwner: boolean;
  likeCount: number;
  favoriteCount: number;
  isLiked: boolean;
  isFavorited: boolean;
};
export type ArticleDetailView = ArticleView & { content: string };
export type CommentView = {
  id: number;
  targetType: CommentTargetType;
  targetId: number;
  parentId: number | null;
  content: string;
  author: CommunityAuthor;
  createdAt: string;
  isOwner: boolean;
};
export type MyCommentView = {
  id: number;
  targetType: CommentTargetType;
  targetId: number;
  targetTitle: string | null;
  targetExists: boolean;
  visibilityStatus: ContentVisibilityStatus;
  content: string;
  createdAt: string;
};

export type AdminContentPostView = {
  id: number;
  type: PostType;
  text: string;
  author: CommunityAuthor;
  createdAt: string;
  visibilityStatus: ContentVisibilityStatus;
  likeCount: number;
  favoriteCount: number;
};

export type AdminContentArticleView = {
  id: number;
  category: ArticleCategory;
  title: string;
  summary: string | null;
  author: CommunityAuthor;
  createdAt: string;
  visibilityStatus: ContentVisibilityStatus;
  likeCount: number;
  favoriteCount: number;
};

export type AdminContentCommentView = {
  id: number;
  targetType: CommentTargetType;
  targetId: number;
  parentId: number | null;
  content: string;
  author: CommunityAuthor;
  createdAt: string;
  visibilityStatus: ContentVisibilityStatus;
};
export type PostCreateRequest = {
  type: PostType;
  text: string;
  images?: string[];
  videoUrl?: string;
};
export type ArticleCreateRequest = {
  category: ArticleCategory;
  title: string;
  summary?: string;
  coverUrl?: string;
  content: string;
};
export type CommentCreateRequest = {
  targetType: CommentTargetType;
  targetId: number;
  parentId?: number;
  content: string;
};

export type ProfileView = {
  id: number;
  username: string;
  nickname: string;
  avatarUrl: string | null;
  bio: string | null;
  techDirection: ArticleCategory | null;
  email: string;
  role: UserRole;
  status: UserStatus;
  createdAt: string;
};

export type UpdateMyProfileRequest = {
  nickname?: string;
  avatarUrl?: string;
  bio?: string;
  techDirection?: ArticleCategory | "";
};

export type ChangePasswordRequest = {
  oldPassword: string;
  newPassword: string;
};

export type ChangeEmailRequest = {
  newEmail: string;
  password: string;
  code: string;
};

export type FavoriteItemView = {
  favoriteId: number;
  targetType: FavoriteTargetType;
  targetId: number;
  title: string;
  coverUrl: string | null;
  favoritedAt: string;
};

export type StatsView = {
  postCount: number;
  articleCount: number;
  favoriteCount: number;
  likeReceived: number;
};
export type MediaType = "IMAGE" | "VIDEO";
export type MediaScene = "avatar" | "post" | "article" | "product" | "common";
export type MediaView = {
  id: number;
  url: string;
  mediaType: MediaType;
  mimeType: string;
  sizeBytes: number;
  width: number | null;
  height: number | null;
  originalName?: string | null;
  createdAt?: string;
};
export type AdminMediaView = {
  media: MediaView;
  ownerId: number | null;
  ownerUsername: string | null;
  referenceCount: number;
  orphan: boolean;
  association: string;
  references: {
    type: "POST" | "ARTICLE" | "USER" | "PRODUCT";
    targetId: number;
    title: string | null;
    url: string;
  }[];
};

export type AiMessageRole = "USER" | "ASSISTANT";
export type AiStatusView = {
  configured: boolean;
  dailyUsed: number;
  dailyRemaining: number;
  dailyLimit: number;
};
export type AiSessionSummary = {
  id: number;
  title: string;
  createdAt: string;
  updatedAt: string;
};
export type AiSourceView = {
  type: "PRODUCT" | "ARTICLE" | "MANUAL";
  id: number;
  title: string;
};
export type AiProposedAction = {
  type: "add_to_cart" | "create_order" | "create_purchase_intent" | "create_service_ticket";
  status: "requires_confirmation";
  payload: { productId?: number; message?: string };
};
export type ServiceTicketStatus = "OPEN" | "PROCESSING" | "RESOLVED" | "CLOSED";

export type ServiceTicketView = {
  id: number;
  userId: number;
  productId: number | null;
  productTitle: string;
  symptom: string;
  errorCode: string;
  summary: string;
  sources: AiSourceView[];
  status: ServiceTicketStatus;
  adminNote: string;
  createdAt: string;
  updatedAt: string;
};

export type AiMessageView = {
  proposedAction?: AiProposedAction | null;
  id: number;
  role: AiMessageRole;
  content: string;
  promptTokens: number;
  completionTokens: number;
  createdAt: string;
  sources: AiSourceView[];
  incomplete: boolean;
};
export type AiSessionDetail = AiSessionSummary & {
  contextProductId: number | null;
  messages: AiMessageView[];
};
export type AiCreateSessionRequest = {
  message?: string;
  productId?: number;
};
export type AiSendMessageView = {
  sessionId: number;
  userMessage: AiMessageView;
  assistantMessage: AiMessageView;
};
export type AdminAiStatsView = {
  callTotal: number;
  sessionTotal: number;
  successTotal: number;
  failedTotal: number;
  averageLatencyMs: number;
  p95LatencyMs: number;
  promptTokens: number;
  completionTokens: number;
  reasoningTokens: number;
  errorCounts: Array<{ errorCode: string; count: number }>;
  trend: Array<{ day: string; calls: number; successes: number; failures: number }>;
};

export type PurchaseIntentView = {
  id: number;
  productId: number;
  productTitle: string;
  skuId: number | null;
  type: PurchaseIntentType;
  message: string;
  contact: string | null;
  status: PurchaseIntentStatus;
  version: number;
  createdAt: string;
  updatedAt: string;
};

export type AdminPurchaseIntentView = PurchaseIntentView & {
  userId: number;
  username: string;
  nickname: string | null;
  email: string;
};
