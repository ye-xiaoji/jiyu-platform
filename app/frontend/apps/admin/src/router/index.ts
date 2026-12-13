import { createRouter, createWebHistory } from "vue-router";
import { useAuthStore } from "../stores/auth";
import { pinia } from "../stores";

export const router = createRouter({
  history: createWebHistory(),
  routes: [
    {
      path: "/login",
      component: () => import("../views/login/AdminLoginView.vue"),
      meta: { guestOnly: true },
    },
    {
      path: "/change-password",
      component: () => import("../views/login/AdminPasswordChangeView.vue"),
      meta: { requiresAuth: true },
    },
    {
      path: "/",
      component: () => import("../views/home/AdminHomeView.vue"),
      meta: { requiresAuth: true },
    },
    {
      path: "/orders",
      component: () => import("../views/orders/AdminOrderListView.vue"),
      meta: { requiresAuth: true },
    },
    {
      path: "/orders/:id",
      component: () => import("../views/orders/AdminOrderDetailView.vue"),
      meta: { requiresAuth: true },
    },
    {
      path: "/content",
      component: () => import("../views/content/AdminContentView.vue"),
      meta: { requiresAuth: true },
    },
    {
      path: "/products",
      component: () => import("../views/products/AdminProductListView.vue"),
      meta: { requiresAuth: true },
    },
    {
      path: "/products/:id",
      component: () => import("../views/products/AdminProductEditView.vue"),
      meta: { requiresAuth: true },
    },
    {
      path: "/purchase-intents",
      component: () => import("../views/intents/AdminPurchaseIntentView.vue"),
      meta: { requiresAuth: true },
    },
    {
      path: "/service-tickets",
      component: () => import("../views/aftersales/AdminServiceTicketView.vue"),
      meta: { requiresAuth: true },
    },
    {
      path: "/users",
      component: () => import("../views/users/AdminUserListView.vue"),
      meta: { requiresAuth: true },
    },
    {
      path: "/ai",
      component: () => import("../views/ai/AdminAiView.vue"),
      meta: { requiresAuth: true },
    },
    {
      path: "/media",
      component: () => import("../views/media/AdminMediaView.vue"),
      meta: { requiresAuth: true },
    },
    { path: "/:pathMatch(.*)*", redirect: "/" },
  ],
});

router.beforeEach((to) => {
  const auth = useAuthStore(pinia);
  if (to.meta.requiresAuth && !auth.isAuthenticated) return "/login";
  if (auth.isAuthenticated && auth.user?.mustChangePassword && to.path !== "/change-password") {
    return "/change-password";
  }
  if (to.meta.guestOnly && auth.isAuthenticated) return "/";
  if (to.path === "/change-password" && !auth.user?.mustChangePassword) return "/";
  return true;
});
