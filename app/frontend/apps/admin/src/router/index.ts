import { createRouter, createWebHistory } from "vue-router";
import { useAuthStore } from "../stores/auth";
import { pinia } from "../stores";
import AdminLoginView from "../views/login/AdminLoginView.vue";
import AdminHomeView from "../views/home/AdminHomeView.vue";
import AdminOrderListView from "../views/orders/AdminOrderListView.vue";
import AdminOrderDetailView from "../views/orders/AdminOrderDetailView.vue";
import AdminContentView from "../views/content/AdminContentView.vue";
import AdminProductListView from "../views/products/AdminProductListView.vue";
import AdminProductEditView from "../views/products/AdminProductEditView.vue";
import AdminPurchaseIntentView from "../views/intents/AdminPurchaseIntentView.vue";
import AdminUserListView from "../views/users/AdminUserListView.vue";

export const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: "/login", component: AdminLoginView, meta: { guestOnly: true } },
    { path: "/", component: AdminHomeView, meta: { requiresAuth: true } },
    { path: "/orders", component: AdminOrderListView, meta: { requiresAuth: true } },
    { path: "/orders/:id", component: AdminOrderDetailView, meta: { requiresAuth: true } },
    { path: "/content", component: AdminContentView, meta: { requiresAuth: true } },
    { path: "/products", component: AdminProductListView, meta: { requiresAuth: true } },
    { path: "/products/:id", component: AdminProductEditView, meta: { requiresAuth: true } },
    { path: "/purchase-intents", component: AdminPurchaseIntentView, meta: { requiresAuth: true } },
    { path: "/users", component: AdminUserListView, meta: { requiresAuth: true } },
    { path: "/:pathMatch(.*)*", redirect: "/" },
  ],
});

router.beforeEach((to) => {
  const auth = useAuthStore(pinia);
  if (to.meta.requiresAuth && !auth.isAuthenticated) return "/login";
  if (to.meta.guestOnly && auth.isAuthenticated) return "/";
  return true;
});
