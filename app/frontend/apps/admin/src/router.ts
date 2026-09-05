import { createRouter, createWebHistory } from "vue-router";
import { useAuthStore } from "./auth";
import AdminLoginView from "./views/AdminLoginView.vue";
import AdminHomeView from "./views/AdminHomeView.vue";

export const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: "/login", component: AdminLoginView, meta: { guestOnly: true } },
    { path: "/", component: AdminHomeView, meta: { requiresAuth: true } },
    { path: "/:pathMatch(.*)*", redirect: "/" },
  ],
});

router.beforeEach((to) => {
  const auth = useAuthStore();
  if (to.meta.requiresAuth && !auth.isAuthenticated) return "/login";
  if (to.meta.guestOnly && auth.isAuthenticated) return "/";
  return true;
});
