<script setup lang="ts">
import IconSlot from '../components/IconSlot.vue'
import MediaSlot from '../components/MediaSlot.vue'
import PageHeader from '../components/PageHeader.vue'
import { RouterLink } from 'vue-router'
import { posts, products } from '../data/content'
</script>

<template>
  <div class="home-page">
    <PageHeader eyebrow="DIRECTION A · CORE LINE" title="把正在发生的事，分享给同路人。" intro="主线版：用清晰的信息层级连接机器人开发者、商品与技术讨论；让内容先说话，品牌感藏在细节里。">
      <div class="direction-note"><IconSlot name="home" :size="17" /> 方向样张：克制、清晰、可持续扩展的社区首页</div>
    </PageHeader>
    <section class="hero-grid section-pad">
      <MediaSlot slot="home-hero" ratio="16:9" label="首页主视觉" />
      <div class="hero-copy">
        <span class="kicker">ROBOTICS / AI / PRACTICE</span>
        <h2>把复杂的工程经验，变成可复用的下一步。</h2>
        <p>从一次调试、一件设备，到一篇认真写下的复盘。机域让灵感有落点，也让可靠的工具更容易被找到。</p>
        <div class="hero-actions"><RouterLink class="button button--primary" to="/community">探索技术社区 <IconSlot name="arrow" :size="17" /></RouterLink><RouterLink class="button button--quiet" to="/mall">浏览推荐商品</RouterLink></div>
      </div>
    </section>
    <section class="section-pad section-block"><div class="section-heading"><div><p class="eyebrow">CURATED TOOLS</p><h2>为下一次实验准备好工具</h2></div><RouterLink class="text-link" to="/mall">查看全部 <IconSlot name="arrow" :size="16" /></RouterLink></div><div class="product-grid"><article v-for="(product, index) in products" :key="product.id" class="product-card"><MediaSlot :slot="`home-product-${index + 1}`" ratio="4:3" :label="product.category" /><div class="product-card__body"><span class="tag">{{ product.category }}</span><h3>{{ product.name }}</h3><p>{{ product.subtitle }}</p><strong>{{ product.price }}</strong></div></article></div></section>
    <section class="section-pad community-strip"><div><p class="eyebrow">FROM THE COMMUNITY</p><h2>今天，社区正在讨论什么？</h2></div><div class="post-list"><article v-for="post in posts" :key="post.title"><span class="tag">{{ post.tag }}</span><h3>{{ post.title }}</h3><p>{{ post.meta }}</p></article></div></section>
    <section class="ai-callout section-pad"><div><span class="ai-label"><IconSlot name="robot" :size="16" /> AI 助手</span><h2>从一个问题开始，让工程思路更快成形。</h2><p>整理资料、解释概念、给出下一步探索方向。答案会注明它来自哪里。</p></div><RouterLink class="button button--dark" to="/me">打开 AI 助手 <IconSlot name="arrow" :size="17" /></RouterLink></section>
  </div>
</template>

<style scoped>
.home-page { padding-bottom: var(--space-16); }.section-pad { padding-right: clamp(20px, 7vw, 96px); padding-left: clamp(20px, 7vw, 96px); }.direction-note { display: inline-flex; align-items: center; gap: 8px; margin-top: 24px; color: var(--color-brand); font-size: 13px; }.hero-grid { display: grid; grid-template-columns: minmax(0, 1.08fr) minmax(320px, .92fr); gap: clamp(32px, 6vw, 90px); align-items: center; padding-top: 22px; }.hero-copy { max-width: 490px; }.kicker, .eyebrow { color: var(--color-brand); font-size: 11px; font-weight: 800; letter-spacing: .15em; }.hero-copy h2 { margin: 16px 0; color: var(--color-brand-dark); font-size: clamp(28px, 4vw, 48px); line-height: 1.15; letter-spacing: -.04em; }.hero-copy p, .product-card p, .ai-callout p { color: var(--color-muted); line-height: 1.75; }.hero-actions { display: flex; flex-wrap: wrap; gap: 10px; margin-top: 26px; }.button { display: inline-flex; align-items: center; gap: 8px; min-height: 42px; padding: 0 16px; border: 1px solid transparent; border-radius: var(--radius-input); cursor: pointer; }.button--primary { color: #fff; background: var(--color-brand); }.button--quiet { color: var(--color-brand-dark); background: transparent; border-color: var(--color-border-strong); }.button--dark { color: #fff; background: var(--color-brand-dark); }.section-block { margin-top: 82px; }.section-heading { display: flex; justify-content: space-between; align-items: end; margin-bottom: 22px; }.section-heading h2, .community-strip h2, .ai-callout h2 { margin: 6px 0 0; color: var(--color-brand-dark); font-size: clamp(24px, 3vw, 32px); }.text-link { display: inline-flex; align-items: center; gap: 6px; color: var(--color-brand); font-size: 13px; }.product-grid { display: grid; grid-template-columns: repeat(3, 1fr); gap: 16px; }.product-card { overflow: hidden; background: var(--color-surface); border: 1px solid var(--color-border); border-radius: var(--radius-card); box-shadow: var(--shadow-sm); }.product-card__body { padding: 18px; }.tag, .ai-label { display: inline-flex; align-items: center; gap: 5px; color: var(--color-brand); font-size: 11px; font-weight: 700; letter-spacing: .04em; }.product-card h3 { margin: 9px 0 3px; font-size: 17px; }.product-card p { margin: 0 0 14px; font-size: 13px; }.product-card strong { color: var(--color-brand-dark); }.community-strip { display: grid; grid-template-columns: .72fr 1.28fr; gap: 44px; margin-top: 88px; padding-top: 42px; padding-bottom: 42px; border-top: 1px solid var(--color-border); border-bottom: 1px solid var(--color-border); }.post-list { display: grid; gap: 0; }.post-list article { padding: 17px 0; border-bottom: 1px solid var(--color-border); }.post-list article:first-child { padding-top: 0; }.post-list h3 { margin: 8px 0 5px; font-size: 16px; }.post-list p { margin: 0; color: var(--color-muted); font-size: 12px; }.ai-callout { display: flex; justify-content: space-between; gap: 30px; align-items: end; margin-top: 40px; padding-top: 32px; padding-bottom: 32px; background: var(--color-ai-soft); border: 1px solid color-mix(in srgb, var(--color-ai) 25%, transparent); border-radius: var(--radius-block); }.ai-callout h2 { max-width: 560px; }.ai-callout p { max-width: 600px; margin-bottom: 0; }.ai-label { color: var(--color-ai); }
@media (max-width: 760px) { .hero-grid, .community-strip { grid-template-columns: 1fr; }.product-grid { grid-template-columns: 1fr; }.ai-callout { align-items: start; flex-direction: column; }.section-heading { align-items: start; flex-direction: column; gap: 12px; } }
</style>
