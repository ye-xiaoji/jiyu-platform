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
  if (mode.value === "register") return "让热爱有迹可循，\n从这里开始。";
  if (mode.value === "verify") return "确认你的邮箱，\n开启新的探索。";
  return "欢迎回来，\n继续创造。";
});
const visualDescription = computed(() => {
  if (mode.value === "register") return "一个账号连接商城、社区、文章与 AI 助手。";
  if (mode.value === "verify") return "完成邮箱验证，开启你的机器人实践。";
  return "登录后继续管理订单、收藏内容，并参与技术交流。";
});
const authNote = computed(() =>
  mode.value === "verify"
    ? "开发环境验证码请查看后端日志，不要向他人泄露。"
    : "同一个账号，连接商城、社区与 AI 助手。",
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
      <h2>
        {{ mode === "login" ? "登录机域" : mode === "register" ? "创建机域账号" : "验证邮箱" }}
      </h2>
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
    <div v-if="mode !== 'verify'" class="mode-tabs" role="group" aria-label="登录或注册">
      <button
        :class="{ active: mode === 'login' }"
        :aria-pressed="mode === 'login'"
        type="button"
        @click="switchMode('login')"
      >
        账号登录</button
      ><button
        :class="{ active: mode === 'register' }"
        :aria-pressed="mode === 'register'"
        type="button"
        @click="switchMode('register')"
      >
        邮箱注册
      </button>
    </div>
    <el-form
      ref="formRef"
      :model="form"
      :rules="rules"
      label-position="top"
      class="auth-form"
      @submit.prevent="submit"
    >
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
            placeholder="输入你的登录密码"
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
.auth-back-link {
  display: inline-flex;
  align-items: center;
  min-height: 44px;
  margin-bottom: 18px;
  padding: 0;
  border: 0;
  color: var(--jiyu-color-primary);
  background: transparent;
  cursor: pointer;
  font: inherit;
  font-size: var(--jiyu-font-label);
}
.auth-back-link:hover {
  color: var(--jiyu-color-primary-deep);
}
.auth-panel-heading {
  margin-bottom: 24px;
}
.auth-panel-heading h2 {
  margin: 0;
  color: var(--jiyu-color-primary-deep);
  font-size: 2rem;
  line-height: 1.3;
  letter-spacing: -0.025em;
}
.auth-panel-heading p {
  margin: 8px 0 0;
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
  line-height: 1.65;
}
.mode-tabs {
  display: flex;
  gap: 4px;
  margin-bottom: 28px;
  padding: 4px;
  border: 1px solid var(--jiyu-color-border);
  border-radius: var(--jiyu-radius-control);
  background: var(--jiyu-color-surface-soft);
}
.mode-tabs button {
  flex: 1;
  min-height: 44px;
  padding: 0 10px;
  border: 0;
  border-radius: 6px;
  color: var(--jiyu-color-muted);
  background: transparent;
  cursor: pointer;
  font: inherit;
  font-size: var(--jiyu-font-label);
  transition:
    background 150ms ease,
    color 150ms ease;
}
.mode-tabs button:hover {
  color: var(--jiyu-color-primary-deep);
}
.mode-tabs button.active {
  color: var(--jiyu-color-primary-deep);
  background: var(--jiyu-color-surface);
  box-shadow: 0 2px 6px rgb(23 50 77 / 10%);
  font-weight: var(--jiyu-font-weight-title);
}
.auth-form :deep(.el-form-item) {
  margin-bottom: 20px;
}
.auth-form :deep(.el-form-item__label) {
  margin-bottom: 8px;
  padding: 0;
  color: var(--jiyu-color-ink);
  font-size: var(--jiyu-font-label);
  font-weight: var(--jiyu-font-weight-title);
  line-height: 1.5;
}
.auth-form :deep(.el-form-item__error) {
  position: static;
  width: 100%;
  padding-top: 6px;
  font-size: var(--jiyu-font-label);
  line-height: 1.5;
}
.auth-form :deep(.el-input__inner) {
  font-size: var(--jiyu-font-label);
}
.primary-action {
  width: 100%;
  height: 48px;
  margin-top: 4px;
  border: 0;
  border-radius: var(--jiyu-radius-control);
  background: var(--jiyu-color-primary);
  color: var(--jiyu-color-surface);
  box-shadow: 0 4px 8px rgb(42 111 151 / 18%);
  font-weight: var(--jiyu-font-weight-title);
  transition:
    transform 150ms var(--jiyu-motion-ease-out),
    background 150ms ease;
}
.primary-action span {
  margin-left: 10px;
}
.primary-action:hover:not(.is-loading):not(:disabled) {
  background: var(--jiyu-color-primary-hover);
  transform: translateY(-1px);
}
.primary-action:active {
  transform: translateY(0);
}
.text-action {
  min-height: 44px;
  padding: 0 4px;
  border: 0;
  color: var(--jiyu-color-primary);
  background: transparent;
  cursor: pointer;
  font: inherit;
  font-size: var(--jiyu-font-label);
}
.text-action:hover {
  color: var(--jiyu-color-primary-deep);
  text-decoration: underline;
  text-underline-offset: 3px;
}
.text-action:disabled {
  color: var(--jiyu-color-muted);
  cursor: not-allowed;
  text-decoration: none;
}
.auth-form__secondary {
  display: block;
  margin: 10px auto 0;
}
.action-row {
  display: flex;
  flex-wrap: wrap;
  justify-content: space-between;
  gap: 8px;
  margin-top: 16px;
}
.auth-note {
  margin: 20px 0 0;
  padding-top: 18px;
  border-top: 1px solid var(--jiyu-color-border);
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
  line-height: 1.65;
  text-align: center;
}
.password-toggle {
  min-width: 44px;
  min-height: 44px;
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
  border-radius: 4px;
  outline-offset: 0;
}
@media (max-width: 480px) {
  .auth-back-link {
    margin-bottom: 12px;
  }
  .auth-panel-heading h2 {
    font-size: 1.75rem;
  }
}
</style>
