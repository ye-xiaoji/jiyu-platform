<script setup lang="ts">
import { RouterLink } from 'vue-router'
</script>

<template><div class="auth-page"><section class="auth-visual"><p class="eyebrow">JIYU / OPERATIONS</p><h1>让每一次<br />运营动作都清楚。</h1><p>管理端原型：后端权限永远是最终准入，前端只提供清晰的工作入口。</p></section><section class="auth-form"><div class="auth-form__mark">R</div><h2>管理端登录</h2><p>使用具备 ADMIN 角色的账号进入工作台。</p><form @submit.prevent><div class="field"><label for="admin-account">用户名或邮箱</label><input id="admin-account" class="input" value="ops-admin" /></div><div class="field"><label for="admin-password">密码</label><input id="admin-password" class="input" type="password" placeholder="输入密码" /></div><button class="btn btn--primary admin-login-button">进入工作台</button></form><RouterLink class="auth-switch auth-switch__secondary" to="/login">← 返回用户端登录</RouterLink></section></div></template>

<style scoped>.auth-form__mark { display: grid; place-items: center; width: 42px; height: 42px; margin-bottom: 25px; border: 1px solid var(--color-brand); border-radius: 10px; color: var(--color-brand); font: 700 26px Georgia, serif; transform: rotate(-5deg); }.auth-form .field + .field { margin-top: 16px; }.admin-login-button { width: 100%; margin-top: 25px; }.auth-switch__secondary { display: block; margin-top: 22px; color: var(--color-brand); font-size: 12px; text-align: center; }</style>
