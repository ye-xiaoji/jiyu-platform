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
    if (error instanceof ApiError && (error.status === 401 || error.status === 403))
      await router.push("/login");
  }
});
async function signOut() {
  await auth.signOut();
  await router.push("/login");
}
</script>

<template>
  <main class="admin-shell">
    <aside class="sidebar">
      <div class="brand">
        <span class="brand-mark">R</span
        ><span><strong>机域后台</strong><small>ROBOTICS CONSOLE</small></span>
      </div>
      <p class="sidebar-label">工作台</p>
      <button class="nav-item active">概览</button>
      <p class="sidebar-label">业务管理</p>
      <button class="nav-item">商品管理</button><button class="nav-item">订单管理</button
      ><button class="nav-item">购买意愿</button>
      <p class="sidebar-label">内容与系统</p>
      <button class="nav-item">内容管理</button><button class="nav-item">用户管理</button>
    </aside>
    <section class="admin-main">
      <header>
        <span><small>管理后台 / </small>工作台</span><button @click="signOut">退出后台</button>
      </header>
      <div class="dashboard">
        <div class="heading">
          <div>
            <p class="label">OVERVIEW</p>
            <h1>今天的机域工作台</h1>
            <p>欢迎回来，{{ auth.user?.nickname || auth.user?.username }}。这里是你的运营总览。</p>
          </div>
          <span class="date-chip">系统服务在线</span>
        </div>
        <div class="metrics">
          <article><span>用户总数</span><strong>—</strong><small>数据接入后展示</small></article>
          <article><span>待处理订单</span><strong>—</strong><small>当前暂无数据</small></article>
          <article><span>内容动态</span><strong>—</strong><small>持续建设中</small></article>
        </div>
        <section class="empty-panel">
          <p class="label">NEXT STEP</p>
          <h2>运营模块即将展开</h2>
          <p>管理员身份已由后端校验，商品、订单与内容管理将在后续迭代接入。</p>
        </section>
      </div>
    </section>
  </main>
</template>

<style scoped>
.admin-shell {
  min-height: 100vh;
  display: grid;
  grid-template-columns: 240px 1fr;
  background: var(--jiyu-color-bg);
  color: var(--jiyu-color-ink);
}
.sidebar {
  padding: var(--jiyu-space-lg);
  background: var(--jiyu-color-primary-deep);
  color: var(--jiyu-color-on-dark);
}
.brand {
  display: flex;
  align-items: center;
  gap: var(--jiyu-space-sm);
  margin-bottom: var(--jiyu-space-xl);
}
.brand-mark {
  display: grid;
  width: 38px;
  height: 38px;
  place-items: center;
  border: 1px solid var(--jiyu-color-cyan);
  border-radius: var(--jiyu-radius-sm);
  color: var(--jiyu-color-cyan);
  font-family: Georgia, serif;
  font-size: var(--jiyu-font-headline);
}
.brand strong,
.brand small {
  display: block;
}
.brand strong {
  font-size: var(--jiyu-font-title);
}
.brand small {
  color: var(--jiyu-color-on-dark-muted);
  font-size: var(--jiyu-font-label);
  letter-spacing: var(--jiyu-letter-label);
}
.sidebar-label {
  margin: var(--jiyu-space-lg) 0 var(--jiyu-space-xs);
  color: var(--jiyu-color-on-dark-muted);
  font-size: var(--jiyu-font-label);
  letter-spacing: var(--jiyu-letter-label);
}
.nav-item {
  display: block;
  width: 100%;
  padding: var(--jiyu-space-sm) var(--jiyu-space-md);
  border: 0;
  border-radius: var(--jiyu-radius-sm);
  color: var(--jiyu-color-on-dark-muted);
  background: transparent;
  cursor: pointer;
  text-align: left;
}
.nav-item.active {
  color: var(--jiyu-color-primary-deep);
  background: var(--jiyu-color-mint);
  font-weight: var(--jiyu-font-weight-title);
}
.admin-main {
  min-width: 0;
}
.admin-main header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  min-height: 76px;
  padding: var(--jiyu-space-md) var(--jiyu-space-xl);
  border-bottom: 1px solid var(--jiyu-color-border);
  background: var(--jiyu-color-surface);
}
.admin-main header small {
  color: var(--jiyu-color-muted);
}
.admin-main header button {
  border: 0;
  color: var(--jiyu-color-primary);
  background: transparent;
  cursor: pointer;
  font: inherit;
}
.dashboard {
  padding: var(--jiyu-space-section) var(--jiyu-space-xl);
}
.heading {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: var(--jiyu-space-lg);
}
.heading > div > p:last-child {
  color: var(--jiyu-color-muted);
}
.date-chip {
  padding: var(--jiyu-space-xs) var(--jiyu-space-sm);
  border-radius: var(--jiyu-radius-pill);
  color: var(--jiyu-color-success);
  background: var(--jiyu-color-success-soft);
  font-size: var(--jiyu-font-label);
}
.label {
  margin: 0;
  color: var(--jiyu-color-primary);
  font-size: var(--jiyu-font-label);
  letter-spacing: var(--jiyu-letter-label);
}
h1 {
  margin: var(--jiyu-space-md) 0 var(--jiyu-space-sm);
  color: var(--jiyu-color-primary-deep);
  font-size: var(--jiyu-font-headline);
  letter-spacing: var(--jiyu-letter-headline);
  line-height: var(--jiyu-line-headline);
}
.metrics {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: var(--jiyu-space-md);
  margin-top: var(--jiyu-space-xl);
}
.metrics article {
  display: grid;
  gap: var(--jiyu-space-xs);
  padding: var(--jiyu-space-lg);
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-md);
  background: var(--jiyu-color-surface);
}
.metrics span,
.metrics small {
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
}
.metrics strong {
  color: var(--jiyu-color-primary-deep);
  font-size: var(--jiyu-font-headline);
}
.empty-panel {
  margin-top: var(--jiyu-space-lg);
  padding: var(--jiyu-space-xl);
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-md);
  background: var(--jiyu-color-surface);
}
.empty-panel h2 {
  margin: var(--jiyu-space-sm) 0;
  color: var(--jiyu-color-primary-deep);
  font-size: var(--jiyu-font-title);
}
.empty-panel p:last-child {
  color: var(--jiyu-color-muted);
}
@media (max-width: 760px) {
  .admin-shell {
    grid-template-columns: 1fr;
  }
  .sidebar {
    display: none;
  }
  .admin-main header,
  .dashboard {
    padding-inline: var(--jiyu-space-lg);
  }
  .metrics {
    grid-template-columns: 1fr;
  }
}
</style>
