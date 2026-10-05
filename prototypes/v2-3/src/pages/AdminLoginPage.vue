<script setup lang="ts">
import { ref } from 'vue'
import { RouterLink } from 'vue-router'

const account = ref('ops-admin')
const password = ref('')
const errors = ref<{ account?: string; password?: string }>({})
const submitted = ref(false)

function submitLogin() {
  const nextErrors: { account?: string; password?: string } = {}
  if (!account.value.trim()) nextErrors.account = '请输入用户名或邮箱'
  if (!password.value.trim()) nextErrors.password = '请输入密码'
  errors.value = nextErrors
  submitted.value = Object.keys(nextErrors).length === 0
}
</script>

<template><div class="auth-page"><section class="auth-visual"><p class="eyebrow">JIYU / OPERATIONS</p><h1>让每一次<br />运营动作都清楚。</h1><p>管理端原型：后端权限永远是最终准入，前端只提供清晰的工作入口。</p></section><section class="auth-form"><div class="auth-form__mark">R</div><h2>管理端登录</h2><p>使用具备 ADMIN 角色的账号进入工作台。</p><div class="notice admin-security-note">原型不代替后端 ADMIN 权限校验，也不会生成 token。</div><form novalidate @submit.prevent="submitLogin"><div class="field"><label for="admin-account">用户名或邮箱</label><input id="admin-account" v-model="account" class="input" required /><small v-if="errors.account" class="field-error" role="alert">{{ errors.account }}</small></div><div class="field"><label for="admin-password">密码</label><input id="admin-password" v-model="password" class="input" type="password" placeholder="输入密码" required /><small v-if="errors.password" class="field-error" role="alert">{{ errors.password }}</small></div><button class="btn btn--primary admin-login-button" type="submit">进入工作台</button></form><div v-if="submitted" class="notice admin-login-success" role="status"><strong>登录示意已通过</strong><RouterLink class="btn btn--quiet" to="/admin/">进入工作台</RouterLink></div><RouterLink class="auth-switch auth-switch__secondary" to="/login">← 返回用户端登录</RouterLink></section></div></template>

<style scoped>.auth-form__mark { display: grid; place-items: center; width: 42px; height: 42px; margin-bottom: 25px; border: 1px solid var(--color-brand); border-radius: 10px; color: var(--color-brand); font: 700 26px Georgia, serif; transform: rotate(-5deg); }.auth-form .field + .field { margin-top: 16px; }.admin-login-button { width: 100%; margin-top: 25px; }.auth-switch__secondary { display: block; margin-top: 22px; color: var(--color-brand); font-size: 12px; text-align: center; }.field-error { display: block; margin-top: 6px; color: var(--color-danger); font-size: 11px; }.admin-security-note { margin: 18px 0 0; text-align: left; }.admin-login-success { display: grid; gap: 12px; margin-top: 16px; color: var(--color-success); }.admin-login-success .btn { width: 100%; }
</style>
