<script setup lang="ts">
import { computed } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import IconSlot from '../components/IconSlot.vue'
import MediaSlot from '../components/MediaSlot.vue'
import { posts, products } from '../data/content'

const route = useRoute()
// 三套候选文案保留用于对比；默认候选 1 按文案纲要 §二 的主标题候选与副文案口径。
const copyKey = computed(() => (['2', '3'].includes(String(route.query.copy)) ? String(route.query.copy) : '1'))
const copies: Record<string, { title: string; intro: string; ctaA: string; ctaB: string; ctaBTo: string }> = {
  '1': { title: '让机器人开发的每一步，都有据可依', intro: '选型、调试、复盘串成一条线：从一颗减速器到整机联调，踩过的坑都能变成下一次的起点。', ctaA: '去商城选型', ctaB: '逛技术社区', ctaBTo: '/community' },
  '2': { title: '机器人开发者的共同工作台', intro: '硬件选型、代码调试、项目复盘放在同一个地方，和一群在做真东西的人一起推进。', ctaA: '去商城看看', ctaB: '试用 AI 助手', ctaBTo: '/ai' },
  '3': { title: '硬件、代码与经验，在一个地方打通', intro: '从零部件采购到运动控制调试，再到方案沉淀与随时可问的 AI 答疑。', ctaA: '浏览商城', ctaB: '逛技术社区', ctaBTo: '/community' },
}
const copy = computed(() => copies[copyKey.value] ?? copies['1'])
// 所有者已定：首屏先用 home-hero 大图作海报帧，视频位保留但不作默认，要看视频版用 ?hero=video。
const heroSlot = computed(() => (route.query.hero === 'video' ? 'home-hero-video' : 'home-hero'))
// 三大概括：每张卡只有一句主张 + 一句说明，不堆三段说明（文案纲要 §二）。
const pillars = [
  { index: '01', name: '商城', line: '选对工具，少走弯路', detail: '本体、控制器、传感器与耗材按场景收窄，比较起来不费劲。', to: '/mall', action: '进商城' },
  { index: '02', name: '技术社区', line: '别人的调试记录，就是你的起点', detail: '现场照片、踩坑过程和复盘结论，都是能直接拿来用的作业。', to: '/community', action: '逛社区' },
  { index: '03', name: 'AI 助手', line: '问一句，先有方向', detail: '选型拿不准、参数看不懂，先把问题丢过来，再决定下一步。', to: '/ai', action: '试用 AI' },
]
</script>

<template>
  <div class="home-page">
    <section class="home-hero">
      <div class="home-hero__media"><MediaSlot :slot="heroSlot" ratio="16:9" label="首页主视觉" /></div>
      <div class="home-hero__scrim" aria-hidden="true"></div>
      <div class="home-hero__copy">
        <p class="home-hero__kicker">ROBOTICS / AI / PRACTICE</p>
        <h1>{{ copy.title }}</h1>
        <p class="home-hero__intro">{{ copy.intro }}</p>
        <div class="home-hero__actions"><RouterLink class="hero-button hero-button--primary" to="/mall">{{ copy.ctaA }} <IconSlot name="arrow" :size="17" /></RouterLink><RouterLink class="hero-button hero-button--quiet" :to="copy.ctaBTo">{{ copy.ctaB }}</RouterLink></div>
      </div>
    </section>
    <section class="section-pad home-pillars"><article v-for="pillar in pillars" :key="pillar.name" class="pillar"><span class="pillar__index">{{ pillar.index }} · {{ pillar.name }}</span><h2>{{ pillar.line }}</h2><p>{{ pillar.detail }}</p><RouterLink :to="pillar.to">{{ pillar.action }} <IconSlot name="arrow" :size="15" /></RouterLink></article></section>
    <section class="section-pad section-block"><div class="section-heading"><div><p class="eyebrow">CURATED TOOLS</p><h2>为下一次实验准备好工具</h2><p>从可协作的机械臂，到能快速验证想法的模组。</p></div><RouterLink class="text-link" to="/mall">查看全部 <IconSlot name="arrow" :size="16" /></RouterLink></div><div class="product-grid"><RouterLink v-for="(product, index) in products" :key="product.id" class="product-card" :to="`/products/${product.id}`"><MediaSlot :slot="`home-product-${index + 1}`" ratio="4:3" :label="product.category" /><div class="product-card__body"><span class="tag">{{ product.category }}</span><h3>{{ product.name }}</h3><p>{{ product.subtitle }}</p><strong>{{ product.price }}</strong></div></RouterLink></div></section>
    <section class="section-pad community-strip"><div><p class="eyebrow">FROM THE COMMUNITY</p><h2>今天，社区正在讨论什么？</h2><p class="strip-note">写下来的问题、过程和结论，都是别人能少踩一次的坑。</p><RouterLink class="text-link" to="/community">进入技术社区 <IconSlot name="arrow" :size="16" /></RouterLink></div><div class="post-list"><article v-for="post in posts" :key="post.title"><span class="tag">{{ post.tag }}</span><h3>{{ post.title }}</h3><p>{{ post.meta }}</p></article></div></section>
    <section class="ai-callout section-pad"><div><span class="ai-label"><IconSlot name="robot" :size="16" /> AI 助手</span><h2>从一个问题开始，让工程思路更快成形。</h2><p>基于站内商品与文章问答，整理资料、解释概念、给出下一步探索方向。</p></div><RouterLink class="button button--dark" to="/ai">打开 AI 助手 <IconSlot name="arrow" :size="17" /></RouterLink></section>
  </div>
</template>

<style scoped>
.home-page { padding-bottom: var(--space-16); }.section-pad { padding-right: clamp(20px, 7vw, 96px); padding-left: clamp(20px, 7vw, 96px); }.direction-note { display: inline-flex; align-items: center; gap: 8px; margin-top: 24px; color: var(--color-brand); font-size: 13px; }.hero-grid { display: grid; grid-template-columns: minmax(0, 1.08fr) minmax(320px, .92fr); gap: clamp(32px, 6vw, 90px); align-items: center; padding-top: 22px; background: var(--gradient-hero); }.hero-media { display: grid; gap: 10px; }.hero-media :deep(.media-slot) { min-height: 160px; }.hero-copy { max-width: 490px; }.kicker, .eyebrow { color: var(--color-brand); font-size: 11px; font-weight: 800; letter-spacing: .15em; }.hero-copy h2 { margin: 16px 0; color: var(--color-brand-dark); font-size: clamp(28px, 4vw, 48px); line-height: 1.15; letter-spacing: -.04em; }.hero-copy p, .product-card p, .ai-callout p, .value-strip p { color: var(--color-muted); line-height: 1.75; }.hero-actions { display: flex; flex-wrap: wrap; gap: 10px; margin-top: 26px; }.button { display: inline-flex; align-items: center; gap: 8px; min-height: 42px; padding: 0 16px; border: 1px solid transparent; border-radius: var(--radius-input); cursor: pointer; }.button--primary { color: #fff; background: var(--color-brand); }.hero-actions .button--primary { background: var(--gradient-cta); }.button--quiet { color: var(--color-brand-dark); background: transparent; border-color: var(--color-border-strong); }.button--dark { color: #fff; background: var(--color-brand-dark); }.value-strip { margin-top: 66px; padding-top: 42px; padding-bottom: 42px; border-top: 1px solid var(--color-border); border-bottom: 1px solid var(--color-border); }.value-strip .section-heading { margin-bottom: 18px; }.value-strip .section-heading p { margin: 8px 0 0; }.value-grid { display: grid; grid-template-columns: repeat(3, 1fr); gap: 1px; background: var(--color-border); }.value-grid article { min-height: 150px; padding: 18px; background: var(--color-surface); }.value-grid span { color: var(--color-brand); font-size: 11px; font-weight: 800; }.value-grid h3 { margin: 22px 0 6px; color: var(--color-brand-dark); font-size: 16px; }.value-grid p { margin: 0; font-size: 12px; }.section-block { margin-top: 70px; }.section-heading { display: flex; justify-content: space-between; align-items: end; margin-bottom: 22px; }.section-heading h2, .community-strip h2, .ai-callout h2 { margin: 6px 0 0; color: var(--color-brand-dark); font-size: clamp(24px, 3vw, 32px); }.text-link { display: inline-flex; align-items: center; gap: 6px; color: var(--color-brand); font-size: 13px; }.product-grid { display: grid; grid-template-columns: repeat(3, 1fr); gap: 16px; }.product-card { display: block; overflow: hidden; background: var(--color-surface); border: 1px solid var(--color-border); border-radius: var(--radius-card); box-shadow: var(--shadow-sm); }.product-card__body { padding: 18px; }.tag, .ai-label { display: inline-flex; align-items: center; gap: 5px; color: var(--color-brand); font-size: 11px; font-weight: 700; letter-spacing: .04em; }.product-card h3 { margin: 9px 0 3px; font-size: 17px; }.product-card p { margin: 0 0 14px; font-size: 13px; }.product-card strong { color: var(--color-brand-dark); }.community-strip { display: grid; grid-template-columns: .72fr 1.28fr; gap: 44px; margin-top: 88px; padding-top: 42px; padding-bottom: 42px; border-top: 1px solid var(--color-border); border-bottom: 1px solid var(--color-border); }.post-list { display: grid; gap: 0; }.post-list article { padding: 17px 0; border-bottom: 1px solid var(--color-border); }.post-list article:first-child { padding-top: 0; }.post-list h3 { margin: 8px 0 5px; font-size: 16px; }.post-list p { margin: 0; color: var(--color-muted); font-size: 12px; }.ai-callout { display: flex; justify-content: space-between; gap: 30px; align-items: end; margin-top: 40px; padding-top: 32px; padding-bottom: 32px; background: var(--color-ai-soft); border: 1px solid color-mix(in srgb, var(--color-ai) 25%, transparent); border-radius: var(--radius-block); }.ai-callout h2 { max-width: 560px; }.ai-callout p { max-width: 600px; margin-bottom: 0; }.ai-label { color: var(--color-ai); }
@media (max-width: 760px) { .hero-grid, .community-strip { grid-template-columns: 1fr; }.product-grid { grid-template-columns: 1fr; }.ai-callout { align-items: start; flex-direction: column; }.section-heading { align-items: start; flex-direction: column; gap: 12px; } }
</style>

<style scoped>
/* 2-2d 批次 2：首屏改成满屏海报帧 hero——媒体铺满内容宽，文案与按钮用 --motion-* 浮现入场。 */
.home-hero { position: relative; display: grid; align-items: end; min-height: max(560px, 76vh); overflow: hidden; background: var(--color-brand-dark); }
/* 2-2d 批次 2b：hero 破格满宽——左右负边距吃掉 .page-frame 的 1440 版心，再用等量 padding
   把内容盒拉回版心，使 hero 文案与下方区块左对齐；两侧各约 7.5px 的溢出由 .app-shell 的 overflow-x: clip 兜住。 */
.home-hero { margin-inline: calc(50% - 50vw); padding-inline: calc(50vw - 50%); }
.home-hero__media { position: absolute; inset: 0; }
.home-hero__media :deep(.media-slot) { width: 100%; height: 100%; min-height: 0; border: 0; border-radius: 0; }
.home-hero__media :deep(.media-slot__placeholder) { background: var(--gradient-ai); }
/* 首屏只留抽象底板与槽位角标，占位说明文字不上首屏（任务书 §1.3）。 */
.home-hero__media :deep(.media-slot__label) { display: none; }
.home-hero__scrim { position: absolute; inset: 0; background: linear-gradient(90deg, color-mix(in srgb, var(--color-brand-dark) 88%, transparent) 0%, color-mix(in srgb, var(--color-brand-dark) 58%, transparent) 52%, color-mix(in srgb, var(--color-brand-dark) 14%, transparent) 100%); }
.home-hero__copy { position: relative; z-index: 1; box-sizing: border-box; width: 100%; max-width: 980px; padding: 118px clamp(20px, 7vw, 96px) 92px; color: var(--color-surface); }
.home-hero__kicker { margin: 0 0 20px; color: color-mix(in srgb, var(--color-surface) 72%, var(--color-brand)); font-size: 12px; font-weight: 800; letter-spacing: .18em; }
.home-hero__copy h1 { margin: 0; font-size: clamp(38px, 6vw, 76px); line-height: 1.04; letter-spacing: -.05em; }
.home-hero__intro { max-width: 560px; margin: 22px 0 0; color: color-mix(in srgb, var(--color-surface) 82%, var(--color-brand-dark)); font-size: clamp(14px, 1.4vw, 17px); line-height: 1.75; }
.home-hero__actions { display: flex; flex-wrap: wrap; gap: 12px; margin-top: 34px; }
.hero-button { display: inline-flex; align-items: center; gap: 9px; min-height: 48px; padding: 0 22px; border: 1px solid transparent; border-radius: var(--radius-input); font-size: 14px; }
.hero-button--primary { color: var(--color-brand-dark); background: var(--color-surface); }
.hero-button--quiet { color: var(--color-surface); border-color: color-mix(in srgb, var(--color-surface) 40%, transparent); }
.hero-button--quiet:hover { background: color-mix(in srgb, var(--color-surface) 14%, transparent); }
.home-hero__copy > * { animation: home-hero-rise var(--motion-duration-reveal) var(--motion-ease-out) both; }
.home-hero__copy > :nth-child(2) { animation-delay: var(--reveal-stagger); }
.home-hero__copy > :nth-child(3) { animation-delay: calc(var(--reveal-stagger) * 2); }
.home-hero__copy > :nth-child(4) { animation-delay: calc(var(--reveal-stagger) * 3); }
@keyframes home-hero-rise { from { opacity: 0; transform: translateY(var(--reveal-distance)); } to { opacity: 1; transform: none; } }
.home-pillars { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 18px; padding-top: 64px; }
.pillar { display: flex; flex-direction: column; gap: 10px; padding: 26px; border: 1px solid var(--color-border); border-radius: var(--radius-card); background: var(--color-surface); box-shadow: var(--shadow-sm); }
.pillar__index { color: var(--color-brand); font-size: 11px; font-weight: 800; letter-spacing: .14em; }
.pillar h2 { margin: 0; color: var(--color-brand-dark); font-size: 21px; line-height: 1.35; }
.pillar p { margin: 0; color: var(--color-muted); font-size: 13px; line-height: 1.7; }
.pillar a { margin-top: auto; padding-top: 14px; color: var(--color-brand); font-size: 13px; }
.strip-note { margin: 12px 0 18px; color: var(--color-muted); font-size: 13px; line-height: 1.75; }
@media (max-width: 900px) { .home-pillars { grid-template-columns: 1fr; } }
@media (prefers-reduced-motion: reduce) { .home-hero__copy > * { animation: none; } }
</style>
