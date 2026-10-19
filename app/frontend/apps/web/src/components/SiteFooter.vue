<script setup lang="ts">
import { RouterLink } from "vue-router";
import { useAiStore } from "../stores/ai";
import { useAuthStore } from "../stores/auth";

const auth = useAuthStore();
const ai = useAiStore();

function openAi() {
  if (auth.isAuthenticated) ai.openPanel();
}
</script>

<template>
  <footer class="site-footer">
    <div class="site-footer__inner">
      <div class="site-footer__brand">
        <span class="brand-mark" aria-hidden="true">R</span>
        <div><strong>机域</strong><small>机器人开发者的共同工作台</small></div>
      </div>
      <nav class="site-footer__col" aria-label="页脚站点导航">
        <h2>逛机域</h2>
        <RouterLink to="/mall">商城</RouterLink>
        <RouterLink to="/community">技术社区</RouterLink>
        <RouterLink to="/forum">技术论坛</RouterLink>
        <button type="button" :disabled="!auth.isAuthenticated" @click="openAi">AI 助手</button>
      </nav>
      <div class="site-footer__col">
        <h2>关于</h2>
        <button type="button" disabled>关于我们（待接入）</button>
        <button type="button" disabled>联系方式（待接入）</button>
      </div>
      <div class="site-footer__col">
        <h2>法务</h2>
        <button type="button" disabled>用户协议（待接入）</button>
        <button type="button" disabled>隐私政策（待接入）</button>
      </div>
      <div class="site-footer__col site-footer__col--filing">
        <h2>备案信息</h2>
        <p>京ICP备00000000号-1</p>
        <p>京公网安备 00000000000000号</p>
        <small>占位备案号，非真实主体信息</small>
      </div>
    </div>
    <div class="site-footer__base">
      <span>© 2026 机域 JIYU</span>
      <span>ROBOTICS &amp; AI COMMUNITY</span>
    </div>
  </footer>
</template>

<style scoped>
.site-footer {
  margin-top: auto;
  color: var(--jiyu-color-on-dark-muted);
  background: var(--jiyu-color-primary-deep);
}
.site-footer__inner {
  display: grid;
  grid-template-columns: minmax(200px, 1.4fr) repeat(3, minmax(0, 0.8fr)) minmax(230px, 1.3fr);
  gap: var(--jiyu-space-xl);
  max-width: calc(var(--jiyu-layout-page-max) + 3rem);
  margin: 0 auto;
  padding: var(--jiyu-space-xl) var(--jiyu-space-lg) var(--jiyu-space-lg);
}
.site-footer__brand {
  display: flex;
  align-items: start;
  gap: var(--jiyu-space-sm);
  min-width: 0;
}
.site-footer__brand strong {
  display: block;
  color: var(--jiyu-color-on-dark);
  font-size: var(--jiyu-font-title);
  letter-spacing: 0.06em;
}
.site-footer__brand small {
  display: block;
  margin-top: var(--jiyu-space-xs);
  color: var(--jiyu-color-on-dark-muted);
  font-size: var(--jiyu-font-label);
}
.site-footer__brand .brand-mark {
  display: grid;
  width: 42px;
  height: 42px;
  flex: 0 0 auto;
  place-items: center;
  border: 1px solid var(--jiyu-color-on-dark-accent);
  border-radius: var(--jiyu-radius-control);
  color: var(--jiyu-color-on-dark);
  font-family: Georgia, serif;
  font-size: var(--jiyu-font-headline);
  font-weight: var(--jiyu-font-weight-title);
}
.site-footer__col {
  display: grid;
  align-content: start;
  gap: var(--jiyu-space-xs);
  min-width: 0;
}
.site-footer__col h2 {
  margin: 0 0 var(--jiyu-space-xs);
  color: var(--jiyu-color-on-dark);
  font-size: var(--jiyu-font-label);
  font-weight: var(--jiyu-font-weight-headline);
  letter-spacing: var(--jiyu-letter-label);
}
.site-footer__col a,
.site-footer__col button,
.site-footer__col p {
  margin: 0;
  color: var(--jiyu-color-on-dark-muted);
  font-size: var(--jiyu-font-label);
  line-height: var(--jiyu-line-body);
  text-align: left;
  overflow-wrap: anywhere;
}
.site-footer__col a {
  display: inline-flex;
  align-items: center;
  min-height: 2.75rem;
  text-decoration: none;
}
.site-footer__col a:hover {
  color: var(--jiyu-color-on-dark);
}
.site-footer__col button {
  width: max-content;
  min-height: 2.75rem;
  padding: 0;
  border: 0;
  background: transparent;
  cursor: pointer;
}
.site-footer__col button:disabled {
  color: color-mix(in srgb, var(--jiyu-color-on-dark-muted) 62%, var(--jiyu-color-primary-deep));
  cursor: not-allowed;
}
.site-footer__col button:focus-visible,
.site-footer__col a:focus-visible {
  border-radius: var(--jiyu-radius-control);
  box-shadow: var(--jiyu-focus-ring);
  outline: 2px solid var(--jiyu-color-on-dark-accent);
  outline-offset: 2px;
}
.site-footer__col--filing small {
  color: color-mix(in srgb, var(--jiyu-color-on-dark-muted) 62%, var(--jiyu-color-primary-deep));
  font-size: 0.75rem;
}
.site-footer__base {
  display: flex;
  flex-wrap: wrap;
  gap: var(--jiyu-space-xs) var(--jiyu-space-lg);
  justify-content: space-between;
  max-width: calc(var(--jiyu-layout-page-max) + 3rem);
  margin: 0 auto;
  padding: var(--jiyu-space-md) var(--jiyu-space-lg) var(--jiyu-space-lg);
  border-top: 1px solid color-mix(in srgb, var(--jiyu-color-on-dark) 16%, transparent);
  color: color-mix(in srgb, var(--jiyu-color-on-dark-muted) 70%, var(--jiyu-color-primary-deep));
  font-size: var(--jiyu-font-label);
}
@media (max-width: 980px) {
  .site-footer__inner {
    grid-template-columns: repeat(3, minmax(0, 1fr));
    gap: var(--jiyu-space-lg);
  }
}
@media (max-width: 620px) {
  .site-footer__inner {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .site-footer__brand {
    grid-column: 1 / -1;
  }
  .site-footer__col--filing {
    grid-column: 1 / -1;
  }
}
</style>
