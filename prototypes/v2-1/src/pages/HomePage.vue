<script setup lang="ts">
import IconSlot from '../components/IconSlot.vue'
import MediaSlot from '../components/MediaSlot.vue'
import PageHeader from '../components/PageHeader.vue'
import { RouterLink } from 'vue-router'
import { posts, products } from '../data/content'
import { computed } from 'vue'
import { useRoute } from 'vue-router'

const route = useRoute()
const copyKey = computed(() => ['2', '3'].includes(String(route.query.copy)) ? String(route.query.copy) : '1')
const copies: Record<string, { title: string; intro: string; ctaA: string; ctaB: string }> = {
  '1': { title: '让机器人开发的每一步，都有据可依', intro: '选型、调试、复盘，从一颗减速器到整机联调，把踩过的坑变成可复用的经验。', ctaA: '开始选型', ctaB: '逛技术社区' },
  '2': { title: '机器人开发者的共同工作台', intro: '硬件选型、代码调试、项目复盘，和一群在做真东西的人一起推进。', ctaA: '进入社区', ctaB: '看热门硬件' },
  '3': { title: '硬件、代码与经验，在一个地方打通', intro: '从零部件采购到运动控制调试，再到方案沉淀与 AI 答疑。', ctaA: '浏览商城', ctaB: '试用 AI 助手' },
}
const copy = computed(() => copies[copyKey.value] ?? copies['1'])
</script>

<template>
  <div class="home-page">
    <PageHeader eyebrow="DIRECTION A · ENGINEERING PRACTICE" :title="copy.title" :intro="copy.intro">
      <div class="direction-note"><IconSlot name="home" :size="17" /> 候选 {{ copyKey }} · 工程实践向首页文案</div>
    </PageHeader>
    <section class="hero-grid section-pad">
      <div class="hero-media"><MediaSlot slot="home-hero" ratio="16:9" label="首页主视觉" /><MediaSlot slot="home-hero-video" ratio="16:9" label="首页首屏视频" /></div>
      <div class="hero-copy">
        <span class="kicker">ROBOTICS / AI / PRACTICE</span>
        <h2>把复杂的工程经验，变成可复用的下一步。</h2>
        <p>从一次调试、一件设备，到一篇认真写下的复盘。机域让灵感有落点，也让可靠的工具更容易被找到。</p>
        <div class="hero-actions"><RouterLink class="button button--primary" to="/mall">{{ copy.ctaA }} <IconSlot name="arrow" :size="17" /></RouterLink><RouterLink class="button button--quiet" to="/community">{{ copy.ctaB }}</RouterLink></div>
      </div>
    </section>
    <section class="section-pad value-strip"><div class="section-heading"><div><p class="eyebrow">WHY JIYU</p><h2>从选型到复盘，三种方式推进项目</h2><p>把每一个阶段需要的工具、经验和问答放到同一条路径上。</p></div></div><div class="value-grid"><article><span>01 · 商城</span><h3>真参数，真库存，可比价</h3><p>让采购从“找得到”进入“选得准”。</p></article><article><span>02 · 社区</span><h3>工程复盘与问题求助</h3><p>把一次踩坑整理成下一次的参考。</p></article><article><span>03 · AI 助手</span><h3>基于站内商品与文章问答</h3><p>在资料边界内给出可追溯的下一步。</p></article></div></section>
    <section class="section-pad section-block"><div class="section-heading"><div><p class="eyebrow">CURATED TOOLS</p><h2>为下一次实验准备好工具</h2><p>从可协作的机械臂，到能快速验证想法的模组。</p></div><RouterLink class="text-link" to="/mall">查看全部 <IconSlot name="arrow" :size="16" /></RouterLink></div><div class="product-grid"><RouterLink v-for="(product, index) in products" :key="product.id" class="product-card" :to="`/products/${product.id}`"><MediaSlot :slot="`home-product-${index + 1}`" ratio="4:3" :label="product.category" /><div class="product-card__body"><span class="tag">{{ product.category }}</span><h3>{{ product.name }}</h3><p>{{ product.subtitle }}</p><strong>{{ product.price }}</strong></div></RouterLink></div></section>
    <section class="section-pad community-strip"><div><p class="eyebrow">FROM THE COMMUNITY</p><h2>今天，社区正在讨论什么？</h2></div><div class="post-list"><article v-for="post in posts" :key="post.title"><span class="tag">{{ post.tag }}</span><h3>{{ post.title }}</h3><p>{{ post.meta }}</p></article></div></section>
    <section class="ai-callout section-pad"><div><span class="ai-label"><IconSlot name="robot" :size="16" /> AI 助手</span><h2>从一个问题开始，让工程思路更快成形。</h2><p>基于站内商品与文章问答，整理资料、解释概念、给出下一步探索方向。</p></div><RouterLink class="button button--dark" to="/ai">打开 AI 助手 <IconSlot name="arrow" :size="17" /></RouterLink></section>
  </div>
</template>

<style scoped>
.home-page { padding-bottom: var(--space-16); }.section-pad { padding-right: clamp(20px, 7vw, 96px); padding-left: clamp(20px, 7vw, 96px); }.direction-note { display: inline-flex; align-items: center; gap: 8px; margin-top: 24px; color: var(--color-brand); font-size: 13px; }.hero-grid { display: grid; grid-template-columns: minmax(0, 1.08fr) minmax(320px, .92fr); gap: clamp(32px, 6vw, 90px); align-items: center; padding-top: 22px; background: var(--gradient-hero); }.hero-media { display: grid; gap: 10px; }.hero-media :deep(.media-slot) { min-height: 160px; }.hero-copy { max-width: 490px; }.kicker, .eyebrow { color: var(--color-brand); font-size: 11px; font-weight: 800; letter-spacing: .15em; }.hero-copy h2 { margin: 16px 0; color: var(--color-brand-dark); font-size: clamp(28px, 4vw, 48px); line-height: 1.15; letter-spacing: -.04em; }.hero-copy p, .product-card p, .ai-callout p, .value-strip p { color: var(--color-muted); line-height: 1.75; }.hero-actions { display: flex; flex-wrap: wrap; gap: 10px; margin-top: 26px; }.button { display: inline-flex; align-items: center; gap: 8px; min-height: 42px; padding: 0 16px; border: 1px solid transparent; border-radius: var(--radius-input); cursor: pointer; }.button--primary { color: #fff; background: var(--color-brand); }.hero-actions .button--primary { background: var(--gradient-cta); }.button--quiet { color: var(--color-brand-dark); background: transparent; border-color: var(--color-border-strong); }.button--dark { color: #fff; background: var(--color-brand-dark); }.value-strip { margin-top: 66px; padding-top: 42px; padding-bottom: 42px; border-top: 1px solid var(--color-border); border-bottom: 1px solid var(--color-border); }.value-strip .section-heading { margin-bottom: 18px; }.value-strip .section-heading p { margin: 8px 0 0; }.value-grid { display: grid; grid-template-columns: repeat(3, 1fr); gap: 1px; background: var(--color-border); }.value-grid article { min-height: 150px; padding: 18px; background: var(--color-surface); }.value-grid span { color: var(--color-brand); font-size: 11px; font-weight: 800; }.value-grid h3 { margin: 22px 0 6px; color: var(--color-brand-dark); font-size: 16px; }.value-grid p { margin: 0; font-size: 12px; }.section-block { margin-top: 70px; }.section-heading { display: flex; justify-content: space-between; align-items: end; margin-bottom: 22px; }.section-heading h2, .community-strip h2, .ai-callout h2 { margin: 6px 0 0; color: var(--color-brand-dark); font-size: clamp(24px, 3vw, 32px); }.text-link { display: inline-flex; align-items: center; gap: 6px; color: var(--color-brand); font-size: 13px; }.product-grid { display: grid; grid-template-columns: repeat(3, 1fr); gap: 16px; }.product-card { display: block; overflow: hidden; background: var(--color-surface); border: 1px solid var(--color-border); border-radius: var(--radius-card); box-shadow: var(--shadow-sm); }.product-card__body { padding: 18px; }.tag, .ai-label { display: inline-flex; align-items: center; gap: 5px; color: var(--color-brand); font-size: 11px; font-weight: 700; letter-spacing: .04em; }.product-card h3 { margin: 9px 0 3px; font-size: 17px; }.product-card p { margin: 0 0 14px; font-size: 13px; }.product-card strong { color: var(--color-brand-dark); }.community-strip { display: grid; grid-template-columns: .72fr 1.28fr; gap: 44px; margin-top: 88px; padding-top: 42px; padding-bottom: 42px; border-top: 1px solid var(--color-border); border-bottom: 1px solid var(--color-border); }.post-list { display: grid; gap: 0; }.post-list article { padding: 17px 0; border-bottom: 1px solid var(--color-border); }.post-list article:first-child { padding-top: 0; }.post-list h3 { margin: 8px 0 5px; font-size: 16px; }.post-list p { margin: 0; color: var(--color-muted); font-size: 12px; }.ai-callout { display: flex; justify-content: space-between; gap: 30px; align-items: end; margin-top: 40px; padding-top: 32px; padding-bottom: 32px; background: var(--color-ai-soft); border: 1px solid color-mix(in srgb, var(--color-ai) 25%, transparent); border-radius: var(--radius-block); }.ai-callout h2 { max-width: 560px; }.ai-callout p { max-width: 600px; margin-bottom: 0; }.ai-label { color: var(--color-ai); }
@media (max-width: 760px) { .hero-grid, .community-strip { grid-template-columns: 1fr; }.product-grid { grid-template-columns: 1fr; }.ai-callout { align-items: start; flex-direction: column; }.section-heading { align-items: start; flex-direction: column; gap: 12px; } }
</style>
