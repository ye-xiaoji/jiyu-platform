<script setup lang="ts">
import { nextTick, reactive, ref } from "vue";
import type { FormInstance, FormRules } from "element-plus";
import { ElMessage } from "element-plus";
import { ApiError } from "@jiyu/api-client";
import { useRouter } from "vue-router";
import { useAuthStore } from "../../stores/auth";
import SiteHeader from "../../components/SiteHeader.vue";
import { useResendCountdown } from "../../composables/useResendCountdown";

const auth = useAuthStore();
const router = useRouter();
const mode = ref<"login" | "register" | "verify">("login");
const loading = ref(false);
const formRef = ref<FormInstance>();
const { remaining: resendCountdown, start: startCountdown, isCoolingDown } = useResendCountdown();
const form = reactive({
  identifier: "",
  password: "",
  email: "",
  username: "",
  nickname: "",
  code: "",
});

const rules: FormRules = {
  identifier: [{ required: true, message: "请输入用户名或邮箱", trigger: "blur" }],
  email: [
    { required: true, message: "请输入邮箱", trigger: "blur" },
    { type: "email", message: "请输入合法邮箱地址", trigger: ["blur", "change"] },
    { max: 128, message: "邮箱长度不能超过 128 位", trigger: "blur" },
  ],
  username: [
    { required: true, message: "请输入用户名", trigger: "blur" },
    {
      pattern: /^[A-Za-z][A-Za-z0-9_]{2,19}$/,
      message: "用户名需为 3–20 位字母、数字或下划线，且以字母开头",
      trigger: ["blur", "change"],
    },
  ],
  password: [
    { required: true, message: "请输入密码", trigger: "blur" },
    {
      pattern: /^(?=.*[A-Za-z])(?=.*\d).{8,64}$/,
      message: "密码需为 8–64 位，且至少包含一个字母和一个数字",
      trigger: ["blur", "change"],
    },
  ],
  code: [
    { required: true, message: "请输入验证码", trigger: "blur" },
    { pattern: /^\d{6}$/, message: "验证码必须是 6 位数字", trigger: ["blur", "change"] },
  ],
};

function handleCodeInput(value: string) {
  form.code = value.replace(/\D/g, "").slice(0, 6);
}

function showError(error: unknown) {
  ElMessage.error(error instanceof ApiError ? error.message : "请求失败，请稍后重试");
}

function switchMode(nextMode: "login" | "register" | "verify") {
  mode.value = nextMode;
  void nextTick(() => formRef.value?.clearValidate());
}

async function submit() {
  const fields =
    mode.value === "login"
      ? ["identifier", "password"]
      : mode.value === "register"
        ? ["email", "username", "password"]
        : ["email", "code"];
  formRef.value?.clearValidate(fields);
  const results = await Promise.all(
    fields.map((field) =>
      formRef.value
        ?.validateField(field)
        .then(() => true)
        .catch(() => false),
    ),
  );
  const valid = results.every(Boolean);
  if (!valid) return;

  loading.value = true;
  try {
    if (mode.value === "login") {
      await auth.signIn(form.identifier, form.password);
      ElMessage.success("登录成功");
      if (auth.user?.mustChangePassword) {
        ElMessage.warning("首次登录需先修改密码，请进入个人中心完成修改");
        await router.push("/me");
      } else {
        await router.push("/");
      }
    } else if (mode.value === "register") {
      await auth.signUp({
        email: form.email,
        username: form.username,
        password: form.password,
        nickname: form.nickname || undefined,
      });
      switchMode("verify");
      startCountdown();
      ElMessage.success("验证码已发送，请查看开发环境日志");
    } else {
      await auth.verify(form.email, form.code);
      switchMode("login");
      form.identifier = form.email;
      ElMessage.success("邮箱验证成功，请登录");
    }
  } catch (error) {
    showError(error);
  } finally {
    loading.value = false;
  }
}

function clearFieldError(field: string) {
  formRef.value?.clearValidate(field);
}

async function resend() {
  if (isCoolingDown()) return;
  const valid = await formRef.value?.validateField("email").catch(() => false);
  if (valid === false) return;
  try {
    await auth.resend(form.email);
    startCountdown();
    ElMessage.success("验证码已重新发送");
  } catch (error) {
    showError(error);
  }
}
</script>

<template>
  <main class="auth-page">
    <SiteHeader>
      <template #actions>
        <span class="search-box">⌕&nbsp; 搜索机器人或技术内容</span>
        <span class="cart-mark">▱<b>2</b></span>
        <span class="header-login">登录 / 注册</span>
      </template>
    </SiteHeader>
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
        <button :class="{ active: mode === 'login' }" type="button" @click="switchMode('login')">
          账号登录
        </button>
        <button :class="{ active: mode === 'register' }" type="button" @click="switchMode('register')">
          邮箱注册
        </button>
      </div>
      <el-form ref="formRef" :model="form" :rules="rules" @submit.prevent="submit">
        <template v-if="mode === 'login'">
          <el-form-item prop="identifier" label="用户名或邮箱"
            ><el-input
              v-model="form.identifier"
              autocomplete="username"
              placeholder="例如 alice 或 alice@example.com"
              @input="clearFieldError('identifier')"
          /></el-form-item>
          <el-form-item prop="password" label="密码"
            ><el-input
              v-model="form.password"
              type="password"
              show-password
              autocomplete="current-password"
              @input="clearFieldError('password')"
          /></el-form-item>
          <el-button class="primary-action" native-type="submit" :loading="loading"
            >登录机域 <span>→</span></el-button
          >
          <button class="text-action" type="button" @click="router.push('/password-reset')">
            忘记密码？
          </button>
        </template>
        <template v-else-if="mode === 'register'">
          <el-form-item prop="email" label="邮箱"
            ><el-input
              v-model="form.email"
              type="email"
              autocomplete="email"
              placeholder="你常用的邮箱"
              @input="clearFieldError('email')"
          /></el-form-item>
          <el-form-item prop="username" label="用户名"
            ><el-input
              v-model="form.username"
              autocomplete="username"
              placeholder="3–20 位字母、数字或下划线"
              @input="clearFieldError('username')"
          /></el-form-item>
          <el-form-item prop="password" label="密码"
            ><el-input
              v-model="form.password"
              type="password"
              show-password
              autocomplete="new-password"
              placeholder="至少 8 位，含字母和数字"
              @input="clearFieldError('password')"
          /></el-form-item>
          <el-form-item label="昵称（可选）"><el-input v-model="form.nickname" /></el-form-item>
          <el-button class="primary-action" native-type="submit" :loading="loading"
            >注册并验证邮箱 <span>→</span></el-button
          >
          <button class="text-action" type="button" @click="switchMode('login')">
            已有账号？返回登录
          </button>
        </template>
        <template v-else>
          <el-form-item prop="email" label="注册邮箱"
            ><el-input
              v-model="form.email"
              type="email"
              @input="clearFieldError('email')"
          /></el-form-item>
          <el-form-item prop="code" label="6 位验证码"
            ><el-input
              v-model="form.code"
              maxlength="6"
              inputmode="numeric"
              @input="handleCodeInput"
              @change="clearFieldError('code')"
          /></el-form-item>
          <el-button class="primary-action" native-type="submit" :loading="loading"
            >验证邮箱</el-button
          >
          <div class="action-row">
            <button
              class="text-action"
              type="button"
              :disabled="resendCountdown > 0"
              @click="resend"
            >
              {{ resendCountdown > 0 ? `${resendCountdown}s 后重新发送` : "重新发送" }}</button
            ><button class="text-action" type="button" @click="switchMode('login')">返回登录</button>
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
.card-brand {
  display: inline-flex;
  align-items: center;
  gap: var(--jiyu-space-sm);
  color: var(--jiyu-color-primary-deep);
}
.card-brand strong {
  font-size: var(--jiyu-font-title);
  font-weight: var(--jiyu-font-weight-title);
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
  color: var(--jiyu-color-ink);
  font-weight: var(--jiyu-font-weight-title);
}
:deep(.el-form-item__error) {
  color: var(--jiyu-color-danger);
  font-weight: var(--jiyu-font-weight-title);
}
:deep(.el-input__inner) {
  color: var(--jiyu-color-ink);
  font-weight: var(--jiyu-font-weight-regular);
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
.text-action:disabled {
  color: var(--jiyu-color-muted);
  cursor: not-allowed;
  text-decoration: none;
}
.action-row {
  display: flex;
  justify-content: space-between;
  margin-top: var(--jiyu-space-lg);
}
@media (max-width: 780px) {
  .back-home {
    margin-inline: var(--jiyu-space-md);
  }
  .auth-card {
    padding: var(--jiyu-space-lg);
  }
}
</style>
