<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import IconSlot from '../components/IconSlot.vue'
import MediaSlot from '../components/MediaSlot.vue'
import { articles, communityFeed } from '../data/fullContent'

const route = useRoute()
// 所有者已定：首屏先用 home-hero 大图作海报帧，视频位保留但不作默认，要看视频版用 ?hero=video。
const heroSlot = computed(() => (route.query.hero === 'video' ? 'home-hero-video' : 'home-hero'))
const humanHeroSrc = '/media/home/hero/human.png'
const robotHeroSrc = '/media/home/hero/robot.png'
const humanHeroReady = ref(false)
const robotHeroReady = ref(false)
const activeHeroImage = ref<'human' | 'robot'>('human')
let heroCarouselTimer: number | null = null
const heroTitle = '机械飞升 · A I 永恒'
const heroIntro = '欢迎来到机域世界...'
const typedIntro = ref('')
const reducedMotion = ref(false)
let typeTimer: number | null = null
let typeStartTimer: number | null = null

const homeProducts = [
  { id: 'home-humanoid', name: 'Humanoid H1 人形整机', subtitle: '面向前沿探索与具身交互的通用平台', price: '¥ 39,800（演示）', category: '通用人形', media: '/media/home/products/humanoid-h1.png', to: '/mall' },
  { id: 'home-quadruped', name: 'Quadruped Q4 四足机械狗', subtitle: '越障巡检与移动作业验证平台', price: '¥ 18,800（演示）', category: '机械生命', media: '/media/home/products/quadruped-q4.png', to: '/mall' },
  { id: 'home-arm', name: 'RoboArm M2 协作机械臂', subtitle: '面向实验室与小型工作站的协作平台', price: '¥ 8,680', category: '机械臂', media: '/media/home/products/roboarm-m2.png', to: '/products/1' },
  { id: 'home-drone', name: 'AeroScout D1 无人机', subtitle: '轻量巡检与空间感知飞行平台', price: '¥ 6,800（演示）', category: '无人机', media: '/media/home/products/aeroscout-d1.png', to: '/mall' },
  { id: 'home-mecha', name: 'Sentinel M1 载人机甲', subtitle: '面向园区巡检的载人移动终端', price: '¥ 12,800（演示）', category: '灵动机甲', media: '/media/home/products/sentinel-m1.png', to: '/mall' },
  { id: 'home-components', name: 'Grip Mini 末端夹具', subtitle: '适配轻载抓取与快速末端换装', price: '¥ 450', category: '配套组件', media: '/media/home/products/grip-mini.png', to: '/mall' },
]

const communityHomeCards = communityFeed
const communityHomeMedia: Record<string, string[]> = {
  one: ['/media/home/dynamic/robot-grip.png'],
  two: [
    '/media/home/dynamic/quadruped-start.png',
    '/media/home/dynamic/quadruped-turn.png',
  ],
  three: [
    '/media/home/dynamic/drone-bench-1.png',
    '/media/home/dynamic/drone-repair.png',
    '/media/home/dynamic/drone-bench-2.png',
  ],
  four: [
    '/media/home/dynamic/roboarm-parts.png',
    '/media/home/dynamic/roboarm-wiring.png',
    '/media/home/dynamic/roboarm-grip.png',
    '/media/home/dynamic/roboarm-powered.png',
  ],
  five: [
    '/media/home/dynamic/shell-before.png',
    '/media/home/dynamic/shell-after.png',
  ],
  six: ['/media/home/dynamic/quadruped-tuning.png'],
}

const forumHomeTracks = [
  articles.slice(0, 6),
  articles.slice(6, 12),
].map((column) => [...column, ...column])
const forumHomeMedia: Record<string, string> = {
  'forum-article-cover-1': '/media/forum-article-cover-1.webp',
  'forum-article-cover-2': '/media/forum-article-cover-2.webp',
  'forum-article-cover-3': '/media/forum-article-cover-3.webp',
}

const worldCarouselSlides = [
  { slot: 'home-world-carousel-1', title: '一起构建新世界吧', note: '让机器负责重复，让人把时间留给真正重要的事。' },
  { slot: 'home-world-carousel-2', title: '把想法变成可以运行的东西', note: '从一颗螺丝到一套系统，每一步都值得留下记录。' },
  { slot: 'home-world-carousel-3', title: '让热爱有地方发生', note: '在机域，和机器人一起把未来做得更具体。' },
]
const worldCarouselMedia: Record<string, string> = {
  'home-world-carousel-1': '/media/home/world/home-world-carousel-1.webp',
  'home-world-carousel-2': '/media/home/world/home-world-carousel-2.webp',
  'home-world-carousel-3': '/media/home/world/home-world-carousel-3.webp',
}
const activeWorldSlide = ref(0)
let worldCarouselTimer: number | null = null

function showPreviousWorldSlide() {
  activeWorldSlide.value = (activeWorldSlide.value - 1 + worldCarouselSlides.length) % worldCarouselSlides.length
}

function showNextWorldSlide() {
  activeWorldSlide.value = (activeWorldSlide.value + 1) % worldCarouselSlides.length
}

function startTyping() {
  if (reducedMotion.value) {
    typedIntro.value = heroIntro
    return
  }
  let index = 0
  const interval = Number.parseFloat(getComputedStyle(document.documentElement).getPropertyValue('--home-hero-typing-interval')) || 90
  typeTimer = window.setInterval(() => {
    typedIntro.value = heroIntro.slice(0, index + 1)
    index += 1
    if (index >= heroIntro.length && typeTimer !== null) {
      window.clearInterval(typeTimer)
      typeTimer = null
    }
  }, interval)
}

onMounted(() => {
  reducedMotion.value = window.matchMedia('(prefers-reduced-motion: reduce)').matches
  if (heroSlot.value === 'home-hero') {
    const humanImage = new Image()
    humanImage.onload = () => {
      humanHeroReady.value = true
      startHeroCarouselIfReady()
    }
    humanImage.onerror = () => { humanHeroReady.value = false }
    humanImage.src = humanHeroSrc

    const robotImage = new Image()
    robotImage.onload = () => {
      robotHeroReady.value = true
      if (!humanHeroReady.value) activeHeroImage.value = 'robot'
      startHeroCarouselIfReady()
    }
    robotImage.onerror = () => { robotHeroReady.value = false }
    robotImage.src = robotHeroSrc
  }
  if (reducedMotion.value) {
    startTyping()
  } else {
    typeStartTimer = window.setTimeout(startTyping, 1150)
    worldCarouselTimer = window.setInterval(() => {
      activeWorldSlide.value = (activeWorldSlide.value + 1) % worldCarouselSlides.length
    }, 5200)
  }
})

onUnmounted(() => {
  if (typeStartTimer !== null) window.clearTimeout(typeStartTimer)
  if (typeTimer !== null) window.clearInterval(typeTimer)
  if (worldCarouselTimer !== null) window.clearInterval(worldCarouselTimer)
  if (heroCarouselTimer !== null) window.clearInterval(heroCarouselTimer)
})

function startHeroCarouselIfReady() {
  if (!humanHeroReady.value || !robotHeroReady.value || reducedMotion.value || heroCarouselTimer !== null) return
  heroCarouselTimer = window.setInterval(() => {
    activeHeroImage.value = activeHeroImage.value === 'human' ? 'robot' : 'human'
  }, 5200)
}
</script>

<template>
  <div class="home-page">
    <section class="home-hero" aria-labelledby="home-hero-title">
      <div class="home-hero__media">
        <template v-if="heroSlot === 'home-hero' && (humanHeroReady || robotHeroReady)">
          <img v-if="humanHeroReady" class="home-hero__image" :class="{ 'home-hero__image--active': activeHeroImage === 'human' }" :src="humanHeroSrc" alt="首页横幅人物" />
          <img v-if="robotHeroReady" class="home-hero__image" :class="{ 'home-hero__image--active': activeHeroImage === 'robot' }" :src="robotHeroSrc" alt="首页横幅机器人" />
        </template>
        <MediaSlot v-else :slot="heroSlot" ratio="16:9" label="首页主视觉" />
      </div>
      <div class="home-hero__scrim" aria-hidden="true"></div>
      <div class="home-hero__copy">
        <p class="home-hero__kicker">ROBOTICS / AI / FUTURE</p>
        <h1 id="home-hero-title" class="home-hero__title">
          <span class="sr-only">{{ heroTitle }}</span>
          <span class="home-hero__title-visible" aria-hidden="true"><span>机械飞升</span><span class="home-hero__title-divider">·</span><span class="home-hero__title-ai"><span>A</span><span>I</span></span><span>永恒</span></span>
        </h1>
        <p class="home-hero__intro" :aria-label="heroIntro"><span class="home-hero__intro-measure" aria-hidden="true">{{ heroIntro }}</span><span class="home-hero__intro-typed">{{ typedIntro }}</span></p>
      </div>
    </section>
<section class="section-pad section-block"><div class="section-heading section-heading--mall"><RouterLink class="mall-heading-link" to="/mall"><h2>商城</h2><IconSlot name="arrow" :size="28" /></RouterLink></div><div class="product-grid"><RouterLink v-for="(product, index) in homeProducts" :key="product.id" class="product-card hover-lift" :to="product.to"><MediaSlot :slot="`home-product-${index + 1}`" :src="product.media" ratio="4:3" :label="product.category" /><div class="product-card__body"><h3>{{ product.name }}</h3><p><span>{{ product.subtitle }}</span><strong>{{ product.price }}</strong></p></div></RouterLink></div></section>
    <section class="section-pad community-strip">
      <div class="community-intro-copy"><p class="eyebrow">FROM THE COMMUNITY</p><h2>大家最近都在折腾什么？</h2><p class="strip-note">有人晒进度，有人记问题，也有人刚好能帮你少走一步弯路。</p><RouterLink class="text-link" to="/community">去动态广场 <IconSlot name="arrow" :size="16" /></RouterLink></div>
      <div class="community-home-list">
        <article v-for="post in communityHomeCards.filter((post) => post.id !== 'four')" :key="post.id" class="community-home-card community-home-card--compact">
          <div class="community-home-card__copy"><span class="tag">{{ post.shape }} · {{ post.tag }}</span><p class="community-home-card__body">{{ post.body }}</p><span class="meta">{{ post.meta }}</span></div>
          <div class="community-home-card__media community-home-card__media--grid" :class="`community-home-card__media--${post.media.length}`"><MediaSlot v-for="(slot, index) in post.media" :key="`${post.id}-${index}`" :slot="slot" :src="communityHomeMedia[post.id]?.[index]" ratio="1:1" label="动态媒体" /></div>
        </article>
      </div>
      <article class="community-home-card community-home-card--featured">
        <div class="community-home-card__copy"><span class="tag">{{ communityHomeCards[3].shape }} · {{ communityHomeCards[3].tag }}</span><p class="community-home-card__body">{{ communityHomeCards[3].body }}</p><span class="meta">{{ communityHomeCards[3].meta }}</span><RouterLink class="card-link" to="/community">去看看，参与讨论 →</RouterLink></div>
        <div class="community-home-card__media community-home-card__media--grid community-home-card__media--4"><MediaSlot v-for="(slot, index) in communityHomeCards[3].media" :key="`${communityHomeCards[3].id}-${index}`" :slot="slot" :src="communityHomeMedia[communityHomeCards[3].id]?.[index]" ratio="1:1" label="动态媒体" /></div>
      </article>
    </section>
    <section class="forum-home-strip" aria-labelledby="home-forum-title">
      <div class="forum-home-strip__head">
        <div><p class="eyebrow">FROM THE FORUM</p><h2 id="home-forum-title">一起构建新世界吧</h2></div>
        <RouterLink class="text-link" to="/forum">进入技术论坛 <IconSlot name="arrow" :size="16" /></RouterLink>
      </div>
      <div class="forum-home-columns">
        <div v-for="(track, columnIndex) in forumHomeTracks" :key="columnIndex" class="forum-home-column" :class="columnIndex === 0 ? 'forum-home-column--up' : 'forum-home-column--down'">
          <div class="forum-home-track">
            <RouterLink v-for="(article, index) in track" :key="`${columnIndex}-${article.id}-${index}`" class="forum-home-card" :to="`/articles/${article.id}`">
              <MediaSlot :slot="article.cover" :src="forumHomeMedia[article.cover]" ratio="1:1" label="论坛文章封面" />
              <div class="forum-home-card__body"><span class="tag">{{ article.category }}</span><h3>{{ article.title }}</h3><p>{{ article.excerpt }}</p><span class="meta">{{ article.meta }}</span></div>
            </RouterLink>
          </div>
        </div>
      </div>
    </section>
    <section class="world-carousel" aria-labelledby="world-carousel-title">
      <div class="world-carousel__head"><h2 id="world-carousel-title">机·域</h2><p class="eyebrow">BUILD THE FUTURE</p></div>
      <div class="world-carousel__media" aria-live="polite">
        <div v-for="(slide, index) in worldCarouselSlides" :key="slide.slot" class="world-carousel__slide" :class="{ 'world-carousel__slide--active': activeWorldSlide === index }" :aria-hidden="activeWorldSlide !== index">
          <MediaSlot :slot="slide.slot" :src="worldCarouselMedia[slide.slot]" ratio="16:9" :label="slide.title" />
        </div>
        <button class="world-carousel__arrow world-carousel__arrow--prev" type="button" aria-label="上一张轮播图" @click="showPreviousWorldSlide">‹</button>
        <button class="world-carousel__arrow world-carousel__arrow--next" type="button" aria-label="下一张轮播图" @click="showNextWorldSlide">›</button>
        <div class="world-carousel__overlay">
          <div><h3>{{ worldCarouselSlides[activeWorldSlide].title }}</h3><p>{{ worldCarouselSlides[activeWorldSlide].note }}</p></div>
          <div class="world-carousel__dots" aria-label="轮播图切换">
            <button v-for="(slide, index) in worldCarouselSlides" :key="`${slide.slot}-dot`" type="button" :class="{ 'world-carousel__dot--active': activeWorldSlide === index }" :aria-label="`查看第 ${index + 1} 张轮播图`" :aria-current="activeWorldSlide === index ? 'true' : undefined" @click="activeWorldSlide = index"></button>
          </div>
        </div>
      </div>
    </section>
  </div>
</template>

<style scoped>
.home-page { padding-bottom: var(--space-16); }.section-pad { padding-right: clamp(20px, 7vw, 96px); padding-left: clamp(20px, 7vw, 96px); }.direction-note { display: inline-flex; align-items: center; gap: 8px; margin-top: 24px; color: var(--color-brand); font-size: 13px; }.hero-grid { display: grid; grid-template-columns: minmax(0, 1.08fr) minmax(320px, .92fr); gap: clamp(32px, 6vw, 90px); align-items: center; padding-top: 22px; background: var(--gradient-hero); }.hero-media { display: grid; gap: 10px; }.hero-media :deep(.media-slot) { min-height: 160px; }.hero-copy { max-width: 490px; }.kicker, .eyebrow { color: var(--color-brand); font-size: 11px; font-weight: 800; letter-spacing: .15em; }.hero-copy h2 { margin: 16px 0; color: var(--color-brand-dark); font-size: clamp(28px, 4vw, 48px); line-height: 1.15; letter-spacing: -.04em; }.hero-copy p, .product-card p, .ai-callout p, .value-strip p { color: var(--color-muted); line-height: 1.75; }.hero-actions { display: flex; flex-wrap: wrap; gap: 10px; margin-top: 26px; }.button { display: inline-flex; align-items: center; gap: 8px; min-height: 42px; padding: 0 16px; border: 1px solid transparent; border-radius: var(--radius-input); cursor: pointer; }.button--primary { color: #fff; background: var(--color-brand); }.hero-actions .button--primary { background: var(--gradient-cta); }.button--quiet { color: var(--color-brand-dark); background: transparent; border-color: var(--color-border-strong); }.button--dark { color: #fff; background: var(--color-brand-dark); }.value-strip { margin-top: 66px; padding-top: 42px; padding-bottom: 42px; border-top: 1px solid var(--color-border); border-bottom: 1px solid var(--color-border); }.value-strip .section-heading { margin-bottom: 18px; }.value-strip .section-heading p { margin: 8px 0 0; }.value-grid { display: grid; grid-template-columns: repeat(3, 1fr); gap: 1px; background: var(--color-border); }.value-grid article { min-height: 150px; padding: 18px; background: var(--color-surface); }.value-grid span { color: var(--color-brand); font-size: 11px; font-weight: 800; }.value-grid h3 { margin: 22px 0 6px; color: var(--color-brand-dark); font-size: 16px; }.value-grid p { margin: 0; font-size: 12px; }.section-block { margin-top: 70px; }.section-heading { display: flex; justify-content: space-between; align-items: end; margin-bottom: 22px; }.section-heading h2, .community-strip h2, .ai-callout h2 { margin: 6px 0 0; color: var(--color-brand-dark); font-size: clamp(24px, 3vw, 32px); }.text-link { display: inline-flex; align-items: center; gap: 6px; color: var(--color-brand); font-size: 13px; }.product-grid { display: grid; grid-template-columns: repeat(3, 1fr); gap: 16px; }.product-card { display: block; overflow: hidden; background: var(--color-surface); border: 1px solid var(--color-border); border-radius: var(--radius-card); box-shadow: var(--shadow-sm); }.product-card__body { padding: 18px; }.tag, .ai-label { display: inline-flex; align-items: center; gap: 5px; color: var(--color-brand); font-size: 11px; font-weight: 700; letter-spacing: .04em; }.product-card h3 { margin: 9px 0 3px; font-size: 17px; }.product-card p { margin: 0 0 14px; font-size: 13px; }.product-card strong { color: var(--color-brand-dark); }.community-strip { display: grid; grid-template-columns: .72fr 1.28fr; gap: 44px; margin-top: 88px; padding-top: 42px; padding-bottom: 42px; border-top: 1px solid var(--color-border); border-bottom: 1px solid var(--color-border); }.post-list { display: grid; gap: 0; }.post-list article { padding: 17px 0; border-bottom: 1px solid var(--color-border); }.post-list article:first-child { padding-top: 0; }.post-list h3 { margin: 8px 0 5px; font-size: 16px; }.post-list p { margin: 0; color: var(--color-muted); font-size: 12px; }.ai-callout { display: flex; justify-content: space-between; gap: 30px; align-items: end; margin-top: 40px; padding-top: 32px; padding-bottom: 32px; background: var(--color-ai-soft); border: 1px solid color-mix(in srgb, var(--color-ai) 25%, transparent); border-radius: var(--radius-block); }.ai-callout h2 { max-width: 560px; }.ai-callout p { max-width: 600px; margin-bottom: 0; }.ai-label { color: var(--color-ai); }
@media (max-width: 760px) { .hero-grid, .community-strip { grid-template-columns: 1fr; }.product-grid { grid-template-columns: 1fr; }.ai-callout { align-items: start; flex-direction: column; }.section-heading { align-items: start; flex-direction: column; gap: 12px; } }
</style>

<style scoped>
.world-carousel { display: grid; grid-template-rows: auto minmax(0, 1fr); width: 100vw; height: calc(100vh - var(--header-height)); min-height: 680px; box-sizing: border-box; margin-top: 64px; margin-inline: calc(50% - 50vw); padding: 28px clamp(24px, 4vw, 72px) 36px; overflow: hidden; border-top: 1px solid var(--color-border); background: var(--color-bg); }
.world-carousel__head { display: grid; justify-items: center; gap: 5px; padding-bottom: 18px; text-align: center; }
.world-carousel__head .eyebrow { margin: 0; }
.world-carousel__head h2 { margin: 0; color: var(--color-brand-dark); font-size: clamp(28px, 3.2vw, 46px); line-height: 1.1; letter-spacing: -.04em; }
.world-carousel__media { position: relative; min-height: 0; overflow: hidden; }
.world-carousel__slide { position: absolute; inset: 0; opacity: 0; transition: opacity var(--motion-duration-ease) var(--motion-ease-out); pointer-events: none; }
.world-carousel__slide--active { opacity: 1; pointer-events: auto; }
.world-carousel__slide :deep(.media-slot) { width: 100%; height: 100%; min-height: 0; border-radius: 0; }
.world-carousel__overlay { position: absolute; right: 0; bottom: 0; left: 0; z-index: 2; display: flex; align-items: end; justify-content: space-between; gap: 24px; padding: 20px clamp(18px, 2.5vw, 36px); color: var(--color-surface); background: color-mix(in srgb, var(--color-brand-dark) 82%, transparent); }
.world-carousel__overlay h3 { margin: 0 0 7px; color: var(--color-surface); font-size: clamp(18px, 1.7vw, 26px); line-height: 1.2; }
.world-carousel__overlay p { max-width: 720px; margin: 0; color: color-mix(in srgb, var(--color-surface) 82%, var(--color-brand-dark)); font-size: 13px; line-height: 1.6; }
.world-carousel__arrow { position: absolute; top: 50%; z-index: 3; display: grid; place-items: center; width: 52px; height: 64px; border: 0; border-radius: 999px; color: var(--color-surface); background: color-mix(in srgb, var(--color-brand-dark) 42%, transparent); cursor: pointer; font-size: 42px; line-height: 1; transform: translateY(-50%); transition: background var(--motion-duration-fast) var(--motion-ease-out); }
.world-carousel__arrow:hover, .world-carousel__arrow:focus-visible { background: color-mix(in srgb, var(--color-brand-dark) 74%, transparent); }
.world-carousel__arrow--prev { left: 20px; }
.world-carousel__arrow--next { right: 20px; }
.world-carousel__dots { display: flex; align-items: center; gap: 8px; flex: 0 0 auto; }
.world-carousel__dots button { width: 34px; height: 5px; padding: 0; border: 0; border-radius: 999px; background: color-mix(in srgb, var(--color-surface) 45%, transparent); cursor: pointer; }
.world-carousel__dots button:hover, .world-carousel__dots button:focus-visible, .world-carousel__dots .world-carousel__dot--active { background: var(--color-surface); }
@media (max-width: 760px) {
  .world-carousel { height: auto; min-height: 680px; margin-top: 48px; padding: 24px 12px; }
  .world-carousel__overlay { align-items: start; flex-direction: column; gap: 12px; }
  .world-carousel__arrow { width: 42px; height: 52px; }
  .world-carousel__arrow--prev { left: 10px; }
  .world-carousel__arrow--next { right: 10px; }
}
@media (prefers-reduced-motion: reduce) { .world-carousel__slide { transition: none; } }
</style>

<style scoped>
.forum-home-strip { display: grid; grid-template-rows: auto minmax(0, 1fr); width: 100vw; height: calc(100vh - var(--header-height)); min-height: 680px; box-sizing: border-box; margin-top: 64px; margin-inline: calc(50% - 50vw); padding: 36px clamp(24px, 4vw, 72px); overflow: hidden; border-top: 1px solid var(--color-border); border-bottom: 1px solid var(--color-border); background: var(--color-surface-alt); }
.forum-home-strip__head { display: flex; align-items: end; justify-content: space-between; gap: 24px; margin-bottom: 22px; }
.forum-home-strip__head h2 { margin: 6px 0 0; color: var(--color-brand-dark); font-size: clamp(28px, 3.2vw, 46px); line-height: 1.1; letter-spacing: -.04em; }
.forum-home-columns { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 30px; min-height: 0; overflow: hidden; }
.forum-home-column { min-width: 0; overflow: hidden; }
.forum-home-track { display: grid; gap: 14px; }
.forum-home-column--up .forum-home-track { animation: forum-home-scroll-up 34s linear infinite; }
.forum-home-column--down .forum-home-track { animation: forum-home-scroll-down 34s linear infinite; }
.forum-home-card { display: grid; grid-template-columns: 128px minmax(0, 1fr); gap: 16px; min-width: 0; min-height: 150px; padding: 14px; overflow: hidden; border: 1px solid var(--color-border); border-radius: var(--radius-card); color: inherit; background: var(--color-surface); box-shadow: var(--shadow-sm); }
.forum-home-card:hover { border-color: var(--color-border-strong); }
.forum-home-card :deep(.media-slot) { width: 128px; height: 128px; min-height: 0; aspect-ratio: 1 / 1 !important; border-radius: var(--radius-input); }
.forum-home-card__body { min-width: 0; align-self: center; }
.forum-home-card h3 { margin: 9px 0 7px; color: var(--color-brand-dark); font-size: clamp(16px, 1.35vw, 21px); line-height: 1.3; }
.forum-home-card p { margin: 0 0 9px; overflow: hidden; color: var(--color-muted); font-size: 12px; line-height: 1.6; display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; }
@keyframes forum-home-scroll-up { from { transform: translateY(0); } to { transform: translateY(-50%); } }
@keyframes forum-home-scroll-down { from { transform: translateY(-50%); } to { transform: translateY(0); } }
@media (max-width: 760px) {
  .forum-home-strip { height: auto; min-height: 0; margin-top: 48px; padding: 28px 12px; }
  .forum-home-strip__head { align-items: start; flex-direction: column; }
  .forum-home-columns { grid-template-columns: 1fr; gap: 14px; }
  .forum-home-column--down { display: none; }
  .forum-home-column--up .forum-home-track { animation: none; }
}
@media (prefers-reduced-motion: reduce) {
  .forum-home-column--up .forum-home-track, .forum-home-column--down .forum-home-track { animation: none; }
}
</style>

<style scoped>
.community-strip { grid-template-columns: minmax(560px, .95fr) minmax(0, .8fr); grid-template-rows: minmax(0, .9fr) minmax(0, 1.1fr); gap: 22px 30px; width: 100vw; height: calc(100vh - var(--header-height)); box-sizing: border-box; min-height: 680px; margin-top: 64px; margin-inline: calc(50% - 50vw); padding: 36px clamp(24px, 4vw, 72px); align-items: stretch; overflow: hidden; }
.community-intro-copy { grid-column: 1; grid-row: 1; align-self: center; padding: 32px clamp(18px, 2vw, 42px); }
.community-intro-copy h2 { max-width: none; white-space: nowrap; font-size: clamp(32px, 2.8vw, 44px); line-height: 1.18; }
.community-intro-copy .strip-note { max-width: 420px; font-size: 12px; }
.community-home-list { display: grid; grid-column: 2; grid-row: 1 / span 2; grid-template-rows: repeat(5, minmax(0, 1fr)); align-content: stretch; gap: 10px; min-width: 0; min-height: 0; }
.community-home-card { min-width: 0; min-height: 0; overflow: hidden; padding: 28px; border: 1px solid var(--color-border); border-radius: var(--radius-card); background: var(--color-surface); box-shadow: var(--shadow-sm); }
.community-home-card--compact { display: grid; grid-template-columns: minmax(0, 1fr) minmax(220px, 46%); gap: 18px; padding: 12px; align-items: center; }
.community-home-card--featured { display: grid; grid-column: 1; grid-row: 2; grid-template-columns: minmax(0, .42fr) minmax(0, .58fr); gap: 18px; padding: 18px; align-items: center; }
.community-home-card__copy { min-width: 0; }
.community-home-card--featured .community-home-card__copy { padding: 8px; }
.community-home-card h3 { margin: 8px 0 5px; color: var(--color-brand-dark); font-size: clamp(16px, 1.3vw, 20px); line-height: 1.3; }
.community-home-card p { margin: 0 0 8px; color: var(--color-muted); font-size: 12px; line-height: 1.5; }
.community-home-card .community-home-card__body { margin: 10px 0 9px; color: var(--color-brand-dark); font-size: clamp(14px, 1vw, 16px); font-weight: 700; line-height: 1.55; }
.community-home-card .meta { color: var(--color-muted); font-size: 12px; }
.community-home-card__media { display: grid; min-width: 0; min-height: 0; gap: 8px; }
.community-home-card__media--grid { grid-template-columns: repeat(2, minmax(0, 1fr)); }
.community-home-card__media--3 { grid-template-columns: repeat(3, minmax(0, 1fr)); }
.community-home-card__media--4 { grid-template-columns: repeat(2, minmax(0, 1fr)); }
.community-home-card__media--1 :deep(.media-slot) { grid-column: 2; }
.community-home-card__media { align-content: start; }
.community-home-card__media :deep(.media-slot) { width: 100%; min-width: 0; min-height: 0; height: auto; aspect-ratio: 1 / 1 !important; border-radius: var(--radius-input); }
.community-home-card--featured .community-home-card__media { align-self: center; }
.community-home-card--featured .community-home-card__media :deep(.media-slot) { height: auto; aspect-ratio: 1 / 1 !important; }
.community-home-card--featured h3 { font-size: clamp(18px, 1.6vw, 24px); }
.card-link { display: inline-block; margin-top: 8px; color: var(--color-brand); font-size: 12px; }
@media (max-width: 760px) {
  .community-strip { grid-template-columns: 1fr; grid-template-rows: auto; width: 100vw; height: auto; min-height: auto; gap: 16px; margin-top: 48px; padding: 24px 12px; }
  .community-intro-copy, .community-home-list, .community-home-card--featured { grid-column: 1; grid-row: auto; }
  .community-intro-copy { padding: 12px 0; }
  .community-home-list { grid-template-rows: none; }
  .community-home-card--compact, .community-home-card--featured { grid-template-columns: 1fr; }
  .community-home-card--compact .community-home-card__media { order: -1; }
  .community-intro-copy h2 { white-space: normal; }
}
</style>

<style scoped>
.section-heading--mall { justify-content: center; margin-bottom: 26px; }
.section-heading--mall h2 { margin: 0; }
.mall-heading-link { display: inline-flex; align-items: center; gap: 12px; color: var(--color-brand-dark); }
.mall-heading-link h2 { transition: color var(--motion-duration-fast) var(--motion-ease-out), transform var(--motion-duration-fast) var(--motion-ease-out); }
.mall-heading-link .icon-slot { width: 28px; height: 28px; opacity: .86; transform: translateX(0); transition: opacity var(--motion-duration-fast) var(--motion-ease-out), transform var(--motion-duration-fast) var(--motion-ease-out); }
.mall-heading-link:hover h2 { color: var(--color-brand); transform: translateY(-4px); }
.mall-heading-link:hover .icon-slot { opacity: 1; transform: none; }
.section-block { margin-top: 48px; margin-inline: calc(50% - 50vw); padding-inline: 24px; }
.product-grid { grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 10px; }
.product-card { min-width: 0; }
.product-card :deep(.media-slot) { min-height: 0; }
.product-card__body { padding: 14px 16px; }
.product-card__body h3 { margin: 0; font-size: 16px; line-height: 1.35; }
.product-card__body p { display: flex; align-items: baseline; justify-content: flex-start; gap: 12px; margin: 7px 0 0; font-size: 12px; line-height: 1.4; white-space: nowrap; }
.product-card__body p span { overflow: hidden; text-overflow: ellipsis; }
.product-card__body strong { flex: none; font-size: 14px; }
@media (max-width: 760px) { .section-block { padding-inline: 12px; }.product-grid { grid-template-columns: 1fr; gap: 12px; }.product-card__body p { white-space: normal; } }
</style>

<style scoped>
/* 2-2d 批次 2：首屏改成满屏海报帧 hero——媒体铺满内容宽，文案与按钮用 --motion-* 浮现入场。 */
.home-hero { position: relative; display: grid; align-items: end; min-height: max(560px, 76vh); overflow: hidden; background: var(--color-brand-dark); }
/* 2-2d 批次 2b：hero 破格满宽——左右负边距吃掉 .page-frame 的 1440 版心，再用等量 padding
   把内容盒拉回版心，使 hero 文案与下方区块左对齐；两侧各约 7.5px 的溢出由 .app-shell 的 overflow-x: clip 兜住。 */
.home-hero { margin-inline: calc(50% - 50vw); padding-inline: calc(50vw - 50%); }
.home-hero__media { position: absolute; inset: 0; }
.home-hero__image { position: absolute; inset: 0; display: block; width: 100%; height: 100%; object-fit: cover; filter: brightness(1.08); opacity: 0; transition: opacity 900ms var(--motion-ease-out); }
.home-hero__image--active { opacity: 1; }
.home-hero__media :deep(.media-slot) { width: 100%; height: 100%; min-height: 0; border: 0; border-radius: 0; }
.home-hero__media :deep(.media-slot__placeholder) { background: var(--gradient-ai); }
/* 首屏只留抽象底板与槽位角标，占位说明文字不上首屏（任务书 §1.3）。 */
.home-hero__media :deep(.media-slot__label) { display: none; }
.home-hero__scrim { position: absolute; inset: 0; background: linear-gradient(90deg, color-mix(in srgb, var(--color-brand-dark) 54%, transparent) 0%, color-mix(in srgb, var(--color-brand-dark) 24%, transparent) 52%, color-mix(in srgb, var(--color-brand-dark) 6%, transparent) 100%); }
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
.strip-note { margin: 12px 0 18px; color: var(--color-muted); font-size: 13px; line-height: 1.75; }
@media (prefers-reduced-motion: reduce) { .home-hero__copy > * { animation: none; } }
</style>

<style scoped>
/* 最终覆盖：位于旧首页样式之后，确保本轮三句 hero 口径生效。 */
.home-hero { align-items: start; min-height: max(650px, calc(100vh - var(--header-height))); }
.home-hero__copy { max-width: none; padding-top: clamp(128px, 22vh, 240px); text-align: center; display: flex; flex-direction: column; align-items: center; }
.home-hero__kicker { margin-bottom: 18px; font-size: 11px; letter-spacing: .16em; }
.home-hero__title { position: relative; width: auto; max-width: 100%; margin: 0; font-size: clamp(42px, 6.6vw, 82px); line-height: 1.04; letter-spacing: -.035em; text-shadow: 0 2px 8px rgb(0 25 45 / 42%); }
.home-hero__title-visible { display: inline-flex; align-items: baseline; gap: .18em; }
.home-hero__title-divider { margin-inline: .08em; }
.home-hero__title-ai { display: inline-flex; gap: .18em; margin-left: .1em; }
.home-hero__intro { position: relative; max-width: 640px; margin: 22px 0 0; font-size: clamp(15px, 1.5vw, 19px); line-height: 1.75; text-decoration-line: underline; text-decoration-thickness: 1px; text-underline-offset: 8px; }
.home-hero__intro-measure { display: block; visibility: hidden; }
.home-hero__intro-typed { position: absolute; inset: 0; }
.home-hero__copy > * { animation: home-hero-drop 720ms var(--motion-ease-out) both; }
.home-hero__copy > :nth-child(2) { animation-delay: 260ms; }
.home-hero__copy > :nth-child(3) { animation-delay: 980ms; }
@keyframes home-hero-drop { from { opacity: 0; transform: translateY(-28px); } to { opacity: 1; transform: none; } }
@media (max-width: 760px) { .home-hero__title { max-width: 100%; } }
@media (prefers-reduced-motion: reduce) { .home-hero__copy > * { animation: none; }.home-hero__image { transition: none; }.home-hero__intro-measure { display: none; }.home-hero__intro-typed { position: static; }.home-hero__title-visible { gap: .34em; } }
</style>
