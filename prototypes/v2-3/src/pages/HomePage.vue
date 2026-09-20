<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import IconSlot from '../components/IconSlot.vue'
import MediaSlot from '../components/MediaSlot.vue'
import { posts, products } from '../data/content'

const route = useRoute()
const heroSlot = computed(() => route.query.hero === 'video' ? 'home-hero-video' : 'home-hero')
const intro = '欢迎来到这个世界，我的骸体朋友'
const typedIntro = ref('')
const titleEl = ref<HTMLElement | null>(null)
const eraseComplete = ref(false)
const reduced = ref(false)
const finePointer = ref(false)
let typeTimer: number | null = null
let touchTimer: number | null = null
let pointerFrame: number | null = null
let point: { x: number; y: number } | null = null

const pillars = [
  { slot: 'home-pillar-shop', number: '01', title: '骸体商城', line: '要进来逛逛吗，伙计', detail: '本体、控制器、组件等', to: '/mall', action: '进入商城' },
  { slot: 'home-pillar-community', number: '02', title: '技术社区', line: '99 次失败也不过如此', detail: '现场照片、踩坑过程、复盘总结等', to: '/community', action: '进入动态' },
  { slot: 'home-pillar-ai', number: '03', title: 'AI 助手', line: '说不定我知道呢', detail: '选型拿不准、参数看不懂、测试通不过', to: '/ai', action: '打开助手' },
]
const forumHighlights = [
  { title: '机械设计与结构，先从哪一张图开始？', meta: '结构讨论 · 18 个回应' },
  { title: '控制回路调试时，哪些日志值得留下？', meta: '运动控制 · 12 个回应' },
  { title: '把一次失败复盘成下一次的起点', meta: '项目实战 · 24 个回应' },
]

function finishErase() { eraseComplete.value = true }

function moveErase(event: PointerEvent) {
  if (reduced.value || !finePointer.value || eraseComplete.value || !titleEl.value) return
  point = { x: event.clientX, y: event.clientY }
  if (pointerFrame !== null) return
  pointerFrame = window.requestAnimationFrame(() => {
    pointerFrame = null
    if (!point || !titleEl.value) return
    const rect = titleEl.value.getBoundingClientRect()
    titleEl.value.style.setProperty('--erase-x', `${point.x - rect.left}px`)
    titleEl.value.style.setProperty('--erase-y', `${point.y - rect.top}px`)
  })
}

function startTyping() {
  if (reduced.value) { typedIntro.value = intro; return }
  let index = 0
  typeTimer = window.setInterval(() => {
    typedIntro.value = intro.slice(0, index + 1)
    index += 1
    if (index >= intro.length && typeTimer !== null) {
      window.clearInterval(typeTimer)
      typeTimer = null
    }
  }, Number.parseFloat(getComputedStyle(document.documentElement).getPropertyValue('--typing-interval')) || 22)
}

onMounted(() => {
  reduced.value = window.matchMedia('(prefers-reduced-motion: reduce)').matches
  finePointer.value = window.matchMedia('(pointer: fine)').matches
  startTyping()
  if (reduced.value) finishErase()
  else if (!finePointer.value) touchTimer = window.setTimeout(finishErase, 1500)
})

onUnmounted(() => {
  if (typeTimer !== null) window.clearInterval(typeTimer)
  if (touchTimer !== null) window.clearTimeout(touchTimer)
  if (pointerFrame !== null) window.cancelAnimationFrame(pointerFrame)
})
</script>

<template>
  <div class="home-page" :class="{ 'home-page--erased': eraseComplete, 'home-page--reduce': reduced }">
    <section class="home-hero" aria-labelledby="home-hero-title">
      <div class="home-hero__media"><MediaSlot :slot="heroSlot" ratio="16:9" label="首页主视觉" /></div>
      <div class="home-hero__scrim" aria-hidden="true"></div>
      <div class="home-hero__copy">
        <p class="home-hero__kicker">ROBOTICS / AI / FUTURE</p>
        <h1 id="home-hero-title" ref="titleEl" class="home-hero__title" @pointermove="moveErase">
          <span class="sr-only">机械飞升，AI 永恒</span>
          <span class="home-hero__title-layer home-hero__title-layer--love" aria-hidden="true">机械飞升，<em>爱</em> 永恒</span>
          <span class="home-hero__title-layer home-hero__title-layer--ai" aria-hidden="true">机械飞升，<em>AI</em> 永恒</span>
        </h1>
        <p class="home-hero__intro" aria-label="欢迎来到这个世界，我的骸体朋友"><span class="home-hero__intro-measure" aria-hidden="true">{{ intro }}</span><span class="home-hero__intro-typed">{{ typedIntro }}</span></p>
      </div>
    </section>

    <section class="home-pillars home-section" aria-labelledby="pillar-title">
      <div class="home-heading"><p class="home-eyebrow">A PLACE TO BEGIN</p><h2 id="pillar-title">先从你正在做的事开始</h2><p>逛一逛、写下来，或者直接问一句。机域把三条路都留在这里。</p></div>
      <div class="home-pillars__grid"><article v-for="item in pillars" :key="item.title" class="home-pillar"><MediaSlot :slot="item.slot" ratio="1:1" :label="item.title" /><div class="home-pillar__body"><span>{{ item.number }}</span><p class="home-eyebrow">{{ item.title }}</p><h3>{{ item.line }}</h3><p>{{ item.detail }}</p><RouterLink :to="item.to" class="home-link">{{ item.action }} <IconSlot name="arrow" :size="15" /></RouterLink></div></article></div>
    </section>

    <section class="home-mall home-section" aria-labelledby="mall-title">
      <div class="home-heading home-heading--row"><div><p class="home-eyebrow">骸体商城</p><h2 id="mall-title">把下一次实验需要的东西，先摆到眼前</h2><p>本体、控制器、组件等，按你要解决的问题来逛。</p></div><RouterLink to="/mall" class="home-link">进入商城 <IconSlot name="arrow" :size="16" /></RouterLink></div>
      <div class="home-mall__feature"><MediaSlot slot="home-mall-feature" ratio="16:9" label="骸体商城主视觉" /><p>看参数，也看它能不能在你的工作台上真正跑起来。</p></div>
      <div class="home-product-grid"><RouterLink v-for="(product, index) in products.slice(0, 3)" :key="product.id" :to="`/products/${product.id}`" class="home-product"><MediaSlot :slot="`home-product-${index + 1}`" ratio="4:3" :label="product.category" /><div><span>{{ product.category }}</span><h3>{{ product.name }}</h3><p>{{ product.subtitle }}</p><strong>{{ product.price }}</strong></div></RouterLink></div>
    </section>

    <section class="home-community home-section" aria-labelledby="community-title">
      <div class="home-heading home-heading--row"><div><p class="home-eyebrow">技术社区</p><h2 id="community-title">把一次次试错，留给后来的人</h2><p>现场照片、踩坑过程、复盘总结等，都是下一次少走弯路的线索。</p></div><RouterLink to="/community" class="home-link">进入技术社区 <IconSlot name="arrow" :size="16" /></RouterLink></div>
      <div class="home-community__part"><MediaSlot slot="home-community-dynamic" ratio="16:9" label="技术社区动态主视觉" /><div><p class="home-eyebrow">动态</p><h3>现场发生过什么，值得被看见</h3><article v-for="post in posts.slice(0, 3)" :key="post.title" class="home-list-item"><span>{{ post.tag }}</span><h4>{{ post.title }}</h4><p>{{ post.meta }}</p></article><RouterLink to="/community" class="home-link">逛动态 <IconSlot name="arrow" :size="15" /></RouterLink></div></div>
      <div class="home-community__part home-community__part--reverse"><div><p class="home-eyebrow">论坛</p><h3>把问题说清楚，答案才会留下来</h3><article v-for="item in forumHighlights" :key="item.title" class="home-list-item"><span>技术论坛</span><h4>{{ item.title }}</h4><p>{{ item.meta }}</p></article><RouterLink to="/forum" class="home-link">进入论坛 <IconSlot name="arrow" :size="15" /></RouterLink></div><MediaSlot slot="home-community-forum" ratio="16:9" label="技术论坛主视觉" /></div>
    </section>

    <section class="home-closing home-section" aria-labelledby="closing-title"><div class="home-closing__media"><MediaSlot slot="home-closing" ratio="16:9" label="机域品牌收束主视觉" /></div><div class="home-closing__copy"><p class="home-eyebrow">机域 / JIYU</p><h2 id="closing-title">机械飞升，AI 永恒</h2><p>把重复交给机器，把热爱留给人。</p></div></section>
  </div>
</template>

<style scoped>
.home-page { overflow: hidden; padding-bottom: var(--space-16); background: var(--color-bg); }.home-hero { position: relative; display: grid; align-items: start; min-height: max(650px, 86vh); overflow: hidden; margin-inline: calc(50% - 50vw); padding-inline: calc(50vw - 50%); background: var(--color-brand-dark); }.home-hero__media { position: absolute; inset: 0; }.home-hero__media :deep(.media-slot), .home-closing__media :deep(.media-slot) { width: 100%; height: 100%; min-height: 0; border: 0; border-radius: 0; }.home-hero__media :deep(.media-slot__placeholder) { background: var(--gradient-ai); }.home-hero__media :deep(.media-slot__label) { display: none; }.home-hero__scrim { position: absolute; inset: 0; background: linear-gradient(90deg, color-mix(in srgb, var(--color-brand-dark) 90%, transparent), color-mix(in srgb, var(--color-brand-dark) 56%, transparent) 58%, color-mix(in srgb, var(--color-brand-dark) 10%, transparent)); }.home-hero__copy { position: relative; z-index: 1; width: 100%; max-width: 1100px; margin-top: clamp(150px, 24vh, 300px); padding: 0 clamp(20px, 7vw, 96px) 110px; color: var(--color-surface); }.home-hero__kicker, .home-eyebrow { margin: 0; color: var(--color-warm); font-size: 11px; font-weight: 800; letter-spacing: .16em; }.home-hero__kicker { margin-bottom: 18px; }.home-hero__title { position: relative; width: fit-content; max-width: 100%; margin: 0; font-size: clamp(42px, 6.6vw, 82px); line-height: 1.04; letter-spacing: -.035em; }.home-hero__title-layer { display: block; white-space: nowrap; }.home-hero__title-layer em { color: var(--color-warm); font-style: normal; }.home-hero__title-layer--ai { position: absolute; inset: 0; mask-image: radial-gradient(circle at var(--erase-x, 0px) var(--erase-y, 0px), transparent 0, transparent var(--erase-radius, 0px), var(--color-mask-opaque) calc(var(--erase-radius, 0px) + 1px)); mask-repeat: no-repeat; -webkit-mask-image: radial-gradient(circle at var(--erase-x, 0px) var(--erase-y, 0px), transparent 0, transparent var(--erase-radius, 0px), var(--color-mask-opaque) calc(var(--erase-radius, 0px) + 1px)); -webkit-mask-repeat: no-repeat; }.home-page--erased .home-hero__title-layer--ai { --erase-radius: 100vmax; }.home-page--reduce .home-hero__title-layer--ai { display: none; }.home-hero__intro { position: relative; max-width: 700px; margin: 24px 0 0; color: color-mix(in srgb, var(--color-surface) 82%, var(--color-brand-dark)); font-size: clamp(15px, 1.5vw, 19px); line-height: 1.75; }.home-hero__intro-measure { display: block; visibility: hidden; }.home-hero__intro-typed { position: absolute; inset: 0; }.home-section { min-height: 100vh; padding: 112px clamp(20px, 7vw, 96px); }.home-heading { max-width: 760px; margin-bottom: 42px; }.home-heading h2 { max-width: 720px; margin: 12px 0 14px; color: var(--color-brand-dark); font-size: clamp(30px, 4.2vw, 58px); line-height: 1.08; letter-spacing: -.03em; text-wrap: balance; }.home-heading > p:not(.home-eyebrow) { margin: 0; color: var(--color-muted); font-size: 15px; line-height: 1.8; }.home-heading--row { display: flex; align-items: end; justify-content: space-between; gap: 36px; max-width: none; }.home-link { display: inline-flex; align-items: center; gap: 7px; color: var(--color-brand); font-size: 13px; font-weight: 700; white-space: nowrap; }.home-link:hover { color: var(--color-warm-deep); }.home-pillars { min-height: 104vh; background: var(--color-surface-alt); }.home-pillars__grid, .home-product-grid { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 18px; }.home-pillar, .home-product { overflow: hidden; background: var(--color-surface); border: 1px solid var(--color-border); border-radius: var(--radius-block); box-shadow: var(--shadow-sm); }.home-pillar :deep(.media-slot), .home-product :deep(.media-slot) { border: 0; border-radius: 0; }.home-pillar__body { min-height: 282px; display: flex; flex-direction: column; align-items: start; padding: 26px; }.home-pillar__body > span { color: var(--color-warm-deep); font-size: 12px; font-weight: 800; }.home-pillar__body .home-eyebrow { margin-top: 20px; color: var(--color-brand); }.home-pillar h3 { margin: 10px 0 8px; color: var(--color-brand-dark); font-size: 23px; line-height: 1.25; }.home-pillar__body > p:not(.home-eyebrow) { margin: 0; color: var(--color-muted); font-size: 13px; line-height: 1.7; }.home-pillar .home-link { margin-top: auto; padding-top: 22px; }.home-mall { min-height: 122vh; }.home-mall__feature { display: grid; grid-template-columns: minmax(0, 1.65fr) minmax(220px, .7fr); gap: 28px; align-items: end; }.home-mall__feature :deep(.media-slot), .home-community__part :deep(.media-slot) { min-height: 320px; border: 0; border-radius: var(--radius-block); }.home-mall__feature > p { max-width: 240px; margin: 0 0 20px; color: var(--color-muted); font-size: 14px; line-height: 1.8; }.home-product-grid { margin-top: 28px; }.home-product { transition: transform var(--motion-duration-fast) var(--motion-ease-out), box-shadow var(--motion-duration-fast) var(--motion-ease-out); }.home-product:hover { transform: translateY(calc(var(--lift-distance) * -1)); box-shadow: var(--shadow-hover); }.home-product > div:last-child { padding: 18px; }.home-product span, .home-list-item span { color: var(--color-brand); font-size: 11px; font-weight: 800; }.home-product h3 { margin: 8px 0 5px; color: var(--color-brand-dark); font-size: 17px; }.home-product p { min-height: 42px; margin: 0 0 14px; color: var(--color-muted); font-size: 13px; line-height: 1.6; }.home-product strong { color: var(--color-brand-dark); }.home-community { min-height: 150vh; background: var(--color-surface-alt); }.home-community__part { display: grid; grid-template-columns: minmax(0, 1.15fr) minmax(0, .85fr); gap: clamp(32px, 7vw, 110px); align-items: center; min-height: 62vh; padding: 54px 0; border-top: 1px solid var(--color-border); }.home-community__part--reverse { grid-template-columns: minmax(0, .85fr) minmax(0, 1.15fr); }.home-community__part h3 { margin: 12px 0 24px; color: var(--color-brand-dark); font-size: clamp(26px, 3vw, 42px); line-height: 1.15; letter-spacing: -.025em; }.home-list-item { padding: 15px 0; border-bottom: 1px solid var(--color-border); }.home-list-item h4 { margin: 6px 0 4px; color: var(--color-brand-dark); font-size: 15px; }.home-list-item p { margin: 0; color: var(--color-muted); font-size: 12px; }.home-community__part .home-link { margin-top: 24px; }.home-closing { position: relative; display: grid; align-items: center; min-height: 94vh; overflow: hidden; padding-top: 0; padding-bottom: 0; background: var(--color-brand-dark); }.home-closing__media { position: absolute; inset: 0; }.home-closing__media::after { content: ''; position: absolute; inset: 0; background: color-mix(in srgb, var(--color-brand-dark) 56%, transparent); }.home-closing__copy { position: relative; z-index: 1; max-width: 760px; color: var(--color-surface); }.home-closing__copy h2 { margin: 14px 0 12px; font-size: clamp(36px, 5.4vw, 72px); line-height: 1.05; letter-spacing: -.03em; }.home-closing__copy p:last-child { margin: 0; color: color-mix(in srgb, var(--color-surface) 76%, var(--color-brand)); font-size: 18px; }@media (max-width: 900px) { .home-section { min-height: auto; padding-top: 82px; padding-bottom: 82px; }.home-heading--row { align-items: start; flex-direction: column; }.home-pillars__grid, .home-product-grid, .home-mall__feature, .home-community__part, .home-community__part--reverse { grid-template-columns: 1fr; }.home-community__part--reverse :deep(.media-slot) { order: -1; }.home-community__part { min-height: auto; }.home-hero__title-layer { white-space: normal; }.home-mall__feature :deep(.media-slot), .home-community__part :deep(.media-slot) { min-height: 250px; } }@media (prefers-reduced-motion: reduce) { .home-product, .home-product:hover { transform: none; box-shadow: var(--shadow-sm); transition: none; }.home-hero__title-layer--ai { display: none; }.home-hero__intro-measure { display: none; }.home-hero__intro-typed { position: static; } }
</style>
