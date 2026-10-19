<script setup lang="ts">
import { computed } from "vue";
import { useRoute } from "vue-router";
import AiAssistant from "./components/AiAssistant.vue";
import SiteFooter from "./components/SiteFooter.vue";
import { useAuthStore } from "./stores/auth";

const auth = useAuthStore();
const route = useRoute();
const isAiPage = computed(() => route.path === "/ai");
</script>

<template>
  <div class="app-shell">
    <div class="app-shell__content">
      <RouterView v-slot="{ Component }">
        <Transition name="fade">
          <div class="route-transition">
            <component :is="Component" />
          </div>
        </Transition>
      </RouterView>
    </div>
    <SiteFooter v-if="!isAiPage" />
  </div>
  <AiAssistant v-if="auth.isAuthenticated && !isAiPage" />
</template>

<style>
:where(.home-page, .mall-page, .community-page, .forum-page, .auth-shell-page) {
  --jiyu-color-primary: #245f86;
  --jiyu-color-muted: #485f75;
}

.app-shell {
  display: flex;
  min-height: 100vh;
  flex-direction: column;
}

.app-shell__content {
  display: flex;
  flex: 1 0 auto;
  flex-direction: column;
}

.fade-enter-active,
.fade-leave-active {
  transition: opacity var(--jiyu-motion-duration-fast) var(--jiyu-motion-ease-out);
}

.route-transition {
  flex: 1 0 auto;
  min-height: 100vh;
}

.fade-leave-active {
  position: absolute;
  inset: 0;
  width: 100%;
}

.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}

@media (prefers-reduced-motion: reduce) {
  .fade-enter-active,
  .fade-leave-active {
    transition-duration: 0ms;
  }
}
</style>
