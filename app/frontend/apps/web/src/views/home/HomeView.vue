<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, reactive, ref } from "vue";
import { ApiError, listArticles, listPosts, listProducts } from "@jiyu/api-client";
import type { ArticleView, PostView, ProductListView } from "@jiyu/shared";
import { useRouter } from "vue-router";
import HomeArticleCard from "../../components/home/HomeArticleCard.vue";
import HomePostCard from "../../components/home/HomePostCard.vue";
import HomeProductCard from "../../components/home/HomeProductCard.vue";
import SiteHeader from "../../components/SiteHeader.vue";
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
const activeHeroIndex = ref(0);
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
  if (reducedMotion.value || heroSlides.length < 2) return;
  heroTimer = window.setInterval(() => {
    activeHeroIndex.value = (activeHeroIndex.value + 1) % heroSlides.length;
  }, 6500);
}

function handleMotionChange(event: MediaQueryListEvent) {
  reducedMotion.value = event.matches;
  startHeroTimer();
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
  motionQuery?.removeEventListener("change", handleMotionChange);
});
</script>

<template>
  <main class="home-page">
    <SiteHeader bordered />
    <section class="home-hero" aria-labelledby="home-title">
      <div class="home-hero__fallback" aria-hidden="true"><i></i><i></i><i></i></div>
      <img
        v-if="!failedHeroImages.includes(activeHero.src)"
        class="home-hero__image"
        :src="activeHero.src"
        :alt="activeHero.alt"
        @error="markHeroFailed(activeHero.src)"
      />
      <div class="home-hero__scrim" aria-hidden="true"></div>
      <div class="home-hero__content">
        <p class="eyebrow">ROBOTICS / AI / COMMUNITY</p>
        <h1 id="home-title">机械飞升 · <span>A I</span> 永恒</h1>
        <p>让机器负责重复，让人把时间留给创造。选型、调试、记录与共建，都在机域发生。</p>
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
      <div class="home-hero__indicators" aria-label="首页主视觉切换">
        <button
          v-for="(slide, index) in heroSlides"
          :key="slide.src"
          type="button"
          :class="{ active: activeHeroIndex === index }"
          :aria-label="`切换到第 ${index + 1} 张首页图片`"
          @click="showHero(index)"
        ></button>
      </div>
    </section>

    <section class="home-section">
      <header class="section-heading">
        <div>
          <p class="eyebrow">CATALOG PICKS</p>
          <h2>商城推荐</h2>
          <p>由正式商品服务返回的推荐与库存状态。</p>
        </div>
        <RouterLink class="section-link" to="/mall">查看全部商品 <span>→</span></RouterLink>
      </header>
      <div v-if="loading.products" class="home-state">正在加载商品推荐…</div>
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

    <section class="home-section">
      <header class="section-heading">
        <div>
          <p class="eyebrow">FROM THE COMMUNITY</p>
          <h2>社区动态</h2>
          <p>来自技术社区的真实公开动态与互动数据。</p>
        </div>
        <RouterLink class="section-link" to="/community">进入动态广场 <span>→</span></RouterLink>
      </header>
      <div v-if="loading.posts" class="home-state">正在加载社区动态…</div>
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
          <p class="eyebrow">TECHNICAL FORUM</p>
          <h2>技术论坛</h2>
          <p>从硬件、算法到工程实践，阅读公开技术文章。</p>
        </div>
        <RouterLink class="section-link" to="/forum">浏览全部文章 <span>→</span></RouterLink>
      </header>
      <div v-if="loading.articles" class="home-state">正在加载技术文章…</div>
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
        <p class="eyebrow">JIYU AI</p>
        <h2>把问题交给技术助手</h2>
        <p>已登录用户可直接打开现有 AI 浮层；未登录用户先进入登录页。</p>
      </div>
      <button class="home-ai__action" type="button" @click="openAi">
        {{ auth.isAuthenticated ? "打开 AI 助手" : "登录后使用 AI 助手" }} <span>→</span>
      </button>
    </section>

    <section class="home-section home-world">
      <header class="section-heading">
        <div>
          <p class="eyebrow">BUILD THE FUTURE</p>
          <h2>一起构建新世界</h2>
          <p>公开首页的本地品牌视觉区，不冒充后端实时数据。</p>
        </div>
      </header>
      <div class="world-grid">
        <article v-for="slide in worldSlides" :key="slide.src" class="world-card">
          <div class="world-card__media">
            <span class="world-fallback" aria-hidden="true">JIYU WORLD</span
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
  background: var(--jiyu-color-bg);
}
.home-hero {
  position: relative;
  display: grid;
  min-height: 620px;
  place-items: center;
  overflow: hidden;
  color: var(--jiyu-color-on-dark);
  background: var(--jiyu-color-primary-deep);
}
.home-hero__image,
.home-hero__fallback {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
}
.home-hero__image {
  z-index: 1;
  object-fit: cover;
}
.home-hero__fallback {
  z-index: 0;
  background: linear-gradient(145deg, var(--jiyu-color-primary-deep), var(--jiyu-color-primary));
}
.home-hero__fallback i {
  position: absolute;
  display: block;
  border: 1px solid color-mix(in srgb, var(--jiyu-color-on-dark) 18%, transparent);
  border-radius: 50%;
}
.home-hero__fallback i:nth-child(1) {
  width: 440px;
  height: 440px;
  top: -140px;
  right: 8%;
}
.home-hero__fallback i:nth-child(2) {
  width: 250px;
  height: 250px;
  left: 7%;
  bottom: -90px;
}
.home-hero__fallback i:nth-child(3) {
  width: 110px;
  height: 110px;
  top: 18%;
  left: 24%;
}
.home-hero__scrim {
  position: absolute;
  inset: 0;
  z-index: 2;
  background: linear-gradient(
    90deg,
    rgb(7 31 53 / 88%),
    rgb(7 31 53 / 52%) 52%,
    rgb(7 31 53 / 18%)
  );
}
.home-hero__content {
  position: relative;
  z-index: 3;
  width: min(100% - 2 * var(--jiyu-space-lg), var(--jiyu-layout-page-max));
  padding: var(--jiyu-space-section) 0;
}
.home-hero__content h1 {
  max-width: 760px;
  margin: 0;
  font-size: clamp(2.8rem, 7vw, 5.6rem);
  line-height: var(--jiyu-line-display);
  letter-spacing: var(--jiyu-letter-display);
}
.home-hero__content h1 span {
  color: var(--jiyu-color-cyan);
}
.home-hero__content > p:not(.eyebrow) {
  max-width: 620px;
  margin: var(--jiyu-space-lg) 0 0;
  color: var(--jiyu-color-on-dark-muted);
  font-size: clamp(1rem, 2vw, 1.25rem);
  line-height: var(--jiyu-line-body);
}
.home-hero__actions {
  display: flex;
  flex-wrap: wrap;
  gap: var(--jiyu-space-sm);
  margin-top: var(--jiyu-space-xl);
}
.hero-action,
.home-ai__action,
.home-retry {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: var(--jiyu-space-xs);
  min-height: var(--jiyu-control-height);
  padding: 0 var(--jiyu-space-lg);
  border: 1px solid transparent;
  border-radius: var(--jiyu-radius-control);
  cursor: pointer;
  font: inherit;
  font-weight: var(--jiyu-font-weight-title);
  text-decoration: none;
}
.hero-action--primary {
  color: var(--jiyu-color-primary-deep);
  background: var(--jiyu-color-surface);
}
.hero-action--quiet {
  color: var(--jiyu-color-on-dark);
  border-color: color-mix(in srgb, var(--jiyu-color-on-dark) 38%, transparent);
  background: rgb(255 255 255 / 8%);
}
.home-hero__indicators {
  position: absolute;
  right: var(--jiyu-space-lg);
  bottom: var(--jiyu-space-lg);
  z-index: 4;
  display: flex;
  gap: var(--jiyu-space-xs);
}
.home-hero__indicators button {
  width: 30px;
  height: 4px;
  padding: 0;
  border: 0;
  border-radius: var(--jiyu-radius-pill);
  background: rgb(255 255 255 / 42%);
  cursor: pointer;
}
.home-hero__indicators button.active {
  background: var(--jiyu-color-cyan);
}
.home-section {
  width: min(100% - 2 * var(--jiyu-space-lg), var(--jiyu-layout-page-max));
  margin: 0 auto;
  padding-top: var(--jiyu-space-section);
}
.section-heading {
  display: flex;
  align-items: end;
  justify-content: space-between;
  gap: var(--jiyu-space-lg);
  margin-bottom: var(--jiyu-space-lg);
}
.section-heading h2,
.home-ai h2 {
  margin: var(--jiyu-space-xs) 0;
  color: var(--jiyu-color-primary-deep);
  font-size: var(--jiyu-font-headline);
  letter-spacing: var(--jiyu-letter-headline);
}
.section-heading p:last-child,
.home-ai p:last-child {
  margin: 0;
  color: var(--jiyu-color-muted);
}
.section-link {
  color: var(--jiyu-color-primary);
  font-weight: var(--jiyu-font-weight-title);
  text-decoration: none;
  white-space: nowrap;
}
.product-grid,
.post-grid,
.world-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: var(--jiyu-space-md);
}
.article-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--jiyu-space-md);
}
.home-state {
  display: grid;
  min-height: 180px;
  place-items: center;
  padding: var(--jiyu-space-xl);
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-card);
  color: var(--jiyu-color-muted);
  background: var(--jiyu-color-surface);
  text-align: center;
}
.home-state--error {
  gap: var(--jiyu-space-md);
  color: var(--jiyu-color-danger);
}
.home-retry {
  border-color: var(--jiyu-color-border);
  color: var(--jiyu-color-primary);
  background: var(--jiyu-color-surface);
}
.home-ai {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--jiyu-space-lg);
  padding: var(--jiyu-space-xl);
  border-radius: var(--jiyu-radius-lg);
  background: color-mix(in srgb, var(--jiyu-color-ai) 8%, var(--jiyu-color-surface));
}
.home-ai__action {
  flex: 0 0 auto;
  color: var(--jiyu-color-on-dark);
  background: var(--jiyu-color-ai);
}
.home-world {
  padding-bottom: var(--jiyu-space-section);
}
.world-card {
  display: grid;
  min-width: 0;
  gap: var(--jiyu-space-sm);
}
.world-card__media {
  position: relative;
  display: grid;
  aspect-ratio: 16 / 10;
  place-items: center;
  overflow: hidden;
  border-radius: var(--jiyu-radius-card);
  background: var(--jiyu-color-primary-deep);
}
.world-card__media img {
  position: relative;
  z-index: 1;
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.world-fallback {
  position: absolute;
  color: var(--jiyu-color-cyan);
  font-size: var(--jiyu-font-label);
  letter-spacing: var(--jiyu-letter-label);
}
.world-card h3 {
  margin: var(--jiyu-space-xs) 0 0;
  color: var(--jiyu-color-primary-deep);
  font-size: var(--jiyu-font-title);
}
.world-card p {
  margin: 0;
  color: var(--jiyu-color-muted);
  line-height: var(--jiyu-line-body);
}
@media (max-width: 980px) {
  .product-grid,
  .post-grid,
  .world-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .article-grid {
    grid-template-columns: 1fr;
  }
}
@media (max-width: 620px) {
  .home-hero {
    min-height: 560px;
  }
  .home-hero__content {
    padding-block: var(--jiyu-space-xl);
  }
  .home-hero__actions,
  .home-ai {
    align-items: stretch;
    flex-direction: column;
  }
  .hero-action,
  .home-ai__action {
    width: 100%;
  }
  .section-heading {
    align-items: start;
    flex-direction: column;
  }
  .product-grid,
  .post-grid,
  .world-grid {
    grid-template-columns: 1fr;
  }
}
@media (prefers-reduced-motion: reduce) {
  .home-hero__image,
  .post-card,
  .article-card,
  .product-card {
    transition: none;
  }
}
</style>
