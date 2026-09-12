import { createRouter, createWebHistory } from "vue-router";
import { useAuthStore } from "../stores/auth";
import { pinia } from "../stores";
import AuthView from "../views/auth/AuthView.vue";
import PasswordResetView from "../views/auth/PasswordResetView.vue";
import HomeView from "../views/home/HomeView.vue";
import MallListView from "../views/mall/MallListView.vue";
import ProductDetailView from "../views/product/ProductDetailView.vue";
import CartView from "../views/cart/CartView.vue";
import CheckoutView from "../views/checkout/CheckoutView.vue";
import OrderListView from "../views/order/OrderListView.vue";
import OrderDetailView from "../views/order/OrderDetailView.vue";
import CommunityHomeView from "../views/community/CommunityHomeView.vue";
import CommunityPublishView from "../views/community/CommunityPublishView.vue";
import PostDetailView from "../views/community/PostDetailView.vue";
import ForumView from "../views/forum/ForumView.vue";
import ArticlePublishView from "../views/forum/ArticlePublishView.vue";
import ArticleDetailView from "../views/forum/ArticleDetailView.vue";
import MeView from "../views/me/MeView.vue";

export const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: "/login", component: AuthView, meta: { guestOnly: true } },
    { path: "/password-reset", component: PasswordResetView, meta: { guestOnly: true } },
    { path: "/", component: HomeView, meta: { requiresAuth: true } },
    { path: "/mall", component: MallListView },
    { path: "/products/:id(\\d+)", component: ProductDetailView },
    { path: "/cart", component: CartView, meta: { requiresAuth: true } },
    { path: "/checkout", component: CheckoutView, meta: { requiresAuth: true } },
    { path: "/orders", component: OrderListView, meta: { requiresAuth: true } },
    { path: "/orders/:id(\\d+)", component: OrderDetailView, meta: { requiresAuth: true } },
    { path: "/me", component: MeView, meta: { requiresAuth: true } },
    { path: "/community", component: CommunityHomeView },
    { path: "/community/publish", component: CommunityPublishView, meta: { requiresAuth: true } },
    { path: "/posts/:id(\\d+)", component: PostDetailView },
    { path: "/posts/:id(\\d+)/edit", component: CommunityPublishView, meta: { requiresAuth: true } },
    { path: "/forum", component: ForumView },
    { path: "/forum/publish", component: ArticlePublishView, meta: { requiresAuth: true } },
    { path: "/articles/:id(\\d+)", component: ArticleDetailView },
    { path: "/articles/:id(\\d+)/edit", component: ArticlePublishView, meta: { requiresAuth: true } },
    { path: "/:pathMatch(.*)*", redirect: "/" },
  ],
});

router.beforeEach((to) => {
  const auth = useAuthStore(pinia);
  if (to.meta.requiresAuth && !auth.isAuthenticated) return "/login";
  if (to.meta.guestOnly && auth.isAuthenticated) return "/";
  return true;
});
