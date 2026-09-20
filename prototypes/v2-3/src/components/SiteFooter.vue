<script setup lang="ts">
import { RouterLink } from 'vue-router'

// 管理端只保留版权行（任务书 §二），用户端给出完整四栏。
withDefaults(defineProps<{ slim?: boolean }>(), { slim: false })
</script>

<template>
  <footer class="site-footer" :class="{ 'site-footer--slim': slim }">
    <div v-if="!slim" class="site-footer__inner">
      <div class="site-footer__brand">
        <span class="brand-mark">R</span>
        <div><strong>机域</strong><small>机器人开发者的共同工作台</small></div>
      </div>
      <nav class="site-footer__col" aria-label="页脚站点导航">
        <h2>逛机域</h2>
        <RouterLink to="/mall">商城</RouterLink>
        <RouterLink to="/community">技术社区</RouterLink>
        <RouterLink to="/forum">技术论坛</RouterLink>
        <RouterLink to="/ai">AI 助手</RouterLink>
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
        <small>演示用备案号（全 0），非真实主体备案</small>
      </div>
    </div>
    <div class="site-footer__base">
      <span>© 2026 机域 JIYU</span>
      <span>作者：叶小鸡</span>
    </div>
  </footer>
</template>

<style scoped>
.site-footer { margin-top: auto; color: color-mix(in srgb, var(--color-surface) 80%, var(--color-brand-dark)); background: var(--color-brand-dark); }
.site-footer__inner { display: grid; grid-template-columns: minmax(200px, 1.5fr) repeat(4, minmax(0, 1fr)); gap: 32px; max-width: 1440px; margin: 0 auto; padding: 52px clamp(20px, 4vw, 56px) 38px; }
.site-footer__brand { display: flex; align-items: center; gap: 12px; }
.site-footer__brand strong { display: block; color: var(--color-surface); font-size: 18px; letter-spacing: .06em; }
.site-footer__brand small { display: block; margin-top: 4px; color: color-mix(in srgb, var(--color-surface) 60%, var(--color-brand-dark)); font-size: 11px; }
.site-footer__brand .brand-mark { color: var(--color-surface); border-color: color-mix(in srgb, var(--color-surface) 42%, transparent); }
.site-footer__col { display: grid; align-content: start; gap: 9px; }
.site-footer__col h2 { margin: 0 0 4px; color: var(--color-surface); font-size: 12px; font-weight: 800; letter-spacing: .12em; }
.site-footer__col a, .site-footer__col button, .site-footer__col p { margin: 0; color: color-mix(in srgb, var(--color-surface) 76%, var(--color-brand-dark)); font-size: 12px; text-align: left; }
.site-footer__col a:hover { color: var(--color-surface); }
.site-footer__col button { padding: 0; border: 0; background: transparent; color: color-mix(in srgb, var(--color-surface) 45%, var(--color-brand-dark)); cursor: not-allowed; }
.site-footer__col--filing small { color: color-mix(in srgb, var(--color-surface) 45%, var(--color-brand-dark)); font-size: 10px; }
.site-footer__base { display: flex; flex-wrap: wrap; gap: 6px 24px; justify-content: space-between; max-width: 1440px; margin: 0 auto; padding: 16px clamp(20px, 4vw, 56px) 22px; border-top: 1px solid color-mix(in srgb, var(--color-surface) 16%, transparent); color: color-mix(in srgb, var(--color-surface) 58%, var(--color-brand-dark)); font-size: 11px; }
.site-footer--slim { margin-top: 0; }
.site-footer--slim .site-footer__base { border-top: 0; }
@media (max-width: 980px) { .site-footer__inner { grid-template-columns: 1fr 1fr 1fr; gap: 26px; } }
@media (max-width: 620px) { .site-footer__inner { grid-template-columns: 1fr 1fr; } }
</style>
