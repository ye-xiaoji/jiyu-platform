<template>
  <RouterView v-slot="{ Component }">
    <Transition name="fade">
      <div class="route-transition">
        <component :is="Component" />
      </div>
    </Transition>
  </RouterView>
</template>

<style>
.fade-enter-active,
.fade-leave-active {
  transition: opacity 150ms ease;
}

.route-transition {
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
