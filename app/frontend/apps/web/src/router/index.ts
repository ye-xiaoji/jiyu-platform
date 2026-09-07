import { createRouter, createWebHistory } from "vue-router";
import { useAuthStore } from "../stores/auth";
import { pinia } from "../stores";
import AuthView from "../views/auth/AuthView.vue";
import HomeView from "../views/home/HomeView.vue";
import MallListView from "../views/mall/MallListView.vue";
import ProductDetailView from "../views/product/ProductDetailView.vue";
import CartView from "../views/cart/CartView.vue";
import CheckoutView from "../views/checkout/CheckoutView.vue";
import OrderListView from "../views/order/OrderListView.vue";
import OrderDetailView from "../views/order/OrderDetailView.vue";

export const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: "/login", component: AuthView, meta: { guestOnly: true } },
    { path: "/", component: HomeView, meta: { requiresAuth: true } },
    { path: "/mall", component: MallListView },
    { path: "/products/:id(\\d+)", component: ProductDetailView },
    { path: "/cart", component: CartView, meta: { requiresAuth: true } },
    { path: "/checkout", component: CheckoutView, meta: { requiresAuth: true } },
    { path: "/orders", component: OrderListView, meta: { requiresAuth: true } },
    { path: "/orders/:id(\\d+)", component: OrderDetailView, meta: { requiresAuth: true } },
    { path: "/:pathMatch(.*)*", redirect: "/" },
  ],
});

router.beforeEach((to) => {
  const auth = useAuthStore(pinia);
  if (to.meta.requiresAuth && !auth.isAuthenticated) return "/login";
  if (to.meta.guestOnly && auth.isAuthenticated) return "/";
  return true;
});
