import { createRouter, createWebHistory } from "vue-router";
import { useAuthStore } from "../stores/auth";
import { pinia } from "../stores";
import AdminLoginView from "../views/login/AdminLoginView.vue";
import AdminHomeView from "../views/home/AdminHomeView.vue";

export const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: "/login", component: AdminLoginView, meta: { guestOnly: true } },
    { path: "/", component: AdminHomeView, meta: { requiresAuth: true } },
    { path: "/:pathMatch(.*)*", redirect: "/" },
  ],
});

router.beforeEach((to) => {
  const auth = useAuthStore(pinia);
  if (to.meta.requiresAuth && !auth.isAuthenticated) return "/login";
  if (to.meta.guestOnly && auth.isAuthenticated) return "/";
  return true;
});
