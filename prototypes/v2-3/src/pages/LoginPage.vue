<script setup lang="ts">
import { onUnmounted, ref } from 'vue'
import { RouterLink } from 'vue-router'
import IconSlot from '../components/IconSlot.vue'

type AuthField = 'nickname' | 'account' | 'password' | 'code'
const register = ref(false)
const submitted = ref(false)
const nickname = ref('')
const account = ref('')
const password = ref('')
const code = ref('')
const errors = ref<Partial<Record<AuthField, string>>>({})
const codeCountdown = ref(0)
let countdownTimer: number | null = null

function stopCountdown() {
  if (countdownTimer !== null) window.clearInterval(countdownTimer)
  countdownTimer = null
}

function resetFormState() {
  submitted.value = false
  errors.value = {}
  stopCountdown()
  codeCountdown.value = 0
}

function switchMode() {
  register.value = !register.value
  resetFormState()
}

function validEmail(value: string) {
  return /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(value)
}

function validate() {
  const nextErrors: Partial<Record<AuthField, string>> = {}
  if (register.value && !nickname.value.trim()) nextErrors.nickname = '请输入昵称'
  if (!account.value.trim()) nextErrors.account = '请输入用户名或邮箱'
  if (register.value && account.value.trim() && !validEmail(account.value.trim())) nextErrors.account = '注册时请输入有效邮箱'
  if (!password.value.trim()) nextErrors.password = '请输入密码'
  if (register.value && !code.value.trim()) nextErrors.code = '请输入邮箱验证码'
  errors.value = nextErrors
  return Object.keys(nextErrors).length === 0
}

function submit() {
  submitted.value = validate()
}

function sendCode() {
  if (!validEmail(account.value.trim())) {
    errors.value = { ...errors.value, account: '请输入有效邮箱后再发送验证码' }
    return
  }
  const { account: _accountError, ...rest } = errors.value
  errors.value = rest
  stopCountdown()
  codeCountdown.value = 60
  countdownTimer = window.setInterval(() => {
    codeCountdown.value -= 1
    if (codeCountdown.value <= 0) stopCountdown()
  }, 1000)
}

onUnmounted(stopCountdown)
</script>

<template><div class="auth-page"><section class="auth-visual"><p class="eyebrow">Jiyu / ROBOTICS COMMUNITY</p><h1>让每一个<br />问题都有回应。</h1><p>加入机域，记录你的项目进展，找到愿意一起把问题拆开的同路人。</p><div class="auth-visual__stamp"><IconSlot name="robot" :size="18" /> BUILD · TEST · SHARE</div></section><section class="auth-form"><div class="auth-form__mark">R</div><h2>{{ register ? '创建你的机域账号' : '欢迎回到机域' }}</h2><p>{{ register ? '用一个账号连接商城、社区与 AI 助手。' : '登录后继续你的探索。' }}</p><form novalidate @submit.prevent="submit"><div v-if="register" class="field"><label for="login-nickname">昵称</label><input id="login-nickname" v-model="nickname" class="input" placeholder="例如：控制实验室" required /><small v-if="errors.nickname" class="field-error" role="alert">{{ errors.nickname }}</small></div><div class="field"><label for="login-account">用户名或邮箱</label><input id="login-account" v-model="account" class="input" placeholder="输入用户名或邮箱" required /><small v-if="errors.account" class="field-error" role="alert">{{ errors.account }}</small></div><div class="field"><label for="login-password">密码</label><input id="login-password" v-model="password" class="input" type="password" placeholder="输入密码" required /><small v-if="errors.password" class="field-error" role="alert">{{ errors.password }}</small></div><div v-if="register" class="field code-field"><div><label for="login-code">邮箱验证码</label><input id="login-code" v-model="code" class="input" placeholder="输入 6 位验证码" required /><small v-if="errors.code" class="field-error" role="alert">{{ errors.code }}</small></div><button class="btn btn--quiet code-button" type="button" :disabled="codeCountdown > 0" @click="sendCode">{{ codeCountdown > 0 ? `${codeCountdown} 秒后重发` : '发送验证码' }}</button></div><div class="button-row"><button class="btn btn--primary" type="submit">{{ submitted ? (register ? '已提交注册示意' : '已提交登录示意') : (register ? '注册账号' : '登录') }} <IconSlot name="arrow" :size="16" /></button></div></form><p class="auth-switch">{{ register ? '已经有账号？' : '还没有账号？' }}<button class="link-button" type="button" @click="switchMode">{{ register ? '返回登录' : '立即注册' }}</button></p><RouterLink class="auth-switch auth-switch__secondary" to="/password-reset">忘记密码？</RouterLink></section></div></template>

<style scoped>.auth-form__mark { display: grid; place-items: center; width: 42px; height: 42px; margin-bottom: 25px; border: 1px solid var(--color-brand); border-radius: 10px; color: var(--color-brand); font: 700 26px Georgia, serif; transform: rotate(-5deg); }.auth-visual__stamp { display: inline-flex; align-items: center; gap: 8px; margin-top: 28px; padding: 10px 12px; border: 1px solid rgb(255 255 255 / 22%); color: #b8c8d9; font-size: 11px; letter-spacing: .1em; }.auth-form .field + .field { margin-top: 16px; }.link-button { padding: 0; border: 0; color: var(--color-brand); background: transparent; cursor: pointer; font-size: inherit; font-weight: 700; }.auth-switch__secondary { display: block; margin-top: 10px; color: var(--color-brand); text-decoration: none; }.field-error { display: block; margin-top: 6px; color: var(--color-danger); font-size: 11px; }.code-field { display: grid; grid-template-columns: minmax(0, 1fr) auto; gap: 8px; align-items: end; }.code-field .input { min-width: 0; }.code-button { min-height: 40px; white-space: nowrap; }
@media (max-width: 480px) { .code-field { grid-template-columns: 1fr; }.code-button { width: 100%; } }
</style>
