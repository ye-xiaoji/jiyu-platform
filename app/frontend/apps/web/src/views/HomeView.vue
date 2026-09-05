<script setup lang="ts">
import { onMounted } from "vue";
import { useRouter } from "vue-router";
import { ApiError } from "@jiyu/api-client";
import { useAuthStore } from "../auth";

const router = useRouter();
const auth = useAuthStore();
onMounted(async () => {
  try {
    await auth.loadMe();
  } catch (error) {
    if (error instanceof ApiError && (error.status === 401 || error.status === 403)) {
      await router.push("/login");
    }
  }
});

async function signOut() {
  await auth.signOut();
  await router.push("/login");
}
</script>

<template>
  <main class="home-shell">
    <header class="site-header">
      <div class="brand">
        <span class="brand-mark">R</span
        ><span><strong>机域</strong><small>ROBOTICS &amp; AI COMMUNITY</small></span>
      </div>
      <nav><span>首页</span><span>商城</span><span>技术社区</span><span>AI 助手</span></nav>
      <button class="logout-button" @click="signOut">退出登录</button>
    </header>
    <section class="workspace-card">
      <div class="workspace-copy">
        <p class="label">WELCOME TO ROBOSPHERE</p>
        <h1>你好，{{ auth.user?.nickname || auth.user?.username }}。</h1>
        <p>登录后可以发布动态、收藏内容并使用 AI 助手。这里将继续承载你的机器人实践与社区记录。</p>
        <div class="workspace-actions">
          <button class="primary-button">进入实践记录 <span>→</span></button
          ><button class="secondary-button">浏览技术社区</button>
        </div>
      </div>
      <aside class="status-card">
        <span class="status-dot"></span><strong>系统服务在线</strong>
        <p>你的机器人工作台已准备就绪。</p>
      </aside>
    </section>
  </main>
</template>

<style scoped>
.home-shell {
  min-height: 100vh;
  background: var(--jiyu-color-bg);
  color: var(--jiyu-color-ink);
}
header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  max-width: 1200px;
  min-height: 76px;
  margin: 0 auto;
  padding: var(--jiyu-space-md) var(--jiyu-space-lg);
  border-bottom: 1px solid var(--jiyu-color-border);
  background: var(--jiyu-color-bg);
}
.brand {
  display: flex;
  align-items: center;
  gap: var(--jiyu-space-sm);
  color: var(--jiyu-color-primary-deep);
}
.brand-mark {
  display: grid;
  width: 42px;
  height: 42px;
  place-items: center;
  border: 1px solid var(--jiyu-color-primary);
  border-radius: var(--jiyu-radius-sm);
  font-family: Georgia, serif;
  font-size: var(--jiyu-font-headline);
  transform: rotate(-7deg);
}
.brand strong,
.brand small {
  display: block;
}
.brand strong {
  font-size: var(--jiyu-font-title);
}
.brand small {
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
  letter-spacing: var(--jiyu-letter-label);
}
nav {
  display: flex;
  gap: var(--jiyu-space-lg);
  margin-left: var(--jiyu-space-xl);
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-title);
}
button {
  border: 0;
  background: transparent;
  color: var(--jiyu-color-primary);
  cursor: pointer;
  font: inherit;
}
.logout-button {
  margin-left: auto;
}
.workspace-card {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 280px;
  gap: var(--jiyu-space-xl);
  width: min(calc(100% - 2 * var(--jiyu-space-lg)), 960px);
  margin: var(--jiyu-space-section) auto;
  padding: var(--jiyu-space-xl);
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-lg);
  background: var(--jiyu-color-surface);
}
.label {
  color: var(--jiyu-color-primary);
  font-size: var(--jiyu-font-label);
  letter-spacing: var(--jiyu-letter-label);
  text-transform: uppercase;
}
h1 {
  margin: var(--jiyu-space-md) 0 var(--jiyu-space-sm);
  color: var(--jiyu-color-primary-deep);
  font-size: var(--jiyu-font-headline);
  letter-spacing: var(--jiyu-letter-headline);
  line-height: var(--jiyu-line-headline);
}
.workspace-copy > p:not(.label),
.status-card p {
  max-width: 52ch;
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-body);
  line-height: var(--jiyu-line-body);
}
.workspace-actions {
  display: flex;
  gap: var(--jiyu-space-sm);
  margin-top: var(--jiyu-space-xl);
}
.primary-button,
.secondary-button {
  padding: var(--jiyu-space-sm) var(--jiyu-space-md);
  border-radius: var(--jiyu-radius-sm);
  cursor: pointer;
}
.primary-button {
  color: var(--jiyu-color-surface);
  background: var(--jiyu-color-primary);
  font-weight: var(--jiyu-font-weight-title);
}
.secondary-button {
  border: 1px solid var(--jiyu-color-border);
  color: var(--jiyu-color-primary);
  background: var(--jiyu-color-surface);
}
.status-card {
  align-self: center;
  padding: var(--jiyu-space-lg);
  border-radius: var(--jiyu-radius-md);
  background: var(--jiyu-color-surface-soft);
  color: var(--jiyu-color-primary-deep);
}
.status-dot {
  display: inline-block;
  width: 8px;
  height: 8px;
  margin-right: var(--jiyu-space-xs);
  border-radius: 50%;
  background: var(--jiyu-color-success);
}
@media (max-width: 760px) {
  nav {
    display: none;
  }
  .workspace-card {
    grid-template-columns: 1fr;
    margin-top: var(--jiyu-space-xl);
    padding: var(--jiyu-space-lg);
  }
}
</style>
