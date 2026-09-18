<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { RouterLink, RouterView, useRoute } from 'vue-router'
import IconSlot from './components/IconSlot.vue'
import AiFloatingAssistant from './components/AiFloatingAssistant.vue'
import SiteFooter from './components/SiteFooter.vue'
import { useReveal } from './composables/motion'

const route = useRoute()
const isAdmin = computed(() => route.path.startsWith('/admin'))
const isAi = computed(() => route.path === '/ai')
const headerCompact = ref(false)

function syncHeader() {
  const threshold = Number.parseFloat(getComputedStyle(document.documentElement).getPropertyValue('--header-scroll-threshold')) || 24
  headerCompact.value = window.scrollY > threshold
}

onMounted(() => {
  syncHeader()
  window.addEventListener('scroll', syncHeader, { passive: true })
})
onUnmounted(() => window.removeEventListener('scroll', syncHeader))
useReveal(() => route.fullPath)
</script>

<template>
  <div class="app-shell" :class="{ 'app-shell--admin': isAdmin, 'app-shell--ai': isAi }">
    <header v-if="!isAi" class="global-header" :class="{ 'global-header--compact': headerCompact }">
      <RouterLink class="brand-lockup" to="/" aria-label="返回机域首页"><span class="brand-mark">R</span><span><strong>机域</strong><small>ROBOTICS &amp; AI COMMUNITY</small></span></RouterLink>
      <nav class="global-nav" aria-label="主导航">
        <RouterLink to="/">首页</RouterLink><RouterLink to="/mall">商城</RouterLink><RouterLink to="/community">技术社区</RouterLink><RouterLink to="/forum">技术论坛</RouterLink><RouterLink to="/ai">AI 助手</RouterLink>
      </nav>
      <div class="header-meta"><details class="nav-menu avatar-menu"><summary aria-label="打开用户菜单"><IconSlot name="user" :size="18" /><span class="sr-only">用户菜单</span></summary><div class="nav-menu__panel"><RouterLink to="/me">个人中心</RouterLink><RouterLink to="/login">登录 / 注册</RouterLink><RouterLink to="/password-reset">找回密码</RouterLink><RouterLink to="/cart">购物车</RouterLink><RouterLink to="/checkout">结算</RouterLink><RouterLink to="/orders">订单</RouterLink><RouterLink to="/community/publish">发布动态</RouterLink><RouterLink to="/forum/publish">写文章</RouterLink><RouterLink to="/admin/">管理端</RouterLink></div></details></div>
    </header>
    <main class="page-frame" :class="{ 'page-frame--ai': isAi }"><RouterView /></main>
    <SiteFooter v-if="!isAi" :slim="isAdmin" />
    <AiFloatingAssistant v-if="!isAi" />
  </div>
</template>

<style>
@import './styles/tokens.css';
* { box-sizing: border-box; } html { background: var(--color-bg); } body { margin: 0; color: var(--color-ink); background: var(--color-bg); font-family: var(--font-sans); } button, input, textarea, select, a { font: inherit; } a { color: inherit; text-decoration: none; }
.app-shell { min-height: 100vh; }.global-header { position: sticky; top: 0; z-index: 10; display: flex; align-items: center; gap: 24px; min-height: 76px; padding: 0 clamp(18px, 4vw, 56px); background: color-mix(in srgb, var(--color-bg) 92%, transparent); border-bottom: 1px solid var(--color-border); backdrop-filter: blur(18px); }.brand-lockup { display: inline-flex; align-items: center; gap: 11px; min-width: 220px; }.brand-mark { display: grid; place-items: center; width: 42px; height: 42px; border: 1.5px solid var(--color-brand); border-radius: 10px; color: var(--color-brand-dark); font: 700 27px/1 Georgia, serif; transform: rotate(-5deg); }.brand-lockup strong { display: block; color: var(--color-brand-dark); font-size: 18px; letter-spacing: .06em; }.brand-lockup small { display: block; margin-top: 3px; color: var(--color-muted); font-size: 9px; letter-spacing: .12em; }.global-nav { display: flex; align-items: center; gap: 17px; min-width: 0; color: var(--color-muted); font-size: 12px; }.global-nav > a { padding: 28px 0 25px; border-bottom: 2px solid transparent; white-space: nowrap; }.global-nav > a:hover, .global-nav > a.router-link-active { color: var(--color-brand-dark); border-color: var(--color-brand); }.nav-menu { position: relative; white-space: nowrap; }.nav-menu summary { padding: 9px 0; cursor: pointer; list-style: none; }.nav-menu summary::-webkit-details-marker { display: none; }.nav-menu summary::after { content: '⌄'; margin-left: 5px; color: var(--color-brand); }.nav-menu__panel { position: absolute; top: 34px; right: 0; z-index: 20; display: grid; min-width: 150px; padding: 7px; border: 1px solid var(--color-border); border-radius: 8px; background: var(--color-surface); box-shadow: var(--shadow-md); }.nav-menu__panel a { padding: 9px; border-radius: 5px; color: var(--color-muted); }.nav-menu__panel a:hover { color: var(--color-brand-dark); background: var(--color-brand-soft); }.header-meta { display: flex; align-items: center; gap: 14px; margin-left: auto; color: var(--color-muted); }.page-frame { max-width: 1440px; margin: 0 auto; }.page-frame--ai { max-width: none; height: 100%; }.app-shell--admin .global-header { background: var(--color-admin-navy); border-color: transparent; }.app-shell--admin .brand-lockup strong, .app-shell--admin .brand-lockup small, .app-shell--admin .header-meta { color: #fff; }.app-shell--admin .brand-mark { border-color: var(--color-ai); color: #fff; }.app-shell--admin .global-nav { color: #b8c8d9; }.app-shell--admin .global-nav > a:hover, .app-shell--admin .global-nav > a.router-link-active { color: #fff; border-color: var(--color-ai); }
.global-header { height: var(--header-height); min-height: var(--header-height); transition: height var(--motion-duration-ease) var(--motion-ease-out), min-height var(--motion-duration-ease) var(--motion-ease-out), background-color var(--motion-duration-ease) var(--motion-ease-out), backdrop-filter var(--motion-duration-ease) var(--motion-ease-out); }
.global-header--compact { height: var(--header-height-compact); min-height: var(--header-height-compact); background: var(--color-surface); backdrop-filter: none; }
.global-header--compact .global-nav > a { padding-top: 17px; padding-bottom: 15px; }
.global-header--compact .nav-menu__panel { top: 31px; }
.avatar-menu summary { display: inline-flex; align-items: center; gap: 4px; color: inherit; }.avatar-menu summary::after { margin-left: 1px; }.avatar-menu .nav-menu__panel { top: 31px; }.avatar-menu:focus-within summary, .avatar-menu summary:focus-visible { outline: 3px solid color-mix(in srgb, var(--color-brand) 35%, transparent); outline-offset: 4px; border-radius: 4px; }.sr-only { position: absolute; width: 1px; height: 1px; padding: 0; overflow: hidden; clip: rect(0, 0, 0, 0); white-space: nowrap; border: 0; }
@media (max-width: 980px) { .global-header { gap: 13px; }.brand-lockup { min-width: auto; }.brand-lockup small { display: none; }.global-nav { gap: 11px; overflow-x: auto; }.global-nav > a { padding: 28px 0 25px; } }
@media (max-width: 600px) { .global-header { align-items: center; padding: 0 14px; }.global-nav > a:nth-child(3), .global-nav > a:nth-child(4) { display: none; } }
@media (prefers-reduced-motion: reduce) { *, *::before, *::after { scroll-behavior: auto !important; transition-duration: .01ms !important; } }
</style>

<style>
/* 2-2d 批次 2：页脚要贴在内容之后——外壳改纵向弹性布局，短页面也不会把页脚悬在半屏。 */
.app-shell { display: flex; flex-direction: column; }
.page-frame { flex: 1 1 auto; }
/* 2-2d 批次 2b：首页 hero 破格满宽会向两侧各溢出约 7.5px（100vw 含滚动条），
   在外壳上裁掉这段溢出，避免出现横向滚动；clip 不建立滚动容器，头部 sticky 不受影响。 */
.app-shell { overflow-x: clip; }
/* 2-2d 批次 4：外壳改弹性布局后，.page-frame 作为弹性项会被 margin: 0 auto 拿走横向伸缩，
   退化成 fit-content（内容窄的页面整站版心会缩水，AI 页就是这么暴露出来的）。补 width: 100% 恢复版心。 */
.page-frame { width: 100%; }
.app-shell--ai { height: 100vh; min-height: 100vh; overflow: hidden; }
.app-shell--ai .page-frame { flex: 1 1 auto; min-height: 0; }
</style>
