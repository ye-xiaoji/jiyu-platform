<script setup lang="ts">
import { reactive, ref } from "vue";
import { ElMessage } from "element-plus";
import { ApiError } from "@jiyu/api-client";
import { useRouter } from "vue-router";
import { useAuthStore } from "../auth";

const auth = useAuthStore();
const router = useRouter();
const mode = ref<"login" | "register" | "verify">("login");
const loading = ref(false);
const form = reactive({
  identifier: "",
  password: "",
  email: "",
  username: "",
  nickname: "",
  code: "",
});
function showError(error: unknown) {
  ElMessage.error(error instanceof ApiError ? error.message : "请求失败，请稍后重试");
}

async function submit() {
  loading.value = true;
  try {
    if (mode.value === "login") {
      await auth.signIn(form.identifier, form.password);
      ElMessage.success("登录成功");
      await router.push("/");
    } else if (mode.value === "register") {
      await auth.signUp({
        email: form.email,
        username: form.username,
        password: form.password,
        nickname: form.nickname || undefined,
      });
      mode.value = "verify";
      ElMessage.success("验证码已发送，请查看开发环境日志");
    } else {
      await auth.verify(form.email, form.code);
      mode.value = "login";
      form.identifier = form.email;
      ElMessage.success("邮箱验证成功，请登录");
    }
  } catch (error) {
    showError(error);
  } finally {
    loading.value = false;
  }
}

async function resend() {
  try {
    await auth.resend(form.email);
    ElMessage.success("验证码已重新发送");
  } catch (error) {
    showError(error);
  }
}
</script>

<template>
  <main class="auth-page">
    <header class="site-header">
      <button class="brand" type="button" @click="router.push('/')">
        <span class="brand-mark">R</span>
        <span class="brand-copy"
          ><strong>机域</strong><small>ROBOTICS &amp; AI COMMUNITY</small></span
        >
      </button>
      <nav class="site-nav" aria-label="主导航">
        <span>首页</span><span>商城</span><span>技术社区</span><span>AI 助手</span>
      </nav>
      <div class="site-actions">
        <span class="search-box">⌕&nbsp; 搜索机器人或技术内容</span>
        <span class="cart-mark">▱<b>2</b></span>
        <span class="header-login">登录 / 注册</span>
      </div>
    </header>
    <button class="back-home" type="button" @click="router.push('/')">← 返回首页</button>
    <section class="auth-card" aria-labelledby="auth-title">
      <div class="card-brand"><span class="brand-mark">R</span><strong>机域</strong></div>
      <p class="kicker">WELCOME TO ROBOSPHERE</p>
      <h1 id="auth-title">
        {{
          mode === "login"
            ? "回到你的机器人工作台"
            : mode === "register"
              ? "创建你的机域账号"
              : "确认邮箱，完成启用"
        }}
      </h1>
      <p class="auth-copy">
        {{
          mode === "login"
            ? "登录后可以发布动态、收藏内容并使用 AI 助手。"
            : mode === "register"
              ? "注册后即可参与机器人技术交流。"
              : "输入邮箱验证码，完成账号启用。"
        }}
      </p>
      <div v-if="mode !== 'verify'" class="mode-tabs">
        <button :class="{ active: mode === 'login' }" type="button" @click="mode = 'login'">
          账号登录
        </button>
        <button :class="{ active: mode === 'register' }" type="button" @click="mode = 'register'">
          邮箱注册
        </button>
      </div>
      <el-form @submit.prevent="submit">
        <template v-if="mode === 'login'">
          <el-form-item label="用户名或邮箱"
            ><el-input
              v-model="form.identifier"
              autocomplete="username"
              placeholder="例如 alice 或 alice@example.com"
          /></el-form-item>
          <el-form-item label="密码"
            ><el-input
              v-model="form.password"
              type="password"
              show-password
              autocomplete="current-password"
          /></el-form-item>
          <el-button class="primary-action" native-type="submit" :loading="loading"
            >登录机域 <span>→</span></el-button
          >
        </template>
        <template v-else-if="mode === 'register'">
          <el-form-item label="邮箱"
            ><el-input
              v-model="form.email"
              type="email"
              autocomplete="email"
              placeholder="你常用的邮箱"
          /></el-form-item>
          <el-form-item label="用户名"
            ><el-input
              v-model="form.username"
              autocomplete="username"
              placeholder="3–20 位字母、数字或下划线"
          /></el-form-item>
          <el-form-item label="密码"
            ><el-input
              v-model="form.password"
              type="password"
              show-password
              autocomplete="new-password"
              placeholder="至少 8 位，含字母和数字"
          /></el-form-item>
          <el-form-item label="昵称（可选）"><el-input v-model="form.nickname" /></el-form-item>
          <el-button class="primary-action" native-type="submit" :loading="loading"
            >注册并验证邮箱 <span>→</span></el-button
          >
          <button class="text-action" type="button" @click="mode = 'login'">
            已有账号？返回登录
          </button>
        </template>
        <template v-else>
          <el-form-item label="注册邮箱"
            ><el-input v-model="form.email" type="email"
          /></el-form-item>
          <el-form-item label="6 位验证码"
            ><el-input v-model="form.code" maxlength="6" inputmode="numeric"
          /></el-form-item>
          <el-button class="primary-action" native-type="submit" :loading="loading"
            >验证邮箱</el-button
          >
          <div class="action-row">
            <button class="text-action" type="button" @click="resend">重新发送</button
            ><button class="text-action" type="button" @click="mode = 'login'">返回登录</button>
          </div>
        </template>
      </el-form>
      <p class="auth-note">演示原型：不发送真实邮件，不保存真实账号。</p>
    </section>
  </main>
</template>

<style scoped>
.auth-page {
  min-height: 100vh;
  background: var(--jiyu-color-bg);
  color: var(--jiyu-color-ink);
}
.site-header {
  display: flex;
  align-items: center;
  gap: var(--jiyu-space-xl);
  max-width: 1200px;
  min-height: 76px;
  margin: 0 auto;
  padding: var(--jiyu-space-md) var(--jiyu-space-lg);
}
.brand,
.card-brand {
  display: inline-flex;
  align-items: center;
  gap: var(--jiyu-space-sm);
  color: var(--jiyu-color-primary-deep);
}
.brand {
  border: 0;
  background: transparent;
  cursor: pointer;
  text-align: left;
}
.brand-mark {
  display: flex;
  width: 42px;
  height: 42px;
  align-items: center;
  justify-content: center;
  border: 1px solid var(--jiyu-color-primary);
  border-radius: var(--jiyu-radius-sm);
  color: var(--jiyu-color-primary-deep);
  font-family: Georgia, serif;
  font-size: var(--jiyu-font-headline);
  font-weight: var(--jiyu-font-weight-title);
  transform: rotate(-7deg);
}
.brand-copy {
  display: grid;
  gap: 2px;
}
.brand-copy strong,
.card-brand strong {
  font-size: var(--jiyu-font-title);
  font-weight: var(--jiyu-font-weight-title);
}
.brand-copy small {
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
  letter-spacing: var(--jiyu-letter-label);
}
.site-nav {
  display: flex;
  gap: var(--jiyu-space-lg);
  margin-left: var(--jiyu-space-xl);
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-title);
}
.site-actions {
  display: flex;
  align-items: center;
  gap: var(--jiyu-space-md);
  margin-left: auto;
  color: var(--jiyu-color-primary-deep);
}
.search-box {
  width: 256px;
  padding: var(--jiyu-space-sm) var(--jiyu-space-md);
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-sm);
  color: var(--jiyu-color-muted);
  background: var(--jiyu-color-surface);
}
.cart-mark {
  position: relative;
  font-size: var(--jiyu-font-headline);
}
.cart-mark b {
  position: absolute;
  top: -4px;
  right: -8px;
  display: grid;
  width: 18px;
  height: 18px;
  place-items: center;
  border-radius: 50%;
  color: var(--jiyu-color-surface);
  background: var(--jiyu-color-primary);
  font-size: var(--jiyu-font-label);
}
.header-login {
  padding: var(--jiyu-space-sm) var(--jiyu-space-md);
  border-radius: var(--jiyu-radius-sm);
  color: var(--jiyu-color-surface);
  background: var(--jiyu-color-primary-deep);
  font-weight: var(--jiyu-font-weight-title);
}
.back-home {
  display: block;
  max-width: 1200px;
  margin: var(--jiyu-space-xl) auto 0;
  padding: var(--jiyu-space-sm) var(--jiyu-space-md);
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-sm);
  color: var(--jiyu-color-primary);
  background: var(--jiyu-color-surface);
  cursor: pointer;
}
.auth-card {
  width: min(calc(100% - 2 * var(--jiyu-space-lg)), 540px);
  margin: var(--jiyu-space-lg) auto var(--jiyu-space-section);
  padding: var(--jiyu-space-xl);
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-lg);
  background: var(--jiyu-color-surface);
}
.card-brand {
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
  margin: var(--jiyu-space-md) 0 var(--jiyu-space-sm);
  color: var(--jiyu-color-primary-deep);
  font-size: var(--jiyu-font-headline);
  line-height: var(--jiyu-line-headline);
  letter-spacing: var(--jiyu-letter-headline);
}
.auth-copy {
  margin: 0 0 var(--jiyu-space-lg);
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-body);
}
.mode-tabs {
  display: flex;
  gap: var(--jiyu-space-lg);
  margin-bottom: var(--jiyu-space-lg);
  border-bottom: 1px solid var(--jiyu-color-border);
}
.mode-tabs button {
  position: relative;
  padding: 0 0 var(--jiyu-space-sm);
  border: 0;
  color: var(--jiyu-color-muted);
  background: transparent;
  cursor: pointer;
  font: inherit;
}
.mode-tabs button.active {
  color: var(--jiyu-color-primary-deep);
  font-weight: var(--jiyu-font-weight-title);
}
.mode-tabs button.active::after {
  position: absolute;
  right: 0;
  bottom: -1px;
  left: 0;
  height: 2px;
  background: var(--jiyu-color-primary);
  content: "";
}
.auth-note {
  margin: var(--jiyu-space-lg) 0 0;
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
  text-align: center;
}
:deep(.el-form-item__label) {
  color: var(--jiyu-color-muted);
  font-weight: 600;
}
:deep(.el-input__wrapper) {
  min-height: var(--jiyu-input-height);
  border-radius: var(--jiyu-radius-sm);
  box-shadow: 0 0 0 1px var(--jiyu-color-border-strong) inset;
}
:deep(.el-input__wrapper.is-focus) {
  box-shadow:
    0 0 0 2px var(--jiyu-color-primary) inset,
    var(--jiyu-focus-ring);
}
.primary-action {
  width: 100%;
  height: var(--jiyu-control-height);
  margin-top: var(--jiyu-space-sm);
  border: 0;
  border-radius: var(--jiyu-radius-sm);
  background: var(--jiyu-color-primary);
  color: var(--jiyu-color-surface);
  font-weight: var(--jiyu-font-weight-title);
}
.primary-action span {
  margin-left: var(--jiyu-space-sm);
}
.primary-action:hover {
  background: var(--jiyu-color-primary-hover);
}
.text-action {
  border: 0;
  background: transparent;
  color: var(--jiyu-color-primary);
  cursor: pointer;
  font: inherit;
  font-size: var(--jiyu-font-body);
}
.text-action:hover {
  color: var(--jiyu-color-primary-deep);
  text-decoration: underline;
}
.action-row {
  display: flex;
  justify-content: space-between;
  margin-top: var(--jiyu-space-lg);
}
@media (max-width: 780px) {
  .site-header {
    padding-inline: var(--jiyu-space-md);
  }
  .site-nav,
  .site-actions {
    display: none;
  }
  .back-home {
    margin-inline: var(--jiyu-space-md);
  }
  .auth-card {
    padding: var(--jiyu-space-lg);
  }
}
</style>
