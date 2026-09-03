<script setup lang="ts">
import { APP_NAME } from "@jiyu/shared";
</script>

<template>
  <main class="app-shell">
    <p class="eyebrow">ROBOTICS WORKSHOP</p>
    <h1>{{ APP_NAME }}用户端</h1>
    <p>正式前端工程骨架已就绪，下一阶段接入登录与商品模块。</p>
  </main>
</template>

<style scoped>
.app-shell { max-width: 960px; margin: 0 auto; padding: 96px 24px; color: #20303d; font-family: system-ui, sans-serif; }
.eyebrow { color: #2a6f97; font-size: 12px; letter-spacing: .12em; }
h1 { margin: 12px 0; font-size: 36px; }
p:last-child { color: #697b86; }
</style>
