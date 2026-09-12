<script setup lang="ts">
import { reactive, ref } from "vue";
import { ElMessage } from "element-plus";
import { ApiError, confirmPasswordReset, sendPasswordResetCode } from "@jiyu/api-client";
import { useRouter } from "vue-router";
import SiteHeader from "../../components/SiteHeader.vue";
import { useResendCountdown } from "../../composables/useResendCountdown";

const router = useRouter();
const form = reactive({ email: "", code: "", newPassword: "", confirmPassword: "" });
const sent = ref(false);
const loading = ref(false);
const sending = ref(false);
const { remaining, start, isCoolingDown } = useResendCountdown();

function showError(error: unknown) {
  ElMessage.error(error instanceof ApiError ? error.message : "请求失败，请稍后重试");
}

function validEmail() {
  if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(form.email.trim())) {
    ElMessage.warning("请输入合法邮箱地址");
    return false;
  }
  return true;
}

async function sendCode() {
  if (!validEmail() || isCoolingDown()) return;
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
  if (!validEmail()) return;
  if (!/^\d{6}$/.test(form.code)) {
    ElMessage.warning("请输入 6 位验证码");
    return;
  }
  if (!/^(?=.*[A-Za-z])(?=.*\d).{8,64}$/.test(form.newPassword)) {
    ElMessage.warning("新密码需为 8–64 位且同时包含字母和数字");
    return;
  }
  if (form.newPassword !== form.confirmPassword) {
    ElMessage.warning("两次输入的新密码不一致");
    return;
  }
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
  <main class="reset-page">
    <SiteHeader />
    <button class="back-home" type="button" @click="router.push('/login')">← 返回登录</button>
    <section class="reset-card" aria-labelledby="reset-title">
      <p class="kicker">ACCOUNT RECOVERY</p>
      <h1 id="reset-title">重置密码</h1>
      <p class="reset-copy">输入注册邮箱，我们会发送验证码帮助你恢复账号。</p>
      <form @submit.prevent="submit">
        <label class="field-label" for="reset-email">邮箱</label>
        <div class="code-row">
          <input id="reset-email" v-model="form.email" type="email" autocomplete="email" placeholder="你的注册邮箱" />
          <button type="button" :disabled="sending || remaining > 0" @click="sendCode">
            {{ remaining > 0 ? `${remaining}s 后重发` : "发送验证码" }}
          </button>
        </div>
        <p class="field-note">无论邮箱是否注册，页面都会使用相同提示。</p>
        <template v-if="sent">
          <label class="field-label" for="reset-code">验证码</label>
          <input id="reset-code" v-model="form.code" maxlength="6" inputmode="numeric" />
          <label class="field-label" for="reset-password">新密码</label>
          <input id="reset-password" v-model="form.newPassword" type="password" autocomplete="new-password" placeholder="8–64 位，含字母和数字" />
          <label class="field-label" for="reset-confirm">确认新密码</label>
          <input id="reset-confirm" v-model="form.confirmPassword" type="password" autocomplete="new-password" />
          <button class="primary-action" type="submit" :disabled="loading">确认重置 <span>→</span></button>
        </template>
      </form>
      <button class="text-action" type="button" @click="router.push('/login')">想起密码了？返回登录</button>
    </section>
  </main>
</template>

<style scoped>
.reset-page { min-height: 100vh; background: var(--jiyu-color-bg); color: var(--jiyu-color-ink); }
.back-home { display: block; max-width: 1200px; margin: var(--jiyu-space-xl) auto 0; border: 1px solid var(--jiyu-color-border); border-radius: var(--jiyu-radius-sm); padding: var(--jiyu-space-sm) var(--jiyu-space-md); color: var(--jiyu-color-primary); background: var(--jiyu-color-surface); cursor: pointer; }
.reset-card { width: min(calc(100% - 2 * var(--jiyu-space-lg)), 540px); margin: var(--jiyu-space-lg) auto var(--jiyu-space-section); padding: var(--jiyu-space-xl); border: 1px solid var(--jiyu-color-border); border-radius: var(--jiyu-radius-lg); background: var(--jiyu-color-surface); }
.kicker { margin: 0; color: var(--jiyu-color-primary); font-size: var(--jiyu-font-label); font-weight: var(--jiyu-font-weight-headline); letter-spacing: var(--jiyu-letter-label); }
h1 { margin: var(--jiyu-space-md) 0 var(--jiyu-space-sm); color: var(--jiyu-color-primary-deep); font-size: var(--jiyu-font-headline); line-height: var(--jiyu-line-headline); }
.reset-copy, .field-note { color: var(--jiyu-color-muted); }
.field-label { display: block; margin: var(--jiyu-space-lg) 0 var(--jiyu-space-xs); font-weight: var(--jiyu-font-weight-title); }
input { box-sizing: border-box; width: 100%; min-height: var(--jiyu-input-height); border: 1px solid var(--jiyu-color-border-strong); border-radius: var(--jiyu-radius-sm); padding: var(--jiyu-space-sm) var(--jiyu-space-md); color: var(--jiyu-color-ink); background: var(--jiyu-color-surface); font: inherit; }
input:focus { outline: 2px solid var(--jiyu-color-primary); outline-offset: 1px; }
.code-row { display: grid; grid-template-columns: 1fr auto; gap: var(--jiyu-space-sm); }
.code-row button, .primary-action { min-height: var(--jiyu-control-height); border: 0; border-radius: var(--jiyu-radius-sm); padding: 0 var(--jiyu-space-md); color: var(--jiyu-color-surface); background: var(--jiyu-color-primary); cursor: pointer; font: inherit; font-weight: var(--jiyu-font-weight-title); white-space: nowrap; }
button:disabled { cursor: not-allowed; opacity: .55; }
.field-note { margin: var(--jiyu-space-xs) 0 0; font-size: var(--jiyu-font-label); }
.primary-action { width: 100%; margin-top: var(--jiyu-space-lg); }
.primary-action span { margin-left: var(--jiyu-space-sm); }
.text-action { display: block; margin: var(--jiyu-space-lg) auto 0; border: 0; color: var(--jiyu-color-primary); background: transparent; cursor: pointer; font: inherit; }
@media (max-width: 600px) { .reset-card { padding: var(--jiyu-space-lg); } .code-row { grid-template-columns: 1fr; } }
</style>
