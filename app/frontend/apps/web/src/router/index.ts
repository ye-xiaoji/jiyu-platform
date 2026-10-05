import { createRouter, createWebHistory } from "vue-router";
import { useAuthStore } from "../stores/auth";
import { pinia } from "../stores";

export const router = createRouter({
  history: createWebHistory(),
  routes: [
    {
      path: "/login",
      component: () => import("../views/auth/AuthView.vue"),
      meta: { guestOnly: true },
    },
    {
      path: "/password-reset",
      component: () => import("../views/auth/PasswordResetView.vue"),
      meta: { guestOnly: true },
    },
    {
      path: "/",
      component: () => import("../views/home/HomeView.vue"),
    },
    { path: "/mall", component: () => import("../views/mall/MallListView.vue") },
    {
      path: "/products/:id(\\d+)",
      component: () => import("../views/product/ProductDetailView.vue"),
    },
    {
      path: "/cart",
      component: () => import("../views/cart/CartView.vue"),
      meta: { requiresAuth: true },
    },
    {
      path: "/checkout",
      component: () => import("../views/checkout/CheckoutView.vue"),
      meta: { requiresAuth: true },
    },
    {
      path: "/orders",
      component: () => import("../views/order/OrderListView.vue"),
      meta: { requiresAuth: true },
    },
    {
      path: "/orders/:id(\\d+)",
      component: () => import("../views/order/OrderDetailView.vue"),
      meta: { requiresAuth: true },
    },
    {
      path: "/me",
      component: () => import("../views/me/MeView.vue"),
      meta: { requiresAuth: true },
    },
    {
      path: "/ai",
      component: () => import("../views/ai/AiPage.vue"),
      meta: { requiresAuth: true },
    },
    { path: "/community", component: () => import("../views/community/CommunityHomeView.vue") },
    {
      path: "/community/publish",
      component: () => import("../views/community/CommunityPublishView.vue"),
      meta: { requiresAuth: true },
    },
    { path: "/posts/:id(\\d+)", component: () => import("../views/community/PostDetailView.vue") },
    {
      path: "/posts/:id(\\d+)/edit",
      component: () => import("../views/community/CommunityPublishView.vue"),
      meta: { requiresAuth: true },
    },
    { path: "/forum", component: () => import("../views/forum/ForumView.vue") },
    {
      path: "/forum/publish",
      component: () => import("../views/forum/ArticlePublishView.vue"),
      meta: { requiresAuth: true },
    },
    {
      path: "/articles/:id(\\d+)",
      component: () => import("../views/forum/ArticleDetailView.vue"),
    },
    {
      path: "/articles/:id(\\d+)/edit",
      component: () => import("../views/forum/ArticlePublishView.vue"),
      meta: { requiresAuth: true },
    },
    { path: "/:pathMatch(.*)*", redirect: "/" },
  ],
});

router.beforeEach((to) => {
  const auth = useAuthStore(pinia);
  if (to.meta.requiresAuth && !auth.isAuthenticated) return "/login";
  if (to.meta.guestOnly && auth.isAuthenticated) return "/";
  return true;
});
