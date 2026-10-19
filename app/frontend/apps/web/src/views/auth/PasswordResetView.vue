<script setup lang="ts">
import { computed, reactive, ref } from "vue";
import type { FormInstance, FormRules } from "element-plus";
import { ElMessage } from "element-plus";
import { ApiError, confirmPasswordReset, sendPasswordResetCode } from "@jiyu/api-client";
import { useRouter } from "vue-router";
import AuthShell from "../../components/auth/AuthShell.vue";
import { useResendCountdown } from "../../composables/useResendCountdown";

const router = useRouter();
const formRef = ref<FormInstance>();
const form = reactive({ email: "", code: "", newPassword: "", confirmPassword: "" });
const sent = ref(false);
const loading = ref(false);
const sending = ref(false);
const showNewPassword = ref(false);
const showConfirmPassword = ref(false);
const { remaining, start, isCoolingDown } = useResendCountdown();
const activeStep = computed(() => (sent.value ? 2 : 1));

function showError(error: unknown) {
  ElMessage.error(error instanceof ApiError ? error.message : "请求失败，请稍后重试");
}

const rules: FormRules = {
  email: [
    { required: true, message: "请输入注册邮箱", trigger: "blur" },
    { type: "email", message: "请输入合法邮箱地址", trigger: ["blur", "change"] },
  ],
  code: [
    { required: true, message: "请输入验证码", trigger: "blur" },
    { pattern: /^\d{6}$/, message: "验证码必须是 6 位数字", trigger: ["blur", "change"] },
  ],
  newPassword: [
    { required: true, message: "请输入新密码", trigger: "blur" },
    {
      pattern: /^(?=.*[A-Za-z])(?=.*\d).{8,64}$/,
      message: "新密码需为 8–64 位且同时包含字母和数字",
      trigger: ["blur", "change"],
    },
  ],
  confirmPassword: [
    { required: true, message: "请再次输入新密码", trigger: "blur" },
    {
      validator: (_rule, value, callback) => {
        if (value !== form.newPassword) callback(new Error("两次输入的新密码不一致"));
        else callback();
      },
      trigger: ["blur", "change"],
    },
  ],
};

function handleCodeInput(value: string) {
  form.code = value.replace(/\D/g, "").slice(0, 6);
}

async function sendCode() {
  if (isCoolingDown()) return;
  const valid = await formRef.value
    ?.validateField("email")
    .then(() => true)
    .catch(() => false);
  if (!valid) return;
  sending.value = true;
  try {
    await sendPasswordResetCode(form.email.trim());
    sent.value = true;
    start();
    ElMessage.success("若该邮箱已注册，验证码已发送");
  } catch (error) {
    showError(error);
  } finally {
    sending.value = false;
  }
}

async function submit() {
  const valid = await formRef.value
    ?.validate()
    .then(() => true)
    .catch(() => false);
  if (!valid) return;
  loading.value = true;
  try {
    await confirmPasswordReset(form.email.trim(), form.code, form.newPassword);
    ElMessage.success("密码已重置，请登录");
    await router.push("/login");
  } catch (error) {
    showError(error);
  } finally {
    loading.value = false;
  }
}
</script>

<template>
  <AuthShell
    eyebrow="ACCOUNT RECOVERY"
    title="找回账号，重新回到工程现场。"
    description="通过邮箱验证重置密码；无论邮箱是否注册，发送提示保持一致。"
  >
    <template #top
      ><button class="auth-back-link" type="button" @click="router.push('/login')">
        ← 返回登录
      </button></template
    >
    <div class="reset-panel-heading">
      <p class="panel-kicker">PASSWORD RESET</p>
      <h2>重置密码</h2>
      <p>先验证邮箱，再设置新密码。</p>
    </div>
    <div class="reset-steps" aria-label="重置步骤">
      <span :class="{ active: activeStep >= 1 }">01 邮箱验证</span><i></i
      ><span :class="{ active: activeStep >= 2 }">02 设置密码</span><i></i><span>03 完成</span>
    </div>
    <el-form ref="formRef" :model="form" :rules="rules" class="reset-form" @submit.prevent="submit">
      <el-form-item prop="email" label="注册邮箱">
        <el-input v-model="form.email" type="email" autocomplete="email" placeholder="你的注册邮箱">
          <template #append
            ><el-button :disabled="sending || remaining > 0" :loading="sending" @click="sendCode">{{
              remaining > 0 ? `${remaining}s 后重发` : "发送验证码"
            }}</el-button></template
          >
        </el-input>
      </el-form-item>
      <p class="field-note">无论邮箱是否注册，页面都会使用相同提示。</p>
      <template v-if="sent">
        <el-form-item prop="code" label="验证码"
          ><el-input
            v-model="form.code"
            maxlength="6"
            inputmode="numeric"
            placeholder="6 位数字"
            @input="handleCodeInput"
        /></el-form-item>
        <el-form-item prop="newPassword" label="新密码"
          ><el-input
            v-model="form.newPassword"
            :type="showNewPassword ? 'text' : 'password'"
            autocomplete="new-password"
            placeholder="8–64 位，含字母和数字"
            ><template #suffix
              ><button
                class="password-toggle"
                type="button"
                :aria-label="showNewPassword ? '隐藏新密码' : '显示新密码'"
                @click="showNewPassword = !showNewPassword"
              >
                {{ showNewPassword ? "隐藏" : "显示" }}
              </button></template
            ></el-input
          ></el-form-item
        >
        <el-form-item prop="confirmPassword" label="确认新密码"
          ><el-input
            v-model="form.confirmPassword"
            :type="showConfirmPassword ? 'text' : 'password'"
            autocomplete="new-password"
            placeholder="再次输入新密码"
            ><template #suffix
              ><button
                class="password-toggle"
                type="button"
                :aria-label="showConfirmPassword ? '隐藏确认密码' : '显示确认密码'"
                @click="showConfirmPassword = !showConfirmPassword"
              >
                {{ showConfirmPassword ? "隐藏" : "显示" }}
              </button></template
            ></el-input
          ></el-form-item
        >
        <el-button
          class="primary-action reset-submit"
          native-type="submit"
          :loading="loading"
          :disabled="loading"
          >确认重置 <span>→</span></el-button
        >
      </template>
    </el-form>
    <button class="text-action reset-back" type="button" @click="router.push('/login')">
      想起密码了？返回登录
    </button>
  </AuthShell>
</template>

<style scoped>
button:disabled {
  cursor: not-allowed;
  opacity: 0.55;
}
.field-note {
  margin: var(--jiyu-space-xs) 0 0;
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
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
.reset-panel-heading {
  margin-bottom: var(--jiyu-space-lg);
}
.panel-kicker {
  margin: 0 0 var(--jiyu-space-xs);
  color: var(--jiyu-color-primary);
  font-size: var(--jiyu-font-label);
  font-weight: var(--jiyu-font-weight-headline);
  letter-spacing: var(--jiyu-letter-label);
}
.reset-panel-heading h2 {
  margin: 0;
  color: var(--jiyu-color-primary-deep);
  font-size: var(--jiyu-font-headline);
  line-height: var(--jiyu-line-headline);
}
.reset-panel-heading p:last-child {
  margin: var(--jiyu-space-xs) 0 0;
  color: var(--jiyu-color-muted);
}
.reset-steps {
  display: flex;
  align-items: center;
  gap: var(--jiyu-space-sm);
  margin: var(--jiyu-space-lg) 0;
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
}
.reset-steps span.active {
  color: var(--jiyu-color-primary-deep);
  font-weight: var(--jiyu-font-weight-headline);
}
.reset-steps i {
  flex: 1;
  border-top: 1px solid var(--jiyu-color-border);
}
.reset-form :deep(.el-form-item) {
  margin-bottom: var(--jiyu-space-lg);
}
.reset-form :deep(.el-form-item__label) {
  color: var(--jiyu-color-ink);
  font-weight: var(--jiyu-font-weight-title);
}
.reset-form :deep(.el-input__wrapper) {
  min-height: var(--jiyu-input-height);
  border-radius: var(--jiyu-radius-sm);
  box-shadow: 0 0 0 1px var(--jiyu-color-border-strong) inset;
}
.reset-form :deep(.el-input-group__append) {
  padding: 0;
  border: 0;
  background: transparent;
  box-shadow: none;
}
.reset-form :deep(.el-input-group__append .el-button) {
  min-height: var(--jiyu-input-height);
  margin: 0;
  border-radius: var(--jiyu-radius-control);
  white-space: nowrap;
}
.reset-form .field-note {
  margin: calc(var(--jiyu-space-xs) * -1) 0 var(--jiyu-space-lg);
  color: var(--jiyu-color-muted);
  font-size: var(--jiyu-font-label);
}
.reset-submit {
  width: 100%;
  height: var(--jiyu-control-height);
  border: 0;
  border-radius: var(--jiyu-radius-control);
  background: var(--jiyu-color-primary);
  color: var(--jiyu-color-surface);
  font-weight: var(--jiyu-font-weight-title);
}
.reset-submit:hover {
  background: var(--jiyu-color-primary-hover);
}
.reset-submit span {
  margin-left: var(--jiyu-space-sm);
}
.reset-back {
  display: block;
  margin: var(--jiyu-space-lg) auto 0;
  padding: 0;
  border: 0;
  color: var(--jiyu-color-primary);
  background: transparent;
  cursor: pointer;
  font: inherit;
}
@media (max-width: 480px) {
  .reset-steps {
    gap: var(--jiyu-space-xs);
  }
  .reset-steps i {
    min-width: 8px;
  }
  .reset-form :deep(.el-input-group__append .el-button) {
    padding-inline: var(--jiyu-space-sm);
  }
}

.password-toggle {
  min-width: var(--jiyu-control-height);
  min-height: var(--jiyu-control-height);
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
