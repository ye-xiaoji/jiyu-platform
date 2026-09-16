<script setup lang="ts">
import { computed } from 'vue'
import { RouterLink, RouterView, useRoute } from 'vue-router'
import IconSlot from './components/IconSlot.vue'

const route = useRoute()
const isAdmin = computed(() => route.path.startsWith('/admin'))
</script>

<template>
  <div class="app-shell" :class="{ 'app-shell--admin': isAdmin }">
    <header class="global-header">
      <RouterLink class="brand-lockup" to="/" aria-label="返回机域原型首页">
        <span class="brand-mark">R</span>
        <span>
          <strong>机域</strong>
          <small>ROBOTICS &amp; AI COMMUNITY</small>
        </span>
      </RouterLink>
      <nav class="global-nav" aria-label="原型页面导航">
        <RouterLink to="/">主线首页</RouterLink>
        <RouterLink to="/home-brand">品牌对照</RouterLink>
        <RouterLink to="/products/1">商品详情</RouterLink>
        <RouterLink to="/admin/products">管理端列表</RouterLink>
      </nav>
      <div class="header-meta"><span class="prototype-badge">V2 PROTOTYPE</span><IconSlot name="user" :size="18" /></div>
    </header>
    <main class="page-frame"><RouterView /></main>
  </div>
</template>

<style>
@import './styles/tokens.css';

* { box-sizing: border-box; }
html { background: var(--color-bg); }
body { margin: 0; color: var(--color-ink); background: var(--color-bg); font-family: var(--font-sans); }
button, a { font: inherit; }
a { color: inherit; text-decoration: none; }
.app-shell { min-height: 100vh; }
.global-header { position: sticky; top: 0; z-index: 10; display: flex; align-items: center; gap: 36px; min-height: 76px; padding: 0 clamp(20px, 5vw, 72px); background: color-mix(in srgb, var(--color-bg) 92%, transparent); border-bottom: 1px solid var(--color-border); backdrop-filter: blur(18px); }
.brand-lockup { display: inline-flex; align-items: center; gap: 12px; min-width: 280px; }
.brand-mark { display: grid; place-items: center; width: 42px; height: 42px; border: 1.5px solid var(--color-brand); border-radius: 10px; color: var(--color-brand-dark); font: 700 27px/1 Georgia, serif; transform: rotate(-5deg); }
.brand-lockup strong { display: block; color: var(--color-brand-dark); font-size: 18px; letter-spacing: .06em; }
.brand-lockup small { display: block; margin-top: 3px; color: var(--color-muted); font-size: 9px; letter-spacing: .12em; }
.global-nav { display: flex; align-items: center; gap: 26px; color: var(--color-muted); font-size: 14px; }
.global-nav a { padding: 27px 0 25px; border-bottom: 2px solid transparent; transition: color .15s ease, border-color .15s ease; }
.global-nav a:hover, .global-nav a.router-link-active { color: var(--color-brand-dark); border-color: var(--color-brand); }
.header-meta { display: flex; align-items: center; gap: 14px; margin-left: auto; color: var(--color-muted); }
.prototype-badge { padding: 5px 8px; border: 1px solid var(--color-border-strong); border-radius: 999px; color: var(--color-brand); font-size: 10px; font-weight: 700; letter-spacing: .1em; }
.page-frame { max-width: 1440px; margin: 0 auto; }
.app-shell--admin .global-header { background: var(--color-admin-navy); border-color: transparent; }
.app-shell--admin .brand-lockup strong, .app-shell--admin .brand-lockup small, .app-shell--admin .header-meta { color: #fff; }
.app-shell--admin .brand-mark { border-color: var(--color-ai); color: #fff; }
.app-shell--admin .global-nav { color: #c9cfd4; }
.app-shell--admin .global-nav a:hover, .app-shell--admin .global-nav a.router-link-active { color: #fff; border-color: var(--color-ai); }
@media (max-width: 820px) { .global-header { gap: 16px; padding: 0 18px; } .brand-lockup { min-width: auto; } .brand-lockup small, .prototype-badge { display: none; } .global-nav { gap: 12px; overflow-x: auto; white-space: nowrap; } .global-nav a { padding: 27px 0 25px; } }
@media (prefers-reduced-motion: reduce) { *, *::before, *::after { scroll-behavior: auto !important; transition-duration: .01ms !important; } }
</style>
