<script setup lang="ts">
import { computed, nextTick, onMounted, reactive, ref } from "vue";
import { ElMessage, ElMessageBox } from "element-plus";
import {
  ApiError,
  changePassword,
  cancelPurchaseIntent,
  getMyArticles,
  getMyComments,
  getMyFavorites,
  getMyPurchaseIntents,
  getMyPosts,
  getMyProfile,
  getMyStats,
  updateMyProfile,
  changeMyEmail,
  sendChangeEmailCode,
  uploadMedia,
} from "@jiyu/api-client";
import {
  ARTICLE_CATEGORY_TEXT,
  PURCHASE_INTENT_STATUS_TEXT,
  PURCHASE_INTENT_TYPE_TEXT,
} from "@jiyu/shared";
import type {
  ArticleCategory,
  ArticleView,
  FavoriteItemView,
  FavoriteTargetType,
  PageResult,
  PostView,
  ProfileView,
  PurchaseIntentView,
  StatsView,
  MyCommentView,
} from "@jiyu/shared";
import { useRoute, useRouter } from "vue-router";
import SiteHeader from "../../components/SiteHeader.vue";
import ToggleActions from "../../components/ToggleActions.vue";
import MyAiSessions from "../../components/MyAiSessions.vue";
import MyServiceTickets from "../../components/MyServiceTickets.vue";
import { useAuthStore } from "../../stores/auth";
import { useResendCountdown } from "../../composables/useResendCountdown";
import { safeMediaUrl } from "../../utils/media";

type MeTab = "posts" | "articles" | "favorites" | "intents" | "comments" | "ai" | "tickets";
const validTabs = new Set<MeTab>([
  "posts",
  "articles",
  "favorites",
  "intents",
  "comments",
  "ai",
  "tickets",
]);

const router = useRouter();
const route = useRoute();
const auth = useAuthStore();
const mustChangePassword = computed(() => Boolean(auth.user?.mustChangePassword));
const profile = ref<ProfileView>();
const stats = ref<StatsView>();
const profileLoading = ref(true);
const profileError = ref("");
const statsLoading = ref(true);
const statsError = ref("");
const avatarFailed = ref(false);
const tab = ref<MeTab>(
  typeof route.query.tab === "string" && validTabs.has(route.query.tab as MeTab)
    ? (route.query.tab as MeTab)
    : "posts",
);
const favoriteType = ref<FavoriteTargetType>("PRODUCT");
const posts = ref<PageResult<PostView>>({ items: [], page: 1, size: 12, total: 0 });
const articles = ref<PageResult<ArticleView>>({ items: [], page: 1, size: 12, total: 0 });
const favorites = ref<PageResult<FavoriteItemView>>({ items: [], page: 1, size: 12, total: 0 });
const intents = ref<PageResult<PurchaseIntentView>>({ items: [], page: 1, size: 12, total: 0 });
const comments = ref<PageResult<MyCommentView>>({ items: [], page: 1, size: 12, total: 0 });
const intentActionId = ref<number | null>(null);
const initialLoading = ref(true);
const refreshing = ref(false);
const error = ref("");
const loadedKeys = new Set<string>();
let requestSeq = 0;

const profileDialog = ref(false);
const profileSaving = ref(false);
const profileForm = reactive<{
  nickname: string;
  avatarUrl: string;
  bio: string;
  techDirection: ArticleCategory | "";
}>({ nickname: "", avatarUrl: "", bio: "", techDirection: "" });
const avatarInput = ref<HTMLInputElement>();
const avatarUploading = ref(false);
const passwordDialog = ref(false);
const passwordSaving = ref(false);
const passwordForm = reactive({ oldPassword: "", newPassword: "", confirmPassword: "" });
const emailDialog = ref(false);
const emailSaving = ref(false);
const emailCodeSending = ref(false);
const emailForm = reactive({ newEmail: "", password: "", code: "" });
const {
  remaining: emailCountdown,
  start: startEmailCountdown,
  isCoolingDown: isEmailCoolingDown,
} = useResendCountdown();

const tabs: Array<{ key: MeTab; label: string }> = [
  { key: "posts", label: "我的动态" },
  { key: "articles", label: "我的文章" },
  { key: "favorites", label: "我的收藏" },
  { key: "intents", label: "我的购买意愿" },
  { key: "comments", label: "我的评论" },
  { key: "ai", label: "我的 AI 会话" },
  { key: "tickets", label: "我的售后工单" },
];
const favoriteTypes: Array<{ value: FavoriteTargetType; label: string }> = [
  { value: "PRODUCT", label: "商品" },
  { value: "POST", label: "动态" },
  { value: "ARTICLE", label: "文章" },
];

const activePage = computed(() => {
  if (tab.value === "posts") return posts.value.page;
  if (tab.value === "articles") return articles.value.page;
  if (tab.value === "intents") return intents.value.page;
  if (tab.value === "comments") return comments.value.page;
  return favorites.value.page;
});
const activeTotal = computed(() => {
  if (tab.value === "posts") return posts.value.total;
  if (tab.value === "articles") return articles.value.total;
  if (tab.value === "intents") return intents.value.total;
  if (tab.value === "comments") return comments.value.total;
  return favorites.value.total;
});
const activeItems = computed(() => {
  if (tab.value === "posts") return posts.value.items;
  if (tab.value === "articles") return articles.value.items;
  if (tab.value === "intents") return intents.value.items;
  if (tab.value === "comments") return comments.value.items;
  return favorites.value.items;
});
const initialLetter = computed(() =>
  (profile.value?.nickname || profile.value?.username || "机").slice(0, 1),
);
const avatarSrc = computed(() =>
  avatarFailed.value ? null : safeMediaUrl(profile.value?.avatarUrl),
);
const avatarPreviewSrc = computed(() => safeMediaUrl(profileForm.avatarUrl));

function formatDate(value: string) {
  return new Date(value).toLocaleDateString("zh-CN", {
    year: "numeric",
    month: "long",
    day: "numeric",
  });
}

function normalizeAvatarUrl(value: string): string | null {
  const trimmed = value.trim();
  if (!trimmed) return "";
  if (trimmed.startsWith("data:") || trimmed.startsWith("blob:")) return null;
  const safe = safeMediaUrl(trimmed);
  if (!safe) return null;
  try {
    const parsed = new URL(safe, window.location.origin);
    if (parsed.origin !== window.location.origin) return null;
    if (!parsed.pathname.startsWith("/media/") && !parsed.pathname.startsWith("/api/media/")) {
      return null;
    }
    return `${parsed.pathname}${parsed.search}`;
  } catch {
    return null;
  }
}

function authorName(author: { nickname: string | null; username: string }) {
  return author.nickname || author.username;
}

function contentKey() {
  return tab.value === "favorites" ? `${tab.value}:${favoriteType.value}` : tab.value;
}

async function loadProfile() {
  profileLoading.value = true;
  profileError.value = "";
  try {
    profile.value = (await getMyProfile()).data;
    avatarFailed.value = false;
  } catch (cause) {
    profileError.value = cause instanceof ApiError ? cause.message : "个人资料加载失败，请重试";
    ElMessage.error(profileError.value);
  } finally {
    profileLoading.value = false;
  }
}

async function loadStats() {
  statsLoading.value = true;
  statsError.value = "";
  try {
    stats.value = (await getMyStats()).data;
  } catch (cause) {
    statsError.value = cause instanceof ApiError ? cause.message : "个人统计加载失败，请重试";
    ElMessage.error(statsError.value);
  } finally {
    statsLoading.value = false;
  }
}

async function loadContent(page = 1) {
  const currentKey = contentKey();
  const currentSeq = ++requestSeq;
  const isInitialLoad = !loadedKeys.has(currentKey);
  if (isInitialLoad) initialLoading.value = true;
  else refreshing.value = true;
  error.value = "";
  try {
    if (tab.value === "posts") {
      const response = await getMyPosts(page, 12);
      if (currentSeq !== requestSeq) return;
      posts.value = response.data;
    } else if (tab.value === "articles") {
      const response = await getMyArticles(page, 12);
      if (currentSeq !== requestSeq) return;
      articles.value = response.data;
    } else if (tab.value === "intents") {
      const response = await getMyPurchaseIntents(page, 12);
      if (currentSeq !== requestSeq) return;
      intents.value = response.data;
    } else if (tab.value === "comments") {
      const response = await getMyComments(page, 12);
      if (currentSeq !== requestSeq) return;
      comments.value = response.data;
    } else {
      const response = await getMyFavorites(favoriteType.value, page, 12);
      if (currentSeq !== requestSeq) return;
      favorites.value = response.data;
    }
    loadedKeys.add(currentKey);
  } catch (cause) {
    if (currentSeq !== requestSeq) return;
    error.value = cause instanceof ApiError ? cause.message : "内容加载失败，请重试";
    if (isInitialLoad) ElMessage.error(error.value);
  } finally {
    if (currentSeq === requestSeq) {
      initialLoading.value = false;
      refreshing.value = false;
    }
  }
}

async function withdrawIntent(intent: PurchaseIntentView) {
  if (intent.status !== "PENDING" || intentActionId.value !== null) return;
  intentActionId.value = intent.id;
  try {
    const response = await cancelPurchaseIntent(intent.id);
    const index = intents.value.items.findIndex((item) => item.id === intent.id);
    if (index >= 0) intents.value.items[index] = response.data;
    ElMessage.success("购买意愿已撤回");
  } catch (cause) {
    ElMessage.error(cause instanceof ApiError ? cause.message : "撤回失败，请重试");
  } finally {
    intentActionId.value = null;
  }
}

function selectTab(next: MeTab) {
  if (tab.value === next) return;
  tab.value = next;
  if (next === "ai" || next === "tickets") return;
  void loadContent(1);
}

function selectFavoriteType(next: FavoriteTargetType) {
  if (favoriteType.value === next) return;
  favoriteType.value = next;
  void loadContent(1);
}

function openProfileDialog() {
  if (!profile.value) return;
  profileForm.nickname = profile.value.nickname;
  profileForm.avatarUrl = profile.value.avatarUrl ?? "";
  profileForm.bio = profile.value.bio ?? "";
  profileForm.techDirection = profile.value.techDirection ?? "";
  profileDialog.value = true;
}

async function saveProfile() {
  const nickname = profileForm.nickname.trim();
  const avatarUrl = normalizeAvatarUrl(profileForm.avatarUrl);
  const bio = profileForm.bio.trim();
  if (!nickname || nickname.length > 64) {
    ElMessage.warning("昵称不能为空且最多 64 个字符");
    return;
  }
  if (avatarUrl === null) {
    ElMessage.warning("头像必须使用站内媒体地址");
    return;
  }
  if (bio.length > 200) {
    ElMessage.warning("个人简介最多 200 个字符");
    return;
  }
  profileSaving.value = true;
  try {
    profile.value = (
      await updateMyProfile({
        nickname,
        avatarUrl,
        bio,
        techDirection: profileForm.techDirection,
      })
    ).data;
    profileDialog.value = false;
    ElMessage.success("资料已更新");
  } catch (cause) {
    ElMessage.error(cause instanceof ApiError ? cause.message : "资料更新失败，请重试");
  } finally {
    profileSaving.value = false;
  }
}

async function uploadAvatar(event: Event) {
  const file = (event.target as HTMLInputElement).files?.[0];
  if (!file) return;
  avatarUploading.value = true;
  try {
    profileForm.avatarUrl = (await uploadMedia(file, "avatar")).data.url;
    ElMessage.success("头像已上传，保存资料后生效");
  } catch (cause) {
    ElMessage.error(cause instanceof ApiError ? cause.message : "头像上传失败，请重试");
  } finally {
    avatarUploading.value = false;
    (event.target as HTMLInputElement).value = "";
  }
}

function openEmailDialog() {
  emailForm.newEmail = profile.value?.email ?? "";
  emailForm.password = "";
  emailForm.code = "";
  emailDialog.value = true;
}

function clearEmailForm() {
  emailForm.newEmail = "";
  emailForm.password = "";
  emailForm.code = "";
}

async function closeEmailDialog(done?: (cancel?: boolean) => void) {
  emailForm.password = "";
  emailForm.code = "";
  await nextTick();
  if (done) done();
  else emailDialog.value = false;
}

async function sendEmailCode() {
  const newEmail = emailForm.newEmail.trim();
  if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(newEmail)) {
    ElMessage.warning("请输入合法的新邮箱地址");
    return;
  }
  if (!emailForm.password) {
    ElMessage.warning("请输入当前密码");
    return;
  }
  if (isEmailCoolingDown()) return;
  emailCodeSending.value = true;
  try {
    await sendChangeEmailCode(newEmail, emailForm.password);
    startEmailCountdown();
    ElMessage.success("验证码已发送，请查看开发环境日志");
  } catch (cause) {
    ElMessage.error(cause instanceof ApiError ? cause.message : "验证码发送失败，请重试");
  } finally {
    emailCodeSending.value = false;
  }
}

async function saveEmail() {
  const newEmail = emailForm.newEmail.trim();
  if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(newEmail)) {
    ElMessage.warning("请输入合法的新邮箱地址");
    return;
  }
  if (!emailForm.password || !/^\d{6}$/.test(emailForm.code)) {
    ElMessage.warning("请输入当前密码和 6 位验证码");
    return;
  }
  emailSaving.value = true;
  try {
    await changeMyEmail({ newEmail, password: emailForm.password, code: emailForm.code });
    await closeEmailDialog();
    ElMessage.success("邮箱已更新，其他设备需重新登录");
    auth.clear();
    await router.push("/login");
  } catch (cause) {
    ElMessage.error(cause instanceof ApiError ? cause.message : "邮箱更新失败，请重试");
  } finally {
    emailSaving.value = false;
  }
}

function openPasswordDialog() {
  passwordForm.oldPassword = "";
  passwordForm.newPassword = "";
  passwordForm.confirmPassword = "";
  passwordDialog.value = true;
}

function clearPasswordForm() {
  passwordForm.oldPassword = "";
  passwordForm.newPassword = "";
  passwordForm.confirmPassword = "";
}

async function closePasswordDialog(done?: (cancel?: boolean) => void) {
  passwordForm.oldPassword = "";
  passwordForm.newPassword = "";
  passwordForm.confirmPassword = "";
  await nextTick();
  if (done) done();
  else passwordDialog.value = false;
}

async function savePassword() {
  if (!passwordForm.oldPassword) {
    ElMessage.warning("请输入旧密码");
    return;
  }
  if (!/^(?=.*[A-Za-z])(?=.*\d).{8,64}$/.test(passwordForm.newPassword)) {
    ElMessage.warning("新密码需为 8–64 位且同时包含字母和数字");
    return;
  }
  if (passwordForm.newPassword !== passwordForm.confirmPassword) {
    ElMessage.warning("两次输入的新密码不一致");
    return;
  }
  passwordSaving.value = true;
  try {
    await changePassword({
      oldPassword: passwordForm.oldPassword,
      newPassword: passwordForm.newPassword,
    });
    await closePasswordDialog();
    ElMessage.success("密码已修改，请重新登录");
    auth.clear();
    await router.push("/login");
  } catch (cause) {
    ElMessage.error(cause instanceof ApiError ? cause.message : "密码修改失败，请重试");
  } finally {
    passwordSaving.value = false;
  }
}

async function signOut() {
  try {
    await ElMessageBox.confirm(
      "退出后需要重新登录才能继续访问个人中心，确定要退出吗？",
      "退出登录",
      {
        type: "warning",
        confirmButtonText: "退出登录",
        cancelButtonText: "取消",
        distinguishCancelAndClose: true,
      },
    );
  } catch {
    return;
  }

  try {
    await auth.signOut();
    await router.replace("/login");
  } catch (cause) {
    ElMessage.error(cause instanceof ApiError ? cause.message : "退出登录失败，请重试");
  }
}

function openDetail(type: "POST" | "ARTICLE", id: number) {
  void router.push(type === "POST" ? `/posts/${id}` : `/articles/${id}`);
}

function favoritePath(item: FavoriteItemView) {
  if (item.targetType === "PRODUCT") return `/products/${item.targetId}`;
  if (item.targetType === "POST") return `/posts/${item.targetId}`;
  return `/articles/${item.targetId}`;
}

function removeFavorite(item: FavoriteItemView, active: boolean) {
  if (active) return;
  favorites.value = {
    ...favorites.value,
    items: favorites.value.items.filter((current) => current.favoriteId !== item.favoriteId),
    total: Math.max(0, favorites.value.total - 1),
  };
  if (stats.value)
    stats.value = { ...stats.value, favoriteCount: Math.max(0, stats.value.favoriteCount - 1) };
}

function retryContent() {
  void loadContent(activePage.value);
}

onMounted(() => {
  if (mustChangePassword.value) {
    ElMessage.warning("首次登录需先修改密码");
    openPasswordDialog();
    return;
  }
  void Promise.all([loadProfile(), loadStats(), loadContent()]);
});
</script>

<template>
  <main class="me-page">
    <SiteHeader bordered />
    <section class="me-shell">
      <div class="me-heading">
        <div>
          <p class="kicker">YOUR WORKSPACE</p>
          <h1>我的</h1>
          <p>管理你的资料、内容和在机域留下的每一次互动。</p>
        </div>
        <div class="heading-actions">
          <el-button v-if="!mustChangePassword" @click="openProfileDialog">编辑资料</el-button>
          <el-button v-if="!mustChangePassword" @click="openEmailDialog">修改邮箱</el-button>
          <el-button type="primary" @click="openPasswordDialog">修改密码</el-button>
          <el-button class="logout-button" @click="signOut">退出登录</el-button>
        </div>
      </div>

      <section v-if="mustChangePassword" class="security-gate">
        <p class="kicker">ACCOUNT SECURITY</p>
        <h2>首次登录需修改密码</h2>
        <p>完成正式改密流程后，当前会话会退出，请使用新密码重新登录。</p>
        <el-button type="primary" @click="openPasswordDialog">打开修改密码</el-button>
      </section>
      <div
        v-if="!mustChangePassword && profileLoading"
        class="profile-skeleton"
        aria-label="个人资料加载中"
      >
        <div class="skeleton-avatar" />
        <div class="skeleton-copy" />
        <div class="skeleton-copy short" />
      </div>
      <div v-else-if="!mustChangePassword && profileError" class="state-card">
        <h2>{{ profileError }}</h2>
        <p>个人资料未使用本地假数据替代。</p>
        <el-button type="primary" @click="loadProfile">重新加载资料</el-button>
      </div>
      <section v-else-if="!mustChangePassword && profile" class="profile-panel">
        <div class="profile-identity">
          <img
            v-if="avatarSrc"
            class="avatar"
            :src="avatarSrc"
            :alt="profile.nickname"
            @error="avatarFailed = true"
          />
          <span v-else class="avatar avatar-placeholder">{{ initialLetter }}</span>
          <div>
            <h2>{{ profile.nickname }}</h2>
            <p>@{{ profile.username }}</p>
            <span>加入于 {{ formatDate(profile.createdAt) }}</span>
          </div>
        </div>
        <p class="bio">{{ profile.bio || "还没有写个人简介。" }}</p>
        <p v-if="profile.techDirection" class="tech-direction">
          技术方向：{{ ARTICLE_CATEGORY_TEXT[profile.techDirection] }}
        </p>
        <p v-if="statsError" class="stats-error">
          {{ statsError }}
          <button type="button" @click="loadStats">重试统计</button>
        </p>
        <div class="stats-grid" aria-label="个人统计">
          <div>
            <strong>{{ statsLoading ? "—" : (stats?.postCount ?? 0) }}</strong
            ><span>我的动态</span>
          </div>
          <div>
            <strong>{{ statsLoading ? "—" : (stats?.articleCount ?? 0) }}</strong
            ><span>我的文章</span>
          </div>
          <div>
            <strong>{{ statsLoading ? "—" : (stats?.favoriteCount ?? 0) }}</strong
            ><span>我的收藏</span>
          </div>
          <div>
            <strong>{{ statsLoading ? "—" : (stats?.likeReceived ?? 0) }}</strong
            ><span>收到的赞</span>
          </div>
        </div>
      </section>

      <section v-if="!mustChangePassword" class="content-panel">
        <div class="content-tabs" role="tablist" aria-label="我的内容">
          <button
            v-for="item in tabs"
            :key="item.key"
            type="button"
            :class="{ active: tab === item.key }"
            role="tab"
            :aria-selected="tab === item.key"
            @click="selectTab(item.key)"
          >
            {{ item.label }}
          </button>
        </div>
        <div v-if="tab === 'favorites'" class="favorite-tabs" role="tablist" aria-label="收藏类型">
          <button
            v-for="item in favoriteTypes"
            :key="item.value"
            type="button"
            :class="{ active: favoriteType === item.value }"
            @click="selectFavoriteType(item.value)"
          >
            {{ item.label }}
          </button>
        </div>

        <MyAiSessions v-if="tab === 'ai'" />
        <MyServiceTickets v-else-if="tab === 'tickets'" />

        <div
          v-else
          class="content-results"
          :class="{ 'is-refreshing': refreshing }"
          :aria-busy="refreshing"
        >
          <div v-if="initialLoading" class="content-skeleton" aria-label="内容加载中">
            <div v-for="index in 4" :key="index" class="skeleton-row" />
          </div>
          <div v-else-if="error" class="state-card">
            <h2>{{ error }}</h2>
            <el-button type="primary" @click="retryContent">重新加载</el-button>
          </div>
          <div v-else-if="!activeItems.length" class="state-card">
            <h2>
              {{
                tab === "favorites"
                  ? "还没有收藏"
                  : tab === "intents"
                    ? "还没有购买意愿"
                    : tab === "comments"
                      ? "还没有评论"
                      : tab === "posts"
                        ? "还没有动态"
                        : "还没有文章"
              }}
            </h2>
            <p>
              {{
                tab === "favorites"
                  ? "看到喜欢的商品或技术内容，可以在这里集中查看。"
                  : tab === "intents"
                    ? "在商品详情页提交咨询或采购意向，后续可在这里跟进。"
                    : tab === "comments"
                      ? "参与动态或文章讨论后，你的评论会集中显示在这里。"
                      : "去技术社区留下你的第一条内容吧。"
              }}
            </p>
            <el-button
              v-if="tab === 'posts' || tab === 'articles' || tab === 'comments'"
              type="primary"
              @click="router.push('/community')"
              >去技术社区</el-button
            >
            <el-button v-else-if="tab === 'favorites'" type="primary" @click="router.push('/mall')"
              >去商城看看</el-button
            >
          </div>
          <div v-else-if="tab === 'posts'" class="content-list">
            <article
              v-for="post in posts.items"
              :key="post.id"
              class="content-row"
              @click="openDetail('POST', post.id)"
            >
              <div class="row-copy">
                <span class="type-label">{{ post.type }}</span>
                <h3>{{ post.text }}</h3>
                <p>{{ authorName(post.author) }} · {{ formatDate(post.createdAt) }}</p>
              </div>
              <ToggleActions
                target-type="POST"
                :target-id="post.id"
                :like="post.isLiked"
                :like-count="post.likeCount"
                :favorite="post.isFavorited"
                :favorite-count="post.favoriteCount"
                @click.stop
              />
              <span class="arrow">→</span>
            </article>
          </div>
          <div v-else-if="tab === 'articles'" class="content-list">
            <article
              v-for="article in articles.items"
              :key="article.id"
              class="content-row"
              @click="openDetail('ARTICLE', article.id)"
            >
              <div class="row-copy">
                <span class="type-label">{{ article.category }}</span>
                <h3>{{ article.title }}</h3>
                <p>{{ authorName(article.author) }} · {{ formatDate(article.createdAt) }}</p>
              </div>
              <ToggleActions
                target-type="ARTICLE"
                :target-id="article.id"
                :like="article.isLiked"
                :like-count="article.likeCount"
                :favorite="article.isFavorited"
                :favorite-count="article.favoriteCount"
                @click.stop
              />
              <span class="arrow">→</span>
            </article>
          </div>
          <div v-else-if="tab === 'intents'" class="content-list">
            <article
              v-for="intent in intents.items"
              :key="intent.id"
              class="content-row intent-row"
            >
              <div class="row-copy">
                <span class="type-label"
                  >{{ PURCHASE_INTENT_TYPE_TEXT[intent.type] }} ·
                  {{ PURCHASE_INTENT_STATUS_TEXT[intent.status] }}</span
                >
                <h3>{{ intent.productTitle }}</h3>
                <p>{{ intent.message }} · 提交于 {{ formatDate(intent.createdAt) }}</p>
              </div>
              <el-button
                v-if="intent.status === 'PENDING'"
                type="danger"
                link
                :loading="intentActionId === intent.id"
                @click="withdrawIntent(intent)"
                >撤回</el-button
              >
            </article>
          </div>
          <div v-else-if="tab === 'comments'" class="content-list">
            <article
              v-for="comment in comments.items"
              :key="comment.id"
              class="content-row comment-row"
            >
              <div class="row-copy">
                <span class="type-label">
                  {{ comment.targetType === "POST" ? "动态评论" : "文章评论" }}
                  <em v-if="comment.visibilityStatus === 'HIDDEN'">已隐藏</em>
                </span>
                <component
                  :is="comment.targetExists ? 'RouterLink' : 'span'"
                  class="comment-target"
                  :class="{ 'is-deleted': !comment.targetExists }"
                  :to="
                    comment.targetExists
                      ? comment.targetType === 'POST'
                        ? `/posts/${comment.targetId}`
                        : `/articles/${comment.targetId}`
                      : undefined
                  "
                >
                  {{ comment.targetExists ? comment.targetTitle : "目标已删除" }}
                </component>
                <p>{{ comment.content }} · 评论于 {{ formatDate(comment.createdAt) }}</p>
              </div>
            </article>
          </div>
          <div v-else class="content-list">
            <RouterLink
              v-for="item in favorites.items"
              :key="item.favoriteId"
              class="content-row favorite-row"
              :to="favoritePath(item)"
            >
              <div class="favorite-cover">
                <span>机域</span>
                <img
                  v-if="safeMediaUrl(item.coverUrl)"
                  :src="safeMediaUrl(item.coverUrl) || undefined"
                  :alt="item.title"
                  loading="lazy"
                  @error="($event.target as HTMLImageElement).hidden = true"
                />
              </div>
              <div class="row-copy">
                <span class="type-label">{{ item.targetType }}</span>
                <h3>{{ item.title }}</h3>
                <p>收藏于 {{ formatDate(item.favoritedAt) }}</p>
              </div>
              <ToggleActions
                :target-type="item.targetType"
                :target-id="item.targetId"
                :favorite="true"
                :favorite-count="0"
                :show-like="false"
                @click.stop.prevent
                @favorite-change="removeFavorite(item, $event)"
              />
              <span class="arrow">→</span>
            </RouterLink>
          </div>
          <el-pagination
            v-if="activeTotal > 12"
            class="pagination"
            background
            layout="prev, pager, next"
            :current-page="activePage"
            :page-size="12"
            :total="activeTotal"
            @current-change="loadContent"
          />
        </div>
      </section>
    </section>

    <el-dialog v-model="profileDialog" title="编辑资料" width="520px">
      <el-form label-position="top" @submit.prevent="saveProfile">
        <el-form-item label="昵称"
          ><el-input v-model="profileForm.nickname" maxlength="64" show-word-limit
        /></el-form-item>
        <el-form-item label="头像"
          ><input
            ref="avatarInput"
            hidden
            type="file"
            accept="image/*"
            @change="uploadAvatar"
          /><el-button native-type="button" :loading="avatarUploading" @click="avatarInput?.click()"
            >选择头像</el-button
          ><img
            v-if="avatarPreviewSrc"
            class="profile-avatar-preview"
            :src="avatarPreviewSrc"
            alt="头像预览"
            loading="lazy"
          /><span v-else-if="profileForm.avatarUrl" class="profile-avatar-preview-fallback"
            >头像预览不可用</span
          ></el-form-item
        >
        <el-form-item label="个人简介"
          ><el-input
            v-model="profileForm.bio"
            type="textarea"
            :rows="4"
            maxlength="200"
            show-word-limit
        /></el-form-item>
        <el-form-item label="技术方向">
          <el-select
            v-model="profileForm.techDirection"
            clearable
            placeholder="选择你的技术方向"
            aria-label="技术方向"
          >
            <el-option
              v-for="(label, value) in ARTICLE_CATEGORY_TEXT"
              :key="value"
              :label="label"
              :value="value"
            />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer
        ><el-button @click="profileDialog = false">取消</el-button
        ><el-button type="primary" :loading="profileSaving" @click="saveProfile"
          >保存资料</el-button
        ></template
      >
    </el-dialog>

    <el-dialog
      v-model="passwordDialog"
      title="修改密码"
      width="520px"
      :before-close="closePasswordDialog"
      @closed="clearPasswordForm"
    >
      <el-form label-position="top" autocomplete="off">
        <el-form-item label="旧密码"
          ><el-input
            v-model="passwordForm.oldPassword"
            type="password"
            show-password
            autocomplete="off"
        /></el-form-item>
        <el-form-item label="新密码"
          ><el-input
            v-model="passwordForm.newPassword"
            type="password"
            show-password
            autocomplete="new-password"
            placeholder="8–64 位，含字母和数字"
        /></el-form-item>
        <el-form-item label="确认新密码"
          ><el-input
            v-model="passwordForm.confirmPassword"
            type="password"
            show-password
            autocomplete="new-password"
        /></el-form-item>
      </el-form>
      <p class="dialog-note">修改成功后将清除当前会话，并返回登录页重新登录。</p>
      <template #footer
        ><el-button @click="closePasswordDialog()">取消</el-button
        ><el-button type="primary" :loading="passwordSaving" @click="savePassword"
          >确认修改</el-button
        ></template
      >
    </el-dialog>

    <el-dialog
      v-model="emailDialog"
      title="修改邮箱"
      width="520px"
      :before-close="closeEmailDialog"
      @closed="clearEmailForm"
    >
      <el-form label-position="top" autocomplete="off" @submit.prevent="saveEmail">
        <el-form-item label="新邮箱">
          <el-input v-model="emailForm.newEmail" type="text" inputmode="email" autocomplete="off" />
        </el-form-item>
        <el-form-item label="当前密码">
          <el-input v-model="emailForm.password" type="password" show-password autocomplete="off" />
        </el-form-item>
        <el-form-item label="验证码">
          <div class="code-row">
            <el-input v-model="emailForm.code" maxlength="6" inputmode="numeric" />
            <el-button
              :loading="emailCodeSending"
              :disabled="emailCountdown > 0"
              @click="sendEmailCode"
            >
              {{ emailCountdown > 0 ? `${emailCountdown}s 后重发` : "发送验证码" }}
            </el-button>
          </div>
        </el-form-item>
      </el-form>
      <p class="dialog-note">验证码会发送到新邮箱；成功后其他设备需重新登录。</p>
      <template #footer>
        <el-button @click="closeEmailDialog()">取消</el-button>
        <el-button type="primary" :loading="emailSaving" @click="saveEmail">确认修改</el-button>
      </template>
    </el-dialog>
  </main>
</template>

<style scoped>
.me-page {
  min-height: 100vh;
  background: var(--jiyu-color-bg);
  color: var(--jiyu-color-ink);
}
.me-shell {
  width: min(calc(100% - 2 * var(--jiyu-space-lg)), 1120px);
  margin: 0 auto;
  padding: var(--jiyu-space-section) 0;
}
.me-heading {
  display: flex;
  align-items: end;
  justify-content: space-between;
  gap: var(--jiyu-space-lg);
  margin-bottom: var(--jiyu-space-xl);
}
.kicker {
  margin: 0;
  color: var(--jiyu-color-primary);
  font-size: var(--jiyu-font-label);
  font-weight: var(--jiyu-font-weight-headline);
  letter-spacing: var(--jiyu-letter-label);
}
h1 {
  margin: var(--jiyu-space-sm) 0;
  color: var(--jiyu-color-primary-deep);
  font-size: var(--jiyu-font-display);
  line-height: var(--jiyu-line-display);
}
.me-heading p:last-child {
  margin: 0;
  color: var(--jiyu-color-muted);
}
.heading-actions {
  display: flex;
  gap: var(--jiyu-space-sm);
  flex-wrap: wrap;
}
.logout-button {
  color: var(--jiyu-color-danger);
  border-color: color-mix(in srgb, var(--jiyu-color-danger) 35%, var(--jiyu-color-border));
  background: color-mix(in srgb, var(--jiyu-color-danger) 4%, var(--jiyu-color-surface));
}
.logout-button:hover,
.logout-button:focus-visible {
  color: var(--jiyu-color-danger);
  border-color: var(--jiyu-color-danger);
  background: color-mix(in srgb, var(--jiyu-color-danger) 10%, var(--jiyu-color-surface));
}
.security-gate,
.profile-panel,
.content-panel,
.profile-skeleton {
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-lg);
  background: var(--jiyu-color-surface);
  box-shadow: 0 18px 50px rgb(23 50 77 / 5%);
}
.security-gate {
  display: grid;
  justify-items: start;
  gap: var(--jiyu-space-md);
  margin-bottom: var(--jiyu-space-xl);
  padding: var(--jiyu-space-xl);
}
.security-gate h2 {
  margin: 0;
  color: var(--jiyu-color-primary-deep);
}
.security-gate p:not(.kicker) {
  margin: 0;
  color: var(--jiyu-color-muted);
}
.profile-panel {
  display: grid;
  grid-template-columns: minmax(250px, 0.8fr) minmax(220px, 1fr) minmax(360px, 1.2fr);
  align-items: center;
  gap: var(--jiyu-space-xl);
  padding: var(--jiyu-space-xl);
}
.profile-identity {
  display: flex;
  align-items: center;
  gap: var(--jiyu-space-md);
}
.avatar {
  width: 72px;
  height: 72px;
  flex: 0 0 72px;
  border-radius: 50%;
  object-fit: cover;
}
.avatar-placeholder {
  display: grid;
  place-items: center;
  color: var(--jiyu-color-primary-deep);
  background: var(--jiyu-color-surface-soft);
  font-size: 28px;
  font-weight: var(--jiyu-font-weight-headline);
}
.profile-identity h2 {
  margin: 0;
  color: var(--jiyu-color-primary-deep);
  font-size: var(--jiyu-font-headline);
}
.profile-identity p,
.profile-identity span,
.bio {
  margin: var(--jiyu-space-xs) 0 0;
  color: var(--jiyu-color-muted);
}
.profile-identity span {
  font-size: var(--jiyu-font-label);
}
.bio {
  max-width: 32ch;
  overflow-wrap: anywhere;
}
.tech-direction {
  margin: var(--jiyu-space-sm) 0 0;
  color: var(--jiyu-color-primary-deep);
  font-size: var(--jiyu-font-label);
}
.stats-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: var(--jiyu-space-sm);
}
.stats-grid div {
  display: grid;
  gap: var(--jiyu-space-xs);
  padding-left: var(--jiyu-space-md);
  border-left: 1px solid var(--jiyu-color-border);
}
.stats-grid strong {
  color: var(--jiyu-color-primary-deep);
  font-size: var(--jiyu-font-headline);
}
.stats-grid span {
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
}
.content-panel {
  margin-top: var(--jiyu-space-xl);
  padding: var(--jiyu-space-xl);
}
.content-tabs,
.favorite-tabs {
  display: flex;
  gap: var(--jiyu-space-lg);
  border-bottom: 1px solid var(--jiyu-color-border);
}
.content-tabs button,
.favorite-tabs button {
  position: relative;
  padding: 0 0 var(--jiyu-space-sm);
  border: 0;
  color: var(--jiyu-color-muted);
  background: transparent;
  cursor: pointer;
  font: inherit;
}
.content-tabs button.active,
.favorite-tabs button.active {
  color: var(--jiyu-color-primary-deep);
  font-weight: var(--jiyu-font-weight-title);
}
.content-tabs button.active::after,
.favorite-tabs button.active::after {
  position: absolute;
  right: 0;
  bottom: -1px;
  left: 0;
  height: 2px;
  background: var(--jiyu-color-primary);
  content: "";
}
.favorite-tabs {
  gap: var(--jiyu-space-md);
  margin-top: var(--jiyu-space-lg);
  border-bottom: 0;
}
.favorite-tabs button {
  padding: var(--jiyu-space-xs) var(--jiyu-space-sm);
  border-radius: var(--jiyu-radius-pill);
}
.favorite-tabs button.active {
  background: var(--jiyu-color-surface-soft);
}
.favorite-tabs button.active::after {
  display: none;
}
.content-results {
  position: relative;
  min-height: 500px;
  padding-top: var(--jiyu-space-xl);
}
.content-results.is-refreshing::after {
  position: absolute;
  inset: var(--jiyu-space-xl) 0 0;
  z-index: 1;
  background: color-mix(in srgb, var(--jiyu-color-surface) 58%, transparent);
  content: "";
  cursor: wait;
}
.content-results.is-refreshing > * {
  opacity: 0.58;
  pointer-events: none;
}
.content-skeleton {
  display: grid;
  gap: var(--jiyu-space-sm);
  min-height: 460px;
}
.skeleton-row {
  min-height: 92px;
  border-radius: var(--jiyu-radius-md);
  background: var(--jiyu-color-surface-soft);
}
.content-list {
  display: grid;
  gap: var(--jiyu-space-sm);
}
.content-row {
  display: flex;
  align-items: center;
  gap: var(--jiyu-space-lg);
  min-height: 92px;
  padding: var(--jiyu-space-md) var(--jiyu-space-lg);
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-md);
  color: inherit;
  background: var(--jiyu-color-surface);
  cursor: pointer;
  text-decoration: none;
  transition:
    border-color 160ms ease,
    transform 160ms ease;
}
.content-row:hover {
  border-color: var(--jiyu-color-primary);
  transform: translateY(-1px);
}
.row-copy {
  min-width: 0;
  flex: 1;
}
.row-copy h3 {
  overflow: hidden;
  margin: var(--jiyu-space-xs) 0;
  color: var(--jiyu-color-primary-deep);
  text-overflow: ellipsis;
  white-space: nowrap;
}
.row-copy p {
  overflow: hidden;
  margin: 0;
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
  text-overflow: ellipsis;
  white-space: nowrap;
}
.type-label {
  color: var(--jiyu-color-primary);
  font-size: var(--jiyu-font-label);
  font-weight: var(--jiyu-font-weight-title);
}
.stats-error {
  grid-column: 1 / -1;
  margin: 0;
  color: var(--jiyu-color-danger);
  font-size: var(--jiyu-font-label);
}
.stats-error button {
  padding: 0;
  border: 0;
  color: var(--jiyu-color-primary);
  background: transparent;
  cursor: pointer;
  font: inherit;
  text-decoration: underline;
}
.favorite-cover {
  position: relative;
  display: grid;
  width: 92px;
  height: 68px;
  flex: 0 0 92px;
  place-items: center;
  overflow: hidden;
  border-radius: var(--jiyu-radius-sm);
  color: var(--jiyu-color-primary);
  background: var(--jiyu-color-surface-soft);
}
.code-row {
  display: grid;
  grid-template-columns: 1fr auto;
  gap: var(--jiyu-space-sm);
}
.comment-target {
  color: var(--jiyu-color-primary-deep);
  font-weight: var(--jiyu-font-weight-title);
  text-decoration: none;
}
.comment-target:hover {
  text-decoration: underline;
}
.comment-target.is-deleted {
  color: var(--jiyu-color-muted);
}
.type-label em {
  margin-left: var(--jiyu-space-xs);
  color: var(--jiyu-color-danger);
  font-style: normal;
}
@media (max-width: 680px) {
  .code-row {
    grid-template-columns: 1fr;
  }
}
.favorite-cover img {
  position: absolute;
  inset: 0;
  z-index: 1;
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.arrow {
  color: var(--jiyu-color-primary);
  font-size: var(--jiyu-font-headline);
}
.pagination {
  justify-content: center;
  margin-top: var(--jiyu-space-xl);
}
.state-card {
  display: grid;
  min-height: 420px;
  place-content: center;
  justify-items: center;
  padding: var(--jiyu-space-xl);
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-md);
  text-align: center;
}
.state-card h2 {
  color: var(--jiyu-color-primary-deep);
}
.state-card p,
.dialog-note {
  color: var(--jiyu-color-muted);
}
.profile-skeleton {
  display: flex;
  align-items: center;
  gap: var(--jiyu-space-md);
  min-height: 150px;
  padding: var(--jiyu-space-xl);
}
.skeleton-avatar {
  width: 72px;
  height: 72px;
  border-radius: 50%;
  background: var(--jiyu-color-surface-soft);
}
.skeleton-copy {
  width: 220px;
  height: 16px;
  border-radius: var(--jiyu-radius-xs);
  background: var(--jiyu-color-surface-soft);
}
.skeleton-copy.short {
  width: 140px;
}
.dialog-note {
  margin: 0;
  font-size: var(--jiyu-font-label);
}
.profile-avatar-preview {
  display: block;
  width: 72px;
  height: 72px;
  margin-left: var(--jiyu-space-sm);
  border-radius: 50%;
  object-fit: cover;
  border: 1px solid var(--jiyu-color-border);
}
@media (max-width: 900px) {
  .profile-panel {
    grid-template-columns: 1fr 1fr;
  }
  .bio {
    max-width: none;
  }
  .stats-grid {
    grid-column: 1 / -1;
  }
}
@media (max-width: 640px) {
  .me-shell {
    padding-top: var(--jiyu-space-xl);
  }
  .me-heading {
    align-items: start;
    flex-direction: column;
  }
  .profile-panel {
    grid-template-columns: 1fr;
    padding: var(--jiyu-space-lg);
  }
  .stats-grid {
    grid-column: auto;
  }
  .content-panel {
    padding: var(--jiyu-space-lg);
  }
  .content-tabs {
    gap: var(--jiyu-space-md);
    justify-content: space-between;
  }
  .content-row {
    gap: var(--jiyu-space-sm);
    padding: var(--jiyu-space-sm);
  }
  .content-row .toggle-actions {
    display: none;
  }
  .favorite-cover {
    width: 64px;
    height: 52px;
    flex-basis: 64px;
  }
  .arrow {
    font-size: var(--jiyu-font-title);
  }
}
</style>
