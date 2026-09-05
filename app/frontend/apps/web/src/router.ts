import { createRouter, createWebHistory } from "vue-router";
import { useAuthStore } from "./auth";
import AuthView from "./views/AuthView.vue";
import HomeView from "./views/HomeView.vue";

export const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: "/login", component: AuthView, meta: { guestOnly: true } },
    { path: "/", component: HomeView, meta: { requiresAuth: true } },
    { path: "/:pathMatch(.*)*", redirect: "/" },
  ],
});

router.beforeEach((to) => {
  const auth = useAuthStore();
  if (to.meta.requiresAuth && !auth.isAuthenticated) return "/login";
  if (to.meta.guestOnly && auth.isAuthenticated) return "/";
  return true;
});
