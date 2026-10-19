<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, reactive, ref } from "vue";
import { ApiError, listArticles, listPosts, listProducts } from "@jiyu/api-client";
import type { ArticleView, PostView, ProductListView } from "@jiyu/shared";
import { useRouter } from "vue-router";
import HomeArticleCard from "../../components/home/HomeArticleCard.vue";
import HomePostCard from "../../components/home/HomePostCard.vue";
import HomeProductCard from "../../components/home/HomeProductCard.vue";
import SiteHeader from "../../components/SiteHeader.vue";
import HomeLoading from "../../components/home/HomeLoading.vue";
import { useAiStore } from "../../stores/ai";
import { useAuthStore } from "../../stores/auth";

const router = useRouter();
const auth = useAuthStore();
const ai = useAiStore();
const products = ref<ProductListView[]>([]);
const posts = ref<PostView[]>([]);
const articles = ref<ArticleView[]>([]);
const loading = reactive({ products: true, posts: true, articles: true });
const errors = reactive({ products: "", posts: "", articles: "" });

const heroSlides = [
  { src: "/media/home/hero/human.png", alt: "工程师与机器人协作现场", label: "HUMAN × ROBOT" },
  { src: "/media/home/hero/robot.png", alt: "机器人技术展示", label: "BUILD THE FUTURE" },
];
const activeHeroIndex = ref(1);
const showLove = ref(false);
const titleLens = ref<HTMLElement | null>(null);
let lensFrame: number | null = null;
const lensPointer = { x: 0, y: 0 };
const heroPaused = ref(false);
const failedHeroImages = ref<string[]>([]);
const reducedMotion = ref(false);
const activeHero = computed(() => heroSlides[activeHeroIndex.value]);
let heroTimer: number | null = null;
let motionQuery: MediaQueryList | null = null;

const worldSlides = [
  {
    src: "/media/home/world/home-world-carousel-1.webp",
    title: "一起构建新世界吧",
    note: "让机器负责重复，让人把时间留给真正重要的事。",
  },
  {
    src: "/media/home/world/home-world-carousel-2.webp",
    title: "把想法变成可以运行的东西",
    note: "从一颗螺丝到一套系统，每一步都值得留下记录。",
  },
  {
    src: "/media/home/world/home-world-carousel-3.webp",
    title: "让热爱有地方发生",
    note: "在机域，和机器人一起把未来做得更具体。",
  },
];
const failedWorldImages = ref<string[]>([]);

function messageOf(error: unknown, fallback: string) {
  return error instanceof ApiError ? error.message : fallback;
}

async function loadProducts() {
  loading.products = true;
  errors.products = "";
  try {
    products.value = (await listProducts({ page: 1, size: 3, sort: "recommended" })).data.items;
  } catch (error) {
    errors.products = messageOf(error, "商品推荐暂时无法加载。");
  } finally {
    loading.products = false;
  }
}

async function loadPosts() {
  loading.posts = true;
  errors.posts = "";
  try {
    posts.value = (await listPosts(1, 3, "recommended")).data.items;
  } catch (error) {
    errors.posts = messageOf(error, "社区动态暂时无法加载。");
  } finally {
    loading.posts = false;
  }
}

async function loadArticles() {
  loading.articles = true;
  errors.articles = "";
  try {
    articles.value = (await listArticles(1, 3)).data.items;
  } catch (error) {
    errors.articles = messageOf(error, "论坛文章暂时无法加载。");
  } finally {
    loading.articles = false;
  }
}

function showHero(index: number) {
  activeHeroIndex.value = index;
}

function stopHeroTimer() {
  if (heroTimer !== null) window.clearInterval(heroTimer);
  heroTimer = null;
}

function startHeroTimer() {
  stopHeroTimer();
  if (heroPaused.value || reducedMotion.value || heroSlides.length < 2) return;
  heroTimer = window.setInterval(() => {
    activeHeroIndex.value = (activeHeroIndex.value + 1) % heroSlides.length;
  }, 6500);
}

function toggleHeroPlayback() {
  heroPaused.value = !heroPaused.value;
  if (heroPaused.value) stopHeroTimer();
  else startHeroTimer();
}

function handleMotionChange(event: MediaQueryListEvent) {
  reducedMotion.value = event.matches;
  resetTitleLens();
  startHeroTimer();
}

function moveTitleLens(event: PointerEvent) {
  if (reducedMotion.value || event.pointerType !== "mouse") return;
  lensPointer.x = event.clientX;
  lensPointer.y = event.clientY;
  if (lensFrame !== null) return;
  lensFrame = window.requestAnimationFrame(() => {
    lensFrame = null;
    const title = titleLens.value;
    if (!title) return;
    const bounds = title.getBoundingClientRect();
    title.style.setProperty("--lens-x", `${lensPointer.x - bounds.left}px`);
    title.style.setProperty("--lens-y", `${lensPointer.y - bounds.top}px`);
    title.classList.add("is-lens-active");
  });
}

function resetTitleLens() {
  if (lensFrame !== null) window.cancelAnimationFrame(lensFrame);
  lensFrame = null;
  titleLens.value?.classList.remove("is-lens-active");
  titleLens.value?.style.removeProperty("--lens-x");
  titleLens.value?.style.removeProperty("--lens-y");
}

function markHeroFailed(src: string) {
  if (!failedHeroImages.value.includes(src)) failedHeroImages.value.push(src);
}

function markWorldFailed(src: string) {
  if (!failedWorldImages.value.includes(src)) failedWorldImages.value.push(src);
}

function openAi() {
  if (auth.isAuthenticated) ai.openPanel();
  else void router.push("/login");
}

onMounted(() => {
  motionQuery = window.matchMedia("(prefers-reduced-motion: reduce)");
  reducedMotion.value = motionQuery.matches;
  motionQuery.addEventListener("change", handleMotionChange);
  startHeroTimer();
  void loadProducts();
  void loadPosts();
  void loadArticles();
  if (auth.isAuthenticated) void auth.loadMe().catch(() => undefined);
});

onBeforeUnmount(() => {
  stopHeroTimer();
  resetTitleLens();
  motionQuery?.removeEventListener("change", handleMotionChange);
});
</script>

<template>
  <main class="home-page">
    <SiteHeader bordered />
    <section
      class="home-hero"
      aria-labelledby="home-title"
      @mouseenter="stopHeroTimer"
      @mouseleave="startHeroTimer"
      @focusin="stopHeroTimer"
      @focusout="startHeroTimer"
    >
      <div class="home-hero__fallback" aria-hidden="true"><i></i><i></i><i></i></div>
      <img
        v-if="!failedHeroImages.includes(activeHero.src)"
        class="home-hero__image"
        :src="activeHero.src"
        :alt="activeHero.alt"
        fetchpriority="high"
        @error="markHeroFailed(activeHero.src)"
      />
      <div class="home-hero__scrim" aria-hidden="true"></div>
      <div class="home-hero__content">
        <p class="hero-label">
          <span class="hero-label__spark hero-label__spark--main" aria-hidden="true"></span>
          <span class="hero-label__spark hero-label__spark--small" aria-hidden="true"></span>
          ROBOTICS / AI / FUTURE
        </p>
        <div
          ref="titleLens"
          class="hero-title"
          @pointermove="moveTitleLens"
          @pointerleave="resetTitleLens"
        >
          <span class="hero-title__lens" aria-hidden="true"></span>
          <h1 id="home-title" aria-label="机械飞升，AI 永恒">
            机械飞升，<br /><button
              type="button"
              class="ai-word"
              :class="{ 'show-love': showLove }"
              :aria-pressed="showLove"
              aria-label="切换 AI 与爱"
              @mouseenter="showLove = true"
              @mouseleave="showLove = false"
              @click="showLove = !showLove"
            >
              <span class="ai-word__ai" aria-hidden="true">AI</span
              ><span class="ai-word__love" aria-hidden="true">爱</span>
            </button>
            永恒。
          </h1>
          <div class="hero-title__echo" aria-hidden="true">
            机械飞升，<br /><span class="ai-word" :class="{ 'show-love': showLove }"
              ><span class="ai-word__ai">AI</span><span class="ai-word__love">爱</span></span
            >
            永恒。
          </div>
        </div>
        <p class="hero-intro">
          <span class="hero-intro__line hero-intro__line--first"
            >欢迎来到这个世界，我的骸体朋友。</span
          >
          <span class="hero-intro__line hero-intro__line--second"
            >让机器负责重复，让人把时间留给创造。</span
          >
        </p>
        <div class="home-hero__actions">
          <RouterLink class="hero-action hero-action--primary" to="/mall"
            >进入商城 <span>→</span></RouterLink
          ><RouterLink class="hero-action hero-action--quiet" to="/community">看看社区</RouterLink
          ><button
            v-if="!auth.isAuthenticated"
            class="hero-action hero-action--quiet"
            type="button"
            @click="router.push('/login')"
          >
            登录 / 注册
          </button>
        </div>
      </div>
      <div class="hero-caption" aria-hidden="true">
        <span>{{ activeHero.label }}</span
        ><span>人 × 机器 · 共建下一步</span>
      </div>
      <div class="home-hero__indicators" aria-label="首页主视觉切换">
        <button
          v-if="!reducedMotion"
          class="hero-playback"
          type="button"
          :aria-label="heroPaused ? '播放首页轮播' : '暂停首页轮播'"
          :aria-pressed="heroPaused"
          @click="toggleHeroPlayback"
        >
          {{ heroPaused ? "▷" : "Ⅱ" }}
        </button>
        <button
          v-for="(slide, index) in heroSlides"
          :key="slide.src"
          type="button"
          :class="{ active: activeHeroIndex === index }"
          :aria-label="`切换到第 ${index + 1} 张首页图片`"
          :aria-pressed="activeHeroIndex === index"
          @click="showHero(index)"
        >
          <span aria-hidden="true"></span>
        </button>
      </div>
    </section>

    <nav class="home-directory" aria-label="探索机域">
      <RouterLink to="/mall"
        ><span class="directory-title">给热爱，一副好工具 <span aria-hidden="true">↗</span></span
        ><span class="directory-note">机器人本体、控制器与组件</span></RouterLink
      >
      <RouterLink to="/community"
        ><span class="directory-title">把踩过的坑，变成捷径 <span aria-hidden="true">↗</span></span
        ><span class="directory-note">调试记录、现场照片与技术复盘</span></RouterLink
      >
      <button type="button" @click="openAi">
        <span class="directory-title">说不定，我知道呢 <span aria-hidden="true">↗</span></span
        ><span class="directory-note">选型、参数与测试，问问 AI 助手</span>
      </button>
    </nav>

    <section class="home-section home-catalog">
      <header class="section-heading">
        <div>
          <h2>下一次创造，从这里开始<span class="heading-dot">。</span></h2>
          <p>为你的工作台，挑一件合适的新装备。</p>
        </div>
        <RouterLink class="section-link" to="/mall">查看全部商品 <span>→</span></RouterLink>
      </header>
      <HomeLoading v-if="loading.products" label="正在加载商品推荐" />
      <div v-else-if="errors.products" class="home-state home-state--error">
        <p>{{ errors.products }}</p>
        <button class="home-retry" type="button" @click="loadProducts">重新加载</button>
      </div>
      <div v-else-if="!products.length" class="home-state">
        商城暂时没有可展示的商品，稍后再来看看。
      </div>
      <div v-else class="product-grid">
        <HomeProductCard v-for="product in products" :key="product.id" :product="product" />
      </div>
    </section>

    <section class="home-section home-community">
      <header class="section-heading">
        <div>
          <h2>99 次失败，也不过如此<span class="heading-dot">。</span></h2>
          <p>把过程留下来，和同路人一起跑通下一步。</p>
        </div>
        <RouterLink class="section-link" to="/community">进入动态广场 <span>→</span></RouterLink>
      </header>
      <HomeLoading v-if="loading.posts" label="正在加载社区动态" compact />
      <div v-else-if="errors.posts" class="home-state home-state--error">
        <p>{{ errors.posts }}</p>
        <button class="home-retry" type="button" @click="loadPosts">重新加载</button>
      </div>
      <div v-else-if="!posts.length" class="home-state">
        社区还没有公开动态，登录后可以发布第一条。
      </div>
      <div v-else class="post-grid">
        <HomePostCard v-for="post in posts" :key="post.id" :post="post" />
      </div>
    </section>

    <section class="home-section">
      <header class="section-heading">
        <div>
          <h2>问题问深，经验留下<span class="heading-dot">。</span></h2>
          <p>从硬件、算法到工程实践，阅读公开技术文章。</p>
        </div>
        <RouterLink class="section-link" to="/forum">浏览全部文章 <span>→</span></RouterLink>
      </header>
      <HomeLoading v-if="loading.articles" label="正在加载技术文章" compact />
      <div v-else-if="errors.articles" class="home-state home-state--error">
        <p>{{ errors.articles }}</p>
        <button class="home-retry" type="button" @click="loadArticles">重新加载</button>
      </div>
      <div v-else-if="!articles.length" class="home-state">
        论坛还没有公开文章，欢迎登录后写下第一篇。
      </div>
      <div v-else class="article-grid">
        <HomeArticleCard v-for="article in articles" :key="article.id" :article="article" />
      </div>
    </section>

    <section class="home-section home-ai">
      <div>
        <span class="ai-badge">AI 助手</span>
        <h2>把问题交给技术助手</h2>
        <p>选型拿不准、参数看不懂、测试通不过？从一个具体问题开始。</p>
      </div>
      <button class="home-ai__action" type="button" @click="openAi">
        {{ auth.isAuthenticated ? "打开 AI 助手" : "登录后使用 AI 助手" }} <span>→</span>
      </button>
    </section>

    <section class="home-section home-world">
      <header class="section-heading">
        <div>
          <h2>一起构建新世界</h2>
          <p>从一个想法，到第一台跑通的机器。未来，就在手边。</p>
        </div>
      </header>
      <div class="world-grid">
        <article v-for="slide in worldSlides" :key="slide.src" class="world-card">
          <div class="world-card__media">
            <span
              v-if="failedWorldImages.includes(slide.src)"
              class="world-fallback"
              aria-hidden="true"
              >JIYU WORLD</span
            ><img
              v-if="!failedWorldImages.includes(slide.src)"
              :src="slide.src"
              :alt="slide.title"
              loading="lazy"
              @error="markWorldFailed(slide.src)"
            />
          </div>
          <h3>{{ slide.title }}</h3>
          <p>{{ slide.note }}</p>
        </article>
      </div>
    </section>
  </main>
</template>

<style scoped>
.home-page {
  min-height: 100vh;
  color: var(--jiyu-color-ink);
  background: var(--jiyu-background-page);
  background-position:
    0 48rem,
    0 48rem,
    0 48rem,
    0 48rem,
    0 48rem,
    0 48rem,
    0 48rem,
    0 0;
  background-repeat:
    no-repeat, repeat, no-repeat, no-repeat, no-repeat, no-repeat, no-repeat, no-repeat;
}
.home-hero {
  min-height: 39rem;
  color: var(--jiyu-color-on-dark);
  background: var(--jiyu-color-primary-deep);
  align-items: center;
  display: grid;
  position: relative;
  overflow: hidden;
}
.home-hero__image,
.home-hero__fallback,
.home-hero__scrim {
  width: 100%;
  height: 100%;
  position: absolute;
  inset: 0;
}
.home-hero__image {
  object-fit: cover;
  object-position: 62% center;
}
.home-hero__fallback {
  background: var(--jiyu-color-primary-deep);
}
.home-hero__scrim {
  background: linear-gradient(90deg, #06192af0, #06192aa1 60%, #06192a3d);
}
.home-hero__content {
  width: min(100% - 2rem, var(--jiyu-layout-page-max));
  margin-inline: auto;
  padding-block: 3rem 6rem;
  position: relative;
}
.hero-label {
  position: relative;
  color: var(--jiyu-color-cyan);
  letter-spacing: 0.12em;
  align-items: center;
  gap: 0.7rem;
  margin: 0 0 1.75rem;
  font-size: 0.75rem;
  display: flex;
}
.hero-label__spark {
  position: relative;
  flex: 0 0 auto;
  width: 0.68rem;
  height: 0.68rem;
  clip-path: polygon(50% 0%, 60% 39%, 100% 50%, 60% 61%, 50% 100%, 40% 61%, 0% 50%, 40% 39%);
  background:
    radial-gradient(circle at 28% 24%, #ffffff 0 14%, transparent 25%),
    radial-gradient(circle at 34% 30%, #e9fffb 0, var(--jiyu-color-mint) 34%, transparent 64%),
    linear-gradient(145deg, #d6ffff 0%, var(--jiyu-color-cyan) 42%, #9bbde2 68%, #b6a8e1 100%);
  filter: drop-shadow(0 0 4px rgb(141 225 227 / 48%));
  animation: hero-gem-breathe 3.6s ease-in-out infinite;
}
.hero-label__spark--small {
  content: "";
  position: absolute;
  z-index: 1;
  top: calc(50% - 0.48rem);
  left: 0.62rem;
  width: 0.24rem;
  height: 0.24rem;
  clip-path: polygon(50% 0%, 62% 38%, 100% 50%, 62% 62%, 50% 100%, 38% 62%, 0% 50%, 38% 38%);
  background: #d5f5ff;
  filter: drop-shadow(0 0 3px rgb(141 225 227 / 60%));
  opacity: 0.5;
  animation: hero-gem-mini 3.6s ease-in-out 420ms infinite;
}
.hero-label__spark--main::after {
  content: "";
  position: absolute;
  width: 0.12rem;
  height: 0.12rem;
  top: 50%;
  left: 50%;
  background: rgb(255 255 255 / 92%);
  clip-path: polygon(50% 0%, 100% 50%, 50% 100%, 0% 50%);
  filter: blur(0.3px);
  opacity: 0.78;
  transform: translate(-50%, -50%) rotate(45deg);
  animation: hero-gem-glint 3.6s ease-in-out infinite;
}
@keyframes hero-gem-breathe {
  0%,
  100% {
    opacity: 0.76;
    filter: drop-shadow(0 0 3px rgb(141 225 227 / 34%));
  }
  50% {
    opacity: 1;
    filter: drop-shadow(0 0 7px rgb(141 225 227 / 72%)) drop-shadow(0 0 11px rgb(128 89 168 / 28%));
  }
}
@keyframes hero-gem-glint {
  0%,
  100% {
    opacity: 0.56;
    transform: translate(-50%, -50%) rotate(45deg);
  }
  50% {
    opacity: 1;
    transform: translate(-40%, -60%) rotate(45deg);
  }
}
@keyframes hero-gem-mini {
  0%,
  100% {
    opacity: 0.24;
    filter: drop-shadow(0 0 1px rgb(141 225 227 / 32%));
  }
  50% {
    opacity: 0.94;
    filter: drop-shadow(0 0 4px rgb(141 225 227 / 75%)) drop-shadow(0 0 6px rgb(128 89 168 / 26%));
  }
}
.hero-title {
  --lens-x: 0.88em;
  --lens-y: 0.58em;
  --lens-size: clamp(5rem, 10vw, 8.5rem);
  position: relative;
  display: block;
  width: fit-content;
  max-width: 100%;
  isolation: isolate;
  letter-spacing: -0.025em;
  font-size: 2.75rem;
  font-weight: 700;
  line-height: 1.22;
}
.home-hero h1 {
  position: relative;
  margin: 0;
  font: inherit;
  letter-spacing: inherit;
}
.hero-title__lens {
  position: absolute;
  top: 0;
  left: 0;
  width: var(--lens-size);
  height: var(--lens-size);
  border-radius: 50%;
  background:
    radial-gradient(circle at 15% 20%, var(--jiyu-color-mint), transparent 65%),
    radial-gradient(circle at 85% 85%, #c3b8e8, transparent 70%), var(--jiyu-color-cyan);
  transform: translate(
    calc(var(--lens-x) - var(--lens-size) / 2),
    calc(var(--lens-y) - var(--lens-size) / 2)
  );
  pointer-events: none;
}
.hero-title__echo {
  position: absolute;
  inset: 0;
  color: var(--jiyu-color-primary-deep);
  clip-path: circle(calc(var(--lens-size) / 2) at var(--lens-x) var(--lens-y));
  pointer-events: none;
  user-select: none;
}
.hero-title__echo .ai-word {
  color: inherit;
}
.hero-title__lens,
.hero-title__echo {
  opacity: 0;
}
.hero-title.is-lens-active .hero-title__lens,
.hero-title.is-lens-active .hero-title__echo {
  opacity: 1;
  transition: opacity 120ms ease-out;
}
.ai-word {
  min-width: 1.4em;
  color: var(--jiyu-color-cyan);
  font: inherit;
  cursor: pointer;
  vertical-align: baseline;
  background: 0 0;
  border: 0;
  padding: 0;
  display: inline-grid;
  position: relative;
}
.ai-word__ai,
.ai-word__love {
  grid-area: 1/1;
  transition:
    opacity 0.2s,
    transform 0.2s;
}
.ai-word__love {
  opacity: 0;
  transform: translateY(0.12em);
}
.show-love .ai-word__ai {
  opacity: 0;
  transform: translateY(-0.12em);
}
.show-love .ai-word__love {
  opacity: 1;
  transform: none;
}
.hero-intro {
  max-width: 34rem;
  color: var(--jiyu-color-on-dark-muted);
  margin: 1.75rem 0 0;
  font-size: 1rem;
  line-height: 1.9;
}
.hero-intro__line {
  display: block;
  animation: hero-copy-rise 1200ms var(--jiyu-motion-ease-out) both;
}
.hero-intro__line--first {
  animation-delay: 140ms;
}
.hero-intro__line--second {
  animation-delay: 360ms;
}
@keyframes hero-copy-rise {
  from {
    opacity: 0.58;
    transform: translateY(7px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}
.home-hero__actions {
  flex-wrap: wrap;
  gap: 0.75rem;
  margin-top: 2rem;
  display: flex;
}
.hero-action,
.home-ai__action,
.home-retry {
  border-radius: var(--jiyu-radius-control);
  cursor: pointer;
  min-height: 2.875rem;
  font: inherit;
  border: 1px solid #0000;
  justify-content: center;
  align-items: center;
  gap: 1rem;
  padding: 0.65rem 1.25rem;
  font-size: 0.9375rem;
  font-weight: 600;
  text-decoration: none;
  transition:
    background 0.2s,
    color 0.2s;
  display: inline-flex;
}
.hero-action--primary {
  color: var(--jiyu-color-primary-deep);
  background: var(--jiyu-color-cyan);
}
.hero-action--primary:hover {
  background: var(--jiyu-color-mint);
}
.hero-action--quiet {
  color: #fff;
  background: 0 0;
  border-color: #ffffff61;
}
.hero-action--quiet:hover {
  background: #ffffff1f;
}
.hero-caption {
  color: var(--jiyu-color-on-dark-muted);
  gap: 0.2rem;
  font-size: 0.75rem;
  display: grid;
  position: absolute;
  bottom: 1.25rem;
  left: 1rem;
}
.hero-caption span:first-child {
  color: var(--jiyu-color-cyan);
  letter-spacing: 0.08em;
}
.home-hero__indicators {
  gap: 0.25rem;
  display: flex;
  position: absolute;
  bottom: 1rem;
  right: 1rem;
}
.home-hero__indicators button {
  cursor: pointer;
  background: 0 0;
  border: 0;
  align-items: center;
  width: 2.75rem;
  height: 2.75rem;
  padding: 0.25rem;
  display: grid;
}
.home-hero__indicators button span {
  background: #ffffff6b;
  border-radius: 2px;
  height: 3px;
}
.home-hero__indicators button.active span {
  background: var(--jiyu-color-cyan);
}
.home-hero__indicators .hero-playback {
  color: var(--jiyu-color-on-dark);
  font-size: 1.25rem;
}
.home-directory {
  width: min(100% - 2rem, var(--jiyu-layout-page-max));
  border-bottom: 1px solid var(--jiyu-color-border-strong);
  margin: 0 auto;
  padding-block: 1rem;
  display: grid;
}
.home-directory > a,
.home-directory > button {
  min-width: 0;
  color: var(--jiyu-color-primary-deep);
  font: inherit;
  text-align: left;
  cursor: pointer;
  background: 0 0;
  border: 0;
  gap: 0.35rem;
  padding: 1rem 0;
  text-decoration: none;
  display: grid;
}
.home-directory > a + a,
.home-directory > button {
  border-top: 1px solid var(--jiyu-color-border);
}
.directory-title {
  justify-content: space-between;
  align-items: center;
  gap: 0.5rem;
  font-size: 1rem;
  font-weight: 600;
  display: flex;
}
.directory-title > span {
  color: var(--jiyu-color-primary);
  transition: transform 0.2s;
}
.home-directory > :hover .directory-title > span {
  transform: translate(2px, -2px);
}
.directory-note {
  color: var(--jiyu-color-muted);
  font-size: 0.875rem;
}
.home-section {
  width: min(100% - 2rem, var(--jiyu-layout-page-max));
  margin: 0 auto;
  padding-top: 3.5rem;
}
.section-heading {
  flex-direction: column;
  justify-content: space-between;
  align-items: start;
  gap: 1rem;
  margin-bottom: 1.5rem;
  display: flex;
}
.section-heading h2,
.home-ai h2 {
  color: var(--jiyu-color-primary-deep);
  letter-spacing: -0.025em;
  margin: 0 0 0.65rem;
  font-size: 1.65rem;
  line-height: 1.4;
}
.heading-dot {
  color: var(--jiyu-color-primary);
}
.section-heading p,
.home-ai p {
  max-width: 65ch;
  color: var(--jiyu-color-muted);
  margin: 0;
  font-size: 0.9375rem;
}
.section-link {
  min-height: 2.75rem;
  color: var(--jiyu-color-primary);
  white-space: nowrap;
  align-items: center;
  gap: 0.75rem;
  font-size: 0.875rem;
  font-weight: 600;
  text-decoration: none;
  display: inline-flex;
}
.section-link:hover {
  text-underline-offset: 0.25rem;
  text-decoration: underline;
}
.product-grid,
.post-grid,
.world-grid,
.article-grid {
  grid-template-columns: minmax(0, 1fr);
  gap: 1.25rem;
  display: grid;
}
.post-grid {
  align-items: start;
}
.home-community {
  border-top: 1px solid var(--jiyu-color-border-strong);
  margin-top: 3.5rem;
  padding-top: 3rem;
}
.article-grid {
  border-top: 1px solid var(--jiyu-color-border-strong);
  gap: 0;
}
.home-state {
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-card);
  min-height: 11rem;
  color: var(--jiyu-color-muted);
  background: var(--jiyu-color-surface);
  text-align: center;
  place-items: center;
  padding: 2rem;
  display: grid;
}
.home-state--error {
  color: var(--jiyu-color-danger);
  gap: 1rem;
}
.home-retry {
  border-color: var(--jiyu-color-border-strong);
  color: var(--jiyu-color-primary);
  background: #fff;
}
.home-retry:hover {
  background: var(--jiyu-color-surface-soft);
}
.home-ai {
  border-radius: var(--jiyu-radius-lg);
  color: #fff;
  background: var(--jiyu-background-dark-panel);
  flex-direction: column;
  align-items: start;
  gap: 1.75rem;
  margin-top: 3.5rem;
  padding: 1.75rem;
  display: flex;
}
.ai-badge {
  border-radius: var(--jiyu-radius-pill);
  color: var(--jiyu-color-cyan);
  border: 1px solid #8de1e366;
  margin-bottom: 1rem;
  padding: 0.2rem 0.65rem;
  font-size: 0.875rem;
  display: inline-block;
}
.home-ai h2 {
  color: #fff;
}
.home-ai p {
  color: var(--jiyu-color-on-dark-muted);
}
.home-ai__action {
  color: var(--jiyu-color-primary-deep);
  background: var(--jiyu-color-cyan);
  flex: none;
}
.home-ai__action:hover {
  background: var(--jiyu-color-mint);
}
.home-world {
  padding-bottom: 4rem;
}
.world-card {
  border-radius: var(--jiyu-radius-card);
  background: var(--jiyu-color-primary-deep);
  flex-direction: column;
  justify-content: end;
  gap: 0.5rem;
  min-width: 0;
  min-height: 19rem;
  padding: 1.5rem;
  display: flex;
  position: relative;
  overflow: hidden;
}
.world-card__media {
  position: absolute;
  inset: 0;
}
.world-card__media:after {
  content: "";
  background: linear-gradient(#06192a0d 10%, #06192af2);
  position: absolute;
  inset: 0;
}
.world-card__media img {
  object-fit: cover;
  width: 100%;
  height: 100%;
  transition: transform 0.25s;
}
.world-card:hover img {
  transform: scale(1.025);
}
.world-fallback {
  color: var(--jiyu-color-cyan);
  place-items: center;
  font-size: 0.875rem;
  display: grid;
  position: absolute;
  inset: 0;
}
.world-card h3,
.world-card p {
  margin: 0;
  position: relative;
}
.world-card h3 {
  color: #fff;
  font-size: 1.25rem;
}
.world-card p {
  color: var(--jiyu-color-on-dark-muted);
  font-size: 0.875rem;
}
@media (width>=640px) {
  .hero-title {
    font-size: 4rem;
  }
  .hero-intro {
    font-size: 1.125rem;
  }
  .product-grid,
  .post-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .product-grid > :last-child,
  .post-grid > :last-child {
    grid-column: 1/-1;
  }
  .section-heading {
    flex-direction: row;
    align-items: end;
  }
  .section-heading h2,
  .home-ai h2 {
    font-size: 2rem;
  }
  .world-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .world-card:first-child {
    grid-column: 1/-1;
    min-height: 25rem;
  }
}
@media (width>=1024px) {
  .home-hero {
    min-height: min(46rem, 100svh - 4.75rem);
  }
  .home-hero__content {
    width: min(100% - 3rem, var(--jiyu-layout-page-max));
    padding-block: 4rem 6rem;
  }
  .home-hero__image {
    object-position: center;
  }
  .home-hero__scrim {
    background: linear-gradient(90deg, #06192af2, #06192ab3 32%, #06192a14 78%);
  }
  .hero-title {
    font-size: 5rem;
  }
  .hero-caption {
    bottom: 1.8rem;
    left: max(1.5rem, calc((100% - var(--jiyu-layout-page-max)) / 2));
    gap: 2rem;
    display: flex;
  }
  .home-hero__indicators {
    right: max(1.5rem, calc((100% - var(--jiyu-layout-page-max)) / 2));
    bottom: 1.4rem;
  }
  .home-directory {
    grid-template-columns: repeat(3, minmax(0, 1fr));
    padding-block: 1.75rem;
  }
  .home-directory > a,
  .home-directory > button {
    padding: 0.5rem 1.75rem;
  }
  .home-directory > a:first-child {
    padding-left: 0;
  }
  .home-directory > button {
    padding-right: 0;
  }
  .home-directory > a + a,
  .home-directory > button {
    border-top: 0;
    border-left: 1px solid var(--jiyu-color-border-strong);
  }
  .home-section {
    padding-top: 4.5rem;
  }
  .section-heading {
    margin-bottom: 2rem;
  }
  .product-grid,
  .post-grid {
    grid-template-columns: repeat(3, minmax(0, 1fr));
    gap: 1.5rem;
  }
  .product-grid > :last-child,
  .post-grid > :last-child {
    grid-column: auto;
  }
  .home-community {
    margin-top: 4.5rem;
  }
  .home-ai {
    flex-direction: row;
    justify-content: space-between;
    align-items: center;
    margin-top: 4.5rem;
    padding: 2.75rem;
  }
  .world-grid {
    grid-template-rows: repeat(2, 15rem);
    grid-template-columns: 1.35fr 1fr;
  }
  .world-card {
    min-height: 0;
  }
  .world-card:first-child {
    grid-area: 1 / auto/3;
    min-height: 0;
    padding: 2rem;
  }
  .world-card:first-child h3 {
    font-size: 1.75rem;
  }
}
@media (hover: none) {
  .ai-word__ai {
    opacity: 0;
  }
  .ai-word__love {
    opacity: 1;
    transform: none;
  }
}
@media (prefers-reduced-motion: reduce) {
  .hero-label__spark,
  .hero-label__spark--small,
  .hero-label__spark--main::after {
    animation: none;
  }
  .hero-intro__line {
    animation: none;
  }
  .ai-word__ai {
    opacity: 0;
  }
  .ai-word__love {
    opacity: 1;
    transform: none;
  }
}
</style>
