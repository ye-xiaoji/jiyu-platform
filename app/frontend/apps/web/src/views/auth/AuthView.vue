<script setup lang="ts">
import { computed, nextTick, reactive, ref } from "vue";
import type { FormInstance, FormRules } from "element-plus";
import { ElMessage } from "element-plus";
import { ApiError } from "@jiyu/api-client";
import { useRouter } from "vue-router";
import { useAuthStore } from "../../stores/auth";
import AuthShell from "../../components/auth/AuthShell.vue";
import { useResendCountdown } from "../../composables/useResendCountdown";

const auth = useAuthStore();
const router = useRouter();
const mode = ref<"login" | "register" | "verify">("login");
const loading = ref(false);
const showPassword = ref(false);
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

const visualTitle = computed(() => {
  if (mode.value === "register") return "从一次注册，开始记录你的机器人实践。";
  if (mode.value === "verify") return "确认邮箱，完成账号启用。";
  return "欢迎回到机域，继续你的工程实践。";
});
const visualDescription = computed(() => {
  if (mode.value === "register") return "一个账号连接商城、社区、文章与 AI 助手。";
  if (mode.value === "verify") return "验证邮箱后即可登录，所有内容与订单状态仍由正式服务保存。";
  return "登录后继续管理订单、收藏内容，并参与技术交流。";
});
const authNote = computed(() =>
  mode.value === "verify"
    ? "开发环境验证码请查看后端日志，不要向他人泄露。"
    : "账号、订单与社区内容均由正式服务提供。",
);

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
  if (!results.every(Boolean)) return;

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
      ElMessage.success("开发环境验证码请查看后端日志，不要向他人泄露");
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
    ElMessage.success("开发环境验证码已重新发送，请查看后端日志");
  } catch (error) {
    showError(error);
  }
}
</script>

<template>
  <AuthShell eyebrow="JIYU / ACCOUNT" :title="visualTitle" :description="visualDescription">
    <template #top
      ><button class="auth-back-link" type="button" @click="router.push('/')">
        ← 返回首页
      </button></template
    >
    <div class="auth-panel-heading">
      <p class="panel-kicker">ACCOUNT ACCESS</p>
      <h2>{{ mode === "login" ? "登录账号" : mode === "register" ? "创建账号" : "验证邮箱" }}</h2>
      <p>
        {{
          mode === "login"
            ? "使用用户名或邮箱继续。"
            : mode === "register"
              ? "填写注册信息后验证邮箱。"
              : "输入 6 位验证码完成启用。"
        }}
      </p>
    </div>
    <div v-if="mode !== 'verify'" class="mode-tabs">
      <button :class="{ active: mode === 'login' }" type="button" @click="switchMode('login')">
        账号登录</button
      ><button
        :class="{ active: mode === 'register' }"
        type="button"
        @click="switchMode('register')"
      >
        邮箱注册
      </button>
    </div>
    <el-form ref="formRef" :model="form" :rules="rules" class="auth-form" @submit.prevent="submit">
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
            :type="showPassword ? 'text' : 'password'"
            autocomplete="current-password"
            @input="clearFieldError('password')"
            ><template #suffix
              ><button
                class="password-toggle"
                type="button"
                :aria-label="showPassword ? '隐藏密码' : '显示密码'"
                @click="showPassword = !showPassword"
              >
                {{ showPassword ? "隐藏" : "显示" }}
              </button></template
            ></el-input
          ></el-form-item
        >
        <el-button class="primary-action" native-type="submit" :loading="loading"
          >登录机域 <span>→</span></el-button
        >
        <button
          class="text-action auth-form__secondary"
          type="button"
          @click="router.push('/password-reset')"
        >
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
            :type="showPassword ? 'text' : 'password'"
            autocomplete="new-password"
            placeholder="至少 8 位，含字母和数字"
            @input="clearFieldError('password')"
            ><template #suffix
              ><button
                class="password-toggle"
                type="button"
                :aria-label="showPassword ? '隐藏密码' : '显示密码'"
                @click="showPassword = !showPassword"
              >
                {{ showPassword ? "隐藏" : "显示" }}
              </button></template
            ></el-input
          ></el-form-item
        >
        <el-form-item label="昵称（可选）"
          ><el-input
            v-model="form.nickname"
            autocomplete="nickname"
            placeholder="展示在社区中的名字"
        /></el-form-item>
        <el-button class="primary-action" native-type="submit" :loading="loading"
          >注册并验证邮箱 <span>→</span></el-button
        >
        <button class="text-action auth-form__secondary" type="button" @click="switchMode('login')">
          已有账号？返回登录
        </button>
      </template>
      <template v-else>
        <el-form-item prop="email" label="注册邮箱"
          ><el-input
            v-model="form.email"
            type="email"
            autocomplete="email"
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
          <button class="text-action" type="button" :disabled="resendCountdown > 0" @click="resend">
            {{ resendCountdown > 0 ? `${resendCountdown}s 后重新发送` : "重新发送" }}</button
          ><button class="text-action" type="button" @click="switchMode('login')">返回登录</button>
        </div>
      </template>
    </el-form>
    <p class="auth-note">{{ authNote }}</p>
  </AuthShell>
</template>

<style scoped>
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
.auth-back-link {
  padding: 0;
  border: 0;
  color: var(--jiyu-color-primary);
  background: transparent;
  cursor: pointer;
  font: inherit;
  font-size: var(--jiyu-font-body);
}
.auth-panel-heading {
  margin-bottom: var(--jiyu-space-lg);
}
.panel-kicker {
  margin: 0 0 var(--jiyu-space-xs);
  color: var(--jiyu-color-primary);
  font-size: var(--jiyu-font-label);
  font-weight: var(--jiyu-font-weight-headline);
  letter-spacing: var(--jiyu-letter-label);
}
.auth-panel-heading h2 {
  margin: 0;
  color: var(--jiyu-color-primary-deep);
  font-size: var(--jiyu-font-headline);
  line-height: var(--jiyu-line-headline);
}
.auth-panel-heading p:last-child {
  margin: var(--jiyu-space-xs) 0 0;
  color: var(--jiyu-color-muted);
}
.mode-tabs {
  display: flex;
  gap: var(--jiyu-space-lg);
  margin: var(--jiyu-space-lg) 0;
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
.auth-form .el-form-item {
  margin-bottom: var(--jiyu-space-lg);
}
.auth-form .primary-action {
  width: 100%;
  height: var(--jiyu-control-height);
  margin-top: var(--jiyu-space-sm);
  border: 0;
  border-radius: var(--jiyu-radius-control);
  background: var(--jiyu-color-primary);
  color: var(--jiyu-color-surface);
  font-weight: var(--jiyu-font-weight-title);
}
.auth-form .primary-action:hover {
  background: var(--jiyu-color-primary-hover);
}
.auth-form__secondary {
  display: block;
  margin: var(--jiyu-space-md) auto 0;
}
.auth-note {
  margin: var(--jiyu-space-lg) 0 0;
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
  line-height: var(--jiyu-line-body);
  text-align: center;
}
@media (max-width: 480px) {
  .auth-form .primary-action {
    min-height: var(--jiyu-control-height);
  }
  .auth-form__secondary {
    width: 100%;
    text-align: center;
  }
}

.password-toggle {
  padding: 0;
  border: 0;
  color: var(--jiyu-color-primary);
  background: transparent;
  cursor: pointer;
  font: inherit;
  font-size: var(--jiyu-font-label);
  font-weight: var(--jiyu-font-weight-title);
}
.password-toggle:focus-visible {
  border-radius: var(--jiyu-radius-control);
  box-shadow: var(--jiyu-focus-ring);
  outline: none;
}
</style>
